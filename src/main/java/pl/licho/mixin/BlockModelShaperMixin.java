package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockModelShaper.class)
abstract class BlockModelShaperMixin {
    @ModifyReturnValue(method = "getBlockModel", at = @At("RETURN"))
    private BlockStateModel licho$kotwica(BlockStateModel z, BlockState s) { return pl.licho.ust.Moduly.KOTWICA.wl ? pl.licho.bron.Obrona.kotwica(s, z) : z; }
}
