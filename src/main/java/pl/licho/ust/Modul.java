package pl.licho.ust;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

/** Jedna funkcja klienta: włącznik i jej ustawienia. */
public class Modul {
    public enum Dzial { EFEKTY("Efekty"), HUD("HUD"), PVP("PvP"), BRONIE("Bronie"), STROJ("Postać"), GRA("Gra"), FPS("FPS"), WYGLAD("Menu i okna");
        public final String nazwa; Dzial(String n) { nazwa = n; } }

    public final String id, nazwa, opis;
    public final Dzial dzial;
    public final boolean domyslnieWl;
    /** Bez włącznika, same ustawienia (np. wygląd menu). */
    public final boolean stala;
    public final List<Opcja> opcje = new ArrayList<>();
    public final Opcja.Klawisz skrot = new Opcja.Klawisz("skrot", "Skrót", GLFW.GLFW_KEY_UNKNOWN);
    public boolean wl;
    /** Nagłówek, pod którym funkcja stoi w swoim dziale. */
    public String grupa = "";
    /** Dział, w którym gracz znajdzie funkcję, i jej miejsce pod nagłówkiem. */
    public Dzial miejsce;
    public int kolej;
    public boolean ulubiona;
    /** Funkcja, której jeszcze nie da się użyć, nie stoi w menu. */
    public java.util.function.BooleanSupplier widac = () -> true;
    /** Stan podświetlenia w menu, 0..1. */
    public float najazd;
    /** Wywoływane po każdej zmianie włącznika albo ustawień. */
    public Runnable poZmianie = () -> { };
    final String szukane;
    private final String uproszczona, poAng;

    public Modul(Dzial dzial, String id, String nazwa, boolean wl, String opis, String slowa) {
        this(dzial, id, nazwa, wl, false, opis, slowa);
    }
    public Modul(Dzial dzial, String id, String nazwa, boolean wl, boolean stala, String opis, String slowa) {
        this.dzial = miejsce = dzial; uproszczona = Moduly.uprosc(nazwa); poAng = Moduly.uprosc(pl.licho.Jezyk.poAngielsku(nazwa)); this.id = id; this.nazwa = nazwa; this.opis = opis; this.wl = domyslnieWl = wl; this.stala = stala;
        this.szukane = Moduly.uprosc(nazwa + " " + opis + " " + slowa + " " + pl.licho.Jezyk.poAngielsku(nazwa) + " " + pl.licho.Jezyk.poAngielsku(opis));
        Moduly.WSZYSTKIE.add(this);
    }
    <T extends Opcja> T dodaj(T o) { opcje.add(o); return o; }

    public Opcja.Liczba liczba(String id, String n, double min, double max, double krok, double dom, String jedn) { return dodaj(new Opcja.Liczba(id, n, min, max, krok, dom, jedn)); }
    public Opcja.Nazwa nazwa(String id, String n, String dom) { return dodaj(new Opcja.Nazwa(id, n, dom)); }
    public Opcja.Tak tak(String id, String n, boolean dom) { return dodaj(new Opcja.Tak(id, n, dom)); }
    public Opcja.Wybor wybor(String id, String n, int dom, String... w) { return dodaj(new Opcja.Wybor(id, n, dom, w)); }
    public Opcja.Kolor kolor(String id, String n, int krycie) { return dodaj(new Opcja.Kolor(id, n, Opcja.Kolor.AKCENT, krycie << 24 | 0xF2CB2E)); }
    public Opcja.Kolor wlasny(String id, String n, int argb) { return dodaj(new Opcja.Kolor(id, n, Opcja.Kolor.WLASNY, argb)); }
    public Opcja.Klawisz klawisz(String id, String n, int dom) { return dodaj(new Opcja.Klawisz(id, n, dom)); }
    public void akcja(String n, Runnable r) { dodaj(new Opcja.Akcja(n, r)); }

    public void przelacz() { ustaw(!wl); }
    public void ustaw(boolean w) { if (stala) return; wl = w; poZmianie.run(); Konfig.zmieniono(); }
    public void domyslne() { for (Opcja o : opcje) o.domyslna(); skrot.domyslna(); poZmianie.run(); Konfig.zmieniono(); }
    public boolean zmieniony() { for (Opcja o : opcje) if (!(o instanceof Opcja.Schowek) && !o.czyDomyslna()) return true; return !skrot.czyDomyslna(); }
    /** Jak dobrze funkcja pasuje do szukanego słowa: 0 to nazwa od początku, 3 to samo ustawienie w środku, -1 nic. */
    public int trafnosc(String q) {
        if (uproszczona.startsWith(q) || poAng.startsWith(q)) return 0;
        if (uproszczona.contains(q) || poAng.contains(q)) return 1;
        if (szukane.contains(q)) return 2;
        if (q.length() > 2) for (Opcja o : opcje) if (Moduly.uprosc(o.nazwa).contains(q)) return 3;
        return -1;
    }
}
