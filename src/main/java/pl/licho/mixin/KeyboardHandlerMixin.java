package pl.licho.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Licho;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void licho$klawisz(long okno, int akcja, KeyEvent e, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (akcja == 1 && mc.screen == null && mc.getOverlay() == null && okno == mc.getWindow().handle() && Licho.klawisz(mc, e.key())) ci.cancel();
    }
}
