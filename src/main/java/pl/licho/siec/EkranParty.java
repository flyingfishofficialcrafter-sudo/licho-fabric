package pl.licho.siec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Jezyk;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.start.Tlo;
import pl.licho.ust.Konfig;
import pl.licho.ust.Moduly;

/** Party: zaproszenie, znajomi, wspólny serwer i ustawienia rozmowy. */
public final class EkranParty extends Screen {
    private final Screen wroc; private final Rys r = new Rys(); private String wpis = ""; private float mx, my; private long skopiowane;
    private final List<Runnable> akcje = new ArrayList<>(); private final List<int[]> pola = new ArrayList<>(); private List<String> mikrofony;

    public EkranParty(Screen wroc) { super(Component.literal(Jezyk.t("Party"))); this.wroc = wroc; }
    @Override public void onClose() { minecraft.setScreen(wroc); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }
    public void pokazRozmowe() { glos = true; }
    boolean pisze() { return kod && !Party.jest(); }

    private void pole(int x, int y, int w, int h, Runnable co) { akcje.add(co); pola.add(new int[]{x, y, w, h}); }
    private boolean nad(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void guzik(String t, int x, int y, int w, int h, boolean zolty, Runnable co) {
        boolean n = nad(x, y, w, h); if (zolty) r.zolta(x, y, w, h, 3, n ? 1 : .94f); else r.tabliczka(x, y, w, h, 3, n ? 0xFF3A301A : 0xFF2A2418, n ? 0xFF6A5C38 : 0xFF49402B, 0xFF1A160D);
        r.srodek(t, h > 40 ? Styl.DUZA : Styl.MALA, x + w / 2, y + h / 2 - 7, zolty ? Styl.naTle(Styl.akcent) : Styl.BIEL); pole(x, y, w, h, () -> { Dzwieki.klik(); co.run(); });
    }
    /** Miejsca na scenie, liczone od środka: Ty stoisz na środku, znajomi po bokach, a przy większym party reszta za wami. */
    private static final float[][] MIEJSCA = {{0, 1, 0}, {1, .93f, .018f}, {-1, .93f, .018f}, {2, .88f, .036f}, {-2, .88f, .036f}, {.5f, .74f, .13f}, {-.5f, .74f, .13f}, {1.5f, .7f, .135f}, {-1.5f, .7f, .135f}, {2.5f, .66f, .14f}};
    private int wysPan = 380; private boolean kod, glos; private float jedn; private final long od = pl.licho.Zegar.ms();

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        var o = minecraft.getWindow(); int W = o.getWidth(), H = o.getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1); float s = Styl.SKALE[sk]; int uw = Math.round(W / s), uh = Math.round(H / s); jedn = s / o.getGuiScale();
        if (minecraft.level == null) Tlo.rysuj(g, false); mx = (float) (minecraft.mouseHandler.xpos() * W / o.getScreenWidth() / s); my = (float) (minecraft.mouseHandler.ypos() * H / o.getScreenHeight() / s);
        akcje.clear(); pola.clear(); r.start(g, sk, 0, 0); if (minecraft.level != null) r.prost(0, 0, uw, uh, 0xC814110A); else r.prost(0, 0, uw, uh, 0x5014110A);
        r.pion(0, 0, uw, 150, 0xD014110A, 0x0014110A); r.pion(0, uh - 260, uw, 260, 0x0014110A, 0xF014110A);
        boolean jest = Party.jest(), pan = glos && jest; int pw = pan ? 350 : 0, sz = uw - pw;
        scena(g, sz, uh); gora(sz); dol(sz, uh); if (pan) { int py = 100; r.okno(uw - pw - 10, py, pw - 10, Math.min(uh - py - 20, wysPan), 3); wysPan = rozmowa(uw - pw + 14, py + 20, pw - 58) - py + 14; }
        if (kod && !jest) kodem(uw, uh); r.koniec();
    }
    private void scena(GuiGraphics g, int uw, int uh) {
        List<Party.Osoba> l = new ArrayList<>(Party.OSOBY.values()); int ile = l.size() + 1, miejsc = Math.max(uw < 760 ? 3 : 5, ile); float odst = Math.min(uw / (uw < 760 ? 3.3f : 5.5f), uh * .27f);
        for (int i = miejsc - 1; i >= 0; i--) {
            float[] m = MIEJSCA[i]; float wys = uh * .47f * m[1]; int cx = Math.round(uw / 2f + m[0] * odst), dol = Math.round(uh * (.755f - m[2])); boolean tyl = i > 4;
            int hw = Math.round(odst * .46f), hy = Math.round(dol - wys * 1.1f); boolean nad = !(kod && !Party.jest()) && nad(cx - hw, hy, 2 * hw, Math.round(wys * 1.1f) + 60);
            r.prost(cx - Math.round(wys * .2f), dol - 5, Math.round(wys * .4f), 10, 0x70000000); r.prost(cx - Math.round(wys * .15f), dol - 9, Math.round(wys * .3f), 18, 0x70000000);
            if (i >= ile) { wolne(cx, dol, wys, nad); pole(cx - hw, hy, 2 * hw, Math.round(wys * 1.1f), this::zapros); continue; }
            Party.Osoba q = i == 0 ? null : l.get(i - 1); boolean mowi = q == null ? Party.jest() && Glos.jaMowie() : Glos.mowi(q.nr);
            float t = q == null ? 1 : Math.clamp((pl.licho.Zegar.ms() - q.postac.od) / 380f, 0, 1), skok = (1 - t) * (1 - t) * uh * .22f;
            pl.licho.start.Postac.rysuj(g, q == null ? null : q.postac, cx * jedn, (dol - skok) * jedn, wys * jedn, -m[0] * 9, -4, Math.clamp((mx - cx) / (uw * .6f), -.55f, .55f), Math.clamp((my - dol + wys * .85f) / uh, -.35f, .35f), q == null && Moduly.BRON.wl, i == 0 ? 1.1f : .95f);
            if (nad || pokazNick(i, ile)) podpis(q, cx, dol, mowi, nad, tyl, hw);
        }
    }
    private boolean pokazNick(int i, int ile) { return i < 5 || ile > 5; }
    private void podpis(Party.Osoba q, int cx, int dol, boolean mowi, boolean nad, boolean tyl, int hw) {
        String n = q == null ? minecraft.getUser().getName() : q.nick.isEmpty() ? "…" : q.nick; int rodz = tyl ? Styl.MALA : Styl.DUZA, s = r.szer(n, rodz) + (Party.jest() ? 26 : 0), h = tyl ? 24 : 32, x = cx - s / 2, y = dol + (tyl ? 26 : 42); boolean szef = q == null ? Party.prowadze() : Party.szef(q);
        r.prost(x - 12, y - h + 4, s + 24, h, 0xD014110A); r.prost(x - 12, y + 4, s + 24, 3, szef ? Styl.akcent : 0xFF49402B); if (mowi) r.ramka(x - 14, y - h + 2, s + 28, h + 7, 2, Styl.akcent);
        if (Party.jest()) { boolean c = q == null && Glos.wyciszony(); for (int j = 0; j < 3; j++) { int e = mowi ? 5 + (int) (5 + 5 * Math.sin(pl.licho.Zegar.ms() / 70. + j * 2)) : 4; r.prost(x + j * 5, y - h / 2 + 10 - e, 3, e, c ? 0xFFF0785A : mowi ? Styl.akcent : Styl.CIEMNY); } x += 24; }
        r.tekst(n, rodz, x, y - h + (tyl ? 9 : 12), mowi ? Styl.akcent : Styl.BIEL); if (tyl && !nad) return;
        String st = q == null ? szef && Party.jest() ? "Prowadzisz party" : "To Ty" : q.serwer.isEmpty() ? szef ? "Prowadzi party" : "W menu" : q.serwer; st = skroc(st, 2 * hw); r.srodek(st, Styl.MALA, cx, dol + 54, q != null && !q.serwer.isEmpty() ? Styl.akcent : Styl.SZARY);
        if (q == null || !nad) return; int yy = dol + 74; boolean gra = !q.serwer.isEmpty() && !q.serwer.equals(Party.moj()); int sz = gra ? 182 : 104, xx = cx - sz / 2;
        guzik("−", xx, yy, 28, 28, false, () -> q.glosnosc = Math.max(0, q.glosnosc - .25f)); r.srodek(Math.round(q.glosnosc * 100) + "%", Styl.MALA, xx + 52, yy + 8, Styl.BIEL); guzik("+", xx + 76, yy, 28, 28, false, () -> q.glosnosc = Math.min(2, q.glosnosc + .25f)); if (gra) guzik("Wejdź", xx + 112, yy, 70, 28, true, () -> Party.za(q));
    }
    /** Puste miejsce: cień postaci z plusem. */
    private void wolne(int cx, int dol, float wys, boolean nad) {
        int u = Math.round(wys / 33), k = nad ? 0xB049402B : 0x8014110A, g = dol - 32 * u, z = nad ? Styl.akcent : 0xFFC2B896; r.prost(cx - 4 * u, g, 8 * u, 8 * u, k); r.prost(cx - 8 * u, g + 8 * u, 16 * u, 12 * u, k); r.prost(cx - 4 * u, g + 20 * u, 8 * u, 12 * u, k);
        int y = g + 14 * u, a = Math.max(3, u / 2 * 2), b = 3 * u; r.prost(cx - a / 2, y - b, a, 2 * b, z); r.prost(cx - b, y - a / 2, b - a / 2, a, z); r.prost(cx + a / 2, y - a / 2, b - a / 2, a, z); if (nad) r.srodek("Zaproś", Styl.MALA, cx, dol + 18, Styl.akcent);
    }
    private void zapros() { Dzwieki.klik(); if (Party.jest()) skopiuj(); else if (!Party.chce()) { Party.zaloz(); skopiuj(); } }
    private void skopiuj() { minecraft.keyboardHandler.setClipboard(ladny(Party.kod)); skopiowane = System.currentTimeMillis(); }

    private void gora(int uw) {
        r.obraz(Obrazki.STRZALKA_L, 34, 39, 3, nad(22, 24, 44, 46) ? Styl.akcent : Styl.BIEL); pole(22, 24, 44, 46, () -> { Dzwieki.klik(); onClose(); }); r.duzy("Party", 70, 40, Styl.BIEL);
        if (!Party.jest()) return; int w = 330, x = Math.max(170, (uw - w) / 2); boolean s = System.currentTimeMillis() - skopiowane < 1500; r.prost(x, 22, w, 56, 0xE014110A); r.prost(x, 78, w, 3, Styl.akcent);
        r.maly("Kod zaproszenia", x + 16, 30, Styl.SZARY); r.duzy(ladny(Party.kod), x + 16, 50, Styl.akcent); guzik(s ? "Skopiowany" : "Skopiuj", x + w - 116, 31, 106, 38, true, this::skopiuj);
    }
    private void dol(int uw, int uh) {
        int c = uw / 2, y = uh - 78; String t = Party.stan; int kt = Styl.akcent;
        if (!Party.jest()) {
            guzik(Party.chce() ? "Łączę…" : "Stwórz party", c - 266, y, 300, 54, true, this::zapros); guzik("Mam kod", c + 46, y, 220, 54, false, () -> { kod = true; Party.stan = ""; String s = czysty(minecraft.keyboardHandler.getClipboard()); wpis = s.replace("-", "").length() == 13 ? s : ""; });
            if (t.isEmpty()) { t = "Stwórz party, wyślij kod i grajcie razem. Mieści się 10 osób."; kt = Styl.SZARY; }
        } else {
            boolean gra = minecraft.level != null, zap = !Party.zaproszenie.isEmpty(); int x = c - 300;
            if (zap) { guzik("Dołącz", x, y, 250, 54, true, Party::idz); t = Party.odKogo + Jezyk.t(" zaprasza na wspólny serwer") + ": " + Party.zaproszenie; }
            else if (gra) guzik("Zaproś na mój serwer", x, y, 250, 54, true, Party::zabierz); else guzik("Graj", x, y, 250, 54, true, () -> minecraft.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(this)));
            guzik("Rozmowa", x + 260, y, 160, 54, glos, () -> glos = !glos); guzik("Wyjdź z party", x + 430, y, 170, 54, false, Party::wyjdz);
            if (t.isEmpty()) { t = !Glos.problem.isEmpty() ? Glos.problem : skopiowane > 0 && System.currentTimeMillis() - skopiowane < 5000 ? "Kod skopiowany. Wyślij go znajomym." : Moduly.PARTY_GLOS.v && Moduly.PARTY_TRYB.v == 0 ? Jezyk.t("Trzymaj i mów") + ": " + pl.licho.gui.Menu.klawisz(Moduly.PARTY_MOW.v) : ""; kt = !Glos.problem.isEmpty() ? 0xFFF0785A : Styl.SZARY; }
        }
        if (!t.isEmpty()) r.srodek(t, Styl.MALA, c, y - 24, kt);
    }
    private static String czysty(String s) { String c = s.length() > 60 ? "" : s.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z2-9-]", ""); return c.substring(0, Math.min(14, c.length())); }
    private void kodem(int uw, int uh) {
        akcje.clear(); pola.clear(); pole(0, 0, uw, uh, () -> kod = false); r.prost(0, 0, uw, uh, 0x9014110A); int w = 460, h = 236, x = (uw - w) / 2, y = (uh - h) / 2; r.okno(x, y, w, h, 3); pole(x, y, w, h, () -> { });
        r.duzy("Wpisz kod od znajomego", x + 26, y + 24, Styl.BIEL); r.prost(x + 26, y + 62, w - 52, 52, Styl.CZERN2); r.ramka(x + 26, y + 62, w - 52, 52, 2, wpis.isEmpty() ? Styl.CZERN3 : Styl.akcent); r.duzy(wpis.isEmpty() ? "Wklej albo wpisz kod" : wpis, x + 44, y + 81, wpis.isEmpty() ? Styl.CIEMNY : Styl.BIEL);
        if (pl.licho.Zegar.ms() / 500 % 2 == 0) r.prost(x + 46 + (wpis.isEmpty() ? -4 : r.szer(wpis, Styl.DUZA)), y + 77, 2, 22, Styl.akcent);
        guzik("Dołącz", x + 26, y + 128, w - 52, 48, !wpis.isEmpty(), () -> Party.dolacz(wpis)); if (!Party.stan.isEmpty()) r.maly(skroc(Party.stan, w - 52), x + 26, y + 194, Styl.akcent);
    }
    private static String ladny(String k) { return k.length() == 13 ? k.substring(0, 5) + "-" + k.substring(5) : k; }
    private int rozmowa(int b, int yb, int bw) {
        r.duzy("Rozmowa", b, yb + 8, Styl.BIEL); guzik(Moduly.PARTY_GLOS.v ? "Włączona" : "Wyłączona", b + bw - 110, yb, 110, 36, Moduly.PARTY_GLOS.v, () -> { Moduly.PARTY_GLOS.v = !Moduly.PARTY_GLOS.v; Konfig.zmieniono(); }); yb += 52;
        if (!Moduly.PARTY_GLOS.v) return yb;
        guzik("Trzymam " + pl.licho.gui.Menu.klawisz(Moduly.PARTY_MOW.v), b, yb, bw / 2 - 3, 38, Moduly.PARTY_TRYB.v == 0, () -> { Moduly.PARTY_TRYB.v = 0; Konfig.zmieniono(); }); guzik("Gdy mówię", b + bw / 2 + 3, yb, bw / 2 - 3, 38, Moduly.PARTY_TRYB.v == 1, () -> { Moduly.PARTY_TRYB.v = 1; Konfig.zmieniono(); }); yb += 56;
        r.maly("Twój mikrofon", b, yb, Styl.SZARY); int pw = Math.round(bw * (float) Math.min(1, Math.sqrt(Glos.poziom * 3))); r.prost(b, yb + 22, bw, 12, Styl.CZERN3); r.prost(b, yb + 22, pw, 12, Glos.jaMowie() ? Styl.akcent : Styl.CIEMNY); if (Moduly.PARTY_TRYB.v == 1) r.prost(b + Math.round(bw * (float) Math.sqrt(Moduly.PARTY_PROG.f() / 1000 * 3)), yb + 18, 3, 20, Styl.BIEL); yb += 46;
        guzik(Glos.wyciszony() ? "Mikrofon wyciszony" : "Wycisz mikrofon", b, yb, bw, 36, Glos.wyciszony(), Glos::wycisz); yb += 48;
        if (mikrofony == null) mikrofony = Glos.mikrofony(); String m = Moduly.PARTY_MIK.v; guzik(skroc(m.isEmpty() ? "Mikrofon: domyślny" : m, bw - 20), b, yb, bw, 36, false, () -> { int i = mikrofony.indexOf(m) + 1; Moduly.PARTY_MIK.v = i >= mikrofony.size() ? "" : mikrofony.get(i); Konfig.zmieniono(); }); yb += 52;
        yb = suwak("Głośność mikrofonu", Moduly.PARTY_CZUL, b, yb, bw); yb = suwak("Głośność rozmowy", Moduly.PARTY_GLOSNOSC, b, yb, bw);
        String t = Glos.problem; if (!t.isEmpty()) for (String l : zawin(t, bw)) { r.maly(l, b, yb, Glos.problem.isEmpty() ? Styl.akcent : 0xFFF0785A); yb += 18; } return yb;
    }
    private int suwak(String n, pl.licho.ust.Opcja.Liczba v, int x, int y, int w) {
        r.maly(n, x, y, Styl.SZARY); r.prawy(Math.round(v.v) + "%", Styl.MALA, x + w, y, Styl.BIEL); float u = (float) ((v.v - v.min) / (v.max - v.min)); r.prost(x, y + 24, w, 8, Styl.CZERN3); r.prost(x, y + 24, Math.round(w * u), 8, Styl.akcent); r.prost(x + Math.round(w * u) - 3, y + 19, 6, 18, Styl.BIEL);
        pole(x - 6, y + 14, w + 12, 28, () -> suwaki.put(v, new int[]{x, w})); return y + 52;
    }
    private final Map<pl.licho.ust.Opcja.Liczba, int[]> suwaki = new HashMap<>();
    private void przesun() { suwaki.forEach((v, p) -> { double u = Math.clamp((mx - p[0]) / p[1], 0, 1); v.v = Math.round((v.min + u * (v.max - v.min)) / v.krok) * v.krok; }); }
    private String skroc(String s, int w) { if (r.szer(s, Styl.MALA) <= w) return s; int i = s.length(); while (i > 1 && r.szer(s.substring(0, i) + "…", Styl.MALA) > w) i--; return s.substring(0, i) + "…"; }
    private List<String> zawin(String s, int w) { List<String> l = new ArrayList<>(); StringBuilder b = new StringBuilder(); for (String q : Jezyk.t(s).split(" ")) { if (b.length() > 0 && r.szer(b + " " + q, Styl.MALA) > w) { l.add(b.toString()); b.setLength(0); } if (b.length() > 0) b.append(' '); b.append(q); } l.add(b.toString()); return l; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) { for (int i = pola.size() - 1; i >= 0; i--) { int[] p = pola.get(i); if (nad(p[0], p[1], p[2], p[3])) { akcje.get(i).run(); przesun(); return true; } } return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double x, double y) { przesun(); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { if (!suwaki.isEmpty()) { suwaki.clear(); Konfig.zmieniono(); } return true; }
    @Override public boolean charTyped(CharacterEvent e) { if (Party.jest()) return false; String s = e.codepointAsString().toUpperCase(java.util.Locale.ROOT); kod = true; if (wpis.length() < 14 && s.matches("[A-Z2-9-]")) wpis += s; return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (!Party.jest()) {
            if (e.isPaste()) { String s = minecraft.keyboardHandler.getClipboard().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z2-9-]", ""); wpis = s.substring(0, Math.min(14, s.length())); kod = true; return true; } if (kod && e.key() == GLFW.GLFW_KEY_ESCAPE) { kod = false; return true; }
            if (e.key() == GLFW.GLFW_KEY_BACKSPACE) { if (!wpis.isEmpty()) wpis = wpis.substring(0, wpis.length() - 1); return true; } if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER) { if (!wpis.isEmpty()) Party.dolacz(wpis); return true; }
        } else if (e.key() == Moduly.PARTY_OKNO.v) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
