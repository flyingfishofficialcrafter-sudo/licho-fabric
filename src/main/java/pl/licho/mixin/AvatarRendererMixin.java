package pl.licho.mixin;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.stroj.Stroj;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void licho$stroj(Avatar a, AvatarRenderState s, float f, CallbackInfo ci) { if (a == net.minecraft.client.Minecraft.getInstance().player) pl.licho.bron.NaPostaci.klatka(); if (Stroj.jest()) Stroj.ukryj(s);
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.player!=null && a!=mc.player && a!=mc.crosshairPickEntity && a.level()==mc.level && !a.isCurrentlyGlowing()){
            boolean lod=pl.licho.ust.Studio.lod(a.distanceToSqr(mc.player));
            if(lod||pl.licho.ust.Studio.calm()) s.showCape=s.showExtraEars=false;
            if(lod) s.showJacket=s.showLeftPants=s.showRightPants=s.showLeftSleeve=s.showRightSleeve=false;
        } }
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZIDLnet/minecraft/client/renderer/state/CameraRenderState;)V"))
    private void licho$nick(net.minecraft.client.renderer.SubmitNodeCollector c, com.mojang.blaze3d.vertex.PoseStack p, net.minecraft.world.phys.Vec3 v, int y, net.minecraft.network.chat.Component t, boolean przez, int sw, double d, net.minecraft.client.renderer.state.CameraRenderState k, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> gra, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) AvatarRenderState s) {
        pl.licho.efekt.Nametagi.zacznij(s);
        try { gra.call(c, p, v, y, t, przez, sw, d, k); } finally { pl.licho.efekt.Nametagi.koniec(); }
    }
}
