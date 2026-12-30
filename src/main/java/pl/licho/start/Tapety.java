package pl.licho.start;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Obrazki;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.mixin.GuiGraphicsAccessor;
import pl.licho.ust.Moduly;

/**
 * Ruchome tapety menu. Każda jest sceną 3D, po której kamera chodzi za kursorem.
 * W pamięci karty jest tylko ta, którą widać, a po wejściu do świata nie ma żadnej.
 */
public final class Tapety {
    /** Jedna tapeta z klienta. Położenia są w ułamkach obrazu 16:9. */
    public static final class Wzor {
        public final String id, nazwa;
        final float kx, ky, kr, horyzont, deszcz;
        final int platki;
        final float[] chmury, mgla;
        Wzor(JsonObject o) {
            id = o.get("id").getAsString(); nazwa = o.get("nazwa").getAsString();
            float[] k = tab(o, "ksiezyc", 3); kx = k[0]; ky = k[1]; kr = k[2];
            horyzont = f(o, "horyzont", .8f); deszcz = f(o, "deszcz", 0); platki = (int) f(o, "platki", 0);
            chmury = o.has("chmury") ? tab(o, "chmury", 4) : new float[]{.16f, .20f, .28f, .6f}; mgla = o.has("mgla") ? tab(o, "mgla", 4) : new float[]{.20f, .25f, .34f, .6f};
        }
        private static float f(JsonObject o, String k, float d) { return o.has(k) ? o.get(k).getAsFloat() : d; }
        private static float[] tab(JsonObject o, String k, int n) { float[] t = new float[n]; if (o.has(k)) { JsonArray a = o.getAsJsonArray(k); for (int i = 0; i < n; i++) t[i] = a.get(i).getAsFloat(); } return t; }
        public Identifier miniatura() { return Styl.id("textures/tapety/" + id + ".png"); }
    }
    /** Ta nazwa oznacza las z pierwszej wersji klienta, rysowany osobno. */
    public static final String LAS = "las", WLASNA = "wlasna:";
    public static final Identifier LAS_MINI = Styl.id("textures/tapety/las.png");
    public static final List<Wzor> WZORY = new ArrayList<>();
    static {
        try (var r = new InputStreamReader(Tapety.class.getResourceAsStream("/assets/licho/tapety/tapety.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonArray()) WZORY.add(new Wzor(e.getAsJsonObject()));
        } catch (Exception e) { throw new IllegalStateException("tapety.json", e); }
    }
    private static final RenderPipeline P_SCENA = potok("scena"), P_WLASNA = potok("wlasna", "WLASNA");
    private static RenderPipeline potok(String n, String... d) {
        var b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/tapeta_" + n)).withVertexShader(Styl.id("core/pelny")).withFragmentShader(Styl.id("core/tapeta"))
            .withoutBlend().withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        for (int i = 0; i < 6; i++) b.withSampler("Sampler" + i);
        for (String s : d) b.withShaderDefine(s);
        return RenderPipelines.register(b.build());
    }
    private Tapety() { }
    public static void start() { Scena3D.start(); }

    // ------------------------------------------------------------------ wybór
    private static String losowa, przy;
    private static long losOd;
    /** Tapety, których nie dało się wczytać. Drugi raz nie próbuje, zamiast nich stoi las. */
    private static final java.util.Set<String> ZLE = new java.util.HashSet<>();
    static String jaka() { String s = wybor(); return ZLE.contains(s) || pl.licho.Potoki.TAPETY.zle ? LAS : s; }
    /** Tapeta na teraz: wybrana albo wylosowana, gdy gracz włączył zmienianie. Kliknięta w ustawieniach pokazuje się od razu. */
    private static String wybor() {
        String v = Moduly.START_TAPETA.v;
        if (Moduly.START_ZMIANA.v == 0) { losowa = przy = null; return v; }
        long t = Zegar.ms();
        if (przy == null || Moduly.START_ZMIANA.v == 2 && t - losOd > 60_000) { losowa = inna(losowa == null ? v : losowa); przy = v; losOd = t; }
        else if (!przy.equals(v)) { losowa = przy = v; losOd = t; }
        return losowa;
    }
    private static List<String> wszystkie() { List<String> l = new ArrayList<>(); for (Wzor w : WZORY) l.add(w.id); l.add(LAS); for (String s : wlasne()) l.add(WLASNA + s); l.removeAll(ZLE); return l; }
    private static String inna(String teraz) { List<String> l = wszystkie(); l.remove(teraz); return l.isEmpty() ? teraz : l.get((int) (Math.random() * l.size())); }
    public static void nastepna() { List<String> l = wszystkie(); Moduly.START_TAPETA.v = l.get((l.indexOf(jaka()) + 1) % l.size()); }
    public static boolean las() { String s = jaka(); return s.equals(LAS) || wzor(s) == null && !s.startsWith(WLASNA); }
    private static Wzor wzor(String id) { for (Wzor w : WZORY) if (w.id.equals(id)) return w; return null; }
    /** Sama nazwa pliku z folderu tapet. Ścieżka z cudzego profilu mogłaby wskazać czyjś serwer albo inny folder. */
    static boolean nazwaPliku(String n) { return !n.isBlank() && n.length() < 200 && !n.startsWith(".") && n.chars().noneMatch(z -> z < 32 || "/\\:*?\"<>|".indexOf(z) >= 0); }
    public static Path katalog() { return Minecraft.getInstance().gameDirectory.toPath().resolve("licho").resolve("tapety"); }
    private static final List<String> KONCE = List.of(".png", ".jpg", ".jpeg", ".bmp", ".tga");
    static boolean obrazek(Path p) { String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT); return KONCE.stream().anyMatch(n::endsWith); }
    /** Obrazki gracza, od najnowszego. */
    public static List<String> wlasne() {
        if (!Files.isDirectory(katalog())) return List.of();
        try (Stream<Path> s = Files.list(katalog())) {
            return s.filter(p -> Files.isRegularFile(p) && obrazek(p)).sorted(java.util.Comparator.comparingLong((Path p) -> -p.toFile().lastModified())).limit(24).map(p -> p.getFileName().toString()).toList();
        } catch (IOException e) { return List.of(); }
    }
    /** Kopiuje obrazek gracza do folderu klienta. Zwraca opis kłopotu albo null, gdy się udało. */
    public static String dodaj(Path p) {
        String klopot = sprawdz(p);
        if (klopot != null) return klopot;
        try {
            Files.createDirectories(katalog());
            String n = p.getFileName().toString(); int i = n.lastIndexOf('.');
            Path cel = katalog().resolve(n);
            if (!Files.exists(cel) || !Files.isSameFile(cel, p)) { for (int j = 2; Files.exists(cel); j++) cel = katalog().resolve(n.substring(0, i) + " " + j + n.substring(i)); Files.copy(p, cel, StandardCopyOption.COPY_ATTRIBUTES); }
            Moduly.START_TAPETA.v = WLASNA + cel.getFileName(); ZLE.remove(Moduly.START_TAPETA.v);
            return null;
        } catch (IOException e) { return "Nie udało się skopiować obrazka."; }
    }
    /** Obrazek gracza na pelerynę. */
    public static com.mojang.blaze3d.platform.NativeImage naPeleryne(InputStream s) throws IOException {
        Obraz o = mniejszy(dekoduj(s), 2048);
        try {
            var n = new com.mojang.blaze3d.platform.NativeImage(o.w, o.h, false);
            for (int y = 0; y < o.h; y++) for (int x = 0; x < o.w; x++) { int i = (y * o.w + x) * 4; n.setPixel(x, y, (o.b.get(i + 3) & 255) << 24 | (o.b.get(i) & 255) << 16 | (o.b.get(i + 1) & 255) << 8 | o.b.get(i + 2) & 255); }
            return n;
        } finally { o.zwolnij(); }
    }
    /** Czy z tego pliku da się zrobić obraz. Zwraca opis kłopotu albo null. */
    public static String sprawdz(Path p) {
        if (!Files.isRegularFile(p) || !obrazek(p)) return "To nie jest obrazek PNG ani JPG.";
        try (MemoryStack s = MemoryStack.stackPush()) {
            if (Files.size(p) > 60_000_000) return "Ten obrazek jest za duży. Zmieści się plik do 60 MB.";
            IntBuffer w = s.mallocInt(1), h = s.mallocInt(1), k = s.mallocInt(1);
            ByteBuffer b = wczytaj(Files.newInputStream(p));
            try { if (!STBImage.stbi_info_from_memory(b, w, h, k) || (long) w.get(0) * h.get(0) > 70_000_000L) return "Nie da się otworzyć tego obrazka."; } finally { MemoryUtil.memFree(b); }
            return null;
        } catch (IOException e) { return "Nie da się otworzyć tego obrazka."; }
    }

    // ------------------------------------------------------------------ wczytywanie w tle
    record Obraz(ByteBuffer b, int w, int h) { void zwolnij() { STBImage.stbi_image_free(b); } }
    /** Wczytana tapeta: scena 3D albo obrazek gracza. */
    private static final class Komplet {
        Scena3D scena; Obraz o; GpuTexture t; GpuTextureView v;
        float prop = 16f / 9;
        void zwolnij() { if (scena != null) scena.zwolnij(); if (o != null) o.zwolnij(); if (v != null) v.close(); if (t != null) t.close(); }
    }
    private static String dla = "", chce = "";
    private static Komplet teraz;
    private static CompletableFuture<Komplet> robota;
    private static long odKiedy, uzyta;
    private static GpuTexture plotno, puste;
    private static GpuTextureView widok, pusteV;

    private static ByteBuffer wczytaj(InputStream s) throws IOException { try (s) { byte[] t = s.readAllBytes(); return MemoryUtil.memAlloc(t.length).put(t).flip(); } }
    static Obraz dekoduj(InputStream s) throws IOException {
        if (s == null) return null;
        ByteBuffer b = wczytaj(s);
        try (MemoryStack m = MemoryStack.stackPush()) {
            IntBuffer w = m.mallocInt(1), h = m.mallocInt(1), k = m.mallocInt(1);
            ByteBuffer o = STBImage.stbi_load_from_memory(b, w, h, k, 4);
            if (o == null) throw new IOException("Nie da się wczytać obrazu: " + STBImage.stbi_failure_reason());
            return new Obraz(o, w.get(0), h.get(0));
        } finally { MemoryUtil.memFree(b); }
    }
    /** Zdjęcie z telefonu bywa ogromne, a na ekranie i tak wystarczy tyle punktów, ile ma monitor. */
    private static Obraz mniejszy(Obraz o, int naj) {
        int k = Math.max(1, Math.max(o.w, o.h) / naj);
        while (Math.max(o.w, o.h) / k > naj * 1.5) k++;
        if (k == 1) return o;
        int w = o.w / k, h = o.h / k;
        ByteBuffer n = org.lwjgl.system.libc.LibCStdlib.malloc(w * h * 4); // zwalniane tak samo jak obrazy z biblioteki
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) for (int c = 0; c < 4; c++) { int s = 0; for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) s += o.b.get(((y * k + j) * o.w + x * k + i) * 4 + c) & 255; n.put((y * w + x) * 4 + c, (byte) (s / (k * k))); }
        o.zwolnij();
        return new Obraz(n, w, h);
    }
    private static Komplet zPliku(String co) {
        Komplet k = new Komplet();
        try {
            if (co.startsWith(WLASNA)) { if (!nazwaPliku(co.substring(WLASNA.length()))) throw new IOException("To nie jest nazwa pliku"); k.o = mniejszy(dekoduj(Files.newInputStream(katalog().resolve(co.substring(WLASNA.length())))), 2560); k.prop = k.o.w / (float) k.o.h; }
            else k.scena = new Scena3D(co);
            return k;
        } catch (Exception e) { k.zwolnij(); throw new IllegalStateException("Tapeta " + co, e); }
    }
    private static GpuTexture tekstura(String n, int w, int h, int cel) { return RenderSystem.getDevice().createTexture("Licho: " + n, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | cel, TextureFormat.RGBA8, w, h, 1, 1); }
    private static void naKarte(Komplet k) {
        if (k.scena != null) { k.scena.naKarte(); return; }
        k.t = tekstura("tapeta", k.o.w, k.o.h, 0);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(k.t, k.o.b, NativeImage.Format.RGBA, 0, 0, 0, 0, k.o.w, k.o.h);
        k.v = RenderSystem.getDevice().createTextureView(k.t);
        k.o.zwolnij(); k.o = null;
    }
    /** Nowa tapeta wchodzi, gdy jest gotowa. Do tego czasu zostaje poprzednia. */
    private static void dogladaj() {
        chce = jaka();
        if (robota != null && robota.isDone()) {
            CompletableFuture<Komplet> r = robota; robota = null;
            try {
                Komplet n = r.join();
                try { naKarte(n); } catch (RuntimeException e) { n.zwolnij(); throw e; }
                if (teraz != null) teraz.zwolnij();
                teraz = n; dla = wTrakcie; odKiedy = Zegar.ms(); gest = Math.max(0, gest - 1); wolne = 0;
            } catch (RuntimeException e) { // zostaje poprzednia tapeta
                org.slf4j.LoggerFactory.getLogger("licho").warn("Tapeta nie dała się wczytać: {}", wTrakcie, e);
                ZLE.add(wTrakcie); losowa = przy = null;
                if (Moduly.START_TAPETA.v.equals(wTrakcie)) Moduly.START_TAPETA.domyslna();
                chce = jaka();
            }
        }
        if (robota == null && !chce.equals(dla) && !chce.equals(LAS)) { String c = wTrakcie = chce; robota = CompletableFuture.supplyAsync(() -> zPliku(c)); }
    }
    private static String wTrakcie = "";
    /** W świecie bez menu tapeta nie zajmuje pamięci karty. Gdy stoi za ekwipunkiem, czeka pięć minut, żeby otwierał się od razu. */
    public static void takt() {
        if ((teraz != null || plotno != null) && Zegar.ms() - uzyta > (Moduly.OKNA.wl && Moduly.OKN_TLO.v < 2 ? 300_000 : 4000)) {
            if (teraz != null) teraz.zwolnij();
            teraz = null; dla = "";
            if (plotno != null) { widok.close(); plotno.close(); plotno = null; }
            Scena3D.zwolnijPlotna();
        }
    }

    // ------------------------------------------------------------------ rysowanie
    static float mx, my;
    private static long ost, ostNano, mrug, nastMrug, blyskOd = -99999, nastBlysk;
    /** Ile razy gęściej niż ekran rysuje się scena. Gdy karta nie nadąża, schodzi niżej, a obraz zostaje płynny. */
    private static final float[] GESTOSC = {1.5f, 1.25f, 1, .75f};
    private static int gest;
    private static float wolne, kosX, kosY;
    private static void pilnuj(Minecraft mc, float dt) {
        int lim = mc.getFramerateLimitTracker().getFramerateLimit();
        if (Zegar.ms() - odKiedy < 3000) { wolne = 0; return; } // tuż po wczytaniu gra i tak jest zajęta
        if (!mc.isWindowActive() || gest >= GESTOSC.length - 1 || lim < 30) return;
        float cel = Math.min(Math.min(lim, pl.licho.szybko.Ekran.hz(mc)), 120) * .8f; // na szybkim ekranie obraz ma mieć blisko stu klatek
        wolne = Math.max(0, wolne + (dt > 1 / cel ? dt : -dt * 2));
        if (wolne > 1.5f) { gest++; wolne = 0; }
    }
    static void mrugnij() { mrug = Zegar.ms(); }
    private static final Matrix4f TM = new Matrix4f(), BARWY = new Matrix4f();
    /** Przycięcie obrazu do okna: x0, y0, szerokość i wysokość całego obrazu w pikselach okna. */
    static float x0, y0, w, h;

    public static void rysuj(GuiGraphics g, float jasnosc, float cienLewy) {
        if (maluj(jasnosc, cienLewy, false)) pokaz(g, 1);
        else g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF0A0D14);
    }
    /** Za ekwipunkiem i skrzynią: bez deszczu w głośnikach i bez błysków, a na wejściu przenika się z grą. */
    static void wOknie(GuiGraphics g, float jasnosc, float widac) { if (maluj(jasnosc, 0, true)) pokaz(g, widac); }
    /** Zaczyna wczytywanie i mówi, czy tapeta jest już gotowa. */
    static boolean szykuj() { uzyta = Zegar.ms(); dogladaj(); return teraz != null; }
    private static void pokaz(GuiGraphics g, float widac) {
        var o = Minecraft.getInstance().getWindow();
        float gs = o.getGuiScale();
        g.pose().pushMatrix(); g.pose().scale(1 / gs, 1 / gs);
        ((GuiGraphicsAccessor) g).licho$obraz(widac < 1 ? RenderPipelines.GUI_TEXTURED : RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND, widok, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST), 0, 0, o.getWidth(), o.getHeight(), 0, 1, 0, 1, Math.round(255 * Mth.clamp(widac, 0, 1)) << 24 | 0xFFFFFF);
        g.pose().popMatrix();
    }
    /** @return false, gdy obraz jeszcze się wczytuje i trzeba narysować coś innego */
    private static boolean maluj(float jasnosc, float cienLewy, boolean wGrze) {
        Minecraft mc = Minecraft.getInstance();
        long t = uzyta = Zegar.ms();
        dogladaj();
        // Za ekwipunkiem wystarczy 60 obrazów na sekundę, żeby nie zabierać klatek grze.
        if (wGrze && plotno != null && teraz != null && t - ost < 16 && plotno.getWidth(0) == mc.getWindow().getWidth() && plotno.getHeight(0) == mc.getWindow().getHeight()) return true;
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        if (teraz == null || W < 1 || H < 1) return false;
        boolean moja = dla.startsWith(WLASNA), ruch = Moduly.START_RUCH.v;
        Wzor z = moja ? null : wzor(dla);
        if (!moja && (z == null || teraz.scena == null)) return false;
        // Milisekundy to za mało: przy 200 klatkach krok raz miałby 4, a raz 6 ms i kamera by drżała.
        long nano = Zegar.nano();
        float dt = Mth.clamp((nano - ostNano) / 1e9f, 0, .1f), k = 1 - (float) Math.exp(-dt * 5), s = nano / 1000 % 3_600_000_000L / 1e6f;
        ost = t; ostNano = nano;
        float cx = ruch ? Mth.clamp((float) mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth()) * 2 - 1, -1, 1) : 0, cy = ruch ? Mth.clamp((float) mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight()) * 2 - 1, -1, 1) : 0;
        mx += (cx - mx) * k; my += (cy - my) * k;
        if (plotno == null || plotno.getWidth(0) != W || plotno.getHeight(0) != H) {
            if (plotno != null) { widok.close(); plotno.close(); plotno = null; gest = 0; }
            plotno = tekstura("płótno tapety", W, H, GpuTexture.USAGE_RENDER_ATTACHMENT); widok = RenderSystem.getDevice().createTextureView(plotno);
        }
        if (puste == null) { puste = tekstura("puste", 1, 1, 0); ByteBuffer b = MemoryUtil.memCalloc(4); RenderSystem.getDevice().createCommandEncoder().writeToTexture(puste, b, NativeImage.Format.RGBA, 0, 0, 0, 0, 1, 1); MemoryUtil.memFree(b); pusteV = RenderSystem.getDevice().createTextureView(puste); }

        float prop = W / (float) H, op = teraz.prop, zoom = ruch && moja ? .955f : 1, fx = prop < op ? prop / op : 1, fy = prop < op ? 1 : op / prop;
        fx *= zoom; fy *= zoom;
        w = W / fx; h = H / fy; x0 = -(1 - fx) / 2 * w; y0 = -(1 - fy) / 2 * h;
        // Licho mruga co kilka sekund, a oko idzie za kursorem.
        if (t > nastMrug) { mrug = t; nastMrug = t + 2600 + (long) (Math.random() * 5200); }
        long q = t - mrug;
        float pow = q < 90 ? q / 90f : q < 140 ? 1 : q < 260 ? 1 - (q - 140) / 120f : 0;
        float deszcz = !moja ? z.deszcz : 0;
        if (Moduly.START_DESZCZ.v == 1) deszcz = Math.max(deszcz, 1); else if (Moduly.START_DESZCZ.v == 2) deszcz = 0;
        int platki = Moduly.START_PLATKI.v == 0 ? moja ? 0 : z.platki : Moduly.START_PLATKI.v == 1 ? 0 : Moduly.START_PLATKI.v - 1;
        float bl = 0;
        if (deszcz > 0 && Moduly.START_BURZA.v && !wGrze) {
            if (t > nastBlysk) { if (nastBlysk > 0) { blyskOd = t; Szmer.grzmot(); } nastBlysk = t + 14000 + (long) (Math.random() * 26000); }
            float u = (t - blyskOd) / 1000f; bl = u > 1.4f ? 0 : (float) (Math.exp(-u * 3.2) * (.55 + .45 * Math.sin(u * 23)));
        }
        float wejscie = Math.min(1, (t - odKiedy) / 450f), bx = mx + (ruch ? .30f * Mth.sin(s * .23f) : 0), by = my + (ruch ? .22f * Mth.sin(s * .31f + 1) : 0);
        TM.set(s, bx * .010f, by * .010f, op, 0, 0, 0, deszcz, 1.5f, Scena3D.BLISKO, Scena3D.DALEKO, 0, pow, mx * 1.4f, my * .8f, platki);
        BARWY.set(0, 0, 0, 0, 0, 0, 0, 0, cienLewy, bx * .012f, by * .012f, 0, 0, 0, 0, 1);
        if (!moja) {
            if (!wGrze) pilnuj(mc, dt);
            // Kamera chodzi za kursorem, sama lekko pływa, a na wejściu podjeżdża z tyłu.
            float gl = ruch ? Moduly.START_GLEBIA.f() / 100 : 0, wj = ruch ? Math.min(1, (t - odKiedy) / 1800f) : 1, dal = (1 - wj) * (1 - wj) * (1 - wj);
            Scena3D sc = teraz.scena;
            sc.ustaw(Mth.clamp(bx * .55f * gl, -1, 1), Mth.clamp(-by * .55f * gl, -1, 1), Mth.clamp(-dal + (ruch ? .10f * gl * Mth.sin(s * .17f) : 0), -1, 1), fx, fy);
            sc.rysuj(W, H, (float) Math.min(wGrze ? 1 : GESTOSC[gest], Math.max(1, Math.sqrt(9_000_000d / ((double) W * H)))), s, -mx * .5f * Math.min(1, gl));
            kosX = sc.niebX; kosY = sc.niebY;
            TM.m01(sc.niebX).m02(sc.niebY).m10(z.kx).m11(z.ky).m12(z.kr).m23(sc.blask);
            BARWY.set(z.chmury[0], z.chmury[1], z.chmury[2], z.chmury[3], z.mgla[0], z.mgla[1], z.mgla[2], z.mgla[3], cienLewy, sc.powX, sc.powY, 0, 0, 0, 0, 1);
        }
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(BARWY, new Vector4f(moja ? .8f : z.horyzont, jasnosc * wejscie, moja ? 1 : teraz.scena.eks, bl), new Vector3f(fx, fy, Moduly.START_KSIEZYC.v ? Moduly.LOGO.v : -1), TM);
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try (RenderPass p = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Licho: tapeta", widok, OptionalInt.empty())) {
            p.setPipeline(moja ? P_WLASNA : P_SCENA);
            RenderSystem.bindDefaultUniforms(p);
            p.setUniform("DynamicTransforms", u);
            GpuTextureView[] v = moja ? new GpuTextureView[]{teraz.v, pusteV, pusteV, pusteV, pusteV, pusteV} : new GpuTextureView[]{teraz.scena.tNiebo.w(), Scena3D.kolor.w(), Scena3D.glebia.w(), Scena3D.BLASK[1].w(), Scena3D.BLASK[3].w(), Scena3D.BLASK[5].w()};
            for (int i = 0; i < 6; i++) p.bindTexture("Sampler" + i, v[i], i == 2 ? RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST) : gladko);
            p.draw(0, 3);
        }
        if (!wGrze) Szmer.deszcz(deszcz);
        return true;
    }
    /** Czy punkt okna trafia w księżyc. */
    static boolean wKsiezyc(float px, float py) {
        Wzor z = wzor(dla);
        if (z == null || z.kr == 0) return false;
        float dx = px - x0 - (z.kx + kosX) * w, dy = py - y0 - (z.ky + kosY) * h;
        return dx * dx + dy * dy < z.kr * z.kr * h * h;
    }

    // ------------------------------------------------------------------ miniatury własnych obrazków
    private static final java.util.Map<String, Identifier> MINI = new java.util.HashMap<>();
    private static int nrMini;
    private static final java.util.Set<String> ROBIONE = new java.util.HashSet<>();
    /** Null, dopóki miniatura się robi. */
    public static Identifier miniatura(String plik) {
        Identifier i = MINI.get(plik);
        if (i == null && ROBIONE.add(plik)) CompletableFuture.supplyAsync(() -> {
            try {
                Obraz o = dekoduj(Files.newInputStream(katalog().resolve(plik)));
                NativeImage n = new NativeImage(256, 144, false);
                float p = o.w / (float) o.h, fx = p > 16f / 9 ? 16f / 9 / p : 1, fy = p > 16f / 9 ? 1 : p / (16f / 9);
                for (int y = 0; y < 144; y++) for (int x = 0; x < 256; x++) {
                    int[] s = new int[3];
                    for (int j = 0; j < 4; j++) for (int l = 0; l < 4; l++) { int a = (int) (((x + l / 4f) / 256 * fx + (1 - fx) / 2) * o.w), b = (int) (((y + j / 4f) / 144 * fy + (1 - fy) / 2) * o.h), c = (b * o.w + a) * 4; for (int m = 0; m < 3; m++) s[m] += o.b.get(c + m) & 255; }
                    n.setPixel(x, y, 0xFF000000 | s[0] / 16 << 16 | s[1] / 16 << 8 | s[2] / 16);
                }
                o.zwolnij(); return n;
            } catch (Exception e) { return null; }
        }).thenAcceptAsync(n -> { if (n != null) { Identifier d = Styl.id("tapeta_mini/" + nrMini++); Minecraft.getInstance().getTextureManager().register(d, new DynamicTexture(() -> "Licho: miniatura", n)); MINI.put(plik, d); } }, Minecraft.getInstance());
        return i;
    }
    /** Odkłada obrazek gracza do podfolderu, więc niczego nie kasuje na stałe. */
    public static void usun(String plik) {
        try { Path k = katalog().resolve("usuniete"); Files.createDirectories(k); Files.move(katalog().resolve(plik), k.resolve(plik), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { return; }
        Identifier m = MINI.remove(plik); if (m != null) Minecraft.getInstance().getTextureManager().release(m);
        ROBIONE.remove(plik); ZLE.remove(WLASNA + plik);
        if (Moduly.START_TAPETA.v.equals(WLASNA + plik)) Moduly.START_TAPETA.domyslna();
    }
    /** Zwykłe okno wyboru pliku z systemu. Działa obok, więc gra się nie zatrzymuje. */
    private static volatile boolean okno;
    public static void wybierzPlik(java.util.function.Consumer<String> po) { wybierzPlik("Wybierz tapete", Tapety::dodaj, po); }
    public static void wybierzPlik(String tytul, java.util.function.Function<Path, String> co, java.util.function.Consumer<String> po) {
        if (okno) return;
        okno = true;
        Thread w = new Thread(() -> {
            String s = null;
            try (MemoryStack m = MemoryStack.stackPush()) {
                var f = m.mallocPointer(3); f.put(m.UTF8("*.png")).put(m.UTF8("*.jpg")).put(m.UTF8("*.jpeg")).flip();
                s = org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog(tytul, System.getProperty("user.home") + java.io.File.separator, f, "Obrazki PNG i JPG", false);
            } finally { okno = false; }
            String p = s;
            if (p != null) Minecraft.getInstance().execute(() -> po.accept(co.apply(Path.of(p))));
        }, "Licho: wybór tapety");
        w.setDaemon(true); w.start();
    }
}
