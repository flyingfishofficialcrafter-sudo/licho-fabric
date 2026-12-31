package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Zoom;
import pl.licho.efekt.Niebo;
import pl.licho.efekt.Shadery;
import pl.licho.hud.Hud;
import pl.licho.szybko.PamiecHud;
import pl.licho.ust.Moduly;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @org.spongepowered.asm.mixin.Unique
    private com.mojang.blaze3d.pipeline.TextureTarget licho$obraz;
    @org.spongepowered.asm.mixin.Unique
    private void licho$zwolnij() {
        if (licho$obraz != null) { licho$obraz.destroyBuffers(); licho$obraz=null; }
    }

    @Inject(method="close",at=@At("HEAD"))
    private void licho$koniec(CallbackInfo ci){licho$zwolnij();}

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="render",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void licho$skala(GameRenderer r, DeltaTracker tracker,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        int percent=pl.licho.ust.Studio.scale();
        var out=minecraft.getMainRenderTarget();
        if(percent>=100 || minecraft.screen!=null || minecraft.level==null || Shadery.wl() ||
           pl.licho.Plotno.inne!=null || pl.licho.powtorki.Powtorka.trwa() || out.width<854 || out.height<480){
            if(percent>=100)licho$zwolnij();
            original.call(r,tracker); return;
        }
        int w=out.width*percent/100,h=out.height*percent/100;
        if(licho$obraz==null || licho$obraz.width!=w || licho$obraz.height!=h){
            licho$zwolnij();
            licho$obraz=new com.mojang.blaze3d.pipeline.TextureTarget("Licho Studio",w,h,true);
        }
        com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder()
            .clearColorAndDepthTextures(licho$obraz.getColorTexture(),0xff000000,licho$obraz.getDepthTexture(),1);
        pl.licho.Plotno.inne=licho$obraz;
        try { original.call(r,tracker); } finally { pl.licho.Plotno.inne=null; }
        licho$obraz.blitAndBlendToTexture(out.getColorTextureView());
    }

    @Shadow @Final private Camera mainCamera;
    @Shadow @Final Minecraft minecraft;

    @Inject(method = "render", at = @At("HEAD"))
    private void licho$klatka(DeltaTracker d, boolean b, CallbackInfo ci) { pl.licho.Pismo.klatka(minecraft); Shadery.klatka(); pl.licho.ust.Studio.frame(minecraft); Hud.klatka(); pl.licho.szybko.Straz.klatka(minecraft); pl.licho.szybko.Scianki.klatka(minecraft); pl.licho.szybko.Tlum.klatka(minecraft); pl.licho.szybko.Kolejka.klatka(); PamiecHud.klatka(minecraft); }
    /** Gdy tapeta zakrywa cały ekran, świat i HUD pod nią nie są rysowane. */
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private boolean licho$zaslonieta(boolean swiat) { pl.licho.gui.Okna.klatka(minecraft); return swiat && !pl.licho.gui.Okna.zaslania(); }

    // Gdy HUD idzie z pamięci, gra w ogóle go nie układa.
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean licho$hud(Gui h, GuiGraphics g, DeltaTracker d) { return !PamiecHud.pomin(); }
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderSavingIndicator(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean licho$zapis(Gui h, GuiGraphics g, DeltaTracker d) { return !PamiecHud.pomin(); }
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderDebugOverlay(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private boolean licho$f3(Gui h, GuiGraphics g) { return !PamiecHud.pomin(); }
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;render(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private boolean licho$dymki(ToastManager t, GuiGraphics g) { return !PamiecHud.pomin() && !pl.licho.powtorki.Powtorka.trwa(); }

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float licho$zoom(float fov, Camera c, float pt, boolean swiat) { return !swiat ? fov : Moduly.ZOOM.wl ? pl.licho.powtorki.Powtorka.fov(fov) / Zoom.mnoznik() : pl.licho.powtorki.Powtorka.fov(fov); }

    /** Przy shaderach niebo rysuje paczka, więc nasze wchodzi na sam koniec, tylko tam, gdzie nic nie stoi. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V", shift = At.Shift.AFTER))
    private void licho$niebo(DeltaTracker d, CallbackInfo ci, @Local(ordinal = 1) Matrix4f widok) { if (Niebo.moc() > 0 && Shadery.wl() && Niebo.wolno(mainCamera)) { Niebo.dal(); Niebo.rysuj(widok); } pl.licho.efekt.Pogoda.rysuj(widok); pl.licho.efekt.Blask.rysuj(widok); }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void licho$reka(float f, boolean b, Matrix4f m, CallbackInfo ci) { if (Moduly.ZOOM.wl && Moduly.ZOOM_REKA.v && Zoom.ostatni() > 1.1f || pl.licho.gui.Menu.przymierzalnia() || pl.licho.powtorki.Powtorka.bezReki()) ci.cancel(); }

    /** Broń Licha wchodzi zaraz po ręce z gry, na gotowy obraz świata. Działa tak samo z shaderami i bez. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(FZLorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    private void licho$bron(DeltaTracker d, CallbackInfo ci) { pl.licho.bron.Kuznia.rysuj(); }

    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void licho$szarpniecie(PoseStack p, float f, CallbackInfo ci) { float k = pl.licho.bron.Zbrojownia.przechyl(); if (k != 0) p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(k)); }

    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object licho$wstrzas(Object v) { return Moduly.WIDOK.wl ? (Double) v * Moduly.WID_WSTRZAS.v / 100 : v; }

    @ModifyExpressionValue(method = "tickFov", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object licho$fov(Object v) { return Moduly.KAMERA.wl ? (Double) v * Moduly.KAM_FOV.v / 100 : v; }
}
