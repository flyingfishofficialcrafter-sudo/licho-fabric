package pl.licho.ust;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.licho.hud.Element;
import pl.licho.hud.Hud;

/** Zapis ustawień do config/licho.json. Zapisuje w tle i nigdy nie zostawia uciętego pliku. */
public final class Konfig {
    private static final Logger LOG = LoggerFactory.getLogger("Licho");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("licho.json");
    private static volatile long zmiana;

    /** Serwer, na którym ostatnio grano. Zostaje tylko na tym komputerze. */
    public static String ostatniNazwa = "", ostatniIp = "";
    /** Wersja, której nowości gracz już widział. Pusto znaczy, że ustawienia są sprzed okna z nowościami. */
    public static String nowosci = pl.licho.Licho.WERSJA;

    /** Numer ostatniego wyboru wyglądu z launchera, który już wszedł do gry. */
    public static String zLaunchera = "";
    /** Profil FPS z launchera, który już wszedł do gry, i numer ostatniego zapisu z Licho Studio. */
    static String tempoGry = "", tempoLaunchera = "", studioNr = "";

    private Konfig() { }

    /** Rośnie przy każdej zmianie, więc obrazki w menu wiedzą, że trzeba spojrzeć na ustawienia jeszcze raz. */
    public static int wersja;
    public static void zmieniono() { wersja++; if (zmiana == 0) zmiana = System.currentTimeMillis(); }

    /** Co tick: zapis sekundę po pierwszej niezapisanej zmianie. */
    public static void tick() { if (zmiana != 0 && System.currentTimeMillis() - zmiana > 1000) zapisz(false); }

    public static JsonObject zModulu(Modul x) {
        JsonObject j = new JsonObject();
        j.addProperty("wl", x.wl);
        for (Opcja p : x.opcje) if (!p.id.isEmpty() && !p.czyDomyslna()) j.add(p.id, p.zapisz());
        if (!x.skrot.czyDomyslna()) j.add("skrot", x.skrot.zapisz());
        return j;
    }
    public static void doModulu(Modul x, JsonObject j) {
        if (j.has("wl") && !x.stala) x.wl = j.get("wl").getAsBoolean();
        // przed wersją 0.4 lista nieb była krótsza o dwa, więc numery za Saturnem przesuwają się o dwa miejsca
        if (x == Moduly.NIEBO && j.has("ktore2") && !j.has("ktore3")) { j = j.deepCopy(); int v = j.get("ktore2").getAsInt(); j.addProperty("ktore3", v <= 11 ? v : v + 2); }
        for (Opcja p : x.opcje) wczytaj(p, j.get(p.id), x);
        wczytaj(x.skrot, j.get("skrot"), x);
    }

    public static JsonObject doJson() {
        JsonObject o = new JsonObject(), m = new JsonObject(), h = new JsonObject();
        o.addProperty("wersja", 3); o.addProperty("nowosci", nowosci); if (!zLaunchera.isEmpty()) o.addProperty("zLaunchera", zLaunchera);
        if (!tempoGry.isEmpty()) { o.addProperty("tempoGry", tempoGry); o.addProperty("tempoLaunchera", tempoLaunchera); } if (!studioNr.isEmpty()) o.addProperty("studioNr", studioNr);
        for (Modul x : Moduly.WSZYSTKIE) {
            m.add(x.id, zModulu(x));
        }
        for (Element e : Hud.ELEMENTY) {
            JsonArray a = new JsonArray();
            a.add(e.kotwX); a.add(e.kotwY); a.add(e.dx); a.add(e.dy);
            h.add(e.modul.id, a);
        }
        o.add("funkcje", m); o.add("hud", h);
        JsonArray u = new JsonArray();
        for (Modul x : Moduly.WSZYSTKIE) if (x.ulubiona) u.add(x.id);
        o.add("ulubione", u);
        JsonArray ost = new JsonArray(); for (Modul x : Moduly.OSTATNIE) ost.add(x.id); o.add("ostatnie", ost);
        JsonObject s = new JsonObject();
        Profile.SERWERY.forEach(s::addProperty);
        o.add("serwery", s); o.addProperty("profil", Profile.obecny);
        if (!ostatniIp.isEmpty()) { o.addProperty("ostatniNazwa", ostatniNazwa); o.addProperty("ostatniIp", ostatniIp); }
        if (Tune.aktywny) o.addProperty("tuneAktywny", true);
        if (Gotowe.przedLauncherem != null) o.add("grafikaStart", Gotowe.przedLauncherem);
        if (Gotowe.przed != null) o.add("grafikaPrzed", Gotowe.przed);
        if (GotowePvp.przed != null) o.add("pvpPrzed", GotowePvp.przed);
        return o;
    }

