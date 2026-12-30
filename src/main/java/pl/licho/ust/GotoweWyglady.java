package pl.licho.ust;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Całe wyglądy postaci na jeden klik. Pierwsze użycie zapamiętuje to, co było. */
public final class GotoweWyglady {
    public static final String[] NAZWY = {"Topielec", "Biała Dama", "Karciarz", "Żar", "Pustka", "Licho"};
    public static final String[] OPISY = {"Światło pod wodą, kometa wokół głowy, poroże i niebo Toń.", "Duch ze skrzydłami z promieni, aureolą i srebrną burzą na niebie.", "Karty krążą wokół Ciebie, a pokonany dostaje ostatnie rozdanie.", "Skóra z lawy, diabelskie rogi i ogień za plecami.", "Czarna dziura na pelerynie, na niebie i w finisherze.", "Smoła z oczami, złoty brzeg, gałęzie i wielkie oko za plecami."};
    public static final int[][] BARWY = {{0x19DCCB, 0xE6FFFF}, {0xF8FAFF, 0xAABBD4}, {0x980E27, 0xFFF0D5}, {0xFF521B, 0xFFE478}, {0x100B20, 0xA473FF}, {0x14110A, 0xF2CB2E}};
    private static final Modul[] RUSZA = {Moduly.SKORA, Moduly.BRZEG, Moduly.POWIDOK, Moduly.KRAZY, Moduly.PROMIENIE, Moduly.AUREOLA, Moduly.ZLEOKO, Moduly.ROZPAD, Moduly.ROGI, Moduly.PELERYNA, Moduly.SLAD, Moduly.KREGI, Moduly.FINISHER, Moduly.NIEBO, Moduly.CZAPKA.m, Moduly.SKRZYDLA.m, Moduly.ELYTRA.m, Moduly.ZWIERZ.m};
    private GotoweWyglady() { }

    private static void kol(Opcja.Kolor k, int rgb) { k.tryb = Opcja.Kolor.WLASNY; k.argb = k.argb & 0xFF000000 | rgb & 0xFFFFFF; }
    private static void kol(Opcja.Kolor a, int x, Opcja.Kolor b, int y) { kol(a, x); kol(b, y); }
    public static boolean mozeCofnac() { return !Moduly.WYGLADY_PRZED.v.isEmpty(); }
    public static int teraz() { return Moduly.WYGLADY_KTORY.v.isEmpty() ? -1 : Integer.parseInt(Moduly.WYGLADY_KTORY.v); }

