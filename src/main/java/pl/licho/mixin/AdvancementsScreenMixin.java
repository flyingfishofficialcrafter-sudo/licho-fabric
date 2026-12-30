package pl.licho.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Okna;

/** Te ekrany rysują się same, z pominięciem zwykłego okna z przedmiotami. */
@Mixin({AdvancementsScreen.class, AbstractRecipeBookScreen.class})
abstract class AdvancementsScreenMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void licho$napisy(CallbackInfo ci) { Okna.otwarte((Screen) (Object) this); }
    @Inject(method = "render", at = @At("RETURN"))
    private void licho$koniec(CallbackInfo ci) { Okna.napisy = false; }
}
