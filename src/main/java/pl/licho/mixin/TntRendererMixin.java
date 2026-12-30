package pl.licho.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.ust.Moduly;

/** Sekundy do wybuchu nad zapalonym TNT, które gracz widzi. */
@Mixin(TntRenderer.class)
abstract class TntRendererMixin {
    @Unique private static final Component[] licho$NAPISY = new Component[202];
    /** Wynik sprawdzania widoczności zostaje na kilka taktów, żeby stos TNT nie liczył promieni co klatkę. */
    @Unique private static final int[] licho$KTO = new int[256], licho$KIEDY = new int[256];
    @Unique private static final boolean[] licho$WIDAC = new boolean[256];

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/PrimedTnt;Lnet/minecraft/client/renderer/entity/state/TntRenderState;F)V", at = @At("TAIL"))
    private void licho$sekundy(PrimedTnt e, TntRenderState s, float pt, CallbackInfo ci) {
        var p = Minecraft.getInstance().player;
        if (!Moduly.TNT.wl || p == null || e.distanceToSqr(p) > Moduly.TNT_ODL.v * Moduly.TNT_ODL.v) return;
        int i = e.getId() & 255;
        if (licho$KTO[i] != e.getId() || Math.abs(e.tickCount - licho$KIEDY[i]) > 3) { licho$KTO[i] = e.getId(); licho$KIEDY[i] = e.tickCount; licho$WIDAC[i] = p.hasLineOfSight(e); }
        if (!licho$WIDAC[i]) return;
        int f = Math.clamp(e.getFuse(), 0, 201);
        if (licho$NAPISY[f] == null) licho$NAPISY[f] = Component.literal(f / 20 + "," + f % 20 / 2 + " s").withColor(f <= 20 ? 0xFF4A34 : f <= 40 ? 0xFFA02E : 0xFFE36A);
        s.nameTag = licho$NAPISY[f]; s.nameTagAttachment = e.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, e.getYRot(pt));
    }
}
