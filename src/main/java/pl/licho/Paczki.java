package pl.licho;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import pl.licho.ust.Moduly;

/** Paczki zasobów z serwerów: co naprawdę zmieniają i pytanie o zgodę, które nie może zginąć. */
public final class Paczki {
    /** Jak paczka zmieniła zwykłą rzecz: nowy model, sama tekstura i czy przyszło to z serwera. */
    public record Zmiana(boolean model, boolean tekstura, boolean serwer) { boolean jest() { return model || tekstura; } }
    private static final Zmiana NIC = new Zmiana(false, false, false);
    private static final Map<Item, Zmiana> RZECZY = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> PLIKI = new ConcurrentHashMap<>();
    private static volatile int ile = -1;
    private Paczki() { }

    /** Woła to każde wczytanie zasobów. */
    public static void odNowa() { RZECZY.clear(); PLIKI.clear(); ile = -1; }
    private static ResourceManager zasoby() { return Minecraft.getInstance().getResourceManager(); }
    private static boolean zSerwera(Resource r) { return r.sourcePackId().startsWith("server/"); }
    private static boolean zGry(Resource r) { return r.sourcePackId().equals("vanilla"); }
    /** Czy serwer dał jakąkolwiek paczkę. Bez niej reszta pytań nic nie kosztuje. */
    public static boolean serwer() { return jest() && Moduly.PACZKA_SERWERA.v; }
    public static boolean jest() {
        if (ile < 0) { ResourceManager r = zasoby(); if (r == null) return false; ile = (int) r.listPacks().filter(p -> p.packId().startsWith("server/")).count(); }
        return ile > 0;
    }

    /** Czy serwer podmienił choć jeden z tych plików gry. */
    public static boolean plik(String... sciezki) {
        if (!serwer()) return false;
        for (String s : sciezki) if (PLIKI.computeIfAbsent(s, k -> zasoby().getResource(Identifier.withDefaultNamespace(k)).map(Paczki::zSerwera).orElse(false))) return true;
        return false;
    }
    public static boolean tarcza() { return plik("textures/entity/shield_base_nopattern.png", "textures/entity/shield_base.png") || rzecz(net.minecraft.world.item.Items.SHIELD); }
    public static boolean krysztal() { return plik("textures/entity/end_crystal/end_crystal.png"); }
    public static boolean kotwica() { return plik("blockstates/respawn_anchor.json", "textures/block/respawn_anchor_side0.png", "textures/block/respawn_anchor_side4.png", "textures/block/respawn_anchor_top.png", "models/block/respawn_anchor_0.json"); }
    public static boolean zycie() { return plik("textures/gui/sprites/hud/heart/full.png", "textures/gui/sprites/hud/heart/container.png"); }
    public static boolean glod() { return plik("textures/gui/sprites/hud/food_full.png", "textures/gui/sprites/hud/food_empty.png"); }
    public static boolean pancerz() { return plik("textures/gui/sprites/hud/armor_full.png", "textures/gui/sprites/hud/armor_empty.png"); }
    public static boolean powietrze() { return plik("textures/gui/sprites/hud/air.png"); }
    public static boolean doswiadczenie() { return plik("textures/gui/sprites/hud/experience_bar_progress.png", "textures/gui/sprites/hud/experience_bar_background.png"); }

    /** Serwer dał tej rzeczy inny wygląd, więc nasz ustępuje. */
    public static boolean rzecz(Item i) { return serwer() && zmiana(i).serwer; }
    /** Paczka gracza albo serwera zmieniła kształt rzeczy, więc nie da się jej narysować z samej tekstury. */
    public static boolean model(Item i) { Zmiana z = zmiana(i); return z.model && (!z.serwer || Moduly.PACZKA_SERWERA.v); }
    static Zmiana zmiana(Item i) {
        return RZECZY.computeIfAbsent(i, k -> {
            try { return policz(BuiltInRegistries.ITEM.getKey(k)); }
            catch (RuntimeException | IOException e) { return new Zmiana(true, false, serwer()); }
        });
    }

