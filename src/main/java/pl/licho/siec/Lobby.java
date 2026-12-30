package pl.licho.siec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.licho.ust.Moduly;

/**
 * Połączenie z lobby Licha. Wychodzi stąd skrót numeru konta (żeby inni widzieli ikonkę) i zaszyfrowane wiadomości party.
 * Nicki, adresy serwerów i rozmowy zna tylko party. Bez adresu lobby na stronie nic się nie łączy.
 */
public final class Lobby implements WebSocket.Listener {
    static final Logger LOG = LoggerFactory.getLogger("Licho");
    private static final Minecraft MC = Minecraft.getInstance();
    private static final String SKAD = "https://licho-klient.pages.dev/lobby.json";
    private static volatile String adres = System.getProperty("licho.lobby");
    private static volatile Lobby teraz;
    private static volatile boolean laczy;
    private static HttpClient siec;
    private static long nastepna, pytanie; private static int przerwa = 5; private static boolean pytany;
    private static UUID zgloszony;
    private static final Map<UUID, String> SKROTY = new HashMap<>();
    static final Set<String> NASI = ConcurrentHashMap.newKeySet();

    private final StringBuilder tekst = new StringBuilder(); private WebSocket w;
    private final ConcurrentLinkedQueue<Object> doWyslania = new ConcurrentLinkedQueue<>(); private boolean leci; private int bajty;
    private Lobby() { }

