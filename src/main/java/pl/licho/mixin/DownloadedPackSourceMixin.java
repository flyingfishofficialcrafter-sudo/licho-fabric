package pl.licho.mixin;

import net.minecraft.client.resources.server.DownloadedPackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DownloadedPackSource.class)
abstract class DownloadedPackSourceMixin {
    @Inject(method = "cleanupAfterDisconnect", at = @At("HEAD"))
    private void licho$koniec(CallbackInfo ci) { pl.licho.Paczki.zapomnij(); }
}
