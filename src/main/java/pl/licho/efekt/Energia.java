package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import pl.licho.Dzwieki;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.ust.Moduly;

/** Energetyk: znak wybija się w miejscu ciosu, a kto się rozpędzi, ciągnie za sobą prąd i zostawia wypalone znaki. */
public final class Energia {
    private static final int N = 12;
    private static final String[] DZWIEK = {"pazury", "byk", "licho"};
    private static double[] x = new double[N], y = new double[N], z = new double[N];
    private static long[] od = new long[N];
    private static float[] obrot = new float[N];
    private static int[] znak = new int[N];
    private static int nr, kolejny;
    private static long bieg, ostatni;
    static boolean pelny;
    static double droga;
    private Energia() { }

    static void wyczysc() { java.util.Arrays.fill(od, 0); pelny = false; bieg = 0; }
    static boolean jest() { if (!Moduly.ENERGIA.wl) return false; if (pelny) return true; for (long l : od) if (l != 0) return true; return false; }
    /** Rozpędzony na tyle, że zwykła smuga zmienia się w ślad pazurów. */
    static boolean smuga() { return pelny && Moduly.SLAD.wl && Moduly.ENERGIA.wl && Moduly.ENE_BIEG.v && Moduly.ENE_SMUGA.v; }
    private static int ktory() { return Moduly.ENE_STYL.v == 3 ? kolejny++ % 3 : Moduly.ENE_STYL.v; }
    static int kolor() { return 0xFF000000 | Moduly.ENE_KOL.kolor(); }
    static int drugiKolor() { return drugi(Moduly.ENE_KOL2_WL, Moduly.ENE_KOL2, kolor()); }

    /** Cios wszedł. Zwraca true, gdy znak zastępuje zwykły błysk. */
    static boolean trafienie(Vec3 v, boolean kryt) {
        if (!Moduly.ENERGIA.wl || !Moduly.ENE_CIOS.v) return false;
        int kiedy = Moduly.ENE_KIEDY.v;
        if (kiedy == 0 && !kryt || kiedy == 1 && Walka.combo % 3 != 0) return false;
        znak(v, kryt);
        return true;
    }
    static void znak(Vec3 v, boolean kryt) {
        int k = ktory(), kol = kolor(), dr = drugiKolor();
        float r = Moduly.ENE_ROZM.f() * (kryt ? 1.15f : 1), cz = Moduly.ENE_CZAS.f();
        // kawałek w stronę oka, żeby znak nie chował się w trafionym
        double dx = kx - v.x, dy = ky - v.y, dz = kz - v.z, d = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), o = Math.min(.45, d * .3) / d;
        Iskry.dodaj(54 + k, v.x + dx * o, v.y + dy * o + (k == 0 ? 0 : .15), v.z + dz * o, 0, .10f, 0, cz, r, 0, k == 0 ? (Iskry.los() - .5f) * .9f : (Iskry.los() - .5f) * .22f, kol, dr);
        int ile = Math.round(16 * Moduly.EFEKTY_ILE.f() / 100);
        for (int i = 0; i < ile; i++) {
            float a = Iskry.los() * Mth.TWO_PI, s = 1.6f + Iskry.los() * 3.6f;
            Iskry.dodaj(i % 5 == 0 ? 48 : 40, v.x, v.y, v.z, Mth.cos(a) * s, .8f + Iskry.los() * 3, Mth.sin(a) * s, .35f + Iskry.los() * .6f, i % 5 == 0 ? .07f + Iskry.los() * .05f : .035f + Iskry.los() * .02f, i % 5 == 0 ? -1.2f : 7, kol, dr);
        }
        Dzwieki.licho(DZWIEK[k], .94f + Iskry.los() * .12f, Moduly.ENE_GLOS.f() / 100);
    }

    static void tick(LocalPlayer p) {
        if (!Moduly.ENERGIA.wl) { if (pelny || bieg != 0) wyczysc(); return; }
        long t = Zegar.ms();
        double v = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        boolean biegnie = Moduly.ENE_BIEG.v && p.isSprinting() && v > .12 && !p.isInvisible() && !p.isSpectator() && !p.isInWater();
        if (biegnie) { ostatni = t; if (bieg == 0) bieg = t; }
        else if (t - ostatni > 260) { bieg = 0; pelny = false; }
        if (bieg == 0) return;
        if (!pelny && biegnie && t - bieg > Moduly.ENE_LADUJ.f() * 1000) {
            pelny = true; droga = 0;
            if (Moduly.ENE_START.v) Dzwieki.licho("energia", 1, Moduly.ENE_GLOS.f() / 100 * .55f);
            int kol = kolor(), dr = drugiKolor();
            for (int i = 0; i < Math.round(22 * Moduly.EFEKTY_ILE.f() / 100); i++) { float a = Iskry.los() * Mth.TWO_PI; Iskry.dodaj(i % 4 == 0 ? 41 : 40, p.getX(), p.getY() + .3 + Iskry.los(), p.getZ(), Mth.cos(a) * 3, Iskry.los() * 2.4f, Mth.sin(a) * 3, .3f + Iskry.los() * .5f, i % 4 == 0 ? .10f : .04f, 4, kol, dr); }
            odcisk(p, 1.25f);
        }
        if (!pelny || !biegnie) return;
        droga += v;
        if (Moduly.ENE_ODCISK.v && droga > Moduly.ENE_CO.f()) { droga = 0; odcisk(p, 1); }
    }
    private static void odcisk(LocalPlayer p, float s) {
        if (!Moduly.ENE_ODCISK.v) return;
        // znak trafia na ziemię pod nogami, także w skoku, byle nie z wysoka
        double py = p.getY();
        BlockPos b = BlockPos.containing(p.getX(), py - .1, p.getZ());
        int w = 0;
        while (w < 3 && p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty()) { b = b.below(); w++; }
        if (w == 3) return;
        double g = b.getY() + p.level().getBlockState(b).getCollisionShape(p.level(), b).max(net.minecraft.core.Direction.Axis.Y);
        odcisk(p.getX(), Math.min(py, g), p.getZ(), p.getYRot(), s);
    }
    static void odcisk(double px, double py, double pz, float kier, float s) {
        int i = nr++ % N;
        x[i] = px; y[i] = py; z[i] = pz; od[i] = Zegar.ms(); znak[i] = ktory() | (s > 1 ? 4 : 0);
        obrot[i] = (((kier + 180) / 360) % 1 + 1) % 1;
    }

    static void dodaj(long t) {
        if (!Moduly.ENERGIA.wl) return;
        float czas = Moduly.ENE_ZOSTAJE.f() * 1000;
        for (int i = 0; i < N; i++) {
            if (od[i] == 0) continue;
            float w = (t - od[i]) / czas;
            if (w >= 1) { od[i] = 0; continue; }
            dekal(9 + (znak[i] & 3), i * 97 & 1023, x[i], y[i], z[i], Moduly.ENE_ROZM.f() * (znak[i] > 3 ? 1.35f : 1), 1.1f, w, obrot[i], Styl.alfa(kolor(), Math.min(1, (t - od[i]) / 70f)), drugiKolor());
        }
    }
}
