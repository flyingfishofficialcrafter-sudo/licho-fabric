package pl.licho.bron;

import java.nio.ByteBuffer;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Smuga, która zostaje w powietrzu dokładnie tam, gdzie przeszło ostrze, wstęgi przy kręceniu, iskry i gwiazdki na stali. */
final class Ciecie {
    private static final int N = 44, POPRZEK = 4, ILE = 4, ISKRY = 150, W = 22, GWIAZDY = 4;
    private static final float ZYCIE = .21f;
    /** Broń z pikseli: smuga z równych kratek, kwadratowe iskry i gwiazdka z pikseli. */
    static boolean piksele;
    private static final int KRATKI = 6;

    private static final class Smuga { final float[] czubek = new float[(N + 1) * 3], srodek = new float[(N + 1) * 3]; long od; float start, dl, ziarno, stoi; boolean lustro; }
    private static Smuga[] SMUGI = new Smuga[ILE];
    private static int nr;
    private static float[] I = new float[ISKRY * 8];
    private static long[] KIEDY = new long[ISKRY];
    private static int ni;
    static { for (int i = 0; i < ILE; i++) SMUGI[i] = new Smuga(); }
    private Ciecie() { }

    /** Droga ostrza jest znana z góry, więc smuga wygląda tak samo przy 60 i przy 1000 FPS. */
    static void nowa(Bron b, Ruch r, long od, float skala, boolean lustro) {
        if (r.dod <= r.od) return;
        Smuga s = SMUGI[nr++ % ILE];
        s.od = od; s.start = r.od; s.dl = r.dod - r.od; s.ziarno = ThreadLocalRandom.current().nextFloat(); s.stoi = 0; s.lustro = lustro;
        Vector3f p = new Vector3f(), k = new Vector3f();
        for (int i = 0; i <= N; i++) {
            Zbrojownia.smuga(b, r, r.od + s.dl * i / N, skala, p, k);
            s.czubek[i * 3] = k.x; s.czubek[i * 3 + 1] = k.y; s.czubek[i * 3 + 2] = k.z;
            s.srodek[i * 3] = p.x; s.srodek[i * 3 + 1] = p.y; s.srodek[i * 3 + 2] = p.z;
        }
    }
    /** Ręka zahamowała na trafieniu, więc smuga czeka razem z nią. */
    static void czekaj(float ile) { SMUGI[(nr + ILE - 1) % ILE].stoi = ile; }
    static void wyczysc() { for (Smuga s : SMUGI) s.dl = 0; java.util.Arrays.fill(KIEDY, 0); java.util.Arrays.fill(G_OD, 0); }

    // ------------------------------------------------------------------ popisy
    private static final float DT = .0072f;
    private static final float[][] WST = new float[4][(W + 1) * 3];
    private static final float[] PED = new float[W + 1];
    /** Między policzone punkty drogi wchodzą po trzy dodatkowe na gładkiej krzywej. Szybki obrót nie ma wtedy kantów. */
    private static final int GESTO = 4, WG = W * GESTO;
    private static final float[][] GLADKO = new float[2][(WG + 1) * 3];
    private static final float[] PEDG = new float[WG + 1];
    private static void wygladz() {
        for (int i = 0; i < W; i++) for (int g = 0; g < GESTO; g++) {
            float u = g / (float) GESTO;
            int n = i * GESTO + g, a = Math.max(0, i - 1) * 3, b = i * 3, c = b + 3, d = Math.min(W, i + 2) * 3;
            PEDG[n] = Mth.lerp(u, PED[i], PED[i + 1]);
            for (int z = 0; z < 2; z++) for (int k = 0; k < 3; k++) GLADKO[z][n * 3 + k] = Mth.catmullrom(u, WST[z][a + k], WST[z][b + k], WST[z][c + k], WST[z][d + k]);
        }
        PEDG[WG] = PED[W];
        for (int z = 0; z < 2; z++) System.arraycopy(WST[z], W * 3, GLADKO[z], WG * 3, 3);
    }
    private static long[] G_OD = new long[GWIAZDY];
    private static float[] G_MOC = new float[GWIAZDY];
    private static int ng;
    private static float zapas;
    private static final Vector3f a = new Vector3f(), c = new Vector3f(), CZ = new Vector3f(), CZ0 = new Vector3f(), NA = new Vector3f();

