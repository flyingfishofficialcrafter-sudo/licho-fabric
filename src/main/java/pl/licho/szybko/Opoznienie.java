package pl.licho.szybko;

import java.util.concurrent.locks.LockSupport;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL33C;
import pl.licho.ust.Moduly;

/**
 * Szybsza mysz. Gdy karta nie nadąża, klatki czekają w kolejce i widać na nich to, co ręka zrobiła dawno temu.
 * Tu kolejka ma jedną klatkę, a następna rusza dopiero wtedy, gdy karta jest prawie wolna, i dopiero wtedy czyta mysz.
 * Powyżej 200 klatek na sekundę kolejka może mieć dwie klatki: to mniej niż 5 ms, a karta zajęta na chwilę czymś innym nie zatrzymuje wtedy gry.
 */
public final class Opoznienie {
    private static final int N = 4;
    private static final Plot[] PLOTY = new Plot[N];
    private static int nr;
    private static double drzemka;
    /** Ostatnie czekania na kartę. Drzemka wolno rośnie tylko wtedy, gdy czeka każda klatka, a nie jedna na kilka. */
    private static final double[] CZEKANIA = new double[12];
    private static double srednia = 5;
    private static long ostatnia;
    private static boolean szybko;
    private static double nastepna;
    private Opoznienie() { }

    /** Zaraz po pokazaniu klatki, przed odczytem myszy. */
    public static void poKlatce() {
        if (!Moduly.MYSZ.wl) { if (nr > 0) sprzataj(); return; }
        long teraz = System.nanoTime();
        srednia += (Math.min(50, (teraz - ostatnia) / 1e6) - srednia) * .05; ostatnia = teraz;
        szybko = srednia < (szybko ? 5.5 : 4.5);
        Minecraft mc = Minecraft.getInstance();
        // Przy synchronizacji z szybkim ekranem czekanie bierze się z ekranu, a nie z karty. Drzemka spóźniałaby wtedy klatki.
        boolean rowno = Ekran.rownaZEkranem(mc) && Ekran.hz(mc) >= 100;
        int kolejka = Moduly.MYSZ_JAK.v == 1 ? 0 : szybko || rowno ? 2 : 1;
        Plot p = Plot.wez();
        if (p == null) return;
        zabierz(nr % N); PLOTY[nr % N] = p; nr++;
        long t = System.nanoTime();
        int i = nr - 1 - kolejka;
        if (i >= 0) { Plot f = PLOTY[i % N]; if (f != null) f.czekaj(100_000_000L, GL33C.GL_SYNC_FLUSH_COMMANDS_BIT); }
        if (kolejka == 0) { drzemka = 0; GLFW.glfwPollEvents(); return; }
        // Czekanie znaczy, że karta jest wąskim gardłem. Wtedy lepiej poczekać chwilę przed odczytem myszy niż po nim.
        double czekal = (System.nanoTime() - t) / 1e6, min = czekal;
        CZEKANIA[nr % CZEKANIA.length] = czekal;
        for (double c : CZEKANIA) min = Math.min(min, c);
        drzemka = szybko || rowno ? 0 : czekal < .05 ? drzemka * .7 - .02 : min > .6 ? drzemka + Math.min(2, (min - .6) * .12) : drzemka - .05;
        drzemka = Math.clamp(drzemka, 0, 25);
        if (drzemka > .1) spij(System.nanoTime() + (long) (drzemka * 1e6));
        if (drzemka > .1 || czekal > .05) GLFW.glfwPollEvents();
    }
    private static void zabierz(int i) { if (PLOTY[i] != null) { PLOTY[i].close(); PLOTY[i] = null; } }
    private static void sprzataj() { for (int i = 0; i < N; i++) zabierz(i); nr = 0; drzemka = 0; }

    /** Sodium stawia własne znaczniki, żeby kolejka nie rosła. Gdy pilnujemy jej sami, i to ciaśniej, tamte są zbędne. */
    public static boolean pilnuje() { return zamiast = Moduly.MYSZ.wl && Moduly.PRZYSP.wl && Moduly.PRZ_PLOT.v; }
    public static boolean zamiast;

    /** Dokładniej niż zegar Windowsa: ostatnie półtorej milisekundy odlicza sam procesor. */
    static void spij(long doKiedy) {
        long ile;
        while ((ile = doKiedy - System.nanoTime()) > 0) { if (ile > 1_800_000L) LockSupport.parkNanos(ile - 1_500_000L); else Thread.onSpinWait(); }
    }

    /** Równy odstęp między klatkami przy limicie FPS. Mysz czytana na samym końcu czekania. */
    public static boolean limit(int fps) {
        if (!Moduly.MYSZ_ROWNO.v || !Moduly.MYSZ.wl || fps < 30) return false;
        double t = System.nanoTime() / 1e9, co = 1.0 / fps;
        nastepna = nastepna + co < t - co ? t : nastepna + co;
        if (nastepna > t + co) nastepna = t + co;
        spij((long) (nastepna * 1e9));
        GLFW.glfwPollEvents();
        return true;
    }
}