    public static void zJson(JsonObject o) {
        JsonObject m = o.getAsJsonObject("funkcje"), h = o.getAsJsonObject("hud");
        if (o.has("tuneAktywny")) Tune.aktywny = o.get("tuneAktywny").getAsBoolean();
        Gotowe.przedLauncherem = o.get("grafikaStart") instanceof JsonObject kopia ? kopia : null;
        if (o.get("grafikaPrzed") instanceof JsonObject g) Gotowe.przed = g;
        if (o.get("pvpPrzed") instanceof JsonObject g) GotowePvp.przed = g;
        if (o.has("ostatniIp") && o.has("ostatniNazwa")) { ostatniIp = o.get("ostatniIp").getAsString(); ostatniNazwa = o.get("ostatniNazwa").getAsString(); }
        if (m != null) for (Modul x : Moduly.WSZYSTKIE) {
            if (!(m.get(x.id) instanceof JsonObject j)) continue;
            doModulu(x, j);
        }
        if (o.get("ulubione") instanceof JsonArray u) for (Modul x : Moduly.WSZYSTKIE) x.ulubiona = u.contains(new com.google.gson.JsonPrimitive(x.id));
        if (o.get("serwery") instanceof JsonObject s) { Profile.SERWERY.clear(); for (String k : s.keySet()) Profile.SERWERY.put(k, s.get(k).getAsString()); }
        if (o.has("profil")) Profile.obecny = o.get("profil").getAsString();
        if (h != null) for (Element e : Hud.ELEMENTY) if (h.get(e.modul.id) instanceof JsonArray a && a.size() == 4) {
            e.kotwX = Math.clamp(a.get(0).getAsInt(), 0, 2); e.kotwY = Math.clamp(a.get(1).getAsInt(), 0, 2);
            e.dx = a.get(2).getAsInt(); e.dy = a.get(3).getAsInt();
        }
        for (Modul x : Moduly.WSZYSTKIE) x.poZmianie.run();
    }

    private static void wczytaj(Opcja p, JsonElement e, Modul x) {
        if (p.id.isEmpty()) return;
        p.domyslna();
        if (p instanceof Opcja.Schowek s) s.v = "";
        if (e == null) return;
        try { p.wczytaj(e); } catch (RuntimeException b) { p.domyslna(); LOG.warn("Pomijam złe ustawienie {}.{}", x.id, p.id); }
    }

    private static boolean odblokuj;
    /** Raz, po aktualizacji: zdejmuje limit klatek i synchronizację z ekranem. Kto potem włączy je sam, temu zostają. */
    public static void odblokuj(net.minecraft.client.Minecraft mc) { if (!odblokuj) return; odblokuj = false; mc.options.enableVsync().set(false); mc.options.framerateLimit().set(260); mc.options.save(); }

    public static void wczytaj() {
        if (!Files.exists(PLIK)) { for (Modul x : Moduly.WSZYSTKIE) x.poZmianie.run(); return; }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(PLIK)).getAsJsonObject();
            zJson(o); nowosci = o.has("nowosci") ? o.get("nowosci").getAsString() : ""; zLaunchera = o.has("zLaunchera") ? o.get("zLaunchera").getAsString() : "";
            tempoGry = o.has("tempoGry") ? o.get("tempoGry").getAsString() : ""; tempoLaunchera = o.has("tempoLaunchera") ? o.get("tempoLaunchera").getAsString() : ""; studioNr = o.has("studioNr") ? o.get("studioNr").getAsString() : "";
            Moduly.OSTATNIE.clear(); if (o.get("ostatnie") instanceof JsonArray l) for (JsonElement e : l) for (Modul x : Moduly.WSZYSTKIE) if (x.id.equals(e.getAsString()) && !Moduly.OSTATNIE.contains(x)) Moduly.OSTATNIE.add(x);
            if (!o.has("wersja") || o.get("wersja").getAsInt() < 2) { Moduly.nowyWyglad(); zmieniono(); }
            if (!o.has("wersja") || o.get("wersja").getAsInt() < 3) { Moduly.TLO_EKRAN.v = false; odblokuj = true; zmieniono(); }
        } catch (IOException | RuntimeException e) {
            LOG.error("Nie da się odczytać ustawień, wracam do domyślnych. Stary plik zostaje jako licho.zepsute.json", e);
            try { Files.copy(PLIK, PLIK.resolveSibling("licho.zepsute.json"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) { }
        }
    }

    private static final java.util.concurrent.atomic.AtomicLong kolejnosc = new java.util.concurrent.atomic.AtomicLong();
    static void podmien(Path plik, String tekst, boolean nadpisz) throws IOException {
        Path tmp = Files.createTempFile(plik.getParent(), "licho-", ".tmp");
        try {
            Files.writeString(tmp, tekst);
            if (!nadpisz) Files.move(tmp, plik);
            else try {
                Files.move(tmp, plik, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, plik, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(tmp); }
    }

    public static void zapisz(boolean teraz) {
        zmiana = 0;
        String s = GSON.toJson(doJson());
        long numer = kolejnosc.incrementAndGet();
        Runnable r = () -> {
            synchronized (Konfig.class) {
                if (numer != kolejnosc.get()) return;
                try { podmien(PLIK, s, true); }
                catch (IOException e) {
                    LOG.error("Nie udało się zapisać ustawień", e);
                    if (numer == kolejnosc.get()) zmiana = System.currentTimeMillis();
                }
            }
        };
        if (teraz) r.run(); else Thread.ofVirtual().name("licho-zapis").start(r);
    }
}
