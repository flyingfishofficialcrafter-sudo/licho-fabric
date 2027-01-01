package pl.licho;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import pl.licho.ust.Moduly;

/** Drobne pytania, które zadają podpięcia do gry. Wszystko poza włączoną funkcją kończy się na jednym sprawdzeniu pola. */
public final class Gra {
    public static final ClientAsset.Texture PELERYNA = new ClientAsset.ResourceTexture(Styl.id("peleryna"));
    public static DynamicTexture nakladka;
    private Gra() { }

    public static void kolorTrafienia() {
        if (nakladka == null) return;
        NativeImage o = nakladka.getPixels();
        if (o == null) return;
        int k = Moduly.KOLTRAF.wl ? Moduly.KOLTRAF_KOL.kolor() : 0x4DFF0000;
        boolean gas = gasnie(), zm = false;
        for (int y = 0; y < 8; y++) {
            float a = (k >>> 24) / 255f; int c = k & 0xFFFFFF;
            if (gas) { c = y == 0 ? 0xFFFFFF : y == 1 ? Styl.miks(k, 0xFFFFFFFF, .5f) & 0xFFFFFF : c; a = y == 0 ? Math.max(a, .8f) : Math.min(1, a * BLAKNIE[y]); }
            int w = 255 - Math.round(a * 255) << 24 | c;
            if (o.getPixel(0, y) == w) continue;
            for (int x = 0; x < 16; x++) o.setPixel(x, y, w); zm = true;
        }
        if (zm) nakladka.upload();
    }
    private static final float[] BLAKNIE = {1, 1.25f, 1.15f, 1, .85f, .65f, .42f, .2f};
    public static boolean gasnie() { return Moduly.KOLTRAF.wl && Moduly.KOLTRAF_GAS.v; }
    /** Ile jeszcze świeci trafiona istota; zapisane w opisie istoty na czas klatki. */
    public interface Bol { float licho$bol(); void licho$bol(float v); }
    /** Wiersz nakładki: pierwszy to biały błysk, potem kolor, który gaśnie. */
    public static int wierszBolu(float bol) { return bol <= 0 ? 3 : Math.max(0, Math.min(7, (int) ((10 - bol) * .8f))); }

    /** Gracz albo bot treningowy na arenie. */
    public static boolean gracz(Entity e) { return e instanceof Player || pl.licho.arena.Arena.bot(e); }

    /** Czy istota jest za daleko, żeby ją rysować. */
    public static boolean zaDaleko(Entity e, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player || e.isPassengerOfSameVehicle(mc.player) || e == mc.crosshairPickEntity || e instanceof EnderDragon || e instanceof WitherBoss) return false;
        if (pl.licho.ust.Tune.pomin(e, x, y, z)) return true;
        double d = gracz(e) ? Moduly.IST_GRACZE.v : e instanceof ItemEntity || e instanceof ExperienceOrb ? Moduly.IST_PRZEDM.v : e instanceof HangingEntity || e instanceof ArmorStand || e instanceof Display ? Moduly.IST_OZDOBY.v : e instanceof LivingEntity ? Moduly.IST_MOBY.v : Math.max(Moduly.IST_MOBY.v, 64);
        if (pl.licho.ust.Gotowe.pvp && e instanceof LivingEntity && !(e instanceof Player)
                && (e.isCurrentlyGlowing() || e.hasCustomName() || e.isVehicle() || e.isPassenger())) return false;
        return e.distanceToSqr(x, y, z) > d * d;
    }

    public static float jasnosc(float g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Moduly.JASNOSC.wl || mc.player == null || mc.player.hasEffect(MobEffects.DARKNESS) || mc.player.hasEffect(MobEffects.BLINDNESS)) return g;
        return Math.max(g, Moduly.JASNOSC_SILA.f() / 100 * 15);
    }

    private static boolean interfejsGotowy;
    private static String idInterfejsu(Minecraft mc) {
        for (String i : mc.getResourcePackRepository().getAvailableIds()) if (i.endsWith("licho:interfejs") || i.endsWith("licho/interfejs")) return i;
        return null;
    }
    /** Po starcie prawdą jest lista paczek w grze: ktoś mógł wyłączyć wygląd tam. */
    static void pilnujInterfejsu(Minecraft mc) {
        String id = idInterfejsu(mc);
        if (id != null) Moduly.INTERFEJS.wl = mc.getResourcePackRepository().getSelectedIds().contains(id);
        interfejsGotowy = id != null;
    }
    public static void interfejs() {
        if (!interfejsGotowy) return;
        Minecraft mc = Minecraft.getInstance();
        String id = idInterfejsu(mc);
        if (id == null || mc.getResourcePackRepository().getSelectedIds().contains(id) == Moduly.INTERFEJS.wl) { if (Moduly.INTERFEJS.wl && pl.licho.gui.Okna.zaladowane != Moduly.INT_OKNA.v) mc.reloadResourcePacks(); return; }
        if (Moduly.INTERFEJS.wl) mc.getResourcePackRepository().addPack(id); else mc.getResourcePackRepository().removePack(id);
        mc.options.updateResourcePacks(mc.getResourcePackRepository());
    }
}