    static void gwiazda(long t, float moc) { int i = ng++ % GWIAZDY; G_OD[i] = t; G_MOC[i] = moc; }

    /** Świetlna wstęga za ostrzem i za wolną rączką. Droga jest liczona z ruchu, więc nie zależy od FPS. */
    static int wstegi(ByteBuffer b, Bron br, Ruch r, float czas, float skala, boolean lustro, float moc) {
        int ile = 0;
        for (int co = 0; co < (br.model().czesci.length > 1 ? 2 : 1); co++) {
            for (int i = 0; i <= W; i++) {
                float t = Math.max(0, czas - i * DT);
                if (co == 0) Zbrojownia.smuga(br, r, t, skala, a, c); else Zbrojownia.raczka(br, r, t, skala, a, c);
                for (int k = 0; k < 3; k++) { float p = a.get(k), q = c.get(k); WST[0][i * 3 + k] = p + (q - p) * (co == 1 ? .74f : skala < .02f ? .74f : .55f); WST[1][i * 3 + k] = q; }
            }
            for (int i = 0; i <= W; i++) { int p = Math.max(0, i - 1) * 3, q = Math.min(W, i + 1) * 3; float x = WST[1][p] - WST[1][q], y = WST[1][p + 1] - WST[1][q + 1], z = WST[1][p + 2] - WST[1][q + 2]; PED[i] = Mth.clamp((Mth.sqrt(x * x + y * y + z * z) / ((q - p) / 3 * DT) - 2.6f) / 4.5f, 0, 1); }
            wygladz();
            for (int i = 0; i < WG; i++) {
                if (czas - i * DT / GESTO <= 0 || PEDG[i] <= 0 && PEDG[i + 1] <= 0) continue;
                if (piksele) {
                    if (co == 1 || PEDG[i] < .25f || (i / 3 + (int) (czas * 30)) % 2 == 0 && i > WG / 3) continue;
                    float sr = i / (float) WG;
                    if (sr > .55f) continue;
                    for (int q = 0; q < 4; q++) {
                        int n = i + (q == 1 || q == 2 ? 1 : 0); float w = q > 1 ? 1 : .86f;
                        for (int k = 0; k < 3; k++) { float x = GLADKO[0][n * 3 + k] + (GLADKO[1][n * 3 + k] - GLADKO[0][n * 3 + k]) * w; b.putFloat(k == 0 && lustro ? -x : x); }
                        b.putFloat(0).putFloat(sr < .12f ? .9f : sr < .3f ? .6f : .2f).put(bajt(.2f + sr)).put((byte) 255).put(bajt(moc)).put((byte) 0);
                    }
                    ile++;
                    continue;
                }
                for (int j = 0; j < 2; j++) { wst(b, i, j * .5f, czas, lustro, moc, co); wst(b, i + 1, j * .5f, czas, lustro, moc, co); wst(b, i + 1, j * .5f + .5f, czas, lustro, moc, co); wst(b, i, j * .5f + .5f, czas, lustro, moc, co); ile++; }
            }
        }
        return ile;
    }
    private static void wst(ByteBuffer b, int i, float v, float czas, boolean lustro, float moc, int co) {
        float wiek = i / (float) WG, w = 1 - (1 - v) * (1 - wiek * .8f);
        for (int k = 0; k < 3; k++) { float q = GLADKO[0][i * 3 + k] + (GLADKO[1][i * 3 + k] - GLADKO[0][i * 3 + k]) * w; b.putFloat(k == 0 && lustro ? -q : q); }
        b.putFloat(Math.max(0, czas - i * DT / GESTO) * .33f % 1.95f).putFloat(v).put(bajt(.10f + wiek * .9f)).put(bajt(PEDG[i] * (co == 0 ? .74f : .42f))).put(bajt(moc)).put((byte) (co * 90));
    }

