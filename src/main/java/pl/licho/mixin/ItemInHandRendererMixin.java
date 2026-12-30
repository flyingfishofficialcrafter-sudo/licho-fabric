package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.bron.Zbrojownia;
import pl.licho.ust.Moduly;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER), cancellable = true)
    private void licho$reka(AbstractClientPlayer g, float f, float pt, InteractionHand r, float zamach, ItemStack s, float wys, PoseStack p, SubmitNodeCollector c, int swiatlo, CallbackInfo ci) {
        if (Moduly.TARCZA.wl && s.is(net.minecraft.world.item.Items.SHIELD) && !pl.licho.Paczki.tarcza()) pl.licho.bron.Obrona.ustawTarcze(p, (r == InteractionHand.MAIN_HAND) == (g.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1, g.isUsingItem() && g.getUsedItemHand() == r);
        else if (Moduly.WIDOK.wl && s.getItem() instanceof ShieldItem) p.translate(0, -Moduly.WID_TARCZA.f() / 100, 0);
        Zbrojownia.ustaw(p, s, r == InteractionHand.MAIN_HAND, (r == InteractionHand.MAIN_HAND) == (g.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1);
        if (Zbrojownia.reka(g, r, zamach, s, wys, p, c, swiatlo)) { p.popPose(); ci.cancel(); }
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
    private float licho$bezOpadania(float v) { return Moduly.REKA.wl && Moduly.REKA_BEZ_OPAD.v ? 1 : v; }
}
