package pl.licho.powtorki;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.InflaterInputStream;
import java.util.zip.ZipException;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.minecraft.client.telemetry.WorldSessionTelemetryManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.BundleDelimiterPacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.configuration.ClientboundCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import pl.licho.Walka;
import pl.licho.Zegar;

/** Odtwarzanie nagrania. Gra dostaje z pliku to samo, co kiedyś z serwera, a czas idzie tak szybko, jak chcesz. */
public final class Powtorka {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int DOGON = 1500;
    private static Powtorka teraz;
    /** Rzeczy, które w powtórce tylko przeszkadzają: okna serwera, rozłączenia, ciasteczka i paczki do pobrania. */
    private static final Set<Class<?>> ZBEDNE = Set.of(ClientboundDisconnectPacket.class, ClientboundTransferPacket.class, ClientboundKeepAlivePacket.class, ClientboundPingPacket.class, ClientboundPongResponsePacket.class,
        ClientboundResourcePackPushPacket.class, ClientboundResourcePackPopPacket.class, ClientboundStoreCookiePacket.class, ClientboundCookieRequestPacket.class, ClientboundShowDialogPacket.class, ClientboundClearDialogPacket.class,
        ClientboundCodeOfConductPacket.class, ClientboundOpenScreenPacket.class, ClientboundOpenBookPacket.class, ClientboundOpenSignEditorPacket.class, ClientboundMountScreenOpenPacket.class, ClientboundAwardStatsPacket.class,
        ClientboundPlayerCombatKillPacket.class, ClientboundPlayerPositionPacket.class);
    private static final Set<Class<?>> GLOSNE = Set.of(ClientboundSoundPacket.class, ClientboundSoundEntityPacket.class, ClientboundLevelParticlesPacket.class, ClientboundLevelEventPacket.class, ClientboundExplodePacket.class);

    final Opis opis; final Tor tor; final Kamera kamera = new Kamera(this); final EkranPowtorki ekran; private final Screen wroc;
    private final CameraType kameraPrzed = MC.options.getCameraType(); private final boolean hudPrzed = MC.options.hideGui;
    private final long zegar = System.nanoTime();
    private DataInputStream we; private int nTyp = -1, nCzas; private byte[] nb;
    private Polaczenie pol; private long tick, ostatnio; private boolean cicho; private int bledy; private byte[] pojazd;
    double t, skok = -1; boolean stoi, pokazany, hud = true; float predkosc = 1; Film film;

    private Powtorka(Opis o, Tor t, Screen wroc) { opis = o; tor = t; this.wroc = wroc; ekran = new EkranPowtorki(this); }

    public static boolean filmuje() { return teraz != null && teraz.film != null; }
    public static double sekunda() { return teraz == null ? -1 : (teraz.widac() - teraz.opis.poczatek) / 1000; }
    public static boolean trwa() { return teraz != null; }
    public static boolean moj(Object p) { return teraz != null && p == MC.player; }
    static boolean zbedny(Packet<?> p) { return ZBEDNE.contains(p.getClass()) || p instanceof ClientboundCustomPayloadPacket c && !(c.payload() instanceof BrandPayload); }
    public static boolean bezHudu() { Powtorka p = teraz; return p != null && (p.kamera.tryb != Kamera.OCZY || !p.kamera.wlasny() || !p.hud); }
    public static boolean bezReki() { Powtorka p = teraz; return p != null && !p.kamera.wlasny(); }
    public static float fov(float f) { Powtorka p = teraz; return p == null || p.kamera.tryb == Kamera.OCZY ? f : p.kamera.fov; }
    public static Kamera kamera(float f) { Powtorka p = teraz; return p != null && p.kamera.ustaw(f) ? p.kamera : null; }
    /** Gra próbuje pokazać swoje okna (śmierć, wczytywanie świata). W powtórce zostaje nasz pasek. */
    public static Screen ekran(Screen s) { return teraz == null || s == teraz.ekran ? s : teraz.ekran; }

