package pl.licho.bron;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CompletableFuture;

/** Jedna broń do wyboru: model, ruchy i nazwa. Model wczytuje się dopiero, gdy ktoś ją wybierze. */
public final class Bron {
    public final String id, nazwa;
    final Ruch.Zestaw ruchy;
    private Model model;
    private Lekki lekki;
    /** Zwykła rzecz z gry zamiast dużego modelu; barwa mówi, czy bierze kolor z menu, a rodzaj, który to kolor. */
    final boolean mini, barwa;
    final int rodzaj;
    private Bron(String id, String nazwa, Ruch.Zestaw ruchy) { this.id = id; this.nazwa = nazwa; this.ruchy = ruchy; mini = barwa = false; rodzaj = -1; }
    Bron(String tekstura, int rodzaj, Ruch.Zestaw ruchy, boolean barwa) { id = tekstura; nazwa = Kolorki.RODZAJE[rodzaj].nazwa(); this.rodzaj = rodzaj; this.ruchy = ruchy; mini = true; this.barwa = barwa; }

    /** Klatki ruchomego obrazka. Pierwszą jest ta rzecz, resztę wczytuje w tle i dopiero wtedy zaczyna ruszać. */
    private Bron[] klatki;
    private int czas;
    private boolean klatka, komplet;
    static Bron zeWzoru(Kolorki.Wzor w, int rodzaj, Ruch.Zestaw z) {
        Bron b = new Bron("wz/" + w.id() + "#0", rodzaj, z, false);
        if (w.klatek() > 1) {
            b.klatki = new Bron[w.klatek()]; b.klatki[0] = b; b.czas = w.czas();
            for (int i = 1; i < b.klatki.length; i++) { b.klatki[i] = new Bron("wz/" + w.id() + "#" + i, rodzaj, z, false); b.klatki[i].klatka = true; }
        }
        return b;
    }
    private Bron teraz() {
        if (klatki == null) return this;
        if (!komplet) { for (int i = 1; i < klatki.length; i++) if (!klatki[i].gotowa()) return this; komplet = true; }
        return klatki[(int) (pl.licho.Zegar.ms() / 50 / czas % klatki.length)];
    }

    private CompletableFuture<Model.Dane> dane;
    private static final ExecutorService WTLE = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Licho: bronie"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
    /** Na karcie zostają najwyżej trzy bronie, od najdawniej używanej. */
    private static final int ILE_NA_KARCIE = 3;
    private static final java.util.ArrayDeque<Bron> DUZE = new java.util.ArrayDeque<>(), MALE = new java.util.ArrayDeque<>();
    private java.util.ArrayDeque<Bron> karta() { return mini ? MALE : DUZE; }

    /** Kolor, którym świeci zwykła rzecz. */
    volatile int swiatlo = 0xFFFFFF;
    private Kolorki.Obraz obraz() throws IOException { Kolorki.Obraz o = new Kolorki.Obraz(id, rodzaj, barwa); swiatlo = o.swiatlo; return o; }

    /** Czyta broń w tle, żeby potem jej wyjęcie nie przycięło gry. */
    /** W którym wyglądzie broń jest teraz wczytana. Zmiana w menu wczytuje ją od nowa. */
    private boolean piksele;
    private boolean zPikseli() {
        boolean p = !mini && Piksele.wl() && Piksele.rzecz(id) != null;
        if (p != piksele) { if (model != null || dane != null || lekki != null) zwolnij(); piksele = p; }
        return p;
    }
    void przygotuj() { if (zPikseli()) { if (model == null && dane == null) dane = CompletableFuture.completedFuture(new Model.Dane(Piksele.rzecz(id))); } else if (model == null && dane == null && !zepsuta) dane = CompletableFuture.supplyAsync(() -> { try { return mini ? new Model.Dane(obraz()) : new Model.Dane(id); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }, WTLE); }
    void porzuc() { if (dane != null) { dane.thenAccept(Model.Dane::zwolnij); dane = null; } }
    /** Oddaje pamięć karty. Klatka, która jeszcze używa modelu, zdąży się skończyć. */
    private static final java.util.ArrayList<Model> ODPADY = new java.util.ArrayList<>();
    void zwolnij() { if (klatki != null) { komplet = false; for (int i = 1; i < klatki.length; i++) klatki[i].zwolnij(); } porzuc(); karta().remove(this); if (model != null) { ODPADY.add(model); model = null; } if (lekki != null) { lekki.zwolnij(); lekki = null; } }
    static void sprzatnij() { if (!ODPADY.isEmpty()) { for (Model m : ODPADY) m.zamknij(); ODPADY.clear(); } }
    public boolean gotowa() {
        zPikseli();
        if (model != null) return model.dalej();
        przygotuj();
        if (!zepsuta && dane.isDone()) wgraj();
        return piksele && model != null && model.dalej();
    }
    Model model() {
        Bron t = teraz();
        if (t != this) return t.model();
        zPikseli();
        if (model != null) { if (klatka) return model; if (karta().peekLast() != this) { karta().remove(this); karta().addLast(this); } while (!model.dalej()) { } return model; }
        if (zepsuta) return null;
        przygotuj();
        wgraj();
        if (model != null) while (!model.dalej()) { }
        return model;
    }
    /** Pusty albo uszkodzony obrazek z paczki. Taką rzecz rysuje gra. */
    boolean zepsuta;
    private void zepsuj(Exception e) { zepsuta = true; org.slf4j.LoggerFactory.getLogger("licho").warn("Zostawiam grze: {} ({})", id, e.toString()); }
    private void wgraj() {
        Model.Dane d = null;
        try { d = dane.get(); model = new Model(d); } catch (Exception e) { if (d != null) d.zwolnij(); zepsuj(e); }
        dane = null;
        if (klatka || model == null) return;
        karta().addLast(this);
        if (karta().size() > (mini ? 6 : ILE_NA_KARCIE)) { Bron b = karta().removeFirst(); b.model.zamknij(); b.model = null; }
    }
    Lekki lekki() { Bron t = teraz(); if (t != this) return t.lekki(); if (zPikseli()) return lekki == null ? lekki = new Lekki(Piksele.rzecz(id)) : lekki; if (lekki == null && !zepsuta) try { lekki = mini ? new Lekki(id, obraz(), barwa) : Lekki.wczytaj(id); } catch (IOException | RuntimeException e) { zepsuj(e); } return lekki; }
    public float trwa(String ruch) { return ruchy.ruch(ruch).dl; }
    public int ciosow() { return ruchy.ciosy.length; }

    public static Bron[] WSZYSTKIE = new Bron[0];
    static final Map<Object, Integer> MATERIAL = new HashMap<>();

    public static void wczytaj() {
        try (InputStreamReader r = new InputStreamReader(Bron.class.getResourceAsStream("/assets/licho/bron/ruchy.json"), StandardCharsets.UTF_8)) {
            java.util.List<Bron> l = new java.util.ArrayList<>();
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonArray()) { JsonObject o = e.getAsJsonObject(); l.add(new Bron(o.get("id").getAsString(), o.get("nazwa").getAsString(), new Ruch.Zestaw(o))); }
            WSZYSTKIE = l.toArray(Bron[]::new);
        } catch (IOException e) { throw new IllegalStateException("Nie da się wczytać broni", e); }
    }
    public static int ktora(String id) { for (int i = 0; i < WSZYSTKIE.length; i++) if (WSZYSTKIE[i].id.equals(id)) return i; return 0; }
}
