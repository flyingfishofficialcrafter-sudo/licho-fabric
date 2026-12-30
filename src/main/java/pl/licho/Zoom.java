package pl.licho;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.ust.Moduly;

/** Przybliżenie obrazu pod klawiszem. */
public final class Zoom {
    private static boolean trzyma;
    private static double sila = 4;
    private static float teraz = 1;
    private static long ostatnio;
    private Zoom() { }

    static void tick(Minecraft mc) {
        boolean t = Moduly.ZOOM.wl && mc.screen == null && mc.player != null && Moduly.ZOOM_KL.v != GLFW.GLFW_KEY_UNKNOWN && InputConstants.isKeyDown(mc.getWindow(), Moduly.ZOOM_KL.v);
        if (t && !trzyma) sila = Moduly.ZOOM_SILA.v;
        trzyma = t;
    }
    /** Mnożnik przybliżenia dla tej klatki. */
    public static float mnoznik() {
        if (!trzyma && teraz == 1) return 1;
        long n = pl.licho.Zegar.nano();
        float dt = Math.clamp((n - ostatnio) / 1e9f, 0, .1f), cel = trzyma ? (float) sila : 1, p = Moduly.ZOOM_SZYB.f() / 100;
        ostatnio = n;
        if (p <= 0) teraz = cel; else { teraz += (cel - teraz) * (1 - (float) Math.exp(-dt * Mth.lerp(p, 60, 9))); if (Math.abs(cel - teraz) < .01f) teraz = cel; }
        return teraz;
    }
    public static float ostatni() { return teraz; }
    /** Kółko myszy podczas zbliżenia. */
    public static boolean kolko(double d) {
        if (!trzyma || !Moduly.ZOOM_KOLKO.v || d == 0) return false;
        sila = Mth.clamp(sila * (d > 0 ? 1.15 : 1 / 1.15), 1.2, 30);
        return true;
    }
}
