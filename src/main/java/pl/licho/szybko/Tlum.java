package pl.licho.szybko;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import pl.licho.ust.Moduly;

/** Tłum graczy na dużym serwerze: ta sama postać za każdym razem liczona taniej. */
public final class Tlum {
    /** Od tylu kratek błysk zaklęć na zbroi i broni to już tylko kilka migających pikseli. */
    private static final float BLYSK = 28;
    /** Nick jednej postaci: gotowy tekst, jego szerokość i ułożone litery, osobno przez ściany i zwykłe. */
    private static final class Nazwa {
        final Component tekst;
        final boolean miga;
        final Font.PreparedText[] litery = new Font.PreparedText[2];
        final float[] x = new float[2], y = new float[2];
        final int[] kolor = new int[2], tlo = new int[2];
        int takt, szer = -1, nast;
        Nazwa(Component t) { tekst = t; miga = t.visit((s, n) -> s.isObfuscated() ? Optional.of(true) : Optional.empty(), Style.EMPTY).isPresent(); }
    }
    private static final Int2ObjectOpenHashMap<Nazwa> NAZWY = new Int2ObjectOpenHashMap<>();
    private static final Reference2ObjectOpenHashMap<Component, Nazwa> TEKSTY = new Reference2ObjectOpenHashMap<>();
    private static float daleko = BLYSK * BLYSK;
    private static int takt;
    private static Object swiat;
    private Tlum() { }

    public static void klatka(Minecraft mc) {
        float z = Moduly.ZOOM.wl ? pl.licho.Zoom.ostatni() : 1;
        float prog = Moduly.ARENA.wl && Moduly.ARENA_SPRINT.v && pl.licho.ust.Tune.tlum ? 12 : BLYSK;
        daleko = Moduly.PRZYSP.wl && Moduly.PRZ_BLYSK.v ? prog * prog * z * z : Float.MAX_VALUE;
        int t = mc.gui.getGuiTicks();
        if (!NAPISY.isEmpty()) {
            if (mc.level != swiat || mc.getOverlay() != null || !Moduly.PRZYSP.wl || !Moduly.PRZ_NAPISY.v) NAPISY.clear();
            else if (t / 100 != takt / 100) NAPISY.values().removeIf(n -> t - n.takt > 40 || t < n.takt);
        }
        if (mc.level != swiat || mc.getOverlay() != null || !Moduly.PRZYSP.wl || !Moduly.PRZ_NICKI.v) { swiat = mc.level; bezNazw(); }
        else if (t / 100 != takt / 100) NAZWY.values().removeIf(n -> { boolean stara = t - n.takt > 40 || t < n.takt; if (stara) TEKSTY.remove(n.tekst); return stara; });
        takt = t;
        Skory.klatka(mc);
    }
    /** Napis na tabliczce, ramce albo w powietrzu: gra trzyma go w pamięci, ale litery układa od nowa w każdej klatce. */
    private static final class Napis {
        final boolean miga;
        Font.PreparedText litery;
        float x, y;
        int kolor, tlo, takt;
        boolean cien;
        Font font;
        Napis(net.minecraft.util.FormattedCharSequence s) { boolean[] m = new boolean[1]; s.accept((i, st, z) -> { m[0] |= st.isObfuscated(); return !m[0]; }); miga = m[0]; }
    }
    private static final Reference2ObjectOpenHashMap<net.minecraft.util.FormattedCharSequence, Napis> NAPISY = new Reference2ObjectOpenHashMap<>();
    public static int gotowych;
    public static Font.PreparedText napis(Font f, net.minecraft.util.FormattedCharSequence s, float x, float y, int kolor, boolean cien, int tlo) {
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_NAPISY.v) return null;
        Napis n = NAPISY.get(s);
        if (n == null) { if (NAPISY.size() > 4096) NAPISY.clear(); NAPISY.put(s, n = new Napis(s)); }
        n.takt = takt;
        if (n.miga) return null;
        if (n.font != f || n.litery == null || n.x != x || n.y != y || n.kolor != kolor || n.tlo != tlo || n.cien != cien) { n.x = x; n.y = y; n.kolor = kolor; n.tlo = tlo; n.cien = cien; n.font = f; n.litery = f.prepareText(s, x, y, kolor, cien, false, tlo); } else gotowych++;
        return n.litery;
    }
    private static void bezNazw() { if (!NAZWY.isEmpty()) { NAZWY.clear(); TEKSTY.clear(); } }
    /** Litery zmieniły miejsce na obrazku czcionki, więc ułożone nicki są nieważne. */
    public static void noweLitery() { NAPISY.clear(); bezNazw(); }
    public static boolean bezBlysku(double kwadrat) { return kwadrat > daleko; }

    /** Nick z rangą gra składa od zera w każdej klatce. Zmienić się może najwyżej raz na takt, a ten sam nick zostaje tym samym tekstem. */
    public static Component nazwa(Entity e, Supplier<Component> gra) {
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_NICKI.v || swiat == null) return gra.get();
        Nazwa n = NAZWY.get(e.getId());
        if (n != null && n.takt == takt) return n.tekst;
        Component k = gra.get();
        if (n != null && n.tekst.equals(k)) { n.takt = takt; return n.tekst; }
        if (n != null) { NAZWY.remove(e.getId()); TEKSTY.remove(n.tekst); }
        if (k == null || TEKSTY.containsKey(k)) return k;
        n = new Nazwa(k); n.takt = takt; NAZWY.put(e.getId(), n); TEKSTY.put(k, n);
        return k;
    }
    /** Szerokość nicku liczona raz. */
    public static int szer(Font f, Component k, java.util.function.IntSupplier gra) {
        Nazwa n = TEKSTY.get(k);
        if (n == null || n.miga) return gra.getAsInt();
        return n.szer >= 0 ? n.szer : (n.szer = gra.getAsInt());
    }
    /** Ułożone litery nicku albo null, gdy ma je ułożyć gra. Migające litery zmieniają się co klatkę. */
    public static Font.PreparedText litery(Font f, Component k, float x, float y, int kolor, int tlo) {
        Nazwa n = TEKSTY.get(k);
        if (n == null || n.miga) return null;
        for (int i = 0; i < 2; i++) if (n.litery[i] != null && n.x[i] == x && n.y[i] == y && n.kolor[i] == kolor && n.tlo[i] == tlo) return n.litery[i];
        int i = n.nast; n.nast = 1 - i;
        n.x[i] = x; n.y[i] = y; n.kolor[i] = kolor; n.tlo[i] = tlo;
        return n.litery[i] = f.prepareText(k.getVisualOrderText(), x, y, kolor, false, false, tlo);
    }
}
