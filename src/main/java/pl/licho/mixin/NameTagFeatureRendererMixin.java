package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Tlum;

/** Litery nicku są już ułożone, więc zostaje je tylko postawić w nowym miejscu. */
@Mixin(NameTagFeatureRenderer.class)
abstract class NameTagFeatureRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"))
    private void licho$gotowy(Font f, Component t, float x, float y, int kolor, boolean cien, Matrix4f m, MultiBufferSource b, Font.DisplayMode tryb, int tlo, int sw, Operation<Void> gra) {
        Font.PreparedText l = cien ? null : Tlum.litery(f, t, x, y, kolor, tlo);
        if (l == null) gra.call(f, t, x, y, kolor, cien, m, b, tryb, tlo, sw);
        else l.visit(Font.GlyphVisitor.forMultiBufferSource(b, m, tryb, sw));
    }
    @org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @At("TAIL"))
    private void licho$nicki(net.minecraft.client.renderer.SubmitNodeCollection c, MultiBufferSource.BufferSource b, Font f, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { pl.licho.efekt.Nametagi.rysuj(((pl.licho.efekt.MaNicki) c.getNameTagSubmits()).licho$nicki(), b, f); }
}
