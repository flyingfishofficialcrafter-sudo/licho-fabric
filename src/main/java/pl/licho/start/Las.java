package pl.licho.start;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import pl.licho.Obrazki;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Nocny las z wielkim Lichem. Tło ekranu startowego i wszystkich ekranów poza światem. */
public final class Las {
    private static final Identifier LAS = Styl.id("textures/las.png");
    private static final int NIEBO = 0xFF2A4250, NIEBO_GORA = 0xFF1B2C38, CIALO = 0xFF12181B;
    private static final float[][] SLEPIA = {{.8365f, .6371f, 30}, {.3233f, .5808f, 34}, {.955f, .652f, 22}};
    private static final int[] GWIAZDY = new int[90 * 3];
    static {
        java.util.Random r = new java.util.Random(4);
        for (int i = 0; i < GWIAZDY.length; i += 3) { GWIAZDY[i] = r.nextInt(10000); GWIAZDY[i + 1] = (int) (r.nextFloat() * r.nextFloat() * 6500); GWIAZDY[i + 2] = r.nextInt(1000); }
    }
    static float mx, my;
    private static long ost, mrug, nastMrug;
    /** Miejsce warstwy lasu na ekranie, w pikselach okna. */
    static float x0, y0, w, h;

    private Las() { }

    /** Licho zamyka oko na chwilę. */
    static void mrugnij() { mrug = pl.licho.Zegar.ms(); }

    public static void rysuj(GuiGraphics g, boolean start) {
        Minecraft mc = Minecraft.getInstance();
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        float gs = mc.getWindow().getGuiScale();
        long t = pl.licho.Zegar.ms();
        float dt = Math.clamp((t - ost) / 1000f, 0, .1f), k = 1 - (float) Math.exp(-dt * 6);
        ost = t;
        boolean ruch = Moduly.START_RUCH.v;
        float cx = ruch ? Mth.clamp((float) mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth()) * 2 - 1, -1, 1) : 0;
        float cy = ruch ? Mth.clamp((float) mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight()) * 2 - 1, -1, 1) : 0;
        mx += (cx - mx) * k; my += (cy - my) * k;

        g.pose().pushMatrix();
        g.pose().scale(1 / gs, 1 / gs);
        g.fillGradient(0, 0, W, Math.round(H * .6f), NIEBO_GORA, NIEBO);
        g.fill(0, Math.round(H * .6f), W, H, NIEBO);

        w = Math.max(W, H * 16 / 9f) * 1.05f; h = w * 9 / 16;
        // przy oknie węższym niż 16:9 zostaje w kadrze Licho, nie lewy brzeg lasu
        float luz = w - W, bx = -luz * (W < H * 16 / 9f * .98f ? .62f : .5f), by = -(h - H) * .5f;
        x0 = bx - mx * W * .018f; y0 = by - my * H * .016f;
        float dal = .35f;
        float lx = bx - mx * W * .018f * dal, ly = by - my * H * .016f * dal;

        int gw = Math.max(1, Math.round(H / 540f));
        for (int i = 0; i < GWIAZDY.length; i += 3) {
            float a = .25f + .5f * Math.abs(Mth.sin((t % 1000000 / 1000f) * .7f + GWIAZDY[i + 2]));
            int sx = Math.round(lx + GWIAZDY[i] / 10000f * w), sy = Math.round(ly + GWIAZDY[i + 1] / 10000f * h);
            g.fill(sx, sy, sx + gw, sy + gw, Styl.alfa(0xFFCFE0E6, a));
        }

        // Licho: 16 na 16 kratek
        if (t > nastMrug) { mrug = t; nastMrug = t + 2500 + (long) (Math.random() * 5500); }
        int p = Math.max(1, Math.round(w * .3154f / 16)), l = Moduly.LOGO.v;
        int ox = Math.round(lx + w * .65735f - p * 8), oy = Math.round(ly + h * (l == 0 ? .425f : .44f) - p * 8);
        obraz(g, Obrazki.CIALO[l], ox, oy, p, CIALO, 0, 99);
        long m = t - mrug;
        int[] b = Obrazki.BIALKO[l], z = Obrazki.ZRENICA[l];
        int g0 = 99, g1 = 0;
        for (int i = 0; i < b.length; i += 3) { g0 = Math.min(g0, b[i + 1]); g1 = Math.max(g1, b[i + 1] + 1); }
        float zam = m < 80 ? m / 80f : m < 130 ? 1 : m < 230 ? 1 - (m - 130) / 100f : 0;
        int cale = g1 - g0, ukryte = Math.round(zam * cale / 2f);
        obraz(g, b, ox, oy, p, CIALO, 0, 99); obraz(g, z, ox, oy, p, CIALO, 0, 99);
        int oko = start ? Styl.akcent : Styl.miks(Styl.akcent, CIALO, .5f);
        int zx = Math.round(mx * 2), zy = Math.round(my * .8f);
        if (2 * ukryte < cale) {
            obraz(g, b, ox, oy, p, oko, g0 + ukryte, g1 - ukryte);
            obraz(g, z, ox, oy, p, oko, g0 + ukryte, g1 - ukryte);
            for (int i = 0; i < z.length; i += 3) { int y = z[i + 1] + zy; if (y >= g0 + ukryte && y < g1 - ukryte) g.fill(ox + (z[i] + zx) * p, oy + y * p, ox + (z[i] + z[i + 2] + zx) * p, oy + (y + 1) * p, Styl.CZERN); }
        } else g.fill(ox + 4 * p, oy + (g0 + g1) / 2 * p, ox + 12 * p, oy + (g0 + g1) / 2 * p + p / 3, Styl.miks(CIALO, Styl.akcent, .35f));
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().translate(Math.round(x0) / gs, Math.round(y0) / gs);
        g.pose().scale(w / 1600 / gs, h / 900 / gs);
        g.blit(RenderPipelines.GUI_TEXTURED, LAS, 0, 0, 0, 0, 1600, 900, 1600, 900, 1600, 900);
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().scale(1 / gs, 1 / gs);
        for (int i = 0; i < SLEPIA.length; i++) {
            float[] s = SLEPIA[i];
            long c = (t + i * 2311L) % (6100 + i * 1700L);
            if (c < 1500 + i * 600L) continue;
            int f = c < 1640 + i * 600L ? 1 : c % 3300 < 110 ? 0 : 2;
            int q = Math.max(1, Math.round(s[2] * H / 1080f / 14));
            int ex = Math.round(x0 + s[0] * w) - 7 * q, ey = Math.round(y0 + s[1] * h) - 3 * q;
            obraz(g, Obrazki.POWIEKA[f], ex, ey, q, Styl.akcent, 0, 99);
            if (f == 2) { int e = Math.round((x0 + .65f * w - ex) * 2 / w * 2); g.fill(ex + (6 + e) * q, ey + 2 * q, ex + (8 + e) * q, ey + 5 * q, Styl.CZERN); }
        }
        g.pose().popMatrix();
    }

    static void obraz(GuiGraphics g, int[] b, int x, int y, int p, int kol, int od, int doo) {
        for (int i = 0; i < b.length; i += 3) if (b[i + 1] >= od && b[i + 1] < doo) g.fill(x + b[i] * p, y + b[i + 1] * p, x + (b[i] + b[i + 2]) * p, y + (b[i + 1] + 1) * p, kol);
    }
    /** Czy punkt (w pikselach okna) trafia w wielkie Licho. */
    static boolean wLicho(float px, float py) { return px > x0 + w * .53f && px < x0 + w * .79f && py > y0 + h * .24f && py < y0 + h * .62f; }
}