    /** Czyta plik raz od początku do końca: długość i cała droga własnej postaci. */
    static Tor przejrzyj(Opis o) throws IOException {
        Tor t = new Tor(); int ost = 0;
        try (DataInputStream s = otworz(o)) {
            while (true) {
                int typ = s.read(); if (typ < 0) break;
                int k = s.readInt(), d = s.readInt(); if (d < 0 || d > 1 << 26) break;
                if (typ == Nagrywanie.STAN || typ == Nagrywanie.OBROT) { byte[] b = s.readNBytes(d); if (typ == Nagrywanie.STAN) t.stan(k, b); else t.obrot(k, b); } else s.skipNBytes(d);
                ost = k;
            }
        } catch (EOFException | ZipException e) { Nagrywanie.LOG.info("Powtórka urwana w {} ms", ost); }
        o.dlugosc = ost; return t;
    }
    private static DataInputStream otworz(Opis o) throws IOException {
        DataInputStream s = new DataInputStream(new BufferedInputStream(new InflaterInputStream(new BufferedInputStream(new FileInputStream(o.plik), 1 << 16)), 1 << 16));
        if (!Arrays.equals(s.readNBytes(Nagrywanie.ZNAK.length), Nagrywanie.ZNAK)) { s.close(); throw new IOException("To nie jest powtórka Licha"); }
        return s;
    }
    static void start(Opis o, Tor t, Screen wroc) {
        teraz = new Powtorka(o, t, wroc); teraz.ostatnio = System.nanoTime();
        try { teraz.odNowa(); MC.setScreen(teraz.ekran); teraz.kamera.zmien(Kamera.OCZY); }
        catch (IOException | RuntimeException e) { Nagrywanie.LOG.error("Powtórka się nie otworzyła", e); koniec(); }
    }
    static void koniec() {
        Powtorka p = teraz; if (p == null) return;
        if (p.film != null) p.film.przerwij();
        p.zamknij(); teraz = null; Zegar.film = 0;
        MC.options.setCameraType(p.kameraPrzed); MC.options.hideGui = p.hudPrzed;
        MC.getSoundManager().stop(); p.opis.zapisz();
        MC.disconnect(p.wroc, false);
    }
    private void zamknij() { try { if (we != null) we.close(); } catch (IOException ignored) { } we = null; }

