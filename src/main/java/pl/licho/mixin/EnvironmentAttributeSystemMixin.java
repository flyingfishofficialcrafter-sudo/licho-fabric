package pl.licho.mixin;

import java.util.function.LongSupplier;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.licho.ust.Moduly;

/** Stała pora dnia tylko w tym, co widać na ekranie. Zegar gry i serwer zostają bez zmian. */
@Mixin(EnvironmentAttributeSystem.class)
abstract class EnvironmentAttributeSystemMixin {
    @ModifyVariable(method = "addDefaultLayers", at = @At("STORE"))
    private static LongSupplier licho$pora(LongSupplier s, EnvironmentAttributeSystem.Builder b, Level l) {
        if (!l.isClientSide()) return s;
        return () -> Moduly.NIEBO.wl && Moduly.NIEBO_CZAS_WL.v ? s.getAsLong() / 24000 * 24000 + (long) ((Moduly.NIEBO_CZAS.v + 18) % 24 * 1000) : s.getAsLong();
    }
}
