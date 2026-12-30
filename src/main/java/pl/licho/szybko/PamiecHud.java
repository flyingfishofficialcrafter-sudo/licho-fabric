package pl.licho.szybko;

import net.minecraft.client.Minecraft;
import pl.licho.ust.Moduly;

/**
 * HUD zmienia się rzadziej niż obraz, więc nie ma po co składać go od nowa kilkaset razy na sekundę.
 * Pomiędzy odświeżeniami karta rysuje jeszcze raz te same gotowe kawałki, więc wygląda identycznie.
 */
public final class PamiecHud {
    private static boolean pomin, gotowe, wGrze;
    private static long od;
    private static int szer, wys, skala;
    private PamiecHud() { }

    public static void klatka(Minecraft mc) {
        pomin = false;
        wGrze = mc.level != null && mc.screen == null && mc.getOverlay() == null;
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_HUD.v || !wGrze) { gotowe = false; return; }
        var o = mc.getWindow();
        if (o.getWidth() != szer || o.getHeight() != wys || o.getGuiScale() != skala) { szer = o.getWidth(); wys = o.getHeight(); skala = o.getGuiScale(); gotowe = false; }
        long t = System.nanoTime(), co = (long) (1e9 / (Straz.stopien() > 2 ? Math.min(60, Moduly.PRZ_HUD_ILE.v) : Moduly.PRZ_HUD_ILE.v));
        if (gotowe && t - od < co) { pomin = true; return; }
        // Trzyma równy rytm, zamiast gubić ułamek klatki przy każdym odświeżeniu.
        od = t - od > 2 * co ? t : od + co;
    }
    public static boolean pomin() { return pomin; }
    /** Czy zostawić gotowe kawałki na następną klatkę. */
    public static boolean trzymaj() { return Moduly.PRZYSP.wl && Moduly.PRZ_HUD.v; }
    public static void zlozone() { gotowe = wGrze; }
    public static void zapomnij() { gotowe = pomin = false; }
}
