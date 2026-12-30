package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

/** Długość zamachu widoczna tylko u siebie; tempo ciosów się nie zmienia. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void licho$zjedzone(CallbackInfo ci) {
        LivingEntity e = (LivingEntity) (Object) this;
        if (e == Minecraft.getInstance().player && e.isUsingItem() && e.getUseItem().has(net.minecraft.core.component.DataComponents.CONSUMABLE)) pl.licho.Dzwieki.zjedzone();
    }

    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;swinging:Z", opcode = org.objectweb.asm.Opcodes.PUTFIELD))
    private void licho$cios(net.minecraft.world.InteractionHand r, boolean b, CallbackInfo ci) { if ((Object) this == Minecraft.getInstance().player && r == net.minecraft.world.InteractionHand.MAIN_HAND) pl.licho.bron.NaPostaci.uderzyl(); }

    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
    private void licho$bezDymu(CallbackInfo ci) { if (pl.licho.efekt.Finisher.bezDymu((LivingEntity) (Object) this)) ci.cancel(); }

    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int licho$zamach(int v) { return Moduly.REKA.wl && (Object) this == Minecraft.getInstance().player ? Math.max(1, Math.round(v * Moduly.REKA_ZAMACH.f() / 100)) : v; }
}
