package pl.licho.start;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Ładowanie: oko Licha otwiera się tyle, ile już wczytane. Rysuje bez czcionek, bo na starcie ich jeszcze nie ma. */
public final class Ladowanie {
    private Ladowanie() { }

    /** krycie: 1 to pełny ekran ładowania, mniej to rozchodzące się powieki. */
    public static void rysuj(GuiGraphics g, float postep, float rozejscie) {
        Minecraft mc = Minecraft.getInstance();
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        float gs = mc.getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().scale(1 / gs, 1 / gs);
        if (rozejscie <= 0) {
            g.fill(0, 0, W, H, Styl.CZERN);
            licho(g, W / 2, H / 2, Math.max(2, Math.round(H / 1080f * 16)), postep, true);
        } else {
            // dwie powieki ze schodkami odjeżdżają w górę i w dół
            int n = 24, krok = Math.max(1, H / 90);
            float r = rozejscie * rozejscie * (3 - 2 * rozejscie);
            for (int i = 0; i < n; i++) {
                float u = (i + .5f) / n * 2 - 1, luk = (float) Math.sqrt(1 - u * u * .92f);
                int o = Math.round(H * .72f * r * luk / krok) * krok;
                int a = W * i / n, b = W * (i + 1) / n;
                g.fill(a, 0, b, H / 2 - o, Styl.CZERN);
                g.fill(a, H / 2 + o, b, H, Styl.CZERN);
            }
        }
        g.pose().popMatrix();
    }

    private static final Rys R = new Rys();
    /** Wczytywanie świata; postęp mniejszy od zera znaczy, że serwer go nie podaje. */
    public static void swiat(GuiGraphics g, float postep) {
        Minecraft mc = Minecraft.getInstance();
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        float gs = mc.getWindow().getGuiScale(), t = pl.licho.Zegar.ms() % 100000 / 1000f;
        g.pose().pushMatrix();
        g.pose().scale(1 / gs, 1 / gs);
        g.fill(0, 0, W, H, Styl.CZERN);
        int p = Math.max(2, Math.round(H / 1080f * 12));
        licho(g, W / 2, H / 2 - 3 * p, p, postep < 0 ? .5f + .5f * Mth.sin(t * 3) : postep, true);
        g.pose().popMatrix();
        R.start(g, Styl.skala(H), W / 2, H / 2 + 9 * p);
        R.srodek("Wczytywanie świata", Styl.DUZA, 0, 0, Styl.BIEL);
        if (postep >= 0) R.srodek(Math.round(postep * 100) + "%", Styl.DUZA, 0, 32, Styl.akcent);
        R.koniec();
    }

    /** Licho z okiem otwartym w części od 0 do 1; środek w pikselach okna. */
    public static void licho(GuiGraphics g, int cx, int cy, int p, float otwarte, boolean naCzarnym) {
        int l = Moduly.LOGO.v, x = cx - 8 * p, y = cy - 8 * p;
        int[] b = Obrazki.BIALKO[l], z = Obrazki.ZRENICA[l];
        Las.obraz(g, Obrazki.CIALO[l], x, y, p, naCzarnym ? Styl.CZERN2 : Styl.CZERN, 0, 99);
        int g0 = 99, g1 = 0;
        for (int i = 0; i < b.length; i += 3) { g0 = Math.min(g0, b[i + 1]); g1 = Math.max(g1, b[i + 1] + 1); }
        int zam = naCzarnym ? Styl.CZERN3 : Styl.CZERN2;
        // oko w całości, zasłonięte powieką z dokładnością do piksela ekranu
        float ot = Mth.clamp(otwarte, 0, 1), pol = (g1 - g0) * p / 2f;
        int sy = y + g0 * p + Math.round(pol), dy = Math.round(pol * ot);
        for (int f = 0; f < 2; f++) {
            int[] s = f == 0 ? b : z;
            for (int i = 0; i < s.length; i += 3) {
                int xa = x + s[i] * p, xb = xa + s[i + 2] * p, ya = y + s[i + 1] * p, yb = ya + p;
                g.fill(xa, ya, xb, yb, zam);
                int c = Math.max(ya, sy - dy), d = Math.min(yb, sy + dy);
                if (d > c) g.fill(xa, c, xb, d, f == 0 ? Styl.akcent : Styl.CZERN);
            }
        }
    }
}
