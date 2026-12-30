package pl.licho.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.WeatherRenderState;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherEffectRendererMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void licho$bezDeszczu(Level l, int i, float f, Vec3 v, WeatherRenderState s, CallbackInfo ci) { if (Moduly.POGODA.wl || pl.licho.efekt.Pogoda.zamiast()) ci.cancel(); }
    @Inject(method = "tickRainParticles", at = @At("HEAD"), cancellable = true)
    private void licho$bezKropli(ClientLevel l, Camera c, int i, ParticleStatus s, int j, CallbackInfo ci) { if (Moduly.POGODA.wl || pl.licho.efekt.Pogoda.zamiast()) ci.cancel(); }
}