    private void odNowa() throws IOException {
        zamknij(); if (MC.level != null) MC.clearClientLevel(ekran);
        we = otworz(opis); tick = 0; t = 0; pojazd = null; nTyp = -1; pol = new Polaczenie();
        var c = new CommonListenerCookie(new LevelLoadTracker(), new GameProfile(opis.uuid == null ? UUID.randomUUID() : opis.uuid, opis.nick), new WorldSessionTelemetryManager(TelemetryEventSender.DISABLED, false, null, null),
            ClientRegistryLayer.createRegistryAccess().compositeAccess(), FeatureFlags.DEFAULT_FLAGS, null, null, wroc, Map.of(), null, Map.of(), ServerLinks.EMPTY, Map.of(), false);
        pol.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, new ClientConfigurationPacketListenerImpl(MC, pol, c));
        nastepny(); cicho = true;
        while (nTyp >= 0 && (MC.player == null || nCzas <= opis.poczatek)) { wykonaj(); nastepny(); }
        cicho = false; if (MC.player == null) throw new IOException("W nagraniu nie ma świata");
        t = Math.max(opis.poczatek, 0); tick = (long) (t / 50);
    }
    private void nastepny() {
        try { nTyp = we.read(); if (nTyp < 0) return; nCzas = we.readInt(); nb = we.readNBytes(we.readInt()); } catch (IOException e) { nTyp = -1; }
    }
    private void doCzasu(double ms) { while (nTyp >= 0 && nCzas <= ms) { wykonaj(); nastepny(); } }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void wykonaj() {
        try {
            LocalPlayer p = MC.player;
            switch (nTyp) {
                case Nagrywanie.PAKIET -> {
                    ByteBuf b = Unpooled.wrappedBuffer(nb); Packet<?> k = (Packet<?>) pol.protokol.codec().decode(b);
                    if (k instanceof BundleDelimiterPacket || zbedny(k) || cicho && GLOSNE.contains(k.getClass())) return;
                    ((Packet) k).handle(pol.sluchacz);
                }
                case Nagrywanie.RZECZ -> { if (p == null) return; RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(nb), p.registryAccess()); int s = b.readByte(); p.getInventory().setItem(s, ItemStack.OPTIONAL_STREAM_CODEC.decode(b)); }
                case Nagrywanie.CIOS -> { if (p == null || cicho) return; Entity e = MC.level.getEntity(ByteBuffer.wrap(nb).getInt()); if (e != null) Walka.cios(p, e); p.resetAttackStrengthTicker(); }
                case Nagrywanie.ZAMACH -> { if (p != null && !cicho) p.swing(nb[0] == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND); }
                case Nagrywanie.POJAZD -> pojazd = nb;
                default -> { }
            }
        } catch (RuntimeException | StackOverflowError e) { if (bledy++ < 5) Nagrywanie.LOG.warn("Powtórka: pominięty wpis w {} ms", nCzas, e); }
    }

    // ------------------------------------------------------------------ czas
    private static final class Wejscie extends ClientInput {
        void ustaw(int f) {
            keyPresses = new Input((f & 1) != 0, (f & 2) != 0, (f & 4) != 0, (f & 8) != 0, (f & 16) != 0, (f & 32) != 0, (f & 64) != 0);
            moveVector = new Vec2(((f & 4) != 0 ? 1 : 0) - ((f & 8) != 0 ? 1 : 0), ((f & 1) != 0 ? 1 : 0) - ((f & 2) != 0 ? 1 : 0)).normalized();
        }
    }
    /** Chwila, którą widać na ekranie: gra zawsze rysuje jeden tick wstecz, między dwoma ostatnimi. */
    double widac() { return t - 50; }
    float tempo() { return predkosc * (kamera.tryb == Kamera.SCIEZKA ? kamera.tempo(widac()) : 1); }

    /** Ile ticków minęło od poprzedniej klatki. Woła to zegar gry zamiast patrzeć na prawdziwy czas. */
    public static int krok() { return teraz.krokTeraz(); }
    public static float reszta() { double r = teraz.t / 50; return (float) (r - Math.floor(r)); }
    private int krokTeraz() {
        long n = System.nanoTime(); double dt = Math.min(100, (n - ostatnio) / 1e6); ostatnio = n;
        if (skok >= 0 && pokazany) { double s = skok; skok = -1; pokazany = false; skocz(s); ostatnio = System.nanoTime(); }
        if (film != null) dt = film.krok(); else { kamera.ruch(dt / 1000); dt = stoi || skok >= 0 ? 0 : dt * tempo(); }
        t = Math.min(t + dt, opis.dlugosc); if (t >= opis.dlugosc && film == null) stoi = true;
        Zegar.film = zegar + (long) (t * 1e6);
        LocalPlayer p = MC.player; if (p != null && tor.patrzy(widac())) { p.setYRot(tor.yaw); p.setXRot(tor.pitch); }
        return (int) Math.max(0, Math.min(10, (long) (t / 50) - tick));
    }
    void skocz(double cel) {
        cel = Math.max(opis.poczatek, Math.min(cel, opis.dlugosc)); MC.getSoundManager().stop();
        try { if (cel < t) odNowa(); } catch (IOException | RuntimeException e) { Nagrywanie.LOG.error("Nie da się przewinąć", e); koniec(); return; }
        double od = cel - DOGON; if (od > tick * 50) { cicho = true; doCzasu(od); cicho = false; tick = (long) (od / 50); }
        t = cel;
    }

    public static void przedTickiem() { if (teraz != null && MC.level != null) teraz.tyk(); }
    private void tyk() {
        tick++; doCzasu(tick * 50); LocalPlayer p = MC.player; if (p == null || !tor.w(tick * 50)) return;
        if (!(p.input instanceof Wejscie)) p.input = new Wejscie();
        ((Wejscie) p.input).ustaw(tor.wejscie); p.getAbilities().flying = (tor.stan & 4) != 0; p.setSprinting((tor.stan & 2) != 0);
        if (p.getInventory().getSelectedSlot() != tor.slot) p.getInventory().setSelectedSlot(tor.slot);
    }
    /** Zamiast liczyć fizykę, postać idzie dokładnie tam, gdzie była. */
    public static void rusz(LocalPlayer p) {
        Tor w = teraz.tor; if (!w.w(teraz.tick * 50)) return;
        Vec3 d = new Vec3(w.x - p.getX(), w.y - p.getY(), w.z - p.getZ()); p.noPhysics = true;
        if (d.lengthSqr() < 100) p.move(MoverType.SELF, d); else { p.setPos(w.x, w.y, w.z); p.setOldPosAndRot(); }
        p.noPhysics = false; p.setPos(w.x, w.y, w.z); p.setOnGround((w.stan & 1) != 0); p.setDeltaMovement(d.lengthSqr() < 100 ? d : Vec3.ZERO); p.calculateEntityAnimation(false);
    }
    public static void poTicku() {
        Powtorka x = teraz; if (x == null || MC.player == null || MC.level == null) return;
        LocalPlayer p = MC.player; p.setSprinting((x.tor.stan & 2) != 0);
        if (x.pojazd != null && p.isPassenger()) { ByteBuffer b = ByteBuffer.wrap(x.pojazd); Entity e = MC.level.getEntity(b.getInt()); if (e != null && e == p.getRootVehicle()) { e.setPos(b.getDouble(), b.getDouble(), b.getDouble()); e.setYRot(b.getFloat()); e.setXRot(b.getFloat()); e.setDeltaMovement(Vec3.ZERO); } }
    }
    /** Zwraca false, gdy klatka poszła do filmu i na ekranie jest już jej podgląd. */
    public static boolean naEkran() { if (teraz == null || teraz.film == null) return true; teraz.film.klatka(); return false; }
}
