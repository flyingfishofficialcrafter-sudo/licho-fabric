package pl.licho.konto;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Oficjalne logowanie na stronie Microsoftu, w przeglądarce gracza. Licho nigdy nie widzi hasła.
 * Działa dopiero z numerem aplikacji zatwierdzonym przez Microsoft i Mojang.
 */
public final class Microsoft {
    /** Numer aplikacji Licho. Pusty: logowanie wyłączone. Nie wolno wpisać tu numeru innego programu. */
    static String NUMER = "4baadeb6-9459-448a-bb94-23bcbbc410ec";
    private static final String ZAKRES = "XboxLive.signin offline_access";
    public record Zalogowany(String nick, UUID uuid, String klucz, String odnow) { }
    /** Komunikat dla gracza. Nigdy nie zawiera kluczy ani odpowiedzi serwera. */
    public static final class Blad extends IOException { Blad(String s) { super(s); } }

    private final String numer, ms, xbox, xsts, mc;
    private final HttpClient siec = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    public volatile boolean przerwane;

    public Microsoft() { this(NUMER, "https://login.microsoftonline.com/consumers/oauth2/v2.0", "https://user.auth.xboxlive.com", "https://xsts.auth.xboxlive.com", "https://api.minecraftservices.com"); }
    Microsoft(String numer, String ms, String xbox, String xsts, String mc) { this.numer = numer; this.ms = ms; this.xbox = xbox; this.xsts = xsts; this.mc = mc; }
    public static boolean gotowe() { return !NUMER.isEmpty(); }

    /** Daje adres strony Microsoftu i czeka, aż gracz się tam zaloguje. Wywoływać poza głównym wątkiem. */
    public Zalogowany zaloguj(Consumer<String> strona) throws IOException {
        String kod, adres, sekret;
        try (Powrot p = new Powrot()) {
            adres = p.adres; sekret = p.sekret;
            strona.accept(ms + "/authorize?" + pola("client_id", numer, "response_type", "code", "response_mode", "query", "redirect_uri", adres, "scope", ZAKRES, "state", p.znak, "code_challenge", p.skrot(), "code_challenge_method", "S256", "prompt", "select_account"));
            long doKiedy = System.currentTimeMillis() + 600_000;
            while ((kod = p.sprawdz()) == null) {
                if (przerwane) throw new Blad("Logowanie przerwane.");
                if (System.currentTimeMillis() > doKiedy) throw new Blad("Strona Microsoftu czekała za długo. Zacznij jeszcze raz.");
                try { Thread.sleep(80); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new Blad("Logowanie przerwane."); }
            }
        }
        Odp o = formularz(ms + "/token", "client_id", numer, "grant_type", "authorization_code", "code", kod, "redirect_uri", adres, "code_verifier", sekret, "scope", ZAKRES);
        if (o.kod != 200) throw new Blad(o.kod >= 500 ? "Microsoft nie odpowiada. Spróbuj za chwilę." : "Microsoft nie przyjął logowania.");
        return dalej(o.j);
    }
    public Zalogowany odnow(String klucz) throws IOException {
        Odp o = formularz(ms + "/token", "client_id", numer, "grant_type", "refresh_token", "refresh_token", klucz, "scope", ZAKRES);
        if (o.kod != 200) throw new Blad("Logowanie wygasło. Dodaj konto jeszcze raz.");
        return dalej(o.j);
    }

    private Zalogowany dalej(JsonObject t) throws IOException {
        JsonObject a = new JsonObject(), b = new JsonObject();
        b.addProperty("AuthMethod", "RPS"); b.addProperty("SiteName", "user.auth.xboxlive.com"); b.addProperty("RpsTicket", "d=" + tekst(t, "access_token"));
        a.add("Properties", b); a.addProperty("RelyingParty", "http://auth.xboxlive.com"); a.addProperty("TokenType", "JWT");
        Odp x = json(xbox + "/user/authenticate", a);
        if (x.kod != 200) throw new Blad("Xbox nie przyjął logowania.");
        JsonObject c = new JsonObject(), d = new JsonObject(); JsonArray u = new JsonArray();
        u.add(tekst(x.j, "Token")); d.addProperty("SandboxId", "RETAIL"); d.add("UserTokens", u);
        c.add("Properties", d); c.addProperty("RelyingParty", "rp://api.minecraftservices.com/"); c.addProperty("TokenType", "JWT");
        Odp s = json(xsts + "/xsts/authorize", c);
        if (s.kod != 200) throw new Blad(switch (s.j.has("XErr") ? s.j.get("XErr").getAsString() : "") {
            case "2148916233" -> "To konto nie ma profilu Xbox. Załóż go na xbox.com.";
            case "2148916235" -> "Xbox nie działa w kraju tego konta.";
            case "2148916236", "2148916237" -> "To konto musi najpierw potwierdzić wiek na xbox.com.";
            case "2148916238" -> "Konto dziecka musi najpierw dodać rodzic do rodziny Microsoft.";
            default -> "Xbox nie przyjął logowania.";
        });
        String uhs = s.j.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();
        JsonObject l = new JsonObject(); l.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + tekst(s.j, "Token"));
        Odp m = json(mc + "/authentication/login_with_xbox", l);
        if (m.kod == 403) throw new Blad("Mojang nie zatwierdził jeszcze Licha do logowania.");
        if (m.kod != 200) throw new Blad("Minecraft nie przyjął logowania.");
        String klucz = tekst(m.j, "access_token");
        Odp p = wyslij(HttpRequest.newBuilder(URI.create(mc + "/minecraft/profile")).header("Authorization", "Bearer " + klucz).GET());
        if (p.kod == 404) throw new Blad("Na tym koncie nie ma kupionego Minecrafta.");
        if (p.kod != 200) throw new Blad("Nie udało się pobrać nicku.");
        String id = tekst(p.j, "id");
        if (!id.matches("[0-9a-fA-F]{32}")) throw new Blad("Nie udało się pobrać nicku.");
        return new Zalogowany(tekst(p.j, "name"), UUID.fromString(id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5")), klucz, t.has("refresh_token") ? tekst(t, "refresh_token") : "");
    }

    private record Odp(int kod, JsonObject j) { }
    private static String tekst(JsonObject j, String k) throws IOException { if (!j.has(k)) throw new Blad("Serwer logowania odpowiedział inaczej niż zwykle."); return j.get(k).getAsString(); }
    private static String pola(String... p) { StringBuilder b = new StringBuilder(); for (int i = 0; i < p.length; i += 2) b.append(i > 0 ? "&" : "").append(p[i]).append('=').append(URLEncoder.encode(p[i + 1], StandardCharsets.UTF_8)); return b.toString(); }
    private Odp formularz(String u, String... p) throws IOException { return wyslij(HttpRequest.newBuilder(URI.create(u)).header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(pola(p)))); }
    private Odp json(String u, JsonObject o) throws IOException { return wyslij(HttpRequest.newBuilder(URI.create(u)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(o.toString()))); }
    private Odp wyslij(HttpRequest.Builder b) throws IOException {
        try {
            HttpResponse<String> r = siec.send(b.timeout(Duration.ofSeconds(20)).header("Accept", "application/json").build(), HttpResponse.BodyHandlers.ofString());
            JsonObject j;
            try { j = JsonParser.parseString(r.body()).getAsJsonObject(); } catch (RuntimeException e) { j = new JsonObject(); }
            return new Odp(r.statusCode(), j);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new Blad("Logowanie przerwane."); }
        catch (Blad e) { throw e; }
        catch (IOException e) { throw new Blad("Brak połączenia z internetem."); }
    }
}
