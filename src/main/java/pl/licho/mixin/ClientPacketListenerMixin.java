package pl.licho.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.Walka;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @org.spongepowered.asm.mixin.Shadow private boolean clientLoaded;
    @Inject(method = "startWaitingForNewLevel", at = @At("HEAD"), cancellable = true)
    private void licho$powtorka(CallbackInfo ci) { if (pl.licho.powtorki.Powtorka.trwa()) { clientLoaded = true; ci.cancel(); } }
    /** Pęknięty totem widzi i słyszy każdy wokół; tu tylko go liczymy. */
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void licho$totem(ClientboundEntityEventPacket p, CallbackInfo ci) {
        var l = Minecraft.getInstance().level;
        if (p.getEventId() == 35 && l != null && p.getEntity(l) instanceof Entity e) Walka.totem(e);
    }

    /** Serwer przysyła godzinę co sekundę, więc po niej widać, że żyje. */
    @Inject(method = "handleSetTime", at = @At("TAIL"))
    private void licho$zyje(net.minecraft.network.protocol.game.ClientboundSetTimePacket p, CallbackInfo ci) { pl.licho.hud.Wyspa.zyje(); }

    @Inject(method = "handleSoundEvent", at = @At("TAIL"))
    private void licho$tarcza(net.minecraft.network.protocol.game.ClientboundSoundPacket p, CallbackInfo ci) {
        if (p.getSound().value() == net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value()) Walka.tarcza(p.getX(), p.getY(), p.getZ());
    }

    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void licho$obrazenia(ClientboundDamageEventPacket p, CallbackInfo ci) {
        var l = Minecraft.getInstance().level;
        Entity e = l == null ? null : l.getEntity(p.entityId());
        if (e != null) Walka.obrazenia(e, p.sourceCauseId() < 0 ? null : l.getEntity(p.sourceCauseId()));
    }
}
