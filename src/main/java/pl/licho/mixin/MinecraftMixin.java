package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.licho.gui.Klawiatura;
import pl.licho.start.Start;
import pl.licho.ust.Moduly;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow public Screen screen;
    @Shadow public net.minecraft.client.multiplayer.ClientLevel level;
    @Shadow public net.minecraft.client.player.LocalPlayer player;
    @Shadow public boolean noRender;
    @Shadow public abstract boolean isGameLoadFinished();

    /** Podgląd w menu maluje na własnym obrazku. */
    @ModifyReturnValue(method = "getMainRenderTarget", at = @At("RETURN"))
    private com.mojang.blaze3d.pipeline.RenderTarget licho$plotno(com.mojang.blaze3d.pipeline.RenderTarget t) { return pl.licho.Plotno.inne == null ? t : pl.licho.Plotno.inne; }

    /** Świat i tak czyści ekran, zanim zacznie się rysować, więc pierwsze czyszczenie jest zbędne. */
    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private boolean licho$czysc(CommandEncoder c, GpuTexture a, int k, GpuTexture b, double d, boolean swiat) {
        return !(swiat && level != null && player != null && !noRender && isGameLoadFinished() && Moduly.PRZYSP.wl && Moduly.PRZ_PUSTE.v && !pl.licho.efekt.Shadery.wl());
    }

    /** Zwykły ekran tytułowy zamienia się w ekran Licha, skądkolwiek przyszedł. */
    @ModifyVariable(method = "setScreen", argsOnly = true, at = @At("HEAD"))
    private Screen licho$start(Screen s) {
        if (pl.licho.powtorki.Powtorka.trwa()) return pl.licho.powtorki.Powtorka.ekran(s);
        if (s == null) return null;
        if (s instanceof net.minecraft.client.gui.screens.DisconnectedScreen r) { Screen e = pl.licho.start.EkranSesji.zamiast(r); return e == null ? s : e; }
        if (s.getClass() == TitleScreen.class && Moduly.START.wl) return new Start();
        if (s.getClass() == net.minecraft.client.gui.screens.PauseScreen.class && ((net.minecraft.client.gui.screens.PauseScreen) s).showsPauseMenu() && Moduly.PAUZA.wl) {
            if (!pl.licho.start.Pauza.zwykle) return new pl.licho.start.Pauza();
            pl.licho.start.Pauza.zwykle = false;
        }
        return s.getClass() == KeyBindsScreen.class && Moduly.MENU_KLAW.v ? new Klawiatura(screen) : s;
    }

    @ModifyExpressionValue(method = "setScreen", at = @At(value = "NEW", target = "()Lnet/minecraft/client/gui/screens/TitleScreen;"))
    private TitleScreen licho$powrot(TitleScreen s) { return Moduly.START.wl ? new Start() : s; }

    @org.spongepowered.asm.mixin.injection.Inject(method = "tick", at = @At("HEAD"))
    private void licho$przedTickiem(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { pl.licho.powtorki.Powtorka.przedTickiem(); }
    @org.spongepowered.asm.mixin.injection.Inject(method = "tick", at = @At("TAIL"))
    private void licho$poTicku(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { pl.licho.powtorki.Powtorka.poTicku(); pl.licho.powtorki.Nagrywanie.tick((Minecraft) (Object) this); }
    /** Gdy powstaje film, klatka idzie do pliku, a w oknie widać jej zmniejszony podgląd. */
    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V"))
    private boolean licho$film(com.mojang.blaze3d.pipeline.RenderTarget t) { if (pl.licho.powtorki.Nagrywanie.trwa()) pl.licho.powtorki.Nagrywanie.klatka(); return pl.licho.powtorki.Powtorka.naEkran(); }

    @ModifyReturnValue(method = "createTitle", at = @At("RETURN"))
    private String licho$tytul(String t) { return t.startsWith("Minecraft* ") ? "Licho Client " + t.substring(11) : t.startsWith("Minecraft ") ? "Licho Client " + t.substring(10) : "Licho Client"; }
}
