package pl.licho.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Najazd;
import pl.licho.ust.Moduly;

@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin {
    @Unique private float licho$najazd;
    @Inject(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", ordinal = 0, shift = At.Shift.AFTER))
    private void licho$swiatlo(GuiGraphics g, int x, int y, float d, CallbackInfo ci) {
        if (!Moduly.NAJAZD.wl || !Moduly.NAJ_PRZYCISKI.v) return;
        AbstractWidget w = (AbstractWidget) (Object) this;
        licho$najazd = Najazd.plyn(licho$najazd, w.active && w.isHoveredOrFocused() ? 1 : 0, 16);
        Najazd.przycisk(g, w, licho$najazd, false);
    }
}
