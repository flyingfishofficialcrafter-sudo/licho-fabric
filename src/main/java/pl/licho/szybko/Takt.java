package pl.licho.szybko;

import pl.licho.ust.Moduly;

/** Numer taktu gry. Rzeczy, które zmieniają się tylko razem z nim, liczą się raz na takt, a nie w każdej klatce. */
public final class Takt {
    public static int nr = 1;
    private static int obrazki;
    private Takt() { }
    public static boolean nowyDlaObrazkow() {
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_SPRZAT.v) return true;
        if (obrazki == nr) return false;
        obrazki = nr;
        return true;
    }
}
