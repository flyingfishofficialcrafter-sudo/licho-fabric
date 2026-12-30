package pl.licho;

import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Kolory, skala i napisy klienta. Jedna jednostka to jeden piksel na ekranie 1080p. */
public final class Styl {
    public static final int CZERN = 0xFF14110A, CZERN2 = 0xFF262013, CZERN3 = 0xFF3A301A, SZARY = 0xFFB3A985, CIEMNY = 0xFF7D7250, BIEL = 0xFFF4EFDC, KRAWEDZ = 0xFF49402B, POMOC = 0xFFB8AF98, CZERWONY = 0xFFFF8D75;
    public static int akcent = 0xFFF2CB2E;

    public static final float[] SKALE = {2 / 3f, 5 / 6f, 1f, 4 / 3f, 1.5f, 2f, 3f};
    private static final String[] KODY = {"067", "083", "100", "133", "150", "200", "300"};
    public static final int DUZA = 0, MALA = 1;
    private static final Style[][] CZCIONKI = new Style[2][SKALE.length];
    @SuppressWarnings("unchecked") private static final HashMap<String, Napis>[][] NAPISY = new HashMap[2][SKALE.length];
    static {
        for (int r = 0; r < 2; r++) for (int i = 0; i < SKALE.length; i++) {
            CZCIONKI[r][i] = Style.EMPTY.withFont(new FontDescription.Resource(idCzcionki(r, i)));
            NAPISY[r][i] = new HashMap<>();
        }
    }

    /** Gotowy do narysowania napis razem z szerokością. */
    public record Napis(FormattedCharSequence tekst, int szer) { }

    private Styl() { }

    static Identifier idCzcionki(int rodzaj, int skala) { return id((rodzaj == 0 ? "duza_" : "mala_") + KODY[skala]); }
    static Style czcionka(int rodzaj, int skala) { return CZCIONKI[rodzaj][skala]; }

    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath("licho", s); }

    /** Numer skali pasujący do wysokości okna. */
    public static int skala(int wysokosc) {
        float s = wysokosc / 1080f;
        int n = 0;
        for (int i = 0; i < SKALE.length; i++) if (SKALE[i] <= s * 1.09f) n = i;
        return n;
    }
    public static int skala(int wysokosc, int przesun) { return Mth.clamp(skala(wysokosc) + przesun, 0, SKALE.length - 1); }

    public static Napis napis(String s, int rodzaj, int skala) {
        HashMap<String, Napis> m = NAPISY[rodzaj][skala];
        Napis n = m.get(s);
        if (n != null) return n;
        if (m.size() > 600) m.clear();
        Pismo.przygotuj(rodzaj, skala);
        Font f = Minecraft.getInstance().font;
        Component c = Component.literal(Jezyk.bezZnaku(Jezyk.t(s))).withStyle(CZCIONKI[rodzaj][skala]);
        n = new Napis(c.getVisualOrderText(), f.width(c));
        m.put(s, n);
        return n;
    }
    /** Po przeładowaniu zasobów szerokości mogą być inne. */
    public static void wyczyscNapisy() { Jezyk.odswiez(); for (HashMap<String, Napis>[] a : NAPISY) for (HashMap<String, Napis> m : a) m.clear(); }

    public static int tecza(float przes) { return 0xFF000000 | Mth.hsvToRgb((pl.licho.Zegar.ms() % 4000 / 4000f + przes) % 1f, .62f, 1f); }
    public static int alfa(int kolor, float a) { return kolor & 0xFFFFFF | Math.round((kolor >>> 24) * Mth.clamp(a, 0, 1)) << 24; }
    public static int miks(int a, int b, float t) {
        int o = 0;
        for (int i = 0; i < 32; i += 8) o |= Math.round(Mth.lerp(t, a >>> i & 255, b >>> i & 255)) << i;
        return o;
    }
    /** Czarny albo biały napis, zależnie od tła. */
    public static int naTle(int tlo) { return ((tlo >> 16 & 255) * 3 + (tlo >> 8 & 255) * 6 + (tlo & 255)) / 10 > 120 ? CZERN : BIEL; }
}
