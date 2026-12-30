package pl.licho.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Gra sama umie przerobić stary skin 64x32 i wyciąć przezroczystość z ciała. */
@Mixin(SkinTextureDownloader.class)
public interface SkinTextureDownloaderAccessor {
    @Invoker("processLegacySkin") static NativeImage licho$popraw(NativeImage i, String nazwa) { throw new AssertionError(); }
}
