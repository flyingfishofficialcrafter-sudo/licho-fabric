package pl.licho.efekt;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Dzwieki;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Moduly;

/**
 * Własna pogoda, widoczna tylko na tym ekranie. Miejsce każdej kropli, płatka i lampionu liczy karta graficzna z numeru i czasu,
 * więc procesor wysyła na klatkę tylko kilka liczb. Pod dachem nie pada: mapa wysokości okolicy jest małym obrazkiem.
 */
public final class Pogoda {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final RenderPipeline POTOK = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/pogoda")).withVertexShader(Styl.id("core/pogoda")).withFragmentShader(Styl.id("core/pogoda"))
        .withSampler("Sampler0").withSampler("Sampler1").withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES).build());
    private static final Identifier OBRAZ = Styl.id("textures/pogoda.png"), MAPA = Styl.id("pogoda_mapa");
    private static final int PADA = 0, ZIEMIA = 1, PODMUCH = 2, GROM = 3, KRESKA = 0, OBROT = 1, PRZODEM = 2, STOI = 3, LEZY = 4, KRAG = 5, LAMPION = 6, SMUGA = 7, PIORUN = 8, BLASK = 9;

    /** Jedna warstwa: ile sztuk, w jakim promieniu i wysokości, jak szybko spada, jak się kołysze, wielkość piksela w kratkach, dodatek (długość, czas życia albo promień), barwy, obrazki, czy świeci, ile bierze wiatru, krycie, ziarno. */
    private record W(int poz, int ksz, int ile, float r, float h, float pred, float kolys, float px, float dodat, int k1, int k2, int o0, int oN, boolean swieci, float wiatr, float moc, int ziarno) { }
    private record P(int niebo, float wiatr, int dzwiek, int piorun, W... w) { }
    private static W pada(int ksz, int ile, float r, float h, float pred, float kolys, float px, float dl, int k1, int k2, int o0, int oN, boolean sw, float wi, float moc, int z) { return new W(PADA, ksz, ile, r, h, pred, kolys, px, dl, k1, k2, o0, oN, sw, wi, moc, z); }
    private static W ziem(int ksz, int ile, float r, float zyje, float px, int k1, int k2, int o0, int oN, boolean sw, float moc, int z) { return new W(ZIEMIA, ksz, ile, r, 24, 0, 0, px, zyje, k1, k2, o0, oN, sw, 0, moc, z); }
    private static W podmuch(int ile, float r, float zyje, float px, int k1, int k2, boolean sw, float moc) { return new W(PODMUCH, SMUGA, ile, r, 20, 0, 0, px, zyje, k1, k2, 0, 2, sw, 1, moc, 9); }
    private static final int DESZCZ = 1, WIATR = 2, ZAWIEJA = 3, BIALY = 0xE8EEFF, FIOLET = 0xC48CFF, KREW = 9, PIORA = 11;
    private static final P[] JAKA = {
        new P(5, 1.2f, DESZCZ, 0, pada(KRESKA, 2300, 15, 22, 17, 0, .036f, 17, 0xBCD0E6, 0x5C7894, 0, 1, false, 1, .75f, 0), ziem(STOI, 420, 14, .34f, .036f, 0xC4D6E8, 0x5C7894, 17, 4, false, .8f, 1), ziem(KRAG, 240, 14, .6f, .040f, 0xC4D6E8, 0x5C7894, 0, 1, false, .7f, 2)),
        new P(5, 6.5f, DESZCZ, BIALY, pada(KRESKA, 3300, 15, 22, 23, 0, .036f, 22, 0xB4C8E0, 0x4C6480, 0, 1, false, 1, .80f, 0), ziem(STOI, 620, 14, .30f, .040f, 0xC4D6E8, 0x5C7894, 17, 4, false, .85f, 1), ziem(KRAG, 280, 14, .5f, .042f, 0xC4D6E8, 0x5C7894, 0, 1, false, .7f, 2), podmuch(12, 14, 1.4f, .024f, 0xD4E0EC, 0x7890A8, false, .45f)),
        new P(2, .8f, 0, 0, pada(PRZODEM, 1700, 16, 17, 1.35f, .55f, .034f, 0, 0xF4F8FF, 0x9CB2CC, 12, 4, false, 1, 1, 0), pada(OBROT, 420, 16, 17, 1.05f, .8f, .034f, 0, 0xF4F8FF, 0x9CB2CC, 15, 2, false, 1, 1, 2), ziem(LEZY, 420, 13, 3.5f, .036f, 0xF4F8FF, 0xA8BCD4, 12, 4, false, .9f, 1)),
        new P(5, 11, ZAWIEJA, 0, pada(PRZODEM, 3000, 15, 15, 4.2f, .5f, .036f, 0, 0xF4F8FF, 0x9CB2CC, 12, 3, true, 1, .95f, 0), pada(KRESKA, 1100, 14, 14, 5, .3f, .030f, 12, 0xF4F8FF, 0xA8BCD4, 0, 1, true, 1.5f, .5f, 1), podmuch(34, 14, 1.4f, .028f, 0xF4F8FF, 0xA8BCD4, true, .55f)),
        new P(4, 2.4f, WIATR, 0, pada(OBROT, 720, 16, 14, 1.05f, .65f, .056f, 0, 0xFFB4D4, 0xC05A8C, 0, 3, false, 1, 1, 0), ziem(LEZY, 320, 13, 7, .056f, 0xFFB4D4, 0xC05A8C, 0, 3, false, 1, 1), podmuch(10, 14, 2.4f, .026f, 0xFFE4F0, 0xE090B4, false, .7f)),
        new P(3, 2.8f, WIATR, 0, pada(OBROT, 190, 16, 14, 1.25f, .9f, .054f, 0, 0xF0B434, 0xA85C14, 3, 4, false, 1, 1, 0), pada(OBROT, 170, 16, 14, 1.35f, .9f, .054f, 0, 0xE8742C, 0x8C3010, 3, 4, false, 1, 1, 1), pada(OBROT, 110, 16, 14, 1.2f, .9f, .054f, 0, 0xC83C28, 0x6C1410, 3, 4, false, 1, 1, 2),
            ziem(LEZY, 120, 13, 8, .054f, 0xF0B434, 0xA85C14, 3, 4, false, 1, 3), ziem(LEZY, 120, 13, 9, .054f, 0xE8742C, 0x8C3010, 3, 4, false, 1, 4), podmuch(9, 14, 2.4f, .026f, 0xFFE8B8, 0xD09848, false, .65f)),
        new P(17, 1.6f, WIATR, 0, pada(OBROT, 900, 16, 15, .85f, .7f, .052f, 0, 0x948C88, 0x3C3634, 7, 3, false, 1, 1, 0), pada(PRZODEM, 420, 15, 11, -1.1f, .8f, .034f, 0, 0xFF9C38, 0xD0400E, 27, 1, true, .7f, 1, 1), pada(PRZODEM, 380, 15, 11, -1.5f, 1, .040f, 0, 0xFFC860, 0xE0600E, 29, 1, true, .8f, 1, 2), ziem(LEZY, 280, 13, 5, .052f, 0x847C78, 0x3C3634, 7, 3, false, .9f, 3)),
        new P(7, .5f, 0, 0, pada(BLASK, 170, 44, 32, -.55f, 1.3f, .125f, 2.9f, 0xFFB44C, 0xB8521A, 23, 1, true, 1, .55f, 0), pada(LAMPION, 170, 44, 32, -.55f, 1.3f, .125f, 0, 0xFFB850, 0xA84414, 23, 1, true, 1, 1, 0), pada(PRZODEM, 170, 16, 12, -.35f, .9f, .040f, 0, 0xFFD070, 0xC86414, 29, 1, true, 1, .9f, 1)),
        new P(7, 11, 0, 0, pada(KRESKA, 60, 62, 58, 24, 0, .110f, 62, 0x9CD0FF, 0x5064E0, 0, 2, true, 1, .95f, 0), pada(BLASK, 60, 62, 58, 24, 0, .110f, 1.9f, 0x9CD0FF, 0x5064E0, 0, 2, true, 1, .8f, 0), pada(PRZODEM, 60, 62, 58, 24, 0, .110f, 0, 0xCCE8FF, 0x5064E0, 22, 1, true, 1, 1, 0),
            pada(PRZODEM, 420, 16, 14, .5f, .5f, .028f, 0, 0xCCE8FF, 0x5C74E8, 21, 1, true, .04f, .95f, 1), ziem(STOI, 40, 14, .7f, .040f, 0xCCE8FF, 0x5C74E8, 21, 2, true, 1, 2)),
        new P(16, .8f, DESZCZ, 0, pada(KRESKA, 1900, 15, 22, 15, 0, .042f, 15, 0xC8242E, 0x5C0810, 0, 1, false, 1, .95f, 0), ziem(STOI, 460, 14, .4f, .042f, 0xC8242E, 0x5C0810, 17, 4, false, 1, 1), ziem(KRAG, 240, 14, .7f, .044f, 0xC8242E, 0x5C0810, 0, 1, false, 1, 2)),
        new P(18, 9, ZAWIEJA, FIOLET, pada(KRESKA, 900, 15, 20, 9, 0, .034f, 24, 0xC890FF, 0x5C28B4, 0, 1, true, 1.4f, .6f, 0), pada(OBROT, 420, 16, 14, -.5f, .9f, .048f, 0, 0xD8A0FF, 0x7A34D0, 28, 1, true, .15f, 1, 1), pada(PRZODEM, 360, 16, 13, -.9f, .7f, .036f, 0, 0xF0C8FF, 0x9040E0, 29, 1, true, .4f, 1, 2), podmuch(18, 14, 1.8f, .030f, 0xD8A0FF, 0x7A34D0, true, .65f)),
        new P(9, 1.5f, WIATR, 0, pada(OBROT, 380, 16, 15, 1.0f, .9f, .044f, 0, 0x5C5248, 0x15110C, 10, 2, false, 1, 1, 0), pada(PRZODEM, 520, 16, 12, -.8f, .9f, .040f, 0, 0xF2CB2E, 0xB07A10, 29, 1, true, .7f, 1, 1), ziem(LEZY, 150, 13, 8, .044f, 0x5C5248, 0x15110C, 10, 2, false, 1, 2), podmuch(9, 14, 2.4f, .030f, 0xF2CB2E, 0xB07A10, true, .6f))};

    private static float moc;
    private static int jaka = -1;
    private static long poprzednia;
    private static DynamicTexture mapa;
    private static int mx, mz, odMapy;
    private static float piorunX, piorunY, piorunZ; private static double pkx, pky, pkz; private static long piorunOd, piorunNast; private static int piorunZi; private static float zaIle = -1, jakDaleko;
    private Pogoda() { }
    public static void start() { }

    /** Czy pogoda ma teraz być. */
    private static float cel() {
        if (!Moduly.WPOG.wl || MC.level == null || MC.player == null) return 0;
        return Moduly.WPOG_KIEDY.v == 0 ? 1 : MC.level.getRainLevel(1) > .2f ? 1 : 0;
    }
    /** Niebo, które pasuje do pogody, w numeracji własnego nieba; 0, gdy ma zostać to, co było. */
    public static int niebo() { return moc > 0 && cel() > 0 && Moduly.WPOG_NIEBO.v && !(MC.level.dimension() == Level.NETHER) ? JAKA[Moduly.WPOG_JAKA.v].niebo : 0; }
    /** Czy nasza pogoda zasłania deszcz z gry. */
    public static boolean zamiast() { return Moduly.WPOG.wl; }

    public static void tick() {
        float c = cel();
        if (MC.level == null) { moc = 0; piorunOd = 0; return; }
        if (c > 0 && jaka != Moduly.WPOG_JAKA.v) { if (moc <= .05f || jaka < 0) jaka = Moduly.WPOG_JAKA.v; else c = 0; } // stara najpierw znika
        moc = Mth.clamp(moc + (c > 0 ? .05f : -.08f), 0, 1);
        if (moc <= 0) { Szum.cel = 0; piorunNast = 0; return; }
        BlockPos b = BlockPos.containing(MC.gameRenderer.getMainCamera().position());
        if (mapa == null || Math.abs(b.getX() - 32 - mx) > 3 || Math.abs(b.getZ() - 32 - mz) > 3 || ++odMapy >= 20) zmierz(b);
        P p = JAKA[jaka]; long t = pl.licho.Zegar.ms();
        boolean dach = MC.level.getHeight(Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) > b.getY() + 1;
        Szum.graj(p.dzwiek, moc * Moduly.WPOG_GLOS.f() / 100 * (dach ? .45f : 1), dach);
        if (p.piorun != 0 && Moduly.WPOG_GROMY.v && moc >= 1) {
            if (piorunNast == 0) piorunNast = t + 1500; else if (t > piorunNast) uderz(t);
            if (zaIle > 0 && (zaIle -= .05f) <= 0) Dzwieki.pogoda(p.piorun == BIALY ? "grzmot" : "pogoda.kres", .9f + (float) Math.random() * .2f, Moduly.WPOG_GLOS.f() / 100 * jakDaleko);
        }
    }
    private static void uderz(long t) {
        ThreadLocalRandom l = ThreadLocalRandom.current(); float a = l.nextFloat() * Mth.TWO_PI, d = 26 + l.nextFloat() * 44; var k = MC.gameRenderer.getMainCamera().position();
        pkx = k.x + Mth.cos(a) * d; pkz = k.z + Mth.sin(a) * d; int y = MC.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(pkx), Mth.floor(pkz)); pky = y > MC.level.getMinY() + 1 ? y : k.y - 4;
        piorunOd = t; piorunNast = t + 3500 + l.nextLong(8500); piorunZi = l.nextInt(100_000); zaIle = d / 60; jakDaleko = 1.25f - d / 90;
        if (!MC.options.hideLightningFlash().get()) MC.level.setSkyFlashTime(2);
    }
    /** Do filmów i zrzutów: piorun w tym miejscu, teraz. */
    public static void uderzTu(double x, double y, double z, int ziarno) { pkx = x; pky = y; pkz = z; piorunZi = ziarno; piorunOd = pl.licho.Zegar.ms(); }
    /** Od razu pełna pogoda, bez powolnego wejścia. */
    public static void odRazu() { jaka = Moduly.WPOG_JAKA.v; moc = 1; }

    private static void zmierz(BlockPos b) {
        if (mapa == null) { mapa = new DynamicTexture(() -> "Licho: gdzie pada", new NativeImage(64, 64, true)); MC.getTextureManager().register(MAPA, mapa); }
        odMapy = 0; mx = b.getX() - 32; mz = b.getZ() - 32;
        NativeImage o = mapa.getPixels(); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        LevelChunk c = null; int cx = Integer.MAX_VALUE, cz = 0;
        for (int z = 0; z < 64; z++) for (int x = 0; x < 64; x++) {
            int X = mx + x, Z = mz + z;
            if (c == null || X >> 4 != cx || Z >> 4 != cz) { cx = X >> 4; cz = Z >> 4; c = MC.level.getChunk(cx, cz); }
            int h = c.getHeight(Heightmap.Types.MOTION_BLOCKING, X & 15, Z & 15) + 1, v = Mth.clamp(h + 64, 0, 65535);
            boolean woda = !c.getFluidState(q.set(X, h - 1, Z)).isEmpty();
            o.setPixel(x, z, 0xFF000000 | (v >> 8) << 16 | (v & 255) << 8 | (woda ? 255 : 0));
        }
        mapa.upload();
    }

    public static void rysuj(Matrix4f widok) {
        long n = pl.licho.Zegar.nano(); float dt = Mth.clamp((n - poprzednia) / 1e9f, 0, .1f); poprzednia = n;
        if (moc <= 0 || jaka < 0 || mapa == null || MC.level == null || pl.licho.Potoki.POGODA.zle) return;
        var kam = MC.gameRenderer.getMainCamera();
        if (!Niebo.wolno(kam)) return;
        long dz = MC.level.getDayTime() % 24000;
        float dzien = MC.level.dimension() == Level.OVERWORLD ? Mth.clamp(Mth.cos((dz - 6000) / 24000f * Mth.TWO_PI) * 2.2f + .5f, .26f, 1) : .65f;
        warstwy(widok, kam.position().x, kam.position().y, kam.position().z, n, dt, Niebo.moc() > 0 ? Niebo.silaSwiatla(dzien) : dzien, moc * (Moduly.WPOG_WALKA.v && Walka.trwa() ? .45f : 1), false);
    }
    /** To samo w okienku menu, nad płaską ziemią na wysokości zero. */
    static void wOknie(Matrix4f widok, double x, double y, double z, long n, float dt) {
        if (!Moduly.WPOG.wl || pl.licho.Potoki.POGODA.zle) return;
        int stara = jaka; jaka = Moduly.WPOG_JAKA.v;
        if (mapa == null) { mapa = new DynamicTexture(() -> "Licho: gdzie pada", new NativeImage(64, 64, true)); MC.getTextureManager().register(MAPA, mapa); }
        warstwy(widok, x, y, z, n, dt, Powietrze.nocWOknie ? .4f : 1, 1, true); if (moc > 0) jaka = stara;
    }

    private static void warstwy(Matrix4f widok, double x, double y, double z, long n, float dt, float jasno, float ile, boolean plasko) {
        P p = JAKA[jaka]; float czas = (float) (n / 1e9 % 3600), si = Moduly.WPOG_WIATR.f() / 100, roz = Moduly.WPOG_ROZM.f(), wi = p.wiatr * si; double ki = 35 * Mth.DEG_TO_RAD;
        float wiX = (float) Math.cos(ki) * wi, wiZ = (float) Math.sin(ki) * wi;
        RenderTarget e = MC.getMainRenderTarget(); long t = pl.licho.Zegar.ms();
        var obraz = MC.getTextureManager().getTexture(OBRAZ).getTextureView(); var gdzie = mapa.getTextureView();
        boolean grom = p.piorun != 0 && piorunOd != 0 && t - piorunOd < 480 && !plasko;
        GpuBufferSlice[] u = new GpuBufferSlice[p.w.length + 1]; int[] sztuk = new int[u.length]; float gest = Moduly.WPOG_ILE.f() / 100;
        for (int i = 0; i < p.w.length; i++) {
            W w = p.w[i]; double lx = 2 * w.r;
            sztuk[i] = Math.round(w.ile * gest) * (w.ksz == LAMPION ? 6 : w.ksz == SMUGA ? 32 : 1); if (w.poz == PODMUCH && wi < .3f) sztuk[i] = 0;
            float kr = w.poz == ZIEMIA || w.poz == PODMUCH ? (float) lx : 0;
            Matrix4f m = new Matrix4f(mod(x, lx), mod(y, kr > 0 ? 1 : w.h), mod(z, lx), w.moc * ile, plasko ? 1e6f : (float) (x - mx), (float) y, plasko ? 0 : (float) (z - mz), jasno, wiX * w.wiatr, wiZ * w.wiatr, w.pred, w.kolys * Math.min(1, .4f + si * .6f), w.r, w.h, w.px * roz, w.o0 | w.oN << 6);
            u[i] = RenderSystem.getDynamicUniforms().writeTransform(widok, new Vector4f((w.k1 >> 16 & 255) / 255f, (w.k1 >> 8 & 255) / 255f, (w.k1 & 255) / 255f, w.dodat * (w.ksz == BLASK ? roz : 1)), new Vector3f(czas, w.poz | w.ksz << 4 | (w.swieci ? 256 : 0) | (jaka == KREW || jaka == PIORA ? 8 : 0) | w.ziarno << 9, Blask.kolor565(w.k2)), m);
        }
        if (grom) {
            Matrix4f m = new Matrix4f((float) (pkx - x), (float) (pky - y), (float) (pkz - z), 1, 0, 0, 0, (t - piorunOd) / 480f, 0, 0, 0, 0, 0, 62, .085f, piorunZi);
            u[p.w.length] = RenderSystem.getDynamicUniforms().writeTransform(widok, new Vector4f((p.piorun >> 16 & 255) / 255f, (p.piorun >> 8 & 255) / 255f, (p.piorun & 255) / 255f, 0), new Vector3f(czas, GROM | PIORUN << 4 | 256, Blask.kolor565(p.piorun)), m); sztuk[p.w.length] = 48;
        }
        try (RenderPass r = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Licho: pogoda", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            r.setPipeline(POTOK); RenderSystem.bindDefaultUniforms(r);
            r.bindTexture("Sampler0", obraz, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)); r.bindTexture("Sampler1", gdzie, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            for (int i = 0; i < u.length; i++) if (sztuk[i] > 0) { r.setUniform("DynamicTransforms", u[i]); r.draw(0, sztuk[i] * 6); }
        }
    }
    private static float mod(double a, double b) { return (float) (a - Math.floor(a / b) * b); }

    /** Deszcz albo wiatr w tle: co chwilę wchodzi następne nagranie z gry. */
    private static final class Szum extends AbstractTickableSoundInstance {
        private static final String[] CO = {"", "deszcz.0", "pogoda.wiatr.0", "pogoda.zawieja.0"};
        private static float cel, wspolna; private static int gra; private static long nastepny;
        private final int co; private final float ton;
        private Szum(int co, boolean dach) {
            super(SoundEvent.createVariableRangeEvent(Styl.id(CO[co])), SoundSource.WEATHER, RandomSource.create());
            this.co = co; relative = true; attenuation = Attenuation.NONE; volume = Math.max(.001f, wspolna); ton = (dach && co == DESZCZ ? .6f : 1) * (.92f + random.nextFloat() * .16f); pitch = ton; x = random.nextFloat() * 6 - 3; z = 2;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { float c = co == gra ? cel : 0; volume += (c - volume) * .10f; wspolna = volume; if (c == 0 && volume < .004f) stop(); }
        static void graj(int co, float moc, boolean dach) {
            if (gra != co) { gra = co; wspolna = 0; nastepny = 0; } cel = co == 0 ? 0 : moc; long t = pl.licho.Zegar.ms();
            if (co == 0 || moc <= 0 || t < nastepny) return;
            nastepny = t + (co == DESZCZ ? 450 + (long) (Math.random() * 350) : 2600 + (long) (Math.random() * 1800)); MC.getSoundManager().play(new Szum(co, dach));
        }
    }
}
