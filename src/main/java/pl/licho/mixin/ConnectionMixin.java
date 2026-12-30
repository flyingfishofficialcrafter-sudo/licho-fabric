package pl.licho.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.powtorki.Nagrywanie;

/** Powtórki zapisują to, co i tak przychodzi z serwera. */
@Mixin(Connection.class)
abstract class ConnectionMixin {
    @Shadow private Channel channel;
    @Inject(method = "setupInboundProtocol", at = @At("HEAD"))
    private <T extends PacketListener> void licho$etap(ProtocolInfo<T> p, T s, CallbackInfo ci) { if (p.flow() == PacketFlow.CLIENTBOUND) Nagrywanie.protokol((Connection) (Object) this, channel, p); }
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
    private void licho$pakiet(ChannelHandlerContext c, Packet<?> p, CallbackInfo ci) { if (Nagrywanie.trwa()) Nagrywanie.lokalny((Connection) (Object) this, p); }
    @Inject(method = "disconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("HEAD"))
    private void licho$koniec(DisconnectionDetails d, CallbackInfo ci) { Nagrywanie.koniec((Connection) (Object) this); }
}
