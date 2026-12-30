package pl.licho.mixin;

import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

@Mixin(ToastManager.class)
abstract class ToastManagerMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void licho$powiadomienia(Toast t, CallbackInfo ci) {
        if (Moduly.WIDOK.wl && (Moduly.WID_PRZEPISY.v && (t instanceof RecipeToast || t instanceof TutorialToast) || Moduly.WID_OSIAG.v && t instanceof AdvancementToast)) ci.cancel();
    }
}
