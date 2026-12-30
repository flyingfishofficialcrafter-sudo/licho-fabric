package pl.licho.muzyka;

import java.util.Locale;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Co gra na komputerze (Spotify, przeglądarka, inne odtwarzacze) i sterowanie tym. Pyta sam Windows, bez konta i bez internetu.
 * Wszystko robi jeden wątek w tle; metody można wołać z gry, żadna nie czeka. Poza Windows i po błędzie {@link #teraz} zostaje null.
 */
public final class Muzyka {
    /** Tylko Spotify. Po wyłączeniu: Spotify, gdy gra, a inaczej to, co Windows uważa za bieżące. */
    public static volatile boolean tylkoSpotify = true;
    /** Do testów: wyłącznie program o tym identyfikatorze. */
    static volatile String tylkoProgram;
    static volatile int okres = 1000;
    /** Do testów w grze: udawany utwór. Wtedy żadne polecenie nie idzie do prawdziwego programu. */
    public static volatile Utwor podstawiony;
    private static final int SZYBKI = 150, SZYBKO_PRZEZ = 2500;
    private static final Object BRAMA = new Object();
    private static final LinkedBlockingQueue<long[]> KOLEJKA = new LinkedBlockingQueue<>(8);
    private static volatile Thread watek;
    private static volatile Utwor teraz;
    private static volatile String powod;
    private Muzyka() { }

    public static synchronized void wlacz() {
        if (watek != null || powod != null || podstawiony != null || Boolean.getBoolean("licho.bezMuzyki")) return;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) { powod = "nie Windows"; return; }
        KOLEJKA.clear();
        Thread t = new Thread(Muzyka::praca, "Licho: muzyka");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        watek = t;
        t.start();
    }
    public static synchronized void wylacz() {
        Thread t = watek;
        watek = null;
        teraz = null;
        if (t != null) t.interrupt();
    }
    /** Ostatni odczyt albo null, gdy nic nie gra. */
    public static Utwor teraz() { Utwor p = podstawiony; return p != null ? p : teraz; }
    /** Dlaczego muzyka nie działa na tym komputerze; null, gdy wszystko w porządku. */
    public static String powod() { return powod; }

    /** Pauza albo dalej. */
    public static void przelacz() { polecenie(Sesje.PRZELACZ, 0); }
    public static void nastepny() { polecenie(Sesje.NASTEPNY, 0); }
    public static void poprzedni() { polecenie(Sesje.POPRZEDNI, 0); }
    public static void przewin(long ms) { polecenie(Sesje.PRZEWIN, ms); }
    private static void polecenie(int co, long ms) { if (watek != null && podstawiony == null) KOLEJKA.offer(new long[]{co, ms}); }

    private static synchronized void podaj(Utwor u) { if (watek == Thread.currentThread()) teraz = u; }
    private static synchronized void koniec(Throwable t) {
        if (watek != Thread.currentThread()) return;
        watek = null;
        teraz = null;
        powod = t.toString();
    }

    private static void praca() {
        synchronized (BRAMA) {
            try {
                WinRt.start();
                try (Sesje s = new Sesje()) { petla(s); } finally { WinRt.stop(); }
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) { koniec(t); }
        }
    }
    private static void petla(Sesje s) throws InterruptedException {
        int bledy = 0, numer = s.numer();
        long szybkoOd = System.nanoTime() - TimeUnit.MILLISECONDS.toNanos(SZYBKO_PRZEZ);
        long[] p = null;
        while (watek == Thread.currentThread()) {
            try {
                s.polacz();
                if (p != null) { szybkoOd = System.nanoTime(); s.wykonaj((int) p[0], p[1]); }
                podaj(s.czytaj());
                if (numer != s.numer()) { numer = s.numer(); szybkoOd = System.nanoTime(); }
                bledy = 0;
            } catch (WinRt.Blad e) {
                if (e.kod == WinRt.BRAK_KLASY) throw e;
                if (++bledy > 1) podaj(null);
                if (bledy % 3 == 0) s.close();
            }
            boolean szybko = System.nanoTime() - szybkoOd < TimeUnit.MILLISECONDS.toNanos(SZYBKO_PRZEZ);
            p = KOLEJKA.poll(bledy > 0 ? Math.min(bledy, 30) * 1000L : szybko ? Math.min(SZYBKI, okres) : okres, TimeUnit.MILLISECONDS);
        }
    }
}
