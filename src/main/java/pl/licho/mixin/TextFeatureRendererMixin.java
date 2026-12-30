package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Tlum;

@Mixin(TextFeatureRenderer.class)
abstract class TextFeatureRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"))
    private void licho$gotowy(Font f, FormattedCharSequence s, float x, float y, int kolor, boolean cien, Matrix4f m, MultiBufferSource b, Font.DisplayMode tryb, int tlo, int sw, Operation<Void> gra) {
        Font.PreparedText l = Tlum.napis(f, s, x, y, kolor, cien, tlo);
        if (l == null) gra.call(f, s, x, y, kolor, cien, m, b, tryb, tlo, sw);
        else l.visit(Font.GlyphVisitor.forMultiBufferSource(b, m, tryb, sw));
    }
}
