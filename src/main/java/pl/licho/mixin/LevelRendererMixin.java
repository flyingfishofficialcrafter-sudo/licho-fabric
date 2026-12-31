package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import pl.licho.szybko.Sprint;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.efekt.Niebo;
import pl.licho.ust.Moduly;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Shadow @Final private LevelRenderState levelRenderState;
    @Unique private final Sprint licho$sprint = new Sprint();

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void licho$resetSprint(CallbackInfo ci) { licho$sprint.wyczysc(); }

    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void licho$startSprint(CallbackInfo ci) { licho$sprint.poczatek(); }

    @WrapOperation(method = "extractVisibleEntities", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private EntityRenderState licho$odczyt(LevelRenderer renderer, Entity e, float pt, Operation<EntityRenderState> gra) {
        return licho$sprint.odczyt(e, pt, gra, renderer);
    }

    /** Czy na płótnie obrysu coś zostało z poprzedniej klatki. */
    @Unique private boolean licho$obrysBrudny = true;

    /** Gra czyści i nakłada na cały ekran obrys świecących istot, nawet gdy żadna nie świeci. */
    @WrapWithCondition(method = "method_62214", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private boolean licho$czyscObrys(CommandEncoder c, GpuTexture a, int k, GpuTexture b, double d) {
        boolean swieci = levelRenderState.haveGlowingEntities, trzeba = swieci || licho$obrysBrudny || !Moduly.PRZYSP.wl || !Moduly.PRZ_PUSTE.v;
        licho$obrysBrudny = swieci;
        return trzeba;
    }
    /** Pełne niebo wchodzi zaraz po klockach: karta liczy je tylko tam, gdzie naprawdę je widać. */
    @Inject(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/blaze3d/textures/GpuSampler;)V", ordinal = 0, shift = At.Shift.AFTER))
    private void licho$niebo(CallbackInfo ci) { if (Niebo.czeka) { Niebo.czeka = false; Niebo.rysuj(new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix())); } }
    /** Stan klatki jest tu już wyczyszczony, więc decyduje to, co trafiło na płótno obrysu. */
    @Inject(method = "doEntityOutline", at = @At("HEAD"), cancellable = true)
    private void licho$pustyObrys(CallbackInfo ci) { if (!licho$obrysBrudny && Moduly.PRZYSP.wl && Moduly.PRZ_PUSTE.v) ci.cancel(); }

    /** Ciało pokonanego rysuje finisher, więc zwykłe znika. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "submitEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void licho$finisher(net.minecraft.client.renderer.entity.EntityRenderDispatcher d, net.minecraft.client.renderer.entity.state.EntityRenderState s, net.minecraft.client.renderer.state.CameraRenderState k, double x, double y, double z, com.mojang.blaze3d.vertex.PoseStack p, net.minecraft.client.renderer.SubmitNodeCollector c, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> gra) {
        if (!pl.licho.efekt.Finisher.zamiast(s, k, p)) gra.call(d, s, k, x, y, z, p, c);
    }

    /** Kształt Twojej postaci idzie jeszcze raz do kopii, z której powstają efekty. */
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void licho$postac(com.mojang.blaze3d.vertex.PoseStack p, LevelRenderState s, net.minecraft.client.renderer.SubmitNodeCollector c, CallbackInfo ci) { pl.licho.efekt.Skora.zlap(s, p); }

    /** Bez przezroczystości gra w ogóle nie rysuje chmur. */
    @ModifyExpressionValue(method = "renderLevel", slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getCloudsType()Lnet/minecraft/client/CloudStatus;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/EnvironmentAttributeProbe;getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;F)Ljava/lang/Object;", ordinal = 0))
    private Object licho$chmury(Object v) {
        if (Moduly.NIEBO_CHMURY.v) return v;
        float m = Niebo.moc();
        return m <= 0 ? v : pl.licho.Styl.alfa((Integer) v, 1 - m);
    }
}
