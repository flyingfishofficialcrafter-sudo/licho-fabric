package pl.licho.ust;

import pl.licho.bron.Kolorki;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.lwjgl.glfw.GLFW;
import pl.licho.Styl;
import pl.licho.stroj.Ubior;
import pl.licho.ust.Modul.Dzial;
import pl.licho.ust.Opcja.Klawisz;
import pl.licho.ust.Opcja.Kolor;
import pl.licho.ust.Opcja.Liczba;
import pl.licho.ust.Opcja.Tak;
import pl.licho.ust.Opcja.Wybor;

/** Spis wszystkich funkcji klienta. */
public final class Moduly {
    public static final List<Modul> WSZYSTKIE = new ArrayList<>();
    /** Funkcje zmieniane w menu, najnowsza pierwsza. */
    public static final List<Modul> OSTATNIE = new ArrayList<>();
    public static void ruszony(Modul m) {
        if (!OSTATNIE.isEmpty() && OSTATNIE.getFirst() == m) return;
        OSTATNIE.remove(m); OSTATNIE.addFirst(m); if (OSTATNIE.size() > 16) OSTATNIE.removeLast();
    }
    private Moduly() { }

    public static String uprosc(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT).replace('ł', 'l'), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    // ---------------------------------------------------------------- Efekty
    public static final Modul SLAD = new Modul(Dzial.EFEKTY, "slad", "Smuga za postacią", true, "Ciągnie się za Tobą, gdy biegniesz. Dziewięć wyglądów, każdy żyje po swojemu.", "trail slad smuga ogien piorun kometa jedwab");
    public static final Wybor SLAD_KSZT = SLAD.wybor("styl", "Wygląd", 0, "Cięcie", "Tusz", "Jedwab", "Helisa", "Błyskawica", "Kometa", "Ogień", "Gwiezdny pył", "Pazury z prądem");
    public static final Liczba SLAD_CZAS = SLAD.liczba("czas", "Jak długo zostaje", .2, 3, .1, 1.1, " s"), SLAD_SZER = SLAD.liczba("szer", "Szerokość", .3, 2.5, .1, 1, "×"), SLAD_WYS = SLAD.liczba("nad", "Wysokość nad ziemią", .1, 1.8, .1, .9, ""), SLAD_JASN = SLAD.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Liczba SLAD_ILE = SLAD.liczba("wstegi", "Ile wstęg", 1, 5, 1, 3, "").gdyTak(() -> SLAD_KSZT.v == 2);
    public static final Kolor SLAD_KOL = SLAD.kolor("kolor", "Kolor", 0xFF);
    public static final Tak SLAD_KOL2_WL = SLAD.tak("kolor2wl", "Własny kolor brzegu", false);
    public static final Kolor SLAD_KOL2 = SLAD.wlasny("kolor2", "Kolor brzegu", 0xFFE0541A).gdyTak(() -> SLAD_KOL2_WL.v);
    public static final Tak SLAD_ISKRY = SLAD.tak("iskry", "Sypią się iskry", true), SLAD_BIEG = SLAD.tak("bieg", "Tylko w biegu i w locie", false), SLAD_1OS = SLAD.tak("oczy", "Widoczna z własnych oczu", true);

    public static final Modul KREGI = new Modul(Dzial.EFEKTY, "kregi", "Krąg przy skoku", true, "Rozchodzi się po ziemi i układa na schodkach i zboczach.", "jump circle skok ladowanie runy oko");
    public static final Wybor KREGI_STYL = KREGI.wybor("styl", "Wygląd", 0, "Nacięcie", "Źrenica", "Fala", "Runy", "Rozłam", "Podmuch", "Kwiat", "Piksele");
    public static final Liczba KREGI_ROZM = KREGI.liczba("rozm", "Wielkość", .5, 5, .1, 2, ""), KREGI_CZAS = KREGI.liczba("czas", "Czas", .3, 3, .1, 1.3, " s"), KREGI_JASN = KREGI.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Tak KREGI_SKOK = KREGI.tak("skok", "Przy skoku", true), KREGI_LAD = KREGI.tak("lad", "Przy lądowaniu", true), KREGI_SILA = KREGI.tak("sila", "Większy po dużym upadku", true), KREGI_PYL = KREGI.tak("pyl", "Sypią się iskry", true), KREGI_SCIANA = KREGI.tak("sciana", "Światło w górę", false);
    public static final Liczba KREGI_SCIANA_WYS = KREGI.liczba("scianawys", "Wysokość światła", .3, 3, .1, 1, "").gdyTak(() -> KREGI_SCIANA.v);
    public static final Kolor KREGI_KOL = KREGI.kolor("kolor", "Kolor", 0xFF);
    public static final Tak KREGI_KOL2_WL = KREGI.tak("kolor2wl", "Własny kolor brzegu", false);
    public static final Kolor KREGI_KOL2 = KREGI.wlasny("kolor2", "Kolor brzegu", 0xFFE0541A).gdyTak(() -> KREGI_KOL2_WL.v);

    public static final Modul BLYSK = new Modul(Dzial.EFEKTY, "blysk", "Błysk trafienia", true, "Krótki błysk w miejscu, w które trafisz. Pokazuje się dopiero, gdy cios wejdzie.", "hit effect trafienie slash");
    public static final Wybor BLYSK_STYL = BLYSK.wybor("styl", "Wygląd", 0, "Cięcie", "Rozbłysk", "Gwiazdki", "Wszystko naraz");
    public static final Liczba BLYSK_ROZM = BLYSK.liczba("rozm", "Wielkość", .3, 2.5, .1, 1, "×"), BLYSK_CZAS = BLYSK.liczba("czas", "Czas", .1, 1, .05, .35, " s"), BLYSK_JASN = BLYSK.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Kolor BLYSK_KOL = BLYSK.kolor("kolor", "Kolor", 0xFF);
    public static final Tak BLYSK_KOL2_WL = BLYSK.tak("kolor2wl", "Własny kolor brzegu", false);
    public static final Kolor BLYSK_KOL2 = BLYSK.wlasny("kolor2", "Kolor brzegu", 0xFFE0541A).gdyTak(() -> BLYSK_KOL2_WL.v);

    public static final Modul ENERGIA = new Modul(Dzial.EFEKTY, "energia", "Energetyk", true, "Przy trafieniu wybija się znak, a w biegu ładujesz się prądem i wypalasz ślady.", "energy drink monster redbull puszka pazury byk logo bieg prad");
    public static final Wybor ENE_STYL = ENERGIA.wybor("styl", "Znak", 0, "Pazury", "Byk", "Licho", "Na zmianę");
    public static final Tak ENE_CIOS = ENERGIA.tak("cios", "Znak przy trafieniu", true);
    public static final Wybor ENE_KIEDY = ENERGIA.wybor("kiedy", "Przy którym trafieniu", 0, "Krytyk", "Co trzecie z rzędu", "Każde").gdyTak(() -> ENE_CIOS.v);
    public static final Liczba ENE_ROZM = ENERGIA.liczba("rozm", "Wielkość znaku", .4, 2, .1, 1, "×"), ENE_CZAS = ENERGIA.liczba("czas", "Czas znaku", .3, 1.5, .05, .75, " s").gdyTak(() -> ENE_CIOS.v);
    public static final Tak ENE_BIEG = ENERGIA.tak("bieg", "Ładowanie w biegu", true);
    public static final Liczba ENE_LADUJ = ENERGIA.liczba("laduj", "Ile trzeba biec", .5, 5, .5, 1.5, " s").gdyTak(() -> ENE_BIEG.v);
    public static final Tak ENE_SMUGA = ENERGIA.tak("smugaBieg", "Zastąp smugę pazurami po naładowaniu", false).gdyTak(() -> ENE_BIEG.v), ENE_ODCISK = ENERGIA.tak("odcisk", "Znaki wypalone w ziemi", true).gdyTak(() -> ENE_BIEG.v), ENE_START = ENERGIA.tak("start", "Dźwięk naładowania", true).gdyTak(() -> ENE_BIEG.v);
    public static final Liczba ENE_CO = ENERGIA.liczba("co", "Co ile kratek znak", 3, 20, 1, 7, "").gdyTak(() -> ENE_BIEG.v && ENE_ODCISK.v), ENE_ZOSTAJE = ENERGIA.liczba("zostaje", "Jak długo zostaje", .5, 5, .5, 2, " s").gdyTak(() -> ENE_BIEG.v && ENE_ODCISK.v);
    public static final Kolor ENE_KOL = ENERGIA.kolor("kolor", "Kolor", 0xFF);
    public static final Tak ENE_KOL2_WL = ENERGIA.tak("kolor2wl", "Własny kolor brzegu", false);
    public static final Kolor ENE_KOL2 = ENERGIA.wlasny("kolor2", "Kolor brzegu", 0xFFE0541A).gdyTak(() -> ENE_KOL2_WL.v);
    public static final Liczba ENE_GLOS = ENERGIA.liczba("glos", "Głośność", 0, 100, 5, 60, "%");

    public static final Modul CZASTKI = new Modul(Dzial.EFEKTY, "czastki", "Cząstki trafienia", true, "Rozsypują się z miejsca, w które uderzysz.", "hit particles krew iskry");
    public static final Wybor CZASTKI_KSZT = CZASTKI.wybor("wyglad", "Wygląd", 0, "Świecące iskry", "Kostki", "Oczy", "Gwiazdy", "Serca");
    public static final Liczba CZASTKI_ILE = CZASTKI.liczba("ile", "Ilość", 4, 60, 1, 22, ""), CZASTKI_ROZM = CZASTKI.liczba("rozm", "Wielkość", .5, 3, .1, 1, "×"), CZASTKI_CZAS = CZASTKI.liczba("czas", "Czas", .3, 3, .1, .9, " s"), CZASTKI_SILA = CZASTKI.liczba("sila", "Rozrzut", .2, 2, .1, 1, "×");
    public static final Tak CZASTKI_GRAW = CZASTKI.tak("graw", "Spadają na ziemię", true), CZASTKI_KRYT = CZASTKI.tak("kryt", "Dwa razy więcej przy krytyku", true);
    public static final Kolor CZASTKI_KOL = CZASTKI.kolor("kolor", "Kolor", 0xFF);

    public static final Modul OKO = new Modul(Dzial.EFEKTY, "oko", "Oko po zabójstwie", false, "Nad miejscem walki otwiera się oko Licha i patrzy na Ciebie. Działa, gdy wyłączysz Finisher.", "kill effect");
    public static final Liczba OKO_ROZM = OKO.liczba("rozm", "Wielkość", .5, 4, .1, 1.2, ""), OKO_CZAS = OKO.liczba("czas", "Czas", 1, 6, .1, 1.8, " s"), OKO_WYS = OKO.liczba("wys", "Wysokość nad ziemią", .5, 5, .1, 2.6, "");
    public static final Tak OKO_ROZSYP = OKO.tak("rozsyp", "Ciało rozsypuje się w piksele", true), OKO_GRACZE = OKO.tak("gracze", "Tylko po zabiciu gracza", false);
    public static final Kolor OKO_KOL = OKO.kolor("kolor", "Kolor", 0xFF);

    public static final Modul ZNACZNIK = new Modul(Dzial.EFEKTY, "znacznik", "Znacznik celu", true, "Krąży wokół tego, kogo ostatnio trafiłeś. Nie widać go przez ściany.", "target esp cel");
    public static final Wybor ZNACZNIK_STYL = ZNACZNIK.wybor("wyglad", "Wygląd", 0, "Krąg na ziemi", "Pierścień", "Oczy", "Iskry");
    public static final Liczba ZNACZNIK_CZAS = ZNACZNIK.liczba("czas", "Znika po", 1, 10, .5, 3, " s"), ZNACZNIK_SZYB = ZNACZNIK.liczba("szyb", "Szybkość", .2, 3, .1, 1, "×");
    public static final Kolor ZNACZNIK_KOL = ZNACZNIK.kolor("kolor", "Kolor", 0xE0);

    // ---------------------------------------------------------------- Efekty na postaci
    public static final Modul WYGLADY = new Modul(Dzial.EFEKTY, "wyglady", "Gotowe wyglądy postaci", true, true, "Jeden klik ubiera Twoją postać w cały zestaw efektów. Efekty postaci widzisz tylko Ty, z kamery za plecami (F5).", "preset zestaw topielec karciarz pustka zar biala dama visuals wizualne postac");
    public static final Tak POST_WALKA = WYGLADY.tak("walka", "Schowaj efekty postaci, gdy walczysz", false);
    static final Opcja.Schowek WYGLADY_PRZED = WYGLADY.dodaj(new Opcja.Schowek("przed")), WYGLADY_KTORY = WYGLADY.dodaj(new Opcja.Schowek("ktory"));

    private static final String[] MATERIALY = {"Blask wody", "Zorza", "Lawa", "Galaktyka", "Lód", "Płynne złoto", "Duch", "Hologram", "Smoła z oczami", "Burza", "Ogień", "Cień"};
    public static final Modul SKORA = new Modul(Dzial.EFEKTY, "skora", "Postać z energii", false, "Cała postać razem ze zbroją zamienia się w ruchomy materiał: światło pod wodą, lawę, galaktykę albo smołę z oczami.", "chams skin energia aura kaustyka woda lawa lod duch hologram character body");
    public static final Wybor SKORA_MAT = SKORA.wybor("mat", "Materiał", 0, MATERIALY);
    public static final Liczba SKORA_SILA = SKORA.liczba("sila", "Jak mocno zakrywa skórkę", 10, 100, 5, 100, "%"), SKORA_SKALA = SKORA.liczba("skala", "Wielkość wzoru", 50, 250, 10, 100, "%"), SKORA_TEMPO = SKORA.liczba("tempo", "Szybkość", 0, 300, 10, 100, "%"), SKORA_CIEN = SKORA.liczba("cien", "Cienie na bokach", 0, 100, 5, 35, "%");
    public static final Tak SKORA_ZBROJA = SKORA.tak("zbroja", "Zbroja i peleryna też", true), SKORA_KOL_WL = SKORA.tak("kolorwl", "Własne kolory", false);
    public static final Kolor SKORA_KOL = SKORA.kolor("kolor", "Kolor", 0xFF).gdyTak(() -> SKORA_KOL_WL.v), SKORA_KOL2 = SKORA.wlasny("kolor2", "Drugi kolor", 0xFFFFFFFF).gdyTak(() -> SKORA_KOL_WL.v);

    public static final Modul BRZEG = new Modul(Dzial.EFEKTY, "brzeg", "Świecący brzeg", false, "Jasna linia i poświata wokół całej Twojej postaci.", "outline glow obrys poswiata kontur aura");
    public static final Wybor BRZEG_STYL = BRZEG.wybor("styl", "Wygląd", 0, "Spokojny", "Oddycha", "Płynące światło", "Płomienie", "Prąd");
    public static final Tak BRZEG_LINIA = BRZEG.tak("linia", "Ostra linia", true);
    public static final Liczba BRZEG_GRUB = BRZEG.liczba("grub", "Grubość linii", 1, 8, .5, 2.5, " px").gdyTak(() -> BRZEG_LINIA.v), BRZEG_POSW = BRZEG.liczba("posw", "Poświata", 0, 200, 5, 100, "%");
    public static final Kolor BRZEG_KOL = BRZEG.wlasny("kolor", "Kolor linii", 0xFFFFFFFF), BRZEG_KOL2 = BRZEG.kolor("kolor2", "Kolor poświaty", 0xFF);