    /** Żar sypiący się z rozpędzonego ostrza. */
    static void zar(Bron br, Ruch r, float t0, float t1, float skala, boolean lustro, long t) {
        if (t1 - t0 < .001f || t1 - t0 > .2f) return;
        Zbrojownia.ostrze(br, r, t0, skala, NA, CZ0); Zbrojownia.ostrze(br, r, t1, skala, NA, CZ);
        float vx = (CZ.x - CZ0.x) / (t1 - t0), vy = (CZ.y - CZ0.y) / (t1 - t0), vz = (CZ.z - CZ0.z) / (t1 - t0), v = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        zapas = Math.min(6, zapas + Mth.clamp((v - 3.5f) / 5, 0, 1) * 85 * (t1 - t0));
        ThreadLocalRandom l = ThreadLocalRandom.current();
        for (; zapas >= 1; zapas--) {
            float k = .45f + .55f * l.nextFloat(), u = l.nextFloat(), x = Mth.lerp(k, NA.x, Mth.lerp(u, CZ0.x, CZ.x)), y = Mth.lerp(k, NA.y, Mth.lerp(u, CZ0.y, CZ.y)), z = Mth.lerp(k, NA.z, Mth.lerp(u, CZ0.z, CZ.z)), s = .10f + .22f * l.nextFloat();
            iskra(t, lustro ? -x : x, y, z, (lustro ? -vx : vx) * s * k + (l.nextFloat() - .5f) * .5f, vy * s * k + (l.nextFloat() - .3f) * .6f, vz * s * k, .22f + l.nextFloat() * .38f, .0014f + l.nextFloat() * .0024f);
        }
    }
    /** Rozbryzg iskier wokół miejsca, w którym stal się zatrzasnęła. */
    static void rozbryzg(long t, Vector3f p, boolean lustro, int ile, float v) {
        ThreadLocalRandom l = ThreadLocalRandom.current();
        for (int i = 0; i < ile; i++) { float k = l.nextFloat() * Mth.TWO_PI, s = v * (.35f + .65f * l.nextFloat()); iskra(t, lustro ? -p.x : p.x, p.y, p.z, Mth.cos(k) * s, Mth.sin(k) * s + .25f, (l.nextFloat() - .3f) * .6f, .16f + l.nextFloat() * .26f, .0018f + l.nextFloat() * .0028f); }
    }
    private static void iskra(long t, float x, float y, float z, float vx, float vy, float vz, float zyje, float gr) {
        int j = ni++ % ISKRY * 8;
        KIEDY[j / 8] = t;
        I[j] = x; I[j + 1] = y; I[j + 2] = z; I[j + 3] = vx; I[j + 4] = vy; I[j + 5] = vz; I[j + 6] = zyje; I[j + 7] = gr;
    }
    /** Gwiazdki trzymają się stali: silne na czubku, słabsze przy dłoni. */
    static int gwiazdy(ByteBuffer b, long t, Vector3f nasada, Vector3f czubek, boolean lustro, float moc) {
        int ile = 0;
        for (int i = 0; i < GWIAZDY; i++) {
            float w = (t - G_OD[i]) / 1e9f / .46f;
            if (G_OD[i] == 0 || w < 0 || w >= 1) continue;
            float k = G_MOC[i] >= 1 ? .93f : .06f, r = .19f * Math.min(1.25f, .35f + G_MOC[i] * .65f), x = Mth.lerp(k, nasada.x, czubek.x) * .96f, y = Mth.lerp(k, nasada.y, czubek.y) * .96f, z = Mth.lerp(k, nasada.z, czubek.z) * .96f;
            if (lustro) x = -x;
            for (int q = 0; q < 4; q++) { float u = q == 1 || q == 2 ? 1 : 0, v = q > 1 ? 1 : 0; b.putFloat(x + (u * 2 - 1) * r).putFloat(y + (v * 2 - 1) * r).putFloat(z).putFloat(4 + u).putFloat(v).put(bajt(w)).put(bajt(Math.min(1, G_MOC[i]))).put(bajt(moc)).put((byte) 0); }
            ile++;
        }
        return ile;
    }

