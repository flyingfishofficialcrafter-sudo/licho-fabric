package pl.licho.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.Gra;
import pl.licho.ust.Moduly;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void licho$zasieg(Entity e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> ci) { if ((Moduly.ISTOTY.wl ? Gra.zaDaleko(e, x, y, z) : pl.licho.ust.Tune.pomin(e, x, y, z)) || pl.licho.szybko.Straz.stopien() > 0 && !(e instanceof net.minecraft.world.entity.player.Player)
        && !(e instanceof net.minecraft.world.entity.monster.Enemy)
        && !(e instanceof net.minecraft.world.entity.projectile.Projectile)
        && e != net.minecraft.client.Minecraft.getInstance().crosshairPickEntity && e.distanceToSqr(x, y, z) > pl.licho.szybko.Straz.istoty() * pl.licho.szybko.Straz.istoty()) ci.setReturnValue(false); }
}
