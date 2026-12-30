package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.bron.Kolorki;

@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
    @ModifyExpressionValue(method = "appendItemLayers", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object licho$obrazek(Object z, @Local(argsOnly = true) ItemStack s, @Local(argsOnly = true) ItemDisplayContext gdzie, @Local(argsOnly = true) ItemOwner czyje) { return z == null ? null : Kolorki.wyglad((Identifier) z, s, gdzie, czyje); }
}
