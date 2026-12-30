package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import pl.licho.Styl;

/** Światło, ogień, dym, płatki i kryształy do zabójstw i małych aur. Wszystko idzie do karty jednym poleceniem. */
final class Duszki {
    /** Co rysować. Obrazki z arkusza czastki.png mają numery od ISKRA w górę. */
    static final int OGIEN = 0, DYM = 1, WYBUCH = 2, BLASK = 3, SMUGA = 4, BANKA = 5, KRYSZTAL = 6, LUK = 7, ISKRA = 10, SNIEG = 11, RUNA = 13, NUTA = 19, LISC = 21, SERCE = 23, PLATEK = 24, PIORO = 26;
    private static final int ZWYKLY = 0, PLOMIEN = 1, CHMURA = 2, SCIANA = 3, WSTEGA = 4, KULA = 5, KRAG = 6, ZORZA = 7, BANIEC = 8, ZACMIENIE = 9;

    static final class D {
        double x, y, z, sx, sz, ziem;
        float vx, vy, vz, t, zyje, roz, roz2, graw, opor, wir, kat, vkat, faza, om, r, rv, ko, moc, wej, swieci, ogon, rdzen, czeka, mruga;
        int co, kol, kol2;
        boolean gracz, krazy, odbija, lata;
        /** Krąży wokół punktu zamiast lecieć prosto. */
        D wokol(double ox, double oz, float promien, float kat, float szybkosc, float zmiana) { krazy = true; sx = ox; sz = oz; r = promien; ko = kat; om = szybkosc; rv = zmiana; x = ox + Mth.cos(kat) * promien; z = oz + Mth.sin(kat) * promien; return this; }
        D ciezar(float g, float o) { graw = g; opor = o; return this; }
        /** Barwa na końcu życia albo na ogonie. */
        D do_(int k) { kol2 = k; return this; }
        D urosnie(float n) { roz2 = roz * n; return this; }
        D wir(float n) { wir = n; return this; }
        D swieci(float n) { swieci = n; return this; }
        D moc(float n) { moc = n; return this; }
        D wejscie(float n) { wej = n; return this; }
        D ogon(float sek, float bialego) { ogon = sek; rdzen = bialego; return this; }
        D mruga(float n) { mruga = n; return this; }
        /** Stoi w miejscu tyle sekund, potem rusza. */
        D czeka(float n) { czeka = n; zyje += n; return this; }
        /** Koziołkuje w powietrzu jak płatek. */
        D lata() { lata = true; return this; }
        D od(float sek) { t = -sek; return this; }
        D ziemia(double y0) { ziem = y0; odbija = true; return this; }
    }
    private static final int MAKS = 2200;
    private static D[] T = pusta();
    private static int ile;
    private static double gx, gy, gz;
    private static boolean jestGracz;
    private static D[] pusta() { D[] d = new D[MAKS]; for (int i = 0; i < MAKS; i++) d[i] = new D(); return d; }
    private Duszki() { }
    static boolean jest() { return ile > 0; }
    static void wyczysc() { ile = 0; }

    static D nowy(int co, double x, double y, double z, float vx, float vy, float vz, float zyje, float roz, int kol) {
        D d = ile < MAKS ? T[ile++] : T[(int) (Iskry.los() * MAKS)];
        d.co = co; d.x = x; d.y = y; d.z = z; d.vx = vx; d.vy = vy; d.vz = vz; d.t = 0; d.zyje = zyje; d.roz = d.roz2 = roz; d.kol = d.kol2 = kol; d.graw = d.opor = d.wir = d.kat = d.vkat = d.czeka = d.mruga = 0; d.faza = Iskry.los(); d.moc = 1; d.wej = .08f; d.ogon = .14f; d.rdzen = .8f;
        d.swieci = co == OGIEN || co == ISKRA || co == RUNA ? 1 : co == SNIEG ? .6f : 0; d.gracz = d.krazy = d.odbija = d.lata = false;
        return d;
    }
    static void gracz(double x, double y, double z) { gx = x; gy = y; gz = z; jestGracz = true; }

