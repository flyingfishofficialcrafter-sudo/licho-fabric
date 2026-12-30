package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.bron.Zbrojownia;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void licho$bron(ItemStackRenderState m, PoseStack p, SubmitNodeCollector c, int swiatlo, int nakl, int obrys, Operation<Void> gra, @Local(argsOnly = true) ArmedEntityRenderState stan, @Local(argsOnly = true) ItemStack s, @Local(argsOnly = true) HumanoidArm reka) {
        if (pl.licho.efekt.Cialo.lapie) return;
        if (!Zbrojownia.postac(stan, s, reka, p, c, swiatlo)) gra.call(m, p, c, swiatlo, nakl, obrys);
    }
}
