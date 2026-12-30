package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.stroj.Peleryna;

@Mixin(CapeLayer.class)
abstract class CapeLayerMixin {
    @WrapOperation(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void licho$gieta(SubmitNodeCollector c, Model<?> m, Object s, PoseStack p, RenderType t, int sw, int na, int obrys, ModelFeatureRenderer.CrumblingOverlay o, Operation<Void> gra) {
        if (!(s instanceof AvatarRenderState a) || !Peleryna.gieta(a)) { gra.call(c, m, s, p, t, s instanceof AvatarRenderState b && Peleryna.moja(b) ? Peleryna.jasniej(sw) : sw, na, obrys, o); return; }
        p.pushPose();
        ((Model<AvatarRenderState>) m).setupAnim(a);
        m.root().translateAndRotate(p); ((PlayerModel) m).body.translateAndRotate(p);
        p.translate(0, 0, .125f); p.mulPose(Axis.ZP.rotationDegrees(a.capeLean2 / 4));
        c.submitCustomGeometry(p, t, Peleryna.zGry(a, sw, na));
        p.popPose();
    }
}
