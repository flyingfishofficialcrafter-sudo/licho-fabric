package pl.licho.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.szybko.PamiecHud;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Shadow @Final private Map<VertexFormat, MappableRingBuffer> vertexBuffers;
    @Shadow @Final private List<?> draws;
    @Shadow @Final private List<?> meshesToDraw;
    @Shadow private int firstDrawIndexAfterBlur;
    @Shadow private void draw(GpuBufferSlice s) { }
    @Unique private boolean licho$trzyma;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void licho$zPamieci(GpuBufferSlice s, CallbackInfo ci) {
        if (PamiecHud.pomin() && licho$trzyma) { draw(s); ci.cancel(); return; }
        if (!licho$trzyma) return;
        for (MappableRingBuffer b : vertexBuffers.values()) b.rotate();
        draws.clear();
        firstDrawIndexAfterBlur = Integer.MAX_VALUE;
        licho$trzyma = false;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"), cancellable = true)
    private void licho$zostaw(GpuBufferSlice s, CallbackInfo ci) {
        if (!PamiecHud.trzymaj()) return;
        licho$trzyma = true;
        PamiecHud.zlozone();
        meshesToDraw.clear();
        licho$porzadek();
        ci.cancel();
    }
    @Shadow private void clearUnusedOversizedItemRenderers() { }
    @Shadow @Final net.minecraft.client.gui.render.state.GuiRenderState renderState;
    @Unique private void licho$porzadek() { renderState.reset(); clearUnusedOversizedItemRenderers(); }
}
