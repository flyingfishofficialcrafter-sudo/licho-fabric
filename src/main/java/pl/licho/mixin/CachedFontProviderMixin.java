package pl.licho.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Pismo;

@Mixin(targets = "net.minecraft.client.gui.font.FontManager$CachedFontProvider")
abstract class CachedFontProviderMixin implements Pismo.Pamiec {
    @Shadow public abstract void invalidate();
    @Inject(method = "<init>", at = @At("RETURN"))
    private void licho$zapisz(CallbackInfo ci) { Pismo.PAMIECI.add(this); }
    @Override public void licho$zapomnij() { invalidate(); }
}
