package pl.licho.stroj;

import java.util.ArrayList;
import java.util.List;
import pl.licho.ust.Modul;
import pl.licho.ust.Opcja;

/** Jedno miejsce na postaci (plecy, głowa, aura): co na nim jest i jak wygląda. */
public final class Ubior {
    public enum Gdzie { PLECY, GLOWA, AURA }
    public static final List<Ubior> WSZYSTKIE = new ArrayList<>();
    public final Gdzie gdzie;
    public final Modul m;
    public final Opcja.Wybor ktory;
    public final Opcja.Liczba rozm, wys, odl, obrot, tempo, jasn;
    public final Opcja.Tak blaskWl, barwaWl;
    public final Opcja.Kolor blask, barwa;
    /** Nazwy plików i numery ikon, w kolejności z menu. */
    public final String[] id;
    public final int[] ikony;
    /** Rzecz pokazywana na próbę w menu; -1 to nic. */
    public int przymierz = -1;
    /** Kiedy rzecz jest widoczna, gdy moduł jest włączony. */
    public java.util.function.BooleanSupplier kiedy = () -> true;
    public boolean ma() { return przymierz >= 0 || m.wl && kiedy.getAsBoolean(); }
    Stan stan;
    private String ma;
    /** Ruchome części jednej postaci. Każdy z party ma swoje, żeby nie wczytywać rzeczy od nowa co klatkę. */
    record Zapas(Stan stan, String ma, int przymierz) { }
    Zapas zamien(Zapas z) { Zapas t = new Zapas(stan, ma, przymierz); stan = z == null ? null : z.stan; ma = z == null ? null : z.ma; przymierz = z == null ? -1 : z.przymierz; return t; }

    /** rzeczy: nazwa w menu, plik, numer ikony i tak dalej. */
    public Ubior(Gdzie gdzie, Modul m, Object... rzeczy) {
        this.gdzie = gdzie; this.m = m;
        int n = rzeczy.length / 3;
        id = new String[n]; ikony = new int[n];
        String[] nazwy = new String[n];
        for (int i = 0; i < n; i++) { nazwy[i] = (String) rzeczy[i * 3]; id[i] = (String) rzeczy[i * 3 + 1]; ikony[i] = (Integer) rzeczy[i * 3 + 2]; }
        ktory = m.wybor("ktory", "Co nosisz", 0, nazwy);
        rozm = m.liczba("rozm", "Wielkość", 50, 170, 5, 100, "%"); wys = m.liczba("wys", "Wyżej albo niżej", -8, 8, .5, 0, " px");
        odl = m.liczba("odl", gdzie == Gdzie.PLECY ? "Odsuń od pleców" : "Do przodu albo do tyłu", -6, 6, .5, 0, " px"); obrot = m.liczba("obrot", "Pochyl", -45, 45, 5, 0, "°");
        if (gdzie == Gdzie.AURA) { odl.gdyTak(() -> false); obrot.gdyTak(() -> false); }
        tempo = m.liczba("tempo", "Szybkość ruchu", 20, 250, 10, 100, "%");
        jasn = m.liczba("jasn", "Jasność blasku", 20, 100, 5, 100, "%");
        blaskWl = m.tak("blaskwl", "Własny kolor blasku", false); blask = m.kolor("blask", "Kolor blasku", 0xFF).gdyTak(() -> blaskWl.v);
        barwaWl = m.tak("barwawl", "Przefarbuj całość", false); barwa = m.wlasny("barwa", "Barwa", 0xFF8A5CF0).gdyTak(() -> barwaWl.v);
        WSZYSTKIE.add(this);
    }
    public Ubior kolejny() { ktory.v = (ktory.v + 1) % id.length; return this; }

    /** Co teraz jest na postaci; null to nic. */
    public String co() { int i = przymierz >= 0 ? przymierz : m.wl && kiedy.getAsBoolean() ? ktory.v : -1; return i < 0 ? null : id[Math.min(i, id.length - 1)]; }
    /** Aura nie jest modelem: rysują ją światła. */
    Stan stan() {
        String co = gdzie == Gdzie.AURA ? null : co();
        if (co != ma) { ma = co; stan = co == null ? null : new Stan(Rzecz.daj(co)); }
        return stan;
    }
}
