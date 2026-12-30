package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Światła przyczepione do postaci: skrzydła z promieni, aureole, to, co krąży, wielkie oko i odrywające się kawałki. */
final class Ozdoby {
    static final int OGNIK = 16, PROMIEN = 18, BLONA = 19, PLYTKA = 57, OSTRZE = 58, KARTA = 59, AUREOLA = 60, OKO = 61;
    private Ozdoby() { }

    // ruch postaci, wygładzony
    private static float zloz, unies, ladow, okoOtw, zrX, zrY, pedX, pedZ, doRozpadu;
    private static float kierPop;
    private static boolean naZiemi = true;
    private static double spad;

    static boolean jest() { return Skora.cien() != null || Moduly.KRAZY.wl || Moduly.PROMIENIE.wl || Moduly.AUREOLA.wl || Moduly.ZLEOKO.wl || Moduly.ROZPAD.wl; }
    static void wyczysc() { zloz = unies = ladow = okoOtw = zrX = zrY = pedX = pedZ = doRozpadu = 0; naZiemi = true; spad = 0; }

    /** x, y, z to stopy; vx, vy, vz to ruch przez jeden takt gry. */
    static void dodaj(double x, double y, double z, double vx, double vy, double vz, float kier, boolean bieg, boolean ziemia, float dt, boolean pierwsza) {
        if (Moduly.POST_WALKA.v && pl.licho.Walka.trwa()) return;
        float tl = 1 - (float) Math.exp(-dt * 7), v = (float) Math.sqrt(vx * vx + vz * vz) * 20;
        zloz = Mth.lerp(tl, zloz, bieg ? 1 : Mth.clamp(v / 9, 0, .5f));
        unies = Mth.lerp(tl, unies, ziemia ? 0 : Mth.clamp((float) -vy * 1.6f, -.45f, 1));
        if (!ziemia) spad = Math.min(spad, vy); else { if (!naZiemi && spad < -.3) ladow = 1; spad = 0; }
        naZiemi = ziemia;
        ladow = Math.max(0, ladow - dt * 1.7f);
        pedX = Mth.lerp(tl, pedX, (float) vx * 20); pedZ = Mth.lerp(tl, pedZ, (float) vz * 20);
        float sx = (float) (x - kx), sy = (float) (y - ky), sz = (float) (z - kz);
        if (Moduly.KRAZY.wl && (!pierwsza || Moduly.KRAZY_OCZY.v)) krazy(sx, sy, sz);
        if (pierwsza) return;
        if (Moduly.ZLEOKO.wl) oko(sx, sy, sz, kier, bieg || !ziemia && v > 5, dt);
        Cialo.Kopia j = Skora.ja();
        if (j != null && j.gracz) {
            float ox = (float) (j.ox - kx), oy = (float) (j.oy - ky), oz = (float) (j.oz - kz);
            if (Moduly.PROMIENIE.wl) skrzydla(j.tulow, ox, oy, oz, dt);
            if (Moduly.AUREOLA.wl) aureola(j.glowa, ox, oy, oz);
        }
        if (Moduly.ROZPAD.wl) rozpad(x, y, z, kier, dt);
        Cialo.Kopia c = Skora.cien();
        if (c != null && c.gracz && Mth.square(c.ox - x) + Mth.square(c.oz - z) > .7) { // cien idacy za postacia ma jedno zolte oko
            c.glowa.transformPosition(0, -.25f, -.02f, P);
            int k = 0xFF000000 | (Moduly.POW_KOL_WL.v ? Moduly.POW_KOL.kolor() : Styl.akcent);
            farba(OKO, 512, k, brzeg(k));
            float mig = Mth.clamp(Math.abs(Mth.sin(czas * .9f)) * 14, .05f, 1), qx = P.x + (float) (c.ox - kx), qy = P.y + (float) (c.oy - ky), qz = P.z + (float) (c.oz - kz), d = Math.max(.1f, Mth.sqrt(qx * qx + qy * qy + qz * qz)), b = .32f / d;
            obrazek(qx - qx * b, qy - qy * b, qz - qz * b, .20f, 0, .5f, mig);
        }
    }

