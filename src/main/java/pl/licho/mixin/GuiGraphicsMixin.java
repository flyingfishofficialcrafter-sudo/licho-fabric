package pl.licho.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.bron.Zbrojownia;
import pl.licho.gui.Najazd;
import pl.licho.gui.Okna;
import pl.licho.ust.Moduly;

@Mixin(GuiGraphics.class)
abstract class GuiGraphicsMixin {
    @ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int licho$napis(int k) { return Okna.napis(k); }

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V", at = @At("HEAD"), cancellable = true)
    private void licho$ikona(LivingEntity e, Level l, ItemStack s, int x, int y, int nr, CallbackInfo ci) { if (Zbrojownia.ikona((GuiGraphics) (Object) this, s, x, y)) ci.cancel(); }

    @Inject(method = "renderTooltip", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;", shift = At.Shift.AFTER))
    private void licho$dymek(CallbackInfo ci, @Local(ordinal = 0) Vector2ic w, @Local(ordinal = 4) int szer, @Local(ordinal = 5) int wys) {
        if (!Moduly.NAJAZD.wl || !Moduly.NAJ_DYMKI.v) return;
        float s = Najazd.dymek(szer * 4096 + wys);
        if (s == 1) return;
        GuiGraphics g = (GuiGraphics) (Object) this;
        g.pose().translate(w.x(), w.y() + wys / 2f); g.pose().scale(s, s); g.pose().translate(-w.x(), -w.y() - wys / 2f);
    }
}
