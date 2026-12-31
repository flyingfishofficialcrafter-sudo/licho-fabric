package pl.licho.hud;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import pl.licho.Paczki;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.gui.Menu;
import pl.licho.ust.Modul;
import pl.licho.ust.Modul.Dzial;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Wszystkie napisy na ekranie gry. */
public final class Hud {
    public static final List<Element> ELEMENTY = new ArrayList<>();
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Rys R = new Rys();
    public static final long START = pl.licho.Zegar.ms();
    private Hud() { }

    private static Modul hud(String id, String n, boolean wl, String opis, String slowa) { return new Modul(Dzial.HUD, id, n, wl, opis, slowa); }

    public static final Modul ZNAK = hud("znak", "Znak Licha", true, "Małe Licho w rogu, a obok niego FPS i ping.", "logo watermark");
    public static final Modul PARTY_L = hud("partylista", "Party na ekranie", true, "Kto jest z Tobą w party i kto teraz mówi.", "party voice glos lista znajomi");
    static { PARTY_L.widac = pl.licho.siec.Lobby::jest; }
    public static final Modul WYSPA = hud("wyspa", "Wyspa u góry", true, "Mała tabliczka na środku u góry: zegar, muzyka i to, co ważne w grze. Rozwija się, gdy coś się dzieje.", "dynamic island notch powiadomienia wiadomosci");
    public static final Opcja.Wybor W_SPOKOJ = WYSPA.wybor("spokoj", "Gdy nic się nie dzieje", 0, "Zegar", "FPS i ping", "Samo oko", "Schowaj");
    public static final Opcja.Tak W_WALKA = WYSPA.tak("walka", "Zabójstwa i Twoje totemy", true), W_EFEKT = WYSPA.tak("efekt", "Koniec mikstury", true), W_CZAT = WYSPA.tak("czat", "Ktoś pisze Twój nick", true), W_ZDJECIE = WYSPA.tak("zdjecie", "Zapisane zdjęcie", true), W_SERWER = WYSPA.tak("serwer", "Serwer nie odpowiada", true);
    public static final Opcja.Wybor W_STYL = WYSPA.wybor("stylZegara","Styl zegara",0,"Lekki","Sam tekst","Klasyczny");
    public static final Modul MUZYKA = hud("muzyka", "Muzyka ze Spotify", true, "Na wyspie widzisz, co leci, a pod klawiszem masz okienko z przyciskami. Bez logowania: Licho pyta o to Windowsa.", "spotify piosenka utwor music song odtwarzacz");
    public static final Opcja.Klawisz M_OKNO = MUZYKA.klawisz("okno", "Otwórz okienko", org.lwjgl.glfw.GLFW.GLFW_KEY_M), M_PAUZA = MUZYKA.klawisz("pauza", "Pauza albo dalej", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN), M_DALEJ = MUZYKA.klawisz("dalej", "Następna piosenka", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN), M_WSTECZ = MUZYKA.klawisz("wstecz", "Poprzednia piosenka", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN);
    public static final Opcja.Tak M_DUZE = MUZYKA.tak("duze", "Rozwiń wyspę przy nowej piosence", true), M_KOLOR = MUZYKA.tak("kolor", "Kolory z okładki", true), M_WSZYSTKO = MUZYKA.tak("wszystko", "Także z przeglądarki i innych programów", false);
    public static final Modul FPS = hud("fps", "FPS", true, "Liczba klatek na sekundę.", "klatki");
    public static final Opcja.Tak FPS_MIN = FPS.tak("min", "Pokaż też najgorszy 1%", false);
    public static final Modul PING = hud("ping", "Ping", true, "Opóźnienie do serwera.", "ms lag");
    public static final Modul KOORD = hud("koord", "Koordynaty", false, "Gdzie jesteś i w którą stronę patrzysz.", "xyz coords biom");
    public static final Opcja.Tak KOORD_KIER = KOORD.tak("kier", "Kierunek", true), KOORD_BIOM = KOORD.tak("biom", "Biom", false), KOORD_NETHER = KOORD.tak("nether", "Przelicz na Nether", false);
    public static final Modul KLAWISZE = hud("klawisze", "Klawisze", false, "Pokazuje, co wciskasz.", "keystrokes wsad");
    public static final Opcja.Tak KL_CPS = KLAWISZE.tak("cps", "Kliknięcia na sekundę", true), KL_SPACJA = KLAWISZE.tak("spacja", "Spacja", true);
    public static final Modul CPS = hud("cps", "CPS", false, "Kliknięcia na sekundę, lewy i prawy.", "clicks");
    public static final Modul ZBROJA = hud("zbroja", "Zbroja", true, "Wytrzymałość zbroi i tego, co trzymasz.", "armor durability");
    public static final Opcja.Wybor ZBR_JAK = ZBROJA.wybor("jak", "Wytrzymałość", 0, "Liczba", "Procent", "Bez");
    public static final Opcja.Tak ZBR_POZIOMO = ZBROJA.tak("poziomo", "W jednym rzędzie", true), ZBR_RECE = ZBROJA.tak("rece", "Także przedmioty w rękach", true);
    public static final Modul MIKSTURY = hud("mikstury", "Mikstury", true, "Działające efekty i ile im zostało.", "potion effects");
    public static final Opcja.Tak MIK_ZAMIAST = MIKSTURY.tak("zamiast", "Schowaj ikony z gry", true);
    public static final Modul ZAPASY = hud("zapasy", "Licznik przedmiotów", true, "Ile masz koksów, jabłek, totemów i innych rzeczy. Miga, gdy coś się kończy.", "item counter tracker totem perla koks jablka zapasy");
    public static final Opcja.Wybor ZAP_UKLAD = ZAPASY.wybor("uklad", "Układ", 0, "W rzędach", "W kolumnie", "W jednym rzędzie");
    public static final Opcja.Liczba ZAP_MALO = ZAPASY.liczba("malo", "Ostrzegaj, gdy zostało", 0, 16, 1, 2, "");
    public static final Opcja.Tak ZAP_ZERO = ZAPASY.tak("zero", "Zostaw na ekranie, gdy się skończą", true), ZAP_ZMIANA = ZAPASY.tak("zmiana", "Pokaż, ile ubyło", true), ZAP_KOKS = ZAPASY.tak("koks", "Koksy", true);
    public static final Opcja.Tak ZAP_TOTEM = ZAPASY.tak("totem", "Totemy", true), ZAP_JAB = ZAPASY.tak("jablka", "Złote jabłka", true), ZAP_PERLY = ZAPASY.tak("perly", "Perły Endu", true), ZAP_STRZ = ZAPASY.tak("strzaly", "Strzały", true), ZAP_KRYSZT = ZAPASY.tak("krysztaly", "Kryształy Endu", false), ZAP_XP = ZAPASY.tak("xp", "Butelki XP", false), ZAP_MACE = ZAPASY.tak("wiatr", "Kule wiatru", false), ZAP_LECZ = ZAPASY.tak("lecz", "Mikstury leczenia", false), ZAP_OBS = ZAPASY.tak("obs", "Obsydian", false), ZAP_KOTW = ZAPASY.tak("kotw", "Kotwice i jasnogłaz", false);
    public static final Modul ZASIEG = hud("zasieg", "Zasięg ciosu", false, "Z jakiej odległości doszedł ostatni cios.", "reach display");
    public static final Modul COMBO = hud("combo", "Combo", false, "Ile ciosów z rzędu bez oberwania.", "combo counter");
    public static final Modul ODNOW = hud("odnowienia", "Odnowienia", true, "Za ile znowu użyjesz perły, tarczy albo kuli wiatru. Gdy gotowe, okienko błyska.", "cooldown pearl shield perla tarcza wind charge chorus");
    public static final Modul CEL = hud("cel", "Przeciwnik", true, "Kogo bijesz: twarz, nick, zbroja i ile totemów mu pękło. Bez podglądania życia i ekwipunku.", "target hud cel");
    public static final Modul WYNIK = hud("wynik", "Podsumowanie walki", true, "Po walce widzisz trafienia, krytyki, najdłuższe combo i czas.", "fight summary statystyki");
    public static final Modul PREDKOSC = hud("predkosc", "Prędkość", false, "Ile kratek na sekundę się poruszasz.", "speed bps");
    public static final Modul ZEGAR = hud("zegar", "Zegar", false, "Prawdziwa godzina i czas gry.", "clock time sesja");
    public static final Opcja.Tak ZEG_SESJA = ZEGAR.tak("sesja", "Jak długo grasz", true), ZEG_DZIEN = ZEGAR.tak("dzien", "Dzień w świecie", false);
    public static final Modul SERWER = hud("serwer", "Serwer", false, "Adres i liczba graczy.", "ip online");
    public static final Modul PAMIEC = hud("pamiec", "Pamięć", false, "Ile RAM-u zajmuje gra.", "ram memory");
    public static final Modul ZYCIE = hud("zycie", "Własny pasek życia", false, "Zamiast serc z gry: oczy, serca, płomienie, świecący pasek albo kula z płynem.", "hearts serca oczy health hp");
    public static final Modul GLOD = hud("glod", "Własny pasek głodu", false, "Zamiast udek z gry: puszki energetyka, jedzenie, świecący pasek albo kula z płynem.", "hunger food jedzenie puszka energetyk monster redbull saturation nasycenie");
    public static final Modul PANCERZ = hud("pancerz", "Własny pasek zbroi", false, "Tarcze, hełmy albo świecący pasek zamiast rysunku z gry.", "armor bar tarcza");
    public static final Modul POWIETRZE = hud("tlen", "Własny pasek powietrza", false, "Pokazuje się pod wodą, zamiast bąbelków z gry.", "air bubbles bable oddech");
    public static final Modul DOSW = hud("dosw", "Własny pasek doświadczenia", false, "Świecący pasek nad przedmiotami.", "xp experience poziom");
    static { Paski.ustaw(ZYCIE, GLOD, PANCERZ, POWIETRZE, DOSW); }
    public static final Modul TABLICA = hud("tablica", "Tablica wyników", true, "Tablica z serwera po prawej stronie.", "scoreboard sidebar");
    public static final Opcja.Tak TAB_UKRYJ = TABLICA.tak("ukryj", "Schowaj całkiem", false);
    public static final Opcja.Liczba TAB_SKALA = TABLICA.liczba("skala", "Wielkość", 30, 150, 5, 100, "%"), TAB_Y = TABLICA.liczba("y", "Przesuń w pionie", -200, 200, 5, 0, "");

