package pl.licho.start;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.licho.ust.Moduly;

/** Wybiera, co stoi za ekranem startowym i za ustawieniami: tapeta, własny obrazek albo las. */
public final class Tlo {
    private Tlo() { }
    /** Miejsce na postać gracza: środek, dół i wysokość w pikselach okna. */
    static float sr, dol, wy, mx, my;

    public static void rysuj(GuiGraphics g, boolean start) {
        if (Tapety.las()) {
            Las.rysuj(g, start);
            sr = Las.x0 + Las.w * .65f; dol = Las.y0 + Las.h * .928f; wy = Las.h * .283f; mx = Las.mx; my = Las.my;
            return;
        }
        Tapety.rysuj(g, start ? 1 : .55f, start ? .72f : 0);
        float W = Minecraft.getInstance().getWindow().getWidth(), H = Minecraft.getInstance().getWindow().getHeight();
        sr = W * .74f; dol = H * .97f; wy = H * .46f; mx = Tapety.mx; my = Tapety.my;
    }
    /** Tapeta za ekwipunkiem i skrzyniami. */
    public static boolean gotowe() { return Tapety.las() || Tapety.szykuj(); }
    public static void wOknie(GuiGraphics g, float widac) {
        float j = Math.min(1, Moduly.OKN_JASNO.f() / (Moduly.OKN_TLO.v == 1 ? 65 : 100)); // pod szkłem okna tapeta musi być jaśniejsza
        if (!Tapety.las()) { Tapety.wOknie(g, j, widac); return; }
        Las.rysuj(g, false);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), Math.round(255 * (1 - j)) << 24 | 0x080705);
    }
    /** Na naszych tapetach stoi już samuraj, więc postać gracza pojawia się w lesie i na własnych obrazkach. */
    static boolean zPostacia() { return Tapety.las() || Tapety.jaka().startsWith(Tapety.WLASNA); }
    /** Krajobrazy bez ludzi: w menu pauzy jest na nich miejsce dla postaci gracza. */
    static boolean pusta() { return zPostacia() || java.util.List.of("jaskinia", "podwodne", "latarnia", "wodospad", "jesien", "swit", "zorza").contains(Tapety.jaka()); }
    static boolean wLicho(float x, float y) {
        if (Tapety.las()) { if (!Las.wLicho(x, y)) return false; Las.mrugnij(); return true; }
        if (!Tapety.wKsiezyc(x, y)) return false;
        Tapety.mrugnij(); return true;
    }
}
