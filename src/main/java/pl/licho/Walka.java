package pl.licho;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import pl.licho.efekt.Swiat;
import pl.licho.ust.Moduly;

/** Co się dzieje w walce. Zbiera tylko to, co gra i tak pokazuje; niczego nie wysyła na serwer. */
public final class Walka {
    public static float zasieg;
    public static long czasCiosu, czasTrafienia, czasTarczy;
    public static int combo;
    public static boolean krytyk;
    /** Ostatnio trafiony, do znacznika celu. */
    public static Entity cel;
    private static Entity bity;
    private static boolean mozeKryt;
    private static Vec3 punkt = Vec3.ZERO;
    private static final Entity[] OFIARY = new Entity[8];
    private static final long[] KIEDY = new long[8];
    private static int nr;
    private Walka() { }

    // Bieżąca walka, do podsumowania na końcu.
    private static int wCiosy, wTraf, wKryt, wCombo, wObr;
    private static long wOd, wRuch;
    private static final java.util.UUID[] TOT_KTO = new java.util.UUID[8];
    private static final int[] TOT_ILE = new int[8];
    private static final long[] TOT_KIEDY = new long[8];
    private static int nt;

    /** Czy w ostatnich ośmiu sekundach gracz bił albo obrywał. */
    public static boolean trwa() { return wRuch != 0 && pl.licho.Zegar.ms() - wRuch < 8000; }
    private static void walka(long t) { if (t - wRuch > 12_000) { wCiosy = wTraf = wKryt = wCombo = wObr = 0; wOd = t; pl.licho.hud.Podsumowanie.schowaj(); } wRuch = t; }
    /** Kliknięcie w walce, także nietrafione. Kopanie bloków się nie liczy. */
    public static void zamach() {
        HitResult h = Minecraft.getInstance().hitResult;
        if (h != null && h.getType() == HitResult.Type.BLOCK) return;
        if (h != null && h.getType() == HitResult.Type.ENTITY) walka(pl.licho.Zegar.ms());
        if (pl.licho.Zegar.ms() - wRuch < 12_000) wCiosy++;
    }
    private static void koniecWalki(boolean wygrana, String kto) {
        if(wRuch!=0) pl.licho.ust.Studio.fight(wygrana,wTraf,wCiosy,wKryt,wCombo,wObr,pl.licho.Zegar.ms()-wOd);
        if (wTraf >= 2 && pl.licho.hud.Hud.WYNIK.wl) pl.licho.hud.Podsumowanie.pokazWynik(wygrana, kto, wTraf, wCiosy, wKryt, wCombo, wObr, pl.licho.Zegar.ms() - wOd);
        wRuch = 0;
    }
    public static void totem(Entity e) {
        if (e == Minecraft.getInstance().player) { Dzwieki.totem(); pl.licho.hud.Wyspa.totem(); }
        long t = pl.licho.Zegar.ms();
        int i = 0;
        while (i < 8 && !e.getUUID().equals(TOT_KTO[i])) i++;
        if (i == 8) { i = nt++ & 7; TOT_KTO[i] = e.getUUID(); TOT_ILE[i] = 0; }
        if (t - TOT_KIEDY[i] > 60_000) TOT_ILE[i] = 0;
        TOT_ILE[i]++; TOT_KIEDY[i] = t;
    }
    public static int totemy(Entity e) { for (int i = 0; i < 8; i++) if (e.getUUID().equals(TOT_KTO[i])) return pl.licho.Zegar.ms() - TOT_KIEDY[i] > 60_000 ? 0 : TOT_ILE[i]; return 0; }

    /** Czy gracz trafił tę istotę w ostatnich pięciu sekundach. */
    public static boolean niedawno(Entity e) { for (int i = 0; i < OFIARY.length; i++) if (OFIARY[i] == e) return pl.licho.Zegar.ms() - KIEDY[i] < 5000; return false; }
    /** Gracz uderzył (przed wysłaniem ciosu). */
    public static void cios(Player p, Entity e) {
        long t = pl.licho.Zegar.ms();
        HitResult h = Minecraft.getInstance().hitResult;
        punkt = h != null && h.getType() == HitResult.Type.ENTITY ? h.getLocation() : e.getBoundingBox().getCenter();
        zasieg = (float) punkt.distanceTo(p.getEyePosition());
        czasCiosu = t;
        bity = e;
        mozeKryt = p.getAttackStrengthScale(.5f) > .9f && p.fallDistance > 0 && !p.onGround() && !p.onClimbable() && !p.isInWater() && !p.hasEffect(MobEffects.BLINDNESS) && !p.isPassenger() && !p.isSprinting();
    }