    public static final Modul POWIDOK = new Modul(Dzial.EFEKTY, "powidok", "Powidoki", false, "Gdy się ruszasz, zostają po Tobie świecące kopie w tej samej pozie.", "afterimage klony duchy ghost trail kopie cien");
    public static final Wybor POW_STYL = POWIDOK.wybor("styl", "Wygląd", 0, "Gasną od nóg", "Unoszą się", "Kruszą się", "Cień Licha idzie za Tobą"), POW_MAT = POWIDOK.wybor("mat", "Materiał", 6, MATERIALY).gdyTak(() -> POW_STYL.v < 3);
    public static final Liczba POW_ILE = POWIDOK.liczba("ile", "Ile kopii", 1, 8, 1, 3, "").gdyTak(() -> POW_STYL.v < 3), POW_CO = POWIDOK.liczba("co", "Co ile nowa", .04, .4, .02, .12, " s").gdyTak(() -> POW_STYL.v < 3), POW_CZAS = POWIDOK.liczba("czas", "Jak długo zostaje", .2, 2, .05, .5, " s").gdyTak(() -> POW_STYL.v < 3), POW_OP = POWIDOK.liczba("op", "Spóźnienie cienia", .1, .6, .05, .2, " s").gdyTak(() -> POW_STYL.v == 3), POW_MOC = POWIDOK.liczba("moc", "Widoczność", 10, 100, 5, 75, "%");
    public static final Tak POW_BIEG = POWIDOK.tak("bieg", "Tylko w biegu i w locie", false), POW_KOL_WL = POWIDOK.tak("kolorwl", "Własne kolory", false);
    public static final Kolor POW_KOL = POWIDOK.kolor("kolor", "Kolor", 0xFF).gdyTak(() -> POW_KOL_WL.v), POW_KOL2 = POWIDOK.wlasny("kolor2", "Drugi kolor", 0xFFFFFFFF).gdyTak(() -> POW_KOL_WL.v);

    public static final Modul KRAZY = new Modul(Dzial.EFEKTY, "krazy", "Krążą wokół Ciebie", false, "Kometa, duszki, oczy albo karty latają po okręgu wokół postaci.", "orbit orbita kometa duszki karty krysztaly oczy kule");
    public static final Wybor KRAZY_CO = KRAZY.wybor("co", "Co krąży", 0, "Kometa", "Błędne ogniki", "Duszki", "Oczy Licha", "Kryształy", "Karty do gry", "Pas gwiazd");
    public static final Liczba KRAZY_ILE = KRAZY.liczba("ile", "Ile", 1, 12, 1, 1, ""), KRAZY_TEMPO = KRAZY.liczba("tempo", "Szybkość", 10, 300, 10, 100, "%"), KRAZY_PROM = KRAZY.liczba("prom", "Jak daleko", .4, 2.5, .05, .8, ""), KRAZY_WYS = KRAZY.liczba("wys", "Wysokość", 0, 2.6, .1, 1.6, ""), KRAZY_KAT = KRAZY.liczba("kat", "Pochylenie", 0, 80, 5, 25, "°"), KRAZY_ROZM = KRAZY.liczba("rozm", "Wielkość", 40, 250, 10, 100, "%"), KRAZY_OGON = KRAZY.liczba("ogon", "Długość ogona", .2, 4, .1, 2.2, "").gdyTak(() -> KRAZY_CO.v < 2 || KRAZY_CO.v == 6);
    public static final Kolor KRAZY_KOL = KRAZY.kolor("kolor", "Kolor", 0xFF);
    public static final Tak KRAZY_KOL2_WL = KRAZY.tak("kolor2wl", "Własny drugi kolor", false);
    public static final Kolor KRAZY_KOL2 = KRAZY.wlasny("kolor2", "Drugi kolor", 0xFFE0541A).gdyTak(() -> KRAZY_KOL2_WL.v);
    public static final Tak KRAZY_OCZY = KRAZY.tak("oczy", "Widoczne z własnych oczu", false);

    public static final Modul PROMIENIE = new Modul(Dzial.EFEKTY, "promienie", "Skrzydła ze światła", false, "Wielkie skrzydła z samych promieni. W biegu składają się do tyłu, a przy lądowaniu się rozkładają.", "wings light skrzydla promienie aniol nietoperz karty ostrza");
    public static final Wybor PROM_STYL = PROMIENIE.wybor("styl", "Wygląd", 0, "Promienie", "Nietoperz", "Płomienie", "Ostrza", "Karty do gry", "Pędzące światło");
    public static final Liczba PROM_ROZM = PROMIENIE.liczba("rozm", "Rozpiętość", 40, 180, 5, 100, "%"), PROM_ILE = PROMIENIE.liczba("ile", "Ile promieni", 5, 24, 1, 15, "").gdyTak(() -> PROM_STYL.v != 1), PROM_TEMPO = PROMIENIE.liczba("tempo", "Szybkość machania", 0, 300, 10, 100, "%"), PROM_JASN = PROMIENIE.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Kolor PROM_KOL = PROMIENIE.wlasny("kolor", "Kolor", 0xFFFFFFFF);
    public static final Kolor PROM_KOL2 = PROMIENIE.kolor("kolor2", "Kolor końców", 0xFF);
    public static final Tak PROM_ISKRY = PROMIENIE.tak("iskry", "Sypią się z nich iskry", true);

    public static final Modul AUREOLA = new Modul(Dzial.EFEKTY, "aureola", "Świetlna aureola", false, "Światło nad głową albo za nią: krąg, korona cierni, znaki Licha, zaćmienie.", "halo krag korona zacmienie glowa");
    public static final Wybor AUR_STYL = AUREOLA.wybor("styl", "Wygląd", 0, "Krąg", "Korona cierni", "Znaki Licha", "Pęknięta", "Zaćmienie", "Promienie"), AUR_GDZIE = AUREOLA.wybor("gdzie", "Gdzie", 0, "Nad głową", "Za głową");
    public static final Liczba AUR_ROZM = AUREOLA.liczba("rozm", "Wielkość", 40, 250, 10, 100, "%"), AUR_WYS = AUREOLA.liczba("wys", "Wysokość", -.3, .8, .05, .2, ""), AUR_TEMPO = AUREOLA.liczba("tempo", "Szybkość obrotu", 0, 300, 10, 100, "%"), AUR_JASN = AUREOLA.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Kolor AUR_KOL = AUREOLA.kolor("kolor", "Kolor", 0xFF);
    public static final Tak AUR_KOL2_WL = AUREOLA.tak("kolor2wl", "Własny drugi kolor", false);
    public static final Kolor AUR_KOL2 = AUREOLA.wlasny("kolor2", "Drugi kolor", 0xFFE0541A).gdyTak(() -> AUR_KOL2_WL.v);

    public static final Modul ZLEOKO = new Modul(Dzial.EFEKTY, "zleoko", "Złe oko za plecami", false, "Gdy się rozpędzisz, za Tobą otwiera się wielkie oko Licha i rozgląda się na boki.", "evil eye oko plecy sprint");
    public static final Wybor ZOK_KIEDY = ZLEOKO.wybor("kiedy", "Kiedy", 0, "W biegu i w locie", "Zawsze");
    public static final Liczba ZOK_ROZM = ZLEOKO.liczba("rozm", "Wielkość", 40, 250, 10, 100, "%"), ZOK_WYS = ZLEOKO.liczba("wys", "Wysokość", 0, 2.6, .1, 1.3, ""), ZOK_JASN = ZLEOKO.liczba("jasn", "Jasność", 20, 100, 5, 100, "%");
    public static final Kolor ZOK_KOL = ZLEOKO.kolor("kolor", "Kolor", 0xFF);
    public static final Tak ZOK_KOL2_WL = ZLEOKO.tak("kolor2wl", "Własny drugi kolor", false);
    public static final Kolor ZOK_KOL2 = ZLEOKO.wlasny("kolor2", "Drugi kolor", 0xFFE0541A).gdyTak(() -> ZOK_KOL2_WL.v);

    public static final Modul ROZPAD = new Modul(Dzial.EFEKTY, "rozpad", "Rozpad w światło", false, "Z jednego boku postaci odrywają się świecące kawałki i odlatują z wiatrem.", "dissolve pixel rozsypuje kawalki odlamki");
    public static final Wybor ROZP_BOK = ROZPAD.wybor("bok", "Z której strony", 0, "Z lewej", "Z prawej", "Z obu"), ROZP_CO = ROZPAD.wybor("co", "Co odlatuje", 0, "Płytki światła", "Gwiazdki", "Płatki", "Liście");
    public static final Liczba ROZP_ILE = ROZPAD.liczba("ile", "Ilość", 5, 80, 5, 30, ""), ROZP_ROZM = ROZPAD.liczba("rozm", "Wielkość", 40, 250, 10, 100, "%"), ROZP_WIATR = ROZPAD.liczba("wiatr", "Siła wiatru", 20, 300, 10, 100, "%");
    public static final Kolor ROZP_KOL = ROZPAD.wlasny("kolor", "Kolor", 0xFFFFFFFF), ROZP_KOL2 = ROZPAD.kolor("kolor2", "Drugi kolor", 0xFF);

    // ---------------------------------------------------------------- Finisher
    public static final Modul FINISHER = new Modul(Dzial.EFEKTY, "finisher", "Finisher", true, "Wybierz grupę i efekt. Strzałki w lewo i w prawo zmieniają animację.", "kill effect zabojstwo smierc finiszer egzekucja karty katana czarna dziura piorun lod zacmienie lotos komety eclipse lotus comets anime fioletowa kula zaglada fala promien wir polksiezyc piesc cios violet ruin azure beam vortex orb black crescent thunder fist final blow");
    public static final Tak FIN_KLASYCZNE = FINISHER.tak("classic", "Klasyczne animacje", false).gdyTak(() -> !animeSelected());
    public static final Wybor FIN_STYL = FINISHER.wybor("styl", "Animacja", 12, "Połknięcie", "Ostatnie rozdanie", "Jedno cięcie", "Klątwa leszego", "Grom z nieba", "Czarna dziura", "Lodowy grób", "Łapy z cienia", "Rozpad w światło", "Płatki róży", "Dusza do nieba", "Za każdym razem inna", "Fajerwerki", "Feniks", "Ognisty wir", "Supernowa", "Rozpad w żar", "Zorza polarna", "Fala uderzeniowa", "Błędne ogniki", "Wybuch", "Wielkie serce", "Kryształy", "Anielskie pióra", "Zaćmienie", "Kwiat lotosu", "Bliźniacze komety", "Hollow Purple", "Kamehameha", "Rasengan", "Getsuga Tensho", "Detroit Smash", "Serious Punch");
    public static final Liczba FIN_MC_ILE = FINISHER.liczba("mc_ile", "Ile światła", 30, 200, 10, 100, "%").gdyTak(() -> FIN_STYL.v >= 11), FIN_MC_ROZM = FINISHER.liczba("mc_rozm", "Wielkość", 50, 160, 10, 100, "%").gdyTak(() -> FIN_STYL.v >= 11), FIN_MC_GLOS = FINISHER.liczba("mc_glos", "Głośność", 0, 100, 5, 60, "%").gdyTak(() -> FIN_STYL.v >= 11);
    private static final int[][] FIN_BARWY = {{0xF2CB2E, 0xE0541A}, {0x980E27, 0xFFF0D5}, {0xFFFFFF, 0xF2CB2E}, {0xE8C832, 0x7E8F2A}, {0x8FC8FF, 0x5A5CF0}, {0xFF9A3C, 0x8A3CF0}, {0x7CCBFF, 0xE8F8FF}, {0xF2CB2E, 0xA83A10}, {0xBFE8FF, 0xFFE9A0}, {0xE0284A, 0xFF9AB0}, {0xFFE9A8, 0xFFFFFF}};
    public static final Kolor[] FIN_KOL = new Kolor[11], FIN_KOL2 = new Kolor[11];
    public static final Liczba[] FIN_ROZM = new Liczba[11], FIN_CZAS = new Liczba[11], FIN_GLOS = new Liczba[11];
    static {
        for (int i = 0; i < 11; i++) {
            int n = i;
            FIN_KOL[i] = FINISHER.wlasny("kol" + i, "Kolor", 0xFF000000 | FIN_BARWY[i][0]).gdyTak(() -> FIN_STYL.v == n); FIN_KOL2[i] = FINISHER.wlasny("dr" + i, "Drugi kolor", 0xFF000000 | FIN_BARWY[i][1]).gdyTak(() -> FIN_STYL.v == n);
            FIN_ROZM[i] = FINISHER.liczba("rozm" + i, "Wielkość", 50, 200, 10, 100, "%").gdyTak(() -> FIN_STYL.v == n); FIN_CZAS[i] = FINISHER.liczba("czas" + i, "Jak długo trwa", 50, 200, 10, 100, "%").gdyTak(() -> FIN_STYL.v == n);
            FIN_GLOS[i] = FINISHER.liczba("glos" + i, "Głośność", 0, 100, 5, 60, "%").gdyTak(() -> FIN_STYL.v == n);
        }
    }
    private static boolean animeSelected(){return FIN_STYL.v>=27;}
    public static final Tak FIN_GRACZE = FINISHER.tak("gracze", "Tylko po zabiciu gracza", false);

    public static final Modul SLEPIA = new Modul(Dzial.EFEKTY, "slepia", "Ślepia w ciemności", false, "W nocy coś rogatego patrzy na Ciebie z ciemności.", "eyes las noc");
    public static final Liczba SLEPIA_ILE = SLEPIA.liczba("ile", "Ilość", 1, 40, 1, 5, ""), SLEPIA_ODL = SLEPIA.liczba("odl", "Najdalej", 12, 48, 1, 26, " kratek"), SLEPIA_ROZM = SLEPIA.liczba("rozm", "Wielkość", .3, 2, .1, .7, "");
    public static final Tak SLEPIA_NOC = SLEPIA.tak("noc", "Tylko w nocy", true);
    public static final Kolor SLEPIA_KOL = SLEPIA.kolor("kolor", "Kolor", 0xFF);

    public static final Modul POWIETRZE = new Modul(Dzial.EFEKTY, "powietrze", "W powietrzu wokół Ciebie", true, "Coś małego lata obok: motyle, błędne ogniki, zygzaki, karpie, lampiony i więcej.", "ambient particles snieg swietliki zygzak wiatr platki motyl duszki");
    public static final Wybor POWIETRZE_RODZ = POWIETRZE.wybor("co", "Co lata", 0, "Motyle w dzień, świetliki w nocy", "Motyle", "Świetliki", "Zygzaki", "Błędne ogniki", "Nitki wiatru", "Karpie koi", "Lampiony", "Płatki", "Liście", "Iskry", "Bańki", "Popiół", "Śnieg");
    public static final Wybor POWIETRZE_GATUNEK = POWIETRZE.wybor("gatunek", "Gatunek motyla", 0, "Różne", "Morpho", "Monarcha", "Paź królowej", "Rusałka pawik", "Cytrynek", "Bielinek", "Motyl Licha", "Ćma księżycowa").gdyTak(() -> POWIETRZE_RODZ.v < 2);
    public static final Tak POWIETRZE_PRZEBARW = POWIETRZE.tak("przebarw", "Przebarw na mój kolor", false).gdyTak(() -> POWIETRZE_RODZ.v < 2 || POWIETRZE_RODZ.v == 6), POWIETRZE_SWIECA = POWIETRZE.tak("swieca", "Świecą w ciemności", false).gdyTak(() -> POWIETRZE_RODZ.v < 2 || POWIETRZE_RODZ.v == 6);
    public static final Liczba POWIETRZE_ILE = POWIETRZE.liczba("ile", "Ilość", 10, 400, 10, 90, ""), POWIETRZE_ROZM = POWIETRZE.liczba("rozm", "Wielkość", .3, 3, .1, 1, "×"), POWIETRZE_TEMPO = POWIETRZE.liczba("tempo", "Szybkość", 10, 300, 10, 100, "%"), POWIETRZE_ODL = POWIETRZE.liczba("odl", "Zasięg", 6, 32, 1, 11, " kratek");
    public static final Liczba POWIETRZE_OGON = POWIETRZE.liczba("ogon", "Długość ogona", .3, 4, .1, 1.4, " s").gdyTak(() -> POWIETRZE_RODZ.v >= 3 && POWIETRZE_RODZ.v <= 5);
    public static final Kolor POWIETRZE_KOL = POWIETRZE.kolor("kolor", "Kolor", 0xE6);
    public static final Tak POWIETRZE_KOL2_WL = POWIETRZE.tak("kolor2wl", "Własny drugi kolor", false);
    public static final Kolor POWIETRZE_KOL2 = POWIETRZE.wlasny("kolor2", "Drugi kolor", 0xFFE0541A).gdyTak(() -> POWIETRZE_KOL2_WL.v);
    public static final Tak POWIETRZE_NOC = POWIETRZE.tak("noc", "Tylko w nocy", false), POWIETRZE_CISZA = POWIETRZE.tak("cisza", "Przygasa w walce", true);

