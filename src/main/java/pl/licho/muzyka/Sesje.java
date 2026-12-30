package pl.licho.muzyka;

import com.sun.jna.Memory;
import java.util.Arrays;
import java.util.Locale;

/** Odtwarzacze widoczne dla Windows: wybór programu, odczyt utworu i sterowanie. Numery metod i GUID-y pochodzą z plików .winmd systemu. */
final class Sesje implements AutoCloseable {
    static final int GRAJ = 10, PAUZA = 11, NASTEPNY = 16, POPRZEDNI = 17, PRZEWIN = 24, PRZELACZ = -1;
    private static final Memory FABRYKA = WinRt.guid("2050C4EE-11A0-57DE-AED7-C97C70338245"), MENEDZER = WinRt.guid("CACE8EAC-E86E-504A-AB31-5FF8FF1BCE49"),
        SESJA = WinRt.guid("7148C835-9B14-5AE2-AB85-DC9B1C14E1A8"), OPIS = WinRt.guid("68856CF6-ADB4-54B2-AC16-05837907ACB6"),
        CZAS = WinRt.guid("EDE34136-6F25-588D-8ECF-EA5B6735AAA5"), STAN = WinRt.guid("94B4B6CF-E8BA-51AD-87A7-C10ADE106127"),
        PRZYCISKI = WinRt.guid("6501A3E6-BC7A-503A-BB1B-68F158F3FB03"), ODNOSNIK = WinRt.guid("33EE3134-1DD6-4E3A-8067-D1C162E8642B"),
        STRUMIEN = WinRt.guid("905A0FE1-BC53-11DF-8C49-001E4FC686DA"), WEJSCIE = WinRt.guid("905A0FE2-BC53-11DF-8C49-001E4FC686DA"),
        CZYTNIKI = WinRt.guid("D7527847-57DA-4E15-914C-06806699A098"), CZYTNIK = WinRt.guid("E2B50029-B4C1-4314-A4B8-FB813A2F275E");
    private static final int GRA = 4, NAJWIEKSZA = 4 << 20;
    /** Kiedy po zmianie utworu czytać okładkę. Spotify dosyła ją z opóźnieniem. */
    private static final int[] PROBY = {0, 500, 1500, 4000, 10_000};
    private static int numer;

    private WinRt menedzer;
    private String klucz = "", album = "", staryAlbum = "";
    private byte[] okladka, stara;
    private int proba;
    private long odZmiany;
    private long surowa = -1, surowyCzas = -1, poczatek, bazaPoz, bazaNano;
    private boolean gral;

    void polacz() throws InterruptedException {
        if (menedzer != null) return;
        try (WinRt f = WinRt.fabryka("Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager", FABRYKA); WinRt o = f.obiekt(6, null)) {
            o.czekaj(5000);
            menedzer = o.obiekt(8, MENEDZER);
        }
        if (menedzer == null) throw new WinRt.Blad(WinRt.PUSTY);
    }
    @Override public void close() { if (menedzer != null) { menedzer.close(); menedzer = null; } }

    static boolean spotify(String program) { return program.toLowerCase(Locale.ROOT).contains("spotify"); }
    private static boolean gra(WinRt sesja) { try (WinRt s = sesja.obiekt(9, STAN)) { return s != null && s.calk(7) == GRA; } }

    /** Sesja, którą pokazujemy i którą sterujemy, albo null. */
    private WinRt wybierz() {
        String tylko = Muzyka.tylkoProgram;
        WinRt zapas = null;
        try (WinRt lista = menedzer.obiekt(7, null)) {
            for (int i = 0, n = lista == null ? 0 : lista.calk(7); i < n; i++) {
                WinRt s = null;
                try {
                    s = lista.obiekt(6, SESJA, i);
                    String program = s == null ? "" : s.napis(6);
                    if (tylko != null ? program.equals(tylko) : spotify(program)) {
                        if (gra(s)) { if (zapas != null) zapas.close(); zapas = null; WinRt w = s; s = null; return w; }
                        if (zapas == null) { zapas = s; s = null; }
                    }
                } catch (WinRt.Blad e) {
                    continue;
                } finally { if (s != null) s.close(); }
            }
            if (tylko != null || Muzyka.tylkoSpotify) { WinRt w = zapas; zapas = null; return w; }
            WinRt biezaca = menedzer.obiekt(6, SESJA);
            if (biezaca == null) { biezaca = zapas; zapas = null; }
            return biezaca;
        } finally { if (zapas != null) zapas.close(); }
    }

