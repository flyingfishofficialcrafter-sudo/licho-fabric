package pl.licho.hud;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Małe znaki obok celownika. Wszystkie mówią o tobie: naciąg, jedzenie, wysokość spadania i gotowy krytyk. */
public final class Wskazniki {
    private Wskazniki() { }
    static void rysuj(Rys r, LocalPlayer p, ItemStack s, float czesc, float atak, long t) {
        int k = Moduly.WSK_KOL.kolor();
        if (p.isUsingItem()) {
            ItemStack u = p.getUseItem();
            float ile = -1, trwa = p.getTicksUsingItem() + czesc;
            if (u.getItem() instanceof BowItem) { if (Moduly.WSK_LUK.v) ile = BowItem.getPowerForTime((int) trwa); }
            else if (u.getItem() instanceof CrossbowItem) { if (Moduly.WSK_LUK.v) ile = trwa / CrossbowItem.getChargeDuration(u, p); }
            else if (u.getItem() instanceof TridentItem) { if (Moduly.WSK_LUK.v) ile = trwa / TridentItem.THROW_THRESHOLD_TIME; }
            else if (Moduly.WSK_JEDZ.v && !u.is(Items.SHIELD) && u.getUseDuration(p) < 1000) ile = trwa / u.getUseDuration(p);
            if (ile >= 0) naciag(r, ile, k);
        }
        if (Moduly.WSK_LUK.v && s.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(s)) for (int b = -1; b <= 1; b += 2) r.prost(b * 20 - 3, -3, 6, 6, k);
        boolean spada = !p.onGround() && !p.isInWater() && !p.onClimbable() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying();
        if (Moduly.WSK_KRYT.v && spada && p.fallDistance > 0 && atak > .9f && !p.isSprinting() && !p.hasEffect(MobEffects.BLINDNESS) && !s.is(Items.MACE) && s.isDamageableItem())
            krytyk(r, k);
        if (Moduly.WSK_MACE.v && s.is(Items.MACE) && spada && p.fallDistance > .4) {
            bulawa(r, p.fallDistance, k);
        }
    }
    private static void naciag(Rys r, float ile, int k) { boolean pelny = ile >= 1; Celownik.luk(r, pelny ? 21 : 19, pelny ? 5 : 4, 0, 1, Math.min(1, ile), pelny ? Styl.BIEL : k); }
    private static void krytyk(Rys r, int k) { for (int b = -1; b <= 1; b += 2) { r.prost(b * 17 - 4, 14, 8, 2, k); r.prost(b * 17 - 2, 16, 4, 2, k); r.prost(b * 17 - 1, 18, 2, 2, k); } }
    private static void bulawa(Rys r, double h, int k) {
            double dod = h <= 1.5 ? 0 : h <= 3 ? 4 * h : h <= 8 ? 12 + 2 * (h - 3) : 22 + (h - 8);
            String n = String.format(java.util.Locale.ROOT, "%.1f", h).replace('.', ',') + (dod > 0 ? "   +" + Math.round(dod / 2) + " serc" : "");
            float u = (float) Math.min(1, h / 8);
            r.prost(30, -30, 6, 60, 0xA014110A); r.prost(30, 30 - Math.round(60 * u), 6, Math.round(60 * u), h > 1.5 ? k : Styl.SZARY);
            r.cien(Styl.napis(n, Styl.DUZA, r.skala), Styl.DUZA, 44, -7, h > 1.5 ? k : Styl.BIEL, true);
    }
    /** Okienko menu pokazuje po kolei: naciąg łuku, gotowy krytyk i spadanie z buławą. */
    public static void wOknie(Rys r, int co, float czas) {
        int k = Moduly.WSK_KOL.kolor();
        if (co == 1) { if (Moduly.WSK_LUK.v) naciag(r, czas / 1.1f, k); }
        else if (co == 2) { if (Moduly.WSK_KRYT.v && czas % 1.1f > .35f) krytyk(r, k); }
        else if (Moduly.WSK_MACE.v) bulawa(r, Math.min(9.5, 14 * czas * czas / 4), k);
    }
}
