package pl.licho.bron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.licho.ust.Moduly;

/** Ciosy, pokazy i smuga na Twojej postaci (F5 i ekwipunek). Ruch widzisz tylko Ty, a sam cios jest taki jak w grze. */
public final class NaPostaci {
    private static final float RAD = Mth.DEG_TO_RAD;
    /** Klatki ciosu: czas, ręka (w przód, w bok, na zewnątrz), nadgarstek, obrót ostrza, skręt tułowia. Od drugiej do szóstej klatki ostrze tnie. */
    private static final float[][] SKOS = {{0, -20, 0, 5, 0, 0, 0}, {.07f, -178, 0, -38, -20, 0, 22}, {.10f, -158, -2, -38, 14, -8, 12}, {.135f, -104, -4, -38, 56, 0, -10}, {.17f, -58, -6, -38, 78, 25, -24}, {.21f, -38, -6, -36, 82, 25, -30}, {.29f, -36, -6, -34, 74, 20, -28}, {.46f, -20, 0, 5, 0, 0, 0}},
        BOK = {{0, -20, 0, 5, 0, 0, 0}, {.07f, -78, -80, 0, 40, -80, -30}, {.10f, -84, -55, 0, 62, -90, -18}, {.135f, -90, -5, 0, 72, -92, 6}, {.17f, -88, 45, 0, 70, -92, 24}, {.21f, -80, 66, 0, 62, -90, 30}, {.29f, -76, 68, 0, 54, -85, 28}, {.46f, -20, 0, 5, 0, 0, 0}},
        GORA = {{0, -20, 0, 5, 0, 0, 0}, {.08f, -185, -6, 4, -25, 0, 6}, {.115f, -165, -8, 3, 10, 0, 3}, {.15f, -110, -12, 0, 52, 0, -4}, {.185f, -62, -14, -2, 76, 0, -10}, {.225f, -42, -14, -2, 80, 0, -12}, {.31f, -40, -14, -2, 72, 0, -11}, {.5f, -20, 0, 5, 0, 0, 0}},
        PCHNIECIE = {{0, -20, 0, 5, 0, 0, 0}, {.07f, 24, 20, 12, -16, 0, 28}, {.10f, -28, 8, 4, 30, 0, 12}, {.13f, -78, -12, 0, 78, 0, -12}, {.16f, -92, -20, 0, 90, 0, -24}, {.22f, -92, -20, 0, 90, 0, -26}, {.29f, -88, -19, 0, 84, 0, -24}, {.46f, -20, 0, 5, 0, 0, 0}};
    private static final float[][][] DLUGIE = {SKOS, BOK, GORA}, KROTKIE = {SKOS, BOK, PCHNIECIE}, KLUJACE = {PCHNIECIE, BOK, PCHNIECIE};
    private static final int CZUBEK = 11, PASY = 3;
    private static final float SMUGA = .095f;

    private static long ciosOd, teraz;
    private static float[][] cios = SKOS;
    private static int nr;
    /** Poza w tej klatce: ręka, nadgarstek, obrót, tułów i jak mocno zastępuje pozę z gry. */
    private static final float[] V = new float[6], X = new float[6], POKAZ = new float[Ruch.ILE];
    private static float moc;
    private NaPostaci() { }

