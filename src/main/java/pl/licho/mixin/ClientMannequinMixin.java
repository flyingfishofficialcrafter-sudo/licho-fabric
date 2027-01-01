package pl.licho.mixin;

import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.arena.Arena;

/** Gra nie animuje zamachu manekina, a boty na arenie nim są. */
@Mixin(ClientMannequin.class)
abstract class ClientMannequinMixin extends Mannequin {
    protected ClientMannequinMixin(EntityType<Mannequin> t, Level l) { super(t, l); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void licho$zamach(CallbackInfo ci) { if (Arena.running()) updateSwingTime(); }
}
