package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Świecące drobinki i krótkie błyski. Stała liczba miejsc, bez tworzenia obiektów. */
final class Iskry {
    private static final int N = 700;
    private static double[] x = new double[N], y = new double[N], z = new double[N];
    private static float[] vx = new float[N], vy = new float[N], vz = new float[N], zy = new float[N], mx = new float[N], roz = new float[N], graw = new float[N], kat = new float[N], par = new float[N];
    private static int[] rodz = new int[N], kol = new int[N], kol2 = new int[N];
    private static int ile;
    private static long ziarno = 7;
    private Iskry() { }
    static boolean jest() { return ile > 0; }
    static void wyczysc() { ile = 0; }
    static float los() { ziarno ^= ziarno << 13; ziarno ^= ziarno >>> 7; ziarno ^= ziarno << 17; return (ziarno >>> 40) / 16777216f; }

    static void dodaj(int r, double px, double py, double pz, float wx, float wy, float wz, float zycie, float rozmiar, float g, int k, int k2) { dodaj(r, px, py, pz, wx, wy, wz, zycie, rozmiar, g, los() * Mth.TWO_PI, k, k2); }
    static void dodaj(int r, double px, double py, double pz, float wx, float wy, float wz, float zycie, float rozmiar, float g, float obrot, int k, int k2) {
        int i = ile < N ? ile++ : (int) (los() * N);
        rodz[i] = r; x[i] = px; y[i] = py; z[i] = pz; vx[i] = wx; vy[i] = wy; vz[i] = wz; zy[i] = mx[i] = zycie; roz[i] = rozmiar; graw[i] = g; kat[i] = obrot; par[i] = los(); kol[i] = k; kol2[i] = k2;
    }

    static void dodaj(float dt) {
        float op = (float) Math.exp(-dt * 1.6);
        for (int i = 0; i < ile; i++) {
            zy[i] -= dt;
            if (zy[i] <= 0) {
                int o = --ile;
                x[i] = x[o]; y[i] = y[o]; z[i] = z[o]; vx[i] = vx[o]; vy[i] = vy[o]; vz[i] = vz[o]; zy[i] = zy[o]; mx[i] = mx[o]; roz[i] = roz[o]; graw[i] = graw[o]; kat[i] = kat[o]; par[i] = par[o]; rodz[i] = rodz[o]; kol[i] = kol[o]; kol2[i] = kol2[o];
                i--; continue;
            }
            vx[i] *= op; vz[i] *= op; vy[i] = vy[i] * op - graw[i] * dt;
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; z[i] += vz[i] * dt;
            float u = 1 - zy[i] / mx[i];
            int r = rodz[i];
            if (r >= 49 && Moduly.EFEKTY_PIKS.v) { farba(r, (int) (par[i] * 1023), kol[i], kol2[i]); float o = kat[i] / Mth.TWO_PI; obrazek((float) (x[i] - kx), (float) (y[i] - ky), (float) (z[i] - kz), roz[i], 0, u, o - (float) Math.floor(o)); continue; }
            if (r >= 49) { farba(r, (int) (par[i] * 1023), kol[i], kol2[i]); obrazek((float) (x[i] - kx), (float) (y[i] - ky), (float) (z[i] - kz), roz[i], r == 49 ? roz[i] : roz[i], kat[i], u, 0); continue; }
            // iskra tuż przed oczami byłaby wielką białą plamą i zasłaniała przeciwnika
            double ox = x[i] - kx, oy = y[i] - ky, oz = z[i] - kz;
            float bliz = Mth.clamp(((float) Math.sqrt(ox * ox + oy * oy + oz * oz) - .7f) / 1.5f, 0, 1);
            if (bliz <= 0) continue;
            float a = bliz * Math.min(1, (1 - u) * 2.2f) * Math.min(1, u * 12), mig = r == 41 ? .55f + .45f * Mth.sin(czas * 14 + par[i] * 40) : 1;
            farba(r, (int) (par[i] * 1023), Styl.alfa(kol[i], a * mig), kol2[i]);
            if (r == 40 && Moduly.EFEKTY_PIKS.v) { // kwadracik i dwa mniejsze, które za nim nie nadążają
                float m = roz[i] * (1.9f - 1.1f * u), v = Mth.sqrt(vx[i] * vx[i] + vy[i] * vy[i] + vz[i] * vz[i]), o = v < .2f ? 0 : Math.min(.035f, m * 2.1f / v);
                for (int j = 0; j < (o == 0 ? 1 : 3); j++) obrazek((float) (x[i] - kx) - vx[i] * o * j, (float) (y[i] - ky) - vy[i] * o * j, (float) (z[i] - kz) - vz[i] * o * j, m * (1 - .3f * j), 0, 0, 0);
                continue;
            }
            if (r == 40) { // iskra ciągnie się w stronę, w którą leci
                float ex = vx[i] * prawo.x + vy[i] * prawo.y + vz[i] * prawo.z, ey = vx[i] * gora.x + vy[i] * gora.y + vz[i] * gora.z, v = Mth.sqrt(ex * ex + ey * ey), m = roz[i] * (1 - .4f * u);
                obrazek((float) (x[i] - kx), (float) (y[i] - ky), (float) (z[i] - kz), m * (2.4f + Math.min(7, v * 1.5f)), m * (2.4f - Math.min(1.1f, v * .3f)), v < .05f ? 0 : (float) Mth.atan2(ey, ex), 0, 0); continue;
            }
            obrazek((float) (x[i] - kx), (float) (y[i] - ky), (float) (z[i] - kz), roz[i] * (r == 40 ? 2.4f : 1.6f) * (1 - .4f * u), r == 41 || Moduly.EFEKTY_PIKS.v ? kat[i] * (Moduly.EFEKTY_PIKS.v ? 0 : .1f) : kat[i] + u * 3, 0, .5f + .5f * Mth.sin(czas * 6 + par[i] * 30));
        }
    }
}
