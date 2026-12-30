package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.efekt.Lezy;
import pl.licho.ust.Moduly;

/** Wyrzucone przedmioty leżą na ziemi i koziołkują w locie. */
@Mixin(ItemEntityRenderer.class)
abstract class ItemEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void licho$lezy(ItemEntity e, ItemEntityRenderState s, float pt, CallbackInfo ci) { if (pl.licho.ust.Tune.tlum && Moduly.ARENA_STOS.v && s.count > 1) s.count = 1; ((Lezy) s).licho$ustaw(e.onGround() || e.isInWater()); }
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void licho$nizej(PoseStack p, float x, float y, float z, Operation<Void> o, @Local(argsOnly = true) ItemEntityRenderState s, @Local AABB b) {
        if (!Moduly.FIZYKA.wl) { o.call(p, x, y, z); return; }
        boolean plaski = b.getZsize() < b.getYsize() * .6, lezy = ((Lezy) s).licho$lezy();
        o.call(p, x, lezy ? plaski ? (float) (b.maxZ + (s.count - 1) * b.getZsize() * .75) + .005f : (float) -b.minY + .005f : .2f, z);
    }
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V"))
    private void licho$obrot(PoseStack p, Quaternionfc q, Operation<Void> o, @Local(argsOnly = true) ItemEntityRenderState s, @Local AABB b) {
        if (!Moduly.FIZYKA.wl) { o.call(p, q); return; }
        boolean lezy = ((Lezy) s).licho$lezy();
        o.call(p, Axis.YP.rotation(s.bobOffset * 7));
        if (!lezy) o.call(p, Axis.XP.rotation(s.ageInTicks * .3f * Moduly.FIZ_OBROT.f()));
        else if (b.getZsize() < b.getYsize() * .6) o.call(p, Axis.XP.rotationDegrees(90));
        if (!lezy || b.getZsize() < b.getYsize() * .6) p.translate(0, -(float) (b.minY + b.maxY) / 2, 0);
    }
}