    public static final Modul WYSOKO = new Modul(Dzial.EFEKTY, "wysoko", "Wysoko na niebie", false, "Wielkie zygzaki, wstęgi, meteory albo ptaki nad całym światem.", "ambient sky niebo zygzak meteor ptaki pioruny smok");
    public static final Wybor WYSOKO_RODZ = WYSOKO.wybor("co", "Co lata", 0, "Zygzaki", "Wstęgi", "Meteory", "Klucz ptaków", "Błędne ogniki", "Pioruny", "Karpie koi", "Lampiony");
    public static final Liczba WYSOKO_ILE = WYSOKO.liczba("ile", "Ilość", 1, 40, 1, 9, ""), WYSOKO_ROZM = WYSOKO.liczba("rozm", "Wielkość", .3, 3, .1, 1, "×"), WYSOKO_TEMPO = WYSOKO.liczba("tempo", "Szybkość", 10, 300, 10, 100, "%"), WYSOKO_WYS = WYSOKO.liczba("wys", "Wysokość", 12, 90, 2, 34, " kratek"), WYSOKO_OGON = WYSOKO.liczba("ogon", "Długość ogona", .3, 4, .1, 1.8, " s").gdyTak(() -> WYSOKO_RODZ.v < 3 || WYSOKO_RODZ.v == 4);
    public static final Kolor WYSOKO_KOL = WYSOKO.kolor("kolor", "Kolor", 0xE6);
    public static final Tak WYSOKO_KOL2_WL = WYSOKO.tak("kolor2wl", "Własny drugi kolor", false);
    public static final Kolor WYSOKO_KOL2 = WYSOKO.wlasny("kolor2", "Drugi kolor", 0xFFE0541A).gdyTak(() -> WYSOKO_KOL2_WL.v);
    public static final Tak WYSOKO_NOC = WYSOKO.tak("noc", "Tylko w nocy", false), WYSOKO_CISZA = WYSOKO.tak("cisza", "Przygasa w walce", true);

    public static final Modul EFEKTY = new Modul(Dzial.EFEKTY, "efekty", "Siła wszystkich efektów", true, true, "Jedno miejsce na jasność i liczbę iskier we wszystkich światłach.", "jasnosc iskry mniej spokojnie");
    public static final Liczba BLASK_JASN = EFEKTY.liczba("jasn", "Jasność świateł", 20, 150, 5, 100, "%"), EFEKTY_ILE = EFEKTY.liczba("ile", "Liczba iskier", 0, 200, 10, 100, "%");
    public static final Tak EFEKTY_PIKS = EFEKTY.tak("piksele", "Trafienia z pikseli", true);
    public static final Tak EFEKTY_F5 = EFEKTY.tak("tylkof5", "Efekty na mnie tylko w F5", true);

    public static final Modul NIEBO = new Modul(Dzial.EFEKTY, "niebo", "Własne niebo", true, "Prawdziwe chmury, zorza, zaćmienie, galaktyka i planeta. Widzisz je tylko Ty.", "time changer sky fog mgla czas pogoda zorza kosmos galaktyka ksiezyc planeta skybox");
    public static final Wybor NIEBO_KTORE = NIEBO.wybor("ktore3", "Niebo", 1, "Z gry", "Żywa doba", "Letnie chmury", "Złota godzina", "Różowy świt", "Burza", "Pełnia nad chmurami", "Droga Mleczna", "Zorza polarna", "Zaćmienie słońca", "Czarna dziura", "Saturn", "Toń", "Srebrna burza", "Fioletowa zorza", "Galaktyka", "Krwawy księżyc", "Zachód słońca", "Mgławica", "Noc Licha", "Planeta", "Cukrowe chmury");
    public static final Wybor NIEBO_KIEDY = NIEBO.wybor("kiedy2", "Kiedy je widać", 0, "Zawsze", "Tylko w nocy").gdyTak(() -> niebo());
    public static final Wybor NIEBO_JAKOSC = NIEBO.wybor("jakosc", "Dokładność chmur", 2, "Niska", "Średnia", "Wysoka", "Najwyższa").gdyTak(() -> zywe());
    public static final Liczba NIEBO_CHM_ILE = NIEBO.liczba("chmile", "Ilość chmur", 0, 200, 5, 100, "%").gdyTak(() -> zywe()), NIEBO_WIATR = NIEBO.liczba("wiatr", "Szybkość chmur", 0, 10, .5, 1, "×").gdyTak(() -> zywe()), NIEBO_TARCZA = NIEBO.liczba("tarcza", "Wielkość słońca i księżyca", 50, 300, 10, 100, "%").gdyTak(() -> zywe());
    public static final Liczba NIEBO_JASN = NIEBO.liczba("jasn", "Jasność nieba", 30, 150, 5, 100, "%").gdyTak(() -> niebo()), NIEBO_KONTR = NIEBO.liczba("kontr", "Kontrast", 60, 160, 5, 100, "%").gdyTak(() -> zywe()), NIEBO_NASYC = NIEBO.liczba("nasyc", "Nasycenie kolorów", 0, 200, 5, 100, "%").gdyTak(() -> zywe());
    public static final Tak NIEBO_ODC_WL = NIEBO.tak("odcwl", "Własny odcień nieba", false).gdyTak(() -> zywe());
    public static final Kolor NIEBO_ODC = NIEBO.wlasny("odcien", "Odcień", 0xFFFFB0D8).gdyTak(() -> zywe() && NIEBO_ODC_WL.v);
    public static final Liczba NIEBO_KAT = NIEBO.liczba("kat", "Obróć niebo", 0, 355, 5, 0, "°").gdyTak(() -> niebo() && NIEBO_KTORE.v != 1), NIEBO_OBROT = NIEBO.liczba("obrot", "Szybkość obrotu", 0, 10, .5, 1, "×").gdyTak(() -> NIEBO_KTORE.v == 7 || NIEBO_KTORE.v == 18);
    public static final Tak NIEBO_POGODA = NIEBO.tak("pogoda", "Deszcz zachmurza niebo", true).gdyTak(() -> niebo() && NIEBO_KTORE.v == 1), NIEBO_BLYSKI = NIEBO.tak("blyski", "Błyskawice", true).gdyTak(() -> niebo() && (NIEBO_KTORE.v == 1 || NIEBO_KTORE.v == 5 || NIEBO_KTORE.v == 13));
    public static final Tak NIEBO_SWIATLO = NIEBO.tak("swiatlo", "Światło świata pasuje do nieba", true).gdyTak(() -> niebo()), NIEBO_GWIAZDY = NIEBO.tak("gwiazdy", "Spadające gwiazdy", true).gdyTak(() -> niebo()), NIEBO_CHMURY = NIEBO.tak("chmury", "Zostaw chmury z gry", false).gdyTak(() -> niebo()), NIEBO_END = NIEBO.tak("end", "Także w Endzie", false).gdyTak(() -> niebo());
    public static final Tak NIEBO_CZAS_WL = NIEBO.tak("czaswl", "Stała pora dnia", false);
    public static final Liczba NIEBO_CZAS = NIEBO.liczba("czas", "Godzina", 0, 23.5, .5, 19, ":00").gdyTak(() -> NIEBO_CZAS_WL.v);
    public static final Tak NIEBO_KOL_WL = NIEBO.tak("kolwl", "Własny kolor nieba i mgły", false);
    public static final Kolor NIEBO_KOL = NIEBO.wlasny("kolor", "Kolor", 0xFF2A4250).gdyTak(() -> NIEBO_KOL_WL.v);
    public static final Modul WPOG = new Modul(Dzial.EFEKTY, "wlasnapogoda", "Własna pogoda", false, "Dwanaście pogód do wyboru: śnieżyca, wiśnie na wietrze, noc lampionów, burza Kresu i inne. Widzisz je tylko Ty.", "custom weather deszcz snieg burza zamiec rain snow storm lampiony gwiazdy popiol");
    public static final Wybor WPOG_JAKA = WPOG.wybor("jaka", "Pogoda", 4, "Deszcz", "Burza", "Śnieg", "Zamieć", "Wiśnie na wietrze", "Złota jesień", "Popiół i żar", "Noc lampionów", "Deszcz gwiazd", "Krwawy deszcz", "Burza Kresu", "Zaćmienie Licha");
    public static final Wybor WPOG_KIEDY = WPOG.wybor("kiedy", "Kiedy", 0, "Zawsze", "Zamiast deszczu z serwera");
    public static final Tak WPOG_NIEBO = WPOG.tak("niebo", "Dobierz niebo do pogody", true);
    public static final Liczba WPOG_ILE = WPOG.liczba("ile", "Gęstość", 20, 300, 10, 100, "%"), WPOG_WIATR = WPOG.liczba("wiatr", "Wiatr", 0, 250, 10, 100, "%"), WPOG_ROZM = WPOG.liczba("rozm", "Wielkość", .5, 2.5, .1, 1, "×"), WPOG_GLOS = WPOG.liczba("glos", "Głośność", 0, 100, 5, 60, "%");
    public static final Tak WPOG_GROMY = WPOG.tak("gromy", "Pioruny", true).gdyTak(() -> WPOG_JAKA.v == 1 || WPOG_JAKA.v == 10), WPOG_WALKA = WPOG.tak("walka", "Słabnie w walce", true);

    // ---------------------------------------------------------------- PvP
    public static final Modul PVP_GOTOWE = new Modul(Dzial.PVP, "pvpgotowe", "Gotowe pod styl walki", true, true, "Jeden klik ustawia HUD, hitboxy i efekty pod to, czym walczysz.", "preset pvp zestaw crystal mace sword uhc trening pot axe smp shield");
    public static final Wybor PVP_KTORY = PVP_GOTOWE.wybor("ktory", "Zestaw", 0, java.util.stream.Stream.concat(java.util.stream.Stream.of("Żaden"), java.util.Arrays.stream(GotowePvp.NAZWY)).toArray(String[]::new));
    public static final Modul SKUPIENIE = new Modul(Dzial.PVP, "skupienie", "Tryb skupienia", false, "Jednym klikiem chowa ozdoby na czas walki. Po wyłączeniu wszystko wraca tak, jak było.", "focus clean walka czysto bez efektow");
    public static final Tak SKUP_SMUGI = SKUPIENIE.tak("smugi", "Schowaj smugę i kręgi", true), SKUP_POWIETRZE = SKUPIENIE.tak("powietrze", "Schowaj to, co lata wokół", true), SKUP_STROJ = SKUPIENIE.tak("stroj", "Schowaj strój, aury i efekty postaci", false), SKUP_CIOSY = SKUPIENIE.tak("ciosy", "Schowaj błyski i cząstki ciosów", false), SKUP_NIEBO = SKUPIENIE.tak("niebo", "Zwykłe niebo", false);
    static final Opcja.Schowek SKUP_PRZED = SKUPIENIE.dodaj(new Opcja.Schowek("przed"));
    public static final Modul HITBOXY = new Modul(Dzial.PVP, "hitboxy", "Hitboxy", false, "Ramki trafienia, takie jak pod F3+B, tylko ładne i do ustawienia. Ściany je zasłaniają.", "hitbox ramki box");
    public static final Liczba HIT_GRUB = HITBOXY.liczba("grub", "Grubość linii", 1, 8, .5, 2.5, " px"), HIT_ODL = HITBOXY.liczba("odl", "Najdalej", 8, 128, 4, 48, " kratek");
    public static final Kolor HIT_KOL = HITBOXY.wlasny("kolor", "Kolor ramki", 0xFFF4EFDC), HIT_CEL = HITBOXY.kolor("cel", "Kolor, gdy celujesz", 0xFF);
    public static final Tak HIT_CEL_WL = HITBOXY.tak("celwl", "Zmieniaj kolor, gdy celujesz", true);
    public static final Liczba HIT_WYP = HITBOXY.liczba("wyp", "Wypełnienie", 0, 60, 5, 10, "%");
    public static final Wybor HIT_STYL = HITBOXY.wybor("styl", "Styl", 0, "Cała ramka", "Same rogi", "Podstawa");
    public static final Tak HIT_OCZY = HITBOXY.tak("oczy", "Linia oczu", false), HIT_WZROK = HITBOXY.tak("wzrok", "Kierunek patrzenia", false), HIT_GRACZE = HITBOXY.tak("gracze", "Gracze", true), HIT_MOBY = HITBOXY.tak("moby", "Zwierzęta i potwory", true), HIT_POCISKI = HITBOXY.tak("pociski", "Strzały, perły i mikstury", true), HIT_PRZEDM = HITBOXY.tak("przedm", "Przedmioty na ziemi", false), HIT_INNE = HITBOXY.tak("inne", "Reszta (wózki, stojaki, kryształy)", true), HIT_JA = HITBOXY.tak("ja", "Mój hitbox w trzeciej osobie", false);

    public static final Modul CELOWNIK = new Modul(Dzial.PVP, "celownik", "Celownik", true, "Własny celownik, złożony tak, jak lubisz.", "crosshair kropka");
    public static final Wybor CEL_STYL = CELOWNIK.wybor("styl", "Styl", 0, pl.licho.hud.Celownik.STYLE);
    public static final Liczba CEL_DL = CELOWNIK.liczba("dl", "Długość", 1, 20, 1, 6, "").gdyTak(() -> dlugi()), CEL_PRZERWA = CELOWNIK.liczba("przerwa", "Przerwa", 0, 15, 1, 4, "").gdyTak(() -> dlugi()), CEL_GRUB = CELOWNIK.liczba("grub", "Grubość i wielkość", 1, 6, 1, 2, "");
    public static final Tak CEL_OBWOD = CELOWNIK.tak("obwod", "Czarna obwódka", true), CEL_KROPKA = CELOWNIK.tak("kropka", "Kropka w środku", false).gdyTak(() -> dlugi()), CEL_ODWROT = CELOWNIK.tak("odwrot", "Odwracaj kolor tła, jak w grze", false);
    public static final Kolor CEL_KOL = CELOWNIK.wlasny("kolor", "Kolor", 0xFFFFFFFF), CEL_KOL_ISTOTA = CELOWNIK.kolor("istota", "Kolor na istocie", 0xFF);
    public static final Tak CEL_ISTOTA_WL = CELOWNIK.tak("istotawl", "Zmieniaj kolor na istocie", true), CEL_ATAK = CELOWNIK.tak("atak", "Ładowanie ciosu", true), CEL_F5 = CELOWNIK.tak("f5", "Pokazuj w trzeciej osobie", false);
    public static final Wybor CEL_ATAK_JAK = CELOWNIK.wybor("atak_jak", "Jak pokazać ładowanie", 0, "Pasek", "Pierścień", "Słupki po bokach", "Klamry się schodzą", "Pięć kratek").gdyTak(() -> CEL_ATAK.v);
    public static final Wybor CEL_RUCH = CELOWNIK.wybor("ruch", "Ruch celownika", 0, "Stoi", "Rozchyla się przy ciosie", "Rozchyla się w biegu", "Skacze po trafieniu", "Obraca się po trafieniu");

