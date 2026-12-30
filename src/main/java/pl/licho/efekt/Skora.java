package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Potoki;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Materiał na postaci gracza, świecący brzeg i powidoki. Widzi je tylko on, i tylko wtedy, gdy patrzy na siebie z boku. */
public final class Skora {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final RenderPipeline P_OBRYS = potok("obrys_postaci", 4), P_DOL1 = potok("obrys_dol1", 1, "DOL", "PIERWSZY"), P_DOL2 = potok("obrys_dol2", 1, "DOL");
    private static RenderPipeline potok(String n, int obrazow, String... znaki) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/obrys")).withFragmentShader(Styl.id("core/obrys"))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        for (int i = 0; i < obrazow; i++) b.withSampler("Sampler" + i);
        for (String z : znaki) b.withShaderDefine(z);
        if (znaki.length == 0) b.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA); else b.withoutBlend();
        return RenderPipelines.register(b.build());
    }
    public static void start() { Cialo.start(); }
    private Skora() { }

    /** Kolory, w których każdy materiał wygląda najlepiej. */
    static final int[][] PALETA = {{0x19DCCB, 0xE6FFFF}, {0x3BF0A0, 0x8A5CF0}, {0xFF521B, 0xFFE478}, {0xE85AD0, 0x4A6CFF}, {0x7CCBFF, 0xF2FCFF}, {0xFFC23A, 0x7A3E08}, {0xDCE8FF, 0x7C94D0}, {0x37D8FF, 0xFF3C8A}, {0xF2CB2E, 0xFFF2B0}, {0xBFD0FF, 0x5A6CA8}, {0xFF8A1E, 0xD8260A}, {0xA473FF, 0x4A2A80}};

    // ------------------------------------------------------------------ zdjęcie postaci
    /** Trzy bufory na zmianę, żeby procesor nie czekał na kartę. */
    private static Cialo.Kopia[] JA = {new Cialo.Kopia(), new Cialo.Kopia(), new Cialo.Kopia()};
    private static int nr;
    private static boolean mam;
    /** Kopia z tej klatki albo null. */
    static Cialo.Kopia ja() { return mam ? JA[nr] : null; }

    private static boolean schowane() { return Moduly.POST_WALKA.v && Walka.trwa(); }
    static boolean naKarcie() { return Moduly.SKORA.wl || Moduly.BRZEG.wl || Moduly.POWIDOK.wl; }
    /** Czy trzeba znać kształt postaci. */
    static boolean trzeba() { return (naKarcie() || Moduly.PROMIENIE.wl || Moduly.AUREOLA.wl || Moduly.ZLEOKO.wl || Moduly.ROZPAD.wl) && !Potoki.SWIATLO.zle; }

    /** Zaraz po tym, jak gra poda do narysowania wszystkie istoty. */
    public static void zlap(LevelRenderState s, PoseStack ps) {
        mam = false;
        LocalPlayer p = MC.player;
        if (!trzeba() || schowane() || p == null || MC.options.getCameraType().isFirstPerson() || p.isSpectator() || p.isInvisible()) { if (!trzeba() || schowane()) ile = 0; return; }
        for (EntityRenderState e : s.entityRenderStates) {
            if (!(e instanceof AvatarRenderState a) || a.id != p.getId()) continue;
            var k = s.cameraRenderState.pos;
            nr = (nr + 1) % 3;
            mam = Cialo.zlap(JA[nr], a, s.cameraRenderState, a.x - k.x, a.y - k.y, a.z - k.z, ps, false);
            return;
        }
    }
    /** Postać z podglądu w menu. */
    public static void wOknie(PlayerModel m, PoseStack p, Identifier skora, double x, double y, double z, double kx, double ky, double kz) {
        mam = false;
        if (!trzeba()) return;
        nr = (nr + 1) % 3;
        mam = Cialo.zModelu(JA[nr], m, p, skora, kx, ky, kz, (float) (x - kx), (float) (y - ky), (float) (z - kz), false);
    }
    static void wyczysc() { mam = false; ile = 0; }

    // ------------------------------------------------------------------ powidoki
    private static final int DUCHOW = 24;
    private static Cialo.Kopia[] DUCH = new Cialo.Kopia[DUCHOW];
    static { for (int i = 0; i < DUCHOW; i++) DUCH[i] = new Cialo.Kopia(); }
    private static long[] kiedy = new long[DUCHOW];
    private static int pocz, ile;
    private static double ox, oy, oz;
    private static Cialo.Kopia cien;
    static Cialo.Kopia cien() { return Moduly.POWIDOK.wl && Moduly.POW_STYL.v == 3 && mam ? cien : null; }

    private static void zapamietaj(long t, boolean bieg) {
        boolean sledzi = Moduly.POW_STYL.v == 3;
        long zycie = (long) ((sledzi ? Moduly.POW_OP.v * 1.5 + .1 : Moduly.POW_CZAS.v) * 1000);
        while (ile > 0 && t - kiedy[pocz] > zycie) { pocz = (pocz + 1) % DUCHOW; ile--; }
        if (!mam || Moduly.POW_BIEG.v && !bieg && !sledzi) return;
        Cialo.Kopia j = JA[nr];
        double x = j.ox + j.sx, y = j.oy + j.sy, z = j.oz + j.sz;
        int ost = (pocz + ile - 1 + DUCHOW) % DUCHOW;
        if (ile > 0 && t - kiedy[ost] < (sledzi ? Math.max(16, Moduly.POW_OP.v * 1500 / (DUCHOW - 2)) : Moduly.POW_CO.v * 1000)) return;
        double d = (x - ox) * (x - ox) + (y - oy) * (y - oy) + (z - oz) * (z - oz);
        if (!sledzi && d < .05) return;
        if (d > 100) ile = 0;
        if (ile == DUCHOW) { pocz = (pocz + 1) % DUCHOW; ile--; }
        int i = (pocz + ile) % DUCHOW;
        Cialo.kopiuj(j, DUCH[i]);
        kiedy[i] = t; ox = x; oy = y; oz = z; ile++;
        while (!sledzi && ile > Moduly.POW_ILE.i() + 1) { pocz = (pocz + 1) % DUCHOW; ile--; }
    }

    // ------------------------------------------------------------------ klatka
    private static TextureTarget maska, m4, m4b, m8, m8b;
    private static long uzyte;
    private static TextureTarget plotno(TextureTarget t, String n, int w, int h) {
        if (t != null && t.width == w && t.height == h) return t;
        if (t != null) t.destroyBuffers();
        return new TextureTarget(n, w, h, false);
    }
    private static void zwolnij() { for (TextureTarget t : new TextureTarget[]{maska, m4, m4b, m8, m8b}) if (t != null) t.destroyBuffers(); maska = m4 = m4b = m8 = m8b = null; }
    /** Pamięć karty wraca, gdy efekty są wyłączone. */
    static void tick() { if (maska != null && System.currentTimeMillis() - uzyte > 4000) zwolnij(); }

    private static final GpuBufferSlice[] DANE = new GpuBufferSlice[DUCHOW + 1];
    private static final Cialo.Kopia[] KTO = new Cialo.Kopia[DUCHOW + 1];
    private static int barwa(int mat, Opcja.Tak wl, Opcja.Kolor k, int ktory) { return wl.v ? k.kolor() : PALETA[mat][ktory]; }

    static void rysuj(Matrix4f widok, long t, boolean bieg) {
        if (!Moduly.POWIDOK.wl) ile = 0; else zapamietaj(t, bieg);
        if (!naKarcie() || Potoki.SWIATLO.zle || !mam && ile == 0) return;
        Cialo.Kopia j = mam ? JA[nr] : null;
        float s = Blask.czas;
        int n = 0;
        float cx, cy, cz, polW, polH;
        if (j != null) { cx = poz(j, 0); cy = poz(j, 1) + j.h / 2; cz = poz(j, 2); polW = j.r; polH = j.h / 2; }
        else { Cialo.Kopia d = DUCH[(pocz + ile - 1) % DUCHOW]; cx = poz(d, 0); cy = poz(d, 1) + d.h / 2; cz = poz(d, 2); polW = d.r; polH = d.h / 2; }
        float w0 = polW, h0 = polH;
        cien = null;
        if (Moduly.POWIDOK.wl) {
            int styl = Moduly.POW_STYL.v, mat = styl == 3 ? 11 : Moduly.POW_MAT.v, k1 = barwa(mat, Moduly.POW_KOL_WL, Moduly.POW_KOL, 0), k2 = barwa(mat, Moduly.POW_KOL_WL, Moduly.POW_KOL2, 1);
            if (styl == 3 && !Moduly.POW_KOL_WL.v) { k1 = Styl.akcent; k2 = 0x3A301A; }
            float moc = Moduly.POW_MOC.f() / 100;
            if (styl == 3) {
                long cel = t - (long) (Moduly.POW_OP.v * 1000);
                for (int i = 0; i < ile; i++) { Cialo.Kopia d = DUCH[(pocz + i) % DUCHOW]; if (cien == null || Math.abs(kiedy[(pocz + i) % DUCHOW] - cel) < Math.abs(cien.kiedy - cel)) { cien = d; cien.kiedy = kiedy[(pocz + i) % DUCHOW]; } }
                if (cien != null) { float od = odstep(cien, cx, cy, cz); if (od > .12f) { KTO[n] = cien; DANE[n++] = Cialo.dane(widok, cien, Cialo.POWIDOK, s, .02f, 11, 1, k1, moc * Mth.clamp((od - .12f) * 4, 0, 1), k2, .4f, 1, 0, 0, 0, 0, 0, 0); } else cien = null; }
            } else for (int i = 0; i < ile; i++) {
                int q = (pocz + i) % DUCHOW;
                Cialo.Kopia d = DUCH[q];
                float u = (t - kiedy[q]) / (Moduly.POW_CZAS.f() * 1000), od = odstep(d, cx, cy, cz);
                if (u >= 1 || od < .1f) continue;
                KTO[n] = d;
                DANE[n++] = Cialo.dane(widok, d, Cialo.POWIDOK, s, u, mat, 1.2f, k1, moc * Mth.clamp((od - .1f) * 5, 0, 1), k2, .25f, styl == 0 ? 0 : styl == 1 ? 1 : 2, 0, 0, 0, 0, styl == 1 ? u * u * .7 + u * .25 : 0, 0);
            }
            for (int i = 0; i < n; i++) { Cialo.Kopia d = KTO[i]; float dx = poz(d, 0) - cx, dy = poz(d, 1) + d.h / 2 - cy, dz = poz(d, 2) - cz; w0 = Math.max(w0, Mth.sqrt(dx * dx + dz * dz) + d.r); h0 = Math.max(h0, Math.abs(dy) + d.h / 2 + 1); }
        }
        int duchy = n, mat = Moduly.SKORA_MAT.v;
        if (j != null) {
            KTO[n] = j;
            DANE[n++] = Cialo.dane(widok, j, Cialo.ENERGIA, s * Moduly.SKORA_TEMPO.f() / 100, 0, mat, 100 / Moduly.SKORA_SKALA.f(), barwa(mat, Moduly.SKORA_KOL_WL, Moduly.SKORA_KOL, 0), 1, barwa(mat, Moduly.SKORA_KOL_WL, Moduly.SKORA_KOL2, 1), Moduly.SKORA_CIEN.f() / 100, 0, 0, 0, 0, 0, 0, 0);
        }
        if (n == 0) return;

        RenderTarget e = MC.getMainRenderTarget();
        int W = e.width, H = e.height;
        maska = plotno(maska, "Licho: postać", W, H);
        m4 = plotno(m4, "Licho: poświata 4", Math.max(1, W / 4), Math.max(1, H / 4)); m4b = plotno(m4b, "Licho: poświata 4b", m4.width, m4.height);
        m8 = plotno(m8, "Licho: poświata 8", Math.max(1, W / 8), Math.max(1, H / 8)); m8b = plotno(m8b, "Licho: poświata 8b", m8.width, m8.height);
        uzyte = System.currentTimeMillis();
        CommandEncoder c = Cialo.karta();
        c.clearColorTexture(maska.getColorTexture(), 0);
        Cialo.przygotuj();
        try (RenderPass r = c.createRenderPass(() -> "Licho: postać", maska.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            Cialo.zwiaz(r);
            for (int i = duchy; i < n; i++) Cialo.rysuj(r, KTO[i], DANE[i], !Moduly.SKORA_ZBROJA.v && Moduly.SKORA.wl);
            if (duchy > 0) { Cialo.zwiaz(r, Cialo.P_DUCH); for (int i = duchy - 1; i >= 0; i--) Cialo.rysuj(r, KTO[i], DANE[i], false, true); }
        }
        dol(c, P_DOL1, maska, m4); dol(c, P_DOL2, m4, m4b); dol(c, P_DOL2, m4b, m8); dol(c, P_DOL2, m8, m8b);

        boolean br = Moduly.BRZEG.wl && j != null;
        int kb = Moduly.BRZEG_KOL.kolor(), kp = Moduly.BRZEG_KOL2.kolor();
        float grub = Moduly.BRZEG_GRUB.f() * Math.max(.6f, H / 1080f);
        Matrix4f T = new Matrix4f(Cialo.r(kb), Cialo.g(kb), Cialo.b(kb), br && Moduly.BRZEG_LINIA.v ? 1 : 0, Cialo.r(kp), Cialo.g(kp), Cialo.b(kp), br ? Moduly.BRZEG_POSW.f() / 100 * 1.15f : 0,
            grub, Moduly.BRZEG_STYL.v, Moduly.SKORA.wl ? Moduly.SKORA_SILA.f() / 100 : 0, s, w0 * 1.25f + .55f, h0 * 1.25f + .55f, polW, 0);
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(widok, new Vector4f(1, 1, 1, Math.min(1, Moduly.BLASK_JASN.f() / 100)), new Vector3f(cx, cy, cz), T);
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try (RenderPass r = c.createRenderPass(() -> "Licho: brzeg postaci", e.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(P_OBRYS);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", maska.getColorTextureView(), gladko); r.bindTexture("Sampler1", m4b.getColorTextureView(), gladko); r.bindTexture("Sampler2", m8b.getColorTextureView(), gladko);
            r.bindTexture("Sampler3", e.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.draw(0, 6);
        }
    }
    private static float poz(Cialo.Kopia k, int o) { return o == 0 ? (float) (k.ox - Blask.kx + k.sx) : o == 1 ? (float) (k.oy - Blask.ky + k.sy) : (float) (k.oz - Blask.kz + k.sz); }
    private static float odstep(Cialo.Kopia d, float x, float y, float z) { float a = poz(d, 0) - x, b = poz(d, 1) + d.h / 2 - y, c = poz(d, 2) - z; return Mth.sqrt(a * a + b * b + c * c); }
    private static void dol(CommandEncoder c, RenderPipeline p, TextureTarget z, TextureTarget do_) {
        Matrix4f t = new Matrix4f();
        t.m20(do_.width).m21(do_.height);
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(1), new Vector3f(), t);
        try (RenderPass r = c.createRenderPass(() -> "Licho: rozmycie", do_.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(p);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", z.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            r.draw(0, 3);
        }
    }
}
