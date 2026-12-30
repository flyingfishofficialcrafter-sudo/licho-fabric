package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.siec.Lobby;
import pl.licho.ust.Moduly;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
    @Unique private static final Component LICHO$ZNAK = Component.literal("\ue001 ").withStyle(Style.EMPTY.withColor(0xFFFFFF).withItalic(false).withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("licho", "znak"))));
    /** Kto gra na Lichu, ma na liście graczy małe oko przed nickiem. */
    @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
    private Component licho$znak(Component c, PlayerInfo p) { return Moduly.NAZWY.wl && Moduly.NAZ_LICHO.v && Lobby.nasz(p.getProfile().id()) ? Component.empty().append(LICHO$ZNAK).append(c) : c; }
}
