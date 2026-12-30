package pl.licho.mixin;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Gra;

@Mixin(OverlayTexture.class)
abstract class OverlayTextureMixin {
    @Shadow @Final private DynamicTexture texture;
    @Inject(method = "<init>", at = @At("TAIL"))
    private void licho$zapamietaj(CallbackInfo ci) { Gra.nakladka = texture; }
}
