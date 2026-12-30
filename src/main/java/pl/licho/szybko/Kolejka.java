package pl.licho.szybko;

import java.util.HashMap;
import java.util.Map;
import pl.licho.ust.Moduly;

/**
 * Kto pierwszy dostaje procesor. Gdy obok działa Discord, przeglądarka albo nagrywanie, system dzieli rdzenie po równo
 * i rysowanie klatki potrafi czekać w kolejce za wczytywaniem świata. Tu obraz idzie przodem, a praca w tle ustępuje.
 */
public final class Kolejka {
    private static final Map<Thread, Integer> BYLO = new HashMap<>();
    private static long nast;
    private static boolean stan;
    private Kolejka() { }

    /** Woła ją wątek, który rysuje. Nowe wątki dochodzą rzadko, więc raz na kilka sekund wystarczy. */
    public static void klatka() {
        long t = System.nanoTime();
        boolean wl = Moduly.PRZYSP.wl && Moduly.PRZ_KOLEJKA.v;
        if (t < nast && wl == stan) return;
        nast = t + 4_000_000_000L; stan = wl;
        if (!wl) { if (!BYLO.isEmpty()) { BYLO.forEach((w, p) -> { if (w.isAlive()) w.setPriority(p); }); BYLO.clear(); } return; }
        BYLO.keySet().removeIf(w -> !w.isAlive());
        ustaw(Thread.currentThread(), Thread.MAX_PRIORITY);
        Thread[] l = new Thread[Thread.activeCount() * 2 + 32];
        ThreadGroup g = Thread.currentThread().getThreadGroup();
        while (g.getParent() != null) g = g.getParent();
        int n = g.enumerate(l, true);
        for (int i = 0; i < n; i++) {
            String s = l[i].getName();
            if (s.startsWith("Worker-") || s.startsWith("IO-Worker") || s.startsWith("Chunk Render Task") || s.startsWith("Download-")) ustaw(l[i], 3);
            else if (s.equals("CullThread")) ustaw(l[i], 6);
        }
    }
    private static void ustaw(Thread w, int p) {
        if (w.getPriority() == p) return;
        BYLO.putIfAbsent(w, w.getPriority());
        try { w.setPriority(p); } catch (SecurityException ignored) { }
    }
}
