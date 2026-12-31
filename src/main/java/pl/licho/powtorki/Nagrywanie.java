package pl.licho.powtorki;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.licho.ust.Moduly;

/**
 * Zapisuje na dysku to, co serwer i tak przysyła grze, oraz ruchy własnej postaci. Dane z sieci są tylko kopiowane,
 * a pakuje je i zapisuje osobny wątek, żeby gra tego nie czuła. Nic nie wychodzi z komputera.
 */
public final class Nagrywanie {
    static final Logger LOG = LoggerFactory.getLogger("Licho");
    static final int PAKIET = 0, STAN = 1, OBROT = 2, RZECZ = 3, CIOS = 4, ZAMACH = 5, POJAZD = 6;
    static final byte[] ZNAK = "LICHO-P1".getBytes(StandardCharsets.US_ASCII);
    static final int[] SLOTY = {0, 1, 2, 3, 4, 5, 6, 7, 8, 36, 37, 38, 39, 40};
    private static final long NAJWIEKSZE = 1_600_000_000L;
    private record Wpis(int typ, int t, byte[] b) { }
    private static volatile Nagrywanie teraz;

    private final Connection pol;
    private final long od = System.nanoTime();
    private final LinkedBlockingQueue<Wpis> kolejka = new LinkedBlockingQueue<>();
    private final Opis opis = new Opis();
    private volatile ProtocolInfo<?> protokol;
    private volatile boolean koniec;
    private final ItemStack[] rzeczy = new ItemStack[SLOTY.length];
    private byte[] stan = new byte[0];
    private float yaw = Float.NaN, pitch;
    private int kiedyObrot, zamach = 100;
    private boolean zdjecie, martwy;

    private Nagrywanie(Connection c) {
        pol = c; Arrays.fill(rzeczy, ItemStack.EMPTY);
        opis.data = System.currentTimeMillis();
        opis.plik = new File(Opis.folder(), LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".licho");
        Thread w = new Thread(this::pisz, "Licho powtorka"); w.setDaemon(false); w.setPriority(Thread.MIN_PRIORITY + 1); w.start();
    }

    public static boolean trwa() { return teraz != null; }
    static boolean pisze(File f) { Nagrywanie n = teraz; return n != null && n.opis.plik.equals(f); }
    private int czas() { return (int) ((System.nanoTime() - od) / 1_000_000); }
    private void wpis(int typ, byte[] b) { if (!koniec) kolejka.add(new Wpis(typ, czas(), b)); }

