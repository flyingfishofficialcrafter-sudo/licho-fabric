package pl.licho.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Pulsujące brzegi przy małym życiu i napis o kończących się zapasach. */
public final class Ostrzezenia {
    private static final Rys R = new Rys();
    private static final EquipmentSlot[] ZBROJA = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static String napis = "";
    private static long nastepne;
    private static boolean mialTotem;
    private static long bezTotemu;
    /** Ostrzeżenie o zbroi pokazuje się na 4 sekundy: przy progu i drugi raz przy jego połowie. */
    private static final int[] stopien = new int[ZBROJA.length];
    private static String zbrojaNapis = "";
    private static long zbrojaDo;
    private static int stopienReki;
    private static net.minecraft.world.item.Item wRece;
    @SuppressWarnings("unchecked") private static final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>[] EFEKTY = new net.minecraft.core.Holder[]{net.minecraft.world.effect.MobEffects.STRENGTH, net.minecraft.world.effect.MobEffects.SPEED, net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE};
    private Ostrzezenia() { }

    /** Pulsujące brzegi. Tak samo na całym ekranie i w okienku menu. */
    public static void brzegi(Rys r, int x, int y, int w, int h, float hp, long t) {
        float prog = Moduly.MALO_PROG.f(), puls = .65f + .35f * (float) Math.sin(t / (90 + 160 * hp / prog)), a = Moduly.MALO_SILA.f() / 100 * puls * (1.15f - .5f * hp / prog);
        for (int i = 0; i < 6; i++) r.ramka(x + i * 12, y + i * 12, w - i * 24, h - i * 24, 12, Styl.alfa(Moduly.MALO_KOL.kolor(), a * (6 - i) / 6));
    }
    static void rysuj(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.player.isCreative()) return;
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        long t = pl.licho.Zegar.ms();
        if (Moduly.MALO.wl && mc.player.isAlive()) {
            float hp = mc.player.getHealth() / 2;
            if (hp <= Moduly.MALO_PROG.f()) {
                R.start(g, Hud.baza(), 0, 0);
                float s = Styl.SKALE[R.skala];
                brzegi(R, 0, 0, Math.round(W / s) + 1, Math.round(H / s) + 1, hp, t);
                R.koniec();
            }
        }
        if (!Moduly.TOTEMY.wl) return;
        if (t >= nastepne) {
            nastepne = t + 200;
            napis = "";
            boolean ma = mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
            if (mialTotem && !ma) bezTotemu = t;
            mialTotem = ma;
            if (Moduly.TOT_TOTEM.v && !ma && t - bezTotemu < 3000 && bezTotemu != 0) napis = "Nie masz totemu w ręce";
            else if (Moduly.TOT_ZBROJA.v) {
                for (int j = 0; j < ZBROJA.length; j++) {
                    ItemStack i = mc.player.getItemBySlot(ZBROJA[j]);
                    float proc = i.isDamageableItem() ? 100f * (i.getMaxDamage() - i.getDamageValue()) / i.getMaxDamage() : 100;
                    int s = proc < Moduly.TOT_PROG.v / 2 ? 2 : proc < Moduly.TOT_PROG.v ? 1 : 0;
                    if (s > stopien[j]) { zbrojaNapis = i.getHoverName().getString() + ": zostało " + (i.getMaxDamage() - i.getDamageValue()); zbrojaDo = t + 4000; }
                    stopien[j] = s;
                }
            }
            if (Moduly.TOT_NARZ.v) {
                ItemStack i = mc.player.getMainHandItem();
                int zost = i.isDamageableItem() ? i.getMaxDamage() - i.getDamageValue() : 9999, s = zost <= 10 ? 2 : zost <= 40 ? 1 : 0;
                if (i.getItem() != wRece) { wRece = i.getItem(); stopienReki = 0; }
                if (s > stopienReki) { zbrojaNapis = i.getHoverName().getString() + ": zostało " + zost; zbrojaDo = t + 4000; }
                stopienReki = s;
            }
            if (napis.isEmpty() && Moduly.TOT_TARCZA.v) {
                ItemStack w = mc.player.getOffhandItem().is(Items.SHIELD) ? mc.player.getOffhandItem() : mc.player.getMainHandItem();
                if (w.is(Items.SHIELD) && mc.player.getCooldowns().isOnCooldown(w)) napis = "Twoja tarcza jest przebita";
                else if (t - pl.licho.Walka.czasTarczy < 5000 && pl.licho.Walka.cel != null) napis = "Przebita tarcza, bij! " + (5 - (t - pl.licho.Walka.czasTarczy) / 1000) + " s";
            }
            if (napis.isEmpty() && t < zbrojaDo) napis = zbrojaNapis;
            if (napis.isEmpty() && Moduly.TOT_MIKST.v) for (var h : EFEKTY) {
                var e = mc.player.getEffect(h);
                if (e == null || e.isInfiniteDuration() || e.isAmbient() || e.getDuration() > Moduly.TOT_SEK.v * 20) continue;
                napis = h.value().getDisplayName().getString() + " kończy się za " + (e.getDuration() / 20 + 1) + " s";
                break;
            }
            if (napis.isEmpty() && Moduly.TOT_PELNY.v && mc.player.getInventory().getFreeSlot() < 0) napis = "Ekwipunek pełny";
        }
        if (napis.isEmpty()) return;
        R.start(g, Hud.baza(), W / 2, H * .68f);
        Styl.Napis n = Styl.napis(napis, Styl.DUZA, R.skala);
        R.prost(-n.szer() / 2 - 14, -10, n.szer() + 28, 36, 0xD814110A);
        R.tekst(n, Styl.DUZA, -n.szer() / 2, 0, t / 250 % 2 == 0 ? Styl.akcent : Styl.BIEL);
        R.koniec();
    }
}