    public static void zestaw(int n) {
        if (!mozeCofnac()) { JsonObject j = new JsonObject(); for (Modul m : RUSZA) j.add(m.id, Konfig.zModulu(m)); Moduly.WYGLADY_PRZED.v = j.toString(); }
        else wczytaj(JsonParser.parseString(Moduly.WYGLADY_PRZED.v).getAsJsonObject()); // każdy zestaw zaczyna od Twoich ustawień
        int a = BARWY[n][0], b = BARWY[n][1];
        for (Modul m : new Modul[]{Moduly.SKORA, Moduly.BRZEG, Moduly.POWIDOK, Moduly.KRAZY, Moduly.PROMIENIE, Moduly.AUREOLA, Moduly.ZLEOKO, Moduly.ROZPAD, Moduly.ROGI, Moduly.CZAPKA.m, Moduly.SKRZYDLA.m}) { if (m != Moduly.CZAPKA.m && m != Moduly.SKRZYDLA.m) m.domyslne(); m.wl = false; }
        for (Modul m : new Modul[]{Moduly.BRZEG, Moduly.PELERYNA, Moduly.FINISHER, Moduly.NIEBO, Moduly.SLAD, Moduly.KREGI}) m.wl = true;
        kol(Moduly.BRZEG_KOL, b, Moduly.BRZEG_KOL2, n == 4 || n == 5 ? b : a);
        kol(Moduly.SLAD_KOL, n == 4 || n == 5 ? b : a); kol(Moduly.KREGI_KOL, n == 4 || n == 5 ? b : a);
        Moduly.PEL_ODCIEN.v = 0; Moduly.NIEBO_KIEDY.v = 0;
        switch (n) {
            case 0 -> {
                Moduly.SKORA.wl = Moduly.KRAZY.wl = Moduly.ROGI.wl = true; Moduly.SKORA_MAT.v = 0; Moduly.SKORA_KOL_WL.v = true; kol(Moduly.SKORA_KOL, a, Moduly.SKORA_KOL2, b); Moduly.BRZEG_STYL.v = 2;
                Moduly.KRAZY_CO.v = 0; kol(Moduly.KRAZY_KOL, a); Moduly.ROGI_KSZT.v = 1; kol(Moduly.ROGI_KOL, a); Moduly.PEL_WZOR.v = 3; Moduly.NIEBO_KTORE.v = 12; Moduly.FIN_STYL.v = 6; Moduly.SLAD_KSZT.v = 2; Moduly.KREGI_STYL.v = 2;
            }
            case 1 -> {
                Moduly.SKORA.wl = Moduly.PROMIENIE.wl = Moduly.AUREOLA.wl = Moduly.ROZPAD.wl = true; Moduly.SKORA_MAT.v = 6; Moduly.SKORA_SILA.v = 60; Moduly.SKORA_KOL_WL.v = true; kol(Moduly.SKORA_KOL, a, Moduly.SKORA_KOL2, b);
                Moduly.PROM_STYL.v = 0; kol(Moduly.PROM_KOL, 0xFFFFFF, Moduly.PROM_KOL2, b); Moduly.AUR_STYL.v = 0; kol(Moduly.AUR_KOL, 0xFFFFFF); Moduly.ROZP_CO.v = 1; kol(Moduly.ROZP_KOL, 0xFFFFFF, Moduly.ROZP_KOL2, b); Moduly.PEL_WZOR.v = 1; Moduly.NIEBO_KTORE.v = 13; Moduly.FIN_STYL.v = 9; Moduly.SLAD_KSZT.v = 7; Moduly.KREGI_STYL.v = 6;
            }
            case 2 -> { Moduly.KRAZY.wl = true; Moduly.KRAZY_CO.v = 5; Moduly.KRAZY_ILE.v = 8; kol(Moduly.KRAZY_KOL, a); Moduly.BRZEG_STYL.v = 0; Moduly.PEL_WZOR.v = 7; Moduly.PEL_ODCIEN.v = -40; Moduly.NIEBO_KTORE.v = 6; Moduly.FIN_STYL.v = 1; Moduly.SLAD_KSZT.v = 1; Moduly.KREGI_STYL.v = 0; }
            case 3 -> { Moduly.SKORA.wl = Moduly.ROGI.wl = true; Moduly.SKORA_MAT.v = 2; Moduly.BRZEG_STYL.v = 3; Moduly.ROGI_KSZT.v = 3; kol(Moduly.ROGI_KOL, a); Moduly.PEL_WZOR.v = 6; Moduly.NIEBO_KTORE.v = 5; Moduly.FIN_STYL.v = 4; Moduly.SLAD_KSZT.v = 6; Moduly.KREGI_STYL.v = 4; }
            case 4 -> {
                Moduly.SKORA.wl = Moduly.AUREOLA.wl = Moduly.PROMIENIE.wl = true; Moduly.SKORA_MAT.v = 11; Moduly.SKORA_KOL_WL.v = true; kol(Moduly.SKORA_KOL, a, Moduly.SKORA_KOL2, b); Moduly.AUR_STYL.v = 4; Moduly.AUR_GDZIE.v = 1; kol(Moduly.AUR_KOL, b);
                Moduly.PROM_STYL.v = 5; kol(Moduly.PROM_KOL, b, Moduly.PROM_KOL2, 0x5A2CD0); Moduly.PEL_WZOR.v = 0; Moduly.NIEBO_KTORE.v = 10; Moduly.FIN_STYL.v = 5; Moduly.SLAD_KSZT.v = 5; Moduly.KREGI_STYL.v = 3;
            }
            default -> { Moduly.SKORA.wl = Moduly.ROGI.wl = Moduly.ZLEOKO.wl = true; Moduly.SKORA_MAT.v = 8; Moduly.BRZEG_STYL.v = 1; Moduly.ROGI_KSZT.v = 0; kol(Moduly.ROGI_KOL, b); kol(Moduly.ZOK_KOL, b); Moduly.PEL_WZOR.v = 7; Moduly.NIEBO_KTORE.v = 9; Moduly.FIN_STYL.v = 0; Moduly.SLAD_KSZT.v = 8; Moduly.KREGI_STYL.v = 1; }
        }
        Moduly.WYGLADY_KTORY.v = "" + n;
        for (Modul m : RUSZA) m.poZmianie.run();
        Konfig.zmieniono();
    }
    private static void wczytaj(JsonObject j) { for (Modul m : RUSZA) if (j.get(m.id) instanceof JsonObject o) { m.domyslne(); Konfig.doModulu(m, o); } }
    public static void cofnij() {
        if (!mozeCofnac()) return;
        wczytaj(JsonParser.parseString(Moduly.WYGLADY_PRZED.v).getAsJsonObject());
        Moduly.WYGLADY_PRZED.v = Moduly.WYGLADY_KTORY.v = "";
        for (Modul m : RUSZA) m.poZmianie.run();
        Konfig.zmieniono();
    }
}
