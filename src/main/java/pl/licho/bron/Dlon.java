package pl.licho.bron;

import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Dłoń gracza w jego skórce, zaciśnięta na rękojeści. Kanciasta jak w Minecrafcie, ale z prawdziwą budową:
 * grzbiet dłoni z boku rękojeści, palce owinięte z przodu, kciuk domyka chwyt z drugiej strony, nadgarstek przechodzi płynnie w rękę.
 * Osie dłoni: x od łokcia do rękojeści, y wzdłuż rękojeści, z na zewnątrz (grzbiet dłoni).
 */
final class Dlon {
    /** Bok jednego piksela skórki w kratkach. */
    static final float P = .0315f;
    /** Największa liczba czworokątów. */
    static final int NAJWIECEJ = 420;
    /** Punkty poza ekranem, z których wychodzi ręka: zwykle i przy dłoni otwartej za bronią. */
    private static final Vector3f LOKIEC = new Vector3f(.72f, -1.05f, -.14f), LOKIEC_BOK = new Vector3f(1.02f, -.84f, -.60f), L = new Vector3f();
    private static final float[] PALEC_Y = {1.44f, .48f, -.48f, -1.40f}, PALEC_DL = {.95f, 1.03f, .96f, .80f}, PALEC_SZ = {.90f, .92f, .90f, .80f};
    /** Palce puszczają po kolei od małego, a wskazujący z kciukiem trzymają do końca. */
    private static final float[] LUZ = {.45f, .26f, .10f, 0}, OTWARTY = {.16f, .60f, .84f, .94f};
    private static final Matrix4f S = new Matrix4f();
    private static final Vector3f x = new Vector3f(), y = new Vector3f(), z = new Vector3f(), d = new Vector3f(), t = new Vector3f(), O = new Vector3f(), e1 = new Vector3f(), e2 = new Vector3f(), e3 = new Vector3f(), e4 = new Vector3f(), n = new Vector3f(), s = new Vector3f();
    private static final float[][] A = new float[8][3], B = new float[8][3];
    private static final float[] SA = new float[3], SB = new float[3];
    private static ByteBuffer b;
    static int ile;
    private Dlon() { }