    /** Trzy miejsca na własne rysunki. Puste są same kropką, żeby nigdy nie zostać bez celownika. */
    public static final Opcja.Nazwa[] CEL_WLASNY = new Opcja.Nazwa[pl.licho.hud.Celownik.WLASNE];
    static { int[] w = new int[pl.licho.hud.Celownik.BOK]; w[8] = 1 << 8; for (int i = 0; i < CEL_WLASNY.length; i++) CEL_WLASNY[i] = CELOWNIK.nazwa("wlasny" + (i + 1), "Własny " + (i + 1), pl.licho.hud.Celownik.pisz(w)); }
    public static final Wybor CEL_LUSTRO = CELOWNIK.wybor("lustro", "Odbicie", 2, "Bez", "Lewo i prawo", "Cztery strony");

    public static final Modul CEL_BRONIE = new Modul(Dzial.PVP, "celbronie", "Celownik do każdej broni", true, "Celownik sam się zmienia, gdy weźmiesz łuk, buławę, kryształ albo perłę.", "crosshair bron luk mace crystal perla topor");
    public static final Wybor CB_MIECZ = cb("miecz", "Miecz", 0), CB_TOPOR = cb("topor", "Topór", 14), CB_LUK = cb("luk", "Łuk, kusza i trójząb", 16), CB_MACE = cb("mace", "Buława i kula wiatru", 12), CB_KRYSZT = cb("kryszt", "Kryształ i obsydian", 10),
        CB_KOTW = cb("kotw", "Kotwica i jasnogłaz", 9), CB_PERLA = cb("perla", "Perła", 32), CB_MIKST = cb("mikst", "Rzucana mikstura", 13);
    public static final Wybor[] CB = {CB_MIECZ, CB_TOPOR, CB_LUK, CB_MACE, CB_KRYSZT, CB_KOTW, CB_PERLA, CB_MIKST};
    private static Wybor cb(String id, String n, int dom) { return CEL_BRONIE.wybor(id, n, dom, pl.licho.hud.Celownik.DO_BRONI); }

    public static final Modul WSKAZ = new Modul(Dzial.PVP, "wskaz", "Znaki przy celowniku", true, "Naciąg łuku, postęp jedzenia, gotowy krytyk i siła uderzenia buławą. Wszystko o Tobie, nic o przeciwniku.", "bow mace fall crit eat naciag jedzenie krytyk bulawa");
    public static final Tak WSK_LUK = WSKAZ.tak("luk", "Naciąg łuku, kuszy i trójzębu", true), WSK_JEDZ = WSKAZ.tak("jedz", "Ile zostało jedzenia i picia", true), WSK_KRYT = WSKAZ.tak("kryt", "Strzałki, gdy cios będzie krytyczny", true), WSK_MACE = WSKAZ.tak("mace", "Buława: wysokość i dodatkowe serca", true);
    public static final Kolor WSK_KOL = WSKAZ.kolor("kolor", "Kolor", 0xFF);

    public static final Modul TRAFIENIE = new Modul(Dzial.PVP, "trafienie", "Potwierdzenie trafienia", true, "Krótki znak na celowniku i dźwięk, gdy cios doszedł.", "hitmarker hit sound dzwiek");
    public static final Liczba TRAF_CZAS = TRAFIENIE.liczba("czas", "Czas", .1, 1, .05, .3, " s"), TRAF_ROZM = TRAFIENIE.liczba("rozm", "Wielkość", 3, 20, 1, 9, "");
    public static final Wybor TRAF_STYL = TRAFIENIE.wybor("styl", "Znak", 0, "Ukośne kreski", "Krzyż", "Same rogi", "Pierścień", "Trzy cięcia");
    public static final Tak TRAF_TARCZA = TRAFIENIE.tak("tarcza", "Znak, gdy rozbijesz tarczę", true);
    public static final Wybor TRAF_DZW = TRAFIENIE.wybor("dzwiek", "Dźwięk", 0, "Bez", "Klik", "Dzwonek", "Oko", "Szkło", "Bas", "Moneta", "Kapsel", "Pazury");
    public static final Liczba TRAF_GLOS = TRAFIENIE.liczba("glos", "Głośność", 5, 100, 5, 50, "%").gdyTak(() -> TRAF_DZW.v > 0);
    public static final Kolor TRAF_KOL = TRAFIENIE.wlasny("kolor", "Kolor", 0xFFFFFFFF), TRAF_KRYT = TRAFIENIE.kolor("kryt", "Kolor krytyka", 0xFF);

    public static final Modul DZWIEKI = new Modul(Dzial.PVP, "dzwieki", "Własne dźwięki", true, "Zabójstwo, jedzenie, totem i małe życie brzmią po swojemu. Kliknij wybór, żeby posłuchać.", "sound kill eat totem heartbeat serce puszka");
    public static final Wybor DZW_ZAB = DZWIEKI.wybor("zab", "Zabójstwo", 0, "Bez", "Gong", "Zgnieciona puszka", "Akord", "Ryk"), DZW_JEDZ = DZWIEKI.wybor("jedz", "Koniec jedzenia i picia", 0, "Bez", "Puszka", "Chrup"), DZW_TOT = DZWIEKI.wybor("tot", "Twój totem", 0, "Bez", "Fala", "Licho", "Ryk");
    public static final Tak DZW_SERCE = DZWIEKI.tak("serce", "Bicie serca przy małym życiu", true);
    public static final Liczba DZW_PROG = DZWIEKI.liczba("prog", "Od ilu serc", 1, 8, .5, 3, "").gdyTak(() -> DZW_SERCE.v), DZW_GLOS = DZWIEKI.liczba("glos", "Głośność", 5, 100, 5, 60, "%");

    public static final Modul KOLTRAF = new Modul(Dzial.PVP, "koltraf", "Kolor trafionych", false, "Zmienia czerwień, którą świecą trafione istoty.", "hit color damage tint");
    public static final Kolor KOLTRAF_KOL = KOLTRAF.kolor("kolor", "Kolor", 0x90);
    public static final Tak KOLTRAF_GAS = KOLTRAF.tak("gasnie", "Błyska na biało i gaśnie", true);

    public static final Modul REKA = new Modul(Dzial.PVP, "reka", "Ręka i przedmioty", false, "Położenie i wielkość tego, co trzymasz.", "viewmodel hand item");
    public static final Liczba REKA_X = REKA.liczba("x", "W bok", -1, 1, .05, 0, ""), REKA_Y = REKA.liczba("y", "W górę", -1, 1, .05, 0, ""), REKA_Z = REKA.liczba("z", "Dalej", -1, 1, .05, 0, ""), REKA_SKALA = REKA.liczba("skala", "Wielkość", 20, 200, 5, 100, "%"), REKA_OBR = REKA.liczba("obr", "Obrót", -90, 90, 5, 0, "°");
    public static final Liczba REKA_ZAMACH = REKA.liczba("zamach", "Czas zamachu", 50, 300, 10, 100, "%");
    public static final Tak REKA_DRUGA = REKA.tak("druga", "Zmieniaj też drugą rękę", true), REKA_BEZ_OPAD = REKA.tak("opad", "Bez opadania po ciosie", false);

    public static final Modul WIDOK = new Modul(Dzial.PVP, "widok", "Czysty widok", true, "Zmniejsza wszystko, co zasłania ekran w walce.", "low fire shield totem ogien tarcza dynia");
    public static final Liczba WID_OGIEN = WIDOK.liczba("ogien", "Ogień na ekranie", 0, 100, 5, 45, "%"), WID_TARCZA = WIDOK.liczba("tarcza", "Tarcza opuszczona o", 0, 60, 5, 25, "%"), WID_TOTEM = WIDOK.liczba("totem", "Totem po użyciu", 0, 100, 5, 40, "%"), WID_WSTRZAS = WIDOK.liczba("wstrzas", "Wstrząs po oberwaniu", 0, 100, 5, 40, "%");
    public static final Tak WID_DYNIA = WIDOK.tak("dynia", "Bez dyni na oczach", true), WID_POD_WODA = WIDOK.tak("woda", "Bez zasłony pod wodą", true), WID_MGLA_WODA = WIDOK.tak("mglawoda", "Widać daleko pod wodą", true), WID_WINIETA = WIDOK.tak("winieta", "Bez ciemnych rogów", false),
        WID_BABELKI = WIDOK.tak("babelki", "Bez własnych bąbelków mikstur", true), WID_PRZEPISY = WIDOK.tak("przepisy", "Bez okienek o przepisach", true), WID_OSIAG = WIDOK.tak("osiagniecia", "Bez okienek o osiągnięciach", false);

    public static final Modul MYSZ = new Modul(Dzial.PVP, "mysz", "Szybsza mysz", true, "Klatki nie czekają w kolejce do karty, więc obraz od razu idzie za ręką. Najwięcej daje z shaderami.", "input lag latency low latency reflex anti lag opoznienie");
    public static final Wybor MYSZ_JAK = MYSZ.wybor("jak", "Tryb", 0, "Równowaga", "Najszybsza ręka");
    public static final Tak MYSZ_ROWNO = MYSZ.tak("rowno", "Równe odstępy przy limicie FPS", true);
    public static final Modul MALO = new Modul(Dzial.PVP, "malo", "Ostrzeżenie o małym życiu", true, "Brzegi ekranu pulsują, gdy życie spada.", "low health serce");
    public static final Liczba MALO_PROG = MALO.liczba("prog", "Od ilu serc", 1, 8, .5, 3, ""), MALO_SILA = MALO.liczba("sila", "Siła", 10, 100, 5, 55, "%");
    public static final Kolor MALO_KOL = MALO.wlasny("kolor", "Kolor", 0xFFE0402A);

    public static final Modul TOTEMY = new Modul(Dzial.PVP, "totemy", "Koniec zapasów", true, "Napis nad paskiem, gdy kończą się totemy, mikstury, zbroja albo to, co trzymasz.", "totem warning durability alert strength speed sila szybkosc mikstury ekwipunek pelny");
    public static final Tak TOT_TOTEM = TOTEMY.tak("totem", "Brak totemu w ręce", true), TOT_ZBROJA = TOTEMY.tak("zbroja", "Zbroja się kończy", true);
    public static final Liczba TOT_PROG = TOTEMY.liczba("prog", "Zbroja poniżej", 2, 40, 1, 12, "%").gdyTak(() -> TOT_ZBROJA.v);
    public static final Tak TOT_NARZ = TOTEMY.tak("narz", "Broń albo narzędzie zaraz pęknie", true), TOT_MIKST = TOTEMY.tak("mikst", "Kończy się Siła, Szybkość albo odporność na ogień", true);
    public static final Liczba TOT_SEK = TOTEMY.liczba("sek", "Ile sekund wcześniej", 3, 30, 1, 10, " s").gdyTak(() -> TOT_MIKST.v);
    public static final Tak TOT_PELNY = TOTEMY.tak("pelny", "Ekwipunek jest pełny", false);
    public static final Tak TOT_TARCZA = TOTEMY.tak("tarcza", "Przebita tarcza, moja i przeciwnika", true);

    public static final Modul TNT = new Modul(Dzial.PVP, "tnt", "Odliczanie TNT", true, "Sekundy do wybuchu nad zapalonym TNT, które widzisz.", "tnt timer countdown bomba lont");
    public static final Liczba TNT_ODL = TNT.liczba("odl", "Z jakiej odległości", 5, 60, 5, 30, " kratek");
    public static final Modul MOBY = new Modul(Dzial.PVP, "moby", "Życie mobów", true, "Ile życia ma mob, na którego patrzysz albo którego bijesz. Graczy nie pokazuje, bo serwery za to banują.", "health indicator zycie serca mob hp");

    // ---------------------------------------------------------------- Bronie
    public static final Modul BRON = new Modul(Dzial.BRONIE, "bron", "Broń zamiast miecza", true, "Miecz w Twojej ręce wygląda jak wybrana broń. Zasięg i obrażenia zostają takie same, a inni widzą zwykły miecz.", "miecz skin katana butterfly noz karambit kunai sword weapon");
    public static final Wybor BRON_RODZAJ = BRON.wybor("rodzaj", "Co trzymasz", 0, "Dużą broń", "Zwykły miecz");
    public static final Wybor BRON_KTORA = BRON.wybor("ktora", "Broń", 0, "Katana", "Butterfly", "Miecz Licha", "Karambit", "Kunai", "Szabla", "Sztylet", "Shuriken", "Tanto", "Bowie", "Kosa", "Ciupaga", "Rapier", "Sai", "Kris", "Bagnet", "Kama", "Tasak", "Losowa");
    public static final Wybor BRON_WYGLAD = BRON.wybor("wyglad", "Model", 0, "Z klocków", "Gładki").gdyTak(() -> BRON_RODZAJ.v == 0);
    public static final Wybor BRON_METAL = BRON.wybor("metal", "Ostrze", 0, "Jak miecz", "Drewno", "Kamień", "Miedź", "Złoto", "Żelazo", "Diament", "Netheryt", "Licho", "Kość", "Krew", "Lód", "Mech", "Własny kolor").gdyTak(() -> BRON_RODZAJ.v == 0 && BRON_WYGLAD.v == 0);
    public static final Wybor BRON_KOLOR = BRON.wybor("kolor", "Ostrze", 2, "Jak miecz", "Czarna", "Jasna", "Własny kolor").gdyTak(() -> BRON_RODZAJ.v == 0 && BRON_WYGLAD.v == 1);
    public static final Kolor BRON_WLASNY = BRON.wlasny("wlasny", "Kolor ostrza", 0xFF8A5CF0).gdyTak(() -> BRON_RODZAJ.v == 0 && (BRON_WYGLAD.v == 0 ? BRON_METAL.v == 13 : BRON_KOLOR.v == 3));
    public static final Wybor MINI_RUCH = BRON.wybor("mini_ruch", "Uderzenie", 0, "Zwykłe z gry", "Szabla", "Katana", "Miecz Licha", "Rapier", "Sztylet", "Kosa").gdyTak(() -> BRON_RODZAJ.v == 1);
    public static final Liczba BRON_ROZM = BRON.liczba("rozm", "Wielkość", 60, 150, 5, 100, "%").gdyTak(() -> BRON_RODZAJ.v == 0);
    public static final Tak BRON_IKONY = BRON.tak("ikony", "Ikona w pasku i ekwipunku", true).gdyTak(() -> BRON_RODZAJ.v == 0), BRON_SIEKIERY = BRON.tak("siekiery", "Zamieniaj też siekiery", false).gdyTak(() -> BRON_RODZAJ.v == 0), BRON_SERWER = BRON.tak("serwer", "Zostaw miecze z własnym wyglądem serwera", true);
    public static final Tak BRON_REKA = BRON.tak("dlon", "Pokaż rękę", false).gdyTak(() -> BRON_RODZAJ.v == 0 && BRON_WYGLAD.v == 1), BRON_ODB = BRON.tak("odbicia", "Świat odbija się w ostrzu", true).gdyTak(() -> BRON_RODZAJ.v == 0 && BRON_WYGLAD.v == 1);
    public static final Liczba BRON_DZW = BRON.liczba("dzwieki", "Głośność dźwięków broni", 0, 100, 5, 70, "%");