    // ------------------------------------------------------------------ skrzydła
    private static final Vector3f P = new Vector3f(), Q = new Vector3f();
    private static final int ODC = 9;
    private static final float[][] FX = new float[6][ODC], FY = new float[6][ODC], FZ = new float[6][ODC];
    /** Punkt na promieniu i w odległości u od grzbietu, w układzie tułowia: y w dół, z do tyłu. */
    private static void naSkrzydle(int bok, float f, float u, float dl, float otw, float mach, Vector3f w) {
        float kat = Mth.lerp(f, -46, 66) + unies * 26 + mach * (5 + 9 * f) - zloz * Mth.lerp(f, 2, 30) - 20 * u * (1.15f - f) + 3 * Mth.sin(czas * 1.4f * Moduly.PROM_TEMPO.f() / 100 + f * 9 + u * 2);
        float k = kat * Mth.DEG_TO_RAD, r = dl * u, a = Mth.cos(k) * r, o = (otw + 16 * u) * Mth.DEG_TO_RAD;
        w.set(bok * (.06f + a * Mth.cos(o)), .20f - Mth.sin(k) * r, .15f + a * Mth.sin(o) + .10f * u * u * dl);
    }
    private static float dlugosc(float f, int i, boolean pelne) { return (.46f + .54f * Mth.sin(Mth.PI * (.04f + f * .66f))) * (pelne || (i & 1) == 0 ? 1 : .80f) * 1.95f * Moduly.PROM_ROZM.f() / 100; }
    private static void skrzydla(Matrix4f t, float ox, float oy, float oz, float dt) {
        int styl = Moduly.PROM_STYL.v, n = styl == 1 ? 5 : Moduly.PROM_ILE.i(), kol = Styl.alfa(0xFF000000 | Moduly.PROM_KOL.kolor(), Moduly.PROM_JASN.f() / 100), dr = Moduly.PROM_KOL2.kolor();
        float tempo = Moduly.PROM_TEMPO.f() / 100, mach = Mth.sin(czas * 2.1f * tempo) * (1 - .35f * zloz) * tempo(tempo), rozl = ladow * ladow * (3 - 2 * ladow), otw = Mth.lerp(zloz, 24, 60) - rozl * 26 + mach * 9, roz = Moduly.PROM_ROZM.f() / 100;
        for (int bok = -1; bok <= 1; bok += 2) {
            for (int i = 0; i < n; i++) {
                float f = n == 1 ? .7f : i / (n - 1f), dl = dlugosc(f, i, styl == 1 || styl == 4) * (1 + rozl * .12f);
                if (styl == 3 || styl == 4) {
                    float od = styl == 3 ? .12f : (i & 1) == 0 ? .74f : .46f, kon = styl == 3 ? 1 : od + .26f / Math.max(.4f, dl) * roz * 1.6f;
                    naSkrzydle(bok, f, od, dl, otw, mach, P); t.transformPosition(P); naSkrzydle(bok, f, kon, dl, otw, mach, Q); t.transformPosition(Q);
                    float ax = (Q.x - P.x) / 2, ay = (Q.y - P.y) / 2, az = (Q.z - P.z) / 2, mx = P.x + ax + ox, my = P.y + ay + oy, mz = P.z + az + oz;
                    naSkrzydle(bok, Math.min(1.15f, f + .12f), od, dl, otw, mach, Q); t.transformPosition(Q);
                    float bx = Q.x - P.x, by = Q.y - P.y, bz = Q.z - P.z, da = ax * ax + ay * ay + az * az, s = (bx * ax + by * ay + bz * az) / da;
                    bx -= ax * s; by -= ay * s; bz -= az * s;
                    float d = Math.max(1e-4f, Mth.sqrt(bx * bx + by * by + bz * bz)), g = styl == 3 ? Mth.sqrt(da) * .62f : Mth.sqrt(da) * .69f;
                    if (styl == 3) { farba(OSTRZE, i * 41, kol, dr); kartka(mx, my, mz, bx / d * g, by / d * g, bz / d * g, ax, ay, az, 0, 0); }
                    else { farba(KARTA, i * 11 % 64 | ((i + bok) % 3 == 0 ? 64 : 0), Styl.alfa(0xFF000000 | dr, Moduly.PROM_JASN.f() / 100), Styl.miks(kol, 0xFFFFF4DC, .5f)); kartka(mx, my, mz, bx / d * g, by / d * g, bz / d * g, ax, ay, az, .92f, .06f + .06f * Mth.sin(czas * 3 - i * .6f)); }
                    continue;
                }
                if (styl == 2 && (i & 1) == 1) continue;
                float gr = (styl == 2 ? .34f : styl == 1 ? .085f : .125f) * roz * (.85f + .4f * f);
                for (int q = 0; q < ODC; q++) {
                    float u = q / (ODC - 1f);
                    naSkrzydle(bok, f, u, dl, otw, mach, P);
                    t.transformPosition(P);
                    X[q] = P.x + ox; Y[q] = P.y + oy; Z[q] = P.z + oz;
                    U[q] = styl == 2 ? u * dl * 1.3f : u; W[q] = styl == 2 ? .26f + u * .62f : 0; S[q] = gr * (styl == 2 ? .55f + .6f * Mth.sin(Mth.PI * u) : (1 - .35f * u) * (.3f + .7f * Math.min(1, u / .38f)));
                    if (styl == 1) { FX[i][q] = X[q]; FY[i][q] = Y[q]; FZ[i][q] = Z[q]; }
                }
                farba(styl == 2 ? 7 : PROMIEN, i * 53 + (bok > 0 ? 400 : 0), styl == 2 ? Styl.alfa(Styl.miks(kol, dr, .45f), .62f * Moduly.PROM_JASN.f() / 100) : kol, dr);
                doKamery(ODC);
                // jezyki ognia maja isc w gore
                if (styl == 2) for (int q = 0; q < ODC; q++) if (BY[q] < 0) { BX[q] = -BX[q]; BY[q] = -BY[q]; BZ[q] = -BZ[q]; }
                wstega(ODC, styl == 5 ? 1 : 0);
            }
            if (styl == 1) for (int i = 0; i < n - 1; i++) {
                if (!miejsce(ODC)) return;
                farba(BLONA, i * 61 + (bok > 0 ? 400 : 0), kol, dr);
                for (int q = 0; q < ODC - 1; q++) {
                    float a = q / (ODC - 1f), b = (q + 1) / (ODC - 1f);
                    w(FX[i][q], FY[i][q], FZ[i][q], a, 0, 0, 0); w(FX[i][q + 1], FY[i][q + 1], FZ[i][q + 1], b, 0, 0, 0); w(FX[i + 1][q + 1], FY[i + 1][q + 1], FZ[i + 1][q + 1], b, 1, 0, 0); w(FX[i + 1][q], FY[i + 1][q], FZ[i + 1][q], a, 1, 0, 0);
                }
            }
            if (Moduly.PROM_ISKRY.v && Iskry.los() < dt * 9 * Moduly.EFEKTY_ILE.f() / 100) {
                float f = Iskry.los();
                naSkrzydle(bok, f, .45f + .5f * Iskry.los(), dlugosc(f, 0, true), otw, mach, P); t.transformPosition(P);
                Iskry.dodaj(41, P.x + ox + kx, P.y + oy + ky, P.z + oz + kz, pedX * .15f + (Iskry.los() - .5f) * .4f, -.15f, pedZ * .15f + (Iskry.los() - .5f) * .4f, .7f + Iskry.los() * .9f, .05f + Iskry.los() * .05f, .25f, kol, dr);
            }
        }
    }
    private static float tempo(float t) { return t <= 0 ? 0 : 1; }

