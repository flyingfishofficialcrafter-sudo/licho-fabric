package pl.licho.siec;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import pl.licho.Dzwieki;
import pl.licho.Jezyk;
import pl.licho.hud.Wyspa;
import pl.licho.ust.Moduly;

/** Grupa znajomych: zaproszenie kodem, wspólny serwer i rozmowa. Pierwsze pięć znaków kodu zna lobby, resztą szyfrujemy. */
public final class Party {
    static final String LITERY = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Minecraft MC = Minecraft.getInstance();
    private static final SecureRandom LOS = new SecureRandom();
    /** Ktoś z party. Serwer jest pusty, gdy siedzi w menu albo we własnym świecie. */
    static final class Osoba { final int nr; String nick = "", serwer = ""; UUID uuid; float glosnosc = 1; final pl.licho.start.Postac.Kto postac = new pl.licho.start.Postac.Kto(); Osoba(int nr) { this.nr = nr; postac.od = pl.licho.Zegar.ms(); } }
    static final Map<Integer, Osoba> OSOBY = new TreeMap<>();
    static volatile SecretKeySpec klucz; static String kod = "", stan = ""; static int ja;
    private static boolean zakladam, czeka, wraca; private static String ostatniStan = "";
    static String zaproszenie = "", odKogo = ""; static long zaproszenieOd;

    private Party() { }
    public static boolean jest() { return ja > 0; }
    /** Jeden wiersz listy na ekranie gry. */
    public record Wiersz(String nick, boolean mowi, boolean cicho) { }
    public static Wiersz[] wiersze() { Wiersz[] w = new Wiersz[OSOBY.size() + 1]; int i = 0; w[i++] = new Wiersz(MC.getUser().getName(), Glos.jaMowie(), Glos.wyciszony()); for (Osoba o : OSOBY.values()) w[i++] = new Wiersz(o.nick, Glos.mowi(o.nr), false); return w; }
    static boolean szef(Osoba x) { return jest() && x.nr < ja && x == OSOBY.values().iterator().next(); }
    static String moj() { return serwer(); }
    static boolean chce() { return czeka; }
    static boolean prowadze() { return jest() && (OSOBY.isEmpty() || ja < OSOBY.keySet().iterator().next()); }

