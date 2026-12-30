package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.szybko.Skory;
import pl.licho.szybko.Tlum;
import pl.licho.ust.Moduly;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @WrapOperation(method = "getRenderType", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderType(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType licho$skora(EntityModel<?> m, Identifier id, Operation<RenderType> o) {
        RenderType t = o.call(m, id);
        return t.pipeline() == RenderPipelines.ENTITY_TRANSLUCENT && Skory.pelna(id) ? RenderTypes.entityCutoutNoCull(id) : t;
    }
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void licho$razem(SubmitNodeCollector c, Model<?> m, Object stan, PoseStack p, RenderType t, int sw, int na, int kol, TextureAtlasSprite o, int obrys, ModelFeatureRenderer.CrumblingOverlay n, Operation<Void> gra) {
        TextureAtlasSprite s = o == null && stan instanceof AvatarRenderState a ? Skory.miejsce(a, t) : null;
        if (s == null) gra.call(c, m, stan, p, t, sw, na, kol, o, obrys, n);
        else gra.call(c, m, stan, p, Skory.typ(), sw, na, kol, s, obrys, n);
    }
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void licho$nick(LivingEntity e, double d, CallbackInfoReturnable<Boolean> ci) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player) { if (Moduly.NICK.wl && mc.getCameraEntity() == e && !mc.options.getCameraType().isFirstPerson() && Minecraft.renderNames() && !(mc.screen instanceof AbstractContainerScreen<?>) && !e.isInvisible()) ci.setReturnValue(true); }
        else if (Moduly.NICKI.wl && e instanceof Player && d > Moduly.NICKI_ODL.v * Moduly.NICKI_ODL.v) ci.setReturnValue(false);
    }
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void licho$pokonany(LivingEntity e, net.minecraft.client.renderer.entity.state.LivingEntityRenderState s, float pt, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { pl.licho.efekt.Finisher.opis(e, s); if (pl.licho.Gra.gasnie()) ((pl.licho.Gra.Bol) s).licho$bol(e.hurtTime > 0 ? Math.max(.01f, e.hurtTime - pt) : 0); }
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void licho$zycieMoba(LivingEntity e, net.minecraft.client.renderer.entity.state.LivingEntityRenderState s, float pt, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!Moduly.MOBY.wl || e instanceof net.minecraft.world.entity.Avatar || e instanceof net.minecraft.world.entity.decoration.ArmorStand || e.isInvisible() || !e.isAlive()) return;
        if (Minecraft.getInstance().crosshairPickEntity != e && !pl.licho.Walka.niedawno(e)) return;
        float z = e.getHealth(), m = e.getMaxHealth(); int k = z > m * .6f ? 0x7BE05A : z > m * .3f ? 0xFFC83A : 0xFF5A44;
        var t = net.minecraft.network.chat.Component.literal("❤ " + (int) Math.ceil(z) + "/" + (int) Math.ceil(m)).withColor(k);
        s.nameTag = s.nameTag == null ? t : net.minecraft.network.chat.Component.empty().append(s.nameTag).append(" ").append(t);
        if (s.nameTagAttachment == null) s.nameTagAttachment = e.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, e.getYRot(pt));
    }
    @Inject(method = "getOverlayCoords", at = @At("RETURN"), cancellable = true)
    private static void licho$bol(net.minecraft.client.renderer.entity.state.LivingEntityRenderState s, float bialy, CallbackInfoReturnable<Integer> ci) {
        if (s.hasRedOverlay && pl.licho.Gra.gasnie()) ci.setReturnValue(ci.getReturnValueI() & 0xFFFF | pl.licho.Gra.wierszBolu(((pl.licho.Gra.Bol) s).licho$bol()) << 16);
    }
}
