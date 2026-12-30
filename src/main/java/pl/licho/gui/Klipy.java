package pl.licho.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Zegar;
import pl.licho.mixin.GuiGraphicsAccessor;

/**
 * Krótkie nagrania z gry na kartach menu. Pierwsze klatki wszystkich nagrań leżą na jednym obrazie,
 * a całe nagranie wczytuje się dopiero po najechaniu na kartę. Po zamknięciu menu nic nie zostaje w pamięci karty.
 */
final class Klipy {
    static final int KLATKI = 24, KOL = 6, KOL_P = 8;
    private static final String KAT = "/assets/licho/karty/";
    /** Numer na wspólnym obrazie, czas jednej klatki w milisekundach i klatka, która jest na wspólnym obrazie. */
    private static final Map<String, int[]> NUMERY = new HashMap<>();
    private static int wiersze = 1;
    static {
        try (InputStream s = Klipy.class.getResourceAsStream(KAT + "karty.json")) {
            if (s != null) { JsonObject o = JsonParser.parseReader(new InputStreamReader(s, StandardCharsets.UTF_8)).getAsJsonObject(); o.entrySet().forEach(e -> NUMERY.put(e.getKey(), new int[]{e.getValue().getAsJsonArray().get(0).getAsInt(), e.getValue().getAsJsonArray().get(1).getAsInt(), e.getValue().getAsJsonArray().get(2).getAsInt()})); wiersze = (NUMERY.size() + KOL_P - 1) / KOL_P; }
        } catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Brak podglądów menu", e); }
    }
    private record Obraz(ByteBuffer b, int w, int h) { }
    private static final class Wpis { CompletableFuture<Obraz> robota; GpuTexture t; GpuTextureView v; long uzyty, gotowy; void zwolnij() { if (v != null) { v.close(); t.close(); } else robota.thenAccept(o -> { if (o != null) STBImage.stbi_image_free(o.b); }); } }
    private static final Map<String, Wpis> WPISY = new HashMap<>();
    private Klipy() { }

    static boolean ma(String id) { return NUMERY.containsKey(id); }

    private static Obraz czytaj(String plik) {
        try (InputStream s = Klipy.class.getResourceAsStream(KAT + plik + ".jpg")) {
            if (s == null) return null;
            byte[] t = s.readAllBytes(); ByteBuffer b = MemoryUtil.memAlloc(t.length).put(t).flip();
            try (MemoryStack m = MemoryStack.stackPush()) {
                IntBuffer w = m.mallocInt(1), h = m.mallocInt(1), k = m.mallocInt(1);
                ByteBuffer o = STBImage.stbi_load_from_memory(b, w, h, k, 4);
                return o == null ? null : new Obraz(o, w.get(0), h.get(0));
            } finally { MemoryUtil.memFree(b); }
        } catch (IOException e) { return null; }
    }
    private static Wpis wez(String plik) {
        Wpis w = WPISY.computeIfAbsent(plik, p -> { Wpis n = new Wpis(); n.robota = CompletableFuture.supplyAsync(() -> czytaj(p)); return n; });
        w.uzyty = Zegar.ms();
        if (w.v == null && w.robota.isDone()) {
            Obraz o = w.robota.getNow(null);
            if (o == null) return null;
            w.t = RenderSystem.getDevice().createTexture("Licho: podgląd " + plik, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, o.w, o.h, 1, 1);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(w.t, o.b, NativeImage.Format.RGBA, 0, 0, 0, 0, o.w, o.h);
            w.v = RenderSystem.getDevice().createTextureView(w.t); STBImage.stbi_image_free(o.b); w.gotowy = Zegar.ms();
        }
        return w.v == null ? null : w;
    }
    /** Rysuje kawałek nagrania. gra: czy puścić ruch. x0..y1 to wycinek obrazu od 0 do 1. */
    static boolean rysuj(GuiGraphics g, String id, boolean gra, int x, int y, int w, int h, float u0, float v0, float u1, float v1, int kolor) {
        int[] nr = NUMERY.get(id);
        if (nr == null) return false;
        Wpis k = gra ? wez(id) : null; int kol, wie, i;
        if (k != null) { kol = KOL; wie = KLATKI / KOL; i = (int) ((Zegar.ms() - k.gotowy) / nr[1] + nr[2]) % KLATKI; }
        else { k = wez("plakaty"); if (k == null) return false; kol = KOL_P; wie = wiersze; i = nr[0]; }
        float a = i % kol, b = i / kol;
        ((GuiGraphicsAccessor) g).licho$obraz(RenderPipelines.GUI_TEXTURED, k.v, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR), x, y, x + w, y + h, (a + kraj(u0)) / kol, (a + kraj(u1)) / kol, (b + kraj(v0)) / wie, (b + kraj(v1)) / wie, kolor);
        return true;
    }
    /** Pół piksela zapasu, żeby na brzegu nie było widać sąsiedniej klatki. */
    private static float kraj(float u) { return .003f + u * .994f; }
    static void takt() {
        if (WPISY.isEmpty()) return;
        long t = Zegar.ms();
        for (Iterator<Map.Entry<String, Wpis>> i = WPISY.entrySet().iterator(); i.hasNext(); ) { var e = i.next(); if (t - e.getValue().uzyty > (e.getKey().equals("plakaty") ? 4000 : 1500)) { e.getValue().zwolnij(); i.remove(); } }
    }
}
