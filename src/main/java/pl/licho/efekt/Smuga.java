package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Smuga za biegnącą postacią. Droga jest wygładzona, a jej wygląd rysuje shader. */
final class Smuga {
    static final int CIECIE = 0, TUSZ = 1, JEDWAB = 2, HELISA = 3, PIORUN = 4, KOMETA = 5, OGIEN = 6, GWIAZDY = 7, ENERGIA = 8;
    private static final int N = 256;
    private static double[] sx = new double[N], sy = new double[N], sz = new double[N], su = new double[N];
    private static long[] st = new long[N];
    private static int pocz, ile, ziarno;
    private static float iskry;
    private static final double[] px = new double[N + 1], py = new double[N + 1], pz = new double[N + 1], pu = new double[N + 1];
    private static final float[] pw = new float[N + 1];
    private Smuga() { }

    static void wyczysc() { ile = 0; }

    static void dodaj(LocalPlayer p, float pt, long t, boolean pierwsza) {
        boolean moze = !p.isSpectator() && !p.isInvisible() && !p.isSleeping() && (!Moduly.SLAD_BIEG.v || p.isSprinting() || p.isFallFlying() || ile > 0 && t - st[(pocz + ile - 1) % N] < 90);
        dodaj(Mth.lerp(pt, p.xo, p.getX()), Mth.lerp(pt, p.yo, p.getY()), Mth.lerp(pt, p.zo, p.getZ()), p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo, moze, t, pierwsza);
    }
    /** vx, vy, vz: o ile postać przesuwa się przez jeden takt gry. */
    static void dodaj(double x, double y, double z, double vx, double vy, double vz, boolean moze, long t, boolean pierwsza) {
        long zycie = (long) (Moduly.SLAD_CZAS.v * 1000);
        while (ile > 0 && t - st[pocz] > zycie) { pocz = (pocz + 1) % N; ile--; }
        double d = 9;
        if (ile > 0) {
            int o = (pocz + ile - 1) % N;
            d = Math.sqrt((x - sx[o]) * (x - sx[o]) + (y - sy[o]) * (y - sy[o]) + (z - sz[o]) * (z - sz[o]));
            if (d > 10) ile = 0;
        }
        if (moze && (ile == 0 || d > .22)) {
            if (ile == 0) ziarno = (int) (t % 911);
            if (ile == N) { pocz = (pocz + 1) % N; ile--; }
            int i = (pocz + ile) % N, o = (i + N - 1) % N;
            sx[i] = x; sy[i] = y; sz[i] = z; st[i] = t; su[i] = ile == 0 ? 0 : su[o] + d; ile++;
        }
        if (ile < 2 || pierwsza && !Moduly.SLAD_1OS.v) return;

        // punkty od postaci w tył; pierwszy to miejsce, w którym postać jest teraz
        int n = 0;
        int ost = (pocz + ile - 1) % N;
        if (moze && t - st[ost] < 250) { px[0] = x; py[0] = y; pz[0] = z; pu[0] = su[ost] + d; pw[0] = 0; n = 1; }
        for (int k = ile - 1; k >= 0; k--) { int i = (pocz + k) % N; if (n > 0 && k == ile - 1 && d < .04) continue; px[n] = sx[i]; py[n] = sy[i]; pz[n] = sz[i]; pu[n] = su[i]; pw[n++] = Math.min(1, (t - st[i]) / (float) zycie); }
        if (n < 2) return;
        boolean prad = Energia.smuga();
        int styl = prad ? ENERGIA : Moduly.SLAD_KSZT.v, kol = prad ? Energia.kolor() : Moduly.SLAD_KOL.kolor(), dr = prad ? Energia.drugiKolor() : drugi(Moduly.SLAD_KOL2_WL, Moduly.SLAD_KOL2, kol);
        float sz = Moduly.SLAD_SZER.f(), wy = Moduly.SLAD_WYS.f(), jas = Moduly.SLAD_JASN.f() / 100;
        kol = Styl.alfa(0xFF000000 | kol, jas);
        // z własnych oczu smuga zaczyna się dopiero kawałek za plecami
        float omin = pierwsza ? 1.1f : 0;
        if (styl == JEDWAB) for (int k = 0; k < Moduly.SLAD_ILE.i(); k++) jedwab(n, k, sz, wy, omin, kol, dr);
        else {
            farba(styl + 1, ziarno, kol, dr);
            int m = gladko(n, omin);
            float sk = switch (styl) { case CIECIE -> .55f; case TUSZ -> .46f; case HELISA -> .52f; case PIORUN -> .75f; case KOMETA -> .55f; case OGIEN -> .62f; case ENERGIA -> .72f; default -> .52f; } * sz;
            for (int i = 0; i < m; i++) {
                float w = W[i], poczatek = Mth.clamp(i / 5f, 0, 1), start = .35f + .65f * poczatek * (2 - poczatek);
                Y[i] += styl == OGIEN ? sk * .8f : wy;
                S[i] = sk * start * switch (styl) { case CIECIE -> 1 - .35f * w; case TUSZ -> (float) Math.sqrt(1 - w * .85f); case OGIEN -> 1 - .45f * w; default -> 1; };
            }
            if (styl == OGIEN) { ogien(m); wstega(m, 0); }
            else { doKamery(m); wstega(m, 0); }
        }
        iskry(vx, vy, vz, styl, x, y, z, d, wy, sz, kol, dr);
    }

