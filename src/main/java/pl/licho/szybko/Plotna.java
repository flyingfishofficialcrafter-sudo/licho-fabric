package pl.licho.szybko;

import com.mojang.blaze3d.opengl.GlStateManager;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;

/**
 * Gra ma do tego samego obrazu dwa osobne płótna i skacze między nimi, a po każdym czyszczeniu odpina wszystko od karty.
 * W jednej klatce wychodziło ponad trzydzieści przepięć. Tu cały świat, ręka i okna idą na jedno płótno, które zostaje podpięte.
 */
public final class Plotna {
    private static int plotno = -1, glebia = -1;
    /** Ile czyszczeń obyło się bez przepinania: dowód dla sprawdzianu, że ta droga naprawdę działa. */
    public static int uzyte;
    private Plotna() { }
    public static boolean wl() { return Moduly.PRZYSP.wl && Moduly.PRZ_PLOTNA.v && !Shadery.wl(); }

    /** Płótno, na którym ostatnio rysowano, i numer jego obrazu głębi. */
    public static void podpiete(int p, int g) { plotno = p; glebia = g; }
    /** Prawda, gdy ta głębia jest właśnie podpięta, więc można ją wyczyścić od ręki. */
    public static boolean naMiejscu(int g) { return g > 0 && g == glebia && plotno > 0 && GlStateManager.getFrameBuffer(36009) == plotno && wl(); }
}
