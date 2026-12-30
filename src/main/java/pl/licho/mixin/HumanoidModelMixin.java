package pl.licho.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.bron.NaPostaci;

/** Ciosy i pokazy broni na własnej postaci; zbroja rusza się razem z ręką. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void licho$ciosy(HumanoidRenderState s, CallbackInfo ci) { NaPostaci.poza((HumanoidModel<?>) (Object) this, s); }
}
