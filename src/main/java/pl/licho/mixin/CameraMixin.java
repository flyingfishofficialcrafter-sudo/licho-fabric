package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.licho.ust.Moduly;

@Mixin(Camera.class)
abstract class CameraMixin {
    @org.spongepowered.asm.mixin.Shadow private boolean detached;
    @org.spongepowered.asm.mixin.Shadow protected abstract void setPosition(double x, double y, double z);
    @org.spongepowered.asm.mixin.Shadow protected abstract void setRotation(float y, float x);
    @org.spongepowered.asm.mixin.injection.Inject(method = "setup", at = @At("TAIL"))
    private void licho$powtorka(net.minecraft.world.level.Level l, net.minecraft.world.entity.Entity e, boolean b, boolean b2, float f, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        pl.licho.powtorki.Kamera k = pl.licho.powtorki.Powtorka.kamera(f); if (k == null) return;
        detached = true; setRotation(k.yaw, k.pitch); setPosition(k.x, k.y, k.z);
    }
    @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void licho$wokol(Camera c, float y, float x, Operation<Void> o) { if (pl.licho.Rozgladanie.trwa()) o.call(c, pl.licho.Rozgladanie.kat(), pl.licho.Rozgladanie.pion()); else o.call(c, y, x); }
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float licho$odleglosc(float f) { return Moduly.KAMERA.wl ? f * Moduly.KAM_ODL.f() / 4 : f; }
}
