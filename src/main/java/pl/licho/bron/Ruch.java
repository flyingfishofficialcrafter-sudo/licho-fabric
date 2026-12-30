package pl.licho.bron;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;

/** Nagrany ruch broni: kilka ścieżek z klatkami kluczowymi i gładkim przejściem bez przestrzeleń. */
final class Ruch {
    /** Miejsca w tablicy: dłoń (miejsce, pochylenie, przechył, obrót), broń w dłoni, zawiasy motylka, otwarcie i odsunięcie dłoni. */
    static final int R = 0, W = 6, F = 12, A = 13, D = 14, ILE = 16;
    static final boolean[] KAT = {false, false, false, true, true, true, false, false, false, true, true, true, true, true, false, false};

    private record Sciezka(float[] t, float[][] v, float[][] m) {
        static Sciezka z(JsonArray a) {
            int n = a.size(), ile = a.get(0).getAsJsonArray().size() - 1;
            float[] t = new float[n];
            float[][] v = new float[ile][n], m = new float[ile][n];
            for (int i = 0; i < n; i++) {
                JsonArray k = a.get(i).getAsJsonArray();
                t[i] = k.get(0).getAsFloat();
                for (int j = 0; j < ile; j++) v[j][i] = k.get(j + 1).getAsFloat();
            }
            for (int j = 0; j < ile; j++) for (int i = 1; i < n - 1; i++) {
                float h0 = t[i] - t[i - 1], h1 = t[i + 1] - t[i], d0 = (v[j][i] - v[j][i - 1]) / h0, d1 = (v[j][i + 1] - v[j][i]) / h1;
                if (d0 * d1 > 0) { float p = 2 * h1 + h0, q = h1 + 2 * h0; m[j][i] = (p + q) / (p / d0 + q / d1); }
            }
            return new Sciezka(t, v, m);
        }
        void wart(float s, float[] o, int od) {
            int n = t.length;
            if (s <= t[0]) { for (int j = 0; j < v.length; j++) o[od + j] = v[j][0]; return; }
            if (s >= t[n - 1]) { for (int j = 0; j < v.length; j++) o[od + j] = v[j][n - 1]; return; }
            int i = 0;
            while (t[i + 1] <= s) i++;
            float h = t[i + 1] - t[i], u = (s - t[i]) / h, u2 = u * u, u3 = u2 * u, a = 2 * u3 - 3 * u2 + 1, b = h * (u3 - 2 * u2 + u), c = 3 * u2 - 2 * u3, d = h * (u3 - u2);
            for (int j = 0; j < v.length; j++) o[od + j] = v[j][i] * a + m[j][i] * b + v[j][i + 1] * c + m[j][i + 1] * d;
        }
    }
    /** Dźwięk w trakcie ruchu. */
    record Dzwiek(float t, String nazwa, float wys, float glos) { }

    final float dl;
    /** Od kiedy do kiedy ostrze tnie; za ten czas powstaje smuga. */
    final float od, dod;
    final Dzwiek[] dzwieki;
    /** Chwile, w których broń ma zalśnić: czas i siła. Powyżej 1 lśni czubek, niżej okolice dłoni. */
    final float[][] blyski;
    private final Sciezka r, w, f, a, d;
    private Ruch(JsonObject o) {
        dl = o.get("dl").getAsFloat();
        r = sc(o, "r"); w = sc(o, "w"); f = sc(o, "f"); a = sc(o, "a"); d = sc(o, "d");
        JsonArray c = o.getAsJsonArray("ciecie");
        od = c == null ? 0 : c.get(0).getAsFloat(); dod = c == null ? 0 : c.get(1).getAsFloat();
        blyski = pary(o.getAsJsonArray("bl"));
        JsonArray z = o.getAsJsonArray("dz");
        dzwieki = new Dzwiek[z == null ? 0 : z.size()];
        for (int i = 0; i < dzwieki.length; i++) { JsonArray k = z.get(i).getAsJsonArray(); dzwieki[i] = new Dzwiek(k.get(0).getAsFloat(), k.get(1).getAsString(), k.get(2).getAsFloat(), k.get(3).getAsFloat()); }
    }
    private static float[][] pary(JsonArray a) {
        float[][] o = new float[a == null ? 0 : a.size()][];
        for (int i = 0; i < o.length; i++) { JsonArray k = a.get(i).getAsJsonArray(); o[i] = new float[] {k.get(0).getAsFloat(), k.get(1).getAsFloat()}; }
        return o;
    }
    private static Sciezka sc(JsonObject o, String n) { JsonElement e = o.get(n); return e == null ? null : Sciezka.z(e.getAsJsonArray()); }

    void wart(float s, float[] o) {
        java.util.Arrays.fill(o, 0);
        r.wart(s, o, R);
        if (w != null) w.wart(s, o, W);
        if (f != null) f.wart(s, o, F);
        if (a != null) a.wart(s, o, A);
        if (d != null) d.wart(s, o, D);
    }

    /** Wszystkie ruchy jednej broni. */
    static final class Zestaw {
        final float skala, gx, gz, bok, gx1, r0, r1;
        /** Poza spoczynkowa. */
        final float[] stoi = new float[ILE];
        final Map<String, Ruch> ruchy = new HashMap<>();
        final Ruch[] ciosy;
        /** Ruchy pożyczone od innej broni (albo żadne), za to z własną pozą i wielkością. */
        Zestaw(Zestaw z, float skala, float[] chwyt, float[] poza) {
            this.skala = skala; gx = chwyt[0]; gz = chwyt[1]; bok = chwyt[2]; gx1 = chwyt[3]; r0 = chwyt[4]; r1 = chwyt[5];
            System.arraycopy(poza, 0, stoi, 0, poza.length);
            if (z != null) ruchy.putAll(z.ruchy);
            ciosy = z == null ? new Ruch[0] : z.ciosy;
        }
        Zestaw(JsonObject o) {
            skala = o.get("skala").getAsFloat();
            JsonArray c = o.getAsJsonArray("chwyt"), s = o.getAsJsonArray("stoi");
            gx = c.get(0).getAsFloat(); gz = c.get(1).getAsFloat(); bok = c.get(2).getAsFloat(); gx1 = c.get(3).getAsFloat(); r0 = c.get(4).getAsFloat(); r1 = c.get(5).getAsFloat();
            for (int i = 0; i < s.size(); i++) stoi[i] = s.get(i).getAsFloat();
            JsonObject r = o.getAsJsonObject("ruchy");
            for (String k : r.keySet()) ruchy.put(k, new Ruch(r.getAsJsonObject(k)));
            int n = 0;
            while (ruchy.containsKey("cios" + (n + 1))) n++;
            ciosy = new Ruch[n];
            for (int i = 0; i < n; i++) ciosy[i] = ruchy.get("cios" + (i + 1));
        }
        Ruch ruch(String n) { return ruchy.get(n); }
    }
}
