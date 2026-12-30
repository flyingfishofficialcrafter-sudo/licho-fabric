package pl.licho.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.start.Ladowanie;
import pl.licho.ust.Moduly;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
    @Shadow private LevelLoadTracker loadTracker;
    @Shadow private float smoothedProgress;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void licho$swiat(GuiGraphics g, int x, int y, float d, CallbackInfo ci) {
        if (!Moduly.START.wl) return;
        Ladowanie.swiat(g, loadTracker.hasProgress() ? smoothedProgress : -1);
        ci.cancel();
    }
}
