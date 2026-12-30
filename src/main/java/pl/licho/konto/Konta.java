package pl.licho.konto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserFlag;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Util;
import pl.licho.mixin.MinecraftAccessor;
import pl.licho.mixin.UserAccessor;

/** Lista kont i przełączanie bez wychodzenia z gry. Sam nick jest dostępny dopiero, gdy gracz jest zalogowany kupionym kontem. */
public final class Konta {
    public enum Rodzaj { LAUNCHER, PREMIUM, NICK }
    public static final class Konto {
        public final Rodzaj rodzaj; public final String nick; public final UUID uuid;
        String klucz = "", odnow = "";
        Konto(Rodzaj r, String n, UUID u) { rodzaj = r; nick = n; uuid = u; }
    }
    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("licho-konta.json"), ZNAK = PLIK.resolveSibling("licho-wlasciciel.json");
    private static final List<Konto> LISTA = new ArrayList<>();
    private static Konto pierwsze, obecne;
    /** Prawa konta z launchera. Zakaz gry w sieci i blokada rodzicielska obowiązują też na samym nicku. */
    private static UserProperties prawa;
    /** Konto zalogowane już w grze, które odblokowało nicki. */
    private static Konto odblokowalo;
    private static CompletableFuture<UserProperties> prawaPierwszego;
    private static CompletableFuture<com.mojang.authlib.yggdrasil.ProfileResult> profilPierwszego;
    private static UserApiService uslugiPierwszego;
    private static Optional<String> xuid = Optional.empty(), program = Optional.empty();
    private Konta() { }

    public static List<Konto> lista() { zacznij(); return LISTA; }
    public static Konto obecne() { zacznij(); return obecne; }

    /** Launcher Licho uruchomił grę na samym nicku. Wcześniej sprawdził, czy gracz jest zalogowany kupionym kontem. */
    private static boolean nickZLaunchera() { return pierwsze != null && pierwsze.rodzaj == Rodzaj.NICK; }
    /** Gra nie ma klucza do konta, więc serwer nie potwierdzi go u Mojang. */
    public static boolean bezKlucza() { zacznij(); return obecne.rodzaj == Rodzaj.NICK; }
    /** Nick kupionego konta, które odblokowało granie na samym nicku, albo null. */
    public static String kupionyNick() {
        zacznij();
        if (pierwsze.rodzaj == Rodzaj.LAUNCHER) return pierwsze.nick;
        JsonObject w = czytajZnak(); return w == null ? null : w.get("nick").getAsString();
    }
    public static boolean samNick() { zacznij(); return obecne.rodzaj == Rodzaj.NICK; }

