package pl.licho.ust;

import com.google.gson.JsonObject;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import pl.licho.hud.Celownik;
import pl.licho.hud.Hud;

/** Ustawienia pod styl walki. Pierwsze użycie zapamiętuje to, co było. */
public final class GotowePvp {
    static JsonObject przed;
    public static final int MIECZ = 0, TOPOR = 1, KRYSZT = 2, MACE = 3, LUK = 4, MIKST = 5, UHC = 6, SMP = 7, TRENING = 8;
    public static final String[] NAZWY = {"Miecz", "Topór i tarcza", "Kryształy i kotwice", "Buława i skrzydła", "Łuk i perły", "Mikstury", "UHC", "Zwykłe SMP", "Trening"};
    public static final String[] OPISY = {"Combo, przeciwnik i wynik walki.", "Odnowienia tarczy, krytyki i znak po jej rozbiciu.", "Mało cząsteczek, cichsze wybuchy, licznik totemów, kryształów i kotwic.", "Prędkość, wysokość spadania i kule wiatru.", "Zasięg, naciąg łuku, strzały i perły.", "Ile zostało mikstur leczenia, Siły i Szybkości.", "Serca, złote jabłka i wczesne ostrzeżenia.", "Spokojny ekran na co dzień: zbroja, jedzenie, koordynaty.", "Wszystko na wierzchu: CPS, zasięg, combo i hitboxy."};
    public static final Item[][] RZECZY = {{Items.NETHERITE_SWORD}, {Items.NETHERITE_AXE, Items.SHIELD}, {Items.END_CRYSTAL, Items.RESPAWN_ANCHOR}, {Items.MACE, Items.ELYTRA}, {Items.BOW, Items.ENDER_PEARL}, {Items.SPLASH_POTION, Items.NETHERITE_SWORD}, {Items.GOLDEN_APPLE, Items.LAVA_BUCKET}, {Items.CAMPFIRE, Items.COMPASS}, {Items.TARGET, Items.WOODEN_SWORD}};
    private static final int[] CELE = {0, 13, 9, 11, 15, 12, 1, 0, 1};
    private GotowePvp() { }

    private static void wl(boolean w, Modul... m) { for (Modul x : m) x.wl = w; }
    private static boolean z(int n, int... ktore) { for (int k : ktore) if (k == n) return true; return false; }
    public static boolean mozeCofnac() { return przed != null; }

    public static void zestaw(int n) {
        if (przed == null) { przed = Konfig.doJson(); przed.remove("pvpPrzed"); }
        boolean walka = n != SMP;
        wl(true, Moduly.CELOWNIK, Moduly.CEL_BRONIE, Moduly.WSKAZ, Moduly.TRAFIENIE, Moduly.WIDOK, Moduly.MALO, Moduly.TOTEMY, Moduly.SPRINT, Hud.ZBROJA, Hud.ZAPASY, Hud.ODNOW, Hud.MIKSTURY);
        wl(walka, Moduly.POGODA, Hud.CEL, Hud.WYNIK);
        wl(z(n, MIECZ, TOPOR, MIKST, TRENING), Hud.COMBO);
        wl(z(n, LUK, TRENING), Hud.ZASIEG);
        wl(n == TRENING, Hud.CPS);
        wl(n == MACE, Hud.PREDKOSC);
        wl(z(n, SMP, UHC), Hud.KOORD);
        wl(z(n, KRYSZT, MACE, LUK, TRENING), Moduly.HITBOXY);
        Moduly.CEL_ATAK.v = true;
        // Własnoręcznie narysowany celownik zostaje. Zestaw podmienia tylko gotowe wzory.
        if (Moduly.CEL_STYL.v < Celownik.STYLE.length - Celownik.WLASNE) Moduly.CEL_STYL.v = CELE[n];
        Moduly.WSK_LUK.v = Moduly.WSK_JEDZ.v = true; Moduly.WSK_KRYT.v = z(n, MIECZ, TOPOR, MIKST, UHC, TRENING); Moduly.WSK_MACE.v = z(n, MACE, TRENING, SMP);
        Moduly.HIT_GRACZE.v = true; Moduly.HIT_MOBY.v = n == TRENING; Moduly.HIT_INNE.v = n == KRYSZT; Moduly.HIT_POCISKI.v = z(n, LUK, MACE); Moduly.HIT_PRZEDM.v = false;
        Hud.ZAP_TOTEM.v = z(n, KRYSZT, MACE, SMP, TRENING); Hud.ZAP_JAB.v = n != MACE; Hud.ZAP_PERLY.v = !z(n, UHC); Hud.ZAP_STRZ.v = z(n, LUK, UHC);
        Hud.ZAP_KRYSZT.v = Hud.ZAP_XP.v = Hud.ZAP_OBS.v = Hud.ZAP_KOTW.v = n == KRYSZT; Hud.ZAP_MACE.v = n == MACE; Hud.ZAP_LECZ.v = n == MIKST;
        Moduly.PYLY.wl = true; Moduly.PYL_LIMIT.v = n == KRYSZT ? 600 : n == SMP ? 4000 : 1500; Moduly.PYL_WYBUCH.v = n != KRYSZT;
        Moduly.WID_TOTEM.v = n == KRYSZT ? 15 : 40; Moduly.WID_WSTRZAS.v = n == KRYSZT ? 15 : 40;
        Moduly.MALO_PROG.v = z(n, UHC, MIKST) ? 5 : 3;
        Moduly.TOT_TOTEM.v = z(n, KRYSZT, MACE, SMP, TRENING); Moduly.TOT_MIKST.v = true; Moduly.TOT_SEK.v = n == MIKST ? 15 : 10;
        Moduly.MIKSER.wl = true;
        Moduly.GL_WYBUCH.v = n == KRYSZT ? 40 : 100; Moduly.GL_KOTW.v = n == KRYSZT ? 60 : 100; Moduly.GL_LOT.v = n == MACE ? 40 : 100;
        if (n == TRENING && Moduly.TRAF_DZW.v == 0) Moduly.TRAF_DZW.v = 1;
        Moduly.PVP_KTORY.v = n + 1;
        for (Modul m : Moduly.WSZYSTKIE) if (m.dzial == Modul.Dzial.PVP || m.dzial == Modul.Dzial.HUD) m.poZmianie.run();
        Konfig.zmieniono();
    }
    public static void cofnij() {
        if (przed == null) return;
        JsonObject p = przed;
        przed = null;
        Konfig.zJson(p);
        Konfig.zmieniono();
    }
}
