package pl.licho.muzyka;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import java.util.Arrays;
import java.util.UUID;

/** Wskaźnik na obiekt systemu Windows (WinRT), wołany przez JNA po numerze metody. Korzysta z niego naraz tylko jeden wątek. */
final class WinRt implements AutoCloseable {
    static final int BRAK_KLASY = 0x80040154, PUSTY = 0x80004003, ANULOWANO = 0x80004004, ZA_DLUGO = 0x800705B4;
    private static final NativeLibrary SYSTEM = NativeLibrary.getInstance("combase");
    private static final Memory ASYNC = guid("00000036-0000-0000-C000-000000000046"), ZAMYKANY = guid("30D5A829-7FA4-4026-83BB-D75BAE4EA99E");
    /** Tu Windows wpisuje wynik każdej metody. */
    private static final Memory WYNIK = new Memory(16);
    private static boolean trzymany;
    private Pointer p;
    private WinRt(Pointer p) { this.p = p; }

    /** Windows odmówił albo nie zdążył. */
    static final class Blad extends RuntimeException {
        final int kod;
        Blad(int kod) { super("0x" + Integer.toHexString(kod), null, false, false); this.kod = kod; }
    }
    private static void sprawdz(int hr) { if (hr < 0) throw new Blad(hr); }
    private static int system(String nazwa, Object... a) { return SYSTEM.getFunction(nazwa, Function.ALT_CONVENTION).invokeInt(a); }

    /** Podłącza bieżący wątek. Licznik MTA zostaje podniesiony do końca gry, żeby Windows nie wyładował bibliotek pod trwającą pracą w tle. */
    static void start() {
        if (!trzymany) { sprawdz(system("CoIncrementMTAUsage", WYNIK)); trzymany = true; }
        sprawdz(system("RoInitialize", 1));
    }
    static void stop() { SYSTEM.getFunction("RoUninitialize", Function.ALT_CONVENTION).invokeVoid(new Object[0]); }

    static Memory guid(String s) {
        UUID u = UUID.fromString(s);
        long a = u.getMostSignificantBits(), b = u.getLeastSignificantBits();
        Memory m = new Memory(16);
        m.setInt(0, (int) (a >> 32)); m.setShort(4, (short) (a >> 16)); m.setShort(6, (short) a);
        m.setLong(8, Long.reverseBytes(b));
        return m;
    }
    static WinRt fabryka(String klasa, Memory iid) {
        WYNIK.clear();
        sprawdz(system("WindowsCreateString", new WString(klasa), klasa.length(), WYNIK));
        Pointer nazwa = WYNIK.getPointer(0);
        try {
            WYNIK.clear();
            sprawdz(system("RoGetActivationFactory", nazwa, iid, WYNIK));
            return new WinRt(WYNIK.getPointer(0));
        } finally { system("WindowsDeleteString", nazwa); }
    }

    private int wolaj(int nr, Object... a) {
        if (p == null) throw new Blad(PUSTY);
        Object[] b = new Object[a.length + 1];
        b[0] = p;
        System.arraycopy(a, 0, b, 1, a.length);
        return Function.getFunction(p.getPointer(0).getPointer((long) nr * Native.POINTER_SIZE), Function.ALT_CONVENTION).invokeInt(b);
    }
    void zrob(int nr, Object... a) { sprawdz(wolaj(nr, a)); }
    private void pobierz(int nr, Object... a) {
        Object[] b = Arrays.copyOf(a, a.length + 1);
        b[a.length] = WYNIK;
        WYNIK.clear();
        zrob(nr, b);
    }
    int calk(int nr) { pobierz(nr); return WYNIK.getInt(0); }
    long dlugi(int nr) { pobierz(nr); return WYNIK.getLong(0); }
    double ulamek(int nr) { pobierz(nr); return WYNIK.getDouble(0); }
    boolean tak(int nr) { pobierz(nr); return WYNIK.getByte(0) != 0; }
    String napis(int nr) {
        pobierz(nr);
        Pointer h = WYNIK.getPointer(0);
        if (h == null) return "";
        try {
            WYNIK.clear();
            Pointer z = SYSTEM.getFunction("WindowsGetStringRawBuffer", Function.ALT_CONVENTION).invokePointer(new Object[]{h, WYNIK});
            int n = Math.clamp(WYNIK.getInt(0), 0, 1000);
            return z == null || n == 0 ? "" : new String(z.getCharArray(0, n));
        } finally { system("WindowsDeleteString", h); }
    }
    /** Obiekt zwracany przez metodę albo null. Podany GUID potwierdza, że to na pewno ten interfejs, zanim padnie pierwsze wywołanie. */
    WinRt obiekt(int nr, Memory iid, Object... a) {
        pobierz(nr, a);
        Pointer q = WYNIK.getPointer(0);
        if (q == null) return null;
        WinRt w = new WinRt(q);
        if (iid == null) return w;
        try (w) { return w.jako(iid); }
    }
    WinRt jako(Memory iid) { pobierz(0, iid); return new WinRt(WYNIK.getPointer(0)); }
    Pointer adres() { return p; }

    /** Czeka na koniec operacji w tle. Po czasie albo przy wyłączaniu ją anuluje. */
    void czekaj(int ms) throws InterruptedException {
        try (WinRt a = jako(ASYNC)) {
            long od = System.nanoTime();
            int stan = 0;
            try {
                for (int przerwa = 1; (stan = a.calk(7)) == 0; przerwa = Math.min(przerwa * 2, 16)) {
                    if (System.nanoTime() - od > ms * 1_000_000L) throw new Blad(ZA_DLUGO);
                    Thread.sleep(przerwa);
                }
            } finally { if (stan == 0) a.wolaj(9); }
            if (stan != 1) throw new Blad(stan == 3 ? a.calk(8) : ANULOWANO);
        }
    }
    /** Zamyka strumień po stronie Windows; samo zwolnienie wskaźnika robi close(). */
    void zamknij() { try (WinRt z = jako(ZAMYKANY)) { z.wolaj(6); } catch (Blad e) { return; } }
    @Override public void close() { if (p != null) { wolaj(2); p = null; } }
}
