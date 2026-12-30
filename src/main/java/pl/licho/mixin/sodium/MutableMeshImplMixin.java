package pl.licho.mixin.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caffeinemc.mods.sodium.client.render.frapi.mesh.MutableMeshImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.ust.Moduly;

/** Każdy przedmiot na ekranie dostaje co klatkę zapas na osiem ścianek z modów, prawie zawsze pusty. Zaczyna od jednej, a gdy trzeba więcej, zapas sam rośnie. */
@Mixin(value = MutableMeshImpl.class, remap = false)
abstract class MutableMeshImplMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=8"))
    private static int licho$zapas(int n) { return Moduly.PRZYSP.wl ? 1 : n; }
}
