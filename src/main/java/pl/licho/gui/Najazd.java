package pl.licho.gui;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import pl.licho.Obrazki;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Wszystko, co rusza się pod kursorem: przyciski, przedmioty, ramka, dymki i iskry. */
public final class Najazd {
    private static long klatka;
    private static float dt;
    private Najazd() { }

    /** Raz na klatkę ekranu. */
    public static void ramka() { long n = pl.licho.Zegar.nano(); dt = Math.clamp((n - klatka) / 1e9f, 0, .1f); klatka = n; }
    /** Płynne dochodzenie do celu, takie samo przy 60 i 500 FPS. */
    public static float plyn(float v, float cel, float szyb) {
        float o = v + (cel - v) * (1 - (float) Math.exp(-dt * szyb * Moduly.NAJ_SZYB.f()));
        return Math.abs(cel - o) < .003f ? cel : o;
    }

    // ------------------------------------------------------------------ przyciski
    /** Złote światło od dołu i oko, które się otwiera i patrzy na kursor. */
    public static void przycisk(GuiGraphics g, AbstractWidget w, float v, boolean oko) {
        if (v <= .01f) return;
        int x = w.getX(), y = w.getY(), sz = w.getWidth(), h = w.getHeight(), k = Styl.akcent;
        g.fillGradient(x + 2, y + 2, x + sz - 2, y + h - 2, Styl.alfa(k, 0), Styl.alfa(k, .34f * v));
        int pol = Math.round((sz / 2f - 2) * v), sr = x + sz / 2;
        g.fill(sr - pol, y + h - 3, sr + pol, y + h - 2, k);
        g.fill(sr - pol, y + 2, sr + pol, y + 3, Styl.alfa(k, .55f));
        if (!oko || h < 16 || Minecraft.getInstance().font.width(w.getMessage()) > sz - 52) return;
        int kl = v < .35f ? 0 : v < .75f ? 1 : 2, ox = x + 7, oy = y + h / 2 - 3;
        int[] o = Obrazki.POWIEKA[kl];
        for (int i = 0; i < o.length; i += 3) g.fill(ox + o[i], oy + o[i + 1], ox + o[i] + o[i + 2], oy + o[i + 1] + 1, k);
        if (kl < 2) return;
        Minecraft mc = Minecraft.getInstance();
        float mx = (float) mc.mouseHandler.getScaledXPos(mc.getWindow()) - ox - 7, my = (float) mc.mouseHandler.getScaledYPos(mc.getWindow()) - oy - 3.5f, dl = Math.max(1, Mth.sqrt(mx * mx + my * my));
        int px = Math.round(mx / dl * Math.min(1, dl / 30) * 3), py = Math.round(my / dl * Math.min(1, dl / 20));
        g.fill(ox + 6 + px, oy + 2 + py, ox + 8 + px, oy + 5 + py, Styl.CZERN);
    }

    // ------------------------------------------------------------------ przedmioty w ekwipunku
    private static final int PAMIEC = 8;
    private static final Slot[] SLOTY = new Slot[PAMIEC];
    private static final float[] ILE = new float[PAMIEC];
    private static float rx, ry, ra;
    private static Object ekran;

