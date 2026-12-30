package pl.licho.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import pl.licho.Dzwieki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.hud.Hud;
import pl.licho.hud.Wyspa;
import pl.licho.muzyka.Muzyka;
import pl.licho.muzyka.Utwor;

/** Okienko muzyki pod wyspą: okładka, przewijanie i trzy przyciski. Gra leci dalej w tle. */
public final class OknoMuzyki extends Screen {
    private static final int W = 470, H = 176, X = 172;
    private final Rys r = new Rys();
    private final long od = Zegar.ms();
    private final float[] skad = Wyspa.polozenie();
    private float px, py, s, mx, my;
    private boolean ciagnie;
    private float ciag;
    private long wcisnietyOd;
    private int wcisniety = -1;

    public OknoMuzyki() { super(Component.literal(pl.licho.Jezyk.t("Muzyka"))); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }

    private void miejsce(double x, double y) {
        var o = minecraft.getWindow(); int b = Hud.baza(); s = Styl.SKALE[b];
        px = Math.round((o.getWidth() - W * s) / 2); py = Math.round(10 * s); mx = (float) (x * o.getGuiScale() - px) / s; my = (float) (y * o.getGuiScale() - py) / s;
    }
    private static final int[] BX = {X + 62, X + 118, X + 174}, BW = {48, 48, 48};
    private int przycisk() { for (int i = 0; i < 3; i++) if (mx >= BX[i] && mx < BX[i] + BW[i] && my >= 128 && my < 160) return i; return -1; }
    private boolean pasek() { return mx >= X - 6 && mx <= W - 18 && my >= 88 && my < 108; }
    private float zPaska() { return Mth.clamp((mx - X) / (W - 22 - X), 0, 1); }
    private boolean otworz() { return mx >= 24 && mx < 244 && my >= 122 && my < 156; }

