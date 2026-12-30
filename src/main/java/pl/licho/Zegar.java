package pl.licho;

/** Zegar animacji. Przy nagrywaniu filmów czas idzie klatka po klatce, poza tym to zwykły zegar komputera. */
public final class Zegar {
    public static long film;
    private static final long ROZNICA = System.currentTimeMillis() - System.nanoTime() / 1_000_000;
    private Zegar() { }
    public static long nano() { return film != 0 ? film : System.nanoTime(); }
    public static long ms() { return film != 0 ? film / 1_000_000 + ROZNICA : System.currentTimeMillis(); }
}
