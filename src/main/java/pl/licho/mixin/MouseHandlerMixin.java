package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Zoom;
import pl.licho.gui.Najazd;
import pl.licho.hud.Hud;
import pl.licho.ust.Moduly;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void licho$rozgladanie(net.minecraft.client.player.LocalPlayer p, double x, double y, Operation<Void> o) { if (pl.licho.Rozgladanie.trwa()) pl.licho.Rozgladanie.obrot(x, y); else o.call(p, x, y); }
    @Inject(method = "onButton", at = @At("HEAD"))
    private void licho$klik(long okno, MouseButtonInfo b, int akcja, CallbackInfo ci) {
        if (akcja != 1) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) Hud.klik(b.button());
        else if (Moduly.NAJAZD.wl && Moduly.NAJ_ISKRY.v) Najazd.iskry(mc.mouseHandler.getScaledXPos(mc.getWindow()), mc.mouseHandler.getScaledYPos(mc.getWindow()), 12);
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void licho$kolko(long okno, double x, double y, CallbackInfo ci) { if (Moduly.ZOOM.wl && Minecraft.getInstance().screen == null && Zoom.kolko(y)) ci.cancel(); }

    @ModifyExpressionValue(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0))
    private Object licho$czulosc(Object v) {
        if (!Moduly.ZOOM.wl || !Moduly.ZOOM_CZUL.v || Zoom.ostatni() <= 1) return v;
        double s = (Double) v * .6 + .2;
        return (Math.cbrt(s * s * s / Zoom.ostatni()) - .2) / .6;
    }
}
