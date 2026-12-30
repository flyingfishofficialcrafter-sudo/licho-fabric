package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Ekran;
import pl.licho.ust.Moduly;

@Mixin(FramerateLimitTracker.class)
abstract class FramerateLimitTrackerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow public abstract FramerateLimitTracker.FramerateThrottleReason getThrottleReason();
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int licho$wTle(int v) {
        if (Moduly.TLO_FPS.wl && !minecraft.isWindowActive()) return Math.min(v, minecraft.level != null ? Moduly.TLO_LIMIT.i() : minecraft.getOverlay() != null ? 60 : 30);
        return Ekran.limit(minecraft, getThrottleReason() == FramerateLimitTracker.FramerateThrottleReason.OUT_OF_LEVEL_MENU ? Ekran.menu(minecraft) : v);
    }
}
