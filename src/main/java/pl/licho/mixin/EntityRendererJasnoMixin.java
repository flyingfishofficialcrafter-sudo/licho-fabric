package pl.licho.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pl.licho.ust.Moduly;

/** Sekundy nad TNT i życie moba są tak samo jasne w dzień i w nocy. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererJasnoMixin {
    @ModifyArg(method = "submitNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZIDLnet/minecraft/client/renderer/state/CameraRenderState;)V"), index = 5)
    private int licho$jasno(int swiatlo, @Local(argsOnly = true) EntityRenderState s) {
        return s instanceof TntRenderState && Moduly.TNT.wl || Moduly.MOBY.wl && s instanceof LivingEntityRenderState && !(s instanceof AvatarRenderState) ? 0xF000F0 : swiatlo;
    }
}
