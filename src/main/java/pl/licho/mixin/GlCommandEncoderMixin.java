package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.szybko.Plotna;

@Mixin(GlCommandEncoder.class)
abstract class GlCommandEncoderMixin {
    @Shadow @Final private GlDevice device;
    @Shadow private boolean inRenderPass;

    @Inject(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;", at = @At("RETURN"))
    private void licho$podpiete(Supplier<String> n, GpuTextureView k, OptionalInt a, GpuTextureView g, OptionalDouble b, CallbackInfoReturnable<RenderPass> ci) {
        Plotna.podpiete(((GlTextureView) k).getFbo(device.directStateAccess(), g == null ? null : g.texture()), g == null ? -1 : ((GlTexture) g.texture()).glId());
    }
    /** Po wyczyszczeniu płótno zostaje podpięte, bo zaraz i tak idzie na nie rysowanie. */
    @WrapWithCondition(method = {"clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_glBindFramebuffer(II)V", ordinal = 1))
    private boolean licho$zostaw(int cel, int plotno) { return !Plotna.wl(); }
    @Inject(method = "clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V", at = @At("RETURN"))
    private void licho$wyczyszczone(GpuTexture k, int kolor, GpuTexture g, double d, CallbackInfo ci) { if (Plotna.wl()) Plotna.podpiete(((GlTexture) k).getFbo(device.directStateAccess(), g), ((GlTexture) g).glId()); }

    @Inject(method = "clearDepthTexture", at = @At("HEAD"), cancellable = true)
    private void licho$glebia(GpuTexture g, double d, CallbackInfo ci) {
        if (inRenderPass || !Plotna.naMiejscu(((GlTexture) g).glId())) return;
        GL11.glClearDepth(d);
        GlStateManager._depthMask(true);
        GlStateManager._disableScissorTest();
        GlStateManager._clear(256);
        Plotna.uzyte++;
        ci.cancel();
    }
}
