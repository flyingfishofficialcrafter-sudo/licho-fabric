package pl.licho.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Film może mieć inne wymiary niż okno gry. */
@Mixin(Window.class)
public interface WindowAccessor {
    @Accessor("framebufferWidth") void licho$szer(int w);
    @Accessor("framebufferHeight") void licho$wys(int h);
}