    // ------------------------------------------------------------------ aureola
    private static void aureola(Matrix4f g, float ox, float oy, float oz) {
        boolean nad = Moduly.AUR_GDZIE.v == 0;
        float r = Moduly.AUR_ROZM.f() / 100 * (nad ? .60f : .92f), kol = 0, buja = Mth.sin(czas * 1.7f) * .02f;
        int k = Styl.alfa(0xFF000000 | Moduly.AUR_KOL.kolor(), Moduly.AUR_JASN.f() / 100), dr = drugi(Moduly.AUR_KOL2_WL, Moduly.AUR_KOL2, k);
        g.transformPosition(0, nad ? -.52f - Moduly.AUR_WYS.f() + buja : -.05f - Moduly.AUR_WYS.f() + buja, nad ? .02f : .36f, P);
        float x = P.x + ox, y = P.y + oy, z = P.z + oz, ka = nad ? .10f + .05f * Mth.sin(czas * 1.1f) : .06f * Mth.sin(czas * .9f), kb = .05f * Mth.cos(czas * 1.4f);
        g.transformDirection(1, kb, 0, P); P.normalize();
        if (nad) g.transformDirection(0, -ka, 1, Q); else g.transformDirection(0, -1, ka, Q);
        Q.normalize();
        if (nad) { // z poziomu oczu płaski krąg byłby kreską, więc pochyla się odrobinę do patrzącego
            float d = Math.max(.1f, Mth.sqrt(x * x + y * y + z * z)), hx = -z, hz = x, hd = Math.max(.01f, Mth.sqrt(hx * hx + hz * hz)), wys = -y / d, o = .36f * Mth.clamp((wys + .55f) * 2.2f, 0, 1) * Mth.clamp((.75f - wys) * 2, 0, 1);
            hx /= hd; hz /= hd; P.rotateAxis(o, hx, 0, hz); Q.rotateAxis(o, hx, 0, hz);
        }
        // czarny środek zaćmienia jest tylko wtedy, gdy głowa stoi przed nim; z drugiej strony zasłaniałby ją całą
        float ax = P.x * r, ay = P.y * r, az = P.z * r, bx = Q.x * r, by = Q.y * r, bz = Q.z * r; g.transformPosition(0, -.25f, 0, P); P.add(ox, oy, oz);
        float przed = nad ? 1 : Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - P.length()) * 6, 0, 1);
        farba(AUREOLA, Moduly.AUR_STYL.v, k, dr);
        kartka(x, y, z, ax, ay, az, bx, by, bz, przed, (czas * .10f * Moduly.AUR_TEMPO.f() / 100) % 1);
    }

    // ------------------------------------------------------------------ krąży
    private static void krazy(float sx, float sy, float sz) {
        int co = Moduly.KRAZY_CO.v, n = Moduly.KRAZY_ILE.i(), kol = 0xFF000000 | Moduly.KRAZY_KOL.kolor(), dr = drugi(Moduly.KRAZY_KOL2_WL, Moduly.KRAZY_KOL2, kol);
        float R = Moduly.KRAZY_PROM.f(), roz = Moduly.KRAZY_ROZM.f() / 100, faza = czas * Mth.TWO_PI / 2.8f * Moduly.KRAZY_TEMPO.f() / 100, pre = czas * .23f, nach = Mth.sin(Moduly.KRAZY_KAT.f() * Mth.DEG_TO_RAD), pl = Mth.cos(Moduly.KRAZY_KAT.f() * Mth.DEG_TO_RAD);
        sy += Moduly.KRAZY_WYS.f();
        for (int i = 0; i < n; i++) {
            // co drugi krazy w przeciwna strone na wlasnym pochyleniu, wiec tory sie krzyzuja
            float a = faza + i * Mth.TWO_PI / n, p = pre;
            if (co < 2 || co == 6) {
                int m = 34;
                float luk = Math.min(Moduly.KRAZY_OGON.f() / R, 5.6f);
                for (int q = 0; q < m; q++) {
                    float u = q / (m - 1f), k = a - u * luk;
                    X[q] = sx + tor(k, p, R, nach, pl, 0) - pedX * u * .10f; Y[q] = sy + tor(k, p, R, nach, pl, 1) + .03f * Mth.sin(k * 3 + i); Z[q] = sz + tor(k, p, R, nach, pl, 2) - pedZ * u * .10f;
                    U[q] = u * Moduly.KRAZY_OGON.f() * 2.2f; W[q] = u; S[q] = (co == 1 ? .30f : co == 6 ? .10f : .25f) * roz * (co == 1 ? 1 : 1 - .45f * u);
                }
                farba(co == 1 ? OGNIK : co == 6 ? 8 : 6, i * 97, kol, dr); doKamery(m); wstega(m, 0);
                if (co == 1) { farba(53, i, kol, dr); obrazek(X[0], Y[0], Z[0], .40f * roz, 0, 0, 0); }
                else if (co == 0) { farba(53, i, Styl.miks(kol, 0xFFFFFFFF, .55f) | 0xFF000000, kol); obrazek(X[0], Y[0], Z[0], .44f * roz, 0, 0, 0); farba(41, i, kol, dr); obrazek(X[0], Y[0], Z[0], (.30f + .05f * Mth.sin(czas * 9)) * roz, 0, 0, 0); }
                else { farba(41, i, kol, dr); obrazek(X[0], Y[0], Z[0], .22f * roz, 0, 0, 0); }
                if (Iskry.los() < .06f * Moduly.EFEKTY_ILE.f() / 100) Iskry.dodaj(co == 6 ? 41 : 40, X[2] + kx, Y[2] + ky, Z[2] + kz, (Iskry.los() - .5f) * .5f, -.1f, (Iskry.los() - .5f) * .5f, .5f + Iskry.los() * .6f, .03f * roz, .3f, kol, dr);
                continue;
            }
            float x = sx + tor(a, p, R, nach, pl, 0), y = sy + tor(a, p, R, nach, pl, 1) + .05f * Mth.sin(czas * 2.1f + i * 2), z = sz + tor(a, p, R, nach, pl, 2);
            if (co == 2) { farba(47, i * 131, kol, dr); obrazek(x, y, z, .26f * roz, Mth.sin(czas * 1.5f + i) * .15f, 0, Mth.sin(czas * 1.3f + i * 2) > .96f ? .05f : 1); }
            else if (co == 3) { farba(OKO, 512 + (int) (300 * Mth.sin(czas * .8f + i)), kol, dr); obrazek(x, y, z, .24f * roz, 0, .5f + .45f * Mth.sin(czas * 1.1f + i * 1.7f), Mth.clamp(Math.abs(Mth.sin(czas * .7f + i * 2.4f)) * 12, .04f, 1)); }
            else if (co == 4) { farba(OSTRZE, i * 91, kol, dr); obrazek(x, y, z, .30f * roz, .34f * roz, .35f * Mth.sin(czas * 1.2f + i), 0, 0); }
            else { // karta obraca sie w locie, raz widac przod, raz tyl
                float o = a * 1.5f + i * 2.1f, tx = -Mth.sin(a + p), tz = Mth.cos(a + p), co1 = Mth.cos(o), si = Mth.sin(o), prz = .16f * roz, wys = .23f * roz, ax = tx * co1 + Mth.cos(a + p) * si, az = tz * co1 + Mth.sin(a + p) * si, nx = az, nz = -ax;
                boolean tyl = nx * x + nz * z < 0;
                farba(KARTA, i * 7 + 1 & 63 | (tyl ? 64 : 0), kol, 0xFFFFF0D5);
                float s = tyl ? -1 : 1, poch = .25f * Mth.sin(czas * 1.7f + i);
                kartka(x, y, z, ax * prz * s, 0, az * prz * s, nx * wys * poch, wys, nz * wys * poch, .96f, 0);
            }
        }
    }
    /** Okrąg pochylony, a jego pochylenie powoli idzie dookoła. */
    private static float tor(float a, float p, float R, float nach, float pl, int os) {
        float c = Mth.cos(a) * R, s = Mth.sin(a) * R, h = c * nach, w = c * pl;
        return os == 1 ? h : os == 0 ? w * Mth.cos(p) - s * Mth.sin(p) : w * Mth.sin(p) + s * Mth.cos(p);
    }

    // ------------------------------------------------------------------ wielkie oko
    private static void oko(float sx, float sy, float sz, float kier, boolean bieg, float dt) {
        boolean ma = bieg || Moduly.ZOK_KIEDY.v == 1;
        okoOtw = Mth.clamp(okoOtw + dt * (ma ? 3.4f : -5.5f), 0, 1);
        float skret = Mth.clamp(Mth.wrapDegrees(kier - kierPop) / Math.max(dt, .004f) / 260, -1, 1); kierPop = kier;
        zrX = Mth.lerp(1 - (float) Math.exp(-dt * 5), zrX, Mth.clamp(skret + .55f * Mth.sin(czas * .9f) * Mth.sin(czas * .37f), -1, 1));
        zrY = Mth.lerp(1 - (float) Math.exp(-dt * 5), zrY, .6f * Mth.sin(czas * .61f));
        if (okoOtw <= 0) return;
        sy += Moduly.ZOK_WYS.f();
        // stoi za postacia od strony patrzacego, wiec sylwetka odcina sie na jego tle
        float d = Math.max(.1f, Mth.sqrt(sx * sx + sy * sy + sz * sz)), r = 1.55f * Moduly.ZOK_ROZM.f() / 100, od = 1 + .75f / d, e = okoOtw * okoOtw * (3 - 2 * okoOtw), mig = Mth.sin(czas * .83f) > .985f ? .12f : 1;
        int k = Styl.alfa(0xFF000000 | Moduly.ZOK_KOL.kolor(), Moduly.ZOK_JASN.f() / 100), dr = drugi(Moduly.ZOK_KOL2_WL, Moduly.ZOK_KOL2, k);
        farba(OKO, 512 + (int) (zrY * 400), k, dr);
        obrazek(sx * od, sy * od, sz * od, r, 0, .5f + zrX * .5f, e * mig);
    }

    // ------------------------------------------------------------------ rozpad
    private static void rozpad(double x, double y, double z, float kier, float dt) {
        int bok = Moduly.ROZP_BOK.v, co = Moduly.ROZP_CO.v, kol = 0xFF000000 | Moduly.ROZP_KOL.kolor(), dr = Moduly.ROZP_KOL2.kolor() | 0xFF000000;
        float a = kier * Mth.DEG_TO_RAD, rx = -Mth.cos(a), rz = -Mth.sin(a), wiatr = Moduly.ROZP_WIATR.f() / 100, roz = Moduly.ROZP_ROZM.f() / 100;
        doRozpadu += dt * Moduly.ROZP_ILE.f() * Moduly.EFEKTY_ILE.f() / 100;
        while (doRozpadu >= 1) {
            doRozpadu--;
            float s = bok == 0 ? -1 : bok == 1 ? 1 : Iskry.los() < .5f ? -1 : 1, h = .15f + Iskry.los() * 1.65f, w = h > 1.45f ? .22f : h > .75f ? .38f : .18f, v = (.7f + Iskry.los() * 1.5f) * wiatr, l = Iskry.los() * Iskry.los();
            float ks = Iskry.los();
            Iskry.dodaj(co == 0 ? (ks < .55f ? PLYTKA : ks < .8f ? OSTRZE : 41) : co == 1 ? 41 : co == 2 ? 42 : 43, x + rx * s * w, y + h, z + rz * s * w, rx * s * v + pedX * .3f, .25f + Iskry.los() * .6f, rz * s * v + pedZ * .3f, .6f + Iskry.los() * .9f, (co == 0 ? .045f + .075f * l : .06f + .05f * l) * roz, co == 0 ? -.25f : .1f, co == 0 ? (Iskry.los() < .5f ? 0 : .78f) : Iskry.los() * 6, Iskry.los() < .3f ? dr : kol, dr);
        }
        // dlugie smugi swiatla uciekaja z tego samego boku
        for (int i = 0; i < 7; i++) {
            float s = bok == 0 ? -1 : bok == 1 ? 1 : (i & 1) == 0 ? -1 : 1, f = (czas * (.55f + .12f * i) + i * .37f) % 1, h = .25f + (i * .618f % 1) * 1.45f, dl = (.35f + .5f * (i * .37f % 1)) * wiatr * roz, od = .16f + f * .8f * wiatr;
            int m = 5;
            for (int q = 0; q < m; q++) { float u = q / (m - 1f), g = od + u * dl; X[q] = (float) (x - kx) + rx * s * g; Y[q] = (float) (y - ky) + h + g * .12f + .03f * Mth.sin(g * 5 + i); Z[q] = (float) (z - kz) + rz * s * g; U[q] = u; W[q] = 0; S[q] = .035f * roz; }
            farba(PROMIEN, i * 71, Styl.alfa(kol, Mth.sin(Mth.PI * f) * .8f), dr); doKamery(m); wstega(m, 0);
        }
    }
}
