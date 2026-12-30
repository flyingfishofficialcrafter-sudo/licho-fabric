package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.gui.Okna;

@Mixin(SpriteResourceLoader.class)
interface SpriteResourceLoaderMixin {
    @ModifyExpressionValue(method = "method_52851", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private static NativeImage licho$okna(NativeImage o, @Local(argsOnly = true) Identifier id, @Local(argsOnly = true) Resource r) { return Okna.ikona(id, r, o); }
}
