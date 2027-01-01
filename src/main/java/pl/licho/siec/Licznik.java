package pl.licho.siec;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import pl.licho.Licho;

/**
 * Zgłasza stronie Licho, że ktoś teraz gra, żeby launcher mógł pokazać liczbę grających.
 * Numer jest losowy i powstaje od nowa przy każdym włączeniu gry. Nick idzie tylko wtedy, gdy gracz zgodził się na to w launcherze.
 */
public final class Licznik {
    private static final String ADRES = System.getProperty("licho.licznik", "https://licho-klient.pages.dev/teraz");
    private static final String NUMER = UUID.randomUUID().toString().replace("-", "");
    private static final long CO = Long.getLong("licho.licznikCo", 240_000);
    private static final Path ZGODA = FabricLoader.getInstance().getConfigDir().resolve("licho-licznik.json");
    private static long nastepny;
    private static volatile boolean zgloszony;
    private static HttpClient siec;
    private Licznik() { }

    public static void tick() {
        long t = System.currentTimeMillis(); if (t < nastepny) return; nastepny = t + CO;
        String nick = Minecraft.getInstance().getUser().getName(); Thread.ofVirtual().name("Licho licznik").start(() -> zglos(nick));
    }
    /** Bez pliku z launchera nic nie wychodzi. Plik czytany za każdym razem, więc zmiana w launcherze działa bez ponownego włączania gry. */
    private static void zglos(String nick) {
        try {
            if (!Files.exists(ZGODA)) return; JsonObject z = JsonParser.parseString(Files.readString(ZGODA)).getAsJsonObject();
            if (!z.get("licz").getAsBoolean()) { koniec(); return; }
            JsonObject o = new JsonObject(); o.addProperty("id", NUMER); o.addProperty("wersja", Licho.WERSJA);
            String k = z.get("klucz").getAsString(); if (!k.isEmpty()) { o.addProperty("nick", nick); o.addProperty("klucz", k); }
            zgloszony = true; wyslij(o);
        } catch (IOException | RuntimeException e) { Lobby.LOG.debug("Licznik grających", e); }
    }
    /** Gra się zamyka, więc strona od razu zapomina ten numer. */
    public static void koniec() {
        if (!zgloszony) return; zgloszony = false; JsonObject o = new JsonObject(); o.addProperty("id", NUMER); o.addProperty("koniec", true); wyslij(o);
    }
    private static synchronized void wyslij(JsonObject o) {
        if (!ADRES.startsWith("https://") && !ADRES.startsWith("http://127.0.0.1:")) return;
        if (siec == null) siec = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        siec.sendAsync(HttpRequest.newBuilder(URI.create(ADRES)).timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json").header("User-Agent", "licho-client").POST(HttpRequest.BodyPublishers.ofString(o.toString())).build(), HttpResponse.BodyHandlers.discarding()).exceptionally(e -> null);
    }
}
