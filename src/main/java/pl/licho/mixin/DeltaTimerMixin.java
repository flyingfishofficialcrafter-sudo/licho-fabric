package pl.licho.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.powtorki.Powtorka;

/** W powtórce czas gry płynie tak, jak każe pasek montażowy. */
@Mixin(targets = "net.minecraft.client.DeltaTracker$Timer")
abstract class DeltaTimerMixin {
    @Shadow private float deltaTicks;
    @Shadow private float deltaTickResidual;
    @Shadow private long lastMs;
    @Inject(method = "advanceGameTime", at = @At("HEAD"), cancellable = true)
    private void licho$powtorka(long l, CallbackInfoReturnable<Integer> ci) {
        if (!Powtorka.trwa()) return;
        int n = Powtorka.krok(); if (!Powtorka.trwa()) { lastMs = l; ci.setReturnValue(0); return; }
        float r = Powtorka.reszta(); deltaTicks = Math.max(0, n + r - deltaTickResidual); deltaTickResidual = r; lastMs = l; ci.setReturnValue(n);
    }
}
