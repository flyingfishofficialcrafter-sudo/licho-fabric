package pl.licho.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.hud.Hud;
import pl.licho.hud.Odnowienia;

@Mixin(ItemCooldowns.class)
abstract class ItemCooldownsMixin {
    @Inject(method = "addCooldown(Lnet/minecraft/resources/Identifier;I)V", at = @At("TAIL"))
    private void licho$start(Identifier id, int ticki, CallbackInfo ci) {
        var p = Minecraft.getInstance().player;
        if (p != null && Hud.ODNOW.wl && (Object) this == p.getCooldowns()) Odnowienia.dodaj(id, ticki);
    }
}