    /** Iskry lecą w stronę, w którą szło cięcie. */
    static void iskry(long t, float dx, float dy, boolean mocno) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < (mocno ? 24 : 14); i++) {
            int j = ni++ % ISKRY;
            KIEDY[j] = t;
            float a = (r.nextFloat() - .5f) * 1.9f, v = 1.4f + r.nextFloat() * (mocno ? 4.6f : 3.4f), c = Mth.cos(a), s = Mth.sin(a);
            I[j * 8] = (r.nextFloat() - .5f) * .10f; I[j * 8 + 1] = (r.nextFloat() - .5f) * .10f; I[j * 8 + 2] = -1.35f;
            I[j * 8 + 3] = (dx * c - dy * s) * v; I[j * 8 + 4] = (dx * s + dy * c) * v + .35f; I[j * 8 + 5] = (r.nextFloat() - .3f) * 1.2f;
            I[j * 8 + 6] = .16f + r.nextFloat() * .22f; I[j * 8 + 7] = .0028f + r.nextFloat() * .0042f;
        }
    }

    static int dopisz(ByteBuffer b, long t, float szer, float moc) {
        int ile = 0;
        for (Smuga s : SMUGI) {
            float teraz = (t - s.od) / 1e9f - s.stoi;
            if (s.dl <= 0 || teraz < s.start || teraz > s.start + s.dl + ZYCIE) continue;
            for (int i = 0; i < N; i++) {
                float t0 = s.start + s.dl * i / N, t1 = s.start + s.dl * (i + 1) / N;
                if (teraz < t0 || teraz - t1 > ZYCIE) continue;
                // ostatni kawałek kończy się dokładnie na ostrzu
                float u1 = teraz < t1 ? (teraz - s.start) / s.dl * N : i + 1;
                float w0 = (teraz - t0) / ZYCIE, w1 = Math.max(0, teraz - t1) / ZYCIE;
                if (piksele) {
                    if (teraz < t1) continue;
                    for (int j = 0; j < KRATKI; j++) {
                        float v0 = j / (float) KRATKI, v1 = (j + 1f) / KRATKI, u = (i + .5f) / N, w = (w0 + w1) / 2;
                        // Kratka gaśnie w całości, najpierw przy dłoni.
                        if (w > .12f + v1 * .62f + .26f * los(i, j)) continue;
                        kratka(b, s, i, v0, v1, w, j, szer, moc); ile++;
                    }
                    continue;
                }
                for (int j = 0; j < POPRZEK; j++) {
                    float v0 = j / (float) POPRZEK, v1 = (j + 1f) / POPRZEK;
                    pkt(b, s, i, v0, w0, szer, moc); pkt(b, s, u1, v0, w1, szer, moc); pkt(b, s, u1, v1, w1, szer, moc); pkt(b, s, i, v1, w0, szer, moc);
                    ile++;
                }
            }
        }
        for (int j = 0; j < ISKRY; j++) {
            float a = (t - KIEDY[j]) / 1e9f, zyje = I[j * 8 + 6];
            if (KIEDY[j] == 0 || a < 0 || a > zyje) continue;
            float o = 1 - a / zyje, h = (1 - (float) Math.exp(-a * 7)) / 7, vx = I[j * 8 + 3], vy = I[j * 8 + 4], vz = I[j * 8 + 5];
            float x = I[j * 8] + vx * h, y = I[j * 8 + 1] + vy * h - 1.9f * a * a, z = I[j * 8 + 2] + vz * h, g = I[j * 8 + 7] * (.4f + .6f * o);
            float px = vx, py = vy - 3.8f * a * 3, l = Mth.sqrt(px * px + py * py) + 1e-4f, d = .006f + .045f * o * o;
            px /= l; py /= l;
            if (piksele) { d = I[j * 8 + 7] * (o > .35f ? 1.7f : 1.1f); px = 1; py = 0; g = d; }
            iskra(b, x - px * d - py * g, y - py * d + px * g, z, o, moc); iskra(b, x - px * d + py * g, y - py * d - px * g, z, o, moc);
            iskra(b, x + px * d + py * g, y + py * d - px * g, z, o, moc); iskra(b, x + px * d - py * g, y + py * d + px * g, z, o, moc);
            ile++;
        }
        return ile;
    }
    private static void iskra(ByteBuffer b, float x, float y, float z, float o, float moc) { b.putFloat(x).putFloat(y).putFloat(z).putFloat(3).putFloat(0).put((byte) 0).put(bajt(o * o)).put(bajt(Math.min(1, o * 2.4f) * moc)).put((byte) 0); }
    private static float los(int a, int b) { int h = a * 73856093 ^ b * 19349663; h ^= h >>> 13; h *= 1274126177; return (h >>> 16 & 255) / 255f; }
    private static void kratka(ByteBuffer b, Smuga s, int i, float v0, float v1, float wiek, int nrKratki, float szer, float moc) {
        for (int q = 0; q < 4; q++) {
            float u = i + (q == 1 || q == 2 ? 1 : 0), v = q > 1 ? v1 : v0;
            int a = Math.min((int) u, N - 1);
            float f = u - a, g = (float) Math.pow(Mth.sin(Mth.PI * (float) Math.pow(u / N, .85)), .7) * szer, w = 1 - (1 - v) * g;
            for (int k = 0; k < 3; k++) {
                float cz = s.czubek[a * 3 + k] + (s.czubek[a * 3 + 3 + k] - s.czubek[a * 3 + k]) * f, sr = s.srodek[a * 3 + k] + (s.srodek[a * 3 + 3 + k] - s.srodek[a * 3 + k]) * f, x = sr + (cz - sr) * w;
                b.putFloat(k == 0 && s.lustro ? -x : x);
            }
            b.putFloat(0).putFloat((nrKratki + .5f) / KRATKI).put(bajt(wiek)).put((byte) 255).put(bajt(moc)).put((byte) 0);
        }
    }
    private static byte bajt(float v) { return (byte) Math.round(Mth.clamp(v, 0, 1) * 255); }

    private static void pkt(ByteBuffer b, Smuga s, float i, float v, float wiek, float szer, float moc) {
        int a = Math.min((int) i, N - 1);
        float f = i - a, u = i / N;
        // półksiężyc: ostry na końcach, najszerszy tuż za połową
        float g = (float) Math.pow(Mth.sin(Mth.PI * (float) Math.pow(u, .85)), .7) * szer, w = 1 - (1 - v) * g + .035f * g;
        for (int k = 0; k < 3; k++) {
            float cz = s.czubek[a * 3 + k] + (s.czubek[a * 3 + 3 + k] - s.czubek[a * 3 + k]) * f, sr = s.srodek[a * 3 + k] + (s.srodek[a * 3 + 3 + k] - s.srodek[a * 3 + k]) * f, q = sr + (cz - sr) * w;
            b.putFloat(k == 0 && s.lustro ? -q : q);
        }
        b.putFloat(u).putFloat(v).put(bajt(wiek)).put(bajt(Math.min(1, g * 3))).put(bajt(moc)).put(bajt(s.ziarno));
    }
}