    /**
     * g: dłoń przed okiem gracza (bez skali). gx, gz: pół grubości rękojeści. bok, gx1: przesunięcie i grubość tej części, którą trzyma się przy kręceniu.
     * otw: 0 pięść, 1 trzyma kciuk i wskazujący, 2 dłoń puszcza broń. plasko: wnętrze dłoni zwrócone do gracza, broń przed nią.
     */
    static int zbuduj(ByteBuffer cel, Matrix4f g, float gx, float gz, float bok, float gx1, float otw, float plasko, boolean waska, boolean rekaw, boolean lustro) {
        b = cel; ile = 0;
        float o1 = Math.min(otw, 1), o2 = Math.max(0, otw - 1);
        gx += (gx1 - gx) * plasko;
        g.transformPosition(bok * plasko, 0, 0, O);
        g.transformDirection(0, 1, 0, y);
        LOKIEC.lerp(LOKIEC_BOK, plasko, L);
        d.set(L).sub(O).normalize();
        // Przegub nie łamie się: dłoń obraca się na rękojeści tak, żeby patrzeć od łokcia.
        x.set(d).fma(-d.dot(y), y);
        g.transformDirection(-1, 0, 0, t);
        x.fma(.18f, t).negate().normalize();
        if (plasko > 0) {
            // Płaska strona broni patrzy na gracza, a wnętrze dłoni jest tuż za nią.
            g.transformDirection(0, 0, 1, t);
            if (t.z > 0) t.negate();
            y.cross(t, n);
            x.lerp(n, plasko).normalize();
        }
        x.cross(y, z).normalize();
        O.fma(o2 * P * .5f, z);
        S.identity().m00(x.x).m01(x.y).m02(x.z).m10(y.x).m11(y.y).m12(y.z).m20(z.x).m21(z.y).m22(z.z).m30(O.x).m31(O.y).m32(O.z);
        // Przekrój rękojeści widziany od strony dłoni: palce owijają się dokładnie na niej.
        g.transformDirection(1, 0, 0, t); wxx = t.dot(x) / gx; wxz = t.dot(z) / gx;
        g.transformDirection(0, 0, 1, t); wzx = t.dot(x) / gz; wzz = t.dot(z) / gz;
        if (lustro) S.scaleLocal(-1, 1, 1);

        int ux = lustro ? 32 : 40, uy = lustro ? 48 : 16, w = waska ? 3 : 4;
        int zew = lustro ? ux + 4 + w : ux, przod = ux + 4, wew = lustro ? ux : ux + 4 + w, tyl = ux + 8 + w, kr = lustro ? 1 : -1, z0 = lustro ? 0 : 3, w0 = lustro ? 3 : 0;
        float hz = grub(0, 1), hx = grub(-1, 0), gp = .40f * P, sr = 0;
        float[] otwarcie = OTW;
        for (int i = 0; i < 4; i++) { float u = Math.clamp((o1 - LUZ[i]) / .55f, 0, 1); u = u * u * (3 - 2 * u) * OTWARTY[i]; otwarcie[i] = u + (.96f - u) * o2; sr += otwarcie[i] / 4; }

        // ---------------------------------------------------------------- palce
        float th = 38 * RAD, r0 = grub(sin(th), cos(th)) + gp, k0x = r0 * sin(th), k0z = r0 * cos(th);
        for (int i = 0; i < 4; i++) {
            float o = otwarcie[i], jx = k0x + (1.05f * P - k0x) * o, jz = k0z + (hz + .75f * P - k0z) * o, a0 = th, px = k0x, pz = k0z;
            float yy = PALEC_Y[i] * P, sz = PALEC_SZ[i] * P / 2, gr = .41f * P * (i == 3 ? .9f : 1);
            for (int j = 0; j < 3; j++) {
                float dl = PALEC_DL[i] * P * (j == 0 ? 1.62f : j == 1 ? 1.16f : .92f), lo = a0, hi = a0 + 2.6f;
                for (int q = 0; q < 14; q++) { float m = (lo + hi) / 2, r = grub(sin(m), cos(m)) + gp, ex = r * sin(m) - px, ez = r * cos(m) - pz; if (ex * ex + ez * ez < dl * dl) lo = m; else hi = m; }
                float r = grub(sin(lo), cos(lo)) + gp, nx = r * sin(lo), nz = r * cos(lo), zam = (float) Math.atan2(-(nz - pz), nx - px);
                if (zam < -.6f) zam += 2 * (float) Math.PI;
                KAT[j + 1] = zam + ((8 + 13 * j + 4 * i) * RAD - zam) * o; DL[j] = dl;
                a0 = lo; px = nx; pz = nz;
            }
            KAT[0] = KAT[1] * .45f; KAT[4] = KAT[3];
            // Kilka stopni rozstawu, żeby otwarta dłoń nie była grabiami.
            float roz = (1.5f - i) * .10f * o;
            float cx = jx - .55f * P * cos(KAT[0]), cz = jz + .55f * P * sin(KAT[0]), cy = yy;
            int kz = zew + z0 + kr * i, kw = wew + w0 - kr * i;
            kz = Math.min(kz, zew + 3); kw = Math.min(kw, wew + 3);
            pierscien(A, SA, cx, cy, cz, KAT[0], 0, sz * .98f, gr, .15f * P);
            for (int j = 0; j < 4; j++) {
                float kt = KAT[j], lg = j == 0 ? .55f * P : DL[j - 1], mit = j == 3 ? KAT[3] : (KAT[j] + KAT[j + 1]) / 2, sk = j == 3 ? 1 : 1 / Math.max(.72f, cos((KAT[j + 1] - KAT[j]) / 2)), zw = 1 - .05f * j;
                cx += lg * cos(kt); cz -= lg * sin(kt); cy += lg * roz * (j == 0 ? .3f : 1);
                pierscien(B, SB, cx, cy, cz, mit, 0, sz * zw, gr * zw * sk, .15f * P);
                int pu = j < 2 ? kz : kw, pv = j < 3 ? uy + 15 : uy + 14;
                float ci = j == 0 ? .78f : 1, cj = 1;
                pas(ci, cj, i == 0 ? .80f : .46f, i == 3 ? .74f : .46f, .55f, pu, pv);
                zamien();
            }
            pierscien(B, SB, cx + .17f * P * cos(KAT[3]), cy, cz - .17f * P * sin(KAT[3]), KAT[3], 0, sz * .60f, gr * .55f, .10f * P);
            pas(1, .95f, .8f, .7f, .7f, kw, uy + 14); zamien(); denko(.95f, kw, uy + 14);
        }

        // ---------------------------------------------------------------- śródręcze i nadgarstek
        float kx = k0x + (1.05f * P - k0x) * sr, kz = k0z + (hz + .75f * P - k0z) * sr, nx = Math.min(-hx - 1.15f * P, kx - 2.5f * P), nz = hz + .62f * P;
        pierscien(A, SA, nx, 0, nz, 0, 0, 1.62f * P, 1.02f * P, .34f * P);
        float mx = (kx + nx) * .5f + .1f * P, mz = hz + .80f * P;
        pierscien(B, SB, mx, .02f * P, mz, .06f, 0, 1.86f * P, .78f * P, .30f * P);
        grzbiet(zew, wew, przod, tyl, uy + 12, uy + 13.6f, lustro, .92f, 1);
        zamien();
        pierscien(B, SB, kx - .25f * P, .02f * P, kz + .10f * P, .22f * (1 - sr), 0, 1.86f * P, .50f * P, .26f * P);
        grzbiet(zew, wew, przod, tyl, uy + 13.6f, uy + 15, lustro, 1, .80f);
        zamien(); denko(.55f, zew + 1, uy + 15);

        // ---------------------------------------------------------------- kciuk: domyka chwyt na palcach, przy otwartej dłoni odchyla się w górę
        float pr = grub(-.6f, -.8f), kc = .52f * P;
        TX[0] = nx + .75f * P; TY[0] = .72f * P; TZ[0] = hz + .30f * P;
        biegun(1, 262 * RAD, .70f * P, 1.18f * P); biegun(2, 214 * RAD, 1.24f * P, 1.16f * P); biegun(3, 168 * RAD, 1.22f * P, .62f * P);
        if (plasko > 0) for (int i = 1; i < 4; i++) {
            // Broń trzyma kciuk od przodu: leży wprost na rączce.
            float a = (i == 1 ? 258 : i == 2 ? 212 : 164) * RAD, r = grub(sin(a), cos(a)) + kc * (i == 1 ? 1.35f : 1.02f);
            TX[i] += (r * sin(a) - TX[i]) * plasko; TZ[i] += (r * cos(a) - TZ[i]) * plasko; TY[i] += ((i == 1 ? 1.35f : i == 2 ? 1.62f : 1.75f) * P - TY[i]) * plasko;
        }
        if (o2 > 0) { otw(1, -1.55f, 1.62f, .30f, o2); otw(2, -.95f, 2.72f, -.10f, o2); otw(3, -.30f, 3.62f, -.34f, o2); TZ[1] += hz * o2; TZ[2] += hz * o2; TZ[3] += hz * o2; }
        int tk = przod + (lustro ? 2 : 1);
        for (int i = 0; i < 4; i++) {
            int a = Math.max(0, i - 1), c = Math.min(3, i + 1);
            d.set(TX[c] - TX[a], TY[c] - TY[a], TZ[c] - TZ[a]).normalize();
            s.set(TX[i], 0, TZ[i]); if (s.lengthSquared() < 1e-8f) s.set(0, 0, -1);
            // przy otwartym kciuku jego płaska strona patrzy na wnętrze dłoni
            t.set(0, 0, -1); s.normalize().lerp(t, o2);
            s.fma(-s.dot(d), d).normalize(); d.cross(s, t);
            float a1 = (i == 0 ? .82f : i == 1 ? .62f : i == 2 ? .55f : .46f) * P, a2 = (i == 0 ? .66f : i == 1 ? .54f : i == 2 ? .47f : .38f) * P;
            krag(i == 0 ? A : B, i == 0 ? SA : SB, TX[i], TY[i], TZ[i], t, s, a1, a2, .17f * P);
            if (i > 0) { pas(i == 1 ? .74f : 1, 1, .74f, .70f, .5f, tk, uy + 12 + i); zamien(); }
        }
        krag(B, SB, TX[3] + d.x * .20f * P, TY[3] + d.y * .20f * P, TZ[3] + d.z * .20f * P, t, s, .27f * P, .20f * P, .08f * P);
        pas(1, .95f, .8f, .8f, .7f, tk, uy + 15); zamien(); denko(.95f, tk, uy + 15);

        // ---------------------------------------------------------------- przedramię
        t.set(nx, 0, nz); S.transformPosition(t, e1);
        d.set(L); if (lustro) d.x = -d.x;
        d.sub(e1);
        // kierunek ręki w osiach dłoni
        S.invert(M).transformDirection(d).normalize();
        s.set(0, 0, 1).fma(-s.dot(d), d).normalize(); s.cross(d, n);
        if (n.y < 0) n.negate();
        for (int war = 0; war < (rekaw ? 2 : 1); war++) {
            float wiecej = war * .27f * P, hy = 2 * P + wiecej, hw = w * P / 2 + wiecej;
            int du = war == 0 ? 0 : 64 + (lustro ? 16 : 0), dv = war == 0 || lustro ? 0 : 16;
            t.set(-1, 0, 0).lerp(d, .5f).normalize(); e2.set(0, 0, 1).fma(-t.z, t).normalize(); t.cross(e2, e3); if (e3.y < 0) e3.negate();
            pierscien(A, SA, nx, 0, nz, 0, 0, 1.62f * P + wiecej, 1.02f * P + wiecej, .34f * P);
            krag(B, SB, nx + t.x * .8f * P, t.y * .8f * P, nz + t.z * .8f * P, e3, e2, 1.74f * P + wiecej, 1.24f * P + wiecej, .32f * P);
            rura(zew + du, wew + du, przod + du, tyl + du, uy + dv + 12, uy + dv + 11.3f, w, lustro, war == 0 ? .86f : .95f, .92f); zamien();
            krag(B, SB, nx + t.x * .8f * P + d.x * 1.5f * P, t.y * .8f * P + d.y * 1.5f * P, nz + t.z * .8f * P + d.z * 1.5f * P, n, s, hy, hw, .24f * P);
            rura(zew + du, wew + du, przod + du, tyl + du, uy + dv + 11.3f, uy + dv + 9.8f, w, lustro, .92f, 1); zamien();
            // Przy łokciu skórka ma już rękaw koszulki, więc dalej ciągnie się ostatni wiersz przedramienia.
            krag(B, SB, nx + t.x * .8f * P + d.x * 6.3f * P, t.y * .8f * P + d.y * 6.3f * P, nz + t.z * .8f * P + d.z * 6.3f * P, n, s, hy, hw, .24f * P);
            rura(zew + du, wew + du, przod + du, tyl + du, uy + dv + 9.8f, uy + dv + 5, w, lustro, 1, 1); zamien();
            krag(B, SB, nx + t.x * .8f * P + d.x * 44 * P, t.y * .8f * P + d.y * 44 * P, nz + t.z * .8f * P + d.z * 44 * P, n, s, hy, hw, .24f * P);
            rura(zew + du, wew + du, przod + du, tyl + du, uy + dv + 5.8f, uy + dv + 5.2f, w, lustro, 1, 1);
        }
        return ile;
    }

