package pl.licho.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Najazd;
import pl.licho.gui.Okna;
import pl.licho.start.Tlo;
import pl.licho.ust.Moduly;

@Mixin(Screen.class)
abstract class ScreenMixin {
    @org.spongepowered.asm.mixin.Unique private long licho$wejscie;
    @org.spongepowered.asm.mixin.Unique private boolean licho$ruch;
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"))
    private void licho$klatka(GuiGraphics g, int x, int y, float d, CallbackInfo ci) { licho$bylo = false; if ((Object) this instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) Okna.otwarte((Screen) (Object) this);
        if(pl.licho.ust.Studio.motion!=0 && (Object)this instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>){
            long now=System.nanoTime(); if(licho$wejscie==0)licho$wejscie=now;
            float w=1-(now-licho$wejscie)/160000000f;
            if(w>0){
                licho$ruch=true;g.pose().pushMatrix();
                g.pose().translate(pl.licho.ust.Studio.motion==2?-16*w*w:0,pl.licho.ust.Studio.motion==1?14*w*w:0);
            }
        }
        if (Moduly.NAJAZD.wl) Najazd.ramka(); }
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
    private void licho$iskry(GuiGraphics g, int x, int y, float d, CallbackInfo ci) { if(licho$ruch){g.pose().popMatrix();licho$ruch=false;} Okna.napisy = false; if (Moduly.NAJAZD.wl) Najazd.rysujIskry(g); }

    /** Gra pozwala rozmyć obraz raz na klatkę, a wąski ekwipunek z księgą rysuje tło dwa razy. */
    @org.spongepowered.asm.mixin.Unique private static boolean licho$bylo;
    @Shadow public int width, height;
    @Shadow protected abstract void renderBlurredBackground(GuiGraphics g);
    @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void licho$okno(GuiGraphics g, CallbackInfo ci) {
        Screen e = (Screen) (Object) this;
        if (Okna.rozmyte(e)) { if (!licho$bylo) { licho$bylo = true; renderBlurredBackground(g); g.fill(0, 0, width, height, 0x700C0A05); } ci.cancel(); }
        else if (Okna.tlo(g, e)) ci.cancel();
    }

    /** Postępy gra rysuje na tle z menu, a nie na świecie, więc wchodzą osobno. */
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void licho$postepy(GuiGraphics g, int x, int y, float d, CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.client.gui.screens.advancements.AdvancementsScreen e && Okna.tlo(g, e)) ci.cancel();
    }

    /** Ta sama tapeta za ustawieniami, listą serwerów i światów. */
    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void licho$tlo(GuiGraphics g, float d, CallbackInfo ci) {
        if (!Moduly.START.wl) return;
        Tlo.rysuj(g, false);
        ci.cancel();
    }
}