    static void zaloz() { StringBuilder b = new StringBuilder(); for (int i = 0; i < 13; i++) b.append(LITERY.charAt(LOS.nextInt(32))); wejdz(b.toString(), true); }
    static void dolacz(String k) {
        String s = k.toUpperCase(Locale.ROOT).replaceAll("[^A-Z2-9]", ""); if (s.length() != 13) { stan = "Kod ma 13 znaków, na przykład K7PQ2-9XMT4WBD."; return; }
        if (jest() && s.equals(kod)) return; wejdz(s, false);
    }
    private static void wejdz(String k, boolean nowe) {
        wyjdz(); kod = k; zakladam = nowe; czeka = true; stan = "Łączę…";
        net.minecraft.util.Util.backgroundExecutor().execute(() -> {
            try { byte[] b = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(k.substring(5).toCharArray(), ("licho-party-" + k.substring(0, 5)).getBytes(StandardCharsets.US_ASCII), 120_000, 256)).getEncoded(); MC.execute(() -> { if (!kod.equals(k)) return; klucz = new SecretKeySpec(b, "AES"); if (Lobby.polaczone()) popros(); }); }
            catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        });
    }
    private static void popros() { JsonObject o = Lobby.o("pokoj"); o.addProperty("kod", kod.substring(0, 5)); if (zakladam) o.addProperty("nowy", true); Lobby.wyslij(o); }
    static void wyjdz() { if (jest()) Lobby.wyslij(Lobby.o("wyjdz")); Glos.stop(); OSOBY.clear(); ja = 0; kod = ""; klucz = null; czeka = wraca = false; stan = ""; ostatniStan = ""; zaproszenie = ""; }
    static void polaczono() { if (czeka && klucz != null) popros(); }
    static void bezLobby() { if (czeka) stan = "Lobby teraz nie odpowiada. Próbuję dalej…"; }
    static void rozlaczono() { if (!jest()) return; Glos.stop(); OSOBY.clear(); ja = 0; czeka = true; wraca = true; zakladam = false; stan = "Połączenie przerwane. Wracam…"; }

    static void odbierz(JsonObject o) {
        switch (o.get("t").getAsString()) {
            case "party" -> { ja = o.get("ja").getAsInt(); czeka = wraca = false; stan = ""; OSOBY.clear(); o.getAsJsonArray("sa").forEach(e -> OSOBY.put(e.getAsInt(), new Osoba(e.getAsInt()))); przedstaw(); Glos.start(); Dzwieki.przelacznik(true); }
            case "wszedl" -> { int n = o.get("n").getAsInt(); OSOBY.put(n, new Osoba(n)); przedstaw(); Dzwieki.przelacznik(true); }
            case "wyszedl" -> { OSOBY.remove(o.get("n").getAsInt()); Dzwieki.przelacznik(false); }
            case "blad" -> { String co = o.get("co").getAsString(); if (co.equals("niema") && wraca) { wraca = false; zakladam = true; popros(); return; } if (co.equals("zajety") && kod.length() == 13) { zakladam = false; popros(); return; }
                czeka = false; kod = ""; klucz = null; stan = switch (co) { case "niema" -> "Nie ma party z takim kodem."; case "pelne" -> "To party jest pełne. Mieści się w nim 10 osób."; default -> "Nie udało się. Spróbuj za chwilę."; }; }
            case "od" -> { byte[] b = odszyfruj(Base64.getDecoder().decode(o.get("d").getAsString()), 0); Osoba x = OSOBY.get(o.get("n").getAsInt()); if (b != null && x != null) wiadomosc(x, JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject()); }
            default -> { }
        }
    }
    private static String serwer() { ServerData d = MC.getCurrentServer(); return d == null || MC.level == null || MC.isLocalServer() || pl.licho.powtorki.Powtorka.trwa() ? "" : d.ip; }
    private static void wyslij(JsonObject o) { byte[] b = zaszyfruj(o.toString().getBytes(StandardCharsets.UTF_8)); if (b == null) return; JsonObject w = Lobby.o("do"); w.addProperty("d", Base64.getEncoder().encodeToString(b)); Lobby.wyslij(w); }
    private static void przedstaw() { JsonObject o = Lobby.o("ja"); o.addProperty("nick", MC.getUser().getName()); o.addProperty("uuid", MC.getUser().getProfileId().toString()); o.addProperty("serwer", ostatniStan = serwer()); o.add("stroj", ostatniStroj = pl.licho.stroj.Przebranie.moje()); wyslij(o); }
    private static JsonObject ostatniStroj; private static int co;
    /** Wołane co tick: gdy zmienisz serwer, party o tym wie. */
    public static void tick() { Glos.tick(); if (jest() && !serwer().equals(ostatniStan)) { przedstaw(); if (prowadze() && !OSOBY.isEmpty() && !ostatniStan.isEmpty()) zabierz(); } else if (jest() && ++co % 60 == 0 && !pl.licho.stroj.Przebranie.moje().equals(ostatniStroj)) przedstaw(); if (!zaproszenie.isEmpty() && System.currentTimeMillis() - zaproszenieOd > 60_000) zaproszenie = ""; }
    static void zabierz() { String s = serwer(); if (s.isEmpty()) { stan = "Najpierw wejdź na serwer."; return; } JsonObject o = Lobby.o("chodz"); o.addProperty("serwer", s); wyslij(o); stan = "Party dostało zaproszenie na ten serwer."; }

    private static void wiadomosc(Osoba x, JsonObject o) {
        switch (o.get("t").getAsString()) {
            case "ja" -> { String n = o.get("nick").getAsString(), s = o.get("serwer").getAsString(); if (n.matches("[A-Za-z0-9_.*-]{1,32}")) x.nick = n; x.serwer = dobry(s) ? s : ""; UUID u = UUID.fromString(o.get("uuid").getAsString()); if (!u.equals(x.uuid)) { x.uuid = u; x.postac.skora(u); } if (o.get("stroj") instanceof JsonObject j) x.postac.stroj = new pl.licho.stroj.Przebranie(j); }
            case "chodz" -> {
                String s = o.get("serwer").getAsString(); if (!dobry(s) || s.equals(serwer())) return; zaproszenie = s; odKogo = x.nick; zaproszenieOd = System.currentTimeMillis(); Dzwieki.klik();
                if (Moduly.PARTY_RAZEM.v && (MC.level == null || !serwer().isEmpty() || MC.isLocalServer())) idz(); else Wyspa.napis(Jezyk.surowyPrzed(x.nick, " zaprasza na wspólny serwer"), "Otwórz party, żeby dołączyć");
            }
            default -> { }
        }
    }
    private static boolean dobry(String s) { return s.length() <= 120 && s.matches("[\\p{L}0-9._:\\[\\]-]+") && ServerAddress.isValidAddress(s); }
    /** Przenosi na serwer z zaproszenia. Tylko po Twoim kliknięciu albo gdy sam to włączysz. */
    static void za(Osoba x) { zaproszenie = x.serwer; idz(); }
    /** Krótki dopisek w menu głównym: kto zaprasza albo ile osób czeka. */
    public static String podpis() { return !jest() ? Jezyk.t("zagraj ze znajomymi") : !zaproszenie.isEmpty() ? Jezyk.surowyPrzed(odKogo, " zaprasza") : Jezyk.t("osób: ") + (OSOBY.size() + 1); }
    static void idz() {
        String s = zaproszenie; if (s.isEmpty()) return; zaproszenie = ""; if (pl.licho.powtorki.Powtorka.trwa()) return;
        if (MC.level != null) { MC.level.disconnect(net.minecraft.network.chat.Component.literal("")); MC.disconnect(new pl.licho.start.Start(), false); }
        ServerData d = new ServerData(s, s, ServerData.Type.OTHER); net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new pl.licho.start.Start(), MC, ServerAddress.parseString(s), d, false, null);
    }

    // ------------------------------------------------------------------ szyfr
    static byte[] zaszyfruj(byte[] b) {
        SecretKeySpec k = klucz; if (k == null) return null;
        try { byte[] n = new byte[12]; LOS.nextBytes(n); Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k, new GCMParameterSpec(128, n)); byte[] w = Arrays.copyOf(n, 12 + c.getOutputSize(b.length)); c.doFinal(b, 0, b.length, w, 12); return w; } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    static byte[] odszyfruj(byte[] b, int od) {
        SecretKeySpec k = klucz; if (k == null || b.length < od + 28) return null;
        try { Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, k, new GCMParameterSpec(128, b, od, 12)); return c.doFinal(b, od + 12, b.length - od - 12); } catch (GeneralSecurityException e) { return null; }
    }
}
