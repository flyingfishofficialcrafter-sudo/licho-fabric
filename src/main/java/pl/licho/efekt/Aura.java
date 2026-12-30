package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.stroj.Ubior;
import pl.licho.ust.Moduly;

/**
 * Aury wokół postaci: ogień, cień, runy, dusze, wiśnie i burza. Wszystko z pikseli wielkości tych z gry.
 * Każda aura rysuje się w dwóch połowach, dalszej i bliższej, więc rzeczy z przodu zasłaniają te z tyłu bez sortowania.
 */
public final class Aura {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final RenderPipeline ZWYKLA = potok("aura", false), ZIEMIA = potok("aura_ziemia", true);
    private static RenderPipeline potok(String n, boolean dekal) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/swiatlo")).withFragmentShader(Styl.id("core/aura"))
            .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withDepthWrite(false).withCull(dekal).withVertexFormat(Blask.UKLAD, VertexFormat.Mode.QUADS).withSampler("Sampler0");
        if (dekal) b.withShaderDefine("DEKAL").withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST);
        return RenderPipelines.register(b.build());
    }
    private static final net.minecraft.resources.Identifier OBRAZ = Styl.id("textures/aura.png");
    public static void start() { }
    private Aura() { }

    // ------------------------------------------------------------------ punkty
    private static final int BAJTY = 32, MAKS = 3000, ZIEM = 2 * 24 * BAJTY;
    private static final ByteBuffer B = ByteBuffer.allocateDirect(MAKS * 4 * BAJTY).order(ByteOrder.nativeOrder()), D = ByteBuffer.allocateDirect(ZIEM).order(ByteOrder.nativeOrder());
    private static final GpuBuffer[] KARTA = new GpuBuffer[3];
    private static int nr, czw, dek, rodz, zi, kol, kol2;
    private static void farba(int rodzaj, int ziarno, int k, int d) { rodz = rodzaj; zi = ziarno & 1023; kol = k & 0xFF00FF00 | (k & 0xFF) << 16 | k >> 16 & 0xFF; kol2 = Blask.kolor565(d); }
    private static void w(float x, float y, float z, float u, float v, float wiek, float par) {
        B.putFloat(x).putFloat(y).putFloat(z).putInt(kol).putFloat(u).putFloat(v).putShort((short) (rodz | zi << 6)).putShort((short) (Mth.clamp(wiek, 0, 1) * 32767)).putShort((short) (Mth.clamp(par, 0, 1) * 32767)).putShort((short) kol2);
    }
    private static boolean miejsce(int n) { return B.remaining() >= n * 4 * BAJTY; }

    // ------------------------------------------------------------------ stan: S to stopy od kamery, L to o ile aura zostaje w tyle na wysokości jednej kratki
    private static float sx, sy, sz, lx, lz, px, T, skala, ile;
    private static int k1, k2, pol;
    private static float pedX, pedZ;
    static void wyczysc() { pedX = pedZ = 0; czw = dek = 0; B.clear(); D.clear(); }
    static boolean jest() { return Moduly.AURA.co() != null; }
    static int ile() { return czw + dek; }
    static void zacznij() { B.clear(); D.clear(); czw = dek = 0; }

    /** Stałe losowe liczby 0..1 dla kawałka i. */
    private static float h(int i, int j) { int n = i * 374761393 + j * 668265263; n = (n ^ n >>> 13) * 1274126177; return ((n ^ n >>> 16) & 0xFFFF) / 65535f; }
    private static float ulam(float v) { return v - (float) Math.floor(v); }
    private static float odchyl(float y) { return y <= 0 ? 0 : (float) Math.pow(y, 1.35); }
    /** Czy to miejsce należy do połowy, którą teraz rysujemy. Liczone od stóp. */
    private static boolean tu(float x, float z) { return (x * sx + z * sz >= 0) == (pol == 0); }

    // ------------------------------------------------------------------ kształty; x, y, z od stóp
    private static final float[][] KSZTALT = {{1.10f, 1.0f, .99f, .95f, .86f, .70f}, {1.16f, 1.02f, 1.0f, 1.04f, 1.02f, .90f}, {1, 1}};
    /** Pół pierścienia o wysokości wys pikseli: z przodu sięga na moc0, z tyłu na moc1. Pochylony o poch w stronę kąta kat. */
    private static void sciana(int rodzaj, int ziarno, float r, float y0, int wys, int dziel, float obr, float poch, float kat, float moc0, float moc1) {
        float[] ks = KSZTALT[rodzaj == 0 ? 0 : rodzaj == 2 ? 1 : 2];
        int n = 18, m = ks.length - 1, N = Math.max(dziel, Math.round(Mth.TWO_PI * r * skala / px / dziel) * dziel);
        if (!miejsce(n * m)) return;
        farba(rodzaj, ziarno, k1, k2);
        float kam = (float) Mth.atan2(sz, sx), od = kam + (pol == 0 ? -Mth.HALF_PI : Mth.HALF_PI), wi = wys / 64f, pa = N / 512f; int baza = kol & 0xFFFFFF;
        for (int i = 0; i < n; i++) {
            float a = od + Mth.PI * i / n, b = od + Mth.PI * (i + 1) / n, ua = (a / Mth.TWO_PI + obr + 40) * N, ub = (b / Mth.TWO_PI + obr + 40) * N;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b), da = poch * r * (float) Math.cos(a - kat), db = poch * r * (float) Math.cos(b - kat);
            int ka = baza | moc(a - kam, moc0, moc1) << 24, kb = baza | moc(b - kam, moc0, moc1) << 24;
            for (int j = 0; j < m; j++) {
                float v0 = wys * j / (float) m, v1 = wys * (j + 1) / (float) m, h0 = y0 + v0 * px, h1 = y0 + v1 * px, l0 = odchyl(h0), l1 = odchyl(h1), R0 = r * ks[j] * skala, R1 = r * ks[j + 1] * skala;
                kol = ka; w(sx + ca * R0 + lx * l0, sy + h0 + da, sz + sa * R0 + lz * l0, ua, v0, wi, pa); kol = kb; w(sx + cb * R0 + lx * l0, sy + h0 + db, sz + sb * R0 + lz * l0, ub, v0, wi, pa);
                w(sx + cb * R1 + lx * l1, sy + h1 + db, sz + sb * R1 + lz * l1, ub, v1, wi, pa); kol = ka; w(sx + ca * R1 + lx * l1, sy + h1 + da, sz + sa * R1 + lz * l1, ua, v1, wi, pa);
            }
        }
    }
    private static int moc(float a, float przod, float tyl) { float t = .5f + .5f * (float) Math.cos(a); t = t * t * (3 - 2 * t); return Mth.clamp(Math.round(Mth.lerp(t, przod, tyl) * 255), 0, 255); }
    /** Płaski obraz za postacią, zawsze twarzą do patrzącego. */
    private static void zaPlecami(int rodzaj, float dol, float roz, float dalej, float widac) {
        if (!miejsce(1)) return;
        farba(rodzaj, 0, Styl.alfa(k1, widac), k2);
        float d = Math.max(.4f, Mth.sqrt(sx * sx + sz * sz)), od = dalej / d, X = sx * (1 + od), Z = sz * (1 + od), a = -sz / d * 32 * px * roz, b = sx / d * 32 * px * roz, y0 = sy + dol, h = 64 * px * roz, l = odchyl(h) * .5f;
        w(X - a, y0, Z - b, 0, 64, 0, 0); w(X + a, y0, Z + b, 64, 64, 0, 0); w(X + a + lx * l, y0 + h, Z + b + lz * l, 64, 0, 0, 0); w(X - a + lx * l, y0 + h, Z - b + lz * l, 0, 0, 0, 0);
    }
    /** Kamienna płytka z runą, prawdziwa bryła 7 na 10 na 2 piksele. */
    private static void kamien(int runa, float x, float y, float z, float obr, float przech) {
        if (!tu(x, z) || !miejsce(8)) return;
        float l = odchyl(y), X = sx + x * skala + lx * l, Y = sy + y, Z = sz + z * skala + lz * l, c = Mth.cos(obr), s = Mth.sin(obr), cp = Mth.cos(przech), sp = Mth.sin(przech), a = 3.5f * px, b = 5 * px, g = 1.1f * px;
        float ax = -s, az = c, nx = c * cp, ny = -sp, nz = s * cp, ux = c * sp, uy = cp, uz = s * sp;
        for (int i = -1; i <= 1; i += 2) if (i * (nx * X + ny * Y + nz * Z) < -g) {
            plyta(KAMIEN, X + nx * g * i, Y + ny * g * i, Z + nz * g * i, ax * a, 0, az * a, ux * b, uy * b, uz * b, .5f);
            float e = g * 1.15f, q = 2.7f * px; plyta(runa, X + nx * e * i, Y + ny * e * i, Z + nz * e * i, ax * q * i, 0, az * q * i, ux * q, uy * q, uz * q, .5f + (Mth.sin(T * 3 + runa) > .2f ? .125f : 0));
        }
        for (int i = -1; i <= 1; i += 2) {
            if (i * (ax * X + az * Z) < -a) bok(X + ax * a * i, Y, Z + az * a * i, nx * g, ny * g, nz * g, ux * b * .9f, uy * b * .9f, uz * b * .9f, 7);
            if (i * (ux * X + uy * Y + uz * Z) < -b) bok(X + ux * b * i, Y + uy * b * i, Z + uz * b * i, nx * g, ny * g, nz * g, ax * a * .85f, 0, az * a * .85f, i > 0 ? 9 : 6);
        }
    }
    private static void plyta(int ktory, float X, float Y, float Z, float ax, float ay, float az, float bx, float by, float bz, float odcien) {
        farba(5, ktory, k1, k2); int s = SZ[ktory], d = 16 - WY[ktory];
        w(X - ax - bx, Y - ay - by, Z - az - bz, 0, d, odcien, 1); w(X + ax - bx, Y + ay - by, Z + az - bz, s, d, odcien, 1); w(X + ax + bx, Y + ay + by, Z + az + bz, s, 16, odcien, 1); w(X - ax + bx, Y - ay + by, Z - az + bz, 0, 16, odcien, 1);
    }
    private static void bok(float X, float Y, float Z, float ax, float ay, float az, float bx, float by, float bz, float odcien) {
        farba(6, 0, k1, k2); float o = odcien / 10 + .01f;
        w(X - ax - bx, Y - ay - by, Z - az - bz, 0, 0, o, 1); w(X + ax - bx, Y + ay - by, Z + az - bz, 1, 0, o, 1); w(X + ax + bx, Y + ay + by, Z + az + bz, 1, 1, o, 1); w(X - ax + bx, Y - ay + by, Z - az + bz, 0, 1, o, 1);
    }
    /** Punkt wstęgi; s to połowa szerokości w pikselach. */
    private static void punkt(int i, float x, float y, float z, float s, float wiek) { float l = odchyl(y); Blask.X[i] = sx + x * skala + lx * l; Blask.Y[i] = sy + y; Blask.Z[i] = sz + z * skala + lz * l; Blask.S[i] = s; Blask.W[i] = wiek; }
    private static void wstega(int n) {
        if (!miejsce(n)) return;
        Blask.doKamery(n);
        float u = 0, us = px;
        for (int i = 0; i < n; i++) { if (i > 0) { float a = Blask.X[i] - Blask.X[i - 1], b = Blask.Y[i] - Blask.Y[i - 1], c = Blask.Z[i] - Blask.Z[i - 1]; u += Mth.sqrt(a * a + b * b + c * c) / us; } Blask.U[i] = u; }
        for (int i = 0; i < n - 1; i++) {
            int j = i + 1;
            if (!tu(Blask.X[i] + Blask.X[j] - 2 * sx, Blask.Z[i] + Blask.Z[j] - 2 * sz)) continue;
            float a = Blask.S[i], b = Blask.S[j], pa = a / 32, pb = b / 32, qa = a * px, qb = b * px;
            w(Blask.X[i] - Blask.BX[i] * qa, Blask.Y[i] - Blask.BY[i] * qa, Blask.Z[i] - Blask.BZ[i] * qa, Blask.U[i], -a, Blask.W[i], pa); w(Blask.X[j] - Blask.BX[j] * qb, Blask.Y[j] - Blask.BY[j] * qb, Blask.Z[j] - Blask.BZ[j] * qb, Blask.U[j], -b, Blask.W[j], pb);
            w(Blask.X[j] + Blask.BX[j] * qb, Blask.Y[j] + Blask.BY[j] * qb, Blask.Z[j] + Blask.BZ[j] * qb, Blask.U[j], b, Blask.W[j], pb); w(Blask.X[i] + Blask.BX[i] * qa, Blask.Y[i] + Blask.BY[i] * qa, Blask.Z[i] + Blask.BZ[i] * qa, Blask.U[i], a, Blask.W[i], pa);
        }
    }
    private static final int[] SZ = {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 4, 3, 5, 7, 3, 5, 1, 3, 16, 16, 16, 16, 9, 9, 9, 7, 9, 9, 9, 7, 7}, WY = {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 3, 3, 4, 7, 2, 5, 1, 3, 9, 9, 9, 9, 9, 11, 12, 10, 5, 5, 5, 4, 4};
    private static final int PLATEK = 16, KWIAT = 19, OKO = 24, CZASZKA = 28, DUCH = 30, KAMIEN = 31, OCZKO = 32, SKOSNE = 35;
    /** Obrazek przodem do patrzącego. odcien .5 to bez zmian, widac 0..1. */
    private static void obrazek(int ktory, float x, float y, float z, float roz, float odcien, float widac) {
        if (widac <= 0 || !tu(x, z) || !miejsce(1)) return;
        farba(5, ktory, k1, k2);
        float l = odchyl(y), X = sx + x * skala + lx * l, Y = sy + y, Z = sz + z * skala + lz * l, a = SZ[ktory] * px * roz / 2, b = WY[ktory] * px * roz / 2; int s = SZ[ktory], d = 16 - WY[ktory];
        var p = Blask.prawo; var g = Blask.gora;
        w(X - p.x * a - g.x * b, Y - p.y * a - g.y * b, Z - p.z * a - g.z * b, 0, d, odcien, widac); w(X + p.x * a - g.x * b, Y + p.y * a - g.y * b, Z + p.z * a - g.z * b, s, d, odcien, widac);
        w(X + p.x * a + g.x * b, Y + p.y * a + g.y * b, Z + p.z * a + g.z * b, s, 16, odcien, widac); w(X - p.x * a + g.x * b, Y - p.y * a + g.y * b, Z - p.z * a + g.z * b, 0, 16, odcien, widac);
    }
    /** Obrazek, który naprawdę obraca się w locie. */
    private static void lotka(int ktory, float x, float y, float z, float roz, float a, float b, float widac) {
        if (widac <= 0 || !tu(x, z) || !miejsce(1)) return;
        float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b), s = SZ[ktory] * px * roz / 2, t = WY[ktory] * px * roz / 2, l = odchyl(y), X = sx + x * skala + lx * l, Y = sy + y, Z = sz + z * skala + lz * l;
        // osie płatka: jedna w bok, druga przechyla się w górę i w dół; od przechyłu zależy odcień
        float ax = ca * s, az = sa * s, ay = sb * .35f * s, bx = -sa * cb * t, by = sb * t, bz = ca * cb * t; int d = 16 - WY[ktory];
        farba(5, ktory, k1, k2);
        float od = .5f + (cb > .25f ? .125f : cb < -.45f ? -.125f : 0);
        w(X - ax - bx, Y - ay - by, Z - az - bz, 0, d, od, widac); w(X + ax - bx, Y + ay - by, Z + az - bz, SZ[ktory], d, od, widac); w(X + ax + bx, Y + ay + by, Z + az + bz, SZ[ktory], 16, od, widac); w(X - ax + bx, Y - ay + by, Z - az + bz, 0, 16, od, widac);
    }
    private static void piksel(float x, float y, float z, float roz, float odcien, float widac) {
        if (widac <= .02f || !tu(x, z) || !miejsce(1)) return;
        farba(6, 0, k1, k2);
        float l = odchyl(y), X = sx + x * skala + lx * l, Y = sy + y, Z = sz + z * skala + lz * l, a = px * roz / 2; var p = Blask.prawo; var g = Blask.gora; float o = odcien / 10 + .01f;
        w(X - (p.x + g.x) * a, Y - (p.y + g.y) * a, Z - (p.z + g.z) * a, 0, 0, o, widac); w(X + (p.x - g.x) * a, Y + (p.y - g.y) * a, Z + (p.z - g.z) * a, 1, 0, o, widac);
        w(X + (p.x + g.x) * a, Y + (p.y + g.y) * a, Z + (p.z + g.z) * a, 1, 1, o, widac); w(X - (p.x - g.x) * a, Y - (p.y - g.y) * a, Z - (p.z - g.z) * a, 0, 1, o, widac);
    }
    /** Pionowy snop światła o połowie szerokości s pikseli. */
    private static void snop(int ziarno, float x, float z, float s, int wys) {
        if (!tu(x, z) || !miejsce(1)) return;
        farba(9, ziarno, k1, k2);
        float X = sx + x * skala, Z = sz + z * skala, d = Math.max(.05f, Mth.sqrt(X * X + Z * Z)), a = -Z / d * s * px, b = X / d * s * px, h = wys * px, l = odchyl(h), wi = wys / 64f, pa = s / 32;
        w(X - a, sy, Z - b, 0, 0, wi, pa); w(X + a, sy, Z + b, 2 * s, 0, wi, pa); w(X + a + lx * l, sy + h, Z + b + lz * l, 2 * s, wys, wi, pa); w(X - a + lx * l, sy + h, Z - b + lz * l, 0, wys, wi, pa);
    }
    /** Poświata za postacią. */
    private static void poswiata(float y, float r, float moc) {
        if (!miejsce(1)) return;
        farba(10, 0, Styl.alfa(k1, moc), k2);
        float d = Math.max(.4f, Mth.sqrt(sx * sx + sz * sz)), od = .55f / d, X = sx * (1 + od), Y = sy + y, Z = sz * (1 + od), pa = r / px / 64; var p = Blask.prawo; var g = Blask.gora;
        w(X - (p.x + g.x) * r, Y - (p.y + g.y) * r, Z - (p.z + g.z) * r, -1, -1, 0, pa); w(X + (p.x - g.x) * r, Y + (p.y - g.y) * r, Z + (p.z - g.z) * r, 1, -1, 0, pa);
        w(X + (p.x + g.x) * r, Y + (p.y + g.y) * r, Z + (p.z + g.z) * r, 1, 1, 0, pa); w(X - (p.x - g.x) * r, Y - (p.y - g.y) * r, Z - (p.z - g.z) * r, -1, 1, 0, pa);
    }
    private static final int[] SCIANY = {1, 3, 2, 0, 6, 7, 5, 4, 4, 5, 1, 0, 3, 7, 6, 2, 2, 6, 4, 0, 5, 7, 3, 1};
    /** Obraz na ziemi pod stopami; układa się na schodkach. Środek trzyma się siatki pikseli świata. */
    private static void ziemia(int rodzaj, double x, double y, double z, float r, float moc) {
        if (D.remaining() < 24 * BAJTY) return;
        double g = px; float X = (float) (Math.floor(x / g) * g - Blask.kx), Y = (float) (y - Blask.ky), Z = (float) (Math.floor(z / g) * g - Blask.kz); r *= skala;
        int k = Styl.alfa(k1, moc), kk = k & 0xFF00FF00 | (k & 0xFF) << 16 | k >> 16 & 0xFF, d = Blask.kolor565(k2), hh = Mth.clamp(Math.round(1.1f * 16), 1, 255); short pa = (short) (Mth.clamp(px * 16 / 4, 0, 1) * 32767);
        for (int i : SCIANY) D.putFloat(X).putFloat(Y).putFloat(Z).putInt(kk).putFloat(r).putFloat(hh * 8 + i).putShort((short) (rodzaj | 7 << 6)).putShort((short) 0).putShort(pa).putShort((short) d);
    }

    // ------------------------------------------------------------------ klatka
    /** Miejsce stóp w świecie, ruch przez jeden takt gry i czas od poprzedniej klatki. */
    static void dodaj(double x, double y, double z, double vx, double vz, float dt, boolean oczy) {
        Ubior u = Moduly.AURA;
        String co = u.co();
        if (co == null || oczy && !Moduly.AURA_OCZY.v) return;
        float tl = 1 - (float) Math.exp(-dt * 6);
        pedX = Mth.lerp(tl, pedX, Mth.clamp((float) vx * 20, -12, 12)); pedZ = Mth.lerp(tl, pedZ, Mth.clamp((float) vz * 20, -12, 12));
        lx = -pedX * .045f; lz = -pedZ * .045f;
        T = (T + dt * u.tempo.f() / 100) % 10000; skala = u.rozm.f() / 100; ile = Moduly.AURA_ILE.f() / 100 * Moduly.EFEKTY_ILE.f() / 100; px = 1 / 16f;
        y += u.wys.f() / 16;
        sx = (float) (x - Blask.kx); sy = (float) (y - Blask.ky); sz = (float) (z - Blask.kz);
        int[] k = KOLORY[nrAury(co)];
        k1 = u.barwaWl.v ? 0xFF000000 | u.barwa.kolor() : k[0]; k2 = u.blaskWl.v ? 0xFF000000 | u.blask.kolor() : u.barwaWl.v ? Blask.brzeg(k1) : k[1];
        float j = u.jasn.f() / 100;
        k1 = Styl.miks(0xFF000000, k1, j) | 0xFF000000; k2 = Styl.miks(0xFF000000, k2, j) | 0xFF000000;
        switch (nrAury(co)) {
            case 0 -> { ziemia(0, x, y, z, 2.1f, 1); for (pol = 0; pol < 2; pol++) ogien(oczy); }
            case 1 -> { ziemia(1, x, y, z, 1.75f, 1); for (pol = 0; pol < 2; pol++) cien(oczy); }
            case 2 -> { ziemia(2, x, y, z, 1.9f, 1); for (pol = 0; pol < 2; pol++) runy(oczy); }
            case 3 -> { ziemia(3, x, y, z, 1.9f, 1); for (pol = 0; pol < 2; pol++) dusze(oczy); }
            case 4 -> { ziemia(4, x, y, z, 2.0f, 1); for (pol = 0; pol < 2; pol++) wisnia(oczy); }
            default -> { ziemia(5, x, y, z, 2.0f, 1); for (pol = 0; pol < 2; pol++) burza(oczy); }
        }
    }
    public static final String[] ID = {"ogien", "cien", "runy", "dusze", "wisnia", "burza"};
    /** Główny kolor i kolor brzegu każdej aury. */
    private static final int[][] KOLORY = {{0xFFFFC22A, 0xFFE8480F}, {0xFFF2CB2E, 0xFF7A3FD0}, {0xFFFFD24A, 0xFFC26A10}, {0xFF55E8F2, 0xFF1573C8}, {0xFFFFA6D0, 0xFFD9538F}, {0xFF6FC8FF, 0xFF2F48E8}};
    private static int nrAury(String co) { for (int i = 0; i < ID.length; i++) if (ID[i].equals(co)) return i; return 0; }
    private static int n(int ile0) { return Math.round(ile0 * ile); }

    // ------------------------------------------------------------------ ogień
    private static void ogien(boolean oczy) {
        if (pol == 0 && !oczy) poswiata(1.05f, 2.0f, .50f);
        if (pol == 0) { sciana(0, 3, .98f, 0, oczy ? 13 : 46, 8, T * .05f, 0, 0, .34f, oczy ? .34f : .98f); sciana(0, 11, .66f, 0, oczy ? 13 : 38, 8, -T * .09f, 0, 0, .34f, oczy ? .34f : .90f); }
        if (!oczy) jezyki(4, 2.35f, 4.6f, 2.5f);
        if (pol == 1) { sciana(0, 11, .66f, 0, oczy ? 13 : 38, 8, -T * .09f, 0, 0, .30f, .90f); sciana(0, 3, .98f, 0, oczy ? 13 : 46, 8, T * .05f, 0, 0, .27f, .98f); }
        iskry(oczy, 70);
    }
    /** Cienkie ogniste wstęgi, które owijają się wokół postaci od stóp aż nad głowę. */
    private static void jezyki(int ilu, float wys, float skret, float szer) {
        for (int i = 0; i < ilu; i++) {
            int m = 28; float gl = ulam(T * .55f + i / (float) ilu), f = T * 1.2f + i * Mth.TWO_PI / ilu * 1.7f;
            for (int q = 0; q < m; q++) {
                float u = q / (m - 1f), g = gl * 1.55f - u * .55f, y = wys * Math.max(0, g), a = f + g * skret, r = .74f + .22f * Mth.sin(Mth.PI * Mth.clamp(g, 0, 1) * .9f + .2f), wid = Mth.clamp(g * 8, 0, 1) * Mth.clamp((1.12f - g) * 5, 0, 1);
                punkt(q, Mth.cos(a) * r, y, Mth.sin(a) * r, szer * wid * (1 - .75f * u) * Math.min(1, .35f + u * 6), u * .9f + (1 - wid) * .5f);
            }
            farba(1, 100 + i * 37, k1, k2); wstega(m);
        }
    }
    private static void iskry(boolean oczy, int ilu) {
        for (int i = 0, m = n(ilu); i < m; i++) {
            float t = ulam(h(i, 1) + T * (.34f + .42f * h(i, 2))), a = h(i, 3) * Mth.TWO_PI + T * .9f + t * 2.2f, r = .55f + .62f * h(i, 4) + .10f * Mth.sin(T * 3 + i), y = t * (oczy ? .5f : 3.1f), w = 1 - t;
            piksel(Mth.cos(a) * r, y, Mth.sin(a) * r, w > .6f ? 1.5f : 1, w > .75f ? 4 : w > .4f ? 3 : 2, Math.min(1, w * 2.2f));
        }
    }

    // ------------------------------------------------------------------ cień z okiem
    private static void cien(boolean oczy) {
        if (pol == 0) {
            if (!oczy) {
                float bujaj = .06f * Mth.sin(T * 1.1f); zaPlecami(11, -.12f + bujaj, .98f, .75f, 1);
                float ok = ulam(T / 5.2f), o = Math.min(ok, 1 - ok) * 5.2f; int kl = o < .07f ? 3 : o < .13f ? 2 : o < .20f ? 1 : 0;
                float d = Math.max(.4f, Mth.sqrt(sx * sx + sz * sz)), tt = (float) Math.floor(Blask.czas * 12) / 12;
                float ucieka = (Math.round(1.2f * Mth.sin(T * .8f)) - (float) Math.floor(1.6f * Mth.sin(21 * .17f - tt * 2.1f) * .84f + 1.4f * Mth.sin(21 * .31f + tt * 1.4f) + .5f)) * px, y = (64 - 21.5f) * px * .98f - .12f + bujaj, wst = odchyl(64 * px * .98f) * .5f * 42.5f / 64 - odchyl(y);
                obrazek(OKO + kl, (sx / d * .70f - sz / d * ucieka + lx * wst) / skala, y, (sz / d * .70f + sx / d * ucieka + lz * wst) / skala, .92f, .5f, 1);
            }
            sciana(2, 5, 1.0f, 0, oczy ? 12 : 34, 6, T * .03f, 0, 0, .32f, oczy ? .32f : .95f); macki(oczy);
        } else { macki(oczy); sciana(2, 5, 1.0f, 0, oczy ? 12 : 34, 6, T * .03f, 0, 0, .27f, .95f); }
        if (oczy) return;
        // małe oczy otwierają się w dymie przy ziemi i zamykają
        for (int i = 0; i < 8; i++) {
            float okres = 2.6f + h(i, 5) * 2.6f, f = ulam(T / okres + h(i, 6)) * 1.35f, a = i * Mth.TWO_PI / 8 + T * .13f + .3f * h(i, 7), r = 1.04f + .16f * h(i, 8), y = .16f + .62f * h(i, 9);
            if (f > 1) continue;
            float o = Math.min(f, 1 - f) * okres; obrazek(OCZKO + (o < .07f ? 2 : o < .14f ? 1 : 0), Mth.cos(a) * r, y, Mth.sin(a) * r, .62f + .30f * h(i, 10), .5f, 1);
        }
        for (int i = 0, m = n(40); i < m; i++) {
            float t = ulam(h(i, 1) + T * (.20f + .22f * h(i, 2))), a = h(i, 3) * Mth.TWO_PI - T * .5f - t * 1.7f, r = .75f + .55f * h(i, 4);
            piksel(Mth.cos(a) * r, t * 2.8f, Mth.sin(a) * r, 1 + 1.6f * (1 - t), i % 6 == 0 ? 3 : i % 2 == 0 ? 1 : 0, Math.min(1, (1 - t) * 2));
        }
    }
    private static void macki(boolean oczy) {
        int ilu = 8;
        for (int i = 0; i < ilu; i++) {
            int m = 24; float a0 = i * Mth.TWO_PI / ilu + T * .08f + .3f * h(i, 11), wys = (oczy ? .4f : .85f + .75f * h(i, 12)) * (.92f + .08f * Mth.sin(T * 1.4f + i)), kier = (i & 1) == 0 ? 1 : -1, zaw = .35f + .5f * h(i, 13);
            for (int q = 0; q < m; q++) {
                float u = q / (m - 1f), kon = Math.max(0, u - .58f) / .42f, kr = kon * (4.4f + .6f * Mth.sin(T * 1.5f + i)), a = a0 + kier * (u * zaw + .16f * Mth.sin(T * 1.9f - u * 4.2f + i * 1.7f) * u) + kier * .16f * kon * (1 - Mth.cos(kr));
                float r = 1.16f + .24f * Mth.sin(Mth.PI * .8f * u) + .10f * u * Mth.sin(T * 1.1f + i * 2.3f), y = Math.min(u, .72f) / .72f * wys + .19f * Mth.sin(kr) * Math.min(1, kon * 2);
                punkt(q, Mth.cos(a) * r, y, Mth.sin(a) * r, .9f + 1.9f * (1 - u) + (u < .1f ? 1.4f * (1 - u * 10) : 0), u);
            }
            farba(3, 300 + i * 29, k1, k2); wstega(m);
        }
    }

    // ------------------------------------------------------------------ runy
    private static void runy(boolean oczy) {
        if (pol == 0 && !oczy) poswiata(1.05f, 1.75f, .34f);
        for (int i = 0; i < 6; i++) { float a = i * Mth.TWO_PI / 6 + T * .22f; snop(i * 31, Mth.cos(a) * 1.62f, Mth.sin(a) * 1.62f, 1.5f, oczy ? 8 : 20 + Math.round(8 * Mth.sin(T * 1.7f + i * 2.1f))); }
        if (!oczy) {
            sciana(4, 40, .98f, .24f + .05f * Mth.sin(T * 1.2f), 9, 9, T * .075f, .20f, T * .5f, 1, 1);
            sciana(4, 90, .80f, .86f + .06f * Mth.sin(T * 1.2f + 1.4f), 9, 9, -T * .10f, .34f, T * .5f + 2.6f, 1, 1);
            for (int i = 0; i < 7; i++) { float a = i * Mth.TWO_PI / 7 - T * .55f; kamien(i * 5 % 16, Mth.cos(a) * 1.42f, 1.18f + .16f * Mth.sin(T * 1.6f + i * 1.8f), Mth.sin(a) * 1.36f, a, .16f * Mth.sin(T * 1.3f + i)); }
        }
        for (int i = 0, m = n(46); i < m; i++) { float t = ulam(h(i, 21) + T * (.30f + .3f * h(i, 22))), a = h(i, 23) * Mth.TWO_PI - T * .6f, r = .5f + 1.2f * h(i, 24); piksel(Mth.cos(a) * r, t * (oczy ? .4f : 2.6f), Mth.sin(a) * r, 1, i % 3 == 0 ? 4 : 3, Math.min(1, (1 - t) * 1.6f)); }
    }

    // ------------------------------------------------------------------ dusze
    private static void dusze(boolean oczy) {
        if (pol == 0) { if (!oczy) poswiata(.95f, 1.9f, .42f); sciana(0, 21, .94f, 0, oczy ? 11 : 36, 8, -T * .05f, 0, 0, .30f, oczy ? .30f : .88f); }
        if (!oczy) for (int i = 0; i < 5; i++) { // czaszki z ogonem ognia, każda na własnym torze
            int m = 26; float f = T * 2.0f + i * Mth.TWO_PI * .4f, ys = .45f + .40f * i;
            for (int q = 0; q < m; q++) {
                float u = q / (m - 1f), a = f - u * 1.9f, r = tor(a, i), y = ys + .26f * Mth.sin(a + i * 1.9f) + .05f * u * Mth.sin(T * 9 + u * 10);
                punkt(q, Mth.cos(a) * r, y, Mth.sin(a) * r, 3.9f * (1 - .85f * u) * Math.min(1, .7f + u * 5), u);
            }
            farba(1, 200 + i * 41, k1, k2); wstega(m);
            float a = f + .07f, r = tor(a, i); obrazek(CZASZKA + (Mth.sin(T * 5 + i * 2) > .55f ? 1 : 0), Mth.cos(a) * r, ys + .26f * Mth.sin(a + i * 1.9f), Mth.sin(a) * r, .82f, .5f, 1);
        }
        if (pol == 1) sciana(0, 21, .94f, 0, oczy ? 11 : 36, 8, -T * .05f, 0, 0, .26f, .88f);
        for (int i = 0, m = n(12); i < m; i++) { // duchy wychodzą z ziemi
            float t = ulam(h(i, 1) + T * (.15f + .10f * h(i, 2))), a = h(i, 3) * Mth.TWO_PI + T * .25f + .5f * Mth.sin(t * 6 + i), r = 1.05f + .55f * h(i, 4);
            obrazek(DUCH, Mth.cos(a) * r, .10f + t * (oczy ? .4f : 2.5f), Mth.sin(a) * r, .55f + .30f * h(i, 5), .5f - .125f * (t > .5f ? 1 : 0), .8f * Math.min(1, Math.min(t * 6, (1 - t) * 1.7f)));
        }
        iskry(oczy, 44);
    }
    private static float tor(float a, int i) { return 1.12f + .12f * Mth.sin(a * 2 + i); }

    // ------------------------------------------------------------------ wiśnie
    private static void wisnia(boolean oczy) {
        if (pol == 0 && !oczy) poswiata(1.05f, 1.8f, .30f);
        if (!oczy) for (int i = 0; i < 6; i++) { // widać wiatr, który niesie płatki
            int m = 24; float f = T * 3.0f + i * Mth.TWO_PI / 6 * 2, y0 = .15f + .40f * i;
            for (int q = 0; q < m; q++) { float u = q / (m - 1f), a = f - u * 2.3f, y = y0 + .30f * (1 - u) + .08f * Mth.sin(T + i); punkt(q, Mth.cos(a) * lej(y), y, Mth.sin(a) * lej(y), 1.1f, u); }
            farba(7, i * 53, k1, k2); wstega(m);
        }
        for (int i = 0, m = n(oczy ? 60 : 250); i < m; i++) { // dwa ramiona wiru i luźne płatki
            float t = ulam(h(i, 1) + T * (.13f + .05f * h(i, 2))), luz = h(i, 4); boolean ramie = i % 4 != 0;
            float y = t * (oczy ? .5f : 2.75f), a = (ramie ? (i & 1) * Mth.PI + (h(i, 3) - .5f) * .95f : h(i, 3) * Mth.TWO_PI) + T * 1.8f + t * 5.0f, r = lej(y) * (ramie ? .90f + .26f * luz : .70f + .85f * luz);
            float wid = Math.min(1, Math.min(t * 9, (1 - t) * 4)); int co = i % 17 == 0 ? KWIAT : PLATEK + i % 3;
            lotka(co, Mth.cos(a) * r, y, Mth.sin(a) * r, co == KWIAT ? .62f : .55f + .35f * h(i, 5), T * (1.5f + 2 * h(i, 6)) + i, .9f * Mth.sin(T * (2.2f + 2.4f * h(i, 7)) + i * 2.4f) + .5f, wid);
        }
        for (int i = 0, m = n(30); i < m; i++) { float a = h(i, 31) * Mth.TWO_PI + T * (.5f + .3f * h(i, 32)), r = .9f + .95f * h(i, 33); lotka(PLATEK + i % 3, Mth.cos(a) * r, .04f + .03f * Mth.sin(T * 2 + i), Mth.sin(a) * r, .7f, a * 2 + i, .2f * Mth.sin(T * 3 + i), 1); }
    }
    private static float lej(float y) { return .80f + .10f * y + .08f * y * y; }

    // ------------------------------------------------------------------ burza
    private static final float GROM = 1.5f;
    private static void burza(boolean oczy) {
        int g = (int) (T / GROM); float od = T - g * GROM; boolean blysk = od < .07f || od > .12f && od < .20f;
        if (pol == 0) { if (!oczy) { poswiata(1.1f, 2.0f, blysk ? .75f : .32f); sciana(2, 55, 1.12f, 0, 50, 6, T * .07f, 0, 0, .15f, .98f); } sciana(2, 9, .92f, 0, oczy ? 11 : 36, 6, -T * .10f, 0, 0, .34f, oczy ? .34f : .95f); }
        for (int i = 0; i < 12; i++) {
            float ok = .13f + .10f * h(i, 1); int kl = (int) (T / ok + i * 3.7f); float f = ulam(T / ok + i * 3.7f);
            if (h(kl, 40 + i) < .32f || f > .80f) continue;
            float a = h(kl, 50 + i) * Mth.TWO_PI, znak = h(kl, 60 + i) > .5f ? 1 : -1;
            if (i < 5 && !oczy) { float y = 1.9f * h(kl, 61 + i); blyskawica(kl * 7 + i, a, a + znak * (.8f + 1.1f * h(kl, 62 + i)), .56f, .62f, y, Mth.clamp(y + (h(kl, 63 + i) - .5f) * 1.6f, .1f, 2.1f), 11, .13f, 3.2f, true); } // po ciele
            else if (i < 9 && !oczy) blyskawica(kl * 7 + i, a, a + znak * (.3f + .5f * h(kl, 62 + i)), 1.12f, .66f, .05f, .8f + 1.3f * h(kl, 63 + i), 12, .14f, 3.6f, true); // z ziemi w górę
            else blyskawica(kl * 7 + i, a, a + znak * (.7f + .9f * h(kl, 62 + i)), 1.05f, 1.35f, .06f, .10f, 11, .15f, 3.2f, false); // po ziemi
        }
        if (!oczy && blysk) { // grom z nieba obok postaci
            float a = h(g, 5) * Mth.TWO_PI, r = 1.25f; blyskawica(g * 13 + (od > .1f ? 1 : 0), a, a + .1f, r + .5f, r, 6.5f, 0, 26, .30f, 6.5f, true);
        }
        if (pol == 1) { sciana(2, 9, .92f, 0, oczy ? 11 : 36, 6, -T * .10f, 0, 0, .24f, .95f); if (!oczy) sciana(2, 55, 1.12f, 0, 50, 6, T * .07f, 0, 0, .15f, .98f); }
        for (int i = 0, m = n(44); i < m; i++) {
            float t = ulam(h(i, 1) + T * (.8f + .9f * h(i, 2))), a = h(i, 3) * Mth.TWO_PI + T * 2.2f, r = .62f + .70f * h(i, 4) + t * .25f;
            piksel(Mth.cos(a) * r, h(i, 5) * (oczy ? .4f : 2.0f) + t * .35f, Mth.sin(a) * r, 1, t < .4f ? 4 : 3, 1 - t);
        }
    }
    private static void blyskawica(int z, float a, float b, float r0, float r1, float y0, float y1, int m, float skok, float szer, boolean galezie) {
        for (int q = 0; q < m; q++) {
            float u = q / (m - 1f), s = q == 0 || q == m - 1 ? 0 : skok, k = Mth.lerp(u, a, b) + (h(z, q) - .5f) * s * 2, r = Mth.lerp(u, r0, r1) + (h(z, q + 40) - .5f) * s * 1.3f;
            punkt(q, Mth.cos(k) * r, Math.max(.02f, Mth.lerp(u, y0, y1) + (h(z, q + 80) - .5f) * s * 1.6f), Mth.sin(k) * r, szer, u);
        }
        farba(8, z, k1, k2); wstega(m);
        if (galezie) for (int j = 0; j < (m > 20 ? 3 : 1); j++) {
            float u = .25f + .5f * h(z, 200 + j), zn = h(z, 210 + j) > .5f ? 1 : -1; float k = Mth.lerp(u, a, b), r = Mth.lerp(u, r0, r1), y = Mth.lerp(u, y0, y1), dl = skok * 2.2f;
            blyskawica(z * 3 + j + 1, k, k + zn * dl * 1.3f / r, r, r + dl * .3f, y, Math.max(.05f, y + (y1 > y0 ? dl : -dl)), 6, skok * .6f, szer * .6f, false);
        }
    }

    // ------------------------------------------------------------------ karta graficzna
    static int wyslij() {
        czw = B.position() / (4 * BAJTY); dek = D.position() / (4 * BAJTY);
        if (czw + dek == 0) return 0;
        nr = (nr + 1) % 3;
        if (KARTA[nr] == null) { int i = nr; KARTA[nr] = RenderSystem.getDevice().createBuffer(() -> "Licho: aura " + i, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, ZIEM + B.capacity()); }
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        D.flip(); B.flip();
        if (dek > 0) c.writeToBuffer(KARTA[nr].slice(0, D.remaining()), D);
        if (czw > 0) c.writeToBuffer(KARTA[nr].slice(ZIEM, B.remaining()), B);
        return Math.max(czw, dek);
    }
    static void pokaz(CommandEncoder c, GpuBufferSlice u, GpuBuffer indeksy, VertexFormat.IndexType typ) {
        if (czw + dek == 0) return;
        RenderTarget e = MC.getMainRenderTarget();
        var obraz = MC.getTextureManager().getTexture(OBRAZ).getTextureView();
        if (dek > 0) try (RenderPass r = c.createRenderPass(() -> "Licho: ziemia pod aurą", e.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(ZIEMIA); RenderSystem.bindDefaultUniforms(r); r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", e.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.setVertexBuffer(0, KARTA[nr]); r.setIndexBuffer(indeksy, typ); r.drawIndexed(0, 0, dek * 6, 1);
        }
        if (czw > 0) try (RenderPass r = c.createRenderPass(() -> "Licho: aura", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            r.setPipeline(ZWYKLA); RenderSystem.bindDefaultUniforms(r); r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", obraz, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.setVertexBuffer(0, KARTA[nr]); r.setIndexBuffer(indeksy, typ); r.drawIndexed(ZIEM / BAJTY, 0, czw * 6, 1);
        }
    }
}
