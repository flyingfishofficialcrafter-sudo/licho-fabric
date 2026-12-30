package pl.licho.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.powtorki.Powtorka;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void licho$powtorka(Vec3 v, CallbackInfo ci) { if (Powtorka.moj(this)) { Powtorka.rusz((LocalPlayer) (Object) this); ci.cancel(); } }
}
