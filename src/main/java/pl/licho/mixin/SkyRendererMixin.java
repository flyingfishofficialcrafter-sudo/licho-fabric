package pl.licho.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.efekt.Niebo;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
    /** RETURN, a nie TAIL: End i Nether kończą tę metodę wcześniej. */
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void licho$niebo(ClientLevel l, float f, Camera c, SkyRenderState s, CallbackInfo ci) {
        if (!Niebo.wlaczone()) return;
        if (Moduly.NIEBO.wl && Moduly.NIEBO_KOL_WL.v) s.skyColor = Moduly.NIEBO_KOL.kolor() | 0xFF000000;
        Niebo.stan(s);
    }
    /** Pełne niebo Licha zastępuje całe rysowanie z gry, więc nie kosztuje podwójnie. */
    private static boolean licho$zamiast() { return Niebo.moc() >= 1 && !Shadery.wl(); }
    @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
    private void licho$tlo(int i, CallbackInfo ci) { if (licho$zamiast()) { Niebo.czeka = true; ci.cancel(); } }
    @Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
    private void licho$end(CallbackInfo ci) { if (licho$zamiast()) { Niebo.czeka = true; ci.cancel(); } }
    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
    private void licho$zorza(PoseStack p, float f, int i, CallbackInfo ci) { if (licho$zamiast()) ci.cancel(); }
    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
    private void licho$ciala(PoseStack p, float a, float b, float c, MoonPhase m, float d, float e, CallbackInfo ci) { if (licho$zamiast()) ci.cancel(); }
    /** Zmierzch: niebo Licha powoli przykrywa zwykłe. */
    @Inject(method = "renderSunMoonAndStars", at = @At("TAIL"))
    private void licho$zmierzch(PoseStack p, float a, float b, float c, MoonPhase m, float d, float e, CallbackInfo ci) { if (Niebo.moc() > 0 && !Shadery.wl()) Niebo.rysuj(new Matrix4f(RenderSystem.getModelViewMatrix())); }
    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true)
    private void licho$dol(CallbackInfo ci) { if (licho$zamiast()) ci.cancel(); }
}
