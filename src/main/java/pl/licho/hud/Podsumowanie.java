package pl.licho.hud;

import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Modul;
import pl.licho.ust.Opcja;

/** Po walce: ile ciosów doszło, ile było krytyków i jak długie combo. */
public final class Podsumowanie extends Element {
    private static final String[] ETYK = {"Trafienia", "Krytyki", "Najdłuższe combo", "Oberwania", "Czas"};
    public static Opcja.Tak moby;
    private static long kiedy;
    private static String tytul = "Wygrana walka";
    private static String[] w1 = {"12 z 17", "5", "6", "4", "0:24"};
    private final Opcja.Liczba czas;

    Podsumowanie(Modul m) { super(m, 0, 1, 14, -30); czas = m.liczba("czas", "Jak długo widać", 3, 15, 1, 7, " s"); moby = m.tak("moby", "Także po walce z potworem", false); }

    public static void pokazWynik(boolean wygrana, String kto, int trafienia, int ciosy, int krytyki, int combo, int obrywy, long ms) {
        tytul = wygrana ? "Pokonano: " + kto : "Przegrana walka";
        w1 = new String[] {trafienia + " z " + Math.max(ciosy, trafienia), "" + krytyki, "" + combo, "" + obrywy, Hud.czas(ms / 1000)};
        kiedy = pl.licho.Zegar.ms();
    }
    /** Zaczęła się następna walka, więc stary wynik już nie przeszkadza. */
    public static void schowaj() { kiedy = 0; }
    @Override protected void odswiez() { }
    @Override protected boolean pokaz() { return pl.licho.Zegar.ms() - kiedy < czas.v * 1000; }
    @Override protected void rysuj(Rys r) {
        float t = (pl.licho.Zegar.ms() - kiedy) / 1000f, kon = (float) czas.v - t;
        boolean ust = kon < 0;
        w = Math.max(280, r.szer(tytul, Styl.DUZA) + 36); h = 46 + ETYK.length * 24 + 8;
        float o = ust ? 1 : (float) Math.ceil(Math.clamp(Math.min(t / .18f, kon / .18f), 0, 1) * 7) / 7;
        int hh = Math.round(h * o);
        r.prost(0, 0, w, hh, 0xE014110A); r.prost(0, 0, w, 3, kolEtykiety.kolor());
        if (hh > 32) r.srodek(tytul, Styl.DUZA, w / 2, 17, kolEtykiety.kolor());
        for (int i = 0; i < ETYK.length; i++) {
            int y = 48 + i * 24;
            if (y + 12 > hh) break;
            r.maly(ETYK[i], 18, y, Styl.SZARY); r.prawy(w1[i], Styl.MALA, w - 18, y, kolWartosci.kolor());
        }
        if (!ust) r.prost(0, hh, Math.round(w * Math.max(0, kon / (float) czas.v)), 3, kolEtykiety.kolor());
    }
}