    /** Co gra teraz; null, gdy nic. */
    Utwor czytaj() throws InterruptedException {
        try (WinRt s = wybierz()) {
            if (s == null) return null;
            String program = s.napis(6), tytul, wykonawca;
            try (WinRt o = s.obiekt(7, null)) {
                o.czekaj(2000);
                try (WinRt d = o.obiekt(8, OPIS)) {
                    if (d == null || (tytul = d.napis(6)).isBlank()) return null;
                    wykonawca = d.napis(9);
                    if (wykonawca.isBlank()) wykonawca = d.napis(8);
                    utwor(program, tytul, wykonawca, d.napis(10));
                    if (proba < PROBY.length && System.nanoTime() - odZmiany >= PROBY[proba] * 1_000_000L) { proba++; wezOkladke(d); }
                }
            }
            long od = 0, koniec = 0, poz = 0, kiedy = 0;
            try (WinRt c = s.obiekt(8, CZAS)) { if (c != null) { od = c.dlugi(6); koniec = c.dlugi(7); poz = c.dlugi(10); kiedy = c.dlugi(11); } }
            try (WinRt st = s.obiekt(9, STAN)) {
                if (st == null) return null;
                boolean gra = st.calk(7) == GRA;
                double tempo = 1;
                try (WinRt t = st.obiekt(10, null)) { if (t != null) tempo = t.ulamek(6); }
                if (!(tempo > 0 && tempo <= 16)) tempo = 1;
                poczatek = od;
                czas(poz - od, kiedy, gra, tempo);
                try (WinRt p = st.obiekt(6, PRZYCISKI)) {
                    boolean jest = p != null;
                    return new Utwor(tytul, wykonawca, album, program, spotify(program), gra, Math.max(0, koniec - od) / 10_000, bazaPoz, bazaNano, tempo, numer, okladka,
                        jest && p.tak(gra ? 7 : 6), jest && p.tak(12), jest && p.tak(13), jest && p.tak(20));
                }
            }
        }
    }
    int numer() { return numer; }

    private void utwor(String program, String tytul, String wykonawca, String nowyAlbum) {
        String k = program + '\0' + tytul + '\0' + wykonawca + '\0' + nowyAlbum;
        if (k.equals(klucz)) return;
        klucz = k;
        staryAlbum = album; album = nowyAlbum;
        if (okladka != null) stara = okladka;
        okladka = null;
        numer++;
        proba = 0;
        odZmiany = System.nanoTime();
    }
    /** Zaraz po zmianie program potrafi jeszcze oddać okładkę poprzedniego utworu; z innego albumu czeka ona do trzeciej próby. */
    private void wezOkladke(WinRt opis) throws InterruptedException {
        byte[] b;
        try { b = obrazek(opis); } catch (WinRt.Blad e) { return; }
        if (b == null || Arrays.equals(b, okladka) || proba < 3 && !album.equals(staryAlbum) && Arrays.equals(b, stara)) return;
        okladka = b;
    }
    private static byte[] obrazek(WinRt opis) throws InterruptedException {
        try (WinRt odnosnik = opis.obiekt(15, ODNOSNIK)) {
            if (odnosnik == null) return null;
            try (WinRt o = odnosnik.obiekt(6, null)) {
                o.czekaj(3000);
                try (WinRt strumien = o.obiekt(8, STRUMIEN)) { return strumien == null ? null : bajty(strumien); }
            }
        }
    }
    private static byte[] bajty(WinRt strumien) throws InterruptedException {
        try {
            long n = strumien.dlugi(6);
            if (n <= 0 || n > NAJWIEKSZA) return null;
            try (WinRt f = WinRt.fabryka("Windows.Storage.Streams.DataReader", CZYTNIKI); WinRt wejscie = strumien.jako(WEJSCIE);
                 WinRt czytnik = f.obiekt(6, CZYTNIK, wejscie.adres()); WinRt o = czytnik.obiekt(29, null, (int) n)) {
                o.czekaj(3000);
                if (o.calk(8) != n) return null;
                try (Memory m = new Memory(n)) { czytnik.zrob(14, (int) n, m); return m.getByteArray(0, (int) n); }
            }
        } finally { strumien.zamknij(); }
    }

    /** Programy podają pozycję tylko co jakiś czas, z godziną pomiaru. Resztę dolicza zegar, także gdy po pauzie nie przyszła nowa. */
    private void czas(long poz, long kiedy, boolean gra, double tempo) {
        long nano = System.nanoTime();
        if (poz != surowa || kiedy != surowyCzas) {
            surowa = poz; surowyCzas = kiedy;
            long temu = System.currentTimeMillis() - (kiedy / 10_000 - 11_644_473_600_000L);
            bazaPoz = Math.max(0, poz) / 10_000;
            bazaNano = gra && temu > 0 && temu < 86_400_000 ? nano - temu * 1_000_000 : nano;
        } else if (gra != gral) {
            if (gral) bazaPoz += (long) ((nano - bazaNano) / 1e6 * tempo);
            bazaNano = nano;
        }
        gral = gra;
    }

    void wykonaj(int co, long ms) throws InterruptedException {
        try (WinRt s = wybierz()) {
            if (s == null) return;
            int nr = co == PRZELACZ ? gra(s) ? PAUZA : GRAJ : co;
            try (WinRt o = nr == PRZEWIN ? s.obiekt(nr, null, Math.max(0, ms) * 10_000 + poczatek) : s.obiekt(nr, null)) { o.czekaj(1500); }
        }
    }
}
