package pl.licho.ust;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.fabricmc.loader.api.FabricLoader;

/** Nazwane zestawy wszystkich ustawień. Serwer może mieć swój profil, a kod pozwala dać profil koledze. */
public final class Profile {
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("licho-profile");
    private static final String ZNAK = "licho1:";
    /** Adres serwera i profil, który ma się na nim włączyć. */
    public static final Map<String, String> SERWERY = new TreeMap<>();
    public static String obecny = "";
    private static List<String> lista;
    private Profile() { }

    /** To, co jest tylko Twoje: ostatni serwer, przypisania serwerów i kopie do cofania nie trafiają do profilu ani do kodu. */
    private static JsonObject czysty() {
        JsonObject o = Konfig.doJson();
        for (String k : new String[]{"ostatniNazwa", "ostatniIp", "serwery", "profil", "ulubione", "ostatnie", "zLaunchera", "tempoGry", "tempoLaunchera", "studioNr", "nowosci", "grafikaPrzed", "grafikaStart", "pvpPrzed", "tuneAktywny"}) o.remove(k);
        return o;
    }
    public static String nazwa(String s) {
        StringBuilder b = new StringBuilder();
        for (char z : s.trim().toCharArray()) if (b.length() < 24 && (Character.isLetterOrDigit(z) || z == ' ' || z == '-' || z == '_')) b.append(z);
        return b.toString().trim();
    }
    private static Path plik(String n) {
        if (n.isEmpty() || !n.equals(nazwa(n)) || n.matches("(?i)CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]"))
            throw new IllegalArgumentException("Niedozwolona nazwa profilu");
        return FOLDER.resolve(n + ".json");
    }
    private static boolean zajeta(String n) { return lista().stream().anyMatch(n::equalsIgnoreCase); }
    private static String wolna(String baza) {
        String n = baza;
        for (int i = 2; zajeta(n); i++) {
            String koniec = " " + i;
            n = baza.substring(0, Math.min(baza.length(), 24 - koniec.length())).stripTrailing() + koniec;
        }
        return n;
    }
    public static boolean utworz(String n) {
        odswiez();
        return zapisz(nazwa(n), czysty(), false);
    }
    public static void odswiez() { lista = null; }
    public static List<String> lista() {
        if (lista != null) return lista;
        List<String> o = new ArrayList<>();
        if (Files.isDirectory(FOLDER)) try (var s = Files.list(FOLDER)) {
            s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).filter(n -> n.equals(nazwa(n))).sorted(String.CASE_INSENSITIVE_ORDER).forEach(o::add);
        } catch (IOException ignored) { }
        return lista = o;
    }
    public static boolean zapisz(String n) { return zapisz(n, czysty(), true); }
    private static boolean zapisz(String n, JsonObject o, boolean nadpisz) {
        n = nazwa(n);
        if (n.isEmpty() || !nadpisz && zajeta(n)) return false;
        try { Files.createDirectories(FOLDER); Konfig.podmien(plik(n), o.toString(), nadpisz); } catch (IOException | IllegalArgumentException e) { return false; }
        obecny = n; odswiez(); Konfig.zmieniono();
        return true;
    }
    public static boolean wczytaj(String n) {
        JsonObject kopia = czysty(), cofanie = GotowePvp.przed;
        try { naloz(JsonParser.parseString(Files.readString(plik(n))).getAsJsonObject()); } catch (IOException | RuntimeException e) { Konfig.zJson(kopia); GotowePvp.przed = cofanie; return false; }
        obecny = n; Konfig.zmieniono();
        return true;
    }
    private static void naloz(JsonObject o) { if (!(o.get("funkcje") instanceof JsonObject)) throw new IllegalArgumentException("To nie jest profil"); GotowePvp.przed = null; Konfig.zJson(o); }
    public static boolean usun(String n) {
        try { Files.deleteIfExists(plik(n)); } catch (IOException | IllegalArgumentException e) { return false; }
        SERWERY.values().removeIf(n::equals);
        if (obecny.equals(n)) obecny = "";
        odswiez(); Konfig.zmieniono(); return true;
    }
    public static String kod(String n) {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            JsonObject o = JsonParser.parseString(Files.readString(plik(n))).getAsJsonObject(); JsonObject s = start(o); if (s != null && obrazek(s)) s.remove("tapeta");
            try (var d = new DeflaterOutputStream(b, new Deflater(9))) { d.write(o.toString().getBytes(StandardCharsets.UTF_8)); }
            return ZNAK + Base64.getUrlEncoder().withoutPadding().encodeToString(b.toByteArray());
        } catch (IOException | RuntimeException e) { return ""; }
    }
    private static JsonObject start(JsonObject o) { return o.get("funkcje") instanceof JsonObject f && f.get("start") instanceof JsonObject s ? s : null; }
    /** Własny obrazek jest tylko na komputerze tego, kto go dodał, więc nie idzie w kodzie w żadną stronę. */
    private static boolean obrazek(JsonObject s) { return !(s.get("tapeta") instanceof com.google.gson.JsonPrimitive p) || p.getAsString().startsWith(pl.licho.start.Tapety.WLASNA); }
    /** Z kodu robi nowy profil i od razu go włącza. Zły kod niczego nie zmienia. */
    public static boolean zKodu(String k, String n) {
        k = k.trim();
        if (!k.startsWith(ZNAK) || k.length() > 200_000) return false;
        JsonObject kopia = czysty(), cofanie = GotowePvp.przed, o;
        try (var d = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(k.substring(ZNAK.length()))))) {
            byte[] b = d.readNBytes(2_000_001);
            if (b.length > 2_000_000) return false;
            o = JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String x : new String[]{"ostatniNazwa", "ostatniIp", "serwery", "profil", "ulubione", "ostatnie", "zLaunchera", "tempoGry", "tempoLaunchera", "studioNr", "nowosci", "grafikaPrzed", "grafikaStart", "pvpPrzed", "tuneAktywny"}) o.remove(x);
            JsonObject s = start(o); if (s != null && obrazek(s)) s.addProperty("tapeta", Moduly.START_TAPETA.v);
            naloz(o);
        } catch (IOException | RuntimeException e) { Konfig.zJson(kopia); GotowePvp.przed = cofanie; return false; }
        odswiez();
        String x = wolna(nazwa(n).isEmpty() ? "Od kolegi" : nazwa(n));
        if (zapisz(x, czysty(), false)) return true;
        Konfig.zJson(kopia); GotowePvp.przed = cofanie;
        return false;
    }
    /** Po wejściu na serwer: zwraca nazwę profilu, jeśli właśnie się zmienił. */
    public static String wejscie(String ip) {
        String n = SERWERY.get(ip.toLowerCase(java.util.Locale.ROOT));
        return n != null && !n.equals(obecny) && wczytaj(n) ? n : null;
    }
}
