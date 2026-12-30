package pl.licho.stroj;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Gra;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.start.Tapety;
import pl.licho.ust.Moduly;

/**
 * Peleryny z wyrenderowanych filmów w pętli. W pamięci leży tylko wybrany film w JPG, a kolejne klatki
 * rozpakowuje osobny wątek, więc gra na nie nie czeka. Materiał wygina się na kawałkach.
 */
public final class Peleryna {
    /** Punkty na jedną jednostkę peleryny, więc jej przód ma 200 na 320 punktów. */
    public static final int S = 20, SZ = 10 * S, WY = 16 * S, POZIOMOW = 3, KAWALKOW = 14;
    private static final String[] PLIKI = {"dziura", "zacmienie", "galaktyka", "ocean", "zorza", "burza", "lawa", "zloto", "ogien"};
    private static final String[] NAZWY = {"Czarna dziura", "Zaćmienie", "Galaktyka", "Ocean nocą", "Zorza", "Burza", "Lawa", "Płynne złoto", "Ogień", "Twój obrazek"};
    /** Klatka, która stoi, gdy ruch jest wyłączony, i trafia na kafelek w menu. */
    private static final int[] STOI = {0, 0, 0, 8, 0, 88, 0, 0, 0};
    public static final int WLASNY = PLIKI.length;
    public static final Identifier KAFELKI = Styl.id("textures/peleryny.png"), ZYWA = Styl.id("peleryna_zywa");
    private static final ClientAsset.Texture SKORKA = new ClientAsset.ResourceTexture(ZYWA, ZYWA);
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("licho");