    // ------------------------------------------------------------------ rachunki
    private static final float RAD = (float) (Math.PI / 180);
    private static final float[] KAT = new float[5], DL = new float[3], OTW = new float[4], TX = new float[4], TY = new float[4], TZ = new float[4];
    private static final Matrix4f M = new Matrix4f();
    private static float wxx, wxz, wzx, wzz;
    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    /** Jak daleko od środka rękojeści jest jej powierzchnia w danym kierunku. */
    private static float grub(float kx, float kz) { float a = kx * wxx + kz * wxz, c = kx * wzx + kz * wzz; return 1 / (float) Math.sqrt(a * a + c * c); }
    private static void biegun(int i, float a, float odl, float yy) { float r = grub(sin(a), cos(a)) + odl; TX[i] = r * sin(a); TZ[i] = r * cos(a); TY[i] = yy; }
    private static void otw(int i, float ax, float ay, float az, float u) { TX[i] += (ax * P - TX[i]) * u; TY[i] += (ay * P - TY[i]) * u; TZ[i] += (az * P - TZ[i]) * u; }

    // ------------------------------------------------------------------ bryły ze ściętymi krawędziami
    /** Przekrój palca lub dłoni: kąt mówi, dokąd idzie palec w płaszczyźnie prostopadłej do rękojeści. */
    private static void pierscien(float[][] r, float[] sro, float cx, float cy, float cz, float kat, float nic, float hy, float hg, float f) { e1.set(0, 1, 0); e4.set(sin(kat), 0, cos(kat)); krag(r, sro, cx, cy, cz, e1, e4, hy, hg, f); }
    private static void krag(float[][] r, float[] sro, float cx, float cy, float cz, Vector3f u, Vector3f v, float a, float c, float f) {
        f = Math.min(f, Math.min(a, c) * .7f);
        sro[0] = cx; sro[1] = cy; sro[2] = cz;
        for (int i = 0; i < 8; i++) {
            float p = (i == 0 || i == 5 ? a - f : i == 1 || i == 4 ? f - a : i == 2 || i == 3 ? -a : a), q = (i < 2 ? c : i == 2 || i == 7 ? c - f : i == 3 || i == 6 ? f - c : -c);
            r[i][0] = cx + u.x * p + v.x * q; r[i][1] = cy + u.y * p + v.y * q; r[i][2] = cz + u.z * p + v.z * q;
        }
    }
    private static void zamien() { for (int i = 0; i < 8; i++) System.arraycopy(B[i], 0, A[i], 0, 3); System.arraycopy(SB, 0, SA, 0, 3); }
    /** Odcinek jednego koloru. Cienie: ca, cb wzdłuż, cg od strony kciuka, cd od strony małego palca, cw od środka. */
    private static void pas(float ca, float cb, float cg, float cd, float cw, int pu, int pv) {
        float u0 = (pu + .1f) / 64, u1 = (pu + .9f) / 64, v0 = (pv + .1f) / 64, v1 = (pv + .9f) / 64;
        for (int i = 0; i < 8; i++) { float c = i == 0 ? 1 : i == 1 ? (1 + cd) / 2 : i == 2 ? cd : i == 6 ? cg : i == 7 ? (1 + cg) / 2 : cw; sciana(i, c * ca, c * cb, u0, u1, v0, v1); }
    }
    /** Dłoń: na grzbiecie i w środku widać po kilka pikseli skórki. */
    private static void grzbiet(int zew, int wew, int przod, int tyl, float va, float vb, boolean lustro, float ca, float cb) { rura(zew, wew, przod, tyl, va, vb, 4, lustro, ca, cb); }
    private static void rura(int zew, int wew, int przod, int tyl, float va, float vb, int w, boolean lustro, float ca, float cb) {
        float e = .06f;
        va = va > vb ? va - e : va + e; vb = va > vb ? vb + e : vb - e;
        for (int i = 0; i < 8; i++) {
            float u0, u1, c;
            switch (i) {
                case 0 -> { u0 = lustro ? zew + e : zew + 4 - e; u1 = lustro ? zew + 4 - e : zew + e; c = 1; }
                case 1 -> { u0 = u1 = lustro ? zew + 3.5f : zew + .5f; c = .95f; }
                case 2 -> { u0 = lustro ? tyl + e : tyl + w - e; u1 = lustro ? tyl + w - e : tyl + e; c = .84f; }
                case 3 -> { u0 = u1 = lustro ? wew + .5f : wew + 3.5f; c = .84f; }
                case 4 -> { u0 = lustro ? wew + e : wew + 4 - e; u1 = lustro ? wew + 4 - e : wew + e; c = .84f; }
                case 5 -> { u0 = u1 = lustro ? wew + 3.5f : wew + .5f; c = .88f; }
                case 6 -> { u0 = lustro ? przod + w - e : przod + e; u1 = lustro ? przod + e : przod + w - e; c = .95f; }
                default -> { u0 = u1 = lustro ? zew + .5f : zew + 3.5f; c = 1; }
            }
            sciana(i, c * ca, c * cb, u0 / 64, u1 / 64, va / 64, vb / 64);
        }
    }
    private static void sciana(int i, float ca, float cb, float u0, float u1, float v0, float v1) {
        int j = (i + 1) & 7;
        czworokat(A[i], A[j], B[j], B[i], (SA[0] + SB[0]) / 2, (SA[1] + SB[1]) / 2, (SA[2] + SB[2]) / 2, ca, cb, u0, v0, u1, v0, u1, v1, u0, v1);
    }
    private static void denko(float c, int pu, int pv) {
        float u = (pu + .5f) / 64, v = (pv + .5f) / 64, cx = SB[0], cy = SB[1], cz = SB[2];
        int[][] q = DENKO;
        for (int[] k : q) czworokat(A[k[0]], A[k[1]], A[k[2]], A[k[3]], cx - d.x * 1e-3f, cy, cz, c, c, u, v, u, v, u, v, u, v);
    }
    private static final int[][] DENKO = {{0, 1, 2, 7}, {7, 2, 3, 6}, {6, 3, 4, 5}};
    private static void czworokat(float[] p0, float[] p1, float[] p2, float[] p3, float sx, float sy, float sz, float ca, float cb, float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3) {
        S.transformPosition(p0[0], p0[1], p0[2], e1); S.transformPosition(p1[0], p1[1], p1[2], e2); S.transformPosition(p2[0], p2[1], p2[2], e3); S.transformPosition(p3[0], p3[1], p3[2], e4);
        float ax = e3.x - e1.x, ay = e3.y - e1.y, az = e3.z - e1.z, bx = e4.x - e2.x, by = e4.y - e2.y, bz = e4.z - e2.z;
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-12f) return;
        S.transformPosition(sx, sy, sz, sro);
        if (nx * (e1.x + e3.x - 2 * sro.x) + ny * (e1.y + e3.y - 2 * sro.y) + nz * (e1.z + e3.z - 2 * sro.z) < 0) l = -l;
        nx /= l; ny /= l; nz /= l;
        pkt(e1, nx, ny, nz, ca, u0, v0); pkt(e2, nx, ny, nz, ca, u1, v1); pkt(e3, nx, ny, nz, cb, u2, v2); pkt(e4, nx, ny, nz, cb, u3, v3);
        ile++;
    }
    private static final Vector3f sro = new Vector3f();
    /** Cień siedzi w długości normalnej, więc układ punktów jest ten sam co w broni. */
    private static void pkt(Vector3f p, float nx, float ny, float nz, float c, float u, float v) {
        b.putFloat(p.x).putFloat(p.y).putFloat(p.z).putFloat(u).putFloat(v);
        c *= 127;
        b.put((byte) (nx * c)).put((byte) (ny * c)).put((byte) (nz * c)).put((byte) 0);
    }
}