    /** Dźwięk pękającej tarczy słyszą wszyscy obok. Znak pokazuje się tylko wtedy, gdy to był Twój cios. */
    public static void tarcza(double x, double y, double z) {
        long t = pl.licho.Zegar.ms();
        if (bity != null && t - czasCiosu < 600 && bity.distanceToSqr(x, y, z) < 9) czasTarczy = t;
    }

    /** Serwer potwierdził obrażenia. */
    public static void obrazenia(Entity e, Entity sprawca) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player) { if (sprawca != null && sprawca != e) { combo = 0; walka(pl.licho.Zegar.ms()); wObr++; } return; }
        long t = pl.licho.Zegar.ms();
        boolean moj = sprawca == mc.player && sprawca != null || sprawca == null && e == bity && t - czasCiosu < 500;
        if (!moj || !(e instanceof LivingEntity)) return;
        boolean wrecz = e == bity && t - czasCiosu < 700;
        krytyk = wrecz && mozeKryt;
        czasTrafienia = t;
        combo = t - ostatnieTrafienie > 3000 ? 1 : combo + 1;
        ostatnieTrafienie = t;
        walka(t); wTraf++; if (krytyk) wKryt++; wCombo = Math.max(wCombo, combo);
        cel = e;
        int i = 0;
        while (i < OFIARY.length && OFIARY[i] != e) i++;
        if (i == OFIARY.length) { i = nr++ & 7; OFIARY[i] = e; }
        KIEDY[i] = t;
        if (wrecz) pl.licho.bron.Zbrojownia.trafienie(krytyk);
        Vec3 gdzie = wrecz ? punkt : e.getBoundingBox().getCenter();
        Swiat.trafienie(e, gdzie, krytyk);
        if (Moduly.TRAFIENIE.wl && Moduly.TRAF_DZW.v > 0) Dzwieki.trafienie(Moduly.TRAF_DZW.v, Moduly.TRAF_GLOS.f() / 100, krytyk);
    }
    private static long ostatnieTrafienie;

    public static void tick(Minecraft mc) {
        long t = pl.licho.Zegar.ms();
        if (wRuch != 0 && mc.player != null && mc.player.isDeadOrDying()) koniecWalki(false, "");
        if (combo > 0 && t - ostatnieTrafienie > 3000) combo = 0;
        if (cel != null && (cel.isRemoved() || !cel.isAlive() || t - ostatnieTrafienie > Moduly.ZNACZNIK_CZAS.v * 1000)) cel = null;
        for (int i = 0; i < OFIARY.length; i++) {
            if (!(OFIARY[i] instanceof LivingEntity e)) continue;
            if (e.isDeadOrDying()) {
                if (t - KIEDY[i] < 5000) { if (!pl.licho.powtorki.Powtorka.trwa()) pl.licho.ust.Studio.kills++; pl.licho.bron.Zbrojownia.zabojstwo(); Dzwieki.zabojstwo(); }
                if (t - KIEDY[i] < 5000 && e instanceof Player) pl.licho.powtorki.Nagrywanie.znacznik("zabojstwo");
                if (t - KIEDY[i] < 5000 && e instanceof Player) pl.licho.hud.Wyspa.zabojstwo(e.getName().getString(), wTraf, wKryt);
                if (t - KIEDY[i] < 5000 && (e instanceof Player || pl.licho.hud.Podsumowanie.moby.v)) koniecWalki(true, e.getName().getString());
                if (t - KIEDY[i] < 5000 && pl.licho.efekt.Finisher.pasuje(e)) pl.licho.efekt.Finisher.start(e);
                else if (t - KIEDY[i] < 5000 && Moduly.OKO.wl && (!Moduly.OKO_GRACZE.v || e instanceof Player)) Swiat.zabojstwo(e);
                OFIARY[i] = null;
            } else if (e.isRemoved() || t - KIEDY[i] > 10000) OFIARY[i] = null;
        }
        if (mc.level == null) wyczysc();
    }
    public static void wyczysc() { cel = bity = null; combo = 0; wRuch = 0; pl.licho.hud.Odnowienia.wyczysc(); java.util.Arrays.fill(OFIARY, null); }
}
