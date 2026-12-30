package pl.licho.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.szybko.Opoznienie;
import pl.licho.szybko.Plot;

@Mixin(value = RenderSystem.class, remap = false)
abstract class RenderSystemMixin {
    @Inject(method = "flipFrame", at = @At("HEAD"))
    private static void licho$przed(CallbackInfo ci) { pl.licho.szybko.Wysylka.koniec(); Plot.koniecKlatki(); }

    @Inject(method = "flipFrame", at = @At("TAIL"))
    private static void licho$po(CallbackInfo ci) { Opoznienie.poKlatce(); }

    @Inject(method = "limitDisplayFPS", at = @At("HEAD"), cancellable = true)
    private static void licho$rowno(int fps, CallbackInfo ci) { if (Opoznienie.limit(fps)) ci.cancel(); }
}
