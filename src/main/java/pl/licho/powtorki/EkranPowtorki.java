package pl.licho.powtorki;

import java.io.File;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Jezyk;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.hud.Wyspa;

/** Pasek montażowy: oś czasu, prędkość, kamery, ujęcia i nagrywanie filmu. */
final class EkranPowtorki extends Screen {
    private static final float[] TEMPO = {.1f, .25f, .5f, 1, 2, 4};
    private static final String[] TEMPO_N = {"0,1×", "0,25×", "0,5×", "1×", "2×", "4×"}, KAMERY = {"Z oczu", "Zza pleców", "Wolna", "Po ujęciach"};
    private static final int[][] JAKOSC = {{1920, 1080}, {2560, 1440}, {3840, 2160}}; private static final int[] FPS = {30, 60, 120};
    private static final int WYS = 126;
    private final Powtorka p; private final Rys r = new Rys();
    private Runnable[] akcje = new Runnable[32]; private int[][] pola = new int[32][]; private int ile;
    private float mx, my; private int uw, uh; private int ciagnie; private boolean obraca, schowany, okno, pion, rozmycie; private int jakosc, klatek = 1;
    private double od = -1, doo = -1; private String mowi = ""; private long mowiOd; private File gotowy;

    EkranPowtorki(Powtorka p) { super(Component.literal(Jezyk.t("Powtórka"))); this.p = p; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }
    @Override public void onClose() { if (okno) okno = false; else Powtorka.koniec(); }

    void powiedz(String s) { mowi = s; mowiOd = System.currentTimeMillis(); }
    void poFilmie(String blad, File f) { gotowy = f; okno = false; powiedz(f != null ? "Film jest gotowy." : blad); if (f != null) mowiOd += 20_000; Dzwieki.klik(); }

