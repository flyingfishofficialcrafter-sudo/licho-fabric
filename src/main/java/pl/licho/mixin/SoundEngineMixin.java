package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.Mikser;
import pl.licho.ust.Moduly;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
    private float licho$mikser(float v, SoundInstance d) { return Moduly.MIKSER.wl ? v * Mikser.ile(d.getIdentifier()) : v; }
}
