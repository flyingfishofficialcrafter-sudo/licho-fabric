package pl.licho.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pl.licho.szybko.Ekran;

@Mixin(Window.class)
abstract class WindowMixin {
    @ModifyArg(method = "updateVsync", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapInterval(I)V", remap = false))
    private int licho$spozniona(int v) { return Ekran.odstep(v); }
}
