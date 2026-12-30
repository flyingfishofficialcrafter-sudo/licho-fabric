package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Potoki;

@Mixin(ShaderManager.class)
abstract class ShaderManagerMixin {
    private static final String WGRAJ = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V";
    @Inject(method = WGRAJ, at = @At("HEAD"), require = 0)
    private void licho$odNowa(ShaderManager.Configs k, ResourceManager m, ProfilerFiller p, CallbackInfo ci) { Potoki.odNowa(); pl.licho.stroj.Peleryna.odNowa(); }
    @ModifyExpressionValue(method = WGRAJ, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/CompiledRenderPipeline;isValid()Z"), require = 0)
    private boolean licho$jedenShader(boolean v, @Local RenderPipeline p) { return Potoki.sprawdz(p, v); }
}
