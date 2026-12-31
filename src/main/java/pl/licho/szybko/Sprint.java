package pl.licho.szybko;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;
import pl.licho.ust.Gotowe;
import pl.licho.ust.Tune;

/** Wyłącznie podczas rysowania świata. Nie zmieniamy encji ani ich prawdziwego wyposażenia. */
public final class Sprint {
    private static final class Wpis {
        int tick;
        long czas;
        boolean prosty;
        EntityRenderState stan;
    }
    private final IdentityHashMap<Entity,Wpis> pamiec = new IdentityHashMap<>();
    private final Wpis[] pool = new Wpis[512];
    private int used;
    private void recycle() {
        for (int i=0; i<used; i++) pool[i].stan = null;
        used = 0;
        pamiec.clear();
    }
    private Object swiat;
    private long teraz;
    private boolean aktywny;
    private int takt;
    public void wyczysc() {
        recycle();
        swiat = null;
        aktywny = false;
    }
    public void poczatek() {
        Minecraft mc = Minecraft.getInstance();
        aktywny = Tune.tlum && Moduly.ARENA.wl && mc.level != null && mc.screen == null
                && mc.getOverlay() == null && !Shadery.wl() && !mc.getDebugOverlay().showDebugScreen();
        int t = mc.gui.getGuiTicks();
        if (mc.level != swiat || !aktywny || t != takt || !Moduly.ARENA_CACHE.v) {
            if (!pamiec.isEmpty()) recycle();
            swiat = mc.level;
            takt = t;
        }
        teraz = System.nanoTime();
    }
    public EntityRenderState odczyt(Entity e, float pt, Operation<EntityRenderState> gra, Object renderer) {
        if (!aktywny || !(e instanceof Mob mob) || e.isPassenger() || e.isVehicle() || e.hasCustomName()
                || e.isCurrentlyGlowing() || e.isInvisible() || mob.hurtTime > 0 || !mob.isAlive()
                || mob.isLeashed() || mob.swinging || mob.isUsingItem())
            return gra.call(renderer, e, pt);
        Minecraft mc = Minecraft.getInstance();
        double d = e.distanceToSqr(mc.gameRenderer.getMainCamera().position());
        if (d <= (Gotowe.turbo ? 16 : 36) || e == mc.crosshairPickEntity || e == mc.getCameraEntity() || Moduly.ZOOM.wl && pl.licho.Zoom.ostatni() > 1.01f)
            return gra.call(renderer, e, pt);
        boolean prosty = Moduly.ARENA_SPRINT.v && e instanceof Enemy && d > (Gotowe.turbo ? 25 : 64);
        Wpis w = null;
        if (Moduly.ARENA_CACHE.v && mob.getDeltaMovement().horizontalDistanceSqr() < 1e-8
                && e.xo == e.getX() && e.yo == e.getY() && e.zo == e.getZ()) {
            w = pamiec.get(e);
            if (w == null && used < pool.length) {
                w = pool[used];
                if (w == null) pool[used] = w = new Wpis();
                used++;
                pamiec.put(e, w);
            }
            if (w != null && w.stan != null && w.tick == e.tickCount && prosty == w.prosty && teraz - w.czas < (Gotowe.turbo ? 16_000_000L : 8_000_000L)) {
                w.stan.distanceToCameraSq = d;
                return w.stan;
            }
        }
        EntityRenderState stan = gra.call(renderer, e, pt);
        if (prosty && stan instanceof HumanoidRenderState h && !h.appearsGlowing()) {
            if (Gotowe.pvp) h.headEquipment = ItemStack.EMPTY;
            h.chestEquipment = h.legsEquipment = h.feetEquipment = ItemStack.EMPTY;
        }
        if (w != null && !stan.appearsGlowing()) {
            w.stan = stan;
            w.prosty = prosty;
            w.tick = e.tickCount;
            w.czas = teraz;
        }
        return stan;
    }
}
