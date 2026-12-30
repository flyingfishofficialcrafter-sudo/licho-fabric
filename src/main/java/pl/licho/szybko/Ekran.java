package pl.licho.szybko;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import pl.licho.ust.Moduly;

/** Limit klatek. W świecie domyślnie nie ma żadnego, a kto woli ciszę i chłód, włącza w dziale FPS tyle klatek, ile pokaże ekran. */
public final class Ekran {
    private static long nast;
    private static int hz = 60;
    private Ekran() { }

    /** Ile razy na sekundę odświeża się monitor. */
    public static int hz(Minecraft mc) {
        long t = System.nanoTime();
        if (nast == 0 || t > nast) { nast = t + 2_000_000_000L; int h = mc.getWindow().getRefreshRate(); if (h > 0) hz = h; }
        return hz;
    }
    public static boolean rownaZEkranem(Minecraft mc) { return mc.options.enableVsync().get(); }

    /**
     * Częstotliwość ekranu, a przy wolnych ekranach 120, żeby mysz zostawała szybka. Limit ustawiony przez gracza niżej wygrywa.
     * Przy synchronizacji pionowej rytm daje sam ekran. Limit równy odświeżaniu rozjeżdżałby się z nim i gubił klatki, więc stoi wyżej
     * i działa tylko wtedy, gdy sterownik wyłączył synchronizację.
     */
    public static int limit(Minecraft mc, int v) {
        if (!Moduly.TLO_FPS.wl || !Moduly.TLO_EKRAN.v) return v;
        int h = hz(mc);
        return Math.min(v, rownaZEkranem(mc) ? h + h / 8 + 1 : Math.max(h, 120));
    }
    /** Tyle klatek na sekundę może wyjść najwięcej. */
    public static int najwyzej(Minecraft mc) { int v = limit(mc, mc.options.framerateLimit().get()); return rownaZEkranem(mc) ? Math.min(v, hz(mc)) : v >= 260 ? Integer.MAX_VALUE : v; }
    /** Sama gra trzyma menu główne na 60 klatkach, a na szybkim ekranie kamera w tapecie wtedy szarpie. */
    public static int menu(Minecraft mc) { return Math.min(mc.options.framerateLimit().get(), Math.max(60, hz(mc))); }

    /**
     * Zwykła synchronizacja po spóźnionej klatce czeka cały następny obrót ekranu, więc ze 190 klatek robi się 100.
     * Gdy sterownik umie, spóźniona klatka wchodzi od razu, a klatki na czas dalej idą równo z ekranem.
     */
    public static int odstep(int v) { return v == 1 && Moduly.PRZYSP.wl && Moduly.PRZ_EKRAN.v && GLFW.glfwExtensionSupported("WGL_EXT_swap_control_tear") ? -1 : v; }
    public static void odswiez() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null && mc.getWindow() != null && com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) mc.getWindow().updateVsync(mc.options.enableVsync().get());
    }
}
