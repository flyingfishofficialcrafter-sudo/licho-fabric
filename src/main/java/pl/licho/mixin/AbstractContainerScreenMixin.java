package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Najazd;
import pl.licho.gui.Okna;
import pl.licho.gui.Sortowanie;
import pl.licho.ust.Moduly;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin extends net.minecraft.client.gui.screens.Screen {
    private AbstractContainerScreenMixin() { super(null); }
    @Shadow protected Slot hoveredSlot;

    @Shadow protected int leftPos, topPos, imageWidth, imageHeight;

    @Inject(method = "renderBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"))
    private void licho$pod(GuiGraphics g, int x, int y, float d, CallbackInfo ci) { Okna.podOknem(g, (net.minecraft.client.gui.screens.Screen) (Object) this, leftPos, topPos, imageWidth, imageHeight); }
    @Inject(method = "renderBackground", at = @At("RETURN"))
    private void licho$nad(GuiGraphics g, int x, int y, float d, CallbackInfo ci) { Okna.nadOknem(g, (net.minecraft.client.gui.screens.Screen) (Object) this, leftPos, topPos, imageWidth, x, y); }

    @Inject(method = "renderSlotHighlightBack", at = @At("HEAD"), cancellable = true)
    private void licho$ramka(GuiGraphics g, CallbackInfo ci) {
        if (!Moduly.NAJAZD.wl) return;
        Najazd.sloty(g, this, hoveredSlot);
        if (Moduly.NAJ_RAMKA.v) ci.cancel();
    }
    @Inject(method = "renderSlotHighlightFront", at = @At("HEAD"), cancellable = true)
    private void licho$bezBieli(GuiGraphics g, CallbackInfo ci) { if (Moduly.NAJAZD.wl && Moduly.NAJ_RAMKA.v) ci.cancel(); }

    @Inject(method = "init", at = @At("RETURN"))
    private void licho$guzik(CallbackInfo ci) {
        if (!Moduly.SORT_GUZIK.v || !Sortowanie.dziala(this)) return;
        AbstractContainerScreen<?> e = (AbstractContainerScreen<?>) (Object) this;
        boolean plecak = e instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
        if (plecak || Sortowanie.skrzynia(this)) addRenderableWidget(new Sortowanie.Guzik(e, true, () -> leftPos + imageWidth - 20, () -> topPos + (plecak ? 66 : imageHeight - 95)));
        if (Sortowanie.skrzynia(this)) addRenderableWidget(new Sortowanie.Guzik(e, false, () -> leftPos + imageWidth - 20, () -> topPos + 4));
    }
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void licho$uloz(net.minecraft.client.input.KeyEvent k, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if (Moduly.SORT.wl && k.key() == Moduly.SORT_KL.v && !(getFocused() instanceof net.minecraft.client.gui.components.EditBox) && Sortowanie.start(this, hoveredSlot)) ci.setReturnValue(true);
    }

    @WrapMethod(method = "renderSlot")
    private void licho$rosnie(GuiGraphics g, Slot s, int x, int y, Operation<Void> gra) {
        float v = Moduly.NAJAZD.wl && Moduly.NAJ_SLOTY.v ? Najazd.slot(s) : 0;
        if (v <= .01f) { gra.call(g, s, x, y); return; }
        g.pose().pushMatrix();
        Najazd.urosnij(g, v, s.x, s.y);
        gra.call(g, s, x, y);
        g.pose().popMatrix();
    }
}