    public static final Modul POSW = new Modul(Dzial.BRONIE, "poswiata", "Efekty broni", true, "Smuga przy ciosie, błysk i iskry przy trafieniu, a na szczegółowym modelu także światło na ostrzu.", "glow blask trail smuga swiatlo");
    public static final Wybor POSW_STYL = POSW.wybor("styl", "Ruch światła", 0, "Fala", "Oddech", "Stałe").gdyTak(() -> BRON_WYGLAD.v == 1);
    public static final Wybor POSW_BARWA = POSW.wybor("barwa", "Kolor smugi i iskier", 0, "Jak ostrze", "Własny").gdyTak(() -> BRON_RODZAJ.v == 0 && BRON_WYGLAD.v == 0);
    public static final Wybor POSW_MINI = POSW.wybor("mini", "Efekt na zwykłych przedmiotach", 0, "Obrys", "Cały przedmiot", "Sam blask", "Płomienie", "Prąd", "Gwiazdy", "Fala");
    public static final Wybor POSW_MINI_KOL = POSW.wybor("mini_kol", "Kolor na zwykłych przedmiotach", 0, "Jak przedmiot", "Jak niżej");
    public static final Kolor POSW_KOL = POSW.kolor("kolor", "Kolor", 0xFF);
    public static final Liczba POSW_SILA = POSW.liczba("sila", "Siła", 0, 150, 5, 100, "%"), POSW_SZYB = POSW.liczba("szyb", "Szybkość", .3, 3, .1, 1, "×");
    public static final Tak POSW_SMUGA = POSW.tak("smuga", "Smuga za ostrzem", true), POSW_BLYSK = POSW.tak("blysk", "Rozbłysk przy trafieniu", true), POSW_ISKRY = POSW.tak("iskry", "Iskry przy trafieniu", true), POSW_SZARA = POSW.tak("szara", "Bez szarego cięcia z gry", true);

    public static final Modul RUCHY = new Modul(Dzial.BRONIE, "ruchy", "Ruchy broni", true, "Wyjmowanie, kręcenie i cięcia. Cios trwa tyle samo co w grze.", "animacje inspect krecenie pokazywanie spin");
    public static final Klawisz RUCHY_KL = RUCHY.klawisz("klawisz", "Pokaż broń", GLFW.GLFW_KEY_Z);
    public static final Wybor RUCHY_CIOS = RUCHY.wybor("cios", "Cios", 0, "Cięcia Licha", "Zamach z gry");
    public static final Liczba RUCHY_TEMPO = RUCHY.liczba("tempo", "Szybkość pokazu", 50, 200, 10, 100, "%");
    public static final Liczba RUCHY_SZARP = RUCHY.liczba("szarp", "Szarpnięcie obrazu przy trafieniu", 0, 200, 10, 60, "%");
    public static final Tak RUCHY_WYJMIJ = RUCHY.tak("wyjmij", "Efektowne wyjmowanie", true), RUCHY_ZABOJ = RUCHY.tak("zaboj", "Obrót broni po zabójstwie", true);

    public static final Modul KOLORKI = new Modul(Dzial.BRONIE, "kolorki", "Wygląd przedmiotów", true, "Kolory i wielkość zwykłych rzeczy, a dla totemów, jabłek, pereł i butelek także zupełnie nowe wyglądy. Widzisz je tylko Ty.", "miecz kilof siekiera luk jablko koks gapple totem perla jedzenie tekstury kolor maly male przedmioty texture color small");
    public static final Liczba KOL_ROZM = KOLORKI.liczba("rozm", "Wielkość w ręce", 30, 120, 5, 50, "%");
    public static final Liczba KOL_WYS = KOLORKI.liczba("wys", "Jabłka, totemy i perły w ręce: wysokość", 0, 100, 5, 40, "%");
    public static final Tak KOL_BLASK = KOLORKI.tak("blask", "Poświata w ręce", false);
    public static final Wybor[] KOL = new Wybor[Kolorki.RODZAJE.length];
    public static final Kolor[] KOL_WLASNE = new Kolor[KOL.length];
    public static final Wybor[] KOL_WZOR = new Wybor[KOL.length];
    static {
        for (int i = 0; i < KOL.length; i++) {
            var r = Kolorki.RODZAJE[i];
            KOL[i] = KOLORKI.wybor(r.id(), r.nazwa(), r.dom(), Kolorki.BARWY);
            KOL_WLASNE[i] = KOLORKI.wlasny(r.id() + "_kol", r.nazwa() + ": własny kolor", 0xFF8A5CF0);
            String[] n = new String[Kolorki.WZORY[i].length + 1];
            n[0] = "Z gry";
            for (int j = 1; j < n.length; j++) n[j] = Kolorki.WZORY[i][j - 1].nazwa();
            KOL_WZOR[i] = KOLORKI.wybor(r.id() + "_wzor", r.nazwa() + ": wygląd", 0, n);
        }
    }

    public static final Modul TARCZA = new Modul(Dzial.BRONIE, "tarcza", "Tarcza", true, "Nowa tarcza z klocków albo zwykła z gry w Twoich kolorach. Blok działa tak samo, a inni widzą zwykłą tarczę.", "shield tarcza blok kalkan wiking smok torii skin kolor");
    public static final Wybor TARCZA_WZOR = TARCZA.wybor("wzor", "Wygląd", 1, pl.licho.bron.Obrona.TARCZE_N);
    public static final Tak TARCZA_FARBA = TARCZA.tak("farba", "Własne kolory", true).gdyTak(() -> TARCZA_WZOR.v == 0);
    public static final Kolor TARCZA_DREWNO = TARCZA.wlasny("drewno", "Deski", 0xFF3A3444).gdyTak(() -> TARCZA_WZOR.v == 0 && TARCZA_FARBA.v), TARCZA_OKUCIE = TARCZA.wlasny("okucie", "Okucie", 0xFFF2CB2E).gdyTak(() -> TARCZA_WZOR.v == 0 && TARCZA_FARBA.v);
    public static final Liczba TARCZA_ROZM = TARCZA.liczba("rozm", "Wielkość", 25, 110, 5, 40, "%"), TARCZA_WYS = TARCZA.liczba("wys", "Wysokość w ręce", 0, 150, 5, 75, "%");
    public static final Tak TARCZA_PRZOD = TARCZA.tak("przod", "Przodem do mnie", true), TARCZA_BLASK = TARCZA.tak("blask", "Światło", true);
    public static final Wybor TARCZA_EFEKT = TARCZA.wybor("efekt", "Efekt światła", 2, pl.licho.bron.Obrona.EFEKTY).gdyTak(() -> TARCZA_BLASK.v);
    public static final Liczba TARCZA_MOC = TARCZA.liczba("moc", "Moc światła", 10, 100, 5, 85, "%").gdyTak(() -> TARCZA_BLASK.v), TARCZA_EFEKT_T = TARCZA.liczba("efekt_t", "Szybkość efektu", .2, 3, .1, 1, "×").gdyTak(() -> TARCZA_BLASK.v && TARCZA_EFEKT.v > 0);
    public static final Tak TARCZA_SWIATLO_WL = TARCZA.tak("swiatlo_wl", "Własny kolor światła", false).gdyTak(() -> TARCZA_BLASK.v && TARCZA_EFEKT.v != 3);
    public static final Kolor TARCZA_SWIATLO = TARCZA.wlasny("swiatlo", "Kolor światła", 0xFFF2CB2E).gdyTak(() -> TARCZA_BLASK.v && TARCZA_SWIATLO_WL.v && TARCZA_EFEKT.v != 3);
    public static final Modul KRYSZTAL = new Modul(Dzial.BRONIE, "krysztal", "Kryształ Kresu", true, "Nowy kryształ z klocków albo zwykły z gry w Twoich kolorach. Miejsce i pole trafienia zostają z gry.", "crystal end krysztal cpvp anchor kolor");
    public static final Wybor KRYSZTAL_WZOR = KRYSZTAL.wybor("wzor", "Wygląd", 1, pl.licho.bron.Obrona.KRYSZTALY_N);
    public static final Tak KRYSZTAL_FARBA = KRYSZTAL.tak("farba", "Własne kolory", true).gdyTak(() -> KRYSZTAL_WZOR.v == 0);
    public static final Kolor KRYSZTAL_SZKLO = KRYSZTAL.wlasny("szklo", "Szkło", 0xFFF2CB2E).gdyTak(() -> KRYSZTAL_WZOR.v == 0 && KRYSZTAL_FARBA.v), KRYSZTAL_SRODEK = KRYSZTAL.wlasny("srodek", "Środek", 0xFFFF7A1A).gdyTak(() -> KRYSZTAL_WZOR.v == 0 && KRYSZTAL_FARBA.v), KRYSZTAL_PODST = KRYSZTAL.wlasny("podst", "Podstawka", 0xFF6A6470).gdyTak(() -> KRYSZTAL_WZOR.v == 0 && KRYSZTAL_FARBA.v);
    public static final Liczba KRYSZTAL_ROZM = KRYSZTAL.liczba("rozm", "Wielkość", 40, 120, 5, 100, "%"), KRYSZTAL_TEMPO = KRYSZTAL.liczba("tempo", "Szybkość obrotu", 0, 300, 10, 100, "%");
    public static final Tak KRYSZTAL_BUJA = KRYSZTAL.tak("buja", "Unosi się i opada", true), KRYSZTAL_BLASK = KRYSZTAL.tak("blask", "Światło", true);
    public static final Wybor KRYSZTAL_EFEKT = KRYSZTAL.wybor("efekt", "Efekt światła", 1, pl.licho.bron.Obrona.EFEKTY).gdyTak(() -> KRYSZTAL_BLASK.v);
    public static final Liczba KRYSZTAL_MOC = KRYSZTAL.liczba("moc", "Moc światła", 10, 100, 5, 85, "%").gdyTak(() -> KRYSZTAL_BLASK.v), KRYSZTAL_EFEKT_T = KRYSZTAL.liczba("efekt_t", "Szybkość efektu", .2, 3, .1, 1, "×").gdyTak(() -> KRYSZTAL_BLASK.v && KRYSZTAL_EFEKT.v > 0);
    public static final Tak KRYSZTAL_SWIATLO_WL = KRYSZTAL.tak("swiatlo_wl", "Własny kolor światła", false).gdyTak(() -> KRYSZTAL_BLASK.v && KRYSZTAL_EFEKT.v != 3);
    public static final Kolor KRYSZTAL_SWIATLO = KRYSZTAL.wlasny("swiatlo", "Kolor światła", 0xFFF2CB2E).gdyTak(() -> KRYSZTAL_BLASK.v && KRYSZTAL_SWIATLO_WL.v && KRYSZTAL_EFEKT.v != 3);
    public static final Tak KRYSZTAL_RECE = KRYSZTAL.tak("rece", "Taki sam w ręce i w pasku", true);
    public static final Modul KOTWICA = new Modul(Dzial.BRONIE, "kotwica", "Kotwica odrodzenia", true, "Nowa kotwica albo zwykła z gry w Twoich kolorach. Od razu widać, ile ma ładunków.", "respawn anchor kotwica glowstone cpvp kolor");
    public static final Wybor KOTWICA_WZOR = KOTWICA.wybor("wzor", "Wygląd", 1, pl.licho.bron.Obrona.KOTWICE_N);
    public static final Tak KOTWICA_FARBA = KOTWICA.tak("farba", "Własne kolory", true).gdyTak(() -> KOTWICA_WZOR.v == 0);
    public static final Kolor KOTWICA_KAMIEN = KOTWICA.wlasny("kamien", "Kamień", 0xFF4A4458).gdyTak(() -> KOTWICA_WZOR.v == 0 && KOTWICA_FARBA.v), KOTWICA_LADUNEK = KOTWICA.wlasny("ladunek", "Ładunek", 0xFFF2CB2E).gdyTak(() -> KOTWICA_WZOR.v == 0 && KOTWICA_FARBA.v);

    // ---------------------------------------------------------------- Strój
    public static final Ubior CZAPKA = new Ubior(Ubior.Gdzie.GLOWA, new Modul(Dzial.STROJ, "czapka", "Czapki", true, "Siedemnaście czapek, od rogów po aureolę. Prawie każda się rusza. Widzisz je tylko Ty.", "hat helm zaba lis korona wiedzma straznik warden samuraj kabuto mikolaj uszy slomiany kosmetyki"),
        "Hełm samuraja", "kabuto", 1, "Głowa Licha", "licho", 0, "Słomiany kapelusz", "slomiany", 9, "Korona Netheru", "korona_netheru", 3, "Hełm Strażnika", "straznik", 5, "Korona", "korona", 6, "Kapelusz wiedźmy", "wiedzma", 4, "Żaba", "zaba", 2, "Maska lisa", "lis", 8, "Czapka Mikołaja", "mikolaj", 7,
        "Rogi demona", "rogi", 37, "Aureola", "aureola", 35, "Słuchawki", "sluchawki", 36, "Cylinder", "cylinder", 38, "Kocie uszy", "kot", 40, "Czapka ze śmigłem", "smiglo", 39, "Okulary", "okulary", 41);
    public static final Tak CZAPKA_HELM = CZAPKA.m.tak("helm", "Schowaj hełm pod czapką", true);
    public static final Ubior SKRZYDLA = new Ubior(Ubior.Gdzie.PLECY, new Modul(Dzial.STROJ, "skrzydla", "Skrzydła i plecaki", false, "Siedem par skrzydeł i cztery rzeczy na plecy. Machają przy biegu, rozkładają się w locie i kołyszą przy skręcie. Widzisz je tylko Ty.", "wings plecak smok serafin aniol blaze fantom ametyst motyl ul katany skrzynia kosmetyki"),
        "Skrzydła Licha", "skrzydla_licha", 11, "Smok Kresu", "smok", 10, "Serafin", "serafin", 12, "Blaze", "blaze", 13, "Ametyst", "ametyst", 14, "Fantom", "fantom", 15, "Motyl", "motyl", 16,
        "Dwie katany", "katany", 20, "Plecak podróżnika", "podroznik", 17, "Skrzynia Kresu", "skrzynia", 19, "Ul", "ul", 18);
    public static final Ubior ELYTRA = new Ubior(Ubior.Gdzie.PLECY, new Modul(Dzial.STROJ, "elytry", "Elytry", false, "Osiem własnych elytr. Złożone leżą na plecach, a w locie rozkładają się na boki. Nosisz je zamiast skrzydeł. Widzisz je tylko Ty.", "elytra skrzydla lot rakiety smok aniol feniks galaktyka netheryt lod motyl kosmetyki"),
        "Elytra Licha", "elytra_licha", 27, "Smok Kresu", "elytra_smocza", 28, "Anioł", "elytra_aniola", 29, "Feniks", "elytra_feniksa", 30, "Galaktyka", "elytra_galaktyki", 31, "Netheryt", "elytra_netherytu", 32, "Lód", "elytra_lodu", 33, "Motyl", "elytra_motyla", 34);
    public static final Tak ELYTRA_ZAWSZE = ELYTRA.m.tak("zawsze", "Noś też bez prawdziwej elytry", true);
    public static final Ubior ZWIERZ = new Ubior(Ubior.Gdzie.PLECY, new Modul(Dzial.STROJ, "zwierzak", "Zwierzak na ramieniu", false, "Mały Licho, kruk, smoczek albo slime siedzi na Twoim ramieniu. Rozgląda się, a gdy biegniesz, macha skrzydłami. Widzisz go tylko Ty.", "pet zwierze papuga kruk smok slime pupil kosmetyki"),
        "Mały Licho", "maly_licho", 42, "Kruk", "kruk", 43, "Smoczek", "smoczek", 44, "Slime", "slime", 45);
    static {
        ELYTRA.kiedy = () -> SKRZYDLA.przymierz < 0 && (ELYTRA_ZAWSZE.v || pl.licho.stroj.Stroj.maElytre());
        SKRZYDLA.kiedy = () -> !ELYTRA.ma();
    }
    public static final Tak SKRZYDLA_ELYTRA = SKRZYDLA.m.tak("elytra", "Zamiast elytry, gdy lecisz", true);
    public static final Klawisz SKRZYDLA_KL = SKRZYDLA.m.klawisz("popis", "Popisz się skrzydłami", GLFW.GLFW_KEY_J);
    public static final Ubior AURA = new Ubior(Ubior.Gdzie.AURA, new Modul(Dzial.STROJ, "aura", "Aura wokół postaci", false, "Ogień, cień, runy, dusze, wiśnie albo burza wokół Ciebie. Widzisz to tylko Ty.", "ring krag ogien cien oczy macki dusze czaszki runy wisnia platki burza pioruny kosmetyki"),
        "Ogień Licha", "ogien", 21, "Cień z oczami", "cien", 22, "Krąg run", "runy", 24, "Dusze", "dusze", 23, "Wir wiśni", "wisnia", 25, "Burza", "burza", 26);
    public static final Liczba AURA_ILE = AURA.m.liczba("ile", "Ile iskier i płatków", 30, 160, 10, 100, "%");
    public static final Tak AURA_OCZY = AURA.m.tak("oczy", "Widoczna z własnych oczu", true);
    public static final Modul MALA = new Modul(Dzial.STROJ, "malaaura", "Małe aury", false, "Ogniki ze świetlnymi ogonami, płomyki, płatki, pióra, bańki, runy i inne krążą wokół Ciebie. Siedemnaście rodzajów w pięciu układach. Widzisz je tylko Ty.", "aura mala czasteczki particles ogniki dusze serca nuty wisnie snieg portal totem");
    public static final Wybor MALA_CO = MALA.wybor("co", "Co lata", 0, pl.licho.efekt.ZGry.AURY), MALA_KSZT = MALA.wybor("ksztalt", "Układ", 0, pl.licho.efekt.ZGry.KSZTALTY);
    public static final Liczba MALA_ILE = MALA.liczba("ile", "Ile na sekundę", 5, 60, 5, 20, ""), MALA_ROZM = MALA.liczba("rozm", "Wielkość", 40, 160, 10, 100, "%"), MALA_SZYB = MALA.liczba("szyb", "Szybkość", .2, 3, .1, 1, "×");
    public static final Kolor MALA_KOL = MALA.kolor("kolor", "Kolor", 0xFF).gdyTak(() -> MALA_CO.v == 16);

