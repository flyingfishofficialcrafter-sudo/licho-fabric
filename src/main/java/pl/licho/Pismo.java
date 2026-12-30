package pl.licho;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;
import org.slf4j.LoggerFactory;
import pl.licho.ust.Moduly;

/** Czcionki do wyboru: nasza z pikseli, te z komputera gracza i własne pliki. Nic z komputera nie trafia do paczki klienta. */
public final class Pismo {
    /** Czcionka: nazwa w menu, plik zwykły i pogrubiony. Bez pliku to nasza pikselowa. */
    public record Kroj(String nazwa, Path plik, Path gruby) { }
    /** Miejsca, w których gra trzyma zestawy liter. */
    public interface Zestawy { void licho$podmien(Identifier id, GlyphProvider g); }
    public interface Pamiec { void licho$zapomnij(); }

    public static final Path FOLDER = FabricLoader.getInstance().getGameDir().resolve("licho").resolve("czcionki");
    public static final List<Kroj> KROJE = new ArrayList<>();
    public static final List<Pamiec> PAMIECI = new ArrayList<>();
    private static final Identifier GRY = Identifier.withDefaultNamespace("default");
    private static final String PROBA = "Smuga za postacią. Zażółć gęślą jaźń 0123456789";
    private static final float LICHO_SZER = 32.63f;
    private static final HashMap<Identifier, GlyphProvider> NASZE = new HashMap<>();
    private static final HashMap<Path, Miara> MIARY = new HashMap<>();
    /** Zestaw jest gotowy dla tej skali: 0 jeszcze nie, 1 tak. */
    private static final boolean[][] GOTOWE = new boolean[2][Styl.SKALE.length];
    private static final HashMap<String, Style> WZORY = new HashMap<>();
    private static int skalaGry;
    private static Kroj klienta, gry;

    private record Miara(float wys, float szer, boolean polska) { }

    private Pismo() { }

    // ------------------------------------------------------------------ lista
    private static void windows(Path f, String nazwa, String plik, String gruby) {
        Path p = f.resolve(plik), g = gruby == null ? null : f.resolve(gruby);
        if (Files.isRegularFile(p)) KROJE.add(new Kroj(nazwa, p, g != null && Files.isRegularFile(g) ? g : null));
    }
    /** Szuka czcionek od nowa: te, które ma każdy Windows, i pliki z folderu gracza. */
    public static void szukaj() {
        KROJE.clear();
        KROJE.add(new Kroj("Licho", null, null));
        String w = System.getenv("WINDIR");
        if (w != null) {
            Path f = Path.of(w, "Fonts");
            windows(f, "Bahnschrift", "bahnschrift.ttf", null); windows(f, "Segoe", "segoeui.ttf", "segoeuib.ttf"); windows(f, "Trebuchet", "trebuc.ttf", "trebucbd.ttf");
            windows(f, "Verdana", "verdana.ttf", "verdanab.ttf"); windows(f, "Impact", "impact.ttf", null); windows(f, "Comic", "comic.ttf", "comicbd.ttf");
            windows(f, "Odręczna", "segoepr.ttf", "segoeprb.ttf"); windows(f, "Pisana", "segoesc.ttf", "segoescb.ttf"); windows(f, "Atrament", "Inkfree.ttf", null);
            windows(f, "Georgia", "georgia.ttf", "georgiab.ttf"); windows(f, "Constantia", "constan.ttf", "constanb.ttf"); windows(f, "Candara", "candara.ttf", "candarab.ttf");
            windows(f, "Gabriola", "Gabriola.ttf", null); windows(f, "Consolas", "consola.ttf", "consolab.ttf");
        }
        if (Files.isDirectory(FOLDER)) try (var s = Files.list(FOLDER)) {
            s.filter(p -> p.toString().toLowerCase().matches(".*\\.(ttf|otf)")).sorted().limit(24).forEach(p -> { String n = p.getFileName().toString(); KROJE.add(new Kroj(n.substring(0, n.length() - 4), p, null)); });
        } catch (IOException e) { LoggerFactory.getLogger("Licho").warn("Nie mogę przejrzeć folderu z czcionkami", e); }
    }
    public static Kroj kroj(String nazwa) {
        for (Kroj k : KROJE) if (k.nazwa.equals(nazwa)) return k;
        return null;
    }

