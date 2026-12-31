package pl.licho.start;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Lista po lewej stronie ekranu startowego i menu pauzy. Wybraną pozycję pokazuje żółta tabliczka z okiem, która przesuwa się za myszą. */
final class Lista {
    /** Tyle miejsca ma jedna pozycja. W niskim oknie robi się ciaśniej, żeby wszystko się zmieściło. */
    int wiersz = 54;
    static final int SZER = 390, BELKA = 48, P = 3, PRZERWA = 15;
    static final class Pozycja {
        final Supplier<String> napis; final String dopisek; final Runnable co; final int[] ikona;
        boolean przerwa;
        Pozycja(int[] ikona, Supplier<String> napis, String dopisek, Runnable co) { this.ikona = ikona; this.napis = napis; this.dopisek = dopisek; this.co = co; }
    }
    final List<Pozycja> duze = new ArrayList<>(), male = new ArrayList<>();
    int wybrana = -1, x, y, dolY;
    /** Kropka przy małej pozycji, której gracz jeszcze nie otworzył. */
    int nowa = -1;
    private boolean przerwa;
    private float ostX = -1, ostY = -1, belka, moc;
    private long ost, otwarte = pl.licho.Zegar.ms();

    void czysc() { duze.clear(); male.clear(); wybrana = nowa = -1; przerwa = false; ostX = ostY = -1; }
    private void nowa(Pozycja p) { p.przerwa = przerwa; przerwa = false; duze.add(p); }
    void dodaj(int[] i, String n, Runnable co) { nowa(new Pozycja(i, () -> n, "", co)); }
    void dodaj(int[] i, String n, String dopisek, Runnable co) { nowa(new Pozycja(i, () -> n, dopisek, co)); }
    void dodaj(int[] i, Supplier<String> n, Runnable co) { nowa(new Pozycja(i, n, "", co)); }
    void maly(String n, Runnable co) { male.add(new Pozycja(null, () -> n, "", co)); }
    /** Odstęp przed następną pozycją. */
    void przerwa() { przerwa = !duze.isEmpty(); }
    int ile() { return duze.size() + male.size(); }
    int wysokosc() { return gdzie(duze.size()); }
    private int gdzie(int i) { int w = i * wiersz; for (int j = 0; j < i && j < duze.size(); j++) if (duze.get(j).przerwa) w += PRZERWA; return i < duze.size() && duze.get(i).przerwa ? w + PRZERWA : w; }

    // Minimalny obszar logiczny także dla małego okna i niestandardowego DPI.
    float skala;
    int piksel, gora;
    boolean pelny;
    void dopasuj(int W, int H, int sk, boolean pauza, boolean komunikat) {
        wiersz = BELKA;
        int miejsca = wysokosc() + 21 + 8 * 7 + (pauza ? 54 : 33) + (komunikat ? 51 : 21) + 45 + 6;
        skala = Math.min(Styl.SKALE[sk], Math.min(W / 650f, (float)H / Math.max(720,miejsca)));
        int uw = Math.round(W / skala), uh = Math.round(H / skala);
        x = Math.max(24, Math.round(uw * .05f) / 3 * 3);
        dolY = uh - 45;
        int limit = dolY - (komunikat ? 51 : 21), odstep = pauza ? 54 : 33;
        piksel = pauza ? (uw > 1100 ? 9 : 7) : (uw > 1100 ? 12 : 9);
        // Zostaw miejsce na rogi logo, stopkę i pełne pola kliknięcia.
        wiersz = BELKA;
        while (piksel > 7 && 3 * piksel + 15 * piksel + odstep + wysokosc() > limit) piksel--;
        pelny = 3 * piksel + 15 * piksel + odstep + wysokosc() <= limit;
        int naglowek = (pelny ? 15 : 8) * piksel + odstep;
        int minY = 3 * piksel;
        while (wiersz < 54 && minY + naglowek + wysokosc() + duze.size() <= limit) wiersz++;
        gora = Math.max(minY, (limit - naglowek - wysokosc() + minY) / 2) / 3 * 3;
        y = gora + naglowek;
    }
    void skala(Rys r) {
        float poprawka = skala / Styl.SKALE[r.skala];
        r.g.pose().scale(poprawka, poprawka);
    }

    /** Ciemny brzeg po lewej, na którym lista jest czytelna przy każdej tapecie i w każdym świecie. */
    static void cienPod(Rys r, int uw, int uh, float moc, float wszedzie) {
        int pol = uw / 2 + 40;
        r.cienWPrawo(0, 0, pol, uh, 255 * moc, 255 * wszedzie, Styl.CZERN & 0xFFFFFF);
        if (wszedzie > 0) r.prost(pol, 0, uw - pol, uh, Styl.alfa(Styl.CZERN, wszedzie));
    }

