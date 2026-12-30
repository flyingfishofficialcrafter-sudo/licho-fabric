package pl.licho.mixin;

import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.szybko.Tlum;

@Mixin(FontSet.class)
abstract class FontSetMixin {
    @Inject(method = {"resetTextures", "close"}, at = @At("HEAD"))
    private void licho$noweLitery(CallbackInfo ci) { Tlum.noweLitery(); }
}