    // ------------------------------------------------------------------ litery z pliku
    /** Bierze z czcionki tylko łacińskie litery, cyfry i znaki. Resztę dalej rysuje gra. */
    private static final class Litery implements GlyphProvider {
        private final GlyphProvider g; private final IntSet s = new IntOpenHashSet();
        Litery(GlyphProvider g) { this.g = g; g.getSupportedGlyphs().forEach(i -> { if (i > 32 && i < 0x530 && i != 0xAD || i >= 0x2010 && i <= 0x2044 || i == 0x20AC || i == 0x2122) s.add(i); }); if (g.getGlyph(32) != null) s.add(32); }
        @Override public UnbakedGlyph getGlyph(int i) { return s.contains(i) ? g.getGlyph(i) : null; }
        @Override public IntSet getSupportedGlyphs() { return s; }
        @Override public void close() { g.close(); }
    }
    private static ByteBuffer wczytaj(Path p) throws IOException {
        byte[] b = Files.readAllBytes(p);
        ByteBuffer m = MemoryUtil.memAlloc(b.length);
        m.put(b).flip();
        return m;
    }
    private static FT_Face otworz(ByteBuffer m) throws IOException {
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            try (MemoryStack s = MemoryStack.stackPush()) {
                PointerBuffer p = s.mallocPointer(1);
                if (FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), m, 0, p) != 0) throw new IOException("To nie jest czcionka");
                FT_Face f = FT_Face.create(p.get(0));
                if (FreeType.FT_Select_Charmap(f, FreeType.FT_ENCODING_UNICODE) != 0) { FreeType.FT_Done_Face(f); throw new IOException("Czcionka bez zwykłych liter"); }
                return f;
            }
        }
    }
    /** Wysokość wielkiej litery i szerokość zwykłego zdania, liczone raz na plik. */
    private static Miara miara(Path p) throws IOException {
        Miara x = MIARY.get(p);
        if (x != null) return x;
        ByteBuffer m = wczytaj(p);
        try {
            FT_Face f = otworz(m);
            try {
                FreeType.FT_Set_Pixel_Sizes(f, 200, 200);
                float w = 0; boolean pol = true;
                for (int i = 0; i < PROBA.length(); i++) {
                    int n = (int) FreeType.FT_Get_Char_Index(f, PROBA.charAt(i));
                    if (n == 0) { pol = false; continue; }
                    FreeType.FT_Load_Glyph(f, n, FreeType.FT_LOAD_NO_HINTING | FreeType.FT_LOAD_NO_BITMAP);
                    w += f.glyph().advance().x() / 64f / 200;
                }
                FreeType.FT_Load_Glyph(f, (int) FreeType.FT_Get_Char_Index(f, 'H'), FreeType.FT_LOAD_NO_HINTING | FreeType.FT_LOAD_NO_BITMAP);
                x = new Miara(Math.max(.2f, f.glyph().metrics().horiBearingY() / 64f / 200), w, pol);
            } finally { synchronized (FreeTypeUtil.LIBRARY_LOCK) { FreeType.FT_Done_Face(f); } }
        } finally { MemoryUtil.memFree(m); }
        MIARY.put(p, x);
        return x;
    }
    public static boolean polska(Kroj k) { try { return k.plik == null || miara(k.plik).polska; } catch (IOException e) { return true; } }

    /** wys to wysokość wielkiej litery, jaką ma nasza czcionka, a gest to liczba pikseli ekranu na jednostkę. */
    private static GlyphProvider zrob(Kroj k, boolean gruby, float wys, float gest, float ile) {
        ByteBuffer m = null;
        try {
            Path p = gruby && k.gruby != null ? k.gruby : k.plik;
            Miara x = miara(p);
            // szerokie czcionki są odrobinę mniejsze, żeby napisy mieściły się tam gdzie zawsze
            float w = x.szer / x.wys / LICHO_SZER, c = wys * Math.min(1.06f, 1.04f / w) * ile;
            c = Math.max(c, wys * .8f * ile);
            float px = Math.max(1, Math.round(c * gest / x.wys)), prawd = px * x.wys / gest, dol = Math.round((prawd - wys) / 2 * gest) / gest;
            m = wczytaj(p);
            FT_Face f = otworz(m);
            GlyphProvider g = new TrueTypeGlyphProvider(m, f, px / gest, gest, 0, dol, "");
            m = null;
            return new Litery(g);
        } catch (Exception e) {
            if (m != null) MemoryUtil.memFree(m);
            LoggerFactory.getLogger("Licho").warn("Nie udało się użyć czcionki {}: {}", k.nazwa, e.toString());
            return null;
        }
    }
    private static void podmien(Identifier id, GlyphProvider g) {
        ((Zestawy) ((pl.licho.mixin.MinecraftCzcionki) Minecraft.getInstance()).licho$czcionki()).licho$podmien(id, g);
        GlyphProvider stary = g == null ? NASZE.remove(id) : NASZE.put(id, g);
        if (stary != null) stary.close();
        for (Pamiec p : PAMIECI) p.licho$zapomnij();
    }

    // ------------------------------------------------------------------ użycie
    /** Woła to pierwszy napis w danej wielkości, więc nieużywane skale nic nie kosztują. */
    static void przygotuj(int rodzaj, int skala) {
        if (GOTOWE[rodzaj][skala]) return;
        GOTOWE[rodzaj][skala] = true;
        Identifier id = Styl.idCzcionki(rodzaj, skala);
        if (klienta == null || klienta.plik == null) { if (NASZE.containsKey(id)) podmien(id, null); return; }
        podmien(id, zrob(klienta, Moduly.CZC_GRUBA.v, rodzaj == Styl.DUZA ? 15 : 10, Styl.SKALE[skala], 1));
    }
    /** Styl do podglądu w menu: nazwa czcionki napisana nią samą. */
    public static Style wzor(Kroj k, int skala) {
        return WZORY.computeIfAbsent(k == null ? "" : k.nazwa + skala, s -> {
            Identifier id = Styl.id("wzor_" + Integer.toHexString(s.hashCode()));
            podmien(id, k == null ? null : k.plik == null ? piksele("jersey15", 27, Styl.SKALE[skala]) : zrob(k, false, 15, Styl.SKALE[skala], 1));
            return Style.EMPTY.withFont(new FontDescription.Resource(id));
        });
    }

    /** Po zmianie w menu i po wczytaniu ustawień. */
    public static void zmiana() {
        if (KROJE.isEmpty()) szukaj();
        klienta = kroj(Moduly.CZC_KLIENTA.v); gry = Moduly.CZC_GRY.v.isEmpty() ? null : kroj(Moduly.CZC_GRY.v);
        for (boolean[] a : GOTOWE) java.util.Arrays.fill(a, false);
        Styl.wyczyscNapisy();
        skalaGry = 0;
    }
    /** Co klatkę, przed rysowaniem: podmienia czcionkę gry, gdy zmienił się wybór albo wielkość interfejsu. */
    public static void klatka(Minecraft mc) {
        int s = mc.getWindow().getGuiScale();
        if (s == skalaGry) return;
        skalaGry = s;
        if (gry == null) { if (NASZE.containsKey(GRY)) podmien(GRY, null); return; }
        GlyphProvider g;
        if (gry.plik == null) g = nasza(s); else g = zrob(gry, Moduly.CZC_GRY_GRUBA.v, 7, s, Moduly.CZC_GRY_ROZM.f() / 100);
        podmien(GRY, g);
    }
    /** Nasza czcionka z pikseli w całej grze: jeden jej piksel to równe piksele ekranu. */
    private static GlyphProvider nasza(int s) { return piksele("jersey10", Math.max(1, Math.round(7f * s / 10)) * 18.6667f / s, s); }
    private static GlyphProvider piksele(String plik, float roz, float gest) {
        ByteBuffer m = null;
        try (var in = Minecraft.getInstance().getResourceManager().open(Styl.id("font/" + plik + ".ttf"))) {
            byte[] b = in.readAllBytes();
            m = MemoryUtil.memAlloc(b.length); m.put(b).flip();
            FT_Face f = otworz(m);
            GlyphProvider g = new TrueTypeGlyphProvider(m, f, roz, gest, 0, 0, "");
            m = null;
            return new Litery(g);
        } catch (IOException e) { if (m != null) MemoryUtil.memFree(m); return null; }
    }
    /** Przeładowanie zasobów zamyka zestawy gry, więc nasze trzeba założyć od nowa. */
    public static void poPrzeladowaniu() {
        for (GlyphProvider g : NASZE.values()) if (g != null) g.close();
        NASZE.clear(); WZORY.clear();
        zmiana();
    }
}
