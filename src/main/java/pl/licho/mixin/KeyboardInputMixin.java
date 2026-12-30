package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Options;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.ust.Moduly;

/** To samo co przełączniki sprintu i skradania w ustawieniach gry. */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
    /** Po odrodzeniu gra tworzy nowe sterowanie, więc postać nie wraca skulona. */
    @Shadow @Final private Options options;
    @Unique private boolean licho$skrada, licho$bylShift;
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z", ordinal = 5))
    private boolean licho$skradanie(boolean v) {
        boolean stuk = false; // naciśnięcie krótsze niż jeden krok gry też się liczy
        while (options.keyShift.consumeClick()) stuk = true;
        if (!Moduly.SKRADANIE.wl) { licho$skrada = false; licho$bylShift = v; return v; }
        if ((v || stuk) && !licho$bylShift) licho$skrada = !licho$skrada;
        licho$bylShift = v;
        return licho$skrada;
    }
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z", ordinal = 6))
    private boolean licho$sprint(boolean v) { return v || Moduly.SPRINT.wl; }
}
