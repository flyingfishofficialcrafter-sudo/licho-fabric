package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Scianki;
import pl.licho.szybko.Tlum;

@Mixin(ItemFeatureRenderer.class)
abstract class ItemFeatureRendererMixin {
    @Unique private static float licho$kwadrat(PoseStack p) { var m = p.last().pose(); return m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32(); }
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderItem(Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II[ILjava/util/List;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"))
    private void licho$bezTylu(ItemDisplayContext gdzie, PoseStack p, MultiBufferSource b, int sw, int na, int[] kol, List<BakedQuad> l, RenderType t, ItemStackRenderState.FoilType f, Operation<Void> o) {
        o.call(gdzie, p, b, sw, na, kol, Scianki.widoczne(l, p.last().pose(), t, gdzie), t, f == ItemStackRenderState.FoilType.STANDARD && gdzie != ItemDisplayContext.GUI && !gdzie.firstPerson() && Tlum.bezBlysku(licho$kwadrat(p)) ? ItemStackRenderState.FoilType.NONE : f);
    }
}