    void rysuj(Rys r, float mx, float my) {
        long t = pl.licho.Zegar.ms();
        float k = !Moduly.MENU_ANIM.v ? 1 : 1 - (float) Math.exp(-Math.clamp((t - ost) / 1000f, 0, .1f) * 30);
        ost = t;
        if (mx != ostX || my != ostY) { int n = pod(r, mx, my); wybrana = n; ostX = mx; ostY = my; }
        boolean jest = wybrana >= 0 && wybrana < duze.size();
        if (jest) { int cel = gdzie(wybrana); belka = moc < .05f ? cel : Math.abs(cel - belka) < .5f ? cel : belka + (cel - belka) * k; }
        moc += ((jest ? 1 : 0) - moc) * k;
        int by = y + Math.round(belka / P) * P;
        if (moc > .02f) {
            r.zolta(x, by, SZER, BELKA, P, moc);
        }
        for (int i = 0; i < duze.size(); i++) {
            Pozycja o = duze.get(i);
            float we = !Moduly.MENU_ANIM.v ? 1 : Mth.clamp((t - otwarte - i * 24) / 150f, 0, 1);
            we = 1 - (1 - we) * (1 - we);
            int g = gdzie(i), wy = y + g, px = x + 15 - Math.round(12 * (1 - we)) * P;
            float na = Mth.clamp(1 - Math.abs(belka - g) / (wiersz * .6f), 0, 1) * moc;
            int ciemny = Styl.naTle(Styl.akcent);
            if (o.ikona == null) {
                r.prost(px + 3, wy + 9, 30, 30, Styl.alfa(Styl.CZERN, we));
                if (we > .9f) PlayerFaceRenderer.draw(r.g, Postac.skin(), px + 6, wy + 12, 24);
            } else {
                if (na < .5f) r.obraz(o.ikona, px, wy + 6 + P, P, Styl.alfa(0x90000000, we));
                r.obraz(o.ikona, px, wy + 6, P, Styl.alfa(Styl.miks(Styl.POMOC, ciemny, na), we));
            }
            String s = o.napis.get();
            int tx = px + 54;
            if (na < .5f) r.duzy(s, tx, wy + 19, Styl.alfa(0xB0000000, we));
            r.duzy(s, tx, wy + 17, Styl.alfa(Styl.miks(0xFFFFF6DC, ciemny, na), Math.max(.02f, we)));
            if (!o.dopisek.isEmpty()) {
                int dx = tx + r.szer(s, Styl.DUZA) + 15;
                if (dx + r.szer(o.dopisek, Styl.MALA) < x + SZER - 66) { if (na < .5f) r.maly(o.dopisek, dx, wy + 22, Styl.alfa(0xB0000000, we)); r.maly(o.dopisek, dx, wy + 20, Styl.alfa(Styl.miks(Styl.POMOC, ciemny, na), Math.max(.02f, we))); }
            }
        }
        int a = x + 15;
        for (int i = 0; i < male.size(); i++) {
            String s = male.get(i).napis.get();
            boolean w = duze.size() + i == wybrana;
            cien(r, s, a, dolY, w ? Styl.akcent : Styl.POMOC);
            int sz = r.szer(s, Styl.MALA);
            if (w) r.prost(a, dolY + 18, sz, P, Styl.akcent);
            if (i == nowa) r.prost(a + sz + 3, dolY - 3, 6, 6, Styl.akcent);
            a += sz + 30;
        }
    }
    /** Mały napis z cieniem, czytelny także na jasnej tapecie. */
    static void cien(Rys r, String s, int x, int y, int k) { r.maly(s, x, y + 2, 0xB0000000); r.maly(s, x, y, k); }

    private int pod(Rys r, float mx, float my) {
        for (int i = 0; i < duze.size(); i++) { int g = y + gdzie(i); if (mx >= x && mx < x + SZER && my >= g - 3 && my < g + wiersz - 3) return i; }
        int a = x + 15;
        for (int i = 0; i < male.size(); i++) { int s = r.szer(male.get(i).napis.get(), Styl.MALA); if (mx > a - 12 && mx < a + s + 15 && my > dolY - 12 && my < dolY + 24) return duze.size() + i; a += s + 30; }
        return -1;
    }
    boolean klik(Rys r, float mx, float my) { int i = pod(r, mx, my); if (i < 0) return false; uruchom(i); return true; }
    private void uruchom(int i) {
        if (i < 0) return;
        Dzwieki.klik();
        (i < duze.size() ? duze.get(i) : male.get(i - duze.size())).co.run();
    }
    private void wybierz(int i) { wybrana = i; }
    boolean klawisz(KeyEvent e) {
        int n = ile();
        switch (e.key()) {
            case GLFW.GLFW_KEY_DOWN -> wybierz((wybrana + 1) % n);
            case GLFW.GLFW_KEY_TAB -> wybierz(e.hasShiftDown() ? (wybrana <= 0 ? n - 1 : wybrana - 1) : (wybrana + 1) % n);
            case GLFW.GLFW_KEY_UP -> wybierz(wybrana <= 0 ? n - 1 : wybrana - 1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> uruchom(wybrana);
            default -> { return false; }
        }
        return true;
    }
}
