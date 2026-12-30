package pl.licho.mixin.sodium;

import net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSectionCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

/** Kopie kawałków świata żyją pięć sekund, a Sodium co klatkę przegląda je wszystkie. Dwa razy na sekundę wystarczy. */
@Mixin(value = ClonedChunkSectionCache.class, remap = false)
abstract class ClonedChunkSectionCacheMixin {
    @Shadow private long time;
    @Unique private long licho$ostatnio;
    @Inject(method = "cleanup", at = @At("HEAD"), cancellable = true)
    private void licho$rzadziej(CallbackInfo ci) {
        long t = System.nanoTime();
        if (Moduly.PRZYSP.wl && Moduly.PRZ_SPRZAT.v && t - licho$ostatnio < 500_000_000L && licho$ostatnio != 0) { time = t; ci.cancel(); }
        else licho$ostatnio = t;
    }
}
