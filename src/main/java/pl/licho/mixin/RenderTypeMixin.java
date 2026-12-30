package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Wysylka;

@Mixin(RenderType.class)
abstract class RenderTypeMixin {
    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexFormat;uploadImmediateVertexBuffer(Ljava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;"))
    private GpuBuffer licho$doKregu(VertexFormat f, ByteBuffer b, Operation<GpuBuffer> o) { GpuBuffer k = Wysylka.daj(b, f.getVertexSize()); return k != null ? k : o.call(f, b); }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;drawIndexed(IIII)V"))
    private void licho$odRogu(RenderPass r, int pierwszy, int od, int ile, int razy, Operation<Void> o) { o.call(r, pierwszy + Wysylka.pierwszy, od, ile, razy); }
}