    private void pole(int x, int y, int w, int h, Runnable co) { if (ile == akcje.length) { akcje = Arrays.copyOf(akcje, ile * 2); pola = Arrays.copyOf(pola, ile * 2); } akcje[ile] = co; pola[ile++] = new int[]{x, y, w, h}; }
    private boolean nad(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private int guzik(String t, int x, int y, boolean wl, Runnable co) { int w = Math.max(44, r.szer(t, Styl.MALA) + 24); guzik(t, x, y, w, wl, co); return x + w + 6; }
    private void guzik(String t, int x, int y, int w, boolean wl, Runnable co) {
        boolean n = nad(x, y, w, 34); if (wl) r.zolta(x, y, w, 34, 2, 1); else r.tabliczka(x, y, w, 34, 2, n ? 0xFF3A301A : 0xFF2A2418, n ? 0xFF6A5C38 : 0xFF49402B, 0xFF1A160D);
        r.srodek(t, Styl.MALA, x + w / 2, y + 10, wl ? Styl.naTle(Styl.akcent) : Styl.BIEL); pole(x, y, w, 34, () -> { Dzwieki.klik(); co.run(); });
    }
    private int znak(int[] z, int sz, int x, int y, boolean wl, Runnable co) {
        boolean n = nad(x, y, 44, 34); if (wl) r.zolta(x, y, 44, 34, 2, 1); else r.tabliczka(x, y, 44, 34, 2, n ? 0xFF3A301A : 0xFF2A2418, n ? 0xFF6A5C38 : 0xFF49402B, 0xFF1A160D);
        r.obraz(z, x + (44 - sz) / 2, y + 10, 2, wl ? Styl.naTle(Styl.akcent) : Styl.BIEL); pole(x, y, 44, 34, () -> { Dzwieki.klik(); co.run(); }); return x + 50;
    }
    static String czas(double ms) { long s = Math.max(0, (long) ms / 1000); return s >= 3600 ? s / 3600 + ":" + dwa(s / 60 % 60) + ":" + dwa(s % 60) : s / 60 + ":" + dwa(s % 60); }
    private static String dwa(long x) { return x < 10 ? "0" + x : Long.toString(x); }
    private int osX() { return 28; } private int osW() { return uw - 56; } private int osY() { return uh - WYS + 20; }
    private double zOsi() { return p.opis.poczatek + Mth.clamp((mx - osX()) / osW(), 0, 1) * (p.opis.dlugosc - p.opis.poczatek); }
    private int naOsi(double t) { return osX() + (int) Math.round(osW() * Mth.clamp((t - p.opis.poczatek) / Math.max(1, p.opis.dlugosc - p.opis.poczatek), 0, 1)); }

    private void miejsce() {
        var o = minecraft.getWindow(); int W = o.getWidth(), H = o.getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1); float s = Styl.SKALE[sk];
        uw = Math.round(W / s); uh = Math.round(H / s); mx = (float) (minecraft.mouseHandler.xpos() * W / o.getScreenWidth() / s); my = (float) (minecraft.mouseHandler.ypos() * H / o.getScreenHeight() / s);
    }
    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        if (p.film != null) return;
        miejsce(); ile = 0; r.start(g, Styl.skala(Math.min(minecraft.getWindow().getHeight(), minecraft.getWindow().getWidth() * 3 / 4), 1), 0, 0);
        if (p.skok >= 0) { p.pokazany = true; napis("Przewijam…", uh / 2 - 20); }
        if (okno && pion) { int w = Math.round(uh * 9f / 16), x = (uw - w) / 2; r.prost(0, 0, x, uh, 0xB014110A); r.prost(x + w, 0, uw - x - w, uh, 0xB014110A); }
        if (schowany && !okno) { r.koniec(); return; }
        int y = uh - WYS; r.pion(0, y - 40, uw, 40, 0, 0xB014110A); r.prost(0, y, uw, WYS, 0xF014110A); r.prost(0, y, uw, 2, 0xFF3A301A);
        os(); guziki(y + 48);
        r.maly(p.kamera.tryb == Kamera.WOLNA ? "W A S D lata, Q i E w dół i w górę, Shift szybciej. Ciągnij myszą, żeby się obrócić. Kółko zmienia prędkość, Z i X przybliżają." : p.kamera.tryb == Kamera.ZA ? "Ciągnij myszą, żeby obrócić kamerę. Kółko zmienia odległość, Z i X przybliżają." : p.kamera.tryb == Kamera.SCIEZKA && p.opis.ujecia.size() < 2 ? "Dodaj co najmniej dwa ujęcia w wolnej kamerze, a kamera sama przeleci między nimi." : "Spacja zatrzymuje, strzałki przewijają, H chowa ten pasek, M zaznacza moment.", 28, y + 98, Styl.SZARY);
        if (okno) film();
        if (!mowi.isEmpty() && System.currentTimeMillis() - mowiOd < 6000) { int s = napis(mowi, 40); if (gotowy != null) guzik("Pokaż plik", (uw - 150) / 2, 84, 150, true, () -> { net.minecraft.util.Util.getPlatform().openFile(gotowy.getParentFile()); mowi = ""; gotowy = null; }); }
        r.koniec();
    }
    private int napis(String t, int y) { int s = r.szer(t, Styl.DUZA) + 48; r.okno((uw - s) / 2, y, s, 40, 3); r.srodek(t, Styl.DUZA, uw / 2, y + 12, Styl.akcent); return s; }
    private void os() {
        int x = osX(), w = osW(), y = osY(); boolean n = nad(x - 8, y - 12, w + 16, 32) || ciagnie > 0; int t = naOsi(ciagnie == 1 ? zOsi() : p.widac());
        r.prost(x, y, w, 10, 0xFF3A301A);
        if (okno) { r.prost(naOsi(od), y, naOsi(doo) - naOsi(od), 10, 0xFF7D7250); }
        r.prost(x, y, t - x, 10, Styl.akcent);
        for (Opis.Znacznik z : p.opis.znaczniki) { int a = naOsi(z.t), k = z.co.equals("smierc") ? 0xFFF0785A : z.co.equals("zabojstwo") ? 0xFFFFFFFF : 0xFF8FC7FF; r.prost(a - 1, y - 6, 3, 6, k); }
        for (Opis.Ujecie u : p.opis.ujecia) { int a = naOsi(u.t); boolean tu = nad(a - 6, y + 10, 12, 14); r.prost(a - 4, y + 12, 8, 8, tu ? Styl.BIEL : 0xFF7BD88F); }
        if (okno) for (int i = 0; i < 2; i++) { int a = naOsi(i == 0 ? od : doo); r.prost(a - 3, y - 8, 6, 26, Styl.BIEL); }
        r.prost(t - 3, y - 5, 6, 20, Styl.BIEL);
        if (n) { String c = czas(zOsi() - p.opis.poczatek); int s = r.szer(c, Styl.MALA) + 16, a = Mth.clamp((int) mx - s / 2, 4, uw - s - 4); r.prost(a, y - 38, s, 24, Styl.CZERN); r.maly(c, a + 8, y - 33, Styl.BIEL); }
    }
    private void guziki(int y) {
        int x = 28; Kamera k = p.kamera;
        x = znak(p.stoi ? Wyspa.GRAJ : Wyspa.PAUZA, p.stoi ? 14 : 12, x, y, true, this::graj);
        String c = czas(p.widac() - p.opis.poczatek) + " / " + czas(p.opis.dlugosc - p.opis.poczatek); r.maly(c, x + 6, y + 10, Styl.BIEL); x += Math.max(110, r.szer(c, Styl.MALA) + 24);
        for (int i = 0; i < TEMPO.length; i++) { float v = TEMPO[i]; x = guzik(TEMPO_N[i], x, y, p.predkosc == v, () -> p.predkosc = v) - 2; }
        x += 14;
        for (int i = 0; i < 4; i++) { int t = i; x = guzik(KAMERY[i], x, y, k.tryb == t, () -> k.zmien(t)) - 2; }
        x += 14; x = guzik("Inny gracz", x, y, false, () -> { k.nastepny(); powiedz(k.cel() == null ? "" : k.cel().getName().getString()); });
        x = guzik("Dodaj ujęcie", x, y, false, this::ujecie);
        if (k.tryb == Kamera.OCZY && k.wlasny()) x = guzik("Paski gry", x, y, p.hud, () -> p.hud = !p.hud);
        int w1 = 104, w2 = 84; int xx = uw - 28 - w2; guzik("Wyjdź", xx, y, w2, false, Powtorka::koniec); if (xx - w1 - 6 > x) guzik("Zrób film", xx - w1 - 6, y, w1, true, this::otworzFilm); else guzik("Zrób film", xx - w1 - 6, y - 100, w1, true, this::otworzFilm);
    }
    private void graj() { if (p.stoi && p.t >= p.opis.dlugosc) p.skok = p.opis.poczatek; p.stoi = !p.stoi; }
    private void ujecie() { p.kamera.dodaj(); powiedz("Ujęcie dodane w " + czas(p.widac() - p.opis.poczatek)); }
    private void otworzFilm() { if (okno) { okno = false; return; } if (od < 0) { od = p.opis.poczatek; doo = p.opis.dlugosc; } p.stoi = true; okno = true; Film.ffmpeg(); }

    private void film() {
        int w = 560, h = 324, x = uw - w - 28, y = uh - WYS - h - 20; r.okno(x, y, w, h, 3); pole(x, y, w, h, () -> { });
        int a = x + 26, b = x + 170; r.duzy("Zrób film", a, y + 22, Styl.BIEL);
        r.maly("Kształt", a, y + 66, Styl.SZARY); int q = guzik("Na YouTube 16:9", b, y + 56, !pion, () -> pion = false); guzik("Na TikToka 9:16", q, y + 56, pion, () -> pion = true);
        r.maly("Jakość", a, y + 106, Styl.SZARY); q = b; String[] j = {"1080p", "1440p", "4K"}; for (int i = 0; i < 3; i++) { int v = i; q = guzik(j[i], q, y + 96, jakosc == v, () -> jakosc = v); }
        r.maly("Klatki", a, y + 146, Styl.SZARY); q = b; for (int i = 0; i < 3; i++) { int v = i; q = guzik(FPS[i] + " FPS", q, y + 136, klatek == v, () -> klatek = v); }
        r.maly("Rozmycie ruchu", a, y + 186, Styl.SZARY); if (Film.ffmpeg != null) guzik(rozmycie ? "Tak" : "Nie", b, y + 176, 60, rozmycie, () -> rozmycie = !rozmycie); else r.maly("Potrzebuje programu ffmpeg", b, y + 186, Styl.CIEMNY);
        r.maly("Od " + czas(od - p.opis.poczatek) + " do " + czas(doo - p.opis.poczatek) + ". Przesuń białe kreski na osi czasu.", a, y + 222, Styl.BIEL);
        r.maly(Film.ffmpeg != null ? "Wyjdzie plik mp4 bez dźwięku. Zapisze się w folderze filmy." : "Wyjdzie plik avi bez dźwięku. Z programem ffmpeg będzie mniejszy mp4.", a, y + 242, Styl.SZARY);
        guzik("Zapisz film", a, y + 270, w - 52, true, this::zapiszFilm);
    }
    private void zapiszFilm() { int[] v = JAKOSC[jakosc]; okno = false; mowi = ""; gotowy = null; p.film = new Film(p, pion ? v[1] : v[0], pion ? v[0] : v[1], FPS[klatek], rozmycie, od, doo); }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (p.film != null) return true; miejsce();
        if (schowany && !okno) { obraca = true; return true; }
        int x = osX(), y = osY();
        if (e.button() == 1) for (Opis.Ujecie u : p.opis.ujecia) if (nad(naOsi(u.t) - 7, y + 8, 14, 18)) { p.opis.ujecia.remove(u); p.opis.zapisz(); powiedz("Ujęcie usunięte"); Dzwieki.klik(); return true; }
        if (okno && nad(naOsi(od) - 8, y - 12, 16, 34)) { ciagnie = 2; return true; } if (okno && nad(naOsi(doo) - 8, y - 12, 16, 34)) { ciagnie = 3; return true; }
        if (nad(x - 8, y - 12, osW() + 16, 34)) { ciagnie = 1; return true; }
        for (int i = ile - 1; i >= 0; i--) if (nad(pola[i][0], pola[i][1], pola[i][2], pola[i][3])) { akcje[i].run(); return true; }
        if (my < uh - WYS) obraca = true; return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        miejsce(); double g = minecraft.getWindow().getGuiScale();
        if (ciagnie == 2) od = Mth.clamp(zOsi(), p.opis.poczatek, doo - 500); else if (ciagnie == 3) doo = Mth.clamp(zOsi(), od + 500, p.opis.dlugosc); else if (obraca) p.kamera.obrot(dx * g, dy * g);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { miejsce(); if (ciagnie == 1) p.skok = zOsi(); ciagnie = 0; obraca = false; return true; }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { p.kamera.kolko(b); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); if (p.film != null) { if (k == GLFW.GLFW_KEY_ESCAPE) p.film.przerwij(); return true; }
        switch (k) {
            case GLFW.GLFW_KEY_ESCAPE -> { if (schowany) schowany = false; else onClose(); }
            case GLFW.GLFW_KEY_SPACE -> graj();
            case GLFW.GLFW_KEY_LEFT -> p.skok = Math.max(p.opis.poczatek, p.t - (e.hasShiftDown() ? 1000 : 5000));
            case GLFW.GLFW_KEY_RIGHT -> p.skok = Math.min(p.opis.dlugosc, p.t + (e.hasShiftDown() ? 1000 : 5000));
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4 -> p.kamera.zmien(k - GLFW.GLFW_KEY_1);
            case GLFW.GLFW_KEY_H -> { schowany = !schowany; if (schowany) okno = false; }
            case GLFW.GLFW_KEY_K -> ujecie();
            case GLFW.GLFW_KEY_F -> otworzFilm();
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> { if (okno) zapiszFilm(); }
            case GLFW.GLFW_KEY_N -> p.kamera.nastepny();
            case GLFW.GLFW_KEY_M -> { Opis.Znacznik z = new Opis.Znacznik(); z.t = (int) p.widac(); p.opis.znaczniki.add(z); p.opis.zapisz(); powiedz("Moment zaznaczony"); }
            default -> { }
        }
        return true;
    }
}