    // ------------------------------------------------------------------ co widać na zwykłej rzeczy
    private static Zmiana policz(Identifier id) throws IOException {
        List<Resource> l = stos(id.withPath(p -> "items/" + p + ".json"));
        if (l.isEmpty()) return NIC;
        Resource gora = l.getLast(), gry = l.stream().filter(Paczki::zGry).findFirst().orElse(null);
        if (gry == null) return NIC;
        Set<String> ma = new TreeSet<>(), miala = new TreeSet<>();
        modele(json(gry).getAsJsonObject("model"), miala);
        if (zGry(gora)) ma = miala; else modele(json(gora).getAsJsonObject("model"), ma);
        if (!ma.equals(miala)) return new Zmiana(true, false, zSerwera(gora));
        boolean model = false, tekstura = false, serwer = false;
        for (String m : ma) {
            if (m.startsWith("#")) continue;
            Identifier mi = Identifier.parse(m);
            List<Resource> ml = stos(mi.withPath(p -> "models/" + p + ".json"));
            if (ml.isEmpty()) continue;
            JsonObject o = json(ml.getLast());
            Resource mg = ml.stream().filter(Paczki::zGry).findFirst().orElse(null);
            if (!zGry(ml.getLast()) && (mg == null || !ksztalt(o).equals(ksztalt(json(mg))))) { model = true; serwer |= zSerwera(ml.getLast()); }
            if (o.has("textures")) for (Map.Entry<String, JsonElement> t : o.getAsJsonObject("textures").entrySet()) {
                if (!t.getValue().isJsonPrimitive() || t.getKey().equals("particle")) continue;
                String n = t.getValue().getAsString(); if (n.startsWith("#")) continue;
                Resource r = zasoby().getResource(Identifier.parse(n).withPath(p -> "textures/" + p + ".png")).orElse(null);
                if (r != null && !zGry(r)) { tekstura = true; serwer |= zSerwera(r); }
            }
        }
        return model || tekstura ? new Zmiana(model, tekstura, serwer) : NIC;
    }
    private static List<Resource> stos(Identifier id) { return zasoby().getResourceStack(id); }
    private static JsonObject json(Resource r) throws IOException { try (var c = r.openAsReader()) { return JsonParser.parseReader(c).getAsJsonObject(); } }
    private static String pelna(String s) { return s.startsWith("#") || s.indexOf(':') >= 0 ? s : "minecraft:" + s; }
    /** Kształt modelu bez wyjątków dla rzeczy specjalnych: rodzic, tekstury i klocki. */
    private static String ksztalt(JsonObject o) {
        StringBuilder b = new StringBuilder(o.has("parent") ? pelna(o.get("parent").getAsString()) : "");
        if (o.has("textures")) for (Map.Entry<String, JsonElement> t : new java.util.TreeMap<>(o.getAsJsonObject("textures").asMap()).entrySet())
            if (!t.getKey().equals("particle")) b.append('|').append(t.getKey()).append('=').append(t.getValue().isJsonPrimitive() ? pelna(t.getValue().getAsString()) : t.getValue());
        return o.has("elements") ? b.append(o.get("elements")).toString() : b.toString();
    }
    /** Które modele gra pokaże dla rzeczy bez żadnych dodatków. Własne modele serwera wiszą zwykle na numerze i zwykłej rzeczy nie zmieniają. */
    private static void modele(JsonObject m, Set<String> do_) {
        if (m == null) return;
        String typ = m.has("type") ? m.get("type").getAsString().replace("minecraft:", "") : "";
        switch (typ) {
            case "model" -> do_.add(pelna(m.get("model").getAsString()));
            case "composite" -> { for (JsonElement e : m.getAsJsonArray("models")) modele(e.getAsJsonObject(), do_); }
            case "condition" -> modele(m.getAsJsonObject("on_false"), do_);
            case "range_dispatch" -> {
                JsonObject w = m.has("fallback") ? m.getAsJsonObject("fallback") : null; float prog = Float.NEGATIVE_INFINITY;
                for (JsonElement e : m.getAsJsonArray("entries")) { float p = e.getAsJsonObject().get("threshold").getAsFloat(); if (p <= 0 && p >= prog) { prog = p; w = e.getAsJsonObject().getAsJsonObject("model"); } }
                modele(w, do_);
            }
            case "select" -> {
                if (m.has("fallback")) modele(m.getAsJsonObject("fallback"), do_);
                if (m.has("property") && m.get("property").getAsString().endsWith("display_context")) for (JsonElement e : m.getAsJsonArray("cases")) modele(e.getAsJsonObject().getAsJsonObject("model"), do_);
            }
            case "special" -> do_.add("#" + m.get("model").getAsJsonObject().get("type").getAsString().replace("minecraft:", ""));
            default -> do_.add("#" + typ);
        }
    }

    // ------------------------------------------------------------------ pytanie o paczkę
    /** Pytanie, na które gracz jeszcze nie odpowiedział. Gra gubi je, gdy serwer w tym czasie przeniesie go do innego świata. */
    private static Screen pytanie;
    private static boolean wrocilo;
    public static void pytanie(Screen s) { pytanie = s; }
    public static void zapomnij() { pytanie = null; wrocilo = false; }
    public static BooleanConsumer odpowiedzia(BooleanConsumer b) {
        return tak -> {
            boolean w = wrocilo; zapomnij();
            b.accept(tak);
            // Pod pytaniem mógł zostać stary ekran ładowania świata, którego już nie ma.
            Minecraft mc = Minecraft.getInstance();
            if (w && mc.level != null && mc.player != null && mc.screen instanceof LevelLoadingScreen) mc.setScreen(null);
        };
    }
    /** Następna paczka dołącza do pytania, które czeka schowane pod ekranem ładowania. */
    public static Screen czeka(Screen teraz) { return pytanie != null ? pytanie : teraz; }
    static void tik(Minecraft mc) {
        if (pytanie == null || mc.level == null || mc.player == null || mc.screen != null || mc.getOverlay() != null) return;
        wrocilo = true; mc.setScreen(pytanie);
    }
}
