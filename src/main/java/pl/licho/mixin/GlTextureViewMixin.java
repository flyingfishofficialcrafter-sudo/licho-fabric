package pl.licho.mixin;

import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.szybko.Plotna;

@Mixin(GlTextureView.class)
abstract class GlTextureViewMixin extends GpuTextureView {
    private GlTextureViewMixin(GpuTexture t, int a, int b) { super(t, a, b); }
    /** Widok całego obrazu to ten sam obraz, więc niech używa tego samego płótna co on. */
    @Inject(method = "getFbo", at = @At("HEAD"), cancellable = true)
    private void licho$jedno(DirectStateAccess d, GpuTexture g, CallbackInfoReturnable<Integer> ci) { if (baseMipLevel() == 0 && Plotna.wl()) ci.setReturnValue(((GlTexture) texture()).getFbo(d, g)); }
}
