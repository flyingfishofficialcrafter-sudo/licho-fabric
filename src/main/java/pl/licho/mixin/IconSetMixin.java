package pl.licho.mixin;

import com.mojang.blaze3d.platform.IconSet;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IconSet.class)
abstract class IconSetMixin {
    /** Ikona okna i paska zadań. */
    @Inject(method = "getStandardIcons", at = @At("HEAD"), cancellable = true)
    private void licho$ikona(PackResources p, CallbackInfoReturnable<List<IoSupplier<InputStream>>> c) {
        List<IoSupplier<InputStream>> l = new ArrayList<>();
        for (int s : new int[] {16, 32, 48, 128, 256}) l.add(() -> {
            InputStream i = pl.licho.Licho.class.getResourceAsStream("/assets/licho/ikona/" + s + ".png");
            if (i == null) throw new FileNotFoundException("ikona " + s);
            return i;
        });
        c.setReturnValue(l);
    }
}
