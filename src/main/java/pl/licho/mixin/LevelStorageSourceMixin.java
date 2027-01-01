package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.arena.Arena;

/** Świat areny otwiera się tylko z ekranu Licha, więc nie ma go na liście światów. Pliki zostają na miejscu. */
@Mixin(LevelStorageSource.class)
abstract class LevelStorageSourceMixin {
    @ModifyReturnValue(method = "findLevelCandidates", at = @At("RETURN"))
    private LevelStorageSource.LevelCandidates licho$bezAreny(LevelStorageSource.LevelCandidates l) {
        var bez = l.levels().stream().filter(s -> !Arena.folder(s.directoryName())).toList();
        return bez.size() == l.levels().size() ? l : new LevelStorageSource.LevelCandidates(bez);
    }
}
