package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Tlum;

@Mixin(NameTagFeatureRenderer.Storage.class)
abstract class NameTagStorageMixin implements pl.licho.efekt.MaNicki {
    @org.spongepowered.asm.mixin.Unique private final java.util.List<pl.licho.efekt.Nametagi.Wpis> licho$nicki = new java.util.ArrayList<>();
    @Override public java.util.List<pl.licho.efekt.Nametagi.Wpis> licho$nicki() { return licho$nicki; }
    @org.spongepowered.asm.mixin.injection.Inject(method = "clear", at = @At("HEAD"))
    private void licho$czysc(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { licho$nicki.clear(); }
    @org.spongepowered.asm.mixin.injection.Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void licho$dodaj(com.mojang.blaze3d.vertex.PoseStack p, net.minecraft.world.phys.Vec3 v, int y, Component t, boolean przez, int sw, double d, net.minecraft.client.renderer.state.CameraRenderState k, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var w = pl.licho.efekt.Nametagi.zglos(p, v, y, t, przez, sw, d, k);
        if (w != null) { licho$nicki.add(w); ci.cancel(); }
    }

    @WrapOperation(method = "add", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I"))
    private int licho$szer(Font f, FormattedText t, Operation<Integer> gra) { return t instanceof Component k ? Tlum.szer(f, k, () -> gra.call(f, t)) : gra.call(f, t); }
}
