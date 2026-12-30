package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.time.LocalTime;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import pl.licho.ust.Moduly;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @ModifyExpressionValue(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, at = @At(value = "CONSTANT", args = "intValue=100"), require = 0)
    private int licho$historia(int v) { return Moduly.CZAT.wl && Moduly.CZAT_HIST.v ? 2000 : v; }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true)
    private Component licho$godzina(Component c) {
        pl.licho.hud.Wyspa.czat(c);
        if (!Moduly.CZAT.wl || !Moduly.CZAT_GODZ.v) return c;
        LocalTime t = LocalTime.now();
        return Component.literal(String.format("%d:%02d ", t.getHour(), t.getMinute())).withStyle(ChatFormatting.GRAY).append(Component.empty().withStyle(ChatFormatting.WHITE).append(c));
    }

    @ModifyExpressionValue(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V", slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;textBackgroundOpacity()Lnet/minecraft/client/OptionInstance;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0))
    private Object licho$tlo(Object v) { return Moduly.CZAT.wl ? (Double) v * Moduly.CZAT_TLO.v / 100 : v; }
}
