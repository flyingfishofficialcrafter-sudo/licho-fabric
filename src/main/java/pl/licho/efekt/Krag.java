package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Moduly;

/** Kręgi na ziemi: przy skoku, przy lądowaniu, pod trafionym przeciwnikiem. */
final class Krag {
    static final int NACIECIE = 0, ZRENICA = 1, FALA = 2, RUNY = 3, ROZLAM = 4, PODMUCH = 5, KWIAT = 6, PIKSELE = 7, CEL = 8;
    private static final int N = 10;
    private static double[] x = new double[N], y = new double[N], z = new double[N];
    private static long[] od = new long[N];
    private static float[] sila = new float[N], obrot = new float[N];
    private static int nr;
    private static boolean naZiemi = true;
    private static double spadek;
    private Krag() { }

    static void wyczysc() { java.util.Arrays.fill(od, 0); }
    static boolean jest() { if (Moduly.ZNACZNIK.wl && Moduly.ZNACZNIK_STYL.v == 0 && Walka.cel != null) return true; for (long l : od) if (l != 0) return true; return false; }

    static void nowy(LocalPlayer p, double px, double py, double pz, float s) { nowy(p.getYRot(), px, py, pz, s); }
    static void nowy(float kier, double px, double py, double pz, float s) {
        int i = nr++ % N;
        boolean pik = Moduly.KREGI_STYL.v == PIKSELE;
        x[i] = pik ? Math.round(px * 16) / 16.0 : px; y[i] = py; z[i] = pik ? Math.round(pz * 16) / 16.0 : pz; od[i] = pl.licho.Zegar.ms(); sila[i] = s; obrot[i] = ((kier / 360) % 1 + 1) % 1;
        if (!Moduly.KREGI_PYL.v) return;
        int kol = 0xFF000000 | Moduly.KREGI_KOL.kolor(), dr = drugi(Moduly.KREGI_KOL2_WL, Moduly.KREGI_KOL2, kol), ile = Math.round((Moduly.KREGI_STYL.v == ROZLAM ? 26 : 14) * s * Moduly.EFEKTY_ILE.f() / 100);
        float r = Moduly.KREGI_ROZM.f() * s;
        for (int k = 0; k < ile; k++) {
            float a = (k + Iskry.los()) / ile * Mth.TWO_PI, v = r * (.8f + Iskry.los() * 1.1f);
            Iskry.dodaj(Moduly.KREGI_STYL.v == KWIAT ? 42 : 40, px + Mth.cos(a) * r * .25, py + .08, pz + Mth.sin(a) * r * .25, Mth.cos(a) * v, .5f + Iskry.los() * (Moduly.KREGI_STYL.v == ROZLAM ? 3.4f : 1.5f), Mth.sin(a) * v, .5f + Iskry.los() * .6f, (Moduly.KREGI_STYL.v == KWIAT ? .06f : .035f) * (.6f + Iskry.los()), 3.2f, kol, dr);
        }
    }

    /** Światło pada na podłogę, więc zza ściany albo przez cienki strop nie może się pokazać. */
    private static boolean widac;
    static void tick(LocalPlayer p) {
        widac = Moduly.ZNACZNIK.wl && Walka.cel != null && p.hasLineOfSight(Walka.cel);
        boolean g = p.onGround();
        if (Moduly.KREGI.wl && !p.isSpectator() && !p.isInWater() && !p.isInvisible()) {
            if (naZiemi && !g && p.getDeltaMovement().y > .15 && Moduly.KREGI_SKOK.v) nowy(p, p.xo, p.yo, p.zo, 1);
            else if (!naZiemi && g && spadek > .9 && Moduly.KREGI_LAD.v) nowy(p, p.getX(), p.getY(), p.getZ(), Moduly.KREGI_SILA.v ? (float) Mth.clamp(.75 + spadek * .12, .8, 2.2) : 1);
        }
        if (!g) spadek = Math.max(spadek, p.fallDistance); else spadek = 0;
        naZiemi = g;
    }