    /** Droga po gładkiej krzywej (Catmull-Rom), po trzy punkty na próbkę. */
    private static int gladko(int n, float omin) {
        int m = 0;
        double od = pu[0] - omin;
        for (int i = 0; i < n - 1 && m < PKT - 4; i++) {
            int a = Math.max(0, i - 1), b = i + 1, c = Math.min(n - 1, i + 2);
            for (int k = 0; k < 3; k++) {
                double f = k / 3.0, u = pu[i] + (pu[b] - pu[i]) * f;
                if (u > od) continue;
                X[m] = (float) (kr(px[a], px[i], px[b], px[c], f) - kx); Y[m] = (float) (kr(py[a], py[i], py[b], py[c], f) - ky); Z[m] = (float) (kr(pz[a], pz[i], pz[b], pz[c], f) - kz);
                U[m] = (float) (u % 4096); W[m] = (float) Mth.lerp(f, pw[i], pw[b]); m++;
            }
        }
        return m;
    }
    private static double kr(double a, double b, double c, double d, double f) { return .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f); }

    /** Płomień stoi pionowo, ale skręca się lekko do patrzącego, żeby zza pleców nie był kreską. */
    private static void ogien(int m) {
        doKamery(m);
        for (int i = 0; i < m; i++) {
            float x = BX[i], y = BY[i], z = BZ[i];
            if (y < 0) { x = -x; y = -y; z = -z; }
            y += .55f;
            float d = Mth.sqrt(x * x + y * y + z * z);
            BX[i] = x / d; BY[i] = y / d; BZ[i] = z / d;
        }
    }

    /** Jedwabne wstęgi lecą od bioder, falują i powoli się skręcają. */
    private static void jedwab(int n, int k, float sz, float wy, float omin, int kol, int dr) {
        int m = gladko(n, omin), ileW = Moduly.SLAD_ILE.i();
        farba(3, ziarno + k * 37, k % 2 == 0 ? kol : Styl.miks(kol, dr | 0xFF000000, .55f) & 0xFFFFFF | kol & 0xFF000000, dr);
        float bok = ileW == 1 ? 0 : (k / (ileW - 1f) - .5f) * .75f;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1), b = Math.min(m - 1, i + 1);
            float tx = X[b] - X[a], tz = Z[b] - Z[a], d = Math.max(1e-4f, Mth.sqrt(tx * tx + tz * tz)), lx = -tz / d, lz = tx / d, w = W[i], u = U[i], luz = Math.min(1, w * 3.5f);
            float fala = Mth.sin(u * 1.25f + k * 2.1f - czas * 2.6f) * .30f * luz, fg = Mth.sin(u * .95f + k * 1.3f - czas * 2.1f) * .26f * luz, f = Mth.sin(u * .55f + k * 1.9f - czas * 1.2f) * 1.15f * luz + (k % 2 == 0 ? .35f : -.35f);
            BX[i] = lx * Mth.sin(f); BY[i] = Mth.cos(f); BZ[i] = lz * Mth.sin(f);
            S[i] = .15f * sz * (.35f + .65f * Math.min(1, i / 6f)) * (1 - .55f * w);
            SX[i] = X[i] + lx * (bok + fala); SY[i] = Y[i] + wy + fg - w * .25f; SZ[i] = Z[i] + lz * (bok + fala);
        }
        System.arraycopy(SX, 0, X, 0, m); System.arraycopy(SY, 0, Y, 0, m); System.arraycopy(SZ, 0, Z, 0, m);
        wstega(m, 0);
    }
    private static final float[] SX = new float[PKT], SY = new float[PKT], SZ = new float[PKT];

    private static void iskry(double vx, double vy, double vz, int styl, double x, double y, double z, double d, float wy, float sz, int kol, int dr) {
        if (!Moduly.SLAD_ISKRY.v || d < .02 || d > 4) return;
        double v = Math.hypot(vx, vz) + Math.abs(vy) * .5;
        if (v < .1) return;
        iskry += Math.min(.05f, 1f / Math.max(20, net.minecraft.client.Minecraft.getInstance().getFps())) * (styl == TUSZ ? 16 : styl == OGIEN || styl == KOMETA ? 46 : 26) * Moduly.EFEKTY_ILE.f() / 100;
        while (iskry >= 1) {
            iskry--;
            float a = Iskry.los() * Mth.TWO_PI, r = Iskry.los() * .3f * sz;
            float dx = (float) vx * 20, dz = (float) vz * 20;
            Iskry.dodaj(styl == JEDWAB ? 40 : styl == GWIAZDY || styl == HELISA ? 41 : 40, x + Mth.cos(a) * r, y + wy * (styl == OGIEN ? .3 : 1) + (Iskry.los() - .5) * .9 * sz, z + Mth.sin(a) * r, dx * .25f + (Iskry.los() - .5f) * 1.2f, (Iskry.los() - .2f) * 1.1f, dz * .25f + (Iskry.los() - .5f) * 1.2f, .5f + Iskry.los() * .8f, (styl == GWIAZDY || styl == HELISA ? .10f : .045f) * (.6f + Iskry.los() * .8f), styl == OGIEN || styl == KOMETA ? -1.6f : .8f, kol, dr);
        }
    }
}
