package pl.licho;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

/** Polski jest w kodzie, angielski w assets/licho/jezyk/en.json. Zamiana dzieje się w chwili układania napisu. */
public final class Jezyk {
    private static final HashMap<String, String> EN = new HashMap<>(4096), PAMIEC = new HashMap<>();
    /** Kawałki sklejane z liczbami i nazwami, od najdłuższych. */
    private static final List<String> CZESCI = new ArrayList<>();
    /** Znak przed tekstem gracza (nick, nazwa profilu), którego nie wolno tłumaczyć. */
    private static final char SUROWY = '\u0001';
    private static boolean en;
    private static final boolean BRAKI = Boolean.getBoolean("licho.braki");
    private Jezyk() { }

    static {
        try (var we = Jezyk.class.getResourceAsStream("/assets/licho/jezyk/en.json")) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(we, StandardCharsets.UTF_8)).getAsJsonObject();
            o.getAsJsonObject("slowa").entrySet().forEach(e -> EN.put(e.getKey(), e.getValue().getAsString()));
            o.getAsJsonArray("czesci").forEach(e -> CZESCI.add(e.getAsString()));
        } catch (Exception e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Brak angielskich napisów", e); }
    }

    public static boolean angielski() { return en; }

    /** Woła się po zmianie języka gry, ustawienia albo zasobów. */
    public static void odswiez() {
        var u = pl.licho.ust.Moduly.JEZYK; int w = u == null ? 0 : u.v; String z = System.getProperty("licho.jezyk", "");
        boolean pl = w == 1 || w == 0 && (z.isEmpty() ? Locale.getDefault().getLanguage().equals("pl") || jezykGry().startsWith("pl") : z.equals("pl"));
        if (en == pl) { en = !pl; PAMIEC.clear(); }
    }
    private static String jezykGry() { Minecraft mc = Minecraft.getInstance(); return mc == null || mc.options == null ? "" : mc.options.languageCode; }

    /** Tekst gracza: zostaje dokładnie taki, jaki jest. */
    public static String surowy(String s) { return s == null || s.isEmpty() ? s : SUROWY + s; }
    public static String surowyPrzed(String nick, String reszta) { return nick + t(reszta); }
    static String bezZnaku(String s) { return s.indexOf(SUROWY) < 0 ? s : s.replace(String.valueOf(SUROWY), ""); }

    /** Napis w języku gracza. */
    public static String t(String s) {
        if (!en || s == null || s.length() < 2 || s.charAt(0) == SUROWY) return s;
        String o = EN.get(s);
        if (o != null) return o;
        o = PAMIEC.get(s);
        if (o != null) return o;
        if (PAMIEC.size() > 3000) PAMIEC.clear();
        o = zlozony(s, 0);
        if (BRAKI && o.chars().anyMatch(c -> "żźćńółęąśŻŹĆĄŚĘŁÓŃ".indexOf(c) >= 0)) org.slf4j.LoggerFactory.getLogger("Licho").info("BRAK EN: {}", o);
        PAMIEC.put(s, o);
        return o;
    }
    public static String poAngielsku(String s) { return EN.getOrDefault(s, s); }

    private static String zlozony(String s, int glab) {
        String c = EN.get(s);
        if (c != null) return c;
        if (glab > 5 || s.length() < 3 || s.charAt(0) == SUROWY) return s;
        for (String k : CZESCI) {
            int i = s.indexOf(k);
            if (i < 0 || i > 0 && i + k.length() < s.length() && k.length() < 5) continue;
            return (i > 0 ? zlozony(s.substring(0, i), glab + 1) : "") + EN.get(k) + zlozony(s.substring(i + k.length()), glab + 1);
        }
        return s;
    }
}
