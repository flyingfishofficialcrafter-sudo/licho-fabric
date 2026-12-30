package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.ust.Moduly;

@Mixin(CameraType.class)
abstract class CameraTypeMixin {
    @ModifyReturnValue(method = "cycle", at = @At("RETURN"))
    private CameraType licho$bezPrzodu(CameraType t) { return Moduly.KAMERA.wl && Moduly.KAM_PRZOD.v && t == CameraType.THIRD_PERSON_FRONT ? CameraType.FIRST_PERSON : t; }
}
