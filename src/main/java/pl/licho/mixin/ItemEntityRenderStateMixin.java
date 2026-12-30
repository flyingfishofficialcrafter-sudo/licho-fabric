package pl.licho.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pl.licho.efekt.Lezy;

@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements Lezy {
    @Unique private boolean licho$l;
    @Override public boolean licho$lezy() { return licho$l; }
    @Override public void licho$ustaw(boolean b) { licho$l = b; }
}
