package pl.licho.bron;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Tarcze, kryształy i kotwice: zupełnie nowe z klocków albo zwykłe z gry w kolorach gracza. Miejsce, wielkość trafienia i działanie zostają z gry, a ładunki kotwicy zawsze widać. */
public final class Obrona {
    /** Pierwsza pozycja to wygląd z gry, który można przemalować. */
    public static final String[] TARCZE = {"t_gra", "t_licho", "t_kalkan", "t_wiking", "t_smok", "t_torii", "t_energia", "t_lod", "t_nether", "t_kres"}, TARCZE_N = {"Zwykła z gry", "Oko Licha", "Husarska", "Wiking", "Smocza łuska", "Brama torii", "Pole siłowe", "Lodowa", "Nether", "Kres"};
    public static final String[] KRYSZTALY = {"k_gra", "k_oko", "k_gyro", "k_lod", "k_lampion", "k_czaszka", "k_planeta", "k_portal", "k_beacon"}, KRYSZTALY_N = {"Zwykły z gry", "Oko", "Żyroskop", "Bryła lodu", "Lampion", "Czaszka", "Planeta", "Portal", "Magiczna latarnia"};
    public static final String[] KOTWICE = {"gra", "oko", "reaktor", "galaktyka", "lawa", "czaszka"}, KOTWICE_N = {"Zwykła z gry", "Oko Licha", "Reaktor", "Portal", "Wulkan", "Czaszka"};
    public static final String[] EFEKTY = Klocki.EFEKTY;
    private static final Identifier IKONY = Styl.id("textures/bron/ob/ikony.png");
    private static final Map<String, Klocki> SIATKI = new HashMap<>();
    private Obrona() { }

    private static Klocki siatka(String id) { return SIATKI.computeIfAbsent(id, Klocki::wczytaj); }

    // ------------------------------------------------------------------ zwykłe rzeczy w kolorach gracza
    private static final Identifier TARCZA_FARBA = Styl.id("farba/tarcza"), KRYSZTAL_FARBA = Styl.id("farba/krysztal"), TARCZA_GRY = Identifier.withDefaultNamespace("textures/entity/shield_base_nopattern.png"), KRYSZTAL_GRY = Identifier.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
    private static boolean gotowaTarcza, gotowyKrysztal;
    /** Po zmianie koloru albo paczek tekstury powstają od nowa, dopiero gdy są potrzebne. */
    static void odswiez() { gotowaTarcza = gotowyKrysztal = false; }
    static boolean malowanyKrysztal() { return Moduly.KRYSZTAL.wl && Moduly.KRYSZTAL_RECE.v && Moduly.KRYSZTAL_WZOR.v == 0 && Moduly.KRYSZTAL_FARBA.v; }
    /** Tarcza ze wzorem ze sztandaru zostaje z gry, żeby było widać wzór gracza. */
    static boolean zostaw(ItemStack s) {
        if (s.is(Items.SHIELD)) return Moduly.TARCZA_WZOR.v == 0 && (s.has(DataComponents.BASE_COLOR) || !s.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().isEmpty());
        return false;
    }
    private static float jasno(int c) { return ((c >> 16 & 255) * .30f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255; }
    private static int farba(int kolor, float t) {
        int o = 0xFF;
        for (int i = 16; i >= 0; i -= 8) { float k = kolor >> i & 255, x = t < .6f ? k * (.22f + .78f * t / .6f) : k + (255 - k) * .6f * (t - .6f) / .4f; o = o << 8 | Math.round(x); }
        return o;
    }
    /** grupa mówi, w którym kolorze jest punkt; -1 zostawia go takim, jaki był. */
    private interface Grupa { int ktora(int c, float x, float y); }
    private static void maluj(Identifier skad, Identifier cel, Grupa g, int... kolory) {
        Minecraft mc = Minecraft.getInstance();
        try (InputStream s = mc.getResourceManager().open(skad)) {
            NativeImage o = NativeImage.read(s);
            int w = o.getWidth(), h = o.getHeight();
            float[] a = new float[kolory.length], b = new float[kolory.length];
            java.util.Arrays.fill(a, 1);
            for (int e = 0; e < 2; e++) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int c = o.getPixel(x, y);
                if (c >>> 24 < 16) continue;
                int k = g.ktora(c, (x + .5f) / w, (y + .5f) / h);
                if (k < 0) continue;
                float j = jasno(c);
                if (e == 0) { a[k] = Math.min(a[k], j); b[k] = Math.max(b[k], j); }
                else o.setPixel(x, y, farba(kolory[k], b[k] - a[k] < .03f ? .6f : .12f + .5f * j + .38f * (j - a[k]) / (b[k] - a[k])));
            }
            mc.getTextureManager().register(cel, new DynamicTexture(() -> "Licho: " + cel.getPath(), o));
        } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się przemalować {}", skad, e); }
    }
    private static RenderType tarczaGry() {
        if (!Moduly.TARCZA_FARBA.v) return RenderTypes.entityCutoutNoCull(TARCZA_GRY);
        if (!gotowaTarcza) { gotowaTarcza = true; maluj(TARCZA_GRY, TARCZA_FARBA, (c, x, y) -> { int r = c >> 16 & 255, b = c & 255; return Math.max(r, c >> 8 & 255) - b > 26 ? 0 : 1; }, Moduly.TARCZA_DREWNO.kolor(), Moduly.TARCZA_OKUCIE.kolor()); }
        return RenderTypes.entityCutoutNoCull(TARCZA_FARBA);
    }
    private static RenderType krysztalGry() {
        if (!Moduly.KRYSZTAL_FARBA.v) return RenderTypes.entityCutoutNoCull(KRYSZTAL_GRY);
        if (!gotowyKrysztal) { gotowyKrysztal = true; maluj(KRYSZTAL_GRY, KRYSZTAL_FARBA, (c, x, y) -> y >= .5f ? 2 : x < .5f ? 0 : 1, Moduly.KRYSZTAL_SZKLO.kolor(), Moduly.KRYSZTAL_SRODEK.kolor(), Moduly.KRYSZTAL_PODST.kolor()); }
        return RenderTypes.entityCutoutNoCull(KRYSZTAL_FARBA);
    }