    private static final long[] LEWE = new long[64], PRAWE = new long[64];
    private static int li, pi;
    public static void klik(int przycisk) { if (przycisk == 0) { LEWE[li++ & 63] = pl.licho.Zegar.ms(); Walka.zamach(); } else if (przycisk == 1) PRAWE[pi++ & 63] = pl.licho.Zegar.ms(); }
    static int cps(long[] t) { long g = pl.licho.Zegar.ms() - 1000; int n = 0; for (long x : t) if (x > g) n++; return n; }

    // Czasy ostatnich klatek do najgorszego 1%.
    private static final float[] KLATKI = new float[512];
    private static int nk, indeks;
    private static final float[] PROBKI = new float[KLATKI.length];
    private static long poprzednia;
    static int najgorszy() {
        int n = Math.min(nk, KLATKI.length);
        if (n < 50) return MC.getFps();
        float[] a = PROBKI;
        System.arraycopy(KLATKI, 0, a, 0, n);
        java.util.Arrays.sort(a, 0, n);
        float s = 0; int ile = Math.max(1, n / 100);
        for (int i = 0; i < ile; i++) s += a[n - 1 - i];
        return Math.round(1000f / (s / ile));
    }

    private static final String[] STRONY = {"południe", "południowy zachód", "zachód", "północny zachód", "północ", "północny wschód", "wschód", "południowy wschód"};
    static String czas(long s) { return s >= 3600 ? s / 3600 + ":" + dwa(s / 60 % 60) + ":" + dwa(s % 60) : s / 60 + ":" + dwa(s % 60); }
    private static String dwa(long x) { return x < 10 ? "0" + x : Long.toString(x); }
    private static String przec(double v, int m) { return String.format(java.util.Locale.ROOT, "%." + m + "f", v).replace('.', ','); }