    private record Film(int w, byte[][] klatki, int fps) { }
    /** Gotowy przód peleryny w kilku rozmiarach. Mniejsze przydają się z daleka, bo gwiazdy nie migoczą. */
    private record Klatka(int podpis, ByteBuffer[] poziomy, int srednia) { void zwolnij() { for (ByteBuffer b : poziomy) MemoryUtil.memFree(b); } }
    private static final class Plotno extends AbstractTexture {
        Plotno() {
            texture = RenderSystem.getDevice().createTexture("Licho: peleryna", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, 64 * S, 32 * S, 1, POZIOMOW);
            textureView = RenderSystem.getDevice().createTextureView(texture);
            sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, true);
        }
    }
    private static final ExecutorService ROBOTNIK = Executors.newSingleThreadExecutor(r -> { Thread w = new Thread(r, "Licho: peleryna"); w.setDaemon(true); w.setPriority(Thread.MIN_PRIORITY + 1); return w; });
    private static Plotno plotno;
    private static volatile Klatka gotowa;
    private static volatile boolean robi;
    private static volatile Film film;
    private static NativeImage elytra;
    private static int podpis, brzegi, wersja;
    private Peleryna() { }

    // ------------------------------------------------------------------ obraz
    public static String[] nazwy() { return NAZWY; }
    public static ClientAsset.Texture teraz() { return plotno == null || podpis == 0 ? Gra.PELERYNA : SKORKA; }
    public static void odNowa() { if (elytra != null) { elytra.close(); elytra = null; } }

    public static void klatka() {
        if (!RenderSystem.isOnRenderThread()) return;
        Klatka k = gotowa;
        if (k != null) { gotowa = null; wgraj(k); k.zwolnij(); robi = false; }
        if (robi) return;
        int w = Moduly.PEL_WZOR.v;
        Film f = film;
        int nr = w == WLASNY ? 0 : !Moduly.PEL_ANIM.v ? STOI[w] : f == null || f.w != w ? 0 : (int) (Zegar.nano() / 1e9 % 36000 * f.fps * Moduly.PEL_TEMPO.f() / 100) % f.klatki.length;
        int h = ((((wersja * 31 + w) * 31 + nr) * 31 + Moduly.PEL_ODCIEN.i()) * 31 + Moduly.PEL_NASYC.i()) * 31 + Moduly.PEL_JASNO.i() + 7;
        if (h == 0) h = 1;
        if (h == podpis) return;
        robi = true;
        int p = h; float[] m = barwy();
        ROBOTNIK.execute(() -> {
            try { gotowa = przygotuj(w, nr, p, m); }
            catch (IOException | RuntimeException e) { LOG.warn("Nie da się przygotować peleryny: {}", e.toString()); if (w == WLASNY) Moduly.PEL_PLIK.v = ""; else robi = false; if (w == WLASNY) robi = false; }
        });
    }
    /** Zmiana odcienia, nasycenia i jasności jako jedna macierz. Brak zmian daje null i wtedy nic się nie przelicza. */
    private static float[] barwy() {
        float o = Moduly.PEL_ODCIEN.f(), n = Moduly.PEL_NASYC.f() / 100, j = Moduly.PEL_JASNO.f() / 100;
        if (o == 0 && n == 1 && j == 1) return null;
        float c = Mth.cos(o * Mth.DEG_TO_RAD), s = Mth.sin(o * Mth.DEG_TO_RAD), a = (1 - c) / 3, b = s * .57735f;
        float[] h = {c + a, a - b, a + b, a + b, c + a, a - b, a - b, a + b, c + a}, w = {.2126f, .7152f, .0722f}, m = new float[9];
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) { float l = w[0] * h[x] + w[1] * h[3 + x] + w[2] * h[6 + x]; m[y * 3 + x] = (l + (h[y * 3 + x] - l) * n) * j; }
        return m;
    }

    // ------------------------------------------------------------------ peleryny znajomych
    private static final java.util.Map<Integer, ClientAsset.Texture> OBCE = new java.util.HashMap<>();
    /** Nieruchoma peleryna w barwach z podmienionych ustawień. Zanim się wczyta, wisi zwykła peleryna Licha. */
    public static ClientAsset.Texture obca() {
        int w = Moduly.PEL_WZOR.v; if (w == WLASNY) return Gra.PELERYNA; float[] m = barwy();
        int h = ((w * 31 + Moduly.PEL_ODCIEN.i()) * 31 + Moduly.PEL_NASYC.i()) * 31 + Moduly.PEL_JASNO.i(); ClientAsset.Texture t = OBCE.get(h); if (t != null) return t;
        if (OBCE.size() >= 24) return Gra.PELERYNA; OBCE.put(h, Gra.PELERYNA);
        ROBOTNIK.execute(() -> { try { Klatka k = przygotuj(wczytaj(w), w, STOI[w], 1, m); Minecraft.getInstance().execute(() -> { Plotno p = new Plotno(); Identifier id = Styl.id("peleryna_obca_" + Integer.toHexString(h)); Minecraft.getInstance().getTextureManager().register(id, p); brzegi(p, k); wzor(p, k); k.zwolnij(); OBCE.put(h, new ClientAsset.ResourceTexture(id, id)); }); } catch (IOException | RuntimeException e) { LOG.warn("Nie da się przygotować peleryny znajomego: {}", e.toString()); } });
        return Gra.PELERYNA;
    }

    // ------------------------------------------------------------------ praca w tle
    private static Film wczytaj(int w) throws IOException {
        try (InputStream s = Peleryna.class.getResourceAsStream("/assets/licho/peleryny/" + PLIKI[w] + ".klatki"); DataInputStream d = new DataInputStream(new java.io.BufferedInputStream(s))) {
            if (d.readUnsignedShort() != SZ || d.readUnsignedShort() != WY) throw new IOException("zły rozmiar klatek");
            byte[][] k = new byte[d.readUnsignedShort()][]; int fps = d.readUnsignedShort();
            for (int i = 0; i < k.length; i++) k[i] = new byte[d.readInt()];
            for (byte[] b : k) d.readFully(b);
            return new Film(w, k, fps);
        }
    }
    private static Klatka przygotuj(int w, int nr, int p, float[] m) throws IOException { if (w != WLASNY && (film == null || film.w != w)) film = wczytaj(w); return przygotuj(film, w, nr, p, m); }
    private static Klatka przygotuj(Film f, int w, int nr, int p, float[] m) throws IOException {
        ByteBuffer[] o = new ByteBuffer[POZIOMOW];
        o[0] = MemoryUtil.memAlloc(SZ * WY * 4);
        try {
            if (w == WLASNY) zPliku(o[0]);
            else {
                byte[] j = f.klatki[Math.min(nr, f.klatki.length - 1)];
                ByteBuffer b = MemoryUtil.memAlloc(j.length).put(j).flip();
                try (MemoryStack s = MemoryStack.stackPush()) {
                    var x = s.mallocInt(1); var y = s.mallocInt(1); var c = s.mallocInt(1);
                    ByteBuffer z = STBImage.stbi_load_from_memory(b, x, y, c, 4);
                    if (z == null) throw new IOException(STBImage.stbi_failure_reason());
                    MemoryUtil.memCopy(z, o[0]); STBImage.stbi_image_free(z);
                } finally { MemoryUtil.memFree(b); }
            }
            if (m != null) for (int i = 0; i < SZ * WY * 4; i += 4) {
                float r = o[0].get(i) & 255, g = o[0].get(i + 1) & 255, b = o[0].get(i + 2) & 255;
                for (int c = 0; c < 3; c++) o[0].put(i + c, (byte) Mth.clamp((int) (m[c * 3] * r + m[c * 3 + 1] * g + m[c * 3 + 2] * b + .5f), 0, 255));
            }
            for (int l = 1; l < POZIOMOW; l++) {
                int sz = SZ >> l, wy = WY >> l, d = SZ >> l - 1; ByteBuffer z = o[l - 1], c = o[l] = MemoryUtil.memAlloc(sz * wy * 4);
                for (int y = 0; y < wy; y++) for (int x = 0; x < sz; x++) for (int k = 0; k < 4; k++) { int i = (y * 2 * d + x * 2) * 4 + k; c.put((y * sz + x) * 4 + k, (byte) ((z.get(i) & 255) + (z.get(i + 4) & 255) + (z.get(i + d * 4) & 255) + (z.get(i + d * 4 + 4) & 255) + 2 >> 2)); }
            }
            long r = 0, g = 0, b = 0; ByteBuffer c = o[POZIOMOW - 1]; int n = (SZ >> POZIOMOW - 1) * (WY >> POZIOMOW - 1);
            for (int i = 0; i < n; i++) { r += c.get(i * 4) & 255; g += c.get(i * 4 + 1) & 255; b += c.get(i * 4 + 2) & 255; }
            return new Klatka(p, o, 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
        } catch (IOException | RuntimeException e) { for (ByteBuffer b : o) if (b != null) MemoryUtil.memFree(b); throw e; }
    }

    // ------------------------------------------------------------------ wgrywanie na kartę
    private static void wgraj(Klatka k) {
        if (plotno == null) { plotno = new Plotno(); Minecraft.getInstance().getTextureManager().register(ZYWA, plotno); }
        var e = RenderSystem.getDevice().createCommandEncoder();
        // podszewka i brzegi są z ciemnego materiału w kolorze wzoru, więc zmieniają się tylko razem ze wzorem
        int c = Styl.miks(k.srednia, 0xFF0B0B0E, .72f), kod = Moduly.PEL_WZOR.v * 1000003 + (c >> 20 & 15) * 256 + (c >> 12 & 15) * 16 + (c >> 4 & 15) + 1;
        if (kod != brzegi && (brzegi == 0 || Math.floorMod(kod, 1000003) == 0 || kod / 1000003 != brzegi / 1000003 || !Moduly.PEL_ANIM.v)) {
            brzegi = kod; brzegi(plotno, k);
        }
        wzor(plotno, k);
        var g = Minecraft.getInstance().player;
        if (g != null && g.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA)) skrzydla(k, e);
        podpis = k.podpis;
    }
    private static void wzor(Plotno plotno, Klatka k) { var e = RenderSystem.getDevice().createCommandEncoder(); for (int l = 0; l < POZIOMOW; l++) if (S % (1 << l) == 0) e.writeToTexture(plotno.getTexture(), k.poziomy[l], NativeImage.Format.RGBA, l, 0, S >> l, S >> l, SZ >> l, WY >> l); }
    private static void brzegi(Plotno plotno, Klatka k) {
        var e = RenderSystem.getDevice().createCommandEncoder(); int c = Styl.miks(k.srednia, 0xFF0B0B0E, .72f);
            for (int l = 0; l < POZIOMOW; l++) try (NativeImage o = new NativeImage(64 * S >> l, 32 * S >> l, false)) {
                int s = S >> l; float sf = (float) S / (1 << l);
                for (int y = 0; y < o.getHeight(); y++) for (int x = 0; x < o.getWidth(); x++) o.setPixel(x, y, x < 22 * sf && y < 17 * sf ? (x + y) % 2 == 0 && s > 5 ? Styl.miks(c, 0xFF000000, .12f) : c : 0);
                e.writeToTexture(plotno.getTexture(), o, l, 0, 0, 0, o.getWidth(), o.getHeight(), 0, 0);
            }
    }
    /** Elytra bierze kształt i cienie z gry, a kolor z peleryny. Liczy się tylko wtedy, gdy ją nosisz. */
    private static void skrzydla(Klatka k, com.mojang.blaze3d.systems.CommandEncoder e) {
        try {
            if (elytra == null) try (InputStream s = Minecraft.getInstance().getResourceManager().open(Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png"))) { elytra = NativeImage.read(s); }
        } catch (IOException x) { return; }
        for (int l = 1; l < POZIOMOW - 1; l++) { // co drugi punkt wystarcza, a pełny rozmiar dostaje je powiększone
            int s = S >> l, sz = 24 * s, wy = 22 * s, pw = SZ >> l, ph = WY >> l; ByteBuffer z = k.poziomy[l];
            for (int c = l == 1 ? 0 : l; c <= l; c++) {
                int r = c == l ? 1 : 2;
                try (NativeImage o = new NativeImage(sz * r, wy * r, false)) {
                    for (int y = 0; y < wy; y++) for (int x = 0; x < sz; x++) {
                        int b = elytra.getPixel((22 * s + x) * elytra.getWidth() / (64 * s), y * elytra.getHeight() / (32 * s)), w = 0;
                        if (b >>> 24 >= 26) {
                            int px = x < 12 * s ? x - 2 * s : x - 14 * s, i = (Mth.clamp(y - 3 * s, 0, ph - 1) * pw + Mth.clamp(px, 0, pw - 1)) * 4; float j = ((b >> 16 & 255) * .30f + (b >> 8 & 255) * .59f + (b & 255) * .11f) / 255;
                            w = 0xFF000000 | (z.get(i) & 255) << 16 | (z.get(i + 1) & 255) << 8 | z.get(i + 2) & 255; if (j < .62f) w = Styl.miks(w, 0xFF000000, (.62f - j) * .9f);
                        }
                        for (int q = 0; q < r; q++) for (int t = 0; t < r; t++) o.setPixel(x * r + t, y * r + q, w);
                    }
                    e.writeToTexture(plotno.getTexture(), o, c, 0, 22 * s * r, 0, sz * r, wy * r, 0, 0);
                }
            }
        }
    }

    // ------------------------------------------------------------------ własny obrazek
    public static Path katalog() { return Minecraft.getInstance().gameDirectory.toPath().resolve("licho").resolve("peleryny"); }
    /** Gotowy plik peleryny (dwa razy szerszy niż wysoki) daje swój przód, a z każdego innego obrazka gra bierze środek. */
    private static void zPliku(ByteBuffer z) throws IOException {
        String n = Moduly.PEL_PLIK.v;
        if (n.isEmpty() || !n.matches("[^/\\\\:]+\\.(?i:png|jpe?g)")) { for (int i = 0; i < SZ * WY; i++) z.putInt(i * 4, 0xFF13201C); return; }
        try (NativeImage o = Tapety.naPeleryne(Files.newInputStream(katalog().resolve(n)))) {
            int w = o.getWidth(), h = o.getHeight(); boolean gotowy = w == 2 * h && w % 64 == 0;
            float kr = gotowy ? w / 64f / S : Math.min(w / (float) SZ, h / (float) WY), x0 = gotowy ? w / 64f : (w - SZ * kr) / 2, y0 = gotowy ? w / 64f : (h - WY * kr) / 2;
            for (int y = 0; y < WY; y++) for (int x = 0; x < SZ; x++) {
                int ax = (int) (x0 + x * kr), bx = Math.max(ax + 1, (int) (x0 + (x + 1) * kr)), ay = (int) (y0 + y * kr), by = Math.max(ay + 1, (int) (y0 + (y + 1) * kr)), a = 0, r = 0, g = 0, b = 0, ile = 0;
                for (int j = ay; j < Math.min(by, h); j++) for (int i = ax; i < Math.min(bx, w); i++) { int k = o.getPixel(i, j), l = k >>> 24; a += l; r += (k >> 16 & 255) * l; g += (k >> 8 & 255) * l; b += (k & 255) * l; ile++; }
                int k = Styl.miks(0xFF17130B, a == 0 ? 0xFF17130B : 0xFF000000 | r / a << 16 | g / a << 8 | b / a, ile == 0 ? 0 : a / 255f / ile), i = (y * SZ + x) * 4;
                z.put(i, (byte) (k >> 16)).put(i + 1, (byte) (k >> 8)).put(i + 2, (byte) k).put(i + 3, (byte) 255);
            }
        }
    }
    /** Kopiuje obrazek gracza do folderu klienta. Zwraca opis kłopotu albo null, gdy się udało. */
    public static String dodaj(Path p) {
        String k = Tapety.sprawdz(p);
        if (k != null) return k;
        try {
            Files.createDirectories(katalog());
            String n = p.getFileName().toString();
            Path cel = katalog().resolve(n);
            if (!Files.exists(cel) || !Files.isSameFile(cel, p)) Files.copy(p, cel, StandardCopyOption.REPLACE_EXISTING);
            Moduly.PEL_PLIK.v = n; wersja++; Moduly.PEL_WZOR.v = WLASNY;
            return null;
        } catch (IOException e) { return "Nie udało się skopiować obrazka."; }
    }

    // ------------------------------------------------------------------ materiał
    /** Peleryna z kawałków. Pochylenia są takie jak w grze, tylko dół wychyla się bardziej niż góra. */
    public record Kawalki(float lezy, float klap, float bok, float czas, float wiatr, int swiatlo, int nakladka, float blask) implements SubmitNodeCollector.CustomGeometryRenderer {
        private static final float[][] SCIANA = new float[4][8];
        private static final org.joml.Vector3f N = new org.joml.Vector3f(), GORA = new org.joml.Vector3f(0, 1, 0);
        private static int ile;
        @Override public void render(PoseStack.Pose p, VertexConsumer q) {
            ile = 0;
            float sk = Mth.sin(bok * Mth.DEG_TO_RAD), y = 0, z = 0, x = 0, dl = 1f / KAWALKOW, g = 1 / 16f, a = 5 / 16f, k = kat(0), ny = -Mth.sin(k), nz = Mth.cos(k);
            brzeg(p, q, a, x, y, z, ny, nz, 0);
            for (int i = 0; i < KAWALKOW; i++) {
                float s1 = (i + 1f) / KAWALKOW, k1 = kat(s1), sr = (k + k1) / 2, y1 = y + Mth.cos(sr) * dl, z1 = z + Mth.sin(sr) * dl, x1 = x + sk * dl * (.4f + s1), n1y = -Mth.sin(k1), n1z = Mth.cos(k1), v0 = 1 + 16f * i / KAWALKOW, v1 = 1 + 16f * s1;
                // zewnętrzna strona, podszewka i dwa wąskie boki
                pkt(p, q, x + a, y + ny * g, z + nz * g, 1, v0, 0, ny, nz); pkt(p, q, x - a, y + ny * g, z + nz * g, 11, v0, 0, ny, nz); pkt(p, q, x1 - a, y1 + n1y * g, z1 + n1z * g, 11, v1, 0, n1y, n1z); pkt(p, q, x1 + a, y1 + n1y * g, z1 + n1z * g, 1, v1, 0, n1y, n1z);
                pkt(p, q, x - a, y, z, 12, v0, 0, -ny, -nz); pkt(p, q, x + a, y, z, 22, v0, 0, -ny, -nz); pkt(p, q, x1 + a, y1, z1, 22, v1, 0, -n1y, -n1z); pkt(p, q, x1 - a, y1, z1, 12, v1, 0, -n1y, -n1z);
                pkt(p, q, x + a, y, z, 0, v0, 1, 0, 0); pkt(p, q, x + a, y + ny * g, z + nz * g, 1, v0, 1, 0, 0); pkt(p, q, x1 + a, y1 + n1y * g, z1 + n1z * g, 1, v1, 1, 0, 0); pkt(p, q, x1 + a, y1, z1, 0, v1, 1, 0, 0);
                pkt(p, q, x - a, y + ny * g, z + nz * g, 11, v0, -1, 0, 0); pkt(p, q, x - a, y, z, 12, v0, -1, 0, 0); pkt(p, q, x1 - a, y1, z1, 12, v1, -1, 0, 0); pkt(p, q, x1 - a, y1 + n1y * g, z1 + n1z * g, 11, v1, -1, 0, 0);
                x = x1; y = y1; z = z1; k = k1; ny = n1y; nz = n1z;
            }
            brzeg(p, q, a, x, y, z, ny, nz, 1);
        }
        /** Kąt od pionu na wysokości s: 0 przy karku, 1 na samym dole. */
        private float kat(float s) {
            float ruch = Math.min(1, (lezy + Math.abs(klap)) / 40), fala = Mth.sin(czas * (2.1f + 0) - s * 3.4f) * (2.2f + 5.5f * ruch) * s + Mth.sin(czas * 5.3f - s * 6.1f) * (.5f + 3.2f * ruch) * s;
            float w = 5 + lezy / 2 * (.72f + .56f * s) * (1 - .22f * ruch * s) + klap * (.35f + 1.05f * s) + fala * wiatr;
            return Mth.clamp(w, 1.5f, 150) * Mth.DEG_TO_RAD;
        }
        private void brzeg(PoseStack.Pose p, VertexConsumer q, float a, float x, float y, float z, float ny, float nz, int dol) {
            float g = 1 / 16f, u = dol == 0 ? 1 : 11, n = dol == 0 ? -1 : 1;
            pkt(p, q, x + a, y, z, u, 0, 0, n, 0); pkt(p, q, x - a, y, z, u + 10, 0, 0, n, 0); pkt(p, q, x - a, y + ny * g, z + nz * g, u + 10, 1, 0, n, 0); pkt(p, q, x + a, y + ny * g, z + nz * g, u, 1, 0, n, 0);
        }
        private void pkt(PoseStack.Pose p, VertexConsumer q, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            float[] w = SCIANA[ile++]; w[0] = x; w[1] = y; w[2] = z; w[3] = u / 64; w[4] = v / 32; w[5] = nx; w[6] = ny; w[7] = nz;
            if (ile < 4) return;
            // gra pomija ściany odwrócone tyłem, więc punkty idą w kolejności widzianej z zewnątrz
            // Świecący wzór nie dostaje cienia od pochylenia, inaczej biel robi się szara.
            float b = v >= 1 && u >= 1 && u <= 11 && Math.min(SCIANA[0][3], SCIANA[2][3]) * 64 < 2 ? blask : 0;
            for (ile = 0; ile < 4; ile++) {
                w = SCIANA[3 - ile]; q.addVertex(p, w[0], w[1], w[2]).setColor(-1).setUv(w[3], w[4]).setOverlay(nakladka).setLight(swiatlo);
                if (b <= 0) q.setNormal(p, w[5], w[6], w[7]); else { p.transformNormal(w[5], w[6], w[7], N); N.lerp(GORA, b).normalize(); q.setNormal(N.x, N.y, N.z); }
            }
            ile = 0;
        }
    }
    public static Kawalki zGry(AvatarRenderState s, int swiatlo, int nakladka) {
        boolean moja = moja(s);
        float f = moja ? Moduly.PEL_FALA.f() / 100 : 1;
        return new Kawalki(s.capeLean * Math.min(1, .25f + .75f * f), s.capeFlap * f, s.capeLean2 / 2 * f, (float) (Zegar.nano() / 1e9 % 3600) + s.id % 17, f, moja ? jasniej(swiatlo) : swiatlo, nakladka, moja ? Moduly.PEL_BLASK.f() / 100 : 0);
    }
    public static Kawalki wMenu(float czas, int swiatlo, int nakladka) { float f = Moduly.PEL_FALA.f() / 100; return new Kawalki(7 + 7 * f, 1.5f * f * Mth.sin(czas * 1.1f), 0, czas, .9f * f, swiatlo, nakladka, 0); }
    public static boolean moja(AvatarRenderState s) { var g = Minecraft.getInstance().player; return Moduly.PELERYNA.wl && g != null && s.id == g.getId(); }
    public static boolean gieta(AvatarRenderState s) { return Moduly.PELERYNA.wl && (Moduly.PEL_GIETA.v == 2 || Moduly.PEL_GIETA.v == 1 && moja(s)) && s.outlineColor == 0; }
    /** Świecąca peleryna nie gaśnie w nocy, ale w dzień wygląda zwyczajnie. */
    public static int jasniej(int s) { int b = s >> 4 & 15, n = s >> 20 & 15; return Math.max(b, Math.round(15 * Moduly.PEL_BLASK.f() / 100)) << 4 | n << 20; }
}