    public static final Modul KAPELUSZ = new Modul(Dzial.STROJ, "kapelusz", "Świetlny kapelusz", false, "Szeroki stożek nad głową. Widzisz go tylko Ty.", "china hat czapka");
    public static final Wybor KAPELUSZ_STYL = KAPELUSZ.wybor("styl", "Wygląd", 0, "Z klocków", "Gładki");
    public static final Liczba KAPELUSZ_PROM = KAPELUSZ.liczba("prom", "Szerokość", .3, 1.4, .05, .7, ""), KAPELUSZ_WYS = KAPELUSZ.liczba("wys", "Wysokość", .05, .8, .05, .3, ""), KAPELUSZ_BOKI = KAPELUSZ.liczba("boki", "Liczba boków", 4, 32, 1, 8, "").gdyTak(() -> KAPELUSZ_STYL.v == 1);
    public static final Kolor KAPELUSZ_KOL = KAPELUSZ.kolor("kolor", "Kolor", 0xA0);

    public static final Modul PELERYNA = new Modul(Dzial.STROJ, "peleryna", "Peleryna", true, "Dziewięć ruchomych wzorów albo Twój obrazek. Widzisz ją tylko Ty.", "cape pelerynka plaszcz");
    public static final Wybor PEL_WZOR = PELERYNA.wybor("wzor", "Wzór", 0, pl.licho.stroj.Peleryna.nazwy());
    public static final Opcja.Schowek PEL_PLIK = PELERYNA.dodaj(new Opcja.Schowek("plik"));
    public static final Tak PEL_ANIM = PELERYNA.tak("anim", "Ruchomy wzór", true).gdyTak(() -> PEL_WZOR.v < pl.licho.stroj.Peleryna.WLASNY);
    public static final Liczba PEL_TEMPO = PELERYNA.liczba("tempo", "Szybkość wzoru", 25, 200, 25, 100, "%").gdyTak(() -> PEL_ANIM.v && PEL_WZOR.v < pl.licho.stroj.Peleryna.WLASNY);
    public static final Liczba PEL_ODCIEN = PELERYNA.liczba("odcien", "Zmień kolor", -180, 180, 10, 0, "°"), PEL_NASYC = PELERYNA.liczba("nasyc", "Nasycenie", 0, 200, 10, 100, "%"), PEL_JASNO = PELERYNA.liczba("jasno", "Jasność", 40, 160, 10, 100, "%");
    public static final Liczba PEL_BLASK = PELERYNA.liczba("blask", "Świeci w ciemności", 0, 100, 10, 90, "%");
    public static final Wybor PEL_GIETA = PELERYNA.wybor("gieta", "Miękki materiał", 2, "Sztywny jak w grze", "Tylko moja peleryna", "Peleryny wszystkich graczy");
    public static final Liczba PEL_FALA = PELERYNA.liczba("fala", "Falowanie", 0, 200, 10, 100, "%");
    public static final Modul ROGI = new Modul(Dzial.STROJ, "rogi", "Rogi", false, "Sześć rodzajów rogów, z żarzącymi się końcami albo bez. Widzisz je tylko Ty.", "horns poroze licho demon baran krysztal");
    public static final Wybor ROGI_KSZT = ROGI.wybor("ksztalt", "Rodzaj", 0, "Gałęzie Licha", "Poroże Borowego", "Baranie", "Diabelskie", "Długie demona", "Kryształowe kolce");
    public static final Liczba ROGI_ROZM = ROGI.liczba("rozm", "Wielkość", 50, 160, 10, 100, "%");
    public static final Tak ROGI_SWIECA = ROGI.tak("swieca", "Żarzące się końce", true);
    public static final Kolor ROGI_KOL = ROGI.kolor("kolor", "Kolor żaru", 0xFF).gdyTak(() -> ROGI_SWIECA.v);

    // ---------------------------------------------------------------- Gra
    public static final Modul SPRINT = new Modul(Dzial.GRA, "sprint", "Stały sprint", true, "Biegniesz bez trzymania klawisza.", "toggle sprint bieg");
    public static final Modul SKRADANIE = new Modul(Dzial.GRA, "skradanie", "Skradanie na klik", false, "Jedno naciśnięcie włącza skradanie, drugie wyłącza.", "toggle sneak shift");

    public static final Modul ZOOM = new Modul(Dzial.GRA, "zoom", "Przybliżenie", true, "Trzymaj klawisz, żeby przybliżyć. Kółkiem zmienisz siłę.", "zoom luneta");
    public static final Klawisz ZOOM_KL = ZOOM.klawisz("klawisz", "Klawisz", GLFW.GLFW_KEY_C);
    public static final Liczba ZOOM_SILA = ZOOM.liczba("sila", "Siła", 1.5, 12, .5, 4, "×"), ZOOM_SZYB = ZOOM.liczba("szyb", "Płynność", 0, 100, 5, 60, "%");
    public static final Tak ZOOM_KOLKO = ZOOM.tak("kolko", "Zmiana kółkiem myszy", true), ZOOM_CZUL = ZOOM.tak("czul", "Wolniejsza mysz przy zbliżeniu", true), ZOOM_REKA = ZOOM.tak("reka", "Schowaj rękę", true);

    public static final Modul JASNOSC = new Modul(Dzial.GRA, "jasnosc", "Jasna noc", false, "Widać w jaskiniach i po zmroku bez pochodni. Przy włączonych shaderach nie działa, bo światło liczy paczka.", "fullbright gamma");
    public static final Liczba JASNOSC_SILA = JASNOSC.liczba("sila", "Siła", 10, 100, 5, 100, "%");

    public static final Modul OBRYS = new Modul(Dzial.GRA, "obrys", "Obrys bloku", true, "Ramka na bloku, na który patrzysz.", "block outline overlay");
    public static final Liczba OBRYS_GRUB = OBRYS.liczba("grub", "Grubość linii", 1, 8, .5, 3, " px"), OBRYS_WYP = OBRYS.liczba("wyp", "Wypełnienie", 0, 60, 5, 0, "%");
    public static final Tak OBRYS_PLYN = OBRYS.tak("plyn", "Płynne przejście między blokami", true);
    public static final Kolor OBRYS_KOL = OBRYS.kolor("kolor", "Kolor", 0xE0);

    public static final Modul KAMERA = new Modul(Dzial.GRA, "kamera", "Kamera", false, "Odległość w trzeciej osobie i ruchy obrazu.", "third person fov bobbing f5");
    public static final Liczba KAM_ODL = KAMERA.liczba("odl", "Odległość w trzeciej osobie", 1, 4, .5, 4, " kratki"), KAM_FOV = KAMERA.liczba("fov", "Zmiana kąta przy biegu", 0, 100, 5, 0, "%");
    public static final Tak KAM_PRZOD = KAMERA.tak("przod", "Pomijaj widok od przodu", true);
    public static final Modul ROZGLAD = new Modul(Dzial.GRA, "rozglad", "Rozglądanie", true, "Trzymaj klawisz i obracaj kamerę wokół siebie, a postać dalej biegnie prosto. Część serwerów tego zabrania. Na Hypixelu się nie włącza.", "freelook perspective kamera 360 obrot alt");
    public static final Klawisz ROZGLAD_KL = ROZGLAD.klawisz("klawisz", "Klawisz", GLFW.GLFW_KEY_LEFT_ALT);
    public static final Modul FIZYKA = new Modul(Dzial.GRA, "fizyka", "Przedmioty leżą na ziemi", false, "Wyrzucone rzeczy koziołkują w locie i kładą się płasko zamiast się kręcić.", "item physics itemphysics fizyka przedmioty wyrzucone");
    public static final Liczba FIZ_OBROT = FIZYKA.liczba("obrot", "Koziołkowanie", 0, 3, .1, 1, "×");

    public static final Modul PARTY = new Modul(Dzial.GRA, "party", "Party i rozmowa", true, true, "Zapraszasz znajomych kodem, rozmawiacie głosem i wchodzicie razem na serwer. Rozmowa jest szyfrowana, słyszy ją tylko party.", "party voice chat voicechat rozmowa glos mikrofon znajomi lobby");
    public static final Klawisz PARTY_OKNO = PARTY.klawisz("okno", "Otwórz party", GLFW.GLFW_KEY_O);
    public static final Tak PARTY_GLOS = PARTY.tak("glos", "Rozmowa głosowa", true);
    public static final Wybor PARTY_TRYB = PARTY.wybor("tryb", "Kiedy Cię słychać", 0, "Gdy trzymasz klawisz", "Gdy mówisz").gdyTak(() -> PARTY_GLOS.v);
    public static final Klawisz PARTY_MOW = PARTY.klawisz("mow", "Trzymaj i mów", GLFW.GLFW_KEY_V);
    public static final Klawisz PARTY_CICHO = PARTY.klawisz("cicho", "Wycisz swój mikrofon", GLFW.GLFW_KEY_UNKNOWN);
    public static final Liczba PARTY_PROG = PARTY.liczba("prog", "Od jakiej głośności", 2, 100, 2, 14, "").gdyTak(() -> PARTY_GLOS.v && PARTY_TRYB.v == 1);
    public static final Liczba PARTY_CZUL = PARTY.liczba("czul", "Głośność mikrofonu", 20, 300, 10, 100, "%").gdyTak(() -> PARTY_GLOS.v), PARTY_GLOSNOSC = PARTY.liczba("glosnosc", "Głośność rozmowy", 0, 200, 5, 100, "%").gdyTak(() -> PARTY_GLOS.v);
    public static final Tak PARTY_RAZEM = PARTY.tak("razem", "Idź za party bez pytania", false);
    public static final Opcja.Schowek PARTY_MIK = PARTY.dodaj(new Opcja.Schowek("mikrofon"));
    static { PARTY.widac = pl.licho.siec.Lobby::jest; }

    public static final Modul POWT = new Modul(Dzial.GRA, "powtorki", "Powtórki", false, "Nagrywa całą grę od wejścia na serwer albo do świata. Potem obejrzysz ją z każdej strony, zwolnisz i zapiszesz jako film.", "replay powtorki nagrywanie film youtube tiktok kamera");
    public static final Klawisz POW_KL = POWT.klawisz("klawisz", "Zaznacz ważny moment", GLFW.GLFW_KEY_F7);
    public static final Liczba POWT_ILE = POWT.liczba("ile", "Ile ostatnich nagrań trzymać", 3, 100, 1, 20, "");

