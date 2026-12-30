package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.gui.Okna;

@Mixin(ContainerScreen.class)
abstract class ContainerScreenMixin {
    @ModifyExpressionValue(method = "renderBg", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/ContainerScreen;CONTAINER_BACKGROUND:Lnet/minecraft/resources/Identifier;", opcode = Opcodes.GETSTATIC))
    private Identifier licho$okno(Identifier z) { return Okna.skrzynia(z, ((ContainerScreen) (Object) this).getTitle()); }
}
