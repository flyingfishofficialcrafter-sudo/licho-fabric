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
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/**
 * Światła Licha w świecie: smugi, kręgi i wszystko, co lata w powietrzu. Procesor podaje tylko kilka punktów,
 * a kształt i blask liczy karta. Całość to najwyżej dwa polecenia rysowania na klatkę, a gdy nic nie widać, zero.
 */
public final class Blask {
    private static final Minecraft MC = Minecraft.getInstance();
    static final VertexFormat UKLAD = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR).add("UV0", VertexFormatElement.UV0).add("UV1", VertexFormatElement.UV1).add("UV2", VertexFormatElement.UV2).build();
    private static final RenderPipeline SWIATLO = potok("swiatlo", false), DEKAL = potok("dekal", true);
    private static RenderPipeline potok(String n, boolean dekal) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/swiatlo")).withFragmentShader(Styl.id("core/swiatlo"))
            .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withDepthWrite(false).withCull(dekal).withVertexFormat(UKLAD, VertexFormat.Mode.QUADS);
        b.withSampler("Sampler0");
        if (dekal) b.withShaderDefine("DEKAL").withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST);
        return RenderPipelines.register(b.build());
    }
    private static final net.minecraft.resources.Identifier ZYWE = Styl.id("textures/zywe.png");
    public static void start() { }

    private static final int BAJTY = 32, MAKS = 9000, DEKALI = 40, DEK = DEKALI * 24 * BAJTY;
    private static final ByteBuffer B = ByteBuffer.allocateDirect(MAKS * 4 * BAJTY).order(ByteOrder.nativeOrder()), D = ByteBuffer.allocateDirect(DEK).order(ByteOrder.nativeOrder());
    private static GpuBuffer[] KARTA = new GpuBuffer[3];
    private static int nr;

    static double kx, ky, kz;
    static float czas;
    /** Ułożone już światła: skąd na nie patrzono, ile ich jest i kiedy powstały. */
    private static double gx, gy, gz;
    private static int czw, dek;
    private static boolean gotowe;
    private static long ulozone, okres;
    /** Ile razy ułożono światła od nowa i ile razy wystarczyły poprzednie. Dla sprawdzianu. */
    public static int nowych, starych;
    public static boolean proba;
    static Vector3f prawo = new Vector3f(), gora = new Vector3f();
    private static long poprzednia;

    // ------------------------------------------------------------------ punkty
    static int kolor565(int k) { return (k >> 8 & 0xF800) | (k >> 5 & 0x7E0) | (k >> 3 & 0x1F); }
    private static int abgr(int k) { return k & 0xFF00FF00 | (k & 0xFF) << 16 | k >> 16 & 0xFF; }
    private static int rodz, zi, kol, kol2;
    static void farba(int rodzaj, int ziarno, int kolor, int drugi) { rodz = rodzaj; zi = ziarno & 1023; kol = abgr(kolor); kol2 = kolor565(drugi); }
    static boolean miejsce(int czworokatow) { return B.remaining() >= czworokatow * 4 * BAJTY; }
    static void w(float x, float y, float z, float u, float v, float wiek, float par) {
        B.putFloat(x).putFloat(y).putFloat(z).putInt(kol).putFloat(u).putFloat(v).putShort((short) (rodz | zi << 6)).putShort((short) (Mth.clamp(wiek, 0, 1) * 32767)).putShort((short) (Mth.clamp(par, 0, 1) * 32767)).putShort((short) kol2);
    }

    /** Wstęga z punktów: X,Y,Z od kamery, U długość, S połowa szerokości, W wiek. */
    static final int PKT = 1100;
    static final float[] X = new float[PKT], Y = new float[PKT], Z = new float[PKT], U = new float[PKT], S = new float[PKT], W = new float[PKT];
    /** Kierunek w poprzek wstęgi; wypełnia go doKamery albo sam efekt. */
    static final float[] BX = new float[PKT], BY = new float[PKT], BZ = new float[PKT];
    static void doKamery(int n) {
        float px = prawo.x, py = prawo.y, pz = prawo.z;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float tx = X[b] - X[a], ty = Y[b] - Y[a], tz = Z[b] - Z[a], x = X[i], y = Y[i], z = Z[i];
            float cx = ty * z - tz * y, cy = tz * x - tx * z, cz = tx * y - ty * x, d = Mth.sqrt(cx * cx + cy * cy + cz * cz);
            if (d > 1e-4f) {
                cx /= d; cy /= d; cz /= d;
                if (i > 0 && cx * px + cy * py + cz * pz < 0) { cx = -cx; cy = -cy; cz = -cz; }
                px = cx; py = cy; pz = cz;
            }
            BX[i] = px; BY[i] = py; BZ[i] = pz;
        }
    }
    static void wstega(int n, float par) {
        if (n < 2 || !miejsce(n - 1)) return;
        for (int i = 0; i < n - 1; i++) {
            int j = i + 1;
            float a = S[i], b = S[j];
            w(X[i] - BX[i] * a, Y[i] - BY[i] * a, Z[i] - BZ[i] * a, U[i], -1, W[i], par); w(X[j] - BX[j] * b, Y[j] - BY[j] * b, Z[j] - BZ[j] * b, U[j], -1, W[j], par);
            w(X[j] + BX[j] * b, Y[j] + BY[j] * b, Z[j] + BZ[j] * b, U[j], 1, W[j], par); w(X[i] + BX[i] * a, Y[i] + BY[i] * a, Z[i] + BZ[i] * a, U[i], 1, W[i], par);
        }
    }
    /** Obrazek zwrócony do kamery, obrócony o kąt. */
    /** Mała tablica obrotów. Mieści się w najszybszej pamięci procesora, a błąd jest mniejszy niż jedna dziesiąta stopnia. */
    private static final float[] OBROT = new float[4096];
    static { for (int i = 0; i < 4096; i++) OBROT[i] = (float) Math.sin((i + .5) * Math.PI * 2 / 4096); }
    private static float obrot(float k) { return OBROT[(int) (long) (k * (4096 / Mth.TWO_PI)) & 4095]; }
    static void obrazek(float x, float y, float z, float r, float kat, float wiek, float par) { obrazek(x, y, z, r, r, kat, wiek, par); }
    static void obrazek(float x, float y, float z, float rx, float ry, float kat, float wiek, float par) {
        if (!miejsce(1)) return;
        float c = kat == 0 ? 1 : obrot(kat + Mth.HALF_PI), s = kat == 0 ? 0 : obrot(kat), ax = (prawo.x * c + gora.x * s) * rx, ay = (prawo.y * c + gora.y * s) * rx, az = (prawo.z * c + gora.z * s) * rx, bx = (gora.x * c - prawo.x * s) * ry, by = (gora.y * c - prawo.y * s) * ry, bz = (gora.z * c - prawo.z * s) * ry;
        w(x - ax - bx, y - ay - by, z - az - bz, -1, -1, wiek, par); w(x + ax - bx, y + ay - by, z + az - bz, 1, -1, wiek, par); w(x + ax + bx, y + ay + by, z + az + bz, 1, 1, wiek, par); w(x - ax + bx, y - ay + by, z - az + bz, -1, 1, wiek, par);
    }
    /** Obrazek ustawiony w świecie dowolnie: a i b to jego osie. */
    static void kartka(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float wiek, float par) {
        if (!miejsce(1)) return;
        w(x - ax - bx, y - ay - by, z - az - bz, -1, -1, wiek, par); w(x + ax - bx, y + ay - by, z + az - bz, 1, -1, wiek, par); w(x + ax + bx, y + ay + by, z + az + bz, 1, 1, wiek, par); w(x - ax + bx, y - ay + by, z - az + bz, -1, 1, wiek, par);
    }
    private static final int[] SCIANY = {1, 3, 2, 0, 6, 7, 5, 4, 4, 5, 1, 0, 3, 7, 6, 2, 2, 6, 4, 0, 5, 7, 3, 1};
    /** Rysowane są tylne ściany pudełka, więc krąg widać też wtedy, gdy oko jest w środku.
     *  Krąg rzucony na ziemię. Układa się na schodkach, bo bierze kształt terenu z gotowego obrazu. */
    static void dekal(int rodzaj, int ziarno, double x, double y, double z, float r, float h, float wiek, float par, int kolor, int drugi) {
        if (D.remaining() < 24 * BAJTY) return;
        int k = abgr(kolor), k2 = kolor565(drugi), hh = Mth.clamp(Math.round(h * 16), 1, 255);
        for (int i : SCIANY)
            D.putFloat((float) (x - kx)).putFloat((float) (y - ky)).putFloat((float) (z - kz)).putInt(k).putFloat(r).putFloat(hh * 8 + i).putShort((short) (rodzaj | (ziarno & 1023) << 6)).putShort((short) (Mth.clamp(wiek, 0, 1) * 32767)).putShort((short) (Mth.clamp(par, 0, 1) * 32767)).putShort((short) k2);
    }

    /** Cieplejszy i ciemniejszy brat koloru: z niego robi się brzeg blasku. */
    static int brzeg(int k) {
        float a = (k >> 16 & 255) / 255f, b = (k >> 8 & 255) / 255f, c = (k & 255) / 255f, mx = Math.max(a, Math.max(b, c)), mn = Math.min(a, Math.min(b, c)), d = mx - mn, h = 0;
        if (d > 0) { h = mx == a ? (b - c) / d : mx == b ? 2 + (c - a) / d : 4 + (a - b) / d; h = (h / 6 + 1) % 1; }
        // Żółty schodzi w bursztyn, niebieski w fiolet, zielony w morski, czerwony w purpurę.
        h = (h + (h > .08f && h < .22f ? -.065f : .055f) + 1) % 1;
        return 0xFF000000 | Mth.hsvToRgb(h, Math.min(1, d == 0 ? 0 : d / mx * 1.25f + .1f), mx * .82f);
    }
    static int drugi(pl.licho.ust.Opcja.Tak wl, pl.licho.ust.Opcja.Kolor k, int glowny) { return wl.v ? k.kolor() : brzeg(glowny); }

    // ------------------------------------------------------------------ klatka
    /** Wchodzi zaraz po świecie, a przed ręką. Tak samo z shaderami i bez. */
    private static final Matrix4f przesuniety = new Matrix4f();
    public static void rysuj(Matrix4f widok) {
        long n = pl.licho.Zegar.nano();
        if (gotowe && dosc(n)) { starych++; Vec3 v = MC.gameRenderer.getMainCamera().position(); czas = (float) (n / 1e9 % 3600); if (czw + dek + aury != 0) pokaz(przesuniety.set(widok).translate((float) (gx - v.x), (float) (gy - v.y), (float) (gz - v.z))); return; }
        gotowe = false;
        float dt = Math.clamp((n - poprzednia) / 1e9f, 0, .1f);
        poprzednia = n;
        LocalPlayer p = MC.player;
        if (p == null || MC.level == null || pl.licho.Potoki.SWIATLO.zle) return;
        if (!(Moduly.SLAD.wl || Krag.jest() || Moduly.POWIETRZE.wl || Moduly.WYSOKO.wl || Iskry.jest() || Energia.jest() || Finisher.jest() || Skora.naKarcie() || Ozdoby.jest() || Aura.jest() || ZGry.jest() || ZGry.jestAura() || Swiat.patrza())) { Smuga.wyczysc(); return; }
        var kam = MC.gameRenderer.getMainCamera();
        if (!Niebo.wolno(kam)) return;
        Vec3 v = kam.position();
        zacznij(v.x, v.y, v.z, kam.rotation(), n);
        float pt = kam.getPartialTickTime();
        long t = pl.licho.Zegar.ms();
        boolean pierwsza = MC.options.getCameraType().isFirstPerson();
        boolean skryj = pierwsza && Moduly.EFEKTY_F5.v;
        boolean bieg = p.isSprinting() || p.isFallFlying();
        Skora.rysuj(widok, t, bieg);
        if (!skryj && Ozdoby.jest() && !p.isSpectator() && !p.isInvisible()) Ozdoby.dodaj(Mth.lerp(pt, p.xo, p.getX()), Mth.lerp(pt, p.yo, p.getY()), Mth.lerp(pt, p.zo, p.getZ()), p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo, Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot), bieg, p.onGround(), dt, pierwsza);
        if (!skryj && Aura.jest() && !p.isSpectator() && !p.isInvisible() && !p.isSleeping()) Aura.dodaj(Mth.lerp(pt, p.xo, p.getX()), Mth.lerp(pt, p.yo, p.getY()), Mth.lerp(pt, p.zo, p.getZ()), p.getX() - p.xo, p.getZ() - p.zo, dt, pierwsza);
        if (!skryj && ZGry.jestAura() && !p.isSpectator() && !p.isInvisible() && !p.isSleeping()) ZGry.aura(Mth.lerp(pt, p.xo, p.getX()), Mth.lerp(pt, p.yo, p.getY()), Mth.lerp(pt, p.zo, p.getZ()), p.getX() - p.xo, p.getZ() - p.zo, p.getBbHeight(), dt);
        Finisher.rysuj(widok, t, dt);
        if (Moduly.SLEPIA.wl) Swiat.slepia(t);
        if (!skryj) Krag.dodaj(t, pt);
        Energia.dodaj(t);
        if (Moduly.WYSOKO.wl) Powietrze.wysoko(p);
        if (Moduly.POWIETRZE.wl) Powietrze.blisko(p);
        if (!skryj && (Moduly.SLAD.wl || Energia.smuga())) Smuga.dodaj(p, pt, t, pierwsza); else Smuga.wyczysc();
        Iskry.dodaj(dt); ZGry.dodaj(dt);
        wyslij(widok);
        nowych++;
        if (pierwsza && !Finisher.jest() && !ZGry.jest() && !Skora.naKarcie()) { gotowe = true; gx = v.x; gy = v.y; gz = v.z; ulozone = n; okres = (long) (1e9 / Math.max(240, pl.licho.szybko.Ekran.hz(MC) * 1.2)); }
    }
    /** Światła układają się od nowa częściej, niż ekran umie pokazać. Klatki pomiędzy biorą gotowe, ale z nowym miejscem kamery i nowym czasem, więc nic nie zostaje w tyle. */
    private static boolean dosc(long n) {
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_SWIATLA.v || pl.licho.Zegar.film != 0 && !proba || n - ulozone >= okres || n < ulozone) return false;
        if (MC.player == null || MC.level == null || pl.licho.Potoki.SWIATLO.zle || !MC.options.getCameraType().isFirstPerson() || Finisher.jest() || ZGry.jest() || Skora.naKarcie()) return false;
        var kam = MC.gameRenderer.getMainCamera();
        return kam.position().distanceToSqr(gx, gy, gz) < 4 && Niebo.wolno(kam);
    }
    static void zacznij(double x, double y, double z, org.joml.Quaternionfc obrot, long n) {
        gotowe = false;
        kx = x; ky = y; kz = z; czas = (float) (n / 1e9 % 3600);
        obrot.transform(1, 0, 0, prawo); obrot.transform(0, 1, 0, gora);
        B.clear(); D.clear(); Aura.zacznij(); Duszki.zacznij();
    }
    static void wyslij(Matrix4f widok) {
        czw = B.position() / (4 * BAJTY); dek = D.position() / (4 * BAJTY);
        aury = Math.max(Aura.wyslij(), Duszki.wyslij());
        if (czw + dek + aury == 0) return;
        nr = (nr + 1) % 3;
        if (KARTA[nr] == null) { int i = nr; KARTA[nr] = RenderSystem.getDevice().createBuffer(() -> "Licho: światła " + i, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, DEK + B.capacity()); }
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        D.flip(); B.flip();
        if (dek > 0) c.writeToBuffer(KARTA[nr].slice(0, D.remaining()), D);
        if (czw > 0) c.writeToBuffer(KARTA[nr].slice(DEK, B.remaining()), B);
        pokaz(widok);
    }
    private static int aury;
    private static void pokaz(Matrix4f widok) {
        if (czw + dek + aury == 0) return;
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        float j = Moduly.BLASK_JASN.f() / 100;
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(widok, new Vector4f(1, 1, 1, j), new Vector3f(czas, Moduly.EFEKTY_PIKS.v ? 1 : 0, 0), new Matrix4f());
        RenderTarget e = MC.getMainRenderTarget();
        // obrazek musi być wczytany, zanim zacznie się rysowanie
        var zywe = MC.getTextureManager().getTexture(ZYWE).getTextureView();
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indeksy = q.getBuffer(Math.max(aury, Math.max(czw, dek)) * 6);
        if (aury > 0) { Duszki.pokaz(c, u, indeksy, q.type()); Aura.pokaz(c, u, indeksy, q.type()); }
        if (dek > 0) try (RenderPass r = c.createRenderPass(() -> "Licho: kręgi", e.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(DEKAL);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", e.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.setVertexBuffer(0, KARTA[nr]); r.setIndexBuffer(indeksy, q.type());
            r.drawIndexed(0, 0, dek * 6, 1);
        }
        if (czw > 0) try (RenderPass r = c.createRenderPass(() -> "Licho: światła", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            r.setPipeline(SWIATLO);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", zywe, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.setVertexBuffer(0, KARTA[nr]); r.setIndexBuffer(indeksy, q.type());
            r.drawIndexed(DEKALI * 24, 0, czw * 6, 1);
        }
    }
}
