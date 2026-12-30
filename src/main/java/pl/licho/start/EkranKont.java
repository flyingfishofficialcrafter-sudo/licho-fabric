package pl.licho.start;

import java.net.URI;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.konto.Konta;
import pl.licho.konto.Konta.Konto;
import pl.licho.konto.Konta.Rodzaj;
import pl.licho.konto.Microsoft;
import pl.licho.ust.Moduly;

/** Konta: to z launchera, inne kupione i same nicki. Wpisujesz nick, Enter i grasz. */
public final class EkranKont extends Screen {
    private static final int SZER = 520, WIERSZ = 62;
    private final Screen wroc;
    private final Rys r = new Rys();
    private String nick = "", mowi = "";
    private boolean zle;
    private float mx, my, przew, cel, obrot = 20, obrotCel = 20;
    private boolean ciagnie;
    private Runnable[] akcje = new Runnable[0]; private int[][] pola = new int[0][]; private int ile;
    private Konto usuwane;

    public EkranKont(Screen wroc) { super(Component.literal(pl.licho.Jezyk.t("Konta"))); this.wroc = wroc; }
    @Override public void onClose() { Konta.przerwij(); minecraft.setScreen(wroc); }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }

    private void pole(int x, int y, int w, int h, Runnable co) {
        if (ile == akcje.length) { akcje = java.util.Arrays.copyOf(akcje, ile + 16); pola = java.util.Arrays.copyOf(pola, ile + 16); }
        akcje[ile] = co; pola[ile++] = new int[]{x, y, w, h};
    }
    private boolean nad(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void powiedz(String s, boolean blad) { mowi = s; zle = blad; }
    private void guzik(String t, int x, int y, int w, boolean zolty, Runnable co) {
        boolean n = nad(x, y, w, 46);
        if (zolty || n) r.zolta(x, y, w, 46, 3, 1); else r.ciemna(x, y, w, 46, 3);
        r.srodek(t, Styl.DUZA, x + w / 2, y + 16, zolty || n ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        pole(x, y, w, 46, () -> { Dzwieki.klik(); co.run(); });
    }
    private void wlacz(Konto k) {
        usuwane = null;
        if (k.rodzaj == Rodzaj.PREMIUM && k != Konta.obecne()) { powiedz("", false); Konta.odnow(new Microsoft(), k); return; }
        String s = Konta.wlacz(k); powiedz(s == null ? "Grasz jako " + k.nick : s, s != null);
    }
    private void grajNickiem() {
        String s = Konta.dodajNick(nick.trim());
        powiedz(s == null ? "Grasz jako " + nick.trim() : s, s != null);
        if (s == null) nick = "";
    }
    private void premium() {
        if (!Microsoft.gotowe()) { powiedz("Dodawanie kont ruszy, gdy Microsoft zatwierdzi Licho. Do tego czasu wybierz inne konto w launcherze Minecraft.", false); return; }
        powiedz("", false); Konta.zaloguj(new Microsoft());
    }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        Tlo.rysuj(g, false);
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1);
        float s = Styl.SKALE[sk], gs = minecraft.getWindow().getGuiScale();
        int uw = Math.round(W / s), uh = Math.round(H / s);
        mx = (float) (minecraft.mouseHandler.xpos() * W / minecraft.getWindow().getScreenWidth() / s);
        my = (float) (minecraft.mouseHandler.ypos() * H / minecraft.getWindow().getScreenHeight() / s);
        ile = 0;
        int x = Math.max(28, Math.round(uw * .06f)), w = Math.min(SZER, uw - 2 * x), h = Math.min(uh - 80, 720), y0 = (uh - h) / 2, xw = x + 26, ww = w - 52;
        r.start(g, sk, 0, 0);
        r.okno(x, y0, w, h, 3);
        r.obraz(Obrazki.STRZALKA_L, xw, y0 + 27, 3, nad(xw - 10, y0 + 14, 40, 44) ? Styl.akcent : Styl.SZARY); pole(xw - 10, y0 + 14, 40, 44, () -> { Dzwieki.klik(); onClose(); });
        r.duzy("Konta", xw + 32, y0 + 28, Styl.BIEL);

        // pole na nick
        int y = y0 + 72;
        r.prost(xw, y, ww, 52, Styl.CZERN2); r.ramka(xw, y, ww, 52, 2, nick.isEmpty() ? Styl.CZERN3 : Styl.akcent);
        r.duzy(nick.isEmpty() ? "Wpisz nick" : nick, xw + 18, y + 19, nick.isEmpty() ? Styl.CIEMNY : Styl.BIEL);
        if (pl.licho.Zegar.ms() / 500 % 2 == 0) r.prost(xw + 20 + (nick.isEmpty() ? -4 : r.szer(nick, Styl.DUZA)), y + 15, 2, 22, Styl.akcent);
        y += 60;
        guzik("Graj z tym nickiem", xw, y, ww, !nick.isEmpty(), this::grajNickiem);
        y += 58;
        for (String l : zawin("Z samym nickiem wejdziesz na serwery non-premium i do swoich światów.", ww)) { r.maly(l, xw, y, Styl.SZARY); y += 19; }
        y += 14;

        // lista
        List<Konto> l = List.copyOf(Konta.lista()); Konto ob = Konta.obecne();
        int dolL = y0 + h - 132, wid = Math.max(WIERSZ, dolL - y), cale = l.size() * WIERSZ;
        cel = Mth.clamp(cel, 0, Math.max(0, cale - wid)); przew += (cel - przew) * Math.min(1, 16f / Math.max(20, minecraft.getFps()));
        r.wytnij(x, y, w, wid);
        int yy = y - Math.round(przew);
        for (Konto k : l) {
            if (yy + WIERSZ > y && yy < y + wid) {
                boolean tu = k == ob, n = nad(xw, yy, ww, WIERSZ - 6) && my >= y && my < y + wid;
                r.prost(xw, yy, ww, WIERSZ - 6, tu || n ? Styl.CZERN3 : Styl.CZERN2); if (tu) r.prost(xw, yy, 4, WIERSZ - 6, Styl.akcent);
                r.duzy(k.nick, xw + 20, yy + 12, tu ? Styl.akcent : Styl.BIEL);
                r.maly(k == usuwane ? "Kliknij krzyżyk jeszcze raz, żeby usunąć" : k.rodzaj == Rodzaj.LAUNCHER ? "Konto z launchera" : k.rodzaj == Rodzaj.PREMIUM ? "Kupione konto" : "Sam nick", xw + 20, yy + 34, Styl.SZARY);
                int gora = Math.max(y, yy), dol = Math.min(y + wid, yy + WIERSZ - 6);
                pole(xw, gora, ww, dol - gora, () -> { Dzwieki.klik(); wlacz(k); });
                if (tu) r.oko(xw + ww - 104, yy + 17, 3, Rys.mrug(0), 0, Styl.akcent, Styl.CZERN);
                if (k != l.get(0)) {
                    boolean nk = nad(xw + ww - 46, gora, 46, dol - gora);
                    r.obraz(Obrazki.KRZYZYK, xw + ww - 28, yy + 21, 3, nk ? Styl.BIEL : Styl.CIEMNY);
                    pole(xw + ww - 46, gora, 46, dol - gora, () -> { Dzwieki.klik(); if (usuwane == k) { Konta.usun(k); usuwane = null; powiedz("Usunięte: " + k.nick, false); } else usuwane = k; });
                }
            }
            yy += WIERSZ;
        }
        r.koniecWycinania();
        if (cale > wid) { int dl = Math.max(30, wid * wid / cale); r.prost(x + w - 10, y + Math.round((wid - dl) * przew / (cale - wid)), 4, dl, Styl.akcent); }

        // dół: komunikat i konto Microsoft
        String m = !mowi.isEmpty() ? mowi : !Konta.stan.isEmpty() ? Konta.stan : !Konta.kupione() ? Konta.sprawdza() ? "Sprawdzam Twoje konto…" : Microsoft.gotowe() ? "Zaloguj się kontem z kupionym Minecraftem, a nicki się odblokują." : "Nicki odblokują się, gdy uruchomisz Licho z kupionego konta." : "";
        int my_ = y0 + h - 122; for (String t : zawin(m, ww)) { r.maly(t, xw, my_, zle ? 0xFFF0785A : Styl.akcent); my_ += 19; }
        if (Konta.loguje()) guzik("Przerwij logowanie", xw, y0 + h - 68, ww, false, () -> { Konta.przerwij(); Konta.stan = ""; });
        else guzik(Microsoft.gotowe() ? "Zaloguj przez Microsoft" : "Dodaj konto premium", xw, y0 + h - 68, ww, false, this::premium);
        if (Konta.strona != null) {
            int kw = 440, kx = Math.min(x + w + 40, uw - kw - 12), ky = uh / 2 - 105;
            r.okno(kx, ky, kw, 210, 3);
            r.srodek("Zaloguj się w przeglądarce", Styl.DUZA, kx + kw / 2, ky + 34, Styl.akcent);
            r.srodek("Otworzyła się strona Microsoftu.", Styl.MALA, kx + kw / 2, ky + 72, Styl.BIEL); r.srodek("Po zalogowaniu wróć tutaj. Licho nie widzi Twojego hasła.", Styl.MALA, kx + kw / 2, ky + 94, Styl.SZARY);
            guzik("Otwórz stronę jeszcze raz", kx + 24, ky + 138, kw - 48, true, Konta::otworz);
        } else if (uw > 1100) {
            r.koniec();
            obrot += (obrotCel - obrot) * Math.min(1, 12f / Math.max(12, minecraft.getFps()));
            float px = W * .70f, dol = H * .86f, wy = H * .54f; boolean tyl = Math.abs(Mth.wrapDegrees(obrot)) > 90;
            Postac.rysuj(g, px / gs, dol / gs, wy / gs, obrot, -5, (tyl ? -.5f : .6f) * Mth.clamp((mx * s - px) / (W * .4f), -1, 1), Mth.clamp((my * s - dol + wy * .85f) / (H * .5f), -.7f, .7f) * .5f, Moduly.BRON.wl);
            r.start(g, sk, 0, 0);
            int sr = Math.round(uw * .70f), dy = Math.round(uh * .86f) + 30;
            r.srodek(ob.nick, Styl.DUZA, sr + 2, dy + 2, 0xB0000000); r.srodek(ob.nick, Styl.DUZA, sr, dy, Styl.akcent);
        }
        r.koniec();
    }
    private List<String> zawin(String s, int w) { s = pl.licho.Jezyk.t(s);
        List<String> o = new java.util.ArrayList<>(); StringBuilder l = new StringBuilder();
        for (String a : s.split(" ")) { if (!l.isEmpty() && r.szer(l + " " + a, Styl.MALA) > w) { o.add(l.toString()); l.setLength(0); } if (!l.isEmpty()) l.append(' '); l.append(a); }
        if (!l.isEmpty()) o.add(l.toString());
        return o;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (e.button() != 0) return false;
        float s = Styl.SKALE[r.skala], gs = minecraft.getWindow().getGuiScale(), x = (float) e.x() * gs / s, y = (float) e.y() * gs / s;
        for (int i = ile - 1; i >= 0; i--) if (x >= pola[i][0] && x < pola[i][0] + pola[i][2] && y >= pola[i][1] && y < pola[i][1] + pola[i][3]) { akcje[i].run(); return true; }
        ciagnie = e.x() * gs > minecraft.getWindow().getWidth() * .45f;
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (ciagnie) { obrotCel += (float) dx * minecraft.getWindow().getGuiScale() * .6f; obrot = obrotCel; } return ciagnie; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { ciagnie = false; return true; }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { cel -= (float) sy * WIERSZ; return true; }
    @Override public boolean charTyped(CharacterEvent e) {
        int c = e.codepoint();
        if (nick.length() < 16 && c < 128 && (Character.isLetterOrDigit(c) || c == '_')) { nick += e.codepointAsString(); mowi = ""; return true; }
        if (Character.isLetter(c)) powiedz("W nicku mogą być tylko litery bez ogonków, cyfry i _.", true);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_BACKSPACE) { nick = e.hasControlDown() || nick.isEmpty() ? "" : nick.substring(0, nick.length() - 1); return true; }
        if (e.key() == GLFW.GLFW_KEY_V && e.hasControlDown()) { String s = minecraft.keyboardHandler.getClipboard().trim(); if (Konta.zlyNick(s) == null) nick = s; else powiedz("W schowku nie ma nicku.", true); return true; }
        if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER) { if (!nick.isEmpty()) { Dzwieki.klik(); grajNickiem(); } return true; }
        return super.keyPressed(e);
    }
}
