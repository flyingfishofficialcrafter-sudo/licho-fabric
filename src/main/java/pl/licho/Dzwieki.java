package pl.licho;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import pl.licho.ust.Moduly;

/** Dźwięki klienta. Każdy składa się z nagrań, które gra ma u gracza; my podajemy tylko nazwę, wysokość, głośność i opóźnienie. */
public final class Dzwieki {
    /** Przy nagrywaniu filmu: tu trafia każdy dźwięk, żeby dało się go potem dograć w tym samym miejscu. */
    public interface Slad { void dzwiek(String nazwa, float wys, float glos); }
    public static Slad slad;
    private record Warstwa(Identifier id, int opoznienie) { }
    private static java.util.Map<String, Warstwa[]> wszystkie;
    private Dzwieki() { }

    private static Warstwa[] warstwy(String n) {
        if (wszystkie == null) {
            java.util.Map<String, Warstwa[]> m = new java.util.HashMap<>();
            try (var r = new java.io.InputStreamReader(Dzwieki.class.getResourceAsStream("/assets/licho/dzwieki.json"))) {
                for (var e : com.google.gson.JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
                    var l = e.getValue().getAsJsonArray(); Warstwa[] w = new Warstwa[l.size()];
                    for (int i = 0; i < w.length; i++) w[i] = new Warstwa(Styl.id(e.getKey() + "." + i), l.get(i).getAsInt());
                    m.put(e.getKey(), w);
                }
            } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
            wszystkie = m;
        }
        return wszystkie.getOrDefault(n, new Warstwa[0]);
    }
    /** Nazwy wszystkich dźwięków klienta, do sprawdzania. */
    public static java.util.Set<String> nazwy() { warstwy(""); return wszystkie.keySet(); }
    private static void graj(String n, SoundSource co, float wys, float glos) {
        if (glos <= 0) return;
        if (slad != null) { slad.dzwiek(n, wys, glos); return; }
        var s = Minecraft.getInstance().getSoundManager();
        for (Warstwa w : warstwy(n)) {
            var d = new SimpleSoundInstance(w.id, co, glos, wys, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
            if (w.opoznienie > 0) s.playDelayed(d, w.opoznienie); else s.play(d);
        }
    }
    public static void bron(String n, float wys, float glos) { graj("bron." + n, SoundSource.PLAYERS, wys, glos * Moduly.BRON_DZW.f() / 100); }
    public static void licho(String n, float wys, float glos) { if (pl.licho.ust.Studio.sound!=3) graj(n, SoundSource.UI, wys * pl.licho.ust.Studio.pitch(), glos); }
    public static void pogoda(String n, float wys, float glos) { graj(n, SoundSource.WEATHER, wys, glos); }
    /** Otwarcie menu klienta. */
    public static void powieka(boolean otwiera) { if (Moduly.MENU_DZW.v) licho(otwiera ? "otworz" : "wylacz", 1, 1); }
    public static void przelacznik(boolean wl) { if (Moduly.MENU_DZW.v) licho(wl ? "wlacz" : "wylacz", 1, 1); }
    public static void klik() { if (Moduly.MENU_DZW.v) licho("klik", 1, 1); }
    private static final String[] TRAF = {"klik", "dzwonek", "oko", "szklo", "bas", "moneta", "kapsel", "pazury"}, ZAB = {"gong", "zgniot", "akord", "ryk"}, JEDZ = {"puszka", "chrup"}, TOT = {"fala", "licho", "ryk"};
    public static void trafienie(int ktory, float glos, boolean kryt) { licho("traf." + TRAF[ktory - 1], kryt ? 1.15f : 1, glos); }
    private static void wlasny(String[] z, int ktory) { if (Moduly.DZWIEKI.wl && ktory > 0) licho(z[ktory - 1], 1, Moduly.DZW_GLOS.f() / 100); }
    public static void zabojstwo() { wlasny(ZAB, Moduly.DZW_ZAB.v); }
    public static void zjedzone() { wlasny(JEDZ, Moduly.DZW_JEDZ.v); }
    public static void totem() { wlasny(TOT, Moduly.DZW_TOT.v); }
    private static final String[] FIN = {"klap", "tasowanie", "ciach", "trzask", "grom", "wir", "pekniecie", "lap", "pyl", "platki", "chor"};
    private static int doSerca;
    /** Im mniej życia, tym szybciej bije. */
    public static void serce(net.minecraft.client.player.LocalPlayer p) {
        if (!Moduly.DZWIEKI.wl || !Moduly.DZW_SERCE.v || p.isDeadOrDying() || p.getHealth() > Moduly.DZW_PROG.v * 2 || !p.getAbilities().mayBuild && p.isSpectator() || p.isCreative()) { doSerca = 0; return; }
        if (--doSerca > 0) return;
        float u = p.getHealth() / (float) (Moduly.DZW_PROG.v * 2);
        doSerca = 11 + Math.round(12 * u); licho("serce", 1, Moduly.DZW_GLOS.f() / 100 * (1 - .35f * u));
    }
    /** Po zmianie w menu od razu słychać, co się wybrało. */
    public static void probka(pl.licho.ust.Opcja o) {
        if (o == Moduly.FIN_STYL && Moduly.FIN_STYL.v < 11) licho(FIN[Moduly.FIN_STYL.v], 1, Moduly.FIN_GLOS[Moduly.FIN_STYL.v].f() / 100);
        else if (o == Moduly.DZW_ZAB) zabojstwo(); else if (o == Moduly.DZW_JEDZ) zjedzone(); else if (o == Moduly.DZW_TOT) totem();
        else if (o == Moduly.TRAF_DZW && Moduly.TRAF_DZW.v > 0) trafienie(Moduly.TRAF_DZW.v, Moduly.TRAF_GLOS.f() / 100, false);
        else if (o == Moduly.ENE_STYL) licho(Moduly.ENE_STYL.v == 1 ? "byk" : Moduly.ENE_STYL.v == 2 ? "licho" : "pazury", 1, Moduly.ENE_GLOS.f() / 100);
    }
}