    static void dodaj(long t, float pt) {
        if (Moduly.KREGI.wl) {
            float czas = Moduly.KREGI_CZAS.f() * 1000;
            int styl = Moduly.KREGI_STYL.v, kol = Moduly.KREGI_KOL.kolor(), dr = drugi(Moduly.KREGI_KOL2_WL, Moduly.KREGI_KOL2, kol);
            kol = Styl.alfa(0xFF000000 | kol, Moduly.KREGI_JASN.f() / 100);
            for (int i = 0; i < N; i++) {
                if (od[i] == 0) continue;
                float w = (t - od[i]) / czas, r = Moduly.KREGI_ROZM.f() * sila[i];
                if (w >= 1) { od[i] = 0; continue; }
                dekal(styl, i * 131 + nr * 17 & 1023, x[i], y[i], z[i], r, 1.6f, w, obrot[i], kol, dr);
                if (Moduly.KREGI_SCIANA.v) sciana(i, r, w, kol, dr);
            }
        } else wyczysc();
        Entity c = Walka.cel;
        if (Moduly.ZNACZNIK.wl && Moduly.ZNACZNIK_STYL.v == 0 && c != null && widac && !c.isInvisible()) {
            float zost = Moduly.ZNACZNIK_CZAS.f() * 1000 - (t - Walka.czasTrafienia);
            if (zost > 0) cel(c.getPosition(pt), c.getBbWidth(), t, zost);
        }
    }
    static void cel(Vec3 v, float szer, long t, float zost) {
        int kol = Moduly.ZNACZNIK_KOL.kolor();
        float po = Math.min(1, (t - Walka.czasTrafienia) / 160f);
        dekal(CEL, 3, v.x, v.y, v.z, (szer / 2 + .75f) * (1 + .18f * (1 - po)), 1.3f, 1 - Math.min(1, zost / 500), Mth.clamp(Moduly.ZNACZNIK_SZYB.f() / 2, 0, 1), kol, brzeg(kol));
    }

    /** Pionowe światło nad brzegiem kręgu. */
    private static void sciana(int i, float r, float w, int kol, int dr) {
        float e = 1 - (1 - w) * (1 - w) * (1 - w), rr = r * .92f * e, h = Moduly.KREGI_SCIANA_WYS.f() * (1 - w * .4f), a = 1 - w;
        int n = 40;
        if (!miejsce(n) || rr < .05f) return;
        farba(14, i * 77, Styl.alfa(kol, a * a * .9f), dr);
        float cx = (float) (x[i] - kx), cy = (float) (y[i] - ky) + .02f, cz = (float) (z[i] - kz);
        for (int k = 0; k < n; k++) {
            float a0 = k * Mth.TWO_PI / n, a1 = (k + 1) * Mth.TWO_PI / n, x0 = cx + Mth.cos(a0) * rr, z0 = cz + Mth.sin(a0) * rr, x1 = cx + Mth.cos(a1) * rr, z1 = cz + Mth.sin(a1) * rr;
            w(x0, cy, z0, k / (float) n, 0, w, 0); w(x1, cy, z1, (k + 1) / (float) n, 0, w, 0); w(x1, cy + h, z1, (k + 1) / (float) n, 1, w, 0); w(x0, cy + h, z0, k / (float) n, 1, w, 0);
        }
    }

    /** Błysk w miejscu trafienia. Pokazuje się dopiero, gdy cios naprawdę wszedł. */
    static void trafienie(Vec3 v, boolean kryt) {
        if (!Moduly.BLYSK.wl) return;
        int kol = Moduly.BLYSK_KOL.kolor() | 0xFF000000, dr = drugi(Moduly.BLYSK_KOL2_WL, Moduly.BLYSK_KOL2, kol);
        float s = Moduly.BLYSK_ROZM.f() * (kryt ? 1.35f : 1), cz = Moduly.BLYSK_CZAS.f();
        int styl = Moduly.BLYSK_STYL.v;
        kol = Styl.alfa(kol, Moduly.BLYSK_JASN.f() / 100);
        if (styl == 0 || styl == 3) {
            float k = (Iskry.los() - .5f) * 1.6f;
            Iskry.dodaj(49, v.x, v.y, v.z, 0, 0, 0, cz, 1.35f * s, 0, k, kol, dr);
            if (styl == 0) Iskry.dodaj(50, v.x, v.y, v.z, 0, 0, 0, cz * .6f, .55f * s, 0, Styl.alfa(kol, .55f * Moduly.BLYSK_JASN.f() / 100), dr);
            if (kryt || styl == 3) Iskry.dodaj(49, v.x, v.y, v.z, 0, 0, 0, cz * 1.15f, 1.2f * s, 0, k + 1.35f, kol, dr);
        }
        if (styl == 1 || styl == 3) Iskry.dodaj(50, v.x, v.y, v.z, 0, 0, 0, cz, .85f * s, 0, kol, dr);
        if (styl == 2) for (int i = 0; i < 10; i++) { float a = i / 10f * Mth.TWO_PI; Iskry.dodaj(41, v.x, v.y, v.z, prawo.x * Mth.cos(a) * 3 + gora.x * Mth.sin(a) * 3, prawo.y * Mth.cos(a) * 3 + gora.y * Mth.sin(a) * 3, prawo.z * Mth.cos(a) * 3 + gora.z * Mth.sin(a) * 3, cz * (.8f + Iskry.los() * .6f), .14f * s, 0, kol, dr); }
    }
}
