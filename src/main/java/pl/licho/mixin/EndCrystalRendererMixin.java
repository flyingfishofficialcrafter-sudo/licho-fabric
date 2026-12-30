package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.ust.Moduly;

@Mixin(EndCrystalRenderer.class)
abstract class EndCrystalRendererMixin {
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void licho$krysztal(SubmitNodeCollector c, Model<?> m, Object s, PoseStack p, RenderType t, int a, int b, int o, ModelFeatureRenderer.CrumblingOverlay n, Operation<Void> gra, @Local(argsOnly = true) CameraRenderState k) {
        if (!Moduly.KRYSZTAL.wl || pl.licho.Paczki.krysztal()) { gra.call(c, m, s, p, t, a, b, o, n); return; }
        p.pushPose(); p.translate(0, .5f, 0); p.scale(.5f, .5f, .5f);
        pl.licho.bron.Obrona.krysztal((EndCrystalRenderState) s, p, c, k);
        p.popPose();
    }
}
