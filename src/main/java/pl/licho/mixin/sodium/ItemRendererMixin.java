package pl.licho.mixin.sodium;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Przedmioty;

@Mixin(value = ItemRenderer.class, priority = 1500)
abstract class ItemRendererMixin {
    @WrapWithCondition(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderQuadList(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Ljava/util/List;[III)V"))
    private static boolean licho$paczka(PoseStack p, VertexConsumer c, List<BakedQuad> l, int[] k, int sw, int na) { return !Przedmioty.rysuj(p.last(), c, l, k, sw, na); }
}
