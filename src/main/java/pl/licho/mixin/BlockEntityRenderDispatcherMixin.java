package pl.licho.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.ust.Moduly;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderDispatcherMixin {
    @Shadow private Vec3 cameraPos;
    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private void licho$zasieg(BlockEntity b, float f, ModelFeatureRenderer.CrumblingOverlay o, CallbackInfoReturnable<BlockEntityRenderState> ci) {
        if (Moduly.KLOCKI.wl && !(b instanceof BeaconBlockEntity) && !(b instanceof TheEndGatewayBlockEntity) && cameraPos != null && b.getBlockPos().distToCenterSqr(cameraPos) > Moduly.KLO_ODL.v * Moduly.KLO_ODL.v) ci.setReturnValue(null);
    }
    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;submit(Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"))
    private void licho$bezOpakowania(CallbackInfo ci) { pl.licho.efekt.Shadery.bezOpakowania(); }
}
