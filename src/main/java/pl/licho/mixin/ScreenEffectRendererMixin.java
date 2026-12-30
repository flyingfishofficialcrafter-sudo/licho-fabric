package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
    private static void licho$bezOgnia(PoseStack p, MultiBufferSource b, TextureAtlasSprite s, CallbackInfo ci) { if (Moduly.WIDOK.wl && Moduly.WID_OGIEN.v <= 0) ci.cancel(); }

    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
    private static float licho$niskiOgien(float y) { return Moduly.WIDOK.wl ? y - .55f * (1 - Moduly.WID_OGIEN.f() / 100) : y; }

    @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
    private static void licho$bezWody(Minecraft m, PoseStack p, MultiBufferSource b, CallbackInfo ci) { if (Moduly.WIDOK.wl && Moduly.WID_POD_WODA.v) ci.cancel(); }

    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
    private void licho$bezTotemu(PoseStack p, float f, SubmitNodeCollector c, CallbackInfo ci) { if (Moduly.WIDOK.wl && Moduly.WID_TOTEM.v <= 0) ci.cancel(); else pl.licho.bron.Kolorki.swoj = true; }

    @Inject(method = "renderItemActivationAnimation", at = @At("RETURN"))
    private void licho$poTotemie(PoseStack p, float f, SubmitNodeCollector c, CallbackInfo ci) { pl.licho.bron.Kolorki.swoj = false; }

    @WrapOperation(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void licho$malyTotem(PoseStack p, float x, float y, float z, Operation<Void> o) { float s = Moduly.WIDOK.wl ? Moduly.WID_TOTEM.f() / 100 : 1; o.call(p, x * s, y * s, z * s); }
}
