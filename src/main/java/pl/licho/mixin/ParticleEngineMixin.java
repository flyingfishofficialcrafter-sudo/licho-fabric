package pl.licho.mixin;

import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.ust.Moduly;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
    @Shadow @Final private Map<ParticleRenderType, ParticleGroup<?>> particles;
    @Shadow @Final private Queue<Particle> particlesToAdd;

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void licho$limit(Particle p, CallbackInfo ci) {
        if (!Moduly.PYLY.wl) return;
        if (!Moduly.PYL_BLOK.v && p instanceof TerrainParticle) { ci.cancel(); return; }
        int n = particlesToAdd.size(), max = (int) (Moduly.PYL_LIMIT.v * pl.licho.szybko.Straz.ile());
        if (n < max) for (ParticleGroup<?> g : particles.values()) n += g.size();
        if (n >= max) ci.cancel();
    }

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void licho$rodzaj(ParticleOptions o, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> ci) {
        // Bąbelki własnych mikstur powstają w środku gracza, czyli tuż przed oczami.
        if (o.getType() == ParticleTypes.ENTITY_EFFECT && Moduly.WIDOK.wl && Moduly.WID_BABELKI.v) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson() && mc.player.getBoundingBox().inflate(.05).contains(x, y, z)) { ci.setReturnValue(null); return; }
        }
        // Szare cięcie z gry zastępuje smuga naszej broni; cudze cięcia zostają.
        if (o.getType() == ParticleTypes.SWEEP_ATTACK && Moduly.POSW.wl && Moduly.POSW_SZARA.v && Moduly.POSW_SMUGA.v) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.options.getCameraType().isFirstPerson() && mc.player.distanceToSqr(x, mc.player.getY(), z) < 2.2 && pl.licho.bron.Zbrojownia.nasza(mc.player.getMainHandItem())) { ci.setReturnValue(null); return; }
        }
        if (!Moduly.PYLY.wl) return;
        ParticleType<?> t = o.getType();
        if (!Moduly.PYL_WYBUCH.v && (t == ParticleTypes.EXPLOSION || t == ParticleTypes.EXPLOSION_EMITTER) || !Moduly.PYL_MIKST.v && (t == ParticleTypes.EFFECT || t == ParticleTypes.INSTANT_EFFECT || t == ParticleTypes.ENTITY_EFFECT)) ci.setReturnValue(null);
    }
}
