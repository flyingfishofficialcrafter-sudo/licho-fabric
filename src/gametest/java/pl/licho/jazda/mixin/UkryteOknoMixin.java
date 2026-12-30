package pl.licho.jazda.mixin;

import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sprawdziany idą w niewidocznym oknie, żeby nie wyskakiwały nikomu na ekran. */
@Mixin(Window.class)
abstract class UkryteOknoMixin {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J"))
    private void licho$ukryj(CallbackInfo ci) {
        if (System.getProperty("licho.scena") != null && System.getProperty("licho.widac") == null) GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
    }
}
