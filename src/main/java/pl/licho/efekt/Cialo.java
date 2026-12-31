package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Styl;
import pl.licho.mixin.ModelPartAccessor;
import pl.licho.mixin.RenderTypeAccessor;

/**
 * Kopia kształtu postaci razem ze zbroją, zrobiona z tego, co gra i tak chce narysować.
 * Z niej biorą się: materiał na skórze, jasny brzeg, powidoki i ciało pokonanego w finisherze.
 */
public final class Cialo {
    private static final Minecraft MC = Minecraft.getInstance();
    static final VertexFormat UKLAD = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR).add("UV0", VertexFormatElement.UV0).add("UV1", VertexFormatElement.UV1).add("UV2", VertexFormatElement.UV2)
        .add("Normal", VertexFormatElement.NORMAL).padding(1).build();
    static final int BAJTY = 36, MAKS = 2600;
    /** Jeden potok na wszystko, co pełne: materiał postaci, kopie ciał i bryły. Co ma rysować, mówi tryb. */
    static final RenderPipeline P_CIALO = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/cialo")).withVertexShader(Styl.id("core/cialo")).withFragmentShader(Styl.id("core/cialo"))
        .withSampler("Sampler0").withSampler("Sampler2").withoutBlend().withCull(false).withVertexFormat(UKLAD, VertexFormat.Mode.QUADS).build());
    /** Powidoki kładą się pod postać i pod nowsze powidoki, dlatego idą po niej, od najnowszego. */
    static final RenderPipeline P_DUCH = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/cialo_duch")).withVertexShader(Styl.id("core/cialo")).withFragmentShader(Styl.id("core/cialo"))
        .withSampler("Sampler0").withSampler("Sampler2").withBlend(new com.mojang.blaze3d.pipeline.BlendFunction(com.mojang.blaze3d.platform.SourceFactor.ONE_MINUS_DST_ALPHA, com.mojang.blaze3d.platform.DestFactor.ONE)).withCull(true).withVertexFormat(UKLAD, VertexFormat.Mode.QUADS).build());
    public static void start() { }
    private Cialo() { }

    /** Tryby shadera. */
    static final int ENERGIA = 0, POWIDOK = 1, CIECIE = 10, ZAPAD = 11, WIR = 12, LOD = 13, ROZLOT = 14, WYPAL = 15, DUSZA = 16, BLYSK = 17, POPIOL = 18, SZRON = 19, BRYLA = 20, WYLADOWANIE = 21, SPALENIE = 22;

    static final class Kopia {
        /** Kamera w chwili zdjęcia; punkty są liczone od niej. */
        double ox, oy, oz;
        /** Stopy od kamery, pół szerokości i wysokość. */
        float sx, sy, sz, r, h;
        final Matrix4f tulow = new Matrix4f(), glowa = new Matrix4f();
        boolean gracz;
        int swiatlo, czw, czesci;
        GpuBuffer bufor;
        final GpuTextureView[] obraz = new GpuTextureView[32];
        final int[] ile = new int[32];
        /** Która część to samo ciało, a nie zbroja. */
        final boolean[] skora = new boolean[32];
        long kiedy;
        boolean jest() { return czw > 0; }
    }

    // ------------------------------------------------------------------ zdjęcie
    private static final ByteBuffer B = ByteBuffer.allocateDirect(MAKS * 4 * BAJTY).order(ByteOrder.nativeOrder());
    private static Kopia k;
    /** Trwa kopiowanie, więc własne dodatki Licha nic nie rysują. */
    public static boolean lapie;
    private static boolean dziel;
    private static float mnx, mny, mnz, mxx, mxy, mxz;
    private static int losy;
    private static final Lapacz LAPACZ = new Lapacz();
    private static final Vector3f A = new Vector3f(), C = new Vector3f(), N = new Vector3f();
    private static final float[] QX = new float[4], QY = new float[4], QZ = new float[4], QU = new float[4], QV = new float[4];

    static void zacznij(Kopia do_, double kx, double ky, double kz, float sx, float sy, float sz, boolean naKawalki) {
        k = do_; dziel = naKawalki; losy = 12345;
        k.ox = kx; k.oy = ky; k.oz = kz; k.sx = sx; k.sy = sy; k.sz = sz; k.czw = k.czesci = 0; k.gracz = false; k.kiedy = pl.licho.Zegar.ms();
        mnx = mny = mnz = 1e9f; mxx = mxy = mxz = -1e9f;
        B.clear();
    }
    static boolean koniec() {
        int n = B.position() / (4 * BAJTY);
        k.czw = n;
        if (n == 0) { k = null; return false; }
        k.h = Math.max(.2f, mxy - k.sy); k.r = Math.max(.15f, Math.max(mxx - mnx, mxz - mnz) / 2);
        miejsce(k, B.position());
        B.flip();
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(k.bufor.slice(0, B.remaining()), B);
        k = null;
        return true;
    }
    private static void miejsce(Kopia k, int bajtow) {
        if (k.bufor != null && k.bufor.size() >= bajtow) return;
        if (k.bufor != null) k.bufor.close();
        int r = 1 << 16;
        while (r < bajtow) r <<= 1;
        int ile = r;
        k.bufor = RenderSystem.getDevice().createBuffer(() -> "Licho: ciało", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_COPY_SRC, ile);
    }
    static void kopiuj(Kopia z, Kopia d) {
        int n = z.czw * 4 * BAJTY;
        miejsce(d, n);
        karta().copyToBuffer(z.bufor.slice(0, n), d.bufor.slice(0, n));
        d.ox = z.ox; d.oy = z.oy; d.oz = z.oz; d.sx = z.sx; d.sy = z.sy; d.sz = z.sz; d.r = z.r; d.h = z.h; d.gracz = z.gracz; d.swiatlo = z.swiatlo; d.czw = z.czw; d.czesci = z.czesci; d.kiedy = z.kiedy;
        d.tulow.set(z.tulow); d.glowa.set(z.glowa);
        System.arraycopy(z.obraz, 0, d.obraz, 0, z.czesci); System.arraycopy(z.ile, 0, d.ile, 0, z.czesci); System.arraycopy(z.skora, 0, d.skora, 0, z.czesci);
    }
    /** Prosi grę o narysowanie istoty jeszcze raz, ale zamiast na ekran wszystko idzie do kopii. */
    static boolean zlap(Kopia do_, EntityRenderState s, CameraRenderState kam, double x, double y, double z, PoseStack ps, boolean naKawalki) {
        Vec3 p = kam.pos;
        zacznij(do_, p.x, p.y, p.z, (float) x, (float) y, (float) z, naKawalki);
        do_.swiatlo = s.lightCoords;
        boolean nazwa = s.nameTag != null; var n = s.nameTag; s.nameTag = null;
        lapie = true;
        try { MC.getEntityRenderDispatcher().submit(s, kam, x, y, z, ps, LAPACZ); } finally { lapie = false; if (nazwa) s.nameTag = n; }
        return koniec();
    }
    /** To samo dla modelu, który podgląd w menu ustawił sobie sam. */
    static boolean zModelu(Kopia do_, PlayerModel m, PoseStack p, net.minecraft.resources.Identifier skora, double kx, double ky, double kz, float sx, float sy, float sz, boolean naKawalki) {
        zacznij(do_, kx, ky, kz, sx, sy, sz, naKawalki);
        do_.swiatlo = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        czesc(MC.getTextureManager().getTexture(skora).getTextureView(), true);
        gracz(m, p);
        idz(m.root(), p, null);
        zamknijCzesc();
        return koniec();
    }
    private static int poczatek;
    private static void czesc(GpuTextureView o, boolean skora) { poczatek = B.position(); k.obraz[k.czesci] = o; k.skora[k.czesci] = skora; }
    private static void zamknijCzesc() { int n = (B.position() - poczatek) / (4 * BAJTY); if (n > 0) k.ile[k.czesci++] = n; }
    private static void gracz(PlayerModel m, PoseStack p) {
        k.gracz = true;
        p.pushPose(); m.root().translateAndRotate(p);
        p.pushPose(); m.body.translateAndRotate(p); k.tulow.set(p.last().pose()); p.popPose();
        m.getHead().translateAndRotate(p); k.glowa.set(p.last().pose());
        p.popPose();
    }
    private static float los() { losy = losy * 1103515245 + 12345; return (losy >>> 16 & 0x7FFF) / 32767f; }

    private static void idz(ModelPart m, PoseStack p, TextureAtlasSprite s) {
        if (!m.visible) return;
        ModelPartAccessor a = (ModelPartAccessor) (Object) m;
        if (a.licho$kostki().isEmpty() && a.licho$dzieci().isEmpty()) return;
        p.pushPose();
        m.translateAndRotate(p);
        if (!m.skipDraw) {
            var poza = p.last();
            Matrix4f t = poza.pose();
            for (ModelPart.Cube c : a.licho$kostki()) for (ModelPart.Polygon w : c.polygons) {
                var v = w.vertices();
                if (v.length != 4) continue;
                for (int i = 0; i < 4; i++) {
                    t.transformPosition(v[i].worldX(), v[i].worldY(), v[i].worldZ(), A);
                    QX[i] = A.x; QY[i] = A.y; QZ[i] = A.z; QU[i] = s == null ? v[i].u() : s.getU(v[i].u()); QV[i] = s == null ? v[i].v() : s.getV(v[i].v());
                    if (A.x < mnx) mnx = A.x; if (A.x > mxx) mxx = A.x; if (A.y < mny) mny = A.y; if (A.y > mxy) mxy = A.y; if (A.z < mnz) mnz = A.z; if (A.z > mxz) mxz = A.z;
                }
                poza.transformNormal(w.normal(), N);
                int nor = ((int) (N.x * 127) & 255) | ((int) (N.y * 127) & 255) << 8 | ((int) (N.z * 127) & 255) << 16;
                int na = 1, nb = 1;
                if (dziel) {
                    na = Mth.clamp(Math.round(dl(0, 1) / .24f), 1, 3); nb = Mth.clamp(Math.round(dl(0, 3) / .24f), 1, 3);
                }
                for (int i = 0; i < na; i++) for (int j = 0; j < nb; j++) plytka(i / (float) na, (i + 1) / (float) na, j / (float) nb, (j + 1) / (float) nb, nor);
            }
        }
        for (ModelPart d : a.licho$dzieci().values()) idz(d, p, s);
        p.popPose();
    }
    private static float dl(int a, int b) { float x = QX[a] - QX[b], y = QY[a] - QY[b], z = QZ[a] - QZ[b]; return Mth.sqrt(x * x + y * y + z * z); }
    private static float po(float[] q, float a, float b) { return Mth.lerp(b, Mth.lerp(a, q[0], q[1]), Mth.lerp(a, q[3], q[2])); }
    private static void plytka(float a0, float a1, float b0, float b1, int nor) {
        if (B.remaining() < 4 * BAJTY) return;
        float am = (a0 + a1) / 2, bm = (b0 + b1) / 2, cx = po(QX, am, bm), cy = po(QY, am, bm), cz = po(QZ, am, bm);
        int barwa = (int) (los() * 255) | (int) (los() * 255) << 8 | (int) (los() * 255) << 16 | 0xFF000000;
        for (int i = 0; i < 4; i++) {
            float a = i == 0 || i == 3 ? a0 : a1, b = i < 2 ? b0 : b1, x = po(QX, a, b), y = po(QY, a, b), z = po(QZ, a, b);
            punkt(x, y, z, barwa, po(QU, a, b), po(QV, a, b), x - cx, y - cy, z - cz, nor);
        }
    }
    private static short s16(float v) { return (short) Mth.clamp(v * 8192, -32767, 32767); }
    private static void punkt(float x, float y, float z, int barwa, float u, float v, float dx, float dy, float dz, int nor) { wpisz(B, x, y, z, barwa, u, v, dx, dy, dz, nor); }
    static void wpisz(ByteBuffer b, float x, float y, float z, int barwa, float u, float v, float dx, float dy, float dz, int nor) {
        b.putFloat(x).putFloat(y).putFloat(z).putInt(barwa).putFloat(u).putFloat(v).putShort(s16(dx)).putShort(s16(dy)).putShort(s16(dz)).putShort((short) 0).putInt(nor);
    }

    // ------------------------------------------------------------------ bryły liczone na bieżąco
    private static final net.minecraft.resources.Identifier BIEL = Styl.id("textures/bialy.png");
    static void otworzBryly(Kopia do_) {
        zacznij(do_, Blask.kx, Blask.ky, Blask.kz, 0, 0, 0, false);
        czesc(MC.getTextureManager().getTexture(BIEL).getTextureView(), false);
        mnx = mny = mnz = -1; mxx = mxy = mxz = 1;
    }
    static boolean zamknijBryly(Kopia k) { zamknijCzesc(); return koniec(); }
    static GpuBufferSlice dane20(Matrix4f widok, int swiatlo, float ziemia, int kol) {
        T.set(0, 0, 0, BRYLA, 0, 0, (swiatlo >> 4 & 15) + 16 * (swiatlo >> 20 & 15), 1, 0, 0, 0, 0, 0, ziemia, 0, 0);
        return RenderSystem.getDynamicUniforms().writeTransform(widok, KOL.set(r(kol), g(kol), b(kol), 1), PRZ.set(0, 0, 0), T);
    }
    private static int barwa(int k, float zar) { return (k >> 16 & 255) | k & 0xFF00 | (k & 255) << 16 | (int) (Mth.clamp(zar, 0, 1) * 255) << 24; }
    /** Graniastosłup od punktu do punktu; a i b to osie w poprzek, r0 i r1 połowa grubości. */
    static void kolec(float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, float ax, float ay, float az, float bx, float by, float bz, int k0, float zar0, int k1, float zar1) {
        if (k == null || B.remaining() < 6 * 4 * BAJTY) return;
        int c0 = barwa(k0, zar0), c1 = barwa(k1, zar1);
        float dl = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        for (int i = 0; i < 4; i++) {
            float p = i == 0 || i == 3 ? 1 : -1, q = i < 2 ? 1 : -1, p2 = i < 2 ? -1 : 1, q2 = i == 0 || i == 3 ? 1 : -1;
            float ux = ax * p + bx * q, uy = ay * p + by * q, uz = az * p + bz * q, wx = ax * p2 + bx * q2, wy = ay * p2 + by * q2, wz = az * p2 + bz * q2;
            float nx = (ux + wx) / 2, ny = (uy + wy) / 2, nz = (uz + wz) / 2;
            int nor = ((int) (nx * 127) & 255) | ((int) (ny * 127) & 255) << 8 | ((int) (nz * 127) & 255) << 16;
            punkt(x0 + ux * r0, y0 + uy * r0, z0 + uz * r0, c0, 0, 0, 0, 0, 0, nor); punkt(x0 + wx * r0, y0 + wy * r0, z0 + wz * r0, c0, r0 * 2, 0, 0, 0, 0, nor);
            punkt(x1 + wx * r1, y1 + wy * r1, z1 + wz * r1, c1, r0 * 2, dl, 0, 0, 0, nor); punkt(x1 + ux * r1, y1 + uy * r1, z1 + uz * r1, c1, 0, dl, 0, 0, 0, nor);
        }
        float d = Math.max(1e-4f, dl), ex = (x1 - x0) / d, ey = (y1 - y0) / d, ez = (z1 - z0) / d;
        for (int s = 0; s < 2; s++) {
            float g = s == 0 ? r0 : r1, x = s == 0 ? x0 : x1, y = s == 0 ? y0 : y1, z = s == 0 ? z0 : z1; int c = s == 0 ? c0 : c1, zn = s == 0 ? -127 : 127;
            if (g < .01f) continue;
            int nor = ((int) (ex * zn) & 255) | ((int) (ey * zn) & 255) << 8 | ((int) (ez * zn) & 255) << 16;
            for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? 1 : -1, q = i < 2 ? 1 : -1; punkt(x + (ax * p + bx * q) * g, y + (ay * p + by * q) * g, z + (az * p + bz * q) * g, c, p * g + g, q * g + g, 0, 0, 0, nor); }
        }
    }

    /** Zbiera gotowe ściany miękkiej peleryny do kopii. */
    private static final Sciany SCIANY = new Sciany();
    private static final class Sciany implements VertexConsumer {
        private int n = -1, nor;
        private void dodaj() { if (n == 3) { for (int i = 0; i < 4; i++) if (QX[i] < mnx) mnx = QX[i]; plytka(0, 1, 0, 1, nor); n = -1; } }
        void koniec() { dodaj(); n = -1; }
        @Override public VertexConsumer addVertex(float x, float y, float z) {
            dodaj(); n++; QX[n] = x; QY[n] = y; QZ[n] = z;
            mnx = Math.min(mnx, x); mxx = Math.max(mxx, x); mny = Math.min(mny, y); mxy = Math.max(mxy, y); mnz = Math.min(mnz, z); mxz = Math.max(mxz, z);
            return this;
        }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setColor(int c) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { QU[n] = u; QV[n] = v; return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { nor = ((int) (x * 127) & 255) | ((int) (y * 127) & 255) << 8 | ((int) (z * 127) & 255) << 16; return this; }
        @Override public VertexConsumer setLineWidth(float f) { return this; }
    }

    /** Kolejka gry, która niczego nie rysuje: modele trafiają do kopii, a reszta jest pomijana. */
    private static final class Lapacz implements SubmitNodeCollector {
        @Override public OrderedSubmitNodeCollector order(int i) { return this; }
        @Override public <S> void submitModel(Model<? super S> m, S stan, PoseStack p, RenderType t, int sw, int na, int kol, TextureAtlasSprite s, int obrys, ModelFeatureRenderer.CrumblingOverlay o) {
            if (k == null || k.czesci >= 31 || t.pipeline() == RenderPipelines.GLINT) return;
            var obrazy = ((RenderTypeAccessor) t).licho$zestaw().getTextures();
            var z = obrazy.get("Sampler0");
            if (z == null) return;
            m.setupAnim(stan);
            boolean gracz = m instanceof PlayerModel && !k.gracz;
            czesc(z.textureView(), gracz || k.czesci == 0);
            if (gracz) gracz((PlayerModel) m, p);
            idz(m.root(), p, s);
            zamknijCzesc();
        }
        @Override public void submitShadow(PoseStack p, float f, List<EntityRenderState.ShadowPiece> l) { }
        @Override public void submitNameTag(PoseStack p, Vec3 v, int i, Component c, boolean b, int j, double d, CameraRenderState k) { }
        @Override public void submitText(PoseStack p, float f, float g, FormattedCharSequence s, boolean b, Font.DisplayMode m, int i, int j, int k, int l) { }
        @Override public void submitFlame(PoseStack p, EntityRenderState s, Quaternionf q) { }
        @Override public void submitLeash(PoseStack p, EntityRenderState.LeashState s) { }
        @Override public void submitModelPart(ModelPart m, PoseStack p, RenderType t, int i, int j, TextureAtlasSprite s, boolean a, boolean b, int k, ModelFeatureRenderer.CrumblingOverlay o, int l) { }
        @Override public void submitBlock(PoseStack p, BlockState b, int i, int j, int k) { }
        @Override public void submitMovingBlock(PoseStack p, MovingBlockRenderState s) { }
        @Override public void submitBlockModel(PoseStack p, RenderType t, BlockStateModel m, float f, float g, float h, int i, int j, int k) { }
        @Override public void submitItem(PoseStack p, ItemDisplayContext c, int i, int j, int k, int[] is, List<BakedQuad> l, RenderType t, ItemStackRenderState.FoilType f) { }
        @Override public void submitCustomGeometry(PoseStack p, RenderType t, SubmitNodeCollector.CustomGeometryRenderer r) {
            if (!(r instanceof pl.licho.stroj.Peleryna.Kawalki w) || k == null || k.czesci >= 31) return;
            var z = ((RenderTypeAccessor) t).licho$zestaw().getTextures().get("Sampler0");
            if (z == null) return;
            czesc(z.textureView(), false);
            w.render(p.last(), SCIANY); SCIANY.koniec();
            zamknijCzesc();
        }
        @Override public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer r) { }
    }

    // ------------------------------------------------------------------ rysowanie
    private static final Matrix4f T = new Matrix4f();
    private static final Vector4f KOL = new Vector4f();
    private static final Vector3f PRZ = new Vector3f();
    static float r(int c) { return (c >> 16 & 255) / 255f; }
    static float g(int c) { return (c >> 8 & 255) / 255f; }
    static float b(int c) { return (c & 255) / 255f; }
    /**
     * Dane dla shadera. u to postęp, material zależy od trybu, a to dowolna liczba, e i f to dodatkowe cztery.
     * dx, dy, dz przesuwają kopię w świecie.
     */
    static GpuBufferSlice dane(Matrix4f widok, Kopia k, int tryb, float czas, float u, float material, float skala, int kol, float alfa, int kol2, float a, float ex, float ey, float ez, float ew, double dx, double dy, double dz) {
        T.set(k.sx, k.sy, k.sz, tryb, czas, u, material, skala, r(kol2), g(kol2), b(kol2), a, ex, ey, ez, ew);
        return RenderSystem.getDynamicUniforms().writeTransform(widok, KOL.set(r(kol), g(kol), b(kol), alfa), PRZ.set((float) (k.ox - Blask.kx + dx), (float) (k.oy - Blask.ky + dy), (float) (k.oz - Blask.kz + dz)), T);
    }
    static float swiatlo(Kopia k) { return (k.swiatlo >> 4 & 15) + 16 * (k.swiatlo >> 20 & 15); }

    static void zwiaz(RenderPass r) { zwiaz(r, P_CIALO); }
    static void zwiaz(RenderPass r, RenderPipeline p) {
        r.setPipeline(p);
        RenderSystem.bindDefaultUniforms(r);
        r.bindTexture("Sampler2", MC.gameRenderer.lightTexture().getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }
    static void rysuj(RenderPass r, Kopia k, GpuBufferSlice u, boolean tylkoSkora) { rysuj(r, k, u, tylkoSkora, false); }
    /** odTylu: najpierw zbroja, potem skóra pod nią, której wtedy nie widać. */
    static void rysuj(RenderPass r, Kopia k, GpuBufferSlice u, boolean tylkoSkora, boolean odTylu) {
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer ind = q.getBuffer(MAKS * 6);
        r.setUniform("DynamicTransforms", u);
        r.setVertexBuffer(0, k.bufor);
        r.setIndexBuffer(ind, q.type());
        int od = 0;
        if (odTylu) for (int i = 0; i < k.czesci; i++) od += k.ile[i];
        for (int j = 0; j < k.czesci; j++) {
            int i = odTylu ? k.czesci - 1 - j : j;
            if (odTylu) od -= k.ile[i];
            if ((!tylkoSkora || k.skora[i]) && !k.obraz[i].isClosed()) {
                r.bindTexture("Sampler0", k.obraz[i], RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                r.drawIndexed(od * 4, 0, k.ile[i] * 6, 1);
            }
            if (!odTylu) od += k.ile[i];
        }
    }
    /** Indeksy muszą być gotowe, zanim zacznie się rysowanie. */
    static void przygotuj() { RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).getBuffer(MAKS * 6); }
    static CommandEncoder karta() { return RenderSystem.getDevice().createCommandEncoder(); }
}
