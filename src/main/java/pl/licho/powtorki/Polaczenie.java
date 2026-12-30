package pl.licho.powtorki;

import io.netty.channel.ChannelFutureListener;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;

/** Połączenie donikąd: gra myśli, że jest na serwerze, a wszystko czyta z pliku. Niczego nie wysyła. */
final class Polaczenie extends Connection {
    ProtocolInfo<?> protokol;
    PacketListener sluchacz;
    Polaczenie() { super(PacketFlow.CLIENTBOUND); }
    @Override public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> p, T s) { protokol = p; sluchacz = s; }
    @Override public void setupOutboundProtocol(ProtocolInfo<?> p) { }
    @Override public void send(Packet<?> p) { }
    @Override public void send(Packet<?> p, ChannelFutureListener l) { }
    @Override public void send(Packet<?> p, ChannelFutureListener l, boolean b) { }
    @Override public void flushChannel() { }
    @Override public void tick() { }
    @Override public void disconnect(Component c) { Nagrywanie.LOG.info("Powtórka: gra chciała się rozłączyć: {}", c.getString()); }
    @Override public void disconnect(DisconnectionDetails d) { disconnect(d.reason()); }
    @Override public void handleDisconnection() { }
    @Override public boolean isConnected() { return true; }
    @Override public boolean isConnecting() { return false; }
    @Override public boolean isMemoryConnection() { return false; }
    @Override public boolean isEncrypted() { return false; }
    @Override public PacketListener getPacketListener() { return sluchacz; }
    @Override public SocketAddress getRemoteAddress() { return InetSocketAddress.createUnresolved("powtorka", 0); }
    @Override public String getLoggableAddress(boolean b) { return "powtorka"; }
    @Override public void setReadOnly() { }
    @Override public void setupCompression(int i, boolean b) { }
}
