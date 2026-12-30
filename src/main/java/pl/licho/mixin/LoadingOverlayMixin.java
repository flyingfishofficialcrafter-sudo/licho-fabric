package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.start.Ladowanie;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ReloadInstance reload;
    @Shadow @Final private boolean fadeIn;
    @Shadow private float currentProgress;
    @Shadow private long fadeOutStart, fadeInStart;

    /** Gra czeka tu dwie sekundy na samo gaśnięcie logo. Powieki rozchodzą się w pół sekundy. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void licho$ladowanie(GuiGraphics g, int x, int y, float d, CallbackInfo ci) {
        ci.cancel();
        long t = Util.getMillis();
        if (fadeIn && fadeInStart == -1) fadeInStart = t;
        float koniec = fadeOutStart > -1 ? (t - fadeOutStart) / 500f : 0;
        currentProgress = fadeOutStart > -1 ? 1 : Mth.clamp(currentProgress * .9f + reload.getActualProgress() * .1f, 0, 1);
        if (koniec > 0) {
            if (minecraft.screen != null) minecraft.screen.renderWithTooltipAndSubtitles(g, 0, 0, d); else minecraft.gui.renderDeferredSubtitles();
            g.nextStratum();
        }
        Ladowanie.rysuj(g, currentProgress, Math.min(1, koniec));
        if (koniec >= 1) minecraft.setOverlay(null);
    }

    @ModifyExpressionValue(method = "isReadyToFadeOut", at = @At(value = "CONSTANT", args = "longValue=1000"), require = 0)
    private long licho$krocej(long v) { return 200; }
}
