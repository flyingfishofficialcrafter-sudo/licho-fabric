package pl.licho.szybko;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;

/**
 * Skórki wszystkich graczy na jednym wielkim obrazku. Gra rysuje każdą skórkę osobnym poleceniem dla karty,
 * a tak cały tłum idzie jednym.
 */
public final class Skory {
    private static final int BOK = 2048, SK = 64, ILE = BOK / SK * (BOK / SK);
    public static final Identifier ID = Identifier.fromNamespaceAndPath("licho", "skorki_graczy");
    private static final Map<Identifier, Skora> SKORY = new HashMap<>();
    private static Obraz obraz;
    private static SpriteContents pusty;
    private static RenderType typ;
    private static int zajete, takt;
    private static boolean pelno, gotowe;
    private static long od;

    private static final class Skora {
        final AbstractTexture zrodlo;
        boolean pelna;
        TextureAtlasSprite miejsce;
        int takt;
        Skora(AbstractTexture z) { zrodlo = z; }
    }
    private static final class Kawalek extends TextureAtlasSprite { Kawalek(int nr) { super(ID, pusty, BOK, BOK, nr % (BOK / SK) * SK, nr / (BOK / SK) * SK, 0); } }
    private static final class Obraz extends AbstractTexture {
        Obraz() {
            var d = RenderSystem.getDevice();
            texture = d.createTexture(() -> "Skórki graczy Licha", 5, TextureFormat.RGBA8, BOK, BOK, 1, 1);
            sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
            textureView = d.createTextureView(texture);
        }
    }
    private Skory() { }

    /** Raz na klatkę. Podczas wczytywania paczek postacie rysuje gra, a potem skórki wchodzą od nowa. */
    static void klatka(Minecraft mc) {
        takt = (int) (System.nanoTime() >> 28);
        gotowe = Moduly.PRZYSP.wl && Moduly.PRZ_SKORY.v && mc.getOverlay() == null && !Shadery.wl();
        if (mc.getOverlay() != null || pelno && System.nanoTime() - od > 10_000_000_000L) { SKORY.clear(); zajete = 0; pelno = false; od = System.nanoTime(); }
    }
    public static RenderType typ() { return typ; }

    /** Skóra bez półprzezroczystych pikseli wygląda tak samo bez mieszania kolorów, a karta nie musi wtedy układać ścianek od najdalszej. */
    public static boolean pelna(Identifier id) { return gotowe && skora(id).pelna; }
    /** Miejsce skórki na wspólnym obrazku albo null, gdy tę postać ma narysować gra po swojemu. */
    public static TextureAtlasSprite miejsce(AvatarRenderState s, RenderType t) { return gotowe && t.pipeline() == RenderPipelines.ENTITY_CUTOUT_NO_CULL ? skora(s.skin.body().texturePath()).miejsce : null; }

    /** To samo dla twarzy przy nicku. */
    public static TextureAtlasSprite twarz(Identifier id) { return gotowe ? skora(id).miejsce : null; }

    /** Pod tą samą nazwą może pojawić się nowa skórka, na przykład po zmianie w launcherze. Sprawdzane kilka razy na sekundę. */
    private static Skora skora(Identifier id) {
        Skora s = SKORY.get(id);
        if (s != null && s.takt == takt) return s;
        AbstractTexture z = Minecraft.getInstance().getTextureManager().getTexture(id);
        if (s == null || s.zrodlo != z) {
            if (SKORY.size() > 4096) SKORY.clear();
            SKORY.put(id, s = new Skora(z)); wczytaj(s, id);
        }
        s.takt = takt;
        return s;
    }
    private static void wczytaj(Skora s, Identifier id) {
        try {
            if (s.zrodlo instanceof DynamicTexture d) { if (d.getPixels() != null) wez(s, d.getPixels()); return; }
            var r = Minecraft.getInstance().getResourceManager().getResource(id);
            if (r.isPresent()) try (var we = r.get().open(); NativeImage o = NativeImage.read(we)) { wez(s, o); }
        } catch (Exception e) { s.pelna = false; s.miejsce = null; }
    }
    private static void wez(Skora s, NativeImage o) {
        for (int y = 0; y < o.getHeight(); y++) for (int x = 0; x < o.getWidth(); x++) { int a = o.getPixel(x, y) >>> 24; if (a > 25 && a < 250) return; }
        s.pelna = true;
        if (o.getWidth() != SK || o.getHeight() != SK || o.format() != NativeImage.Format.RGBA) return;
        if (zajete >= ILE) { pelno = true; return; }
        if (obraz == null) {
            obraz = new Obraz(); Minecraft.getInstance().getTextureManager().register(ID, obraz);
            pusty = new SpriteContents(ID, new FrameSize(SK, SK), new NativeImage(SK, SK, true)); typ = RenderTypes.entityCutoutNoCull(ID);
        }
        Kawalek k = new Kawalek(zajete++);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(obraz.getTexture(), o, 0, 0, k.getX(), k.getY(), SK, SK, 0, 0);
        s.miejsce = k;
    }
}
