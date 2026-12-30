package pl.licho.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pl.licho.Gra;

@Mixin(LivingEntityRenderState.class)
abstract class LivingEntityRenderStateMixin implements Gra.Bol {
    @Unique private float licho$ile;
    @Override public float licho$bol() { return licho$ile; }
    @Override public void licho$bol(float v) { licho$ile = v; }
}
