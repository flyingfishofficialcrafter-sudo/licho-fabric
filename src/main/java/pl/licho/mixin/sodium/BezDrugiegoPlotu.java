package pl.licho.mixin.sodium;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Pusty: mówi tylko wtyczce, w której klasie ma wyciszyć znacznik klatki stawiany przez Sodium. */
@Mixin(value = Minecraft.class, priority = 1500)
abstract class BezDrugiegoPlotu { }