    public static void start() {
        pl.licho.mixin.SpecialModelRenderersAccessor.licho$rodzaje().put(Styl.id("tarcza"), Tarcza.Wpis.KODEK);
        for (int i = 0; i < KOTWICE.length; i++) for (int n = 0; n < 5; n++) { String s = KOTWICE[i] + "_" + n; KLUCZE[i][n] = ExtraModelKey.create(() -> "Licho: kotwica " + s); }
        ModelLoadingPlugin.register(c -> { for (int i = 0; i < KOTWICE.length; i++) for (int n = 0; n < 5; n++) c.addModel(KLUCZE[i][n], SimpleUnbakedExtraModel.blockStateModel(Styl.id("block/kotwica/" + KOTWICE[i] + "_" + n))); });
        BlockRenderLayerMap.putBlock(Blocks.RESPAWN_ANCHOR, ChunkSectionLayer.CUTOUT);
        ColorProviderRegistry.BLOCK.register((s, l, p, i) -> i == 1 ? Moduly.KOTWICA_LADUNEK.kolor() | 0xFF000000 : i == 0 ? Moduly.KOTWICA_KAMIEN.kolor() | 0xFF000000 : -1, Blocks.RESPAWN_ANCHOR);
        Moduly.TARCZA.poZmianie = Moduly.KRYSZTAL.poZmianie = Zbrojownia::wybrano;
        Moduly.KOTWICA.poZmianie = () -> { Zbrojownia.wybrano(); Minecraft mc = Minecraft.getInstance(); if (mc.levelRenderer != null && mc.level != null && ktoraKotwica() != narysowana) mc.levelRenderer.allChanged(); };
    }
    /** Obrazek do wyboru w menu: tarcze w pierwszym rzędzie, kryształy w drugim. */
    public static void ikona(GuiGraphics g, boolean krysztal, int nr, int x, int y, int b) {
        if (nr > 0) { g.blit(RenderPipelines.GUI_TEXTURED, IKONY, x, y, nr * 96, krysztal ? 96 : 0, b, b, 96, 96, 1152, 192); return; }
        if (krysztal) { Kolorki.rysuj(g, Kolorki.KRYSZTAL, Moduly.KRYSZTAL_FARBA.v ? Moduly.KRYSZTAL_SZKLO.kolor() | 0xFF000000 : 0, x, y, b); return; }
        tarczaGry();
        int w = b * 12 / 22;
        g.blit(RenderPipelines.GUI_TEXTURED, Moduly.TARCZA_FARBA.v ? TARCZA_FARBA : TARCZA_GRY, x + (b - w) / 2, y, 64, 64, w, b, 12 * 64, 22 * 64, 64 * 64, 64 * 64);
    }
    public static void ikonaKotwicy(GuiGraphics g, int nr, int x, int y, int b) {
        TextureAtlas a = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
        if (nr > 0) { g.blitSprite(RenderPipelines.GUI_TEXTURED, a.getSprite(Styl.id("block/kotwica/" + KOTWICE[nr] + "_3")), x, y, b, b); return; }
        if (!Moduly.KOTWICA_FARBA.v) { g.blitSprite(RenderPipelines.GUI_TEXTURED, a.getSprite(Identifier.withDefaultNamespace("block/respawn_anchor_side3")), x, y, b, b); return; }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, a.getSprite(Styl.id("block/kotwica/gra_side3_k")), x, y, b, b, Moduly.KOTWICA_KAMIEN.kolor() | 0xFF000000);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, a.getSprite(Styl.id("block/kotwica/gra_side3_s")), x, y, b, b, Moduly.KOTWICA_LADUNEK.kolor() | 0xFF000000);
    }

    // ------------------------------------------------------------------ kotwica
    @SuppressWarnings("unchecked") private static final ExtraModelKey<BlockStateModel>[][] KLUCZE = new ExtraModelKey[KOTWICE.length][5];
    private static volatile int narysowana = -1;
    /** Numer wyglądu razem z kolorami, żeby świat przebudował się tylko wtedy, gdy coś się zmieniło. */
    private static int ktoraKotwica() { return !zmienionaKotwica() ? -1 : Moduly.KOTWICA_WZOR.v > 0 ? Moduly.KOTWICA_WZOR.v : (Moduly.KOTWICA_KAMIEN.kolor() * 31 + Moduly.KOTWICA_LADUNEK.kolor()) | 1 << 30; }
    static boolean zmienionaKotwica() { return Moduly.KOTWICA.wl && !pl.licho.Paczki.kotwica() && (Moduly.KOTWICA_WZOR.v > 0 || Moduly.KOTWICA_FARBA.v); }
    /** Wywoływane przy budowaniu kawałków świata, także z wątków w tle. */
    public static BlockStateModel kotwica(BlockState s, BlockStateModel z) {
        if (!Moduly.KOTWICA.wl || !(s.getBlock() instanceof RespawnAnchorBlock)) return z;
        narysowana = ktoraKotwica();
        if (!zmienionaKotwica()) return z;
        int i = Moduly.KOTWICA_WZOR.v;
        BlockStateModel m = Minecraft.getInstance().getModelManager().getModel(KLUCZE[i][s.getValue(RespawnAnchorBlock.CHARGE)]);
        return m == null ? z : m;
    }

    // ------------------------------------------------------------------ kryształ
    /** Rysuje postawiony kryształ. Skrzynka trafienia się nie zmienia, więc nowy wygląd trzyma się jej wielkości. */
    public static void krysztal(EndCrystalRenderState s, PoseStack p, SubmitNodeCollector c, CameraRenderState k) {
        int nr = Moduly.KRYSZTAL_WZOR.v;
        Klocki l = siatka(KRYSZTALY[nr]);
        RenderType wzor = nr == 0 ? krysztalGry() : l.wzor;
        float r = Moduly.KRYSZTAL_ROZM.f() / 100 / 16, t = s.ageInTicks * Moduly.KRYSZTAL_TEMPO.f() / 100, gy = EndCrystalRenderer.getY(s.ageInTicks);
        float unies = !Moduly.KRYSZTAL_BUJA.v ? 1.3f : nr == 0 ? 2 + gy : 1.22f + (gy + 1.4f) * .42f, te = s.ageInTicks * Moduly.KRYSZTAL_EFEKT_T.f(), moc = Moduly.KRYSZTAL_MOC.f() / 100;
        float yaw = (float) Math.atan2(k.pos.x - s.x, k.pos.z - s.z), pitch = Mth.clamp((float) -Math.atan2(k.pos.y - s.y - unies, Math.hypot(k.pos.x - s.x, k.pos.z - s.z)), -.6f, .6f);
        boolean swieci = Moduly.KRYSZTAL_BLASK.v && k.pos.distanceToSqr(s.x, s.y, s.z) < 48 * 48;
        int efekt = Moduly.KRYSZTAL_EFEKT.v;
        for (Klocki.Czesc x : l.czesci) {
            if (x.id == 'b' && !s.showsBottom) continue;
            Matrix4f m = new Matrix4f();
            if (x.id == 'b') m.scale(1 / 16f); else { m.translation(0, unies, 0).scale(r); obrot(nr, x.id, t, yaw, pitch, m); }
            c.submitCustomGeometry(p, wzor, (q, v) -> Klocki.sciany(x, m, q, v, s.lightCoords));
            int kol = Moduly.KRYSZTAL_SWIATLO_WL.v ? Moduly.KRYSZTAL_SWIATLO.kolor() & 0xFFFFFF : nr > 0 ? -1 : x.id == 'C' ? Moduly.KRYSZTAL_FARBA.v ? Moduly.KRYSZTAL_SRODEK.kolor() & 0xFFFFFF : 0xE678FF : Moduly.KRYSZTAL_FARBA.v ? Moduly.KRYSZTAL_SZKLO.kolor() & 0xFFFFFF : 0xBFE6FF;
            if (swieci && x.kol.length > 0) c.order(1).submitCustomGeometry(p, Klocki.SWIATLO, (q, v) -> Klocki.swiatla(x, m, q, v, efekt, te, kol, moc));
        }
    }
    private static final Quaternionf SKOS = new Quaternionf().setAngleAxis((float) (Math.PI / 3), .70710678f, 0, .70710678f);
    private static void obrot(int nr, char co, float t, float yaw, float pitch, Matrix4f m) {
        float f = t * 3 * Mth.DEG_TO_RAD;
        switch (co) {
            // trzy pudełka jedno w drugim, tak samo jak w grze
            case 'A' -> m.rotateY(f).rotate(SKOS);
            case 'B' -> m.rotateY(f).rotate(SKOS).rotate(SKOS).rotateY(f).scale(.875f);
            case 'C' -> { m.rotateY(f).rotate(SKOS).rotate(SKOS).rotateY(f).scale(nr == 0 ? .875f : 1).rotate(SKOS).rotateY(f); if (nr == 0) m.scale(.765625f); }
            case 'p' -> m.rotateY(yaw).rotateX(pitch);
            case 'l' -> m.rotateY(t * .02f).rotateZ(Mth.sin(t * .09f) * .07f);
            case 'c' -> m.rotateY(t * .045f);
            case 'r' -> m.rotateX(.35f + Mth.sin(t * .03f) * .10f).rotateY(t * .02f);
            case 'x' -> m.rotateZ(.5f).rotateX(t * .115f);
            case 'y' -> { if (nr == 2) m.rotateX(.9f).rotateY(-t * .078f); else m.rotateY(-t * .035f); }
            case 'z' -> { if (nr == 2) m.rotateY(t * .05f).rotateX(1.15f + t * .031f); else m.rotateX(.35f + Mth.sin(t * .03f) * .10f).rotateY(-t * .07f); }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ tarcza
    private static final float[] podniesiona = new float[2];
    private static final long[] kiedy = new long[2];
    /** Każda ręka prowadzi własną animację. Po zmianie ręki nie przenosimy poprzedniego bloku. */
    public static void ustawTarcze(PoseStack p, int bok, boolean blok) {
        int i = bok > 0 ? 1 : 0;
        long n = pl.licho.Zegar.nano();
        float dt = (n - kiedy[i]) / 1e9f;
        kiedy[i] = n;
        float cel = blok ? 1 : 0;
        float ruch = dt < 0 || dt > .25f ? cel
            : podniesiona[i] + (cel - podniesiona[i]) * Math.min(1, dt * 16);
        podniesiona[i] = ruch;
        float h = Moduly.TARCZA_WYS.f() / 100;
        // Model blokowania już unosi tarczę. Odsuń jej wewnętrzny róg od celownika.
        p.translate(bok * (-.10f * h + .26f * ruch), (.51f + .01f * ruch) * h - .12f, -.06f * ruch);
    }
    public static final class Tarcza implements NoDataSpecialModelRenderer {
        @Override public void submit(ItemDisplayContext gdzie, PoseStack p, SubmitNodeCollector c, int swiatlo, int nakladka, boolean blask, int obrys) {
            int nr = Moduly.TARCZA_WZOR.v, efekt = Moduly.TARCZA_EFEKT.v;
            Klocki l = siatka(TARCZE[nr]);
            RenderType wzor = nr == 0 ? tarczaGry() : l.wzor;
            Matrix4f m = new Matrix4f();
            // Gra pokazuje graczowi tył tarczy, a cały wzór jest z przodu.
            if (Moduly.TARCZA_PRZOD.v && gdzie.firstPerson()) m.translate(0, 0, 3 / 32f).rotateY((float) Math.PI).translate(0, 0, -3 / 32f);
            // Zmniejszenie tarczy gracza nie zmienia ikony ani tarcz widzianych z zewnątrz.
            float skala = gdzie.firstPerson() ? Moduly.TARCZA_ROZM.f() / 100 : gdzie == ItemDisplayContext.GUI ? 1 : .60f;
            m.scale(skala / 16);
            int kol = Moduly.TARCZA_SWIATLO_WL.v ? Moduly.TARCZA_SWIATLO.kolor() & 0xFFFFFF : nr > 0 ? -1 : Moduly.TARCZA_FARBA.v ? Moduly.TARCZA_OKUCIE.kolor() & 0xFFFFFF : 0xE6EBF2;
            float te = gdzie == ItemDisplayContext.GUI ? 6 : pl.licho.Zegar.ms() % 6_000_000 / 50f * Moduly.TARCZA_EFEKT_T.f(), moc = Moduly.TARCZA_MOC.f() / 100;
            for (Klocki.Czesc x : l.czesci) {
                c.submitCustomGeometry(p, wzor, (q, v) -> Klocki.sciany(x, m, q, v, swiatlo));
                if (Moduly.TARCZA_BLASK.v && x.kol.length > 0) c.order(1).submitCustomGeometry(p, Klocki.SWIATLO, (q, v) -> Klocki.swiatla(x, m, q, v, efekt, te, kol, moc));
            }
        }
        @Override public void getExtents(Consumer<Vector3fc> o) { for (int i = 0; i < 8; i++) o.accept(new Vector3f(((i & 1) * 2 - 1) * .45f, ((i >> 1 & 1) * 2 - 1) * .68f, (i >> 2) * .28f - .1f)); }
        public record Wpis() implements SpecialModelRenderer.Unbaked {
            public static final MapCodec<Wpis> KODEK = MapCodec.unit(new Wpis());
            @Override public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext c) { return new Tarcza(); }
            @Override public MapCodec<Wpis> type() { return KODEK; }
        }
    }

    // ------------------------------------------------------------------ zwykła kotwica rozłożona na kamień i światło
    /** Z tekstur paczki gracza robi dwie szare warstwy, które klocek barwi osobno. */
    public record Zrodlo() implements SpriteSource {
        public static final MapCodec<Zrodlo> KODEK = MapCodec.unit(new Zrodlo());
        @Override public void run(ResourceManager m, Output o) {
            for (String t : new String[] {"bottom", "side0", "side1", "side2", "side3", "side4", "top", "top_off"}) m.getResource(Identifier.withDefaultNamespace("textures/block/respawn_anchor_" + t + ".png")).ifPresent(z -> {
                for (boolean sw : new boolean[] {false, true}) { Identifier id = Styl.id("block/kotwica/gra_" + t + (sw ? "_s" : "_k")); o.add(id, l -> warstwa(id, z, sw)); }
            });
        }
        @Override public MapCodec<Zrodlo> codec() { return KODEK; }
    }
    private static boolean swieci(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return Math.max(r, b) > 118 && jasno(c) > .27f; }
    private static SpriteContents warstwa(Identifier id, Resource z, boolean sw) {
        try (InputStream s = z.open()) {
            var d = z.metadata();
            var a = d.getSection(AnimationMetadataSection.TYPE);
            NativeImage o = NativeImage.read(s);
            int w = o.getWidth(), h = o.getHeight();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int c = o.getPixel(x, y);
                boolean j = swieci(c);
                int v = Math.round(255 * (j ? Math.min(1, .35f + .85f * jasno(c)) : Math.min(1, .28f + 2.4f * jasno(c))));
                o.setPixel(x, y, sw ? j ? 0xFF000000 | v * 0x10101 : 0 : j ? 0xFF000000 | 90 * 0x10101 : 0xFF000000 | v * 0x10101);
            }
            return new SpriteContents(id, a.map(x -> x.calculateFrameSize(w, h)).orElse(new FrameSize(w, h)), o, a, java.util.List.of(), d.getSection(TextureMetadataSection.TYPE));
        } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się przemalować {}", id, e); return null; }
    }
}
