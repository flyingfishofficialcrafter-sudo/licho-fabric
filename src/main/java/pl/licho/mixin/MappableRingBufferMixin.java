package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuFence;
import com.mojang.blaze3d.systems.CommandEncoder;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Plot;
import pl.licho.ust.Moduly;

@Mixin(MappableRingBuffer.class)
abstract class MappableRingBufferMixin {
    @WrapOperation(method = "rotate", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;createFence()Lcom/mojang/blaze3d/buffers/GpuFence;"))
    private GpuFence licho$jedenPlot(CommandEncoder c, Operation<GpuFence> o) { return Moduly.PRZYSP.wl && Moduly.PRZ_PLOT.v ? Plot.nowy() : o.call(c); }
}