    public static void sloty(GuiGraphics g, Object e, Slot pod) {
        if (e != ekran) { ekran = e; ra = 0; java.util.Arrays.fill(SLOTY, null); }
        int wolne = 0; boolean jest = false;
        for (int i = 0; i < PAMIEC; i++) {
            if (SLOTY[i] == null) { ILE[i] = 0; wolne = i; continue; }
            ILE[i] = plyn(ILE[i], SLOTY[i] == pod ? 1 : 0, SLOTY[i] == pod ? 26 : 13);
            if (SLOTY[i] == pod) jest = true; else if (ILE[i] == 0) { SLOTY[i] = null; wolne = i; } else if (ILE[i] < ILE[wolne] && SLOTY[wolne] != null) wolne = i;
        }
        if (pod != null && !jest) { SLOTY[wolne] = pod; ILE[wolne] = 0; }
        if (!Moduly.NAJ_RAMKA.v) return;
        boolean ma = pod != null && pod.isHighlightable();
        if (ma && ra < .05f) { rx = pod.x; ry = pod.y; }
        if (ma) { rx = plyn(rx, pod.x, 30); ry = plyn(ry, pod.y, 30); }
        ra = plyn(ra, ma ? 1 : 0, 18);
        if (ra < .02f) return;
        int k = Styl.akcent, m = Styl.alfa(k, ra);
        float t = pl.licho.Zegar.ms() % 1400 / 1400f, puls = Mth.sin(t * Mth.TWO_PI) * .5f + .5f;
        g.pose().pushMatrix(); g.pose().translate(rx, ry);
        g.fill(0, 0, 16, 16, Styl.alfa(k, ra * (.26f + .12f * puls)));
        int o = puls > .5f ? 3 : 2;
        for (int i = 0; i < 4; i++) {
            int a = (i & 1) == 0 ? -o : 16 + o - 1, b = (i & 2) == 0 ? -o : 16 + o - 1, sx = (i & 1) == 0 ? 0 : -4, sy = (i & 2) == 0 ? 0 : -4;
            g.fill(a + sx, b, a + sx + 5, b + 1, m); g.fill(a, b + sy, a + 1, b + sy + 5, m);
        }
        g.pose().popMatrix();
    }
    public static float slot(Slot s) { for (int i = 0; i < PAMIEC; i++) if (SLOTY[i] == s) return ILE[i]; return 0; }
    /** Przedmiot rośnie i lekko się kołysze. */
    public static void urosnij(GuiGraphics g, float v, int x, int y) {
        float s = 1 + v * (Moduly.NAJ_ROZM.f() / 100 - 1), kol = Mth.sin(pl.licho.Zegar.ms() % 100_000 / 260f) * .07f * v;
        g.pose().translate(x + 8, y + 8 - v * 1.2f); g.pose().scale(s, s); g.pose().rotate(kol); g.pose().translate(-x - 8, -y - 8);
    }

    // ------------------------------------------------------------------ pasek przedmiotów
    private static float pasek = -1;
    private static long pasekOd;
    public static float pasek(int slot) {
        long n = pl.licho.Zegar.nano();
        float d = Math.clamp((n - pasekOd) / 1e9f, 0, .1f);
        pasekOd = n;
        if (pasek < 0 || Math.abs(pasek - slot) > 8.5f) return pasek = slot;
        pasek += (slot - pasek) * (1 - (float) Math.exp(-d * 34 * Moduly.NAJ_SZYB.f()));
        if (Math.abs(pasek - slot) < .01f) pasek = slot;
        return pasek;
    }
    public static float wybrany(int slot) { return pasek < 0 ? 0 : Math.max(0, 1 - Math.abs(pasek - slot)); }

    // ------------------------------------------------------------------ dymki
    private static long dymek, dymekOst;
    private static int dymekJaki;
    public static float dymek(int jaki) {
        long n = pl.licho.Zegar.nano();
        if (n - dymekOst > 120_000_000L || jaki != dymekJaki) dymek = n;
        dymekOst = n; dymekJaki = jaki;
        float t = Mth.clamp((n - dymek) / 1.3e8f * Moduly.NAJ_SZYB.f(), 0, 1), u = 1 - t;
        return 1 - u * u * u * .35f + Mth.sin(t * Mth.PI) * .045f;
    }

    // ------------------------------------------------------------------ iskry
    private static final int ISKRY = 160;
    private static final float[] X = new float[ISKRY], Y = new float[ISKRY], VX = new float[ISKRY], VY = new float[ISKRY], ZY = new float[ISKRY];
    private static final int[] KOL = new int[ISKRY];
    private static int nr, zywe;
    public static void iskry(double x, double y, int ile) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < ile; i++) {
            int j = nr++ % ISKRY;
            float a = r.nextFloat() * Mth.TWO_PI, v = 30 + r.nextFloat() * 75;
            X[j] = (float) x; Y[j] = (float) y; VX[j] = Mth.cos(a) * v; VY[j] = Mth.sin(a) * v - 25; ZY[j] = .28f + r.nextFloat() * .32f;
            KOL[j] = switch (r.nextInt(4)) { case 0 -> 0xFFFFFBE6; case 1 -> Styl.CZERN; default -> Styl.akcent; };
        }
        zywe = ISKRY;
    }
    public static void rysujIskry(GuiGraphics g) {
        if (zywe == 0) return;
        int n = 0;
        g.nextStratum();
        for (int i = 0; i < ISKRY; i++) if (ZY[i] > 0) {
            ZY[i] -= dt; VY[i] += 190 * dt; X[i] += VX[i] * dt; Y[i] += VY[i] * dt; n++;
            int p = ZY[i] > .22f ? 2 : 1, x = Math.round(X[i]), y = Math.round(Y[i]);
            g.fill(x, y, x + p, y + p, KOL[i]);
        }
        zywe = n;
    }
}
