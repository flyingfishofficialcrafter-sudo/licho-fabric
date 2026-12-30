package pl.licho.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    /** Prawdziwy piorun w grze rozświetla też nasze chmury. */
    @Inject(method = "setSkyFlashTime", at = @At("HEAD"))
    private void licho$grzmot(int i, CallbackInfo ci) { if (i > 0) pl.licho.efekt.Niebo.grzmot = true; }
}