    /** Połączenie zmienia etap. Nagranie zaczyna się tam, gdzie serwer opisuje świat, bo bez tego nie da się go odtworzyć. */
    public static void protokol(Connection c, Channel k, ProtocolInfo<?> p) {
        Nagrywanie n = teraz;
        if (n == null || n.pol != c) {
            if (p.id() != ConnectionProtocol.CONFIGURATION || !Moduly.POWT.wl) return;
            if (n != null) n.koniec = true;
            n = new Nagrywanie(c);
            if (!c.isMemoryConnection()) { ChannelPipeline l = k.pipeline(); l.addAfter(l.get("decompress") != null ? "decompress" : "splitter", "licho_powtorka", new Podsluch(n)); }
            teraz = n;
        }
        n.protokol = p;
    }
    private static final class Podsluch extends ChannelInboundHandlerAdapter {
        private final Nagrywanie n;
        Podsluch(Nagrywanie n) { this.n = n; }
        @Override public void channelRead(ChannelHandlerContext c, Object o) throws Exception {
            if (o instanceof ByteBuf b && !n.koniec) { byte[] t = new byte[b.readableBytes()]; b.getBytes(b.readerIndex(), t); n.wpis(PAKIET, t); }
            super.channelRead(c, o);
        }
    }
    /** We własnym świecie nie ma bajtów z sieci, więc każdy pakiet trzeba zapisać samemu. */
    public static void lokalny(Connection c, Packet<?> p) {
        Nagrywanie n = teraz;
        if (n == null || n.pol != c || n.koniec || !c.isMemoryConnection()) return;
        if (p instanceof BundlePacket<?> b) { for (Packet<?> x : b.subPackets()) n.zapakuj(x); } else n.zapakuj(p);
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void zapakuj(Packet<?> p) {
        if (Powtorka.zbedny(p)) return;
        ByteBuf b = Unpooled.buffer();
        try { ((net.minecraft.network.codec.StreamCodec) protokol.codec()).encode(b, p); byte[] t = new byte[b.readableBytes()]; b.readBytes(t); wpis(PAKIET, t); }
        catch (RuntimeException e) { LOG.debug("Pakiet {} nie wejdzie do powtórki", p.type()); }
        finally { b.release(); }
    }
    public static void zatrzymaj() { Nagrywanie n=teraz; if(n!=null)koniec(n.pol); }
    public static void koniec(Connection c) { Nagrywanie n = teraz; if (n != null && n.pol == c) { n.koniec = true; teraz = null; } }

    /** Raz na tick: gdzie stoi postać, co trzyma i czym bije. Serwer nie odsyła tego grze z powrotem. */
    public static void tick(Minecraft mc) {
        Nagrywanie n = teraz; LocalPlayer p = mc.player;
        if (n == null || n.koniec || p == null || mc.getConnection() == null || mc.getConnection().getConnection() != n.pol) return;
        n.postac(mc, p);
    }
    private void postac(Minecraft mc, LocalPlayer p) {
        if (opis.uuid == null) {
            var g = mc.getConnection().getLocalGameProfile(); opis.uuid = g.id(); opis.nick = g.name(); opis.poczatek = czas();
            var s = mc.getCurrentServer(); opis.nazwa = s != null ? s.name : mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName() : "";
        }
        var we = p.input.keyPresses;
        ByteBuffer b = ByteBuffer.allocate(35);
        b.putDouble(p.getX()).putDouble(p.getY()).putDouble(p.getZ()).putFloat(p.getYRot()).putFloat(p.getXRot());
        b.put((byte) ((we.forward() ? 1 : 0) | (we.backward() ? 2 : 0) | (we.left() ? 4 : 0) | (we.right() ? 8 : 0) | (we.jump() ? 16 : 0) | (we.shift() ? 32 : 0) | (we.sprint() ? 64 : 0)));
        b.put((byte) ((p.onGround() ? 1 : 0) | (p.isSprinting() ? 2 : 0) | (p.getAbilities().flying ? 4 : 0)));
        b.put((byte) p.getInventory().getSelectedSlot());
        if (!Arrays.equals(b.array(), stan)) { stan = b.array(); wpis(STAN, stan); }
        for (int i = 0; i < SLOTY.length; i++) {
            ItemStack s = p.getInventory().getItem(SLOTY[i]);
            if (ItemStack.matches(s, rzeczy[i])) continue;
            rzeczy[i] = s.copy();
            RegistryFriendlyByteBuf o = new RegistryFriendlyByteBuf(Unpooled.buffer(), p.registryAccess());
            try { o.writeByte(SLOTY[i]); ItemStack.OPTIONAL_STREAM_CODEC.encode(o, s); byte[] t = new byte[o.readableBytes()]; o.readBytes(t); wpis(RZECZ, t); } catch (RuntimeException e) { LOG.debug("Przedmiot nie wejdzie do powtórki", e); } finally { o.release(); }
        }
        int z = p.swinging ? p.swingTime : 100;
        if (z < zamach || z == 0 && zamach == 0) wpis(ZAMACH, new byte[]{(byte) (p.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND ? 1 : 0)});
        zamach = z;
        Entity r = p.getRootVehicle();
        if (r != p && r.isLocalInstanceAuthoritative()) wpis(POJAZD, ByteBuffer.allocate(36).putInt(r.getId()).putDouble(r.getX()).putDouble(r.getY()).putDouble(r.getZ()).putFloat(r.getYRot()).putFloat(r.getXRot()).array());
        boolean m = p.isDeadOrDying(); if (m && !martwy) znacznik("smierc"); martwy = m;
        if (!zdjecie && mc.screen == null && czas() - opis.poczatek > 6000) { zdjecie = true; miniatura(mc); }
        if ((p.tickCount & 1023) == 0 && opis.plik.length() > NAJWIEKSZE) { LOG.info("Powtórka jest już bardzo duża, kończę zapis"); koniec(pol); }
    }
    private void miniatura(Minecraft mc) {
        File f = opis.obok(".png");
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), o -> net.minecraft.util.Util.ioPool().execute(() -> {
            try (o; var m = new com.mojang.blaze3d.platform.NativeImage(480, 270, false)) {
                int w = Math.min(o.getWidth(), o.getHeight() * 16 / 9), h = w * 9 / 16;
                o.resizeSubRectTo((o.getWidth() - w) / 2, (o.getHeight() - h) / 2, w, h, m); m.writeToFile(f);
            } catch (IOException e) { LOG.warn("Nie zapisał się obrazek powtórki", e); }
        }));
    }
    /** W każdej klatce: dokąd patrzysz. Dzięki temu kamera z oczu jest tak płynna jak w grze. */
    public static void klatka() {
        Nagrywanie n = teraz; LocalPlayer p = Minecraft.getInstance().player;
        if (n == null || p == null || n.opis.uuid == null || p.getYRot() == n.yaw && p.getXRot() == n.pitch) return;
        int t = n.czas(); if (t - n.kiedyObrot < 7) return;
        n.kiedyObrot = t; n.yaw = p.getYRot(); n.pitch = p.getXRot();
        n.wpis(OBROT, ByteBuffer.allocate(8).putFloat(n.yaw).putFloat(n.pitch).array());
    }
    public static void cios(Entity e) { Nagrywanie n = teraz; if (n != null) n.wpis(CIOS, ByteBuffer.allocate(4).putInt(e.getId()).array()); }
    public static boolean znacznik(String co) {
        Nagrywanie n = teraz; if (n == null || n.opis.uuid == null) return false;
        Opis.Znacznik z = new Opis.Znacznik(); z.t = n.czas(); z.co = co; synchronized (n.opis) { n.opis.znaczniki.add(z);
            if ("zabojstwo".equals(co) && pl.licho.ust.Studio.highlights){
                n.opis.zachowaj=true;
                Opis.Znacznik clip=new Opis.Znacznik();clip.t=Math.max(0,z.t-8000);clip.co="klip";
                n.opis.znaczniki.add(n.opis.znaczniki.size()-1,clip);
            }
        } return true;
    }

    private void pisz() {
        int ost = 0; long flush = System.nanoTime();
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(new FileOutputStream(opis.plik), new Deflater(3), 1 << 16, true), 1 << 16))) {
            o.write(ZNAK);
            while (true) {
                Wpis w = kolejka.poll(500, TimeUnit.MILLISECONDS);
                if (w != null) { o.writeByte(w.typ); o.writeInt(ost = Math.max(ost, w.t)); o.writeInt(w.b.length); o.write(w.b); } else if (koniec) break;
                if (System.nanoTime() - flush > 5_000_000_000L) { flush = System.nanoTime(); o.flush(); opis.dlugosc = ost; if (opis.uuid != null) opis.zapisz(); }
            }
        } catch (IOException e) { LOG.warn("Powtórka przestała się zapisywać", e); koniec = true; if (teraz == this) teraz = null; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        opis.dlugosc = ost;
        if (opis.uuid == null || ost - opis.poczatek < 3000) opis.usun(); else { opis.zapisz(); posprzataj(); }
    }
    /** Zostaje tyle ostatnich nagrań, ile gracz ustawił. Zachowane nie znikają nigdy. */
    private static void posprzataj() {
        List<Opis> l = Opis.wszystkie(); int n = 0;
        for (Opis o : l) if (!o.zachowaj && ++n > Moduly.POWT_ILE.v) { LOG.info("Usuwam najstarszą powtórkę {}", o.plik.getName()); o.usun(); }
    }
}
