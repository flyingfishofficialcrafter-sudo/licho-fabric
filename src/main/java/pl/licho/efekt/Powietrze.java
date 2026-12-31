package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Moduly;

/**
 * To, co lata wokół gracza i wysoko na niebie. Położenie liczy się z samego czasu i numeru,
 * więc nic nie jest zapamiętywane, a ogony to po prostu ta sama droga chwilę wcześniej.
 */
final class Powietrze {
    static final int MOTYLE = 0, SWIETLIKI = 1, ZYGZAKI = 2, DUSZKI = 3, WIATR = 4, KARPIE = 5, LAMPIONY = 6, PLATKI = 7, LISCIE = 8, ISKRY = 9, BANKI = 10, POPIOL = 11, SNIEG = 12;
    static final int N_ZYGZAKI = 0, N_WSTEGI = 1, N_METEORY = 2, N_PTAKI = 3, N_DUSZKI = 4, N_PIORUNY = 5, N_KARPIE = 6, N_LAMPIONY = 7;
    private static float cisza = 1, cisza2 = 1;
    private Powietrze() { }

    private static float ul(int i, int s) { int h = i * 374761393 + s * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFFFF) / 16777216f; }
    private static float zawin(double v, float l) { return (float) (v - Math.floor(v / l) * l) - l / 2; }
    /** Pora i światło w podglądzie, gdzie nie ma świata. */
    static boolean nocWOknie;
    private static boolean noc(LocalPlayer p) { if (p == null) return nocWOknie; long t = p.level().getDayTime() % 24000; return p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD || t > 12600 && t < 23400; }
    /** W walce efekty w tle gasną na kilka sekund, żeby nie przeszkadzały w celowaniu. */
    private static float spokoj(float teraz, boolean wl) { float cel = wl && pl.licho.Zegar.ms() - Walka.czasTrafienia < 5000 ? .12f : 1; return teraz + (cel - teraz) * Math.min(1, 3f / Math.max(20, net.minecraft.client.Minecraft.getInstance().getFps())); }

    static void blisko(LocalPlayer p) {
        cisza = spokoj(cisza, Moduly.POWIETRZE_CISZA.v);
        if (Moduly.POWIETRZE_NOC.v && !noc(p)) return;
        int rodz = Moduly.POWIETRZE_RODZ.v == 0 ? noc(p) ? SWIETLIKI : MOTYLE : Moduly.POWIETRZE_RODZ.v - 1, kol = Moduly.POWIETRZE_KOL.kolor(), dr = drugi(Moduly.POWIETRZE_KOL2_WL, Moduly.POWIETRZE_KOL2, kol);
        float jas = (kol >>> 24) / 255f * cisza, l = Moduly.POWIETRZE_ODL.f() * 2, lw = Math.min(l, 11), roz = Moduly.POWIETRZE_ROZM.f(), tempo = Moduly.POWIETRZE_TEMPO.f() / 100, ogon = Moduly.POWIETRZE_OGON.f();
        double s = pl.licho.Zegar.ms() % 100_000_000L / 1000.0 * tempo;
        boolean zOgonem = rodz >= ZYGZAKI && rodz <= KARPIE;
        swiatlo(p);
        int n = rodz == MOTYLE ? Math.max(1, Math.round(Moduly.POWIETRZE_ILE.i() / 2.4f)) : zOgonem || rodz == LAMPIONY ? Math.max(1, Math.round(Moduly.POWIETRZE_ILE.i() / 6f)) : Moduly.POWIETRZE_ILE.i();
        kol |= 0xFF000000;
        for (int i = 0; i < n; i++) {
            float a = ul(i, 1), b = ul(i, 2), c = ul(i, 3), d = ul(i, 4);
            if (rodz == MOTYLE) { motyl(i, s, l, lw, roz, jas, kol, dr); continue; }
            if (zOgonem) { zOgonem(rodz, i, s, l, lw, 0, roz, ogon, jas, kol, dr); continue; }
            float x, y, z;
            switch (rodz) {
                case SWIETLIKI, ISKRY -> {
                    double w = rodz == ISKRY ? 1.6 : 1;
                    x = zawin(a * l + Math.sin(s * (.3 + d * .4) * w + a * 9) * 1.4 - kx, l); y = zawin(b * lw + Math.sin(s * (.5 + c * .4) + b * 9) * .7 + (rodz == ISKRY ? s * (.4 + d * .5) : 0) - ky, lw); z = zawin(c * l + Math.cos(s * (.3 + a * .4) * w + c * 9) * 1.4 - kz, l);
                }
                case BANKI, LAMPIONY -> { x = zawin(a * l + Math.sin(s * .5 + d * 9) * .6 - kx, l); y = zawin(b * lw + s * (.35 + d * .35) - ky, lw); z = zawin(c * l + Math.cos(s * .4 + a * 9) * .6 - kz, l); }
                default -> {
                    double pad = rodz == POPIOL ? .22 + d * .25 : rodz == SNIEG ? 1.0 + d * .8 : .55 + d * .45, wiatr = rodz == SNIEG ? .15 : .55;
                    x = zawin(a * l + Math.sin(s * .8 + d * 9) * .55 + s * wiatr - kx, l); y = zawin(b * lw - pad * s - ky, lw); z = zawin(c * l + Math.cos(s * .7 + a * 9) * .55 + s * wiatr * .4 - kz, l);
                }
            }
            float od = x * x + y * y + z * z, kraj = Math.min(1 - Mth.sqrt(x * x + z * z) / (l / 2), 1 - Math.abs(y) / (lw / 2));
            if (od < .5f || kraj <= 0) continue;
            float al = Math.min(1, kraj * 4) * jas;
            switch (rodz) {
                case SWIETLIKI -> {
                    float j = Mth.sin((float) (s * (1 + d * 1.5) + d * 20));
                    if (j <= 0 || od <= 1) continue;
                    float visibility = Math.min(1, (od - 1) * .28f);
                    farba(21, 0, Styl.alfa(kol, al * j * visibility), dr);
                    obrazek(x, y, z, .093f * roz * (.7f + a * .6f), 0, 0, 0);
                }
                case ISKRY -> { farba(41, i, Styl.alfa(kol, al * (.5f + .5f * Mth.sin((float) (s * (3 + d * 5) + c * 30)))), dr); obrazek(x, y, z, .13f * roz * (.5f + a), 0, 0, 0); }
                case LAMPIONY -> { farba(52, i, Styl.alfa(kol, al), dr); obrazek(x, y, z, .42f * roz * (.7f + a * .6f), Mth.sin((float) (s * .7 + a * 20)) * .10f, 0, 0); }
                case BANKI -> { farba(48, i, Styl.alfa(kol, al * .9f), dr); obrazek(x, y, z, .12f * roz * (.5f + a), 0, 0, 0); }
                case POPIOL -> { boolean zar = d < .3f; farba(40, i, Styl.alfa(zar ? 0xFFFF9A3C : 0xFF8A827A, al * (zar ? 1 : .55f)), zar ? 0xFFC03A12 : 0xFF3A3632); obrazek(x, y, z, .055f * roz * (.6f + a), 0, 0, 0); }
                case SNIEG -> { farba(46, i, Styl.alfa(kol, al), dr); obrazek(x, y, z, .10f * roz * (.5f + a), (float) (s * (d - .5)), 0, 0); }
                default -> { // płatki i liście obracają się w powietrzu
                    float f = (float) (s * (1.1 + d * 1.6) + a * 20), g = (float) (s * (.7 + c) + b * 20), sf = Mth.sin(f), cf = Mth.cos(f), sg = Mth.sin(g), cg = Mth.cos(g), r = (rodz == PLATKI ? .085f : .115f) * roz * (.7f + a * .6f);
                    int k = rodz == LISCIE ? Styl.miks(kol, dr | 0xFF000000, d * .7f) : Styl.miks(kol, 0xFFFFFFFF, d * .35f);
                    farba(rodz == PLATKI ? 42 : 43, i, Styl.alfa(k, al), dr);
                    kartka(x, y, z, cf * r, sf * sg * r, sf * cg * r, -sf * sg * r * .2f, cg * r, -sg * r, 0, 0);
                }
            }
        }
    }

    /** Od tej wysokości liczy się niebo: w grze od nóg gracza, w okienku menu od polany. */
    private static double ziemia() { var g = net.minecraft.client.Minecraft.getInstance().player; return pl.licho.Plotno.inne != null || g == null ? 0 : g.getY(); }
    static void wysoko(LocalPlayer p) {
        cisza2 = spokoj(cisza2, Moduly.WYSOKO_CISZA.v);
        if (Moduly.WYSOKO_NOC.v && !noc(p)) return;
        int rodz = Moduly.WYSOKO_RODZ.v, kol = rodz == N_PTAKI && Moduly.WYSOKO_KOL.tryb == 0 ? 0xF0201A10 : Moduly.WYSOKO_KOL.kolor(), dr = drugi(Moduly.WYSOKO_KOL2_WL, Moduly.WYSOKO_KOL2, kol), n = Moduly.WYSOKO_ILE.i();
        float jas = (kol >>> 24) / 255f * cisza2, roz = Moduly.WYSOKO_ROZM.f(), ogon = Moduly.WYSOKO_OGON.f(), wys = Moduly.WYSOKO_WYS.f();
        double s = pl.licho.Zegar.ms() % 100_000_000L / 1000.0 * Moduly.WYSOKO_TEMPO.v / 100;
        kol |= 0xFF000000;
        float l = 220;
        for (int i = 0; i < n; i++) switch (rodz) {
            case N_ZYGZAKI, N_WSTEGI, N_DUSZKI -> zOgonem(rodz == N_ZYGZAKI ? ZYGZAKI : rodz == N_DUSZKI ? DUSZKI : 20, i + 100, s, l, 26, wys, roz * 9, ogon * 1.6f, jas, kol, dr);
            case N_KARPIE -> zOgonem(KARPIE, i + 100, s, l, 26, wys * .8f, roz * 9, ogon, jas, kol, dr);
            case N_LAMPIONY -> { for (int j = 0; j < 4; j++) lampion(p, i * 4 + j, s, 130, wys, roz, jas, kol, dr); }
            case N_METEORY -> meteor(i, s, wys, roz, ogon, jas, kol, dr);
            case N_PTAKI -> { if (i % 7 == 0) ptaki(i / 7, Math.min(7, n - i), s, l, wys, roz, jas, kol); }
            default -> piorun(i, s, wys, roz, jas, kol, dr);
        }
    }

    // ------------------------------------------------------------------ to, co ciągnie za sobą ogon
    private static double bx, by, bz;
    /** Spokojna droga lotu numeru i w chwili t; duzy to skala wysokiego nieba. */
    private static void droga(int i, double t, boolean duzy) {
        double a = ul(i, 1) * 20, b = ul(i, 2) * 20, c = ul(i, 3) * 20, m = duzy ? 26 : 2.6, w = duzy ? .16 : .55, k = ul(i, 5) * Math.PI * 2, v = duzy ? 9 : 1.5;
        bx = Math.sin(t * w + a) * m + Math.sin(t * w * 2.3 + b) * m * .35 + Math.cos(k) * v * t;
        by = Math.sin(t * w * 1.3 + c) * m * .32 + Math.sin(t * w * 2.9 + a) * m * .12;
        bz = Math.cos(t * w * .9 + b) * m + Math.sin(t * w * 2.1 + c) * m * .35 + Math.sin(k) * v * t;
    }
    /** Załamanie numer n na drodze zygzaka: spokojna droga z ostrym odskokiem raz w jedną, raz w drugą stronę. */
    private static void zalamanie(int i, long n, double krok, boolean duzy) {
        droga(i, n * krok, duzy);
        int h = (int) (n * 31 + i * 977);
        double m = (duzy ? 15 : 1.45) * (.55 + ul(h, 6) * .7) * ((n & 1) == 0 ? 1 : -1), k = ul(h, 7) * 1.2 + n * .3;
        bx += Math.cos(k) * m; bz += Math.sin(k) * m; by += (ul(h, 8) - .5) * (duzy ? 11 : 1.3);
    }
    /** Ogon tuż przed oczami zasłaniałby pół ekranu, więc zwęża się i znika, zanim podleci. */
    private static float zDala(float x, float y, float z) { return Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1.3f) / 2.2f, 0, 1); }
    private static void zOgonem(int rodz, int i, double s, float l, float lw, float wys, float roz, float ogon, float jas, int kol, int dr) {
        boolean duzy = wys > 0;
        double faza = ul(i, 9) * 1000;
        s += faza;
        double hx, hy, hz;
        double krok = (duzy ? 1.15 : .62) * (.85 + ul(i, 11) * .4);
        long nn = 0;
        float bieg = 1;
        if (rodz == ZYGZAKI) { // skok jak cios: rusza ostro, hamuje, chwila bezruchu i w druga strone
            nn = (long) Math.floor(s / krok);
            double f = Math.min(1, (s / krok - nn) / .62);
            bieg = (float) (1 - Math.pow(1 - f, 3.2));
            zalamanie(i, nn, krok, duzy); double ax = bx, ay = by, az = bz;
            zalamanie(i, nn + 1, krok, duzy);
            hx = ax + (bx - ax) * bieg; hy = ay + (by - ay) * bieg; hz = az + (bz - az) * bieg;
        } else { droga(i, s, duzy); hx = bx; hy = by; hz = bz; }
        // głowa zawija się wokół gracza, a ogon idzie za nią
        float x = zawin(ul(i, 1) * l + hx - kx, l), z = zawin(ul(i, 3) * l + hz - kz, l), y = duzy ? (float) (wys + ul(i, 2) * lw + hy + ziemia() - ky) : zawin(ul(i, 2) * lw + hy - ky, lw) + 1;
        float kraj = Mth.clamp((1 - Mth.sqrt(x * x + z * z) / (l / 2)) * 4, 0, 1), al = jas * kraj * (duzy ? 1 : zDala(x, y, z));
        if (!duzy) al *= Mth.clamp((1 - Math.abs(y) / (lw / 2)) * 4, 0, 1);
        if (al < .01f) return;
        if (rodz == ZYGZAKI) {
            for (long k = nn; k > nn - 14; k--) {
                float wiek = (float) ((s - k * krok) / Math.max(krok * 1.05, ogon));
                if (wiek >= 1) break;
                zalamanie(i, k, krok, duzy); double ax = bx - hx, ay = by - hy, az = bz - hz;
                zalamanie(i, k + 1, krok, duzy); double cx = bx - hx, cy = by - hy, cz = bz - hz;
                ciecie(i * 37 + (int) (k * 11 & 1023), (float) (x + ax), (float) (y + ay), (float) (z + az), (float) (x + cx), (float) (y + cy), (float) (z + cz), (k & 1) == 0 ? .06f : -.06f, duzy ? roz : roz * zDala((float) (x + (ax + cx) / 2), (float) (y + (ay + cy) / 2), (float) (z + (az + cz) / 2)), wiek, k == nn ? bieg : 1, Styl.alfa(kol, al), dr);
            }
            float bl = 1 - Mth.clamp((float) ((s - nn * krok) / .22), 0, 1);
            if (bl > 0) { farba(41, i, Styl.alfa(kol, al * bl), dr); zalamanie(i, nn, krok, duzy); obrazek((float) (x + bx - hx), (float) (y + by - hy), (float) (z + bz - hz), .42f * roz * (.5f + bl * .5f), ul(i, 12) * 3, 0, 0); }
            return;
        }
        if (rodz == KARPIE) { karp(i, s, x, y, z, hx, hy, hz, duzy, roz, al, kol, dr); return; }
        int m = duzy ? 40 : 30;
        float g = (rodz == WIATR ? .05f : rodz == DUSZKI ? .42f : .30f) * roz;
        if (rodz == DUSZKI) { m = 26; ogon = Math.min(ogon, 3) * (duzy ? 1.1f : .85f); }
        double zycie = 0;
        if (rodz == WIATR) { // nitka wiatru: pojawia się, zakręca pętlę i znika
            double okres = 3.4 + ul(i, 6) * 3, ff = s / okres - Math.floor(s / okres);
            zycie = ff; al *= Mth.clamp((float) Math.min(ff * 5, (1 - ff) * 4), 0, 1);
            if (al < .01f) return;
        }
        for (int k = 0; k < m; k++) {
            float u = k / (m - 1f);
            double t = s - u * ogon;
            droga(i, t, duzy);
            double ox = 0, oy = 0;
            if (rodz == WIATR) { double p = Mth.clamp((zycie - u * .35 - .35) / .3, 0, 1) * Math.PI * 2; ox = Math.sin(p) * .5 * roz; oy = (1 - Math.cos(p)) * .5 * roz; }
            X[k] = (float) (x + bx - hx + ox); Y[k] = (float) (y + by - hy + oy); Z[k] = (float) (z + bz - hz);
            U[k] = u * ogon * (duzy ? 2 : 3); W[k] = u;
            S[k] = g * (rodz == 20 ? 1.4f * Mth.sin((float) Math.PI * (float) Math.sqrt(u * .96f + .02f)) : 1) * (duzy ? 1 : zDala(X[k], Y[k], Z[k]));
        }
        if (rodz == 20) { // smok ze światła: szeroka wstęga jak jedwab
            farba(3, i, Styl.alfa(kol, al), dr);
            for (int k = 0; k < m; k++) { int a = Math.max(0, k - 1), b = Math.min(m - 1, k + 1); float tx = X[b] - X[a], tz = Z[b] - Z[a], d = Math.max(1e-4f, Mth.sqrt(tx * tx + tz * tz)), f = Mth.sin(U[k] * .8f - czas * .8f + i) * .9f; BX[k] = -tz / d * Mth.sin(f); BY[k] = Mth.cos(f); BZ[k] = tx / d * Mth.sin(f); W[k] = .30f + .70f * W[k]; }
            wstega(m, 0); return;
        }
        farba(rodz == WIATR ? 12 : 16, i, Styl.alfa(kol, al), dr);
        doKamery(m); wstega(m, 0);
        if (rodz == DUSZKI) { farba(53, i, Styl.alfa(kol, al), dr); obrazek(x, y, z, .55f * roz, 0, 0, 0); }
        if (rodz == DUSZKI && !duzy && Iskry.los() < .05f) Iskry.dodaj(40, x + kx, y + ky, z + kz, (Iskry.los() - .5f) * .5f, .2f + Iskry.los() * .5f, (Iskry.los() - .5f) * .5f, .8f + Iskry.los() * .8f, .03f * roz, -.3f, Styl.alfa(kol, al), dr);
    }
    /** Jedno ostrze zygzaka: lekko wygięte, zwrócone do kamery. */
    private static void ciecie(int zi, float x0, float y0, float z0, float x1, float y1, float z1, float luk, float roz, float wiek, float bieg, int kol, int dr) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, dl = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (dl < 1e-3f) return;
        float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2, cx = dy * mz - dz * my, cy = dz * mx - dx * mz, cz = dx * my - dy * mx, d = Math.max(1e-3f, Mth.sqrt(cx * cx + cy * cy + cz * cz)) / (dl * luk);
        int m = 14;
        for (int k = 0; k < m; k++) { float u = k / (m - 1f), h = 4 * u * (1 - u); X[k] = x0 + dx * u + cx / d * h; Y[k] = y0 + dy * u + cy / d * h; Z[k] = z0 + dz * u + cz / d * h; U[k] = u; W[k] = wiek; S[k] = .46f * Math.min(roz * 1.2f, .35f * roz + dl * .30f); }
        farba(15, zi, kol, dr);
        doKamery(m);
        // pusta strona łuku zawsze po tej samej stronie, żeby smugi szły za ostrzem
        if (luk < 0) for (int k = 0; k < m; k++) { BX[k] = -BX[k]; BY[k] = -BY[k]; BZ[k] = -BZ[k]; }
        wstega(m, bieg);
    }

    // ------------------------------------------------------------------ żywe stworzenia
    private static float jasno = 1;
    private static void swiatlo(LocalPlayer p) {
        if (p == null) { jasno = nocWOknie ? .22f : 1; return; }
        long t = p.level().getDayTime() % 24000;
        float dzien = p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD ? Mth.clamp(Mth.cos((t - 6000) / 24000f * Mth.TWO_PI) * 2.2f + .5f, .16f, 1) * (1 - .3f * p.level().getRainLevel(1)) : .55f;
        var b = p.blockPosition();
        float cel = Math.max(p.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, b) / 15f * dzien, p.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, b) / 15f);
        jasno += (Math.max(.10f, cel) - jasno) * .06f;
    }
    private static void motyl(int i, double s, float l, float lw, float roz, float jas, int kol, int dr) {
        double f = s * .8 + ul(i, 9) * 1000;
        droga(i, f - .12, false); double qx = bx, qy = by, qz = bz;
        droga(i, f, false);
        double vx = bx - qx, vz = bz - qz, dl = Math.max(1e-4, Math.sqrt(vx * vx + vz * vz));
        // macha seriami, a między nimi szybuje; każde machnięcie podbija go w górę
        double takt = s * 1.0 + ul(i, 10) * 20, seria = Mth.clamp((float) (Math.sin(takt * .9) * 3 + 1.6), 0, 1), faza = s * (52 + ul(i, 12) * 16);
        float mach = (float) (.5 + .5 * Math.sin(faza)), kat = Mth.lerp((float) seria, .30f + .10f * Mth.sin((float) takt * 2), -.45f + 1.75f * mach);
        float x = zawin(ul(i, 1) * l + bx - kx, l), z = zawin(ul(i, 3) * l + bz - kz, l), y = zawin(ul(i, 2) * lw * .7 + by * 1.4 + (1 - mach) * .10 * seria - ky, lw * .62f) + lw * .02f, od = x * x + y * y + z * z;
        float kraj = Math.min(1 - Mth.sqrt(x * x + z * z) / (l / 2), 1 - Math.abs(y - lw * .02f) / (lw * .31f)), al = jas * Mth.clamp(kraj * 4, 0, 1) * Mth.clamp((od - .4f) * 1.5f, 0, 1);
        if (al < .02f || !miejsce(4)) return;
        float fx = (float) (vx / dl), fz = (float) (vz / dl), poch = .32f, c = Mth.cos(poch), si = Mth.sin(poch);
        // przód, bok i góra ciała
        float ax = fx * c, ay = si, az = fz * c, rx = -fz, rz = fx, ux = -fx * si, uy = c, uz = -fz * si, g = .30f * roz * (.75f + ul(i, 4) * .5f), sk = Mth.sin(kat), ck = Mth.cos(kat);
        int gat = Moduly.POWIETRZE_GATUNEK.v == 0 ? (int) (ul(i, 13) * 7.99f) : Moduly.POWIETRZE_GATUNEK.v - 1;
        float po = Moduly.POWIETRZE_SWIECA.v ? 1 : 0;
        farba(44, gat + (Moduly.POWIETRZE_PRZEBARW.v ? 16 : 0), Styl.alfa(kol, al), dr);
        for (int st = -1; st <= 1; st += 2) {
            float ox = rx * st * ck + ux * sk, oy = uy * sk, oz = rz * st * ck + uz * sk, ny = Math.abs(uy * ck), h = .53f * g * 1.0f;
            kartka(x + ox * g * .5f + ax * g * .03f, y + oy * g * .5f + ay * g * .03f, z + oz * g * .5f + az * g * .03f, ox * h, oy * h, oz * h, ax * h, ay * h, az * h, jasno * (.62f + .38f * ny), po);
        }
        // tułów zawsze widać, bo obraca się do patrzącego wokół własnej osi
        float bx2 = ay * z - az * y, by2 = az * x - ax * z, bz2 = ax * y - ay * x, d = Math.max(1e-4f, Mth.sqrt(bx2 * bx2 + by2 * by2 + bz2 * bz2)), w = g * .17f / d, h = g * .40f;
        farba(51, i, Styl.alfa(0xFFFFFFFF, al), dr);
        kartka(x, y, z, bx2 * w, by2 * w, bz2 * w, ax * h, ay * h, az * h, jasno, 0);
    }
    /** Karp płynie po swojej drodze, a fala idzie przez całe ciało aż do ogona. */
    private static void karp(int i, double s, float x, float y, float z, double hx, double hy, double hz, boolean duzy, float roz, float al, int kol, int dr) {
        int m = 18;
        float L = 1.45f * roz * (.75f + ul(i, 4) * .5f);
        droga(i, s - .4, duzy);
        double dx = hx - bx, dy = (hy - by) * .5, dz = hz - bz, d = Math.max(1e-4, Math.sqrt(dx * dx + dy * dy + dz * dz));
        droga(i, s - 1.4, duzy);
        double ex = hx - bx, ey = (hy - by) * .5, ez = hz - bz, e = Math.max(1e-4, Math.sqrt(ex * ex + ey * ey + ez * ez));
        for (int k = 0; k < m; k++) {
            float u = k / (m - 1f); double t = u * u * .45, qx = dx / d * (1 - t) + ex / e * t, qy = dy / d * (1 - t) + ey / e * t, qz = dz / d * (1 - t) + ez / e * t;
            X[k] = (float) (x - qx * u * L); Y[k] = (float) (y - qy * u * L); Z[k] = (float) (z - qz * u * L); U[k] = u; W[k] = Math.min(1, jasno * 1.05f); S[k] = L * .5f;
        }
        doKamery(m);
        for (int k = 0; k < m; k++) { float u = U[k], f = Mth.sin(u * 5.2f - (float) s * (duzy ? 2.6f : 6.5f) + i) * L * (.012f + .10f * u * u); X[k] += BX[k] * f; Y[k] += BY[k] * f; Z[k] += BZ[k] * f; }
        doKamery(m);
        farba(17, i % 4 + (Moduly.POWIETRZE_PRZEBARW.v ? 16 : 0), Styl.alfa(kol, al), dr);
        wstega(m, Moduly.POWIETRZE_SWIECA.v ? 1 : .25f);
    }
    private static void lampion(LocalPlayer p, int i, double s, float l, float wys, float roz, float jas, int kol, int dr) {
        float a = ul(i, 1), b = ul(i, 2), c = ul(i, 3), d = ul(i, 4), lw = 60;
        float x = zawin(a * l + s * .8 + Math.sin(s * .13 + d * 9) * 6 - kx, l), z = zawin(c * l + s * .35 + Math.cos(s * .11 + a * 9) * 6 - kz, l), y = (float) (((b * lw + s * (.7 + d * .6)) % lw) + wys * .45 + (p == null ? ky - 1.62 : p.getY()) - ky), h = (float) ((b * lw + s * (.7 + d * .6)) % lw) / lw;
        float al = jas * Mth.clamp((1 - Mth.sqrt(x * x + z * z) / (l / 2)) * 4, 0, 1) * Math.min(1, Math.min(h * 6, (1 - h) * 4));
        if (al < .01f) return;
        farba(52, i, Styl.alfa(kol, al), dr);
        obrazek(x, y, z, 2.3f * roz * (.7f + a * .6f), Mth.sin((float) (s * .5 + a * 20)) * .08f, 0, 0);
    }

    /** Prosty odcinek z okrągłymi końcami, zwrócony do kamery. */
    private static void odcinek(float x0, float y0, float z0, float x1, float y1, float z1, float g0, float g1, float w0, float w1) {
        if (!miejsce(1)) return;
        float tx = x1 - x0, ty = y1 - y0, tz = z1 - z0, dl = Mth.sqrt(tx * tx + ty * ty + tz * tz);
        if (dl < 1e-4f) return;
        tx /= dl; ty /= dl; tz /= dl;
        float cx = ty * z0 - tz * y0, cy = tz * x0 - tx * z0, cz = tx * y0 - ty * x0, d = Mth.sqrt(cx * cx + cy * cy + cz * cz);
        if (d < 1e-4f) return;
        float a = g0 * 4 / d, b = g1 * 4 / d, k0 = g0 * 4, k1 = g1 * 4, L = dl / k0, par = Math.min(1, L / 64);
        x0 -= tx * k0; y0 -= ty * k0; z0 -= tz * k0; x1 += tx * k1; y1 += ty * k1; z1 += tz * k1;
        w(x0 - cx * a, y0 - cy * a, z0 - cz * a, -1, -1, w0, par); w(x1 - cx * b, y1 - cy * b, z1 - cz * b, L + 1, -1, w1, par); w(x1 + cx * b, y1 + cy * b, z1 + cz * b, L + 1, 1, w1, par); w(x0 + cx * a, y0 + cy * a, z0 + cz * a, -1, 1, w0, par);
    }

    // ------------------------------------------------------------------ tylko na niebie
    private static void meteor(int i, double s, float wys, float roz, float ogon, float jas, int kol, int dr) {
        double okres = 3 + ul(i, 1) * 5, f = s / okres + ul(i, 2);
        int nr = (int) Math.floor(f) * 37 + i * 1009;
        float u = (float) (f - Math.floor(f)) * (float) okres / 1.7f;
        if (u > 1.5f) return;
        float k = ul(nr, 3) * Mth.TWO_PI, od = 60 + ul(nr, 4) * 70, kier = k + 1.9f + (ul(nr, 5) - .5f), dl = 110, gg = wys * .9f + 30 + ul(nr, 6) * 30;
        float px = Mth.cos(k) * od, pz = Mth.sin(k) * od, tx = Mth.cos(kier), tz = Mth.sin(kier), ty = -.42f - ul(nr, 7) * .3f;
        int m = 14;
        for (int j = 0; j < m; j++) { float w = j / (m - 1f), d = u * dl - w * 26 * ogon * .5f; X[j] = px + tx * d; Y[j] = gg + ty * d; Z[j] = pz + tz * d; U[j] = w * 20; W[j] = w; S[j] = 1.5f * roz; }
        float al = jas * Mth.clamp(u * 6, 0, 1) * Mth.clamp((1.5f - u) * 2.2f, 0, 1);
        farba(13, nr, Styl.alfa(kol, al), dr); doKamery(m); wstega(m, 0);
        farba(41, nr, Styl.alfa(kol, al), dr); obrazek(X[0], Y[0], Z[0], 2.6f * roz, 0, 0, 0);
    }
    private static void ptaki(int g, int ile, double s, float l, float wys, float roz, float jas, int kol) {
        droga(g + 300, s * .7, true);
        double x0 = bx, z0 = bz, y0 = by; droga(g + 300, s * .7 + .2, true);
        double tx = bx - x0, tz = bz - z0, d = Math.max(1e-4, Math.sqrt(tx * tx + tz * tz)); tx /= d; tz /= d;
        float cx = zawin(ul(g, 1) * l + x0 - kx, l), cz = zawin(ul(g, 3) * l + z0 - kz, l), cy = (float) (wys * .8 + y0 * .4 + ul(g, 2) * 12 + ziemia() - ky), kraj = Mth.clamp((1 - Mth.sqrt(cx * cx + cz * cz) / (l / 2)) * 4, 0, 1);
        for (int j = 0; j < ile; j++) {
            int rz = (j + 1) / 2, st = j % 2 == 0 ? 1 : -1; double wt = -rz * 2.6, wb = st * rz * 2.1;
            farba(45, j, Styl.alfa(kol, jas * kraj), kol);
            obrazek((float) (cx + tx * wt - tz * wb), cy + Mth.sin((float) s * 1.1f + j) * .5f, (float) (cz + tz * wt + tx * wb), 2.0f * roz, 0, 0, .5f + .5f * Mth.sin((float) (s * 6.5 + j * .8 + g)));
        }
    }
    /** Pioruny w chmurach: krótkie rozgałęzione błyski daleko nad głową. */
    private static void piorun(int i, double s, float wys, float roz, float jas, int kol, int dr) {
        double okres = 1.8 + ul(i, 1) * 3.4, f = s / okres + ul(i, 2);
        int nr = (int) Math.floor(f) * 37 + i * 1009;
        float u = (float) (f - Math.floor(f)) * (float) okres;
        if (u > .42f) return;
        float al = jas * (u < .06f ? 1 : u < .11f ? .25f : (float) Math.pow(1 - (u - .11f) / .31f, 1.4)), k = ul(nr, 3) * Mth.TWO_PI, od = 55 + ul(nr, 4) * 50;
        farba(11, nr, Styl.alfa(kol, al), dr);
        galaz(nr, Mth.cos(k) * od, wys + 30, Mth.sin(k) * od, ul(nr, 5) * Mth.TWO_PI, 12, .42f * roz, 0);
    }
    private static void galaz(int nr, float x, float y, float z, float kier, int ile, float g, int gl) {
        for (int j = 0; j < ile; j++) {
            int h = nr * 131 + j * 17 + gl * 7919; float kk = kier + (ul(h, 1) - .5f) * 2.2f, d = 3.5f + ul(h, 2) * 4, nx = x + Mth.cos(kk) * d, ny = y - 1.2f - ul(h, 3) * 4.2f, nz = z + Mth.sin(kk) * d, w = j / (float) ile * .7f;
            odcinek(x, y, z, nx, ny, nz, g, g, w, w + .06f);
            if (gl < 1 && ul(h, 4) > .62f) galaz(h, nx, ny, nz, kk + (ul(h, 5) - .5f) * 3, 5, g * .55f, gl + 1);
            x = nx; y = ny; z = nz;
        }
    }
}