    /** Czy lobby w ogóle istnieje. Dopóki nie, przyciski party są schowane. */
    public static boolean jest() { return adres != null && !adres.isEmpty(); }
    public static boolean polaczone() { return teraz != null; }
    private static HttpClient siec() { if (siec == null) siec = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).executor(Runnable::run).build(); return siec; }

    public static void tick() {
        long t = System.currentTimeMillis();
        boolean chce = Moduly.NAZWY.wl && Moduly.NAZ_LICHO.v || Party.jest() || Party.chce();
        if (!pytany && chce) { pytany = true; if (adres == null) spytaj(); }
        if (!jest()) return;
        if (!chce) { if (teraz != null) teraz.zamknij(); return; }
        if (teraz == null) { if (!laczy && t >= nastepna) polacz(); return; }
        UUID ja = MC.getConnection() == null || !(Moduly.NAZWY.wl && Moduly.NAZ_LICHO.v) || pl.licho.powtorki.Powtorka.trwa() ? null : MC.getConnection().getLocalGameProfile().id();
        if (!java.util.Objects.equals(ja, zgloszony)) { zgloszony = ja; JsonObject o = o("jestem"); if (ja != null) o.addProperty("id", skrot(ja)); wyslij(o); pytanie = 0; if (ja == null) NASI.clear(); }
        if (ja != null && t >= pytanie) { pytanie = t + 20_000; zapytaj(); }
    }
    /** Adres lobby stoi na stronie, więc można je przenieść bez nowej wersji klienta. */
    private static void spytaj() {
        siec().sendAsync(HttpRequest.newBuilder(URI.create(SKAD)).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString()).thenAccept(o -> {
            if (o.statusCode() != 200) return; String a = JsonParser.parseString(o.body()).getAsJsonObject().get("adres").getAsString(); if (a.matches("wss?://[A-Za-z0-9.:-]+/licho")) adres = a;
        }).exceptionally(e -> null);
    }
    private static void polacz() {
        laczy = true; Lobby l = new Lobby(); String a = adres;
        siec().newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).buildAsync(URI.create(a), l).whenComplete((w, e) -> {
            laczy = false; if (e != null) { nastepna = System.currentTimeMillis() + przerwa * 1000L; przerwa = Math.min(300, przerwa * 2); MC.execute(() -> Party.bezLobby()); return; }
            przerwa = 5; MC.execute(() -> { l.w = w; zgloszony = null; teraz = l; Party.polaczono(); });
        });
    }
    private void zamknij() { if (teraz == this) { teraz = null; NASI.clear(); zgloszony = null; MC.execute(Party::rozlaczono); } if (w != null) w.abort(); }

    // ------------------------------------------------------------------ kto gra na Lichu
    static String skrot(UUID u) {
        return SKROTY.computeIfAbsent(u, x -> { try { byte[] b = MessageDigest.getInstance("SHA-256").digest(("licho:" + x).getBytes(StandardCharsets.US_ASCII)); StringBuilder s = new StringBuilder(32); for (int i = 0; i < 16; i++) s.append(String.format("%02x", b[i])); return s.toString(); } catch (GeneralSecurityException e) { throw new IllegalStateException(e); } });
    }
    /** Pyta tylko o pięć pierwszych znaków skrótu, więc lobby nie dowiaduje się, z kim dokładnie grasz. */
    private static void zapytaj() {
        if (SKROTY.size() > 2000) SKROTY.clear(); Set<String> s = new HashSet<>(); for (PlayerInfo i : MC.getConnection().getOnlinePlayers()) { if (s.size() >= 200) break; s.add(skrot(i.getProfile().id()).substring(0, 5)); }
        JsonArray a = new JsonArray(); s.forEach(a::add); JsonObject o = o("kto"); o.add("p", a); wyslij(o);
    }
    public static boolean nasz(UUID u) { return u != null && !NASI.isEmpty() && NASI.contains(skrot(u)); }

    // ------------------------------------------------------------------ wysyłanie i odbiór
    static JsonObject o(String t) { JsonObject o = new JsonObject(); o.addProperty("t", t); return o; }
    static void wyslij(JsonObject o) { Lobby l = teraz; if (l != null) l.dodaj(o.toString()); }
    static void wyslij(byte[] b) { Lobby l = teraz; if (l != null && l.doWyslania.size() < 12) l.dodaj(ByteBuffer.wrap(b)); }
    private void dodaj(Object o) { synchronized (doWyslania) { doWyslania.add(o); if (leci) return; leci = true; } dalej(); }
    private void dalej() {
        Object o; synchronized (doWyslania) { o = doWyslania.poll(); if (o == null) { leci = false; return; } }
        CompletableFuture<WebSocket> f = o instanceof String s ? w.sendText(s, true) : w.sendBinary((ByteBuffer) o, true); f.whenComplete((x, e) -> { if (e == null) dalej(); else zamknij(); });
    }
    @Override public CompletionStage<?> onText(WebSocket w, CharSequence d, boolean koniec) {
        tekst.append(d); if (tekst.length() > 60_000) { zamknij(); return null; }
        if (koniec) { String s = tekst.toString(); tekst.setLength(0); MC.execute(() -> { if (teraz == this || teraz == null) try { odbierz(JsonParser.parseString(s).getAsJsonObject()); } catch (RuntimeException e) { LOG.debug("Lobby przysłało coś dziwnego", e); } }); }
        w.request(1); return null;
    }
    @Override public CompletionStage<?> onBinary(WebSocket w, ByteBuffer d, boolean koniec) { if (koniec && bajty == 0) { byte[] b = new byte[d.remaining()]; d.get(b); Glos.odbierz(b); } bajty = koniec ? 0 : 1; w.request(1); return null; }
    @Override public CompletionStage<?> onClose(WebSocket w, int kod, String s) { nastepna = System.currentTimeMillis() + przerwa * 1000L; zamknij(); return null; }
    @Override public void onError(WebSocket w, Throwable e) { nastepna = System.currentTimeMillis() + przerwa * 1000L; zamknij(); }
    private static void odbierz(JsonObject o) {
        if (o.get("t").getAsString().equals("sa")) { Set<String> s = new HashSet<>(); for (JsonElement e : o.getAsJsonArray("p")) s.add(e.getAsString()); NASI.retainAll(s); NASI.addAll(s); } else Party.odbierz(o);
    }
}