    private static Element znak, zbroja;
    /** Znak, FPS i ping stoją w jednym rzędzie. Szerokość rośnie skokami, więc napisy nie drgają przy każdej zmianie liczby. */
    private static void wRzedzie(Element e) {
        float s = Styl.SKALE[baza()], x = 22 * s;
        for (Element p : ELEMENTY) {
            if (p == e) break;
            if (!p.modul.wl || p.modul == WYSPA) continue;
            x = p.modul == ZNAK ? p.px + p.pw + 10 * s : p.px + (float) Math.ceil(p.pw / (14 * s)) * 14 * s + 8 * s;
        }
        e.px = Math.round(x);
        e.py = Math.round(znak.modul.wl ? znak.py + (znak.ph - e.ph) / 2 : 20 * s);
    }
    /** Po prawej stronie paska przedmiotów, przy każdej wielkości interfejsu gry. */
    private static void obokPaska(Element e, int oknoW, int oknoH, int wyzej) {
        int gs = MC.getWindow().getGuiScale();
        e.px = oknoW / 2f + 104 * gs;
        e.py = oknoH - 11 * gs - Math.min(e.ph / 2, 9 * gs) - Math.max(0, e.ph - 18 * gs) - wyzej;
    }

    private static void budujElementy() {
        znak = new Element(ZNAK, 0, 0, 22, 18) {
            @Override protected void odswiez() { }
            @Override protected void rysuj(Rys r) {
                int l = Moduly.LOGO.v;
                r.g.blit(RenderPipelines.GUI_TEXTURED, Zycie.HUD, 0, 0, l * 16, 0, 32, 32, 16, 16, 96, 64, Styl.CZERN);
                r.g.blit(RenderPipelines.GUI_TEXTURED, Zycie.HUD, 0, 0, l * 16, 16, 32, 32, 16, 16, 96, 64, kolEtykiety.kolor());
                w = h = 32;
            }
        };
        new Wyspa(WYSPA);
        new Element.Napisy(FPS, 0, 0, 64, 27) {
            @Override protected void domyslnie(int oknoW, int oknoH) { wRzedzie(this); }
            @Override protected int coIleMs() { return 250; }
            @Override protected void odswiez() { czysc(); if (FPS_MIN.v) wiersz("", "" + MC.getFps(), "FPS", "" + najgorszy(), "1%"); else wiersz("", "" + MC.getFps(), "FPS"); }
        };
        new Element.Napisy(PING, 0, 0, 140, 27) {
            @Override protected void domyslnie(int oknoW, int oknoH) { wRzedzie(this); }
            @Override protected int coIleMs() { return 500; }
            @Override protected void odswiez() {
                czysc();
                if (MC.getConnection() == null || MC.player == null) return;
                PlayerInfo p = MC.getConnection().getPlayerInfo(MC.player.getUUID());
                wiersz("", "" + (p == null ? 0 : p.getLatency()), "ms");
            }
        };
        new Element.Napisy(KOORD, 0, 0, 24, 64) {
            @Override protected int coIleMs() { return 50; }
            @Override protected void odswiez() {
                czysc();
                Player p = MC.player;
                if (p == null || MC.level == null) return;
                BlockPos b = p.blockPosition();
                wiersz("X", "" + b.getX(), "Y", "" + b.getY(), "Z", "" + b.getZ());
                if (KOORD_NETHER.v) {
                    boolean nether = MC.level.dimension() == net.minecraft.world.level.Level.NETHER;
                    wiersz(nether ? "Świat" : "Nether", nether ? b.getX() * 8 + "  " + b.getZ() * 8 : (b.getX() >> 3) + "  " + (b.getZ() >> 3));
                }
                if (KOORD_KIER.v) wiersz("", STRONY[Mth.floor(Mth.wrapDegrees(p.getYRot()) / 45f + .5f) & 7]);
                if (KOORD_BIOM.v) MC.level.getBiome(b).unwrapKey().ifPresent(k -> wiersz("Biom", net.minecraft.network.chat.Component.translatable(k.identifier().toLanguageKey("biome")).getString()));
            }
        };
        new Element(KLAWISZE, 2, 2, 24, 24) {
            private String l = "LPM", pr = "PPM";
            @Override protected void odswiez() { l = KL_CPS.v && cps(LEWE) > 0 ? cps(LEWE) + " CPS" : "LPM"; pr = KL_CPS.v && cps(PRAWE) > 0 ? cps(PRAWE) + " CPS" : "PPM"; }
            private void k(Rys r, String s, int x, int y, int sz, int wy, boolean on) {
                int k = kolEtykiety.kolor();
                r.prost(x, y, sz, wy, on ? k : 0xC814110A);
                int rodz = s.length() > 3 && sz < 100 ? Styl.MALA : Styl.DUZA;
                r.srodek(s, rodz, x + sz / 2, y + (wy - (rodz == Styl.DUZA ? 15 : 10)) / 2, on ? Styl.naTle(k) : kolWartosci.kolor());
            }
            @Override protected void rysuj(Rys r) {
                var o = MC.options;
                k(r, "W", 48, 0, 44, 44, o.keyUp.isDown());
                k(r, "A", 0, 48, 44, 44, o.keyLeft.isDown());
                k(r, "S", 48, 48, 44, 44, o.keyDown.isDown());
                k(r, "D", 96, 48, 44, 44, o.keyRight.isDown());
                k(r, l, 0, 96, 68, 38, o.keyAttack.isDown());
                k(r, pr, 72, 96, 68, 38, o.keyUse.isDown());
                h = 134;
                if (KL_SPACJA.v) { k(r, "Spacja", 0, 138, 140, 34, o.keyJump.isDown()); h = 172; }
                w = 140;
            }
        };
        new Element.Napisy(CPS, 0, 0, 24, 200) {
            @Override protected void odswiez() { czysc(); wiersz("CPS", cps(LEWE) + "  " + cps(PRAWE)); }
        };
        zbroja = new Element(ZBROJA, 1, 2, 300, 20) {
            @Override protected void domyslnie(int oknoW, int oknoH) { obokPaska(this, oknoW, oknoH, 0); }
            private final EquipmentSlot[] pola = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
            private final ItemStack[] st = new ItemStack[6];
            private final String[] txt = new String[6];
            private int ile;
            @Override protected void odswiez() {
                ile = 0;
                if (MC.player == null) return;
                for (int i = 0; i < (ZBR_RECE.v ? 6 : 4); i++) {
                    ItemStack s = MC.player.getItemBySlot(pola[i]);
                    if (s.isEmpty() || i > 3 && !s.isDamageableItem() && s.getMaxStackSize() > 1) continue;
                    st[ile] = s;
                    int zost = s.getMaxDamage() - s.getDamageValue();
                    txt[ile++] = !s.isDamageableItem() || ZBR_JAK.v == 2 ? "" : ZBR_JAK.v == 0 ? "" + zost : Math.round(100f * zost / s.getMaxDamage()) + "%";
                }
            }
            @Override protected boolean pokaz() { return ile > 0; }
            @Override protected void rysuj(Rys r) {
                int x = 0, y = 0, szer = 32;
                for (int i = 0; i < ile; i++) {
                    ItemStack s = st[i];
                    przedmiot(r, s, x, y);
                    float u = s.isDamageableItem() ? 1f - (float) s.getDamageValue() / s.getMaxDamage() : 1;
                    Styl.Napis n = Styl.napis(txt[i], Styl.DUZA, r.skala);
                    r.cien(n, Styl.DUZA, x + 42, y + 9, u < .15f ? Styl.CZERWONY : u < .4f ? kolEtykiety.kolor() : kolWartosci.kolor(), cien.v);
                    int sz = n.szer() == 0 ? 32 : 42 + n.szer();
                    if (ZBR_POZIOMO.v) x += sz + 22; else { y += 38; szer = Math.max(szer, sz); }
                }
                if (ZBR_POZIOMO.v) { w = Math.max(32, x - 22); h = 32; } else { w = szer; h = Math.max(32, y - 6); }
            }
        };
        new Element(MIKSTURY, 2, 0, 24, 24) {
            private final List<MobEffectInstance> ef = new ArrayList<>();
            private final List<String> nazwy = new ArrayList<>(), czasy = new ArrayList<>();
            @Override protected void odswiez() {
                ef.clear(); nazwy.clear(); czasy.clear();
                if (MC.player == null) return;
                for (MobEffectInstance e : MC.player.getActiveEffects()) if (e.showIcon()) ef.add(e);
                ef.sort((a, b) -> Integer.compare(a.isInfiniteDuration() ? Integer.MAX_VALUE : a.getDuration(), b.isInfiniteDuration() ? Integer.MAX_VALUE : b.getDuration()));
                for (MobEffectInstance e : ef) {
                    String a = e.getEffect().value().getDisplayName().getString();
                    nazwy.add(e.getAmplifier() > 0 ? a + " " + (e.getAmplifier() < 5 ? new String[]{"", "II", "III", "IV", "V"}[e.getAmplifier()] : "" + (e.getAmplifier() + 1)) : a);
                    czasy.add(e.isInfiniteDuration() ? "bez końca" : czas(e.getDuration() / 20));
                }
            }
            @Override protected boolean pokaz() { return !ef.isEmpty(); }
            @Override protected void rysuj(Rys r) {
                if (ef.isEmpty()) { r.cien(Styl.napis("Mikstury", Styl.DUZA, r.skala), Styl.DUZA, 0, 0, kolWartosci.kolor(), cien.v); w = r.szer("Mikstury", Styl.DUZA); h = 15; return; }
                int y = 0, szer = 0;
                for (int i = 0; i < ef.size(); i++) szer = Math.max(szer, 44 + Math.max(r.szer(nazwy.get(i), Styl.DUZA), r.szer(czasy.get(i), Styl.DUZA)));
                boolean prawo = kotwX == 2;
                for (int i = 0; i < ef.size(); i++) {
                    r.g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, net.minecraft.client.gui.Gui.getMobEffectSprite(ef.get(i).getEffect()), prawo ? szer - 36 : 0, y, 36, 36);
                    Styl.Napis a = Styl.napis(nazwy.get(i), Styl.DUZA, r.skala), b = Styl.napis(czasy.get(i), Styl.DUZA, r.skala);
                    boolean konczy = !ef.get(i).isInfiniteDuration() && ef.get(i).getDuration() < 200;
                    r.cien(a, Styl.DUZA, prawo ? szer - 44 - a.szer() : 44, y, kolWartosci.kolor(), cien.v);
                    r.cien(b, Styl.DUZA, prawo ? szer - 44 - b.szer() : 44, y + 21, konczy ? Styl.CZERWONY : kolEtykiety.kolor(), cien.v);
                    y += 46;
                }
                w = szer; h = y - 10;
            }
        };
        new Element(ZAPASY, 1, 2, 300, 30) {
            private final Item[] co = {Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.SPLASH_POTION, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR, Items.GLOWSTONE, Items.WIND_CHARGE, Items.EXPERIENCE_BOTTLE, Items.ARROW};
            private final Opcja.Tak[] czy = {ZAP_KOKS, ZAP_JAB, ZAP_TOTEM, ZAP_PERLY, ZAP_LECZ, ZAP_KRYSZT, ZAP_OBS, ZAP_KOTW, ZAP_KOTW, ZAP_MACE, ZAP_XP, ZAP_STRZ};
            private final ItemStack[] wzor = new ItemStack[co.length];
            private final int[] ile = new int[co.length], teraz = new int[co.length], roznica = new int[co.length];
            private final long[] kiedy = new long[co.length];
            private final boolean[] mial = new boolean[co.length];
            private Object kto;
            private boolean cos;
            @Override protected int coIleMs() { return 100; }
            @Override protected void odswiez() {
                if (MC.player == null) { cos = false; return; }
                java.util.Arrays.fill(teraz, 0);
                var inv = MC.player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) policz(inv.getItem(i));
                policz(MC.player.containerMenu.getCarried());
                boolean nowy = kto != MC.player;
                if (nowy) { kto = MC.player; java.util.Arrays.fill(mial, false); }
                long n = pl.licho.Zegar.ms();
                cos = false;
                for (int j = 0; j < co.length; j++) {
                    int o = teraz[j] - ile[j];
                    if (nowy) kiedy[j] = 0;
                    else if (o != 0) { roznica[j] = n - kiedy[j] < 900 && o < 0 == roznica[j] < 0 ? roznica[j] + o : o; kiedy[j] = n; }
                    ile[j] = teraz[j];
                    mial[j] |= ile[j] > 0;
                    cos |= widac(j);
                }
            }
            private void policz(ItemStack s) {
                if (s.isEmpty()) return;
                for (int j = 0; j < co.length; j++) if (s.is(co[j]) && (co[j] != Items.SPLASH_POTION || leczy(s)) || co[j] == Items.ARROW && (s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW))) teraz[j] += s.getCount();
            }
            private boolean widac(int j) { return czy[j].v && (ile[j] > 0 || ZAP_ZERO.v && mial[j]); }
            @Override protected boolean pokaz() { return cos; }
            /** Zaraz obok paska przedmiotów, przy każdej wielkości interfejsu gry. */
            @Override protected void domyslnie(int oknoW, int oknoH) { obokPaska(this, oknoW, oknoH, ZBROJA.wl && zbroja != null && zbroja.kotwX == 1 && zbroja.kotwY == 2 && MC.player != null ? Math.round(zbroja.ph + 6) : 0); }
            @Override protected void rysuj(Rys r) {
                int x = 0, y = 0, szer = 0, n4 = 0, wRzedzie = ZAP_UKLAD.v == 1 ? 1 : ZAP_UKLAD.v == 2 ? 99 : 4;
                long t = pl.licho.Zegar.ms();
                for (int j = 0; j < co.length; j++) if (widac(j) || !cos && j < 3) {
                    if (wzor[j] == null) wzor[j] = co[j] == Items.SPLASH_POTION ? net.minecraft.world.item.alchemy.PotionContents.createItemStack(co[j], net.minecraft.world.item.alchemy.Potions.STRONG_HEALING) : new ItemStack(co[j]);
                    if (n4 == wRzedzie) { n4 = x = 0; y += 38; }
                    n4++;
                    int zost = cos ? ile[j] : j == 2 ? 2 : 12 - j * 4;
                    boolean malo = zost <= ZAP_MALO.v;
                    float u = (t - kiedy[j]) / 900f, puls = malo && zost > 0 ? .5f + .5f * (float) Math.sin(t / 140.0) : 0;
                    przedmiot(r, wzor[j], x, y);
                    if (zost == 0) r.prost(x, y, 32, 32, 0x9014110A);
                    Styl.Napis n = Styl.napis("" + zost, Styl.DUZA, r.skala);
                    r.cien(n, Styl.DUZA, x + 38, y + 9, malo ? Styl.miks(Styl.CZERWONY, 0xFFFFFFFF, puls * .55f) : kolWartosci.kolor(), cien.v);
                    if (ZAP_ZMIANA.v && u >= 0 && u < 1) { Styl.Napis o = Styl.napis((roznica[j] > 0 ? "+" : "") + roznica[j], Styl.DUZA, r.skala); r.cien(o, Styl.DUZA, x + 38, y + 9 - Math.round(8 + 18 * u), Styl.alfa(roznica[j] < 0 ? Styl.CZERWONY : kolEtykiety.kolor(), 1 - u * u), false); }
                    x += 38 + n.szer() + 22; szer = Math.max(szer, x);
                }
                w = Math.max(32, szer - 22); h = y + 32;
            }
        };
        new Element.Napisy(ZASIEG, 1, 1, 0, 60) {
            @Override protected boolean pokaz() { return pl.licho.Zegar.ms() - Walka.czasCiosu < 4000; }
            @Override protected void odswiez() { czysc(); wiersz("Zasięg", przec(Walka.zasieg, 2)); }
        };
        new Element.Napisy(COMBO, 1, 1, 0, 90) {
            @Override protected boolean pokaz() { return Walka.combo > 1; }
            @Override protected void odswiez() { czysc(); wiersz("Combo", "" + Walka.combo); }
        };
        new Odnowienia(ODNOW); new Cel(CEL); new Podsumowanie(WYNIK);
        // Dopiero tutaj, bo elementy w rogu ustawiają się w rzędzie za tymi, które powstały przed nimi.
        new PartyLista(PARTY_L);
        new Element.Napisy(PREDKOSC, 1, 2, 0, 170) {
            @Override protected void odswiez() {
                czysc();
                if (MC.player == null) return;
                Vec3 p = MC.player.position();
                double x = p.x - MC.player.xo, z = p.z - MC.player.zo;
                wiersz("", przec(Math.sqrt(x * x + z * z) * 20, 1) + " kratki/s");
            }
        };
        new Element.Napisy(ZEGAR, 1, 0, 0, 18) {
            @Override protected void domyslnie(int oknoW, int oknoH) { float d = Wyspa.dol(); if (d > 0) py = Math.round(d + 10 * Styl.SKALE[baza()]); }
            @Override protected int coIleMs() { return 500; }
            @Override protected void odswiez() {
                czysc();
                LocalTime t = LocalTime.now();
                wiersz("", t.getHour() + ":" + dwa(t.getMinute()), ZEG_SESJA.v ? "Grasz" : "", ZEG_SESJA.v ? czas((pl.licho.Zegar.ms() - START) / 1000) : "", ZEG_DZIEN.v ? "Dzień" : "", ZEG_DZIEN.v && MC.level != null ? "" + (MC.level.getDayTime() / 24000 + 1) : "");
            }
        };
        new Element.Napisy(SERWER, 2, 0, 24, 200) {
            @Override protected int coIleMs() { return 1000; }
            @Override protected void odswiez() {
                czysc();
                if (MC.getConnection() == null) return;
                String a = MC.getCurrentServer() == null ? "Jeden gracz" : MC.getCurrentServer().ip;
                wiersz("", a); wiersz("Graczy", "" + MC.getConnection().getOnlinePlayers().size());
            }
        };
        new Element.Napisy(PAMIEC, 2, 0, 24, 260) {
            @Override protected int coIleMs() { return 1000; }
            @Override protected void odswiez() {
                czysc();
                Runtime t = Runtime.getRuntime();
                wiersz("RAM", (t.totalMemory() - t.freeMemory() >> 20) + " z " + (t.maxMemory() >> 20) + " MB");
            }
        };
    }

    private static boolean leczy(ItemStack s) {
        var p = s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return p != null && (p.is(net.minecraft.world.item.alchemy.Potions.HEALING) || p.is(net.minecraft.world.item.alchemy.Potions.STRONG_HEALING));
    }
    public static void przedmiot(Rys r, ItemStack s, int x, int y) {
        r.g.pose().pushMatrix();
        r.g.pose().translate(x, y);
        r.g.pose().scale(2, 2);
        r.g.renderItem(s, 0, 0);
        r.g.pose().popMatrix();
    }

    /** Elementy, których gracz nigdy nie przesuwał, przechodzą na nowe miejsca. */
    public static void noweMiejsca() {
        for (Element e : ELEMENTY) {
            int[] stare = e.modul == FPS ? new int[]{0, 0, 24, 64} : e.modul == PING ? new int[]{0, 0, 24, 92} : e.modul == KOORD ? new int[]{0, 0, 24, 120} : e.modul == ZBROJA ? new int[]{2, 1, 24, 20} : null;
            if (stare != null && e.kotwX == stare[0] && e.kotwY == stare[1] && e.dx == stare[2] && e.dy == stare[3]) e.naMiejsce();
        }
    }

    public static int baza() { return Styl.skala(MC.getWindow().getHeight()); }

    public static void start() {
        if (!ELEMENTY.isEmpty()) return;
        budujElementy();
    }

    public static final Opcja.Liczba TAB_X=TABLICA.liczba("x","Odstęp od prawej",0,95,1,0,"%");
    public static final Opcja.Liczba TAB_PION=TABLICA.liczba("pion","Dodatkowe przesunięcie",-50,50,1,0,"%");
    public static final Modul GRACZE=hud("listatab","Lista graczy TAB",true,"Zmień wielkość i miejsce listy graczy.","player list tab ping");
    public static final Opcja.Liczba GR_SKALA=GRACZE.liczba("skala","Wielkość",30,150,5,100,"%"),
        GR_X=GRACZE.liczba("x","Poziomo",-48,48,1,0,"%"),GR_Y=GRACZE.liczba("y","Od góry",0,88,1,0,"%");
    public static final Opcja.Tak GR_UKRYJ=GRACZE.tak("ukryj","Schowaj listę",false);
    public static final Modul CZAT_HUD=hud("czathud","Przesuwanie HUD na czacie",true,"T otwiera czat. Przeciągnij element, kółkiem zmień rozmiar, prawym przywróć ustawienia.","chat drag resize");
    static {
        TABLICA.akcja("Przywróć położenie i rozmiar",()->ChatHud.reset(true));
        GRACZE.akcja("Przywróć położenie i rozmiar",()->ChatHud.reset(false));
    }
    public static void rejestruj() {
        ChatHud.register();
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST,old->(g,d)->{
            if(!GRACZE.wl){old.render(g,d);return;}
            if(!GR_UKRYJ.v)ChatHud.transformed(g,false,()->old.render(g,d));
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Styl.id("hud"), Hud::rysuj);
        HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Styl.id("ostrzezenie"), Ostrzezenia::rysuj);
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, stary -> (g, d) -> Wyspa.boss(g, () -> stary.render(g, d)));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, stary -> (g, d) -> { if (Moduly.CELOWNIK.wl) Celownik.wGrze(g, d); else stary.render(g, d); Celownik.trafienie(g); });
        HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, stary -> (g, d) -> { if (ZYCIE.wl && !Paczki.zycie()) Paski.zycie(g); else stary.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, stary -> (g, d) -> { if (GLOD.wl && !Paczki.glod()) Paski.glod(g); else stary.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, stary -> (g, d) -> { if (PANCERZ.wl && !Paczki.pancerz()) Paski.zbroja(g); else stary.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, stary -> (g, d) -> { if (POWIETRZE.wl && !Paczki.powietrze()) Paski.powietrze(g); else stary.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, stary -> (g, d) -> { if (!MIKSTURY.wl || !MIK_ZAMIAST.v) stary.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, stary -> (g, d) -> {
            if (!TABLICA.wl) { stary.render(g, d); return; }
            if (TAB_UKRYJ.v) return;
            tabNowa=0;
            ChatHud.transformed(g,true,()->stary.render(g,d));
        });
    }

    /** Gdzie w pikselach okna stoi tablica wyników serwera i kiedy była ostatnio narysowana. */
    static float tabX0, tabY0, tabX1, tabY1;
    static long tabKiedy, tabNowa;
    public static void tablica(GuiGraphics g, int x0, int y0, int x1, int y1) {
        int gs = MC.getWindow().getGuiScale();
        var a = g.pose().transformPosition(x0, y0, new org.joml.Vector2f()).mul(gs); var b = g.pose().transformPosition(x1, y1, new org.joml.Vector2f()).mul(gs);
        long n = System.nanoTime();
        if (tabNowa==0) { tabX0 = a.x; tabY0 = a.y; tabX1 = b.x; tabY1 = b.y; } else { tabX0 = Math.min(tabX0, a.x); tabY0 = Math.min(tabY0, a.y); tabX1 = Math.max(tabX1, b.x); tabY1 = Math.max(tabY1, b.y); }
        tabNowa = n; tabKiedy = n;
    }
    /** Zbroja, klawisze i reszta prawej strony stają obok tablicy serwera, a nie na niej. */
    static void ominTablice(Element e, float odstep) {
        if (System.nanoTime() - tabKiedy > 500_000_000L || e.px >= tabX1 || e.px + e.pw <= tabX0 || e.py >= tabY1 || e.py + e.ph <= tabY0) return;
        e.px = Math.round(tabX0 - odstep - e.pw);
    }

    /** Raz na klatkę obrazu, także wtedy, gdy sam HUD idzie z pamięci. */
    public static void klatka() {
        long n = System.nanoTime();
        if (poprzednia != 0 && n - poprzednia < 2_000_000_000L) {
            KLATKI[indeks] = (n - poprzednia) / 1e6f;
            indeks = (indeks + 1) % KLATKI.length;
            if (nk < KLATKI.length) nk++;
        }
        poprzednia = n;
    }

    private static void rysuj(GuiGraphics g, DeltaTracker d) {
        if (MC.player == null || MC.getDebugOverlay().showDebugScreen()) return;
        boolean ust = MC.screen instanceof Menu;
        long teraz = pl.licho.Zegar.ms();
        int baza = baza(), w = MC.getWindow().getWidth(), h = MC.getWindow().getHeight();
        for (int i = 0; i < ELEMENTY.size(); i++) {
            Element e = ELEMENTY.get(i);
            if (e.modul.wl) e.klatka(R, g, baza, w, h, teraz, ust);
        }
    }
}
