package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.ARGB;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.efekt.Niebo;
import pl.licho.ust.Moduly;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDevice()Lcom/mojang/blaze3d/systems/GpuDevice;"))
    private void licho$bezMgly(Camera c, int i, DeltaTracker d, float f, ClientLevel l, CallbackInfoReturnable<Vector4f> ci, @Local FogData m) {
        if (Moduly.WIDOK.wl && Moduly.WID_MGLA_WODA.v && c.getFluidInCamera() == net.minecraft.world.level.material.FogType.WATER) { m.environmentalStart = 32; m.environmentalEnd = 320; return; }
        if (!Moduly.MGLA.wl || !Niebo.wolno(c)) return;
        m.environmentalStart = m.renderDistanceStart = 1e6f;
        m.environmentalEnd = m.renderDistanceEnd = 1.1e6f;
    }
    @ModifyReturnValue(method = "computeFogColor", at = @At("RETURN"))
    private Vector4f licho$kolor(Vector4f v, Camera c, float f, ClientLevel l, int i, float g) {
        if (!Niebo.wlaczone() || !Niebo.wolno(c)) return v;
        if (!Moduly.NIEBO.wl || !Moduly.NIEBO_KOL_WL.v) return Niebo.mgla(v);
        int k = Moduly.NIEBO_KOL.kolor();
        return new Vector4f(ARGB.redFloat(k), ARGB.greenFloat(k), ARGB.blueFloat(k), 1);
    }
}