    @Override public void render(GuiGraphics g, int x, int y, float d) {
        miejsce(x + (minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth()) % 1, y);
        long t = Zegar.ms();
        float p = Mth.clamp((t - od) / 140f, 0, 1); p = 1 - (1 - p) * (1 - p) * (1 - p);
        int w = Math.round((skad[2] + (W - skad[2]) * p) / 2) * 2, h = Math.round(skad[3] + (H - skad[3]) * p);
        r.start(g, Hud.baza(), px + (W - w) / 2f * s, py);
        Wyspa.plakat(r, 0, 0, w, h);
        r.wytnij(3, 3, w - 6, h - 6); g.pose().translate(-(W - w) / 2, 0);
        Utwor u = Hud.MUZYKA.wl ? Muzyka.teraz() : null; float a = Mth.clamp((t - od - 60) / 110f, 0, 1);
        if (a > .02f) { if (u == null) pusto(a); else utwor(u, a, t); }
        r.koniecWycinania(); r.koniec();
    }
    private void utwor(Utwor u, float a, long t) {
        int gl = Styl.akcent, k = Wyspa.kolorMuzyki(gl), jasny = Styl.alfa(Styl.BIEL, a), szary = Styl.alfa(Styl.SZARY, a), szer = W - 22 - X;
        Wyspa.okladka(r, u, 18, 18, 140, a, k);
        Wyspa.przewijany(r, u.tytul(), Styl.DUZA, X, 24, szer - 36, jasny, t - od); Wyspa.slupki(r, W - 44, 20, 20, u.gra(), Styl.alfa(k, a), t);
        Wyspa.przewijany(r, u.wykonawca(), Styl.MALA, X, 48, szer, szary, t - od); Wyspa.przewijany(r, u.album(), Styl.MALA, X, 66, szer, Styl.alfa(Styl.CIEMNY, a), t - od);
        float post = ciagnie ? ciag : u.postep(); boolean nad = u.mozePrzewijac() && (ciagnie || pasek()); int gr = nad ? 8 : 6, y0 = 98 - gr / 2;
        r.prost(X, y0, szer, gr, Styl.alfa(0xFF3A301A, a)); r.prost(X, y0, Math.round(szer * post), gr, Styl.alfa(k, a));
        if (nad) r.prost(X + Math.round(szer * post) - 3, 90, 6, 16, jasny);
        r.maly(czas(u.dlugosc() > 0 ? (long) (post * u.dlugosc()) : u.pozycjaTeraz()), X, 112, szary); if (u.dlugosc() > 0) r.prawy(czas(u.dlugosc()), Styl.MALA, W - 22, 112, szary);
        boolean[] moze = {u.mozePoprzedni(), u.mozePauza(), u.mozeNastepny()}; int[][] zn = {Wyspa.WSTECZ, u.gra() ? Wyspa.PAUZA : Wyspa.GRAJ, Wyspa.DALEJ}; int[] zs = {18, u.gra() ? 12 : 14, 18}; int pod = przycisk();
        for (int i = 0; i < 3; i++) {
            boolean wc = wcisniety == i && t - wcisnietyOd < 130, zol = i == 1; int y = 128 + (wc ? 2 : 0);
            if (zol) r.zolta(BX[i], y, BW[i], 32, 2, a * (moze[i] ? pod == i ? 1 : .92f : .35f)); else if (a > .5f) r.tabliczka(BX[i], y, BW[i], 32, 2, pod == i && moze[i] ? 0xFF3A301A : 0xFF2A2418, pod == i && moze[i] ? 0xFF7D7250 : 0xFF49402B, 0xFF1A160D);
            r.obraz(zn[i], BX[i] + (BW[i] - zs[i]) / 2, y + 9, 2, Styl.alfa(zol ? Styl.CZERN : moze[i] ? Styl.BIEL : Styl.CIEMNY, a));
        }
    }
    private void pusto(float a) {
        boolean dziala = Hud.MUZYKA.wl && Muzyka.powod() == null; int jasny = Styl.alfa(Styl.BIEL, a), szary = Styl.alfa(Styl.SZARY, a);
        r.obraz(Wyspa.NUTA, W - 104, 48, 9, Styl.alfa(0xFF3A301A, a));
        r.duzy(!Hud.MUZYKA.wl ? "Muzyka jest wyłączona" : dziala ? "Nic teraz nie gra" : "Tu się nie da", 24, 32, jasny);
        r.maly(!Hud.MUZYKA.wl ? "Włącz ją w menu Licha, w dziale HUD." : dziala ? "Włącz piosenkę w Spotify," : "Ten system nie mówi programom,", 24, 62, szary);
        if (Hud.MUZYKA.wl) r.maly(dziala ? "a pojawi się tutaj." : "co gra w tle.", 24, 80, szary);
        if (dziala) { r.zolta(24, 122, 220, 34, 2, a * (otworz() ? 1 : .92f)); r.srodek("Otwórz Spotify", Styl.DUZA, 134, 131, Styl.alfa(Styl.CZERN, a)); }
    }
    private static String czas(long ms) { long s = ms / 1000; return s >= 3600 ? s / 3600 + ":" + dwa(s / 60 % 60) + ":" + dwa(s % 60) : s / 60 + ":" + dwa(s % 60); }
    private static String dwa(long x) { return x < 10 ? "0" + x : Long.toString(x); }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (e.button() != 0) return super.mouseClicked(e, dwa);
        miejsce(e.x(), e.y());
        Utwor u = Hud.MUZYKA.wl ? Muzyka.teraz() : null;
        if (mx < 0 || my < 0 || mx >= W || my >= H) { onClose(); return true; }
        if (u == null) { if (Hud.MUZYKA.wl && Muzyka.powod() == null && otworz()) { Dzwieki.powieka(true); Util.getPlatform().openUri("spotify:"); } return true; }
        if (u.mozePrzewijac() && u.dlugosc() > 0 && pasek()) { ciagnie = true; ciag = zPaska(); return true; }
        zrob(przycisk(), u); return true;
    }
    private void zrob(int co, Utwor u) {
        if (co < 0 || u == null || co == 0 && !u.mozePoprzedni() || co == 1 && !u.mozePauza() || co == 2 && !u.mozeNastepny()) return;
        wcisniety = co; wcisnietyOd = Zegar.ms(); Dzwieki.przelacznik(co != 1 || !u.gra());
        if (co == 0) Muzyka.poprzedni(); else if (co == 1) Muzyka.przelacz(); else Muzyka.nastepny();
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double x, double y) { if (!ciagnie) return super.mouseDragged(e, x, y); miejsce(e.x(), e.y()); ciag = zPaska(); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (!ciagnie) return super.mouseReleased(e);
        ciagnie = false; Utwor u = Muzyka.teraz(); if (u != null) Muzyka.przewin((long) (ciag * u.dlugosc())); return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); Utwor u = Hud.MUZYKA.wl ? Muzyka.teraz() : null;
        if (k == Hud.M_OKNO.v) { onClose(); return true; }
        if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE) { zrob(1, u); return true; }
        if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT) { zrob(0, u); return true; }
        if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) { zrob(2, u); return true; }
        return super.keyPressed(e);
    }
    @Override public void onClose() { Minecraft.getInstance().setScreen(null); }
}