    /** Przy starcie gry: zostawia launcherowi znak, że konto jest kupione, albo czyta go, gdy gra ruszyła na nicku. */
    public static void start() {
        zacznij(); Minecraft mc = Minecraft.getInstance();
        if (!nickZLaunchera()) { prawaPierwszego.whenComplete((p, e) -> mc.execute(() -> { if (kupione() && obecne == pierwsze && !Microsoft.gotowe()) zapiszZnak(); })); return; }
        JsonObject w = czytajZnak(); if (w == null || Microsoft.gotowe() && !zLogowania(w)) return;
        EnumSet<UserFlag> f = EnumSet.noneOf(UserFlag.class);
        if (w.get("serwery").getAsBoolean()) f.add(UserFlag.SERVERS_ALLOWED);
        if (w.get("czat").getAsBoolean()) f.add(UserFlag.CHAT_ALLOWED);
        if (w.has("filtr") && w.get("filtr").getAsBoolean()) f.add(UserFlag.PROFANITY_FILTER_ENABLED);
        prawa = new UserProperties(f, java.util.Map.of());
        MinecraftAccessor a = (MinecraftAccessor) mc; uslugiPierwszego = UserApiService.OFFLINE; prawaPierwszego = CompletableFuture.completedFuture(prawaNicku());
        a.licho$uslugi(uslugiPierwszego); a.licho$prawa(prawaPierwszego); a.licho$klucze(ProfileKeyPairManager.EMPTY_KEY_MANAGER);
    }
    /** Znak mówi tylko, czyje to konto i na co pozwala. Nie ma w nim klucza do konta. */
    private static void zapiszZnak() {
        JsonObject w = new JsonObject(); w.addProperty("nick", pierwsze.nick); w.addProperty("uuid", pierwsze.uuid.toString());
        w.addProperty("serwery", prawa.flag(UserFlag.SERVERS_ALLOWED) && !prawa.bannedScopes().containsKey("MULTIPLAYER")); w.addProperty("czat", prawa.flag(UserFlag.CHAT_ALLOWED)); w.addProperty("filtr", prawa.flag(UserFlag.PROFANITY_FILTER_ENABLED));
        if (w.equals(czytajZnak())) return;
        String s = Skrytka.zamknij(w.toString()); if (s.isEmpty()) return;
        JsonObject o = new JsonObject(); o.addProperty("znak", s);
        try { Path t = ZNAK.resolveSibling("licho-wlasciciel.json.tmp"); Files.writeString(t, o.toString()); Files.move(t, ZNAK, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się zapisać znaku dla launchera"); }
    }
    /** Znak z launchera po prawdziwym logowaniu. Bez internetu launcher uznaje je przez 7 dni, a jeden dzień zostaje na długie granie. */
    static boolean zLogowania(JsonObject w) {
        if (!w.has("logowanie") || !w.get("logowanie").getAsBoolean() || !w.has("kiedy")) return false;
        long s = System.currentTimeMillis() / 1000 - w.get("kiedy").getAsLong(); return s > -86400 && s < 8 * 86400;
    }
    private static JsonObject czytajZnak() {
        try {
            JsonObject w = Files.exists(ZNAK) ? JsonParser.parseString(Skrytka.otworz(JsonParser.parseString(Files.readString(ZNAK)).getAsJsonObject().get("znak").getAsString())).getAsJsonObject() : null;
            return w != null && w.has("nick") && w.has("uuid") && w.has("serwery") && w.has("czat") ? w : null;
        } catch (IOException | RuntimeException e) { return null; }
    }

    private static void zacznij() {
        if (pierwsze != null) return;
        Minecraft mc = Minecraft.getInstance(); User u = mc.getUser(); MinecraftAccessor a = (MinecraftAccessor) mc;
        pierwsze = obecne = new Konto(System.getProperty("licho.launcher") != null && u.getAccessToken().equals("0") ? Rodzaj.NICK : Rodzaj.LAUNCHER, u.getName(), u.getProfileId());
        pierwsze.klucz = u.getAccessToken(); xuid = u.getXuid(); program = u.getClientId();
        uslugiPierwszego = a.licho$uslugi(); prawaPierwszego = a.licho$prawa(); profilPierwszego = a.licho$profil();
        LISTA.add(pierwsze);
        try {
            if (Files.exists(PLIK)) for (JsonElement e : JsonParser.parseString(Files.readString(PLIK)).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject(); String n = o.get("nick").getAsString();
                if (o.has("uuid")) { Konto k = new Konto(Rodzaj.PREMIUM, n, UUID.fromString(o.get("uuid").getAsString())); k.odnow = Skrytka.otworz(o.get("odnow").getAsString()); if (!k.odnow.isEmpty()) LISTA.add(k); }
                else if (zlyNick(n) == null && !(pierwsze.rodzaj == Rodzaj.NICK && pierwsze.nick.equals(n))) LISTA.add(nick(n));
            }
        } catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się odczytać listy kont"); }
    }
    private static Konto nick(String n) { return new Konto(Rodzaj.NICK, n, UUIDUtil.createOfflinePlayerUUID(n)); }

    static String zamkniete() { return Microsoft.gotowe() ? "Najpierw zaloguj się kontem, na którym masz kupionego Minecrafta." : "Najpierw uruchom Licho z kupionego konta Minecraft."; }

    /** Czy gracz jest zalogowany kupionym kontem. Pyta o to Mojang, tak jak zwykła gra przy starcie. */
    public static boolean kupione() {
        zacznij();
        if (prawa == null && prawaPierwszego.isDone()) { UserProperties p = prawaPierwszego.getNow(null); if (p != null && p != UserApiService.OFFLINE_PROPERTIES && uslugiPierwszego != UserApiService.OFFLINE) prawa = p; }
        return prawa != null;
    }
    public static boolean sprawdza() { zacznij(); return !prawaPierwszego.isDone(); }

    /** null, gdy nick jest dobry; inaczej co poprawić. */
    public static String zlyNick(String n) {
        if (n.length() < 3) return "Nick musi mieć co najmniej 3 znaki.";
        if (n.length() > 16) return "Nick może mieć najwyżej 16 znaków.";
        return n.matches("[A-Za-z0-9_]+") ? null : "W nicku mogą być tylko litery bez ogonków, cyfry i _.";
    }
    /** Dopisuje nick i od razu go włącza. Zwraca null albo powód, dla którego się nie udało. */
    public static String dodajNick(String n) {
        zacznij();
        String z = zlyNick(n);
        if (z != null) return z;
        if (!kupione()) return sprawdza() ? "Jeszcze sprawdzam Twoje konto. Spróbuj za chwilę." : zamkniete();
        Konto k = null;
        for (Konto x : LISTA) if (x.rodzaj == Rodzaj.NICK && x.nick.equals(n)) k = x;
        if (k == null) { k = nick(n); LISTA.add(k); zapisz(); }
        return wlacz(k);
    }
    static Konto dodajPremium(Microsoft.Zalogowany z) {
        LISTA.removeIf(x -> x.rodzaj == Rodzaj.PREMIUM && x.uuid.equals(z.uuid()));
        Konto k = new Konto(Rodzaj.PREMIUM, z.nick(), z.uuid()); k.klucz = z.klucz(); k.odnow = z.odnow();
        LISTA.add(k); zapisz();
        return k;
    }
    public static void usun(Konto k) {
        if (k == pierwsze) return;
        if (k == obecne) wlacz(pierwsze);
        LISTA.remove(k); zapisz();
        if (k == odblokowalo) { odblokowalo = null; prawa = null; if (obecne.rodzaj == Rodzaj.NICK && obecne != pierwsze) wlacz(pierwsze); }
    }
    private static void zapisz() {
        JsonArray a = new JsonArray();
        for (Konto k : LISTA) {
            if (k == pierwsze) continue;
            JsonObject o = new JsonObject(); o.addProperty("nick", k.nick);
            if (k.rodzaj == Rodzaj.PREMIUM) { String s = Skrytka.zamknij(k.odnow); if (s.isEmpty()) continue; o.addProperty("uuid", k.uuid.toString()); o.addProperty("odnow", s); }
            a.add(o);
        }
        try { Path t = PLIK.resolveSibling("licho-konta.json.tmp"); Files.writeString(t, a.toString()); Files.move(t, PLIK, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się zapisać listy kont"); }
    }

    /** Przełącza konto. Tylko na ekranie startowym, bo w świecie gra trzyma już stare dane. */
    public static String wlacz(Konto k) {
        zacznij();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null || mc.getConnection() != null) return "Konto zmienisz na ekranie startowym.";
        if (k.rodzaj == Rodzaj.NICK && !kupione()) return zamkniete();
        if (k == obecne) return null;
        MinecraftAccessor a = (MinecraftAccessor) mc; UserAccessor u = (UserAccessor) mc.getUser();
        u.licho$nick(k.nick); u.licho$uuid(k.uuid); u.licho$klucz(k.rodzaj == Rodzaj.NICK ? "0" : k.klucz);
        u.licho$xuid(k == pierwsze ? xuid : Optional.empty()); u.licho$program(k == pierwsze ? program : Optional.empty());
        UserApiService s;
        if (k == pierwsze) { s = uslugiPierwszego; a.licho$prawa(prawaPierwszego); a.licho$profil(profilPierwszego); }
        else if (k.rodzaj == Rodzaj.NICK) { s = UserApiService.OFFLINE; a.licho$prawa(CompletableFuture.completedFuture(prawaNicku())); a.licho$profil(CompletableFuture.completedFuture(null)); }
        else {
            s = new YggdrasilAuthenticationService(a.licho$proxy()).createUserApiService(k.klucz);
            UserApiService t = s;
            CompletableFuture<UserProperties> pr = CompletableFuture.supplyAsync(() -> { try { return t.fetchProperties(); } catch (AuthenticationException e) { return UserApiService.OFFLINE_PROPERTIES; } }, Util.nonCriticalIoPool());
            a.licho$prawa(pr); pr.thenAccept(p -> mc.execute(() -> odblokuj(k, p)));
            a.licho$profil(CompletableFuture.supplyAsync(() -> mc.services().sessionService().fetchProfile(k.uuid, true), Util.nonCriticalIoPool()));
        }
        a.licho$uslugi(s);
        a.licho$znajomi(new PlayerSocialManager(mc, s));
        a.licho$klucze(k.rodzaj == Rodzaj.NICK ? ProfileKeyPairManager.EMPTY_KEY_MANAGER : ProfileKeyPairManager.create(s, mc.getUser(), mc.gameDirectory.toPath()));
        a.licho$zgloszenia(ReportingContext.create(ReportEnvironment.local(), s));
        mc.getTelemetryManager().close();
        a.licho$telemetria(new ClientTelemetryManager(mc, s, mc.getUser()));
        pl.licho.mixin.RealmsClientAccessor.licho$klient(null); pl.licho.mixin.RealmsAvailabilityAccessor.licho$dostepne(null);
        obecne = k;
        return null;
    }
    /** Logowanie w samej grze też potwierdza kupione konto, więc otwiera nicki. */
    private static void odblokuj(Konto k, UserProperties p) { if (!kupione() && p != UserApiService.OFFLINE_PROPERTIES && LISTA.contains(k)) { prawa = p; odblokowalo = k; } }
    private static UserProperties prawaNicku() {
        EnumSet<UserFlag> f = EnumSet.noneOf(UserFlag.class);
        for (UserFlag x : new UserFlag[]{UserFlag.SERVERS_ALLOWED, UserFlag.CHAT_ALLOWED, UserFlag.PROFANITY_FILTER_ENABLED}) if (prawa.flag(x)) f.add(x);
        return new UserProperties(f, prawa.bannedScopes());
    }

    // ------------------------------------------------------------------ logowanie Microsoft
    /** Strona Microsoftu, na której gracz właśnie się loguje. */
    public static volatile String strona;
    public static volatile String stan = "";
    private static volatile Microsoft trwa;
    public static boolean loguje() { return trwa != null; }
    public static void przerwij() { Microsoft m = trwa; if (m != null) m.przerwane = true; trwa = null; strona = null; }
    /** Nowe konto. Otwiera stronę Microsoftu w przeglądarce, a po zalogowaniu gra sama rusza dalej. */
    public static void zaloguj(Microsoft m) {
        if (trwa != null) return;
        trwa = m; stan = "Otwieram stronę Microsoftu…";
        watek(m, () -> m.zaloguj(u -> Minecraft.getInstance().execute(() -> { if (trwa == m) { strona = u; stan = "Zaloguj się na stronie Microsoftu, która się otworzyła."; otworz(); } })), null);
    }
    public static void otworz() {
        String s = strona; if (s == null) return;
        URI u = URI.create(s); if ("https".equals(u.getScheme()) && "login.microsoftonline.com".equals(u.getHost())) Util.getPlatform().openUri(u);
    }
    /** Zapisane konto premium: klucz do gry żyje krótko, więc przed użyciem trzeba go odnowić. */
    public static void odnow(Microsoft m, Konto k) {
        if (trwa != null) return;
        trwa = m; stan = "Loguję " + k.nick + "…";
        watek(m, () -> m.odnow(k.odnow), k);
    }
    private interface Praca { Microsoft.Zalogowany rob() throws IOException; }
    private static void watek(Microsoft m, Praca p, Konto stare) {
        Thread.ofVirtual().name("licho-konto").start(() -> {
            Microsoft.Zalogowany z = null; String blad = null;
            try { z = p.rob(); } catch (Microsoft.Blad e) { blad = e.getMessage(); } catch (IOException | RuntimeException e) { blad = "Logowanie się nie udało. Spróbuj jeszcze raz."; }
            Microsoft.Zalogowany w = z; String b = blad;
            Minecraft.getInstance().execute(() -> {
                if (trwa != m) return;
                trwa = null; strona = null;
                if (w == null) { stan = b; return; }
                Konto k = dodajPremium(w); String s = wlacz(k);
                stan = s == null ? "Grasz jako " + k.nick : s;
            });
        });
    }
}
