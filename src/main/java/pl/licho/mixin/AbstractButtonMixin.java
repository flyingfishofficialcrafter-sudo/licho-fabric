package pl.licho.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Najazd;
import pl.licho.ust.Moduly;

@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin {
    @Unique private float licho$najazd;
    @Inject(method = "renderDefaultSprite", at = @At("TAIL"))
    private void licho$oko(GuiGraphics g, CallbackInfo ci) {
        if (!Moduly.NAJAZD.wl || !Moduly.NAJ_PRZYCISKI.v) return;
        AbstractWidget w = (AbstractWidget) (Object) this;
        licho$najazd = Najazd.plyn(licho$najazd, w.active && w.isHoveredOrFocused() ? 1 : 0, 16);
        Najazd.przycisk(g, w, licho$najazd, true);
    }
}
