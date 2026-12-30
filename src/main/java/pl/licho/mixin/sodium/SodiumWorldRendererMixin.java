package pl.licho.mixin.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.licho.szybko.Takt;
import pl.licho.szybko.Widok;

@Mixin(value = SodiumWorldRenderer.class, remap = false)
abstract class SodiumWorldRendererMixin {
    @WrapWithCondition(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;markGraphDirty()V"))
    private boolean licho$czyLiczyc(RenderSectionManager m, @Local(argsOnly = true) Camera k, @Local(argsOnly = true) ChunkRenderMatrices r, @Local(argsOnly = true) FogParameters f) { return Widok.ruch(k, r, f.cullDistance()); }

    /** Ruchome tekstury zmieniają się dwadzieścia razy na sekundę, więc raz na takt wystarczy zapisać, które widać. */
    @WrapWithCondition(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;tickVisibleRenders()V"))
    private boolean licho$razNaTakt(RenderSectionManager m) { return Takt.nowyDlaObrazkow(); }

    // Sodium 0.8.12 odczytuje sekcję po indeksie. Po usunięciu chunka może
    // jej już nie być. Obie pętle Sodium pomijają null w miejscu tablicy.
    @WrapOperation(method = {"extractBlockEntities", "iterateVisibleBlockEntities"},
        at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSection;getCulledBlockEntities"),
        require = 2)
    private BlockEntity[] licho$zywaSekcja(RenderSection sekcja, Operation<BlockEntity[]> odczyt) {
        return sekcja == null ? null : odczyt.call(sekcja);
    }

    @ModifyVariable(method = "setupTerrain", argsOnly = true, at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;update"))
    private Viewport licho$zapas(Viewport v, @Local(argsOnly = true) Camera k, @Local(argsOnly = true) ChunkRenderMatrices r, @Local(argsOnly = true) FogParameters f) { return Widok.szerszy(v, k, r, f.cullDistance()); }
}
