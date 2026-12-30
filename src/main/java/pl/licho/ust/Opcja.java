package pl.licho.ust;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.function.BooleanSupplier;

/** Jedno ustawienie funkcji. Wartości leżą w zwykłych polach, żeby odczyt w grze nic nie kosztował. */
public abstract class Opcja {
    public final String id, nazwa;
    private BooleanSupplier widoczna;

    protected Opcja(String id, String nazwa) { this.id = id; this.nazwa = nazwa; }

    public abstract JsonElement zapisz();
    public abstract void wczytaj(JsonElement e);
    public abstract void domyslna();
    public abstract boolean czyDomyslna();

    public boolean widoczna() { return widoczna == null || widoczna.getAsBoolean(); }
    protected void gdy(BooleanSupplier w) { widoczna = w; }

    public static final class Liczba extends Opcja {
        public final double min, max, krok, dom;
        public final String jedn;
        public double v;
        public Liczba(String id, String nazwa, double min, double max, double krok, double dom, String jedn) {
            super(id, nazwa); this.min = min; this.max = max; this.krok = krok; this.dom = dom; this.v = dom; this.jedn = jedn;
        }
        public Liczba gdyTak(BooleanSupplier w) { gdy(w); return this; }
        public float f() { return (float) v; }
        public int i() { return (int) Math.round(v); }
        public void ustaw(double x) {
            double k = Math.round((x - min) / krok) * krok + min;
            v = Math.max(min, Math.min(max, Math.round(k * 10000) / 10000.0));
        }
        public String tekst() {
            String s = krok >= 1 ? Integer.toString((int) Math.round(v)) : krok >= .1 ? String.format(java.util.Locale.ROOT, "%.1f", v) : String.format(java.util.Locale.ROOT, "%.2f", v);
            return s.replace('.', ',') + jedn;
        }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { ustaw(e.getAsDouble()); }
        @Override public void domyslna() { v = dom; }
        @Override public boolean czyDomyslna() { return v == dom; }
    }

    /** Nazwa wybrana z listy, która na każdym komputerze może być inna. Wybiera się ją kafelkami w menu. */
    public static final class Nazwa extends Opcja {
        public final String dom;
        public String v;
        public Nazwa(String id, String nazwa, String dom) { super(id, nazwa); this.dom = dom; this.v = dom; }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { v = e.getAsString(); }
        @Override public void domyslna() { v = dom; }
        @Override public boolean czyDomyslna() { return v.equals(dom); }
    }

    /** Zapamiętane ustawienia sprzed chwilowej zmiany. "Przywróć domyślne" ich nie rusza, bo przepadłyby na zawsze. */
    public static final class Schowek extends Opcja {
        public String v = "";
        public Schowek(String id) { super(id, ""); }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { v = e.getAsString(); }
        @Override public void domyslna() { }
        @Override public boolean czyDomyslna() { return v.isEmpty(); }
    }

    public static final class Tak extends Opcja {
        public final boolean dom;
        public boolean v;
        public Tak(String id, String nazwa, boolean dom) { super(id, nazwa); this.dom = dom; this.v = dom; }
        public Tak gdyTak(BooleanSupplier w) { gdy(w); return this; }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { v = e.getAsBoolean(); }
        @Override public void domyslna() { v = dom; }
        @Override public boolean czyDomyslna() { return v == dom; }
    }

    public static final class Wybor extends Opcja {
        public final String[] nazwy;
        public final int dom;
        public int v;
        public Wybor(String id, String nazwa, int dom, String... nazwy) { super(id, nazwa); this.nazwy = nazwy; this.dom = dom; this.v = dom; }
        public Wybor gdyTak(BooleanSupplier w) { gdy(w); return this; }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { int i = e.getAsInt(); v = i >= 0 && i < nazwy.length ? i : dom; }
        @Override public void domyslna() { v = dom; }
        @Override public boolean czyDomyslna() { return v == dom; }
    }

    /** Kolor: wspólny akcent klienta, własny albo tęcza. */
    public static final class Kolor extends Opcja {
        public static final int AKCENT = 0, WLASNY = 1, TECZA = 2;
        public final int domTryb, domArgb;
        public int tryb, argb;
        public Kolor(String id, String nazwa, int tryb, int argb) { super(id, nazwa); this.tryb = domTryb = tryb; this.argb = domArgb = argb; }
        public Kolor gdyTak(BooleanSupplier w) { gdy(w); return this; }
        /** Kolor z przezroczystością tego ustawienia. */
        public int kolor() { return kolor(0f); }
        public int kolor(float przesuniecie) {
            if (tryb == WLASNY) return argb;
            int rgb = tryb == AKCENT ? pl.licho.Styl.akcent : pl.licho.Styl.tecza(przesuniecie);
            return (argb & 0xFF000000) | (rgb & 0xFFFFFF);
        }
        @Override public JsonElement zapisz() { return new JsonPrimitive(tryb + ":" + String.format("%08X", argb)); }
        @Override public void wczytaj(JsonElement e) {
            String[] s = e.getAsString().split(":");
            int t = Integer.parseInt(s[0]);
            argb = (int) Long.parseLong(s[1], 16);
            tryb = t >= 0 && t <= 2 ? t : domTryb;
        }
        @Override public void domyslna() { tryb = domTryb; argb = domArgb; }
        @Override public boolean czyDomyslna() { return tryb == domTryb && argb == domArgb; }
    }

    public static final class Klawisz extends Opcja {
        public final int dom;
        public int v;
        public Klawisz(String id, String nazwa, int dom) { super(id, nazwa); this.dom = dom; this.v = dom; }
        @Override public JsonElement zapisz() { return new JsonPrimitive(v); }
        @Override public void wczytaj(JsonElement e) { v = e.getAsInt(); }
        @Override public void domyslna() { v = dom; }
        @Override public boolean czyDomyslna() { return v == dom; }
    }

    /** Przycisk w ustawieniach, bez zapisu. */
    public static final class Akcja extends Opcja {
        public final Runnable co;
        public Akcja(String nazwa, Runnable co) { super("", nazwa); this.co = co; }
        @Override public JsonElement zapisz() { return null; }
        @Override public void wczytaj(JsonElement e) { }
        @Override public void domyslna() { }
        @Override public boolean czyDomyslna() { return true; }
    }
}
