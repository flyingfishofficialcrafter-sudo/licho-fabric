package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.konto.Skorka;

/** Skin z launchera na własnej postaci: na ciele, na liście graczy i w czacie. */
@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
    @Shadow @Final private GameProfile profile;
    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
    private PlayerSkin licho$skin(PlayerSkin s) {
        if (!Skorka.widac) return s;
        var ja = Minecraft.getInstance().player;
        return ja != null && ja.getUUID().equals(profile.id()) ? Skorka.zaloz(s) : s;
    }
}
