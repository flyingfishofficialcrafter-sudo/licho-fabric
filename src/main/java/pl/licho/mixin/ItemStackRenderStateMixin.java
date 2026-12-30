package pl.licho.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Każda postać dostaje co klatkę cztery opisy przedmiotów, zwykle pustych. Puste mają jedną wspólną warstwę, a własna powstaje dopiero dla prawdziwego przedmiotu. */
@Mixin(ItemStackRenderState.class)
abstract class ItemStackRenderStateMixin {
    @Shadow private int activeLayerCount;
    @Shadow private ItemStackRenderState.LayerRenderState[] layers;
    @Unique private static ItemStackRenderState.LayerRenderState licho$pusta;

    @Redirect(method = "<init>", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/item/ItemStackRenderState;)Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;"))
    private ItemStackRenderState.LayerRenderState licho$pozniej(ItemStackRenderState s) {
        ItemStackRenderState.LayerRenderState p = licho$pusta;
        return p != null ? p : (licho$pusta = s.new LayerRenderState());
    }

    @Inject(method = "newLayer", at = @At("HEAD"))
    private void licho$teraz(CallbackInfoReturnable<ItemStackRenderState.LayerRenderState> c) {
        if (activeLayerCount < layers.length && layers[activeLayerCount] == licho$pusta) layers[activeLayerCount] = ((ItemStackRenderState) (Object) this).new LayerRenderState();
    }
}