    public static final Modul MIKSER = new Modul(Dzial.GRA, "mikser", "Głośność po kawałku", true, "Osobny suwak na to, co najbardziej hałasuje. Reszta gry zostaje tak głośna, jak była.", "sound mixer dzwiek ciszej wybuchy totem elytra deszcz portal");
    public static final Liczba GL_WYBUCH = gl("wybuch", "Wybuchy i TNT"), GL_KOTW = gl("kotw", "Kotwice odrodzenia"), GL_TOTEM = gl("totem", "Totemy"), GL_LOT = gl("lot", "Lot na skrzydłach"), GL_RACA = gl("raca", "Fajerwerki"), GL_MACE = gl("mace", "Buława i kule wiatru"), GL_CIOS = gl("cios", "Ciosy i zamachy"),
        GL_POGODA = gl("pogoda", "Deszcz i burza"), GL_PORTAL = gl("portal", "Portale"), GL_MASZ = gl("maszyny", "Tłoki, podajniki i wagoniki"), GL_WIES = gl("wies", "Wieśniacy"), GL_ZWIERZ = gl("zwierz", "Zwierzęta");
    /** W tej samej kolejności, w której przydziela je pl.licho.Mikser. */
    public static final Liczba[] GL = {GL_WYBUCH, GL_KOTW, GL_TOTEM, GL_LOT, GL_RACA, GL_MACE, GL_CIOS, GL_POGODA, GL_PORTAL, GL_MASZ, GL_WIES, GL_ZWIERZ};
    private static Liczba gl(String id, String n) { return MIKSER.liczba(id, n, 0, 100, 5, 100, "%"); }
    public static final Modul POGODA = new Modul(Dzial.GRA, "pogoda", "Bez pogody", false, "Deszcz i śnieg znikają z ekranu. Trochę więcej FPS.", "weather rain deszcz");
    public static final Modul MGLA = new Modul(Dzial.GRA, "mgla", "Bez mgły", false, "Widać czysto aż do końca zasięgu. W wodzie, lawie i przy ślepocie mgła zostaje.", "fog");
    public static final Modul NAZWY = new Modul(Dzial.GRA, "nazwy", "Nametagi", true, "Ładniejsze nicki nad graczami: płytka, twarz ze skina, ping i koledzy.", "nametag nick ping kolega znajomi tag");
    public static final Wybor NAZ_STYL = NAZWY.wybor("styl", "Wygląd", 0, "Płytka", "Ramka", "Listwa z boku", "Szkło", "Mgiełka", "Same litery z obrysem", "Same litery");
    public static final Liczba NAZ_WIELKOSC = NAZWY.liczba("wielkosc", "Wielkość", 50, 150, 10, 100, "%"), NAZ_WYS = NAZWY.liczba("wys", "Wyżej nad głową", 0, 60, 5, 5, " cm");
    public static final Tak NAZ_LICHO = NAZWY.tak("licho", "Ikonka przy graczach Licha", true);
    public static final Tak NAZ_BLISKO = NAZWY.tak("blisko", "Mniejszy z bliska", true);
    public static final Liczba NAZ_KRYCIE = NAZWY.liczba("krycie", "Krycie tła", 10, 100, 5, 60, "%").gdyTak(() -> NAZ_STYL.v < 5);
    public static final Kolor NAZ_TLO = NAZWY.wlasny("tlo", "Tło", 0xFF14110A).gdyTak(() -> NAZ_STYL.v < 5);
    public static final Wybor NAZ_AKCENT = NAZWY.wybor("akcent", "Kolor paska i ramki", 0, "Kolor klienta", "Własny", "Kolor drużyny").gdyTak(() -> NAZ_STYL.v < 3);
    public static final Kolor NAZ_KOLOR = NAZWY.wlasny("kolor", "Pasek i ramka", 0xFFE23B2E).gdyTak(() -> NAZ_STYL.v < 3 && NAZ_AKCENT.v == 1);
    public static final Tak NAZ_CIEN = NAZWY.tak("cien", "Cień pod literami", true).gdyTak(() -> NAZ_STYL.v != 5), NAZ_GLOWA = NAZWY.tak("glowa", "Twarz gracza", true);
    public static final Wybor NAZ_PING = NAZWY.wybor("ping", "Ping", 1, "Wyłączony", "Kreski", "Liczba");
    public static final Wybor NAZ_MOJ = NAZWY.wybor("moj", "Twój nick", 2, "Jak u innych", "Z logo Licha", "Logo i płynący kolor", "Logo i tęcza");
    public static final Klawisz NAZ_KOLEGA = NAZWY.klawisz("kolega", "Dodaj kolegę, na którego patrzysz", GLFW.GLFW_KEY_UNKNOWN);
    public static final Kolor NAZ_KOLEGI = NAZWY.wlasny("kolegi", "Kolor kolegów", 0xFFFF5D6C);
    public static final Tak NAZ_KOLNICK = NAZWY.tak("kolnick", "Nick kolegi w tym kolorze", true);
    public static final Opcja.Schowek NAZ_LISTA = NAZWY.dodaj(new Opcja.Schowek("lista"));
    public static final Modul NICK = new Modul(Dzial.GRA, "nick", "Własny nick w trzeciej osobie", true, "Widzisz nad głową to, co widzą inni.", "nametag f5");
    public static final Modul SORT = new Modul(Dzial.GRA, "sortowanie", "Sortowanie rzeczy", false, "Układa ekwipunek i skrzynie jednym guzikiem. Niektóre serwery tego zabraniają, więc najpierw sprawdź regulamin.", "inventory sorter eq sort ekwipunek skrzynia chest porzadek uloz");
    public static final Klawisz SORT_KL = SORT.klawisz("klawisz", "Ułóż rzeczy", GLFW.GLFW_KEY_R);
    public static final Wybor SORT_JAK = SORT.wybor("jak", "Kolejność", 0, "Pod walkę", "Najwięcej na początku", "Według nazwy");
    public static final Tak SORT_PASEK = SORT.tak("pasek", "Układaj też pasek na dole", false), SORT_GUZIK = SORT.tak("guzik", "Guzik przy oknie", true);
    public static final Liczba SORT_TEMPO = SORT.liczba("tempo", "Szybkość układania", 3, 15, 3, 6, "");
    public static final Modul CZAT = new Modul(Dzial.GRA, "czat", "Lepszy czat", true, "Godzina przy wiadomości, dłuższa historia i lżejsze tło.", "chat timestamp");
    public static final Tak CZAT_GODZ = CZAT.tak("godz", "Godzina przy wiadomości", false), CZAT_HIST = CZAT.tak("hist", "Długa historia (2000 linii)", true);
    public static final Liczba CZAT_TLO = CZAT.liczba("tlo", "Tło", 0, 100, 5, 60, "%");

    // ---------------------------------------------------------------- FPS
    public static final String TUNE_APPLY = "Dopasuj i zastosuj";
    public static final Modul TUNE = new Modul(Dzial.FPS, "tune", "Licho Tune", true, true, "Wybierz priorytet i wygląd. Model uczy się czasu klatki na tym komputerze w trakcie gry. Dane zostają w pamięci gry.", "ai gpu cpu ram auto hardware preferencje wyglad");
    public static final Wybor TUNE_CEL = TUNE.wybor("cel", "Priorytet", 0, "Wysokie FPS", "Płynny obraz", "Szczegóły świata");
    public static final Wybor TUNE_STYL = TUNE.wybor("styl", "Paleta i sceneria", 0, "Zostaw mój styl", "Zorza", "Zachód", "Kwitnąca wiśnia", "Noc polarna");
    public static final Tak TUNE_RUCH = TUNE.tak("ruch", "Spokojne menu", false);
    public static final Tak TUNE_MAPA = TUNE.tak("mapa", "Zachowaj moją tapetę", false);
    public static final Tak TUNE_WALKA = TUNE.tak("walka", "Zachowaj moją broń i finisher", true);
    public static final Modul ARENA = new Modul(Dzial.FPS, "arena", "Gęsty tłum", false, "Ogranicz odległe zwierzęta, osadników, ozdoby i przedmioty. Gracze i wrogowie zachowują swój zasięg.", "crowd performance fps arena");
    public static final Liczba ARENA_ODL = ARENA.liczba("odl", "Zasięg detali", 5, 32, 1, 8, " m");
    public static final Tak ARENA_STOS = ARENA.tak("stos", "Jeden model na stos", true);
    public static final Tak ARENA_AUTO = ARENA.tak("auto", "Tylko w dużym tłumie", true);
    public static final Tak ARENA_SPRINT = ARENA.tak("sprint", "Sprint • prostsze zbroje mobów", false);
    public static final Tak ARENA_CACHE = ARENA.tak("pamiec", "Pamięć nieruchomych mobów", false);
    public static final Modul GOTOWE = new Modul(Dzial.FPS, "gotowe", "Gotowe ustawienia", true, true, "Turniej ustawia 5 chunków, zwykłą broń i niebo, wyłącza cienie i część ozdób. Na dole przywrócisz swoje ustawienia.", "preset grafika boost fps");
    public static final Modul PRZYSP = new Modul(Dzial.FPS, "przysp", "Przyspieszacze Licha", true, "Nasze własne dodatki do FPS. Obraz zostaje taki sam, tylko karta i procesor nie robią dwa razy tej samej pracy.", "accelerator boost optymalizacja plugin szybko");
    public static final Tak PRZ_HUD = PRZYSP.tak("hud", "HUD z pamięci", true);
    public static final Liczba PRZ_HUD_ILE = (Liczba) PRZYSP.liczba("hudile", "Odświeżanie HUD-u", 30, 240, 10, 120, " razy/s").gdyTak(() -> PRZ_HUD.v);
    public static final Tak PRZ_WIDOK = PRZYSP.tak("widok", "Mądrzejsze liczenie świata", true), PRZ_SCIANKI = PRZYSP.tak("scianki", "Pomijaj tył przedmiotów", true), PRZ_DALEKO = PRZYSP.tak("daleko", "Dalekie przedmioty bez grubości", true).gdyTak(() -> pl.licho.ust.Moduly.PRZ_SCIANKI.v), PRZ_BLYSK = PRZYSP.tak("blysk", "Dalecy gracze bez błysku zaklęć", true), PRZ_NICKI = PRZYSP.tak("nicki", "Nicki układane tylko po zmianie", true), PRZ_SKORY = PRZYSP.tak("skory", "Skórki graczy rysowane razem", true), PRZ_PLOT = PRZYSP.tak("plot", "Mniej czekania na kartę", true), PRZ_PUSTE = PRZYSP.tak("puste", "Bez pustych kroków gry", true), PRZ_EKRAN = PRZYSP.tak("ekran", "Spóźniona klatka nie czeka na ekran", true), PRZ_PRZEDM = PRZYSP.tak("przedm", "Przedmioty liczone całymi paczkami", true), PRZ_WYSYLKA = PRZYSP.tak("wysylka", "Krótsza droga do karty", true), PRZ_SPRZAT = PRZYSP.tak("sprzat", "Sprzątanie świata tylko, gdy trzeba", true), PRZ_POSW = PRZYSP.tak("poswiata", "Poświata broni bez powtórek", true), PRZ_SWIATLO = PRZYSP.tak("swiatlo", "Cząstki pamiętają swoje światło", true), PRZ_IRIS = PRZYSP.tak("iris", "Bez pracy na zapas dla shaderów", true), PRZ_NAPISY = PRZYSP.tak("napisy", "Napisy układane tylko po zmianie", true), PRZ_PLOTNA = PRZYSP.tak("plotna", "Bez przepinania obrazu", true), PRZ_SWIATLA = PRZYSP.tak("swiatla", "Poświata i smugi układane 240 razy/s", true), PRZ_KOLEJKA = PRZYSP.tak("kolejka", "Obraz ma pierwszeństwo przed pracą w tle", false);
    public static final Modul PILNUJ = new Modul(Dzial.FPS, "pilnuj", "Pilnuj FPS", false, "Gdy klatki spadają, Licho samo przycina ozdoby, dalekie istoty i cząstki. Gdy jest luźniej, oddaje je z powrotem.", "auto adaptive fps guard");
    public static final Liczba PILN_CEL = PILNUJ.liczba("cel", "Tyle FPS ma być", 30, 1200, 10, 120, "");
    public static final Modul TLO_FPS = new Modul(Dzial.FPS, "tlofps", "Oszczędzaj komputer", true, "W grze FPS nie mają limitu. Gdy przełączysz okno, gra zwalnia i oddaje moc innym programom.", "dynamic fps afk background limit tło procesor");
    public static final Tak TLO_EKRAN = TLO_FPS.tak("ekran", "Tyle klatek, ile pokaże ekran", false);
    public static final Liczba TLO_LIMIT = TLO_FPS.liczba("limit", "FPS w tle", 1, 60, 1, 15, "");
    public static final Modul ISTOTY = new Modul(Dzial.FPS, "istoty", "Zasięg istot", false, "Dalekie istoty nie są rysowane. Dużo daje przy farmach i tłumie.", "entity distance culling");
    public static final Liczba IST_GRACZE = ISTOTY.liczba("gracze", "Gracze", 16, 256, 8, 128, " kratek"), IST_MOBY = ISTOTY.liczba("moby", "Zwierzęta i potwory", 8, 128, 4, 48, " kratek"), IST_PRZEDM = ISTOTY.liczba("przedm", "Przedmioty i kule XP", 4, 96, 4, 24, " kratek"), IST_OZDOBY = ISTOTY.liczba("ozdoby", "Ramki, obrazy, stojaki", 4, 128, 4, 32, " kratek");
    public static final Modul KLOCKI = new Modul(Dzial.FPS, "klocki", "Zasięg skrzyń i tabliczek", false, "Ogranicza rysowanie skrzyń, tabliczek i główek w dużych bazach.", "block entity chest sign");
    public static final Liczba KLO_ODL = KLOCKI.liczba("odl", "Najdalej", 8, 128, 4, 40, " kratek");
    public static final Modul PYLY = new Modul(Dzial.FPS, "pyly", "Limit cząsteczek gry", true, "Pilnuje, żeby wybuchy i mikstury nie zjadały FPS.", "particles limit");
    public static final Liczba PYL_LIMIT = PYLY.liczba("limit", "Najwięcej naraz", 0, 8000, 100, 2000, "");
    public static final Tak PYL_WYBUCH = PYLY.tak("wybuch", "Pokazuj wybuchy", true), PYL_BLOK = PYLY.tak("blok", "Pokazuj kruszenie bloków", true), PYL_MIKST = PYLY.tak("mikst", "Pokazuj bąbelki mikstur", true), PYL_LEKKO = PYLY.tak("lekko", "Dalekie cząsteczki bez zderzeń z blokami", true);
    public static final Modul NICKI = new Modul(Dzial.FPS, "nicki", "Zasięg nicków", false, "Nicki dalekich graczy nie są rysowane.", "nametag distance");
    public static final Liczba NICKI_ODL = NICKI.liczba("odl", "Najdalej", 8, 64, 4, 32, " kratek");

