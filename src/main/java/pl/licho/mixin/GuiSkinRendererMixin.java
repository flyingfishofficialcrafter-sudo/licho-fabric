package pl.licho.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.GuiSkinRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.bron.Zbrojownia;
import pl.licho.start.Postac;

@Mixin(GuiSkinRenderer.class)
abstract class GuiSkinRendererMixin extends PictureInPictureRenderer<GuiSkinRenderState> {
    private GuiSkinRendererMixin(MultiBufferSource.BufferSource b) { super(b); }

    /** Postać na ekranie startowym trzyma wybraną broń, tak samo jak w świecie. */
    @Inject(method = "renderToTexture(Lnet/minecraft/client/gui/render/state/pip/GuiSkinRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V"))
    private void licho$bron(GuiSkinRenderState s, PoseStack p, CallbackInfo ci) {
        if (!Postac.moja(s.playerModel())) return;
        Postac.dodatki(p, s.playerModel(), bufferSource);
        if (!Postac.zBronia(s.playerModel())) return;
        p.pushPose();
        s.playerModel().root().translateAndRotate(p);
        s.playerModel().rightArm.translateAndRotate(p);
        p.mulPose(Axis.XP.rotationDegrees(-90)); p.mulPose(Axis.YP.rotationDegrees(180));
        p.translate(1 / 16f, .125f, -.625f);
        Zbrojownia.start(p, bufferSource);
        p.popPose();
    }
}
