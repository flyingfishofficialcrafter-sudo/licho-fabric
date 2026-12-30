package pl.licho;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.ust.Moduly;

/** Kamera krąży wokół postaci, a postać dalej idzie i patrzy prosto. */
public final class Rozgladanie {
    private static boolean trwa;
    private static float kat, pion;
    private static CameraType przed;
    private Rozgladanie() { }

    public static boolean trwa() { return trwa; }
    public static float kat() { return kat; }
    public static float pion() { return pion; }
    public static void obrot(double x, double y) { kat += (float) x * .15f; pion = Mth.clamp(pion + (float) y * .15f, -90, 90); }

    /** Hypixel zabrania swobodnej kamery, więc tam się nie włącza. */
    private static boolean wolno(Minecraft mc) { var s = mc.getCurrentServer(); return s == null || !s.ip.toLowerCase(java.util.Locale.ROOT).contains("hypixel"); }

    static void tick(Minecraft mc) {
        int k = Moduly.ROZGLAD_KL.v;
        boolean t = Moduly.ROZGLAD.wl && mc.screen == null && mc.player != null && k != GLFW.GLFW_KEY_UNKNOWN && InputConstants.isKeyDown(mc.getWindow(), k) && wolno(mc);
        if (t == trwa) return;
        if (t) {
            kat = mc.player.getViewYRot(1); pion = mc.player.getViewXRot(1); przed = mc.options.getCameraType();
            if (przed != CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (przed != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(przed);
        trwa = t;
    }
}
