package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.stroj.Peleryna;
import pl.licho.ust.Moduly;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @Unique private PlayerSkin licho$zrodlo, licho$skorka;
    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
    private PlayerSkin licho$peleryna(PlayerSkin s) {
        if ((Object) this != Minecraft.getInstance().player) return s;
        s = pl.licho.konto.Skorka.zaloz(s);
        if (!Moduly.PELERYNA.wl) return s;
        Peleryna.klatka();
        var p = Peleryna.teraz();
        if (licho$zrodlo != s || licho$skorka.cape() != p) { licho$zrodlo = s; licho$skorka = new PlayerSkin(s.body(), p, p, s.model(), s.secure()); }
        return licho$skorka;
    }
}
