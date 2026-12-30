package pl.licho.stroj;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import pl.licho.ust.Konfig;
import pl.licho.ust.Modul;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Strój kogoś z party. Na czas rysowania jego postaci podmienia ustawienia strojów, a potem oddaje Twoje. */
public final class Przebranie {
    private static List<Modul> moduly;
    private record Zestaw(boolean[] wl, JsonElement[][] v) { }
    private final Zestaw cudzy; private final Ubior.Zapas[] stany = new Ubior.Zapas[Ubior.WSZYSTKIE.size()];

    private static List<Modul> moduly() { if (moduly == null) { List<Modul> l = new ArrayList<>(List.of(Moduly.PELERYNA, Moduly.ROGI, Moduly.KAPELUSZ)); for (Ubior u : Ubior.WSZYSTKIE) if (!l.contains(u.m)) l.add(u.m); moduly = l; } return moduly; }
    /** To, co masz teraz na sobie. */
    public static JsonObject moje() { JsonObject o = new JsonObject(); for (Modul x : moduly()) if (x.wl) { JsonObject j = Konfig.zModulu(x); j.remove("skrot"); j.remove("plik"); o.add(x.id, j); } return o; }

    public Przebranie(JsonObject o) {
        Zestaw moj = zbierz();
        try { for (Modul x : moduly()) { x.wl = false; if (o.get(x.id) instanceof JsonObject j) { j.remove("skrot"); j.remove("plik"); Konfig.doModulu(x, j); } } cudzy = zbierz(); }
        finally { zaloz(moj); }
    }
    private static Zestaw zbierz() {
        List<Modul> l = moduly(); boolean[] w = new boolean[l.size()]; JsonElement[][] v = new JsonElement[w.length][];
        for (int i = 0; i < w.length; i++) { Modul x = l.get(i); w[i] = x.wl; v[i] = new JsonElement[x.opcje.size()]; for (int k = 0; k < v[i].length; k++) { Opcja p = x.opcje.get(k); if (!p.id.isEmpty()) v[i][k] = p.zapisz(); } }
        return new Zestaw(w, v);
    }
    private static void zaloz(Zestaw z) { List<Modul> l = moduly(); for (int i = 0; i < z.wl.length; i++) { Modul x = l.get(i); x.wl = z.wl[i]; for (int k = 0; k < z.v[i].length; k++) if (z.v[i][k] != null) x.opcje.get(k).wczytaj(z.v[i][k]); } }

    public void na(Runnable rysuj) {
        Zestaw moj = zbierz(); Ubior.Zapas[] m = new Ubior.Zapas[stany.length];
        for (int i = 0; i < m.length; i++) m[i] = Ubior.WSZYSTKIE.get(i).zamien(stany[i]);
        try { zaloz(cudzy); rysuj.run(); }
        finally { zaloz(moj); for (int i = 0; i < m.length; i++) stany[i] = Ubior.WSZYSTKIE.get(i).zamien(m[i]); }
    }
}