    private static boolean wl() { return Moduly.BRON.wl && Moduly.RUCHY.wl && Moduly.BRON_RODZAJ.v == 0; }
    /** Gracz właśnie machnął: cios zaczyna się od razu, bez czekania na następny takt gry. */
    public static void uderzyl() {
        Zbrojownia.nowyCios = true;
        Bron b = Bron.WSZYSTKIE.length == 0 ? null : Bron.WSZYSTKIE[Zbrojownia.wybrana()];
        if (b == null) return;
        long t = pl.licho.Zegar.nano();
        nr = t - ciosOd < 1_200_000_000L ? (nr + 1) % 3 : 0;
        float[][][] z = switch (b.id) { case "rapier", "kunai", "sai", "bagnet" -> KLUJACE; case "sztylet", "tanto", "bowie", "motylek", "karambit", "kris" -> KROTKIE; default -> DLUGIE; };
        cios = z[nr];
        ciosOd = t;
    }
    /** Wszystkie warstwy postaci (skóra, zbroja, broń) biorą w jednej klatce ten sam czas. */
    public static void klatka() {
        teraz = pl.licho.Zegar.nano();
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson() || !wl()) return;
        // Dźwięki ruchów, które w pierwszej osobie gra sama ręka.
        boolean c = tnie();
        Ruch r = c ? Bron.WSZYSTKIE[Zbrojownia.wybrana()].ruchy.ciosy[nr % 3] : Zbrojownia.pokazywany();
        float t = c ? czas() : Zbrojownia.czasPokazu();
        if (r != grany || t < popCzas) { grany = r; popCzas = -1; }
        if (r == null) return;
        for (Ruch.Dzwiek d : r.dzwieki) if (d.t() > popCzas && d.t() <= t) pl.licho.Dzwieki.bron(d.nazwa(), d.wys(), d.glos());
        popCzas = t;
    }
    private static Ruch grany;
    private static float popCzas;

    private static float gladko(float u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
    private static void wart(float[][] k, float t, float[] o) {
        int n = k.length;
        int i = 0;
        while (i < n - 2 && t > k[i + 1][0]) i++;
        float h = k[i + 1][0] - k[i][0], u = Mth.clamp((t - k[i][0]) / h, 0, 1), u2 = u * u, u3 = u2 * u;
        for (int j = 1; j < 7; j++) {
            float a = k[i][j], b = k[i + 1][j], m0 = i == 0 ? 0 : styczna(k, i, j) * h, m1 = i + 2 >= n ? 0 : styczna(k, i + 1, j) * h;
            o[j - 1] = (2 * u3 - 3 * u2 + 1) * a + (u3 - 2 * u2 + u) * m0 + (3 * u2 - 2 * u3) * b + (u3 - u2) * m1;
        }
    }
    private static float styczna(float[][] k, int i, int j) {
        float d0 = (k[i][j] - k[i - 1][j]) / (k[i][0] - k[i - 1][0]), d1 = (k[i + 1][j] - k[i][j]) / (k[i + 1][0] - k[i][0]);
        return d0 * d1 <= 0 ? 0 : 2 * d0 * d1 / (d0 + d1);
    }
    private static float czas() { return (teraz - ciosOd) / 1e9f; }
    private static boolean tnie() { float t = czas(); return ciosOd != 0 && t >= 0 && t < cios[cios.length - 1][0]; }

    /** Ustawia ręce i tułów. Wołane po pozie z gry, więc chodzenie i kucanie zostają takie same. */
    public static void poza(HumanoidModel<?> m, HumanoidRenderState s) {
        moc = 0;
        if (!wl() || !(s instanceof AvatarRenderState a) || a.isUsingItem || a.isFallFlying || a.swimAmount > 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || a.id != mc.player.getId() || Moduly.RUCHY_CIOS.v != 0) return;
        if (!Zbrojownia.nasza(mc.player.getMainHandItem())) return;
        boolean prawa = a.mainArm == HumanoidArm.RIGHT;
        ModelPart r = prawa ? m.rightArm : m.leftArm;
        int z = prawa ? 1 : -1;
        if (tnie()) {
            float t = czas(), dl = cios[cios.length - 1][0];
            wart(cios, t, V);
            moc = gladko(t / .05f) * gladko((dl - t) / .16f);
            float b = V[5] * RAD * moc * z;
            if(pl.licho.ust.Studio.motion==2) b+=.22f*Mth.sin((float)Math.PI*t/dl)*moc*z;
            m.body.yRot = b;
            m.rightArm.z = Mth.sin(b) * 5; m.rightArm.x = -Mth.cos(b) * 5; m.leftArm.z = -Mth.sin(b) * 5; m.leftArm.x = Mth.cos(b) * 5;
            r.xRot = Mth.lerp(moc, r.xRot, V[0] * RAD); r.yRot = Mth.lerp(moc, r.yRot, V[1] * RAD * z + b); r.zRot = Mth.lerp(moc, r.zRot, V[2] * RAD * z);
            if(pl.licho.ust.Studio.motion==1) r.zRot+=.48f*Mth.sin(6.283185f*t/dl)*moc*z;
            // druga ręka odchodzi do tyłu dla równowagi
            ModelPart l = prawa ? m.leftArm : m.rightArm;
            if (a.leftArmPose == HumanoidModel.ArmPose.EMPTY || !prawa) { l.xRot = Mth.lerp(moc * .8f, l.xRot, -.35f - b * z * .9f); l.zRot -= moc * .22f * z; }
            return;
        }
        Ruch p = Zbrojownia.pokazywany();
        if (p == null) return;
        float t = Zbrojownia.czasPokazu(), e = gladko(t / .22f) * gladko((p.dl - t) / .28f);
        if (e <= 0) return;
        p.wart(Math.min(t, p.dl), POKAZ);
        float[] st = Zbrojownia.stoi();
        r.xRot = Mth.lerp(e, r.xRot, -1.28f - Mth.clamp(POKAZ[1] - st[1], -.35f, .45f) * 1.5f); r.yRot = Mth.lerp(e, r.yRot, (-.30f + Mth.clamp(POKAZ[0] - st[0], -.6f, .4f) * .9f) * z); r.zRot = Mth.lerp(e, r.zRot, .06f * z);
        m.head.xRot = Mth.lerp(e * .5f, m.head.xRot, .22f);
    }

    /** Jak broń leży w dłoni postaci. n: nadgarstek, s: obrót ostrza w stopniach. */
    static Matrix4f dlon(float n, float s, boolean prawa) {
        Matrix4f m = new Matrix4f().translation(0, -.02f, .03f).rotateX(-n * RAD).rotateY((90 + s) * RAD).rotateZ(10 * RAD);
        return prawa ? m : m.scaleLocal(-1, 1, 1);
    }
    static Matrix4f dlonTeraz(boolean prawa, boolean glowna) { return glowna && moc > 0 && tnie() ? dlon(V[3] * moc, V[4] * moc, prawa) : dlon(0, 0, prawa); }

    // ------------------------------------------------------------------ smuga
    private static Matrix4f reka(float[] v, float mz, boolean prawa, Matrix4f o) {
        int z = prawa ? 1 : -1;
        float b = v[5] * RAD * mz * z;
        return o.translation(-Mth.cos(b) * 5 / 16 * z, 2 / 16f, Mth.sin(b) * 5 / 16 * z).rotate(new Quaternionf().rotationZYX(v[2] * RAD * z, v[1] * RAD * z + b, v[0] * RAD)).rotateX(-Mth.HALF_PI).rotateY(Mth.PI).translate(z / 16f, .125f, -.625f);
    }
    /** Smuga za ostrzem z ostatniej chwili. Droga jest policzona z ruchu, więc wygląda tak samo przy każdej liczbie klatek. */
    static void smuga(PoseStack p, boolean prawa, float skala, float px, float py, float kx, float ky, int rzad, Zbrojownia.Rysownik c) {
        if (!tnie() || moc <= 0 || !Moduly.POSW.wl || !Moduly.POSW_SMUGA.v) return;
        float t = czas(), od = cios[1][0] + .012f, dod = cios[5][0], g = Math.min(t, dod);
        if (g <= od || t - dod > SMUGA) return;
        // Z położenia dłoni w tej klatce cofamy się do tułowia i liczymy, gdzie ostrze było przed chwilą.
        Matrix4f tulow = new Matrix4f(p.last().pose()).mul(reka(V, moc, prawa, new Matrix4f()).invert());
        float start = Math.max(od, t - SMUGA);
        Vector3f[][] w = new Vector3f[CZUBEK][2];
        for (int i = 0; i < CZUBEK; i++) {
            float q = Mth.lerp(i / (CZUBEK - 1f), start, g);
            wart(cios, q, X);
            Matrix4f m = new Matrix4f(tulow).mul(reka(X, 1, prawa, new Matrix4f())).mul(dlon(X[3], X[4], prawa)).scale(skala);
            w[i][0] = m.transformPosition(px, py, 0, new Vector3f()); w[i][1] = m.transformPosition(kx, ky, 0, new Vector3f());
        }
        RenderType typ = RenderTypes.entityTranslucentEmissive(Piksele.PALETA);
        boolean wlasny = Moduly.POSW_BARWA.v == 1;
        int kol = Moduly.POSW_KOL.kolor() & 0xFFFFFF;
        float sila = Math.min(1, Moduly.POSW_SILA.f() / 100);
        c.daj(typ, 1, (v, poza) -> {
            for (int i = 0; i < CZUBEK - 1; i++) {
                float wiek = Mth.clamp((t - Mth.lerp((i + .5f) / (CZUBEK - 1f), start, g)) / SMUGA, 0, 1);
                for (int j = 0; j < PASY; j++) {
                    // Pas gaśnie w całości, najpierw przy dłoni, jak piksele.
                    float a = j / (float) PASY, b = (j + 1f) / PASY;
                    if (wiek > .30f + b * .70f) continue;
                    int alfa = Math.round((j == 2 ? 240 : j == 1 ? 175 : 95) * (1 - wiek * .5f) * sila), ton = 3 + Math.min(2, j + 1);
                    float u = wlasny ? 5.5f / 66 : (ton + .5f) / 66, vv = (wlasny ? 4.5f : rzad + .5f) / Piksele.RZEDY;
                    a = .56f + a * .44f; b = .56f + b * .44f;
                    rog(v, w[i], a, u, vv, alfa, wlasny ? kol : 0xFFFFFF); rog(v, w[i + 1], a, u, vv, alfa, wlasny ? kol : 0xFFFFFF); rog(v, w[i + 1], b, u, vv, alfa, wlasny ? kol : 0xFFFFFF); rog(v, w[i], b, u, vv, alfa, wlasny ? kol : 0xFFFFFF);
                }
            }
        });
    }
    private static void rog(VertexConsumer q, Vector3f[] w, float k, float u, float v, int alfa, int kol) {
        q.addVertex(Mth.lerp(k, w[0].x, w[1].x), Mth.lerp(k, w[0].y, w[1].y), Mth.lerp(k, w[0].z, w[1].z), alfa << 24 | kol, u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0, 1, 0);
    }
}