    // ---------------------------------------------------------------- Wygląd
    public static final Modul WYGLAD = new Modul(Dzial.WYGLAD, "wyglad", "Wygląd klienta", true, true, "Kolor i logo widać wszędzie: w menu, na HUD-zie i w efektach.", "kolor akcent logo motyw theme jezyk language english polski");
    public static final Wybor JEZYK = WYGLAD.wybor("jezyk", "Język / Language", 0, "Automatycznie", "Polski", "English");
    public static final Kolor AKCENT = WYGLAD.wlasny("akcent", "Kolor klienta", 0xFFF2CB2E);
    public static final Tak PACZKA_SERWERA = WYGLAD.tak("serwer", "Paczka serwera wygrywa z naszym wyglądem", true);
    public static final Wybor LOGO = WYGLAD.wybor("logo", "Logo", 0, "Leśne", "Samo oko", "Złe");
    public static final Modul MENU = new Modul(Dzial.WYGLAD, "menu", "Menu", true, true, "Jak wygląda i zachowuje się to okno.", "gui klawisz skala blur");
    public static final Klawisz MENU_KL = MENU.klawisz("klawisz", "Klawisz menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
    public static final Wybor MENU_SKALA = MENU.wybor("skala", "Wielkość", 1, "Mniejsze", "Zwykłe", "Większe");
    public static final Liczba MENU_CIEN = MENU.liczba("cien", "Przyciemnienie gry", 0, 90, 5, 40, "%");
    public static final Tak MENU_BLUR = MENU.tak("blur", "Rozmyj grę za kartami", true), MENU_DZW = MENU.tak("dzwiek", "Dźwięk menu", true), MENU_ANIM = MENU.tak("anim", "Animacje", true), MENU_KLAW = MENU.tak("klaw", "Klawiatura Licha w ustawieniach gry", true);

    public static final Modul SPOKOJ = new Modul(Dzial.WYGLAD, "spokoj", "Mniej ruchu", false, "Dla tych, którym szybki ruch na ekranie przeszkadza. Menu nie skacze, tapeta stoi, a ekran mniej się trzęsie.", "reduced motion choroba lokomocyjna animacje dostepnosc");
    static final Opcja.Schowek SPOKOJ_PRZED = SPOKOJ.dodaj(new Opcja.Schowek("przed"));
    public static final Modul CZCIONKI = new Modul(Dzial.WYGLAD, "czcionki", "Czcionki", true, true, "Osobno dla menu i HUD-u Licha, osobno dla całej gry: czatu, nicków i przycisków.", "font litery napisy pismo tekst ttf");
    public static final Opcja.Nazwa CZC_KLIENTA = CZCIONKI.nazwa("klienta", "Menu i HUD Licha", "Licho"), CZC_GRY = CZCIONKI.nazwa("gry", "Cała gra", "");
    public static final Tak CZC_GRUBA = CZCIONKI.tak("gruba", "Grube litery w menu i na HUD-zie", false), CZC_GRY_GRUBA = CZCIONKI.tak("grygruba", "Grube litery w całej grze", false).gdyTak(() -> !CZC_GRY.v.isEmpty());
    public static final Liczba CZC_GRY_ROZM = CZCIONKI.liczba("gryrozm", "Wielkość liter w całej grze", 80, 130, 5, 100, "%").gdyTak(() -> !CZC_GRY.v.isEmpty());

    public static final Modul START = new Modul(Dzial.WYGLAD, "start", "Ekran startowy i tapety", true, "Ruchome tapety w menu gry. Możesz też dodać własny obrazek.", "title screen menu glowne tlo tapeta wallpaper deszcz las samuraj swiatynia");
    public static final Opcja.Nazwa START_TAPETA = START.nazwa("tapeta", "Tapeta", "swiatynia");
    public static final Tak START_RUCH = START.tak("ruch", "Obraz rusza się za kursorem", true);
    public static final Liczba START_GLEBIA = START.liczba("glebia", "Głębia 3D", 0, 200, 10, 100, "%").gdyTak(() -> START_RUCH.v);
    public static final Wybor START_DESZCZ = START.wybor("deszcz", "Deszcz", 0, "Jak na tapecie", "Zawsze", "Bez deszczu"), START_PLATKI = START.wybor("platki", "W powietrzu", 0, "Jak na tapecie", "Nic", "Płatki wiśni", "Iskry", "Śnieg", "Świetliki", "Bąbelki", "Jesienne liście");
    public static final Tak START_BURZA = START.tak("burza", "Czasem błyśnie i zagrzmi", true).gdyTak(() -> START_DESZCZ.v != 2);
    public static final Liczba START_GLOS = START.liczba("glos", "Głośność deszczu", 0, 100, 5, 35, "%");
    public static final Tak START_KSIEZYC = START.tak("ksiezyc", "Księżyc ma twarz Licha", true), START_POSTAC = START.tak("postac", "Moja postać na ekranie startowym", true), START_OSTATNI = START.tak("ostatni", "Przycisk powrotu na ostatni serwer", true);
    public static final Wybor START_ZMIANA = START.wybor("zmiana", "Zmieniaj tapetę", 0, "Nie", "Po każdym włączeniu gry", "Co minutę");
    public static final Modul PAUZA = new Modul(Dzial.WYGLAD, "pauza", "Menu pod ESC", true, "Pauza w stylu Licha, z Twoją postacią i nazwą świata.", "escape pause przerwa menu gry");
    public static final Wybor PAUZA_TLO = PAUZA.wybor("tlo", "Tło", 0, "Widać grę", "Rozmyta gra", "Tapeta");
    public static final Liczba PAUZA_CIEN = PAUZA.liczba("cien", "Przyciemnienie", 0, 100, 5, 70, "%").gdyTak(() -> PAUZA_TLO.v != 2);
    public static final Tak PAUZA_POSTAC = PAUZA.tak("postac", "Moja postać", true), PAUZA_PEWNE = PAUZA.tak("pewne", "Pytaj, zanim rozłączy z serwerem", true);
    public static final Modul INTERFEJS = new Modul(Dzial.WYGLAD, "interfejs", "Przyciski i paski gry", true, "Przyciski, okienka i pasek przedmiotów w stylu Licha. Zmiana przeładuje grafikę gry.", "gui hotbar resource pack tekstury");
    public static final Tak INT_OKNA = INTERFEJS.tak("okna", "Ciemny ekwipunek i skrzynie", true);

    public static final Modul OKNA = new Modul(Dzial.WYGLAD, "okna", "Ekwipunek i skrzynie", true, "Twoja tapeta stoi w tle ekwipunku, craftingu, skrzyń i pieców, a okna mają rogi i oko Licha.", "inventory crafting chest skrzynia stol tlo tapeta okno gui container");
    public static final Wybor OKN_TLO = OKNA.wybor("tlo", "Tło", 0, "Tapeta", "Tapeta w samym oknie", "Rozmyta gra", "Widać grę");
    public static final Tak OKN_WALKA = OKNA.tak("walka", "W walce pokazuj grę", true).gdyTak(() -> OKN_TLO.v == 0);
    public static final Liczba OKN_JASNO = OKNA.liczba("jasno", "Jasność tapety", 20, 100, 5, 65, "%").gdyTak(() -> OKN_TLO.v < 2), OKN_CIEN = OKNA.liczba("cien", "Przyciemnienie okna", 0, 100, 5, 40, "%").gdyTak(() -> INT_OKNA.v);
    public static final Tak OKN_ROGI = OKNA.tak("rogi", "Rogi i oko Licha", true).gdyTak(() -> INT_OKNA.v);

    public static final Modul NAJAZD = new Modul(Dzial.WYGLAD, "najazd", "Efekty pod kursorem", true, "Przyciski, przedmioty i okienka reagują, gdy na nie najedziesz.", "hover myszka najechanie animacje przyciski ekwipunek hotbar iskry");
    public static final Tak NAJ_PRZYCISKI = NAJAZD.tak("przyciski", "Oko otwiera się na przycisku", true), NAJ_SLOTY = NAJAZD.tak("sloty", "Przedmiot rośnie pod kursorem", true);
    public static final Liczba NAJ_ROZM = NAJAZD.liczba("rozm", "Jak bardzo rośnie", 105, 170, 5, 130, "%").gdyTak(() -> NAJ_SLOTY.v);
    public static final Tak NAJ_RAMKA = NAJAZD.tak("ramka", "Złota ramka płynie za kursorem", true), NAJ_PASEK = NAJAZD.tak("pasek", "Płynny pasek przedmiotów", true), NAJ_DYMKI = NAJAZD.tak("dymki", "Opisy wyskakują", true), NAJ_ISKRY = NAJAZD.tak("iskry", "Iskry przy kliknięciu", true);
    public static final Liczba NAJ_SZYB = NAJAZD.liczba("szyb", "Szybkość", .4, 2.5, .1, 1, "×");

    private static boolean niebo() { return NIEBO_KTORE.v > 0; }
    private static boolean zywe() { return niebo(); }
    private static boolean dlugi() { return pl.licho.hud.Celownik.kreski(CEL_STYL.v); }

    static {
        INTERFEJS.poZmianie = pl.licho.Gra::interfejs;
        TUNE.akcja(TUNE_APPLY, Tune::zastosuj);
        TUNE.akcja("Sprzęt i czas klatki", Tune::informacje);
        TUNE.akcja("Wyzeruj naukę", Tune::reset);
        TUNE.akcja("Wróć do moich ustawień", Gotowe::cofnij);
        GOTOWE.akcja("Sprint • najwyższe FPS", Gotowe::sprint);
        GOTOWE.akcja("Arena • tłum i PvP", Gotowe::arena);
        GOTOWE.akcja("Dobierz do mojego komputera", Gotowe::dobierz); GOTOWE.akcja("Turniej • 5 chunków", Gotowe::turniej); GOTOWE.akcja("Najwięcej FPS", () -> Gotowe.zestaw(0)); GOTOWE.akcja("Równowaga", () -> Gotowe.zestaw(1)); GOTOWE.akcja("Najładniej", () -> Gotowe.zestaw(2));
        PARTY.akcja("Otwórz party", () -> { var mc = net.minecraft.client.Minecraft.getInstance(); mc.setScreen(new pl.licho.siec.EkranParty(mc.screen)); });
        POWT.akcja("Otwórz powtórki", () -> { var mc = net.minecraft.client.Minecraft.getInstance(); if (mc.level == null) mc.setScreen(new pl.licho.powtorki.EkranPowtorek(mc.screen)); });
        GOTOWE.akcja("Wróć do moich ustawień", Gotowe::cofnij);
        MENU.akcja("Wszystkie klawisze", () -> { var mc = net.minecraft.client.Minecraft.getInstance(); mc.setScreen(new pl.licho.gui.Klawiatura(mc.screen)); });
        CZCIONKI.poZmianie = pl.licho.Pismo::zmiana;
        CZCIONKI.akcja("Otwórz folder na własne czcionki", () -> { try { java.nio.file.Files.createDirectories(pl.licho.Pismo.FOLDER); } catch (java.io.IOException ignored) { } net.minecraft.util.Util.getPlatform().openPath(pl.licho.Pismo.FOLDER); });
        CZCIONKI.akcja("Wczytaj czcionki z folderu", () -> { pl.licho.Pismo.szukaj(); pl.licho.Pismo.zmiana(); });
        PRZYSP.poZmianie = pl.licho.szybko.Ekran::odswiez;
        WYGLAD.poZmianie = () -> { Styl.wyczyscNapisy(); Styl.akcent = AKCENT.kolor() | 0xFF000000; if (pl.licho.Paczki.jest()) pl.licho.bron.Kolorki.odswiez(); };
    }
    private static void grupa(String n, Modul... m) { int i = 0; for (Modul x : m) { x.grupa = n; x.kolej = ++i; } }
    private static void chwilowe() {
        SKUPIENIE.poZmianie = () -> Chwilowe.ustaw(SKUPIENIE.wl, SKUP_PRZED, () -> {
            if (SKUP_SMUGI.v) SLAD.wl = KREGI.wl = false;
            if (SKUP_POWIETRZE.v) POWIETRZE.wl = WYSOKO.wl = SLEPIA.wl = WPOG.wl = false;
            if (SKUP_STROJ.v) MALA.wl = SKORA.wl = BRZEG.wl = POWIDOK.wl = KRAZY.wl = PROMIENIE.wl = AUREOLA.wl = ZLEOKO.wl = ROZPAD.wl = CZAPKA.m.wl = SKRZYDLA.m.wl = AURA.m.wl = KAPELUSZ.wl = PELERYNA.wl = ROGI.wl = false;
            if (SKUP_CIOSY.v) BLYSK.wl = CZASTKI.wl = ENERGIA.wl = OKO.wl = FINISHER.wl = false;
            if (SKUP_NIEBO.v) NIEBO.wl = false;
        }, SLAD, KREGI, POWIETRZE, WYSOKO, SLEPIA, SKORA, BRZEG, POWIDOK, KRAZY, PROMIENIE, AUREOLA, ZLEOKO, ROZPAD, CZAPKA.m, SKRZYDLA.m, AURA.m, MALA, KAPELUSZ, PELERYNA, ROGI, BLYSK, CZASTKI, ENERGIA, OKO, FINISHER, NIEBO, WPOG);
        SPOKOJ.poZmianie = () -> Chwilowe.ustaw(SPOKOJ.wl, SPOKOJ_PRZED, () -> {
            MENU_ANIM.v = START_RUCH.v = START_BURZA.v = false; START_PLATKI.v = 0; NAJAZD.wl = false; WIDOK.wl = true; WID_WSTRZAS.v = 0; CEL_RUCH.v = 0;
        }, MENU, START, NAJAZD, WIDOK, CELOWNIK);
    }
    private static void grupy() {
        grupa("Ubrania i dodatki", PELERYNA, SKRZYDLA.m, ELYTRA.m, CZAPKA.m, ZWIERZ.m, AURA.m, MALA, ROGI, KAPELUSZ); grupa("Efekty na postaci", WYGLADY, SKORA, BRZEG, POWIDOK, PROMIENIE, AUREOLA, KRAZY, ZLEOKO, ROZPAD);
        for (Modul x : WSZYSTKIE) if (x.grupa.equals("Efekty na postaci")) x.miejsce = Dzial.STROJ;
        grupa("Za postacią i pod nogami", SLAD, KREGI); grupa("Po zabójstwie", FINISHER, OKO); grupa("Gdy bijesz", BLYSK, CZASTKI, ZNACZNIK, ENERGIA); grupa("Świat wokół", NIEBO, WPOG, POWIETRZE, WYSOKO, SLEPIA); grupa("Wszystko naraz", EFEKTY);
        grupa("Paski życia", pl.licho.hud.Hud.ZYCIE, pl.licho.hud.Hud.GLOD, pl.licho.hud.Hud.PANCERZ, pl.licho.hud.Hud.POWIETRZE, pl.licho.hud.Hud.DOSW);
        grupa("Walka", pl.licho.hud.Hud.CEL, pl.licho.hud.Hud.WYNIK, pl.licho.hud.Hud.COMBO, pl.licho.hud.Hud.ZASIEG, pl.licho.hud.Hud.CPS, pl.licho.hud.Hud.ODNOW);
        grupa("Co masz przy sobie", pl.licho.hud.Hud.ZBROJA, pl.licho.hud.Hud.ZAPASY, pl.licho.hud.Hud.MIKSTURY);
        grupa("Na start", PVP_GOTOWE, SKUPIENIE, TUNE, GOTOWE, PRZYSP); grupa("Celowanie i trafienia", CELOWNIK, CEL_BRONIE, WSKAZ, TRAFIENIE, DZWIEKI, KOLTRAF, HITBOXY, MOBY); grupa("Ręka i ekran", REKA, WIDOK, MYSZ); grupa("Ostrzeżenia", MALO, TOTEMY, TNT);
        grupa("Miecz", BRON, POSW, RUCHY); grupa("Inne przedmioty", KOLORKI, TARCZA, KRYSZTAL, KOTWICA);
        grupa("Znajomi", PARTY); grupa("Nagrywanie", POWT); grupa("Chodzenie", SPRINT, SKRADANIE); grupa("Co widzisz", ZOOM, ROZGLAD, FIZYKA, JASNOSC, KAMERA, OBRYS, POGODA, MGLA); grupa("Nicki nad głową", NAZWY, NICK); grupa("Dźwięk i czat", MIKSER, CZAT); grupa("Co masz przy sobie", SORT);
        grupa("Płynność", ARENA, PILNUJ, TLO_FPS); grupa("Jak daleko rysować", ISTOTY, KLOCKI, NICKI, PYLY);
        grupa("Klient", WYGLAD, MENU, CZCIONKI, SPOKOJ); grupa("Ekrany gry", START, PAUZA, OKNA, INTERFEJS, NAJAZD);
    }
    /** Nagłówki działów w kolejności pokazywania. Funkcje bez nagłówka stoją na końcu pod "Informacje" albo bez niczego. */
    public static final java.util.List<String> GRUPY = java.util.List.of("Na start", "Klient", "Ubrania i dodatki", "Efekty na postaci", "Za postacią i pod nogami", "Gdy bijesz", "Po zabójstwie", "Świat wokół", "Wszystko naraz", "Paski życia", "Walka", "Co masz przy sobie", "Informacje", "Celowanie i trafienia", "Ręka i ekran", "Ostrzeżenia", "Miecz", "Inne przedmioty", "Znajomi", "Nagrywanie", "Chodzenie", "Co widzisz", "Nicki nad głową", "Dźwięk i czat", "Płynność", "Jak daleko rysować", "Ekrany gry", "");
    public static void start() {
        pl.licho.hud.Hud.start();
        grupy(); for (Modul m : WSZYSTKIE) if (m.dzial == Dzial.HUD && m.grupa.isEmpty()) m.grupa = "Informacje";
        chwilowe();
    }

    /** Jednorazowo po aktualizacji do 0.2: stare domyślne dodatki, które psuły wygląd, wracają do nowych wartości. */
    static void nowyWyglad() {
        KOL_BLASK.v = false;
        if (KOL_ROZM.v == 60) KOL_ROZM.domyslna();
        if (KOL_WYS.v == 70) KOL_WYS.domyslna();
        pl.licho.hud.Hud.ZBR_POZIOMO.v = true;
        for (Modul m : new Modul[]{pl.licho.hud.Hud.ZYCIE, pl.licho.hud.Hud.GLOD, pl.licho.hud.Hud.PANCERZ, pl.licho.hud.Hud.POWIETRZE, pl.licho.hud.Hud.DOSW, pl.licho.hud.Hud.KOORD, pl.licho.hud.Hud.KLAWISZE}) m.wl = false;
        pl.licho.hud.Hud.noweMiejsca();
    }
}