    // ------------------------------------------------------------------ rysowanie
    private static final RenderPipeline POTOK = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/czastki")).withVertexShader(Styl.id("core/swiatlo")).withFragmentShader(Styl.id("core/czastki"))
        .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withDepthWrite(false).withCull(false).withVertexFormat(Blask.UKLAD, VertexFormat.Mode.QUADS).withSampler("Sampler0").build());
    private static final net.minecraft.resources.Identifier OBRAZ = Styl.id("textures/czastki.png");
    static void start() { }
    private static final int BAJTY = 32, CZW = 9000;
    private static final ByteBuffer B = ByteBuffer.allocateDirect(CZW * 4 * BAJTY).order(ByteOrder.nativeOrder());
    private static final GpuBuffer[] KARTA = new GpuBuffer[3];
    private static final long[] KOLEJ = new long[MAKS];
    private static int nr, czw, kol;
    private static short a1, a2, b1, b2;

    private static int mieszaj(int a, int b, float u) { return Math.round(Mth.lerp(u, a >> 16 & 255, b >> 16 & 255)) << 16 | Math.round(Mth.lerp(u, a >> 8 & 255, b >> 8 & 255)) << 8 | Math.round(Mth.lerp(u, a & 255, b & 255)); }
    private static void barwa(int k, float jasno, float moc) {
        int a = Mth.clamp(Math.round(moc * 255), 0, 255), r = Mth.clamp(Math.round((k >> 16 & 255) * jasno), 0, 255), g = Mth.clamp(Math.round((k >> 8 & 255) * jasno), 0, 255), b = Mth.clamp(Math.round((k & 255) * jasno), 0, 255);
        kol = a << 24 | b << 16 | g << 8 | r;
    }
    private static void rodzaj(int rodz, int ziarno, float wiek, float par, int k2) { a1 = (short) (rodz | (ziarno & 1023) << 6); a2 = (short) (Mth.clamp(wiek, 0, 1) * 32767); b1 = (short) (Mth.clamp(par, 0, 1) * 32767); b2 = (short) ((k2 >> 19 & 31) << 11 | (k2 >> 10 & 63) << 5 | (k2 >> 3 & 31)); }
    private static void w(float x, float y, float z, float u, float v) { B.putFloat(x).putFloat(y).putFloat(z).putInt(kol).putFloat(u).putFloat(v).putShort(a1).putShort(a2).putShort(b1).putShort(b2); }
    /** Prostokąt o środku x y z i osiach a, b; u0 v0 to lewy górny róg obrazka. */
    private static void kartka(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float u0, float v0, float u1, float v1) {
        if (B.remaining() < 4 * BAJTY) return;
        w(x - ax - bx, y - ay - by, z - az - bz, u0, v1); w(x + ax - bx, y + ay - by, z + az - bz, u1, v1); w(x + ax + bx, y + ay + by, z + az + bz, u1, v0); w(x - ax + bx, y - ay + by, z - az + bz, u0, v0);
    }
    private static void przodem(float x, float y, float z, float roz, float kat, float u0, float v0, float u1, float v1) {
        float h = roz / 2, c = kat == 0 ? h : Mth.cos(kat) * h, s = kat == 0 ? 0 : Mth.sin(kat) * h; var p = Blask.prawo; var g = Blask.gora;
        kartka(x, y, z, p.x * c + g.x * s, p.y * c + g.y * s, p.z * c + g.z * s, g.x * c - p.x * s, g.y * c - p.y * s, g.z * c - p.z * s, u0, v0, u1, v1);
    }
    private static float U(int co) { return co >= SERCE ? (co - SERCE) * .125f : (co - ISKRA) * .0625f; }
    private static float V0(int co) { return co >= SERCE ? 2 / 3f : .5f; }
    private static float V1(int co) { return co >= SERCE ? 1 : 2 / 3f; }
    private static float SZ(int co) { return co >= SERCE ? .125f : .0625f; }

    // --- rzeczy stawiane przez pokaz na jedną klatkę, miejsca w świecie
    static void zacmienie(double x, double y, double z, float roz, float u, float moc) {
        rodzaj(ZACMIENIE, 0, u, 0, 0xD63A84);
        barwa(0xFFAD38, 1, moc);
        przodem((float)(x - Blask.kx), (float)(y - Blask.ky), (float)(z - Blask.kz), roz, 0, -1, 1, 1, -1);
    }
    static void kula(double x, double y, double z, float roz, int k, float moc, float bialego) { rodzaj(KULA, 0, 0, bialego, 0); barwa(k, 1, moc); poswiata((float) (x - Blask.kx), (float) (y - Blask.ky), (float) (z - Blask.kz), roz); }
    /** Duża poświata stoi trochę bliżej patrzącego, żeby ziemia nie ucinała jej prostą kreską. Na ekranie ma tę samą wielkość. */
    private static void poswiata(float x, float y, float z, float roz) { float s = roz < .7f ? 1 : 1 - Math.min(.72f, roz * .42f / Math.max(.1f, Mth.sqrt(x * x + y * y + z * z))); przodem(x * s, y * s, z * s, roz * s, 0, -1, 1, 1, -1); }
    static void obraz(int co, double x, double y, double z, float roz, float kat, int k, float moc, float swieci) { rodzaj(ZWYKLY, 0, 0, swieci, 0); barwa(k, 1, moc); float u = U(co); przodem((float) (x - Blask.kx), (float) (y - Blask.ky), (float) (z - Blask.kz), roz, kat, u, V0(co), u + SZ(co), V1(co)); }
    /** Krąg w dowolnie ustawionej płaszczyźnie: osie a i b mają długość promienia. */
    static void krag(double x, double y, double z, float ax, float ay, float az, float bx, float by, float bz, float promien, float grub, int k, int k2, float moc) { rodzaj(KRAG, 7, promien, grub, k2); barwa(k, 1, moc); kartka((float) (x - Blask.kx), (float) (y - Blask.ky), (float) (z - Blask.kz), ax, ay, az, bx, by, bz, -1, 1, 1, -1); }
    static void kragPrzodem(double x, double y, double z, float roz, float promien, float grub, int k, int k2, float moc) { var p = Blask.prawo; var g = Blask.gora; krag(x, y, z, p.x * roz, p.y * roz, p.z * roz, g.x * roz, g.y * roz, g.z * roz, promien, grub, k, k2, moc); }
    /** Pióro albo inny duży obrazek od nasady w stronę d, szerokość wzdłuż s. */
    static void pioro(int co, double x, double y, double z, float dx, float dy, float dz, float sx, float sy, float sz, int k, float moc, float swieci) { rodzaj(ZWYKLY, 0, 0, swieci, 0); barwa(k, 1, moc); float u = U(co); kartka((float) (x - Blask.kx) + dx / 2, (float) (y - Blask.ky) + dy / 2, (float) (z - Blask.kz) + dz / 2, sx / 2, sy / 2, sz / 2, dx / 2, dy / 2, dz / 2, u, V0(co), u + SZ(co), V1(co)); }
    static final float[] PX = new float[40], PY = new float[40], PZ = new float[40];
    static void punkt(int i, double x, double y, double z) { PX[i] = (float) (x - Blask.kx); PY[i] = (float) (y - Blask.ky); PZ[i] = (float) (z - Blask.kz); }
    /** Wstęga światła przez n punktów, od ogona do głowy, zawsze przodem do patrzącego. */
    static void wstega(int n, float ogon, float glowa, int k, int k2, float moc, float bialego) {
        rodzaj(WSTEGA, 0, 0, bialego, k2);
        float ox = 0, oy = 0, oz = 0;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float tx = PX[b] - PX[a], ty = PY[b] - PY[a], tz = PZ[b] - PZ[a], sx = ty * PZ[i] - tz * PY[i], sy = tz * PX[i] - tx * PZ[i], sz = tx * PY[i] - ty * PX[i], l = Mth.sqrt(sx * sx + sy * sy + sz * sz), u = i / (n - 1f), g = Mth.lerp(u, ogon, glowa) / Math.max(l, 1e-5f);
            sx *= g; sy *= g; sz *= g;
            if (i > 0 && B.remaining() >= 4 * BAJTY) {
                float q = (i - 1) / (n - 1f);
                barwa(k, 1, moc * q); w(PX[i - 1] - ox, PY[i - 1] - oy, PZ[i - 1] - oz, -1, q); w(PX[i - 1] + ox, PY[i - 1] + oy, PZ[i - 1] + oz, 1, q);
                barwa(k, 1, moc * u); w(PX[i] + sx, PY[i] + sy, PZ[i] + sz, 1, u); w(PX[i] - sx, PY[i] - sy, PZ[i] - sz, -1, u);
            }
            ox = sx; oy = sy; oz = sz;
        }
    }
    /** Zasłona zorzy między dwoma punktami na dole i wysokością. */
    static void zorza(double x0, double z0, double x1, double z1, double y, float wys, float u0, float u1, int zi, float czas, int k, int k2, float moc, float moc1) {
        if (B.remaining() < 4 * BAJTY) return;
        rodzaj(ZORZA, zi, czas, 0, k2); barwa(k, 1, moc); float a = (float) (x0 - Blask.kx), b = (float) (z0 - Blask.kz), c = (float) (x1 - Blask.kx), d = (float) (z1 - Blask.kz), e = (float) (y - Blask.ky);
        w(a, e, b, u0, 0); w(a, e + wys, b, u0, 1); barwa(k, 1, moc1); w(c, e + wys, d, u1, 1); w(c, e, d, u1, 0);
    }
    /** Kryształ: graniastosłup z ostrym czubkiem. dol to grubość u podstawy względem ramienia, ramie to jego wysokość. */
    static void krysztal(double X, double Y, double Z, float dx, float dy, float dz, float dl, float gr, float dol, float ramie, float obrot, int k, int k2, float moc, float jasno, int zi) {
        float x = (float) (X - Blask.kx), y = (float) (Y - Blask.ky), z = (float) (Z - Blask.kz), ux = Math.abs(dy) > .9f ? 1 : 0, uy = ux == 1 ? 0 : 1, ex = dy * 0 - dz * uy, ey = dz * ux, ez = dx * uy - dy * ux, l = Mth.sqrt(ex * ex + ey * ey + ez * ez); ex /= l; ey /= l; ez /= l;
        float fx = dy * ez - dz * ey, fy = dz * ex - dx * ez, fz = dx * ey - dy * ex;
        for (int i = 0; i < 6 && B.remaining() >= 8 * BAJTY; i++) {
            float a = obrot + i * Mth.PI / 3, b = a + Mth.PI / 3, m = a + Mth.PI / 6, ca = Mth.cos(a) * gr, sa = Mth.sin(a) * gr, cb = Mth.cos(b) * gr, sb = Mth.sin(b) * gr, cm = Mth.cos(m), sm = Mth.sin(m), nx = ex * cm + fx * sm, ny = ey * cm + fy * sm, nz = ez * cm + fz * sm;
            float ax = ex * ca + fx * sa, ay = ey * ca + fy * sa, az = ez * ca + fz * sa, bx = ex * cb + fx * sb, by = ey * cb + fy * sb, bz = ez * cb + fz * sb, r = dl * ramie;
            swiatlo(nx, ny, nz, x, y, z, k, k2, moc, jasno, zi + i);
            w(x + ax * dol, y + ay * dol, z + az * dol, -1, 0); w(x + bx * dol, y + by * dol, z + bz * dol, 1, 0); w(x + dx * r + bx, y + dy * r + by, z + dz * r + bz, 1, .7f); w(x + dx * r + ax, y + dy * r + ay, z + dz * r + az, -1, .7f);
            swiatlo(nx * .8f + dx * .6f, ny * .8f + dy * .6f, nz * .8f + dz * .6f, x, y, z, k, k2, moc, jasno, zi + i);
            w(x + dx * r + ax, y + dy * r + ay, z + dz * r + az, -1, .7f); w(x + dx * r + bx, y + dy * r + by, z + dz * r + bz, 1, .7f); w(x + dx * dl, y + dy * dl, z + dz * dl, .1f, 1); w(x + dx * dl, y + dy * dl, z + dz * dl, -.1f, 1);
        }
    }
    private static void swiatlo(float nx, float ny, float nz, float x, float y, float z, int k, int k2, float moc, float jasno, int zi) {
        float l = Math.max(.01f, Mth.sqrt(x * x + y * y + z * z)), vx = -x / l, vy = -y / l, vz = -z / l, d = .5f + .5f * (nx * .4f + ny * .8f + nz * .3f), f = 1 - Math.abs(nx * vx + ny * vy + nz * vz), hx = vx + .4f, hy = vy + .8f, hz = vz + .3f, h = Mth.sqrt(hx * hx + hy * hy + hz * hz), s = Math.max(0, (nx * hx + ny * hy + nz * hz) / h);
        s *= s; s *= s; s *= s; s *= s; rodzaj(SCIANA, zi, 0, Math.min(1, f * f * .35f + s * .8f + jasno), k2); barwa(k, .4f + .7f * d, moc);
    }

    static void zacznij() { B.clear(); czw = 0; }
    static void dodaj(float dt) {
        int n = 0;
        for (int i = 0; i < ile; i++) {
            D d = T[i];
            d.t += dt;
            if (d.t >= d.zyje) { T[i--] = T[--ile]; T[ile] = d; continue; }
            if (d.t < 0) continue;
            if (d.t >= d.czeka) {
                if (d.wir > 0) { // zawirowania powietrza
                    float a = (float) (d.x % 1000), b = (float) d.y, c = (float) (d.z % 1000), q = d.t * 1.3f, m = d.wir * dt * 3.2f;
                    d.vx += (Mth.sin(b * 2.3f + q) + Mth.cos(c * 1.9f - q * .7f) * .8f + Mth.sin(b * 5.1f - c * 3 + q * 2) * .5f) * m; d.vy += (Mth.sin(c * 2.1f - q) + Mth.cos(a * 2.4f + q * .9f)) * .55f * m; d.vz += (Mth.sin(a * 2.2f + q * 1.1f) + Mth.cos(b * 1.8f + q) * .8f + Mth.sin(a * 4.7f + b * 3 - q * 2) * .5f) * m;
                }
                if (d.opor > 0) { float o = (float) Math.exp(-dt * d.opor); d.vx *= o; d.vy *= o; d.vz *= o; }
                d.vy -= d.graw * dt; d.y += d.vy * dt; d.kat += d.vkat * dt;
                if (d.krazy) { d.ko += d.om * dt; d.r = Math.max(0, d.r + d.rv * dt); d.x = d.sx + Mth.cos(d.ko) * d.r; d.z = d.sz + Mth.sin(d.ko) * d.r; }
                else { d.x += d.vx * dt; d.z += d.vz * dt; }
                if (d.odbija && d.y < d.ziem + .03 && d.vy < 0) { d.y = d.ziem + .03; d.vy = d.vy < -.8f ? -d.vy * .35f : 0; d.vx *= .5f; d.vz *= .5f; d.vkat *= .3f; }
            }
            if (d.gracz && !jestGracz) continue;
            float x = X(d), y = Y(d), z = Z(d), o = x * x + y * y + z * z;
            if (o < .3f) continue;
            // zwykłe rzeczy od najdalszej, a świecące na końcu, bo ich kolejność nic nie zmienia
            KOLEJ[n++] = (d.swieci >= 1 || d.co == BLASK || d.co == SMUGA || d.co == LUK ? 1L << 50 : 0) + ((long) Math.max(0, 4e6 - o * 200) << 12) + i;
        }
        Arrays.sort(KOLEJ, 0, n);
        for (int i = 0; i < n; i++) rysuj(T[(int) (KOLEJ[i] & 4095)]);
        jestGracz = false;
    }
    private static float X(D d) { return (float) (d.x - Blask.kx + (d.gracz ? gx : 0)); }
    private static float Y(D d) { return (float) (d.y - Blask.ky + (d.gracz ? gy : 0)); }
    private static float Z(D d) { return (float) (d.z - Blask.kz + (d.gracz ? gz : 0)); }

    private static void rysuj(D d) {
        float u = d.t / d.zyje, x = X(d), y = Y(d), z = Z(d), o = x * x + y * y + z * z, m = Mth.lerp(1 - (1 - u) * (1 - u), d.roz, d.roz2), gas = Math.min(1, (1 - u) * 2.2f);
        gas = gas * gas * (3 - 2 * gas) * Math.min(1, d.t / d.wej) * d.moc * Math.min(1, (o - .3f) * .8f);
        if (d.mruga > 0) gas *= .3f + .7f * (.5f + .5f * Mth.sin(d.t * d.mruga + d.faza * 40));
        int zi = (int) (d.faza * 1023), k = d.kol2 == d.kol || d.co <= WYBUCH || d.co == SMUGA || d.co == KRYSZTAL ? d.kol : mieszaj(d.kol, d.kol2, u);
        switch (d.co) {
            case OGIEN -> { float f = d.t * 15 + d.faza * 16; int q = (int) f; rodzaj(PLOMIEN, zi, f - q, d.swieci, d.kol2); barwa(d.kol, 1, gas); q &= 15; boolean lustro = zi % 2 == 0; przodem(x, y, z, m, d.kat, (q + (lustro ? 1 : 0)) / 16f, 0, (q + (lustro ? 0 : 1)) / 16f, 1 / 6f); }
            case DYM, WYBUCH -> { float f = u * 14.9f; int q = (int) f; rodzaj(CHMURA, zi, f - q, d.swieci, d.kol2); if (d.odbija) y = Math.max(y, (float) (d.ziem - Blask.ky) + m * (d.co == WYBUCH ? .36f : .3f)); barwa(d.kol, 1, d.moc * Math.min(1, (1 - u) * 1.7f) * Math.min(1, d.t / d.wej)); przodem(x, y, z, m, d.kat, q / 16f + .001f, d.co / 6f + .001f, (q + 1) / 16f - .001f, (d.co + 1) / 6f - .001f); }
            case BLASK -> { rodzaj(KULA, zi, 0, d.rdzen, 0); barwa(k, 1, gas); poswiata(x, y, z, m); }
            case BANKA -> { rodzaj(BANIEC, zi, d.t * .22f % 1, 0, 0); barwa(k, 1, gas); przodem(x, y, z, m * (1 + .04f * Mth.sin(d.t * 7 + zi)), 0, -1, 1, 1, -1); }
            case SMUGA -> { // ogon idzie po torze, którym naprawdę leciała
                float dl = Math.min(d.ogon, d.t); int n = d.krazy ? 9 : 5; double bx = d.gracz ? gx : 0, by = d.gracz ? gy : 0, bz = d.gracz ? gz : 0;
                for (int i = 0; i < n; i++) { float s = dl * (1 - i / (n - 1f)), yy = -d.vy * s - d.graw * s * s / 2; if (d.krazy) { float a = d.ko - d.om * s, r = Math.max(0, d.r - d.rv * s); punkt(i, d.sx + Mth.cos(a) * r + bx, d.y + yy + by, d.sz + Mth.sin(a) * r + bz); } else punkt(i, d.x - d.vx * s + bx, d.y + yy + by, d.z - d.vz * s + bz); }
                wstega(n, m * .15f, m / 2, d.kol, d.kol2, gas, d.rdzen);
                if (d.gracz) { rodzaj(KULA, zi, 0, .8f, 0); barwa(d.kol, 1, gas * .8f); przodem(x, y, z, m * 2.6f, 0, -1, 1, 1, -1); }
            }
            case LUK -> { // mały łuk prądu, co chwila inny
                int q = zi + (int) (d.t * 22) * 7; float a = d.kat, c = Mth.cos(a), s = Mth.sin(a); var p = Blask.prawo; var g = Blask.gora; rodzaj(WSTEGA, 0, 0, 1, d.kol2);
                for (int i = 0; i < 7; i++) { float l = (i / 6f - .5f) * m * 2, b = i == 0 || i == 6 ? 0 : (((q * 31 + i * 977) * 7919 >> 5 & 255) / 255f - .5f) * m * .7f, h = l * c - b * s, v = l * s + b * c; PX[i] = x + p.x * h + g.x * v; PY[i] = y + p.y * h + g.y * v; PZ[i] = z + p.z * h + g.z * v; }
                wstega(7, m * .07f, m * .07f, d.kol, d.kol2, gas, 1);
            }
            case KRYSZTAL -> { float a = d.kat, b = d.kat * .7f + d.faza * 6, c = Mth.cos(b), dx = Mth.cos(a) * c, dy = Mth.sin(b), dz = Mth.sin(a) * c, l = m * Math.min(1, (1 - u) * 4); krysztal(d.x - dx * l / 2, d.y - dy * l / 2, d.z - dz * l / 2, dx, dy, dz, l, l * .2f, .12f, .42f, d.faza * 6, d.kol, d.kol2, .8f * d.moc, 0, zi); }
            default -> {
                float U = U(d.co), S = SZ(d.co); rodzaj(ZWYKLY, zi, 0, d.swieci, 0);
                if (d.lata) { // naprawdę się obraca i łapie światło
                    float a = d.kat, b = d.t * 2.6f + d.faza * 9, h = m / 2, ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b), e = .45f + .3f * Mth.sin(b * .6f), ce = Mth.cos(e), se = Mth.sin(e);
                    barwa(k, .74f + .3f * Math.abs(cb * ce), gas); kartka(x, y, z, ca * cb * h, sb * h, sa * cb * h, (-sa * se - ca * sb * ce) * h, cb * ce * h, (ca * se - sa * sb * ce) * h, U, V0(d.co), U + S, V1(d.co));
                } else { barwa(k, 1, gas); przodem(x, y, z, m, d.kat, U, V0(d.co), U + S, V1(d.co)); }
            }
        }
    }

    static int wyslij() {
        czw = B.position() / (4 * BAJTY);
        if (czw == 0) return 0;
        nr = (nr + 1) % 3;
        if (KARTA[nr] == null) { int i = nr; KARTA[nr] = RenderSystem.getDevice().createBuffer(() -> "Licho: cząsteczki " + i, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, B.capacity()); }
        B.flip(); RenderSystem.getDevice().createCommandEncoder().writeToBuffer(KARTA[nr].slice(0, B.remaining()), B);
        return czw;
    }
    static void pokaz(CommandEncoder c, GpuBufferSlice u, GpuBuffer indeksy, VertexFormat.IndexType typ) {
        if (czw == 0) return;
        Minecraft mc = Minecraft.getInstance(); RenderTarget e = mc.getMainRenderTarget(); var obraz = mc.getTextureManager().getTexture(OBRAZ).getTextureView();
        try (RenderPass r = c.createRenderPass(() -> "Licho: cząsteczki", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            r.setPipeline(POTOK); RenderSystem.bindDefaultUniforms(r); r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", obraz, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            r.setVertexBuffer(0, KARTA[nr]); r.setIndexBuffer(indeksy, typ); r.drawIndexed(0, 0, czw * 6, 1);
        }
    }
}
