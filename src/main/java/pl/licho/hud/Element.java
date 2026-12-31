package pl.licho.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Modul;
import pl.licho.ust.Opcja;

/** Jeden ruchomy element na ekranie gry. Położenie liczone od najbliższego rogu, więc zmiana okna go nie psuje. */
public abstract class Element {
    protected static final Minecraft MC = Minecraft.getInstance();
    public final Modul modul;
    public final Opcja.Wybor rozmiar;
    public final Opcja.Liczba tlo;
    public final Opcja.Tak cien;
    public final Opcja.Kolor kolEtykiety, kolWartosci;
    /** Kotwica: 0 lewo/góra, 1 środek, 2 prawo/dół. Przesunięcie w jednostkach. */
    public int kotwX, kotwY, dx, dy;
    private final int domKx, domKy, domDx, domDy;
    /** Rozmiar treści w jednostkach, ustawiany przy rysowaniu. */
    public int w = 40, h = 15;
    /** Ostatnie położenie w pikselach okna. */
    public float px, py, pw, ph;
    boolean visible;
    private long nastepne;

    protected Element(Modul m, int kx, int ky, int dx, int dy) {
        modul = m; kotwX = domKx = kx; kotwY = domKy = ky; this.dx = domDx = dx; this.dy = domDy = dy;
        rozmiar = m.wybor("rozmiar", "Wielkość", 1, "Mała", "Zwykła", "Duża", "Wielka");
        kolEtykiety = m.kolor("kolet", "Kolor główny", 0xFF);
        kolWartosci = m.wlasny("kolwa", "Kolor napisów", 0xFFFFFFFF);
        tlo = m.liczba("tlo", "Tło", 0, 100, 5, 0, "%");
        cien = m.tak("cien", "Cień pod napisami", true);
        m.akcja("Wróć na swoje miejsce", this::naMiejsce);
        Hud.ELEMENTY.add(this);
    }
    public void naMiejsce() { kotwX = domKx; kotwY = domKy; dx = domDx; dy = domDy; pl.licho.ust.Konfig.zmieniono(); }

    /** Odświeża napisy; wołane kilka razy na sekundę, nie co klatkę. */
    protected abstract void odswiez();
    /** Rysuje od (0,0) i ustawia w oraz h. */
    protected abstract void rysuj(Rys r);
    /** Czy w tej chwili jest co pokazać. Przy ustawianiu HUD-u rysujemy zawsze. */
    protected boolean pokaz() { return true; }
    protected int coIleMs() { return 100; }
    /** Poprawka miejsca na ekranie, dopóki gracz sam niczego nie przesunął. */
    protected void domyslnie(int oknoW, int oknoH) { }

    final void klatka(Rys r, net.minecraft.client.gui.GuiGraphics g, int baza, int oknoW, int oknoH, long teraz, boolean ustawianie) {
        if (teraz >= nastepne) { nastepne = teraz + coIleMs(); odswiez(); }
        visible=ustawianie || pokaz();
        if (!visible) return;
        int sk = Math.clamp(baza + rozmiar.v - 1, 0, Styl.SKALE.length - 1);
        float s = Styl.SKALE[sk], sb = Styl.SKALE[baza];
        int m = tlo.v > 0 ? 8 : 0;
        pw = (w + 2 * m) * s; ph = (h + 2 * m) * s;
        px = Math.round(kotwX == 0 ? dx * sb : kotwX == 1 ? oknoW / 2f + dx * sb - pw / 2 : oknoW - dx * sb - pw);
        py = Math.round(kotwY == 0 ? dy * sb : kotwY == 1 ? oknoH / 2f + dy * sb - ph / 2 : oknoH - dy * sb - ph);
        if (kotwX == domKx && kotwY == domKy && dx == domDx && dy == domDy) { domyslnie(oknoW, oknoH); if (kotwX == 2) Hud.ominTablice(this, 10 * sb); }
        px = Math.clamp(px, 0, Math.max(0, oknoW - pw)); py = Math.clamp(py, 0, Math.max(0, oknoH - ph));
        r.start(g, sk, px, py);
        if (m > 0) { r.prost(0, 0, w + 2 * m, h + 2 * m, Styl.alfa(Styl.CZERN, tlo.f() / 100)); g.pose().translate(m, m); }
        rysuj(r);
        r.koniec();
    }

    /** Ten sam element na karcie w menu, zmniejszony tylko wtedy, gdy się nie mieści. */
    public final void miniatura(Rys r, int x, int y, int mw, int mh) {
        odswiez(); nastepne = 0;
        float s = Math.min(1.25f, Math.min(mw / (float) Math.max(1, w), mh / (float) Math.max(1, h)));
        var p = r.g.pose(); p.pushMatrix(); p.translate(x + (mw - w * s) / 2, y + (mh - h * s) / 2); p.scale(s, s); rysuj(r); p.popMatrix();
    }

    /** Ustawia element lewym górnym rogiem w pikselu okna i dobiera najbliższą kotwicę. */
    public void postaw(float x, float y, int baza, int oknoW, int oknoH) {
        float sb = Styl.SKALE[baza], cx = x + pw / 2, cy = y + ph / 2;
        kotwX = cx < oknoW * .36f ? 0 : cx > oknoW * .64f ? 2 : 1;
        kotwY = cy < oknoH * .36f ? 0 : cy > oknoH * .64f ? 2 : 1;
        dx = Math.round((kotwX == 0 ? x : kotwX == 1 ? cx - oknoW / 2f : oknoW - x - pw) / sb);
        dy = Math.round((kotwY == 0 ? y : kotwY == 1 ? cy - oknoH / 2f : oknoH - y - ph) / sb);
    }

    /** Wiersze „etykieta wartość” z kolorami elementu. */
    public abstract static class Napisy extends Element {
        private final List<String[]> wiersze = new ArrayList<>();
        protected Napisy(Modul m, int kx, int ky, int dx, int dy) { super(m, kx, ky, dx, dy); }
        protected void czysc() { wiersze.clear(); }
        /** Na przemian: etykieta (kolor główny), wartość (kolor napisów). Pusty tekst jest pomijany. */
        protected void wiersz(String... s) { wiersze.add(s); }
        @Override protected boolean pokaz() { return !wiersze.isEmpty(); }
        @Override protected void rysuj(Rys r) {
            int szer = 0, y = 0, ke = kolEtykiety.kolor(), kw = kolWartosci.kolor();
            for (int i = 0; i < wiersze.size(); i++) {
                String[] a = wiersze.get(i);
                int dl = 0;
                for (String s : a) if (!s.isEmpty()) dl += r.szer(s, Styl.DUZA) + 7;
                int x = kotwX == 2 ? Math.max(0, w - dl + 7) : 0;
                for (int j = 0; j < a.length; j++) if (!a[j].isEmpty()) {
                    Styl.Napis n = Styl.napis(a[j], Styl.DUZA, r.skala);
                    r.cien(n, Styl.DUZA, x, y, j % 2 == 0 ? ke : kw, cien.v);
                    x += n.szer() + 7;
                }
                szer = Math.max(szer, dl - 7); y += 26;
            }
            w = Math.max(20, szer); h = Math.max(15, y - 11);
        }
    }
}
