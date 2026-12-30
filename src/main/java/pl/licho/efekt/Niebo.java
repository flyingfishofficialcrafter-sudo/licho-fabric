package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Nieba do wyboru: przejścia między nimi, światło świata i kolor dali. Same obrazy liczy {@link NieboZywe}. */
public final class Niebo {
    public static final Identifier MINIATURY = Styl.id("textures/niebo/miniatury2.png");
    private static final RenderPipeline P_DAL = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/niebo_dal")).withVertexShader(Styl.id("core/pelny")).withFragmentShader(Styl.id("core/dal"))
        .withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES).build());

    private static GpuBuffer kostka;
    private static float noc;
    private static boolean swiat;
    private static int teraz = -1, przedtem = -1;
    private static long zmiana;
    private Niebo() { }

    public static void start() { NieboZywe.start(); }
    public static String id(int nr) { return NieboZywe.W[nr].id; }
    public static long policzone() { return NieboZywe.policzone; }
    /** Niebo wchodzi dopiero po terenie, więc karta nie liczy go tam, gdzie i tak stoją klocki. */
    public static boolean czeka, grzmot;

    /** Własna pogoda może na swój czas zmienić niebo na pasujące. */
    private static int ktore() { int p = Pogoda.niebo(); return p > 0 ? p : Moduly.NIEBO_KTORE.v; }
    public static boolean wlaczone() { return Moduly.NIEBO.wl || Pogoda.niebo() > 0; }
    private static boolean wl() { return wlaczone() && ktore() > 0 && !pl.licho.Potoki.NIEBO.zle; }
    /** Woda, lawa, śnieg, ślepota i ciemność zostają takie, jak chce gra. */
    public static boolean wolno(Camera c) {
        return c.getFluidInCamera() == FogType.NONE && !(c.entity() instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS)));
    }
    /** Jak mocno widać nasze niebo: 0 wcale, 1 w całości. */
    public static float moc() { return !wl() || !swiat ? 0 : Moduly.NIEBO_KIEDY.v == 0 || Pogoda.niebo() > 0 ? 1 : noc; }
    public static void stan(SkyRenderState s) {
        swiat = s.skybox == DimensionType.Skybox.OVERWORLD || s.skybox == DimensionType.Skybox.END && Moduly.NIEBO_END.v;
        noc = s.skybox == DimensionType.Skybox.END ? 1 : Mth.clamp(s.starBrightness * 2.4f, 0, 1);
    }

    /** Kolor dali. Przy zmianie nieba przechodzi płynnie, tak jak samo niebo. */
    private static int mglaNr(int nr) { return 0xFF000000 | NieboZywe.mgla(nr); }
    private static int horyzont() { int nr = teraz >= 0 ? teraz : ktore() - 1; return przedtem < 0 ? mglaNr(nr) : Styl.miks(mglaNr(przedtem), mglaNr(nr), Math.clamp((pl.licho.Zegar.nano() - zmiana) / 9e8f, 0, 1)); }
    private static float jasno(int nr) { return NieboZywe.W[nr].jasno; }
    private static int barwa(int nr) { return 0xFF000000 | NieboZywe.barwa(nr); }
    public static Vector4f mgla(Vector4f v) {
        float m = moc() * .92f, j = Moduly.NIEBO_JASN.f() / 100;
        if (m <= 0) return v;
        int k = horyzont(), o = odcien();
        return new Vector4f(Mth.lerp(m, v.x, Math.min(1, (k >> 16 & 255) / 255f * j * NieboZywe.odc(o, 16))), Mth.lerp(m, v.y, Math.min(1, (k >> 8 & 255) / 255f * j * NieboZywe.odc(o, 8))), Mth.lerp(m, v.z, Math.min(1, (k & 255) / 255f * j * NieboZywe.odc(o, 0))), v.w);
    }
    private static int odcien() { return Moduly.NIEBO_ODC_WL.v ? Moduly.NIEBO_ODC.kolor() : 0xFFFFFF; }
    public static int barwaSwiatla(int v) { float m = moc(); return m <= 0 || !Moduly.NIEBO_SWIATLO.v ? v : Styl.miks(v, barwa(ktore() - 1), m * (ktore() == 1 ? .30f : .75f)); }
    public static float silaSwiatla(float v) { float m = moc(), j; return m <= 0 || !Moduly.NIEBO_SWIATLO.v || (j = jasno(ktore() - 1)) < 0 ? v : Mth.lerp(m, v, Math.max(v * .55f, j)); }

    /** Rysuje niebo za wszystkim. Zwraca true, gdy zasłania całe niebo gry. */
    public static void rysuj(Matrix4f widok) {
        float m = moc();
        if (m <= 0) { teraz = -1; return; }
        int chce = ktore() - 1;
        long n = pl.licho.Zegar.nano();
        // szybkie przeklikiwanie: najpierw kończy się jedno przejście, dopiero potem rusza następne
        if (chce != teraz && (teraz < 0 || przedtem < 0)) { przedtem = teraz; teraz = chce; zmiana = n; }
        int nr = teraz;
        NieboZywe.takt(nr, n);
        if (!NieboZywe.gotowe(nr)) zmiana = n;
        float od = Moduly.NIEBO_KIEDY.v == 1 && przedtem < 0 ? 1 : (n - zmiana) / (chce != teraz ? 3e8f : 9e8f);
        if (od < 1 && przedtem >= 0) jedno(przedtem, m, 1, widok, n);
        else if (przedtem >= 0) { przedtem = -1; NieboZywe.poPrzejsciu(); }
        jedno(nr, m, Math.min(od, 1) * 1.02f, widok, n);
    }
    /** Niebo w okienku menu, także bez świata. Ustawienie jest wspólne, więc policzone chmury też. */
    static boolean podglad(Matrix4f widok) {
        if (!wl()) return false;
        int nr = ktore() - 1;
        long n = pl.licho.Zegar.nano();
        boolean samo = Minecraft.getInstance().level == null || moc() <= 0;
        if (samo) NieboZywe.takt(nr, n);
        if (!NieboZywe.gotowe(nr)) return false;
        if (samo) NieboZywe.poPrzejsciu();
        jedno(nr, 1, 1.02f, widok, n);
        return true;
    }
    static int horyzontWOknie() {
        int k = mglaNr(ktore() - 1), o = odcien();
        float j = Moduly.NIEBO_JASN.f() / 100;
        return 0xFF000000 | Math.min(255, Math.round((k >> 16 & 255) * j * NieboZywe.odc(o, 16))) << 16 | Math.min(255, Math.round((k >> 8 & 255) * j * NieboZywe.odc(o, 8))) << 8 | Math.min(255, Math.round((k & 255) * j * NieboZywe.odc(o, 0)));
    }
    /** Shadery malują dal w kolorze własnego nieba. Ta warstwa wtapia ją w nasze i lekko przygasza świat pod ciemnym niebem. */
    public static void dal() {
        float m = moc(), j = Moduly.NIEBO_JASN.f() / 100;
        int nr = ktore() - 1, k = horyzont();
        Minecraft mc = Minecraft.getInstance();
        RenderTarget e = mc.getMainRenderTarget();
        float ciemniej = Moduly.NIEBO_SWIATLO.v ? Mth.lerp(m * (1 - noc), 1, .35f + .65f * (jasno(nr) < 0 ? 1 : jasno(nr))) : 1;
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(Math.min(1, (k >> 16 & 255) / 255f * j), Math.min(1, (k >> 8 & 255) / 255f * j), Math.min(1, (k & 255) / 255f * j), m), new Vector3f(mc.options.getEffectiveRenderDistance() * 16, ciemniej, 0), new Matrix4f());
        try (RenderPass r = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Licho: dal", e.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(P_DAL);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", e.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            r.draw(0, 3);
        }
    }
    private static void jedno(int nr, float krycie, float odslona, Matrix4f widok, long n) {
        if (kostka == null) kostka = zbuduj();
        NieboZywe.rysuj(nr, krycie, odslona, widok, n, kostka);
    }

    private static GpuBuffer zbuduj() {
        try (ByteBufferBuilder b = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX.getVertexSize())) {
            BufferBuilder q = new BufferBuilder(b, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            for (int i = 0; i < 6; i++) {
                Matrix4f m = new Matrix4f();
                switch (i) { case 1 -> m.rotationX(Mth.HALF_PI); case 2 -> m.rotationX(-Mth.HALF_PI); case 3 -> m.rotationX(Mth.PI); case 4 -> m.rotationZ(Mth.HALF_PI); case 5 -> m.rotationZ(-Mth.HALF_PI); default -> { } }
                float u = i % 3 / 3f, v = i / 3 / 2f;
                q.addVertex(m, -1, -1, -1).setUv(u, v); q.addVertex(m, -1, -1, 1).setUv(u, v + .5f);
                q.addVertex(m, 1, -1, 1).setUv(u + 1 / 3f, v + .5f); q.addVertex(m, 1, -1, -1).setUv(u + 1 / 3f, v);
            }
            try (MeshData d = q.buildOrThrow()) { return RenderSystem.getDevice().createBuffer(() -> "Licho: kostka nieba", GpuBuffer.USAGE_VERTEX, d.vertexBuffer()); }
        }
    }
}
