package pl.licho.hud;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.muzyka.Muzyka;
import pl.licho.muzyka.Okladka;
import pl.licho.muzyka.Utwor;
import pl.licho.ust.Modul;

/** Tabliczka u góry ekranu: na co dzień oko i zegar, a gdy coś się dzieje, rozwija się i mówi co. Pokazuje tylko własne sprawy gracza. */
public final class Wyspa extends Element {
    private static final int NIC = 0, SPOKOJ = 1, MALA = 2, DUZA = 3, ZDARZENIE = 4, SERWER = 5, B = 3;
    public static final int[] NUTA = Obrazki.biegi("..XXXXXX", "..XXXXXX", "..X....X", "..X....X", "..X....X", "XXX..XXX", "XXX..XXX"),
        GRAJ = Obrazki.biegi("XX.....", "XXXX...", "XXXXXX.", "XXXXXXX", "XXXXXX.", "XXXX...", "XX....."), PAUZA = Obrazki.biegi("XX..XX", "XX..XX", "XX..XX", "XX..XX", "XX..XX", "XX..XX", "XX..XX"),
        DALEJ = Obrazki.biegi("X...X...X", "XX..XX..X", "XXX.XXX.X", "XXXXXXXXX", "XXX.XXX.X", "XX..XX..X", "X...X...X"), WSTECZ = Obrazki.biegi("X...X...X", "X..XX..XX", "X.XXX.XXX", "XXXXXXXXX", "X.XXX.XXX", "X..XX..XX", "X...X...X");
    static Wyspa ja;

    /** Jedna wiadomość. Rzecz albo znaczek z lewej, dwa wiersze z prawej. */
    private record Zdarzenie(ItemStack rzecz, Identifier znaczek, String tytul, java.util.function.Supplier<String> pod, int kolor) { }
    private static final ArrayDeque<Zdarzenie> KOLEJKA = new ArrayDeque<>();
    private static long zdarzenieOd, pakiet, pauzaOd = -100_000, utworOd = -100_000, mrugOd;
    private static int numer = -1;
    private int stan = SPOKOJ, wys, szer, cw = 60, ch = 36, zw = 60, zh = 36, dw = 60, dh = 36;
    private long stanOd, rozmiarOd;
    private Object klucz = "";

    Wyspa(Modul m) { super(m, 1, 0, 0, 10); ja = this; }

    // ------------------------------------------------------------------ co się wydarzyło
    private static void dodaj(Zdarzenie z) {
        if (!Hud.WYSPA.wl || KOLEJKA.size() > 3) return;
        if (KOLEJKA.isEmpty()) zdarzenieOd = Zegar.ms();
        KOLEJKA.add(z);
    }
    public static void zabojstwo(String kto, int ciosy, int krytyki) {
        if (!Hud.W_WALKA.v) return;
        ItemStack s = MC.player.getMainHandItem();
        dodaj(new Zdarzenie(s.isEmpty() ? new ItemStack(Items.IRON_SWORD) : s.copyWithCount(1), null, "Pokonano: " + kto, () -> ile(ciosy, "cios", "ciosy", "ciosów") + (krytyki > 0 ? ", " + ile(krytyki, "krytyk", "krytyki", "krytyków") : ""), 0));
    }
    /** Krótka wiadomość od klienta, na przykład zaproszenie z party. */
    public static void napis(String s, String pod) { dodaj(new Zdarzenie(new ItemStack(Items.PLAYER_HEAD), null, s, () -> pl.licho.Jezyk.t(pod), Styl.akcent)); }
    public static void totem() { if (Hud.W_WALKA.v) dodaj(new Zdarzenie(new ItemStack(Items.TOTEM_OF_UNDYING), null, "Pękł Ci totem", Wyspa::ileTotemow, Styl.CZERWONY)); }
    private static String ileTotemow() {
        if (MC.player == null) return "";
        int n = 0; var i = MC.player.getInventory(); for (int j = 0; j < i.getContainerSize(); j++) if (i.getItem(j).is(Items.TOTEM_OF_UNDYING)) n += i.getItem(j).getCount();
        return n == 0 ? "To był ostatni" : n == 1 ? "Został jeszcze 1" : n < 5 ? "Zostały jeszcze " + n : "Zostało jeszcze " + n;
    }
    static String ile(int n, String j, String k, String w) { return n + " " + (n == 1 ? j : n % 10 > 1 && n % 10 < 5 && (n % 100 < 10 || n % 100 > 20) ? k : w); }
    /** Każda wiadomość z czatu, zanim się pokaże. */
    public static void czat(Component c) {
        if (!Hud.WYSPA.wl || MC.player == null) return;
        if (c.getContents() instanceof TranslatableContents t && t.getKey().equals("screenshot.success")) {
            if (Hud.W_ZDJECIE.v) dodaj(new Zdarzenie(new ItemStack(Items.PAINTING), null, "Zdjęcie zapisane", () -> "Folder screenshots", 0));
            return;
        }
        if (!Hud.W_CZAT.v) return;
        String s = c.getString().replaceAll("§.", ""), ja = MC.player.getGameProfile().name();
        int i = s.toLowerCase(java.util.Locale.ROOT).indexOf(ja.toLowerCase(java.util.Locale.ROOT));
        while (i >= 0 && (i > 0 && znakNicku(s.charAt(i - 1)) || i + ja.length() < s.length() && znakNicku(s.charAt(i + ja.length())))) i = s.toLowerCase(java.util.Locale.ROOT).indexOf(ja.toLowerCase(java.util.Locale.ROOT), i + 1);
        // nick przed dwukropkiem albo strzałką to własna wiadomość, a bez nich to zwykły komunikat serwera
        int od = -1; for (char z : new char[]{':', '>', '»', '→', '›'}) { int q = s.indexOf(z); if (q > 0 && (od < 0 || q < od)) od = q; }
        if (i < 0 || od < 0 || i < od) return;
        String kto = s.substring(0, od).replaceAll("^[<\\[(\\s]+|[>\\])\\s]+$", "").trim(), co = s.substring(od + 1).trim();
        String nick = kto.substring(kto.lastIndexOf(' ') + 1);
        dodaj(new Zdarzenie(new ItemStack(Items.WRITABLE_BOOK), null, nick.isEmpty() ? "Ktoś o Tobie pisze" : nick + " pisze o Tobie", () -> co.length() > 46 ? co.substring(0, 45) + "…" : co, 0));
    }
    /** Ile wiadomości czeka. */
    public static int wiadomosci() { return KOLEJKA.size(); }
    private static boolean znakNicku(char c) { return Character.isLetterOrDigit(c) || c == '_'; }
    /** Serwer dał znak życia. */
    public static void zyje() { pakiet = Zegar.ms(); }
    private static final Map<Holder<MobEffect>, Integer> EFEKTY = new HashMap<>();
    private static final Map<Holder<MobEffect>, Integer> NAJDLUZEJ = new HashMap<>();
    public static void tick() {
        boolean gra = MC.level != null && MC.player != null;
        if (gra && Hud.MUZYKA.wl) { Muzyka.tylkoSpotify = !Hud.M_WSZYSTKO.v; Muzyka.wlacz(); } else Muzyka.wylacz();
        if (!gra) { KOLEJKA.clear(); EFEKTY.clear(); NAJDLUZEJ.clear(); pakiet = 0; return; }
        Utwor u = Muzyka.teraz(); long t = Zegar.ms();
        if (u != null) {
            if (u.gra()) pauzaOd = t;
            if (u.numer() != numer) { numer = u.numer(); utworOd = t; }
        }
        if (Hud.WYSPA.wl && Hud.W_EFEKT.v && MC.player.isAlive()) {
            for (var e : EFEKTY.entrySet()) if (!MC.player.hasEffect(e.getKey()) && e.getValue() <= 3 && NAJDLUZEJ.getOrDefault(e.getKey(), 0) >= 400 && e.getKey().value().isBeneficial())
                dodaj(new Zdarzenie(null, net.minecraft.client.gui.Gui.getMobEffectSprite(e.getKey()), e.getKey().value().getDisplayName().getString(), () -> "Efekt się skończył", 0));
            EFEKTY.clear();
            for (MobEffectInstance e : MC.player.getActiveEffects()) if (!e.isInfiniteDuration() && !e.isAmbient()) { EFEKTY.put(e.getEffect(), e.getDuration()); NAJDLUZEJ.merge(e.getEffect(), e.getDuration(), Math::max); }
            NAJDLUZEJ.keySet().removeIf(k -> !EFEKTY.containsKey(k));
        }
    }

    // ------------------------------------------------------------------ rysowanie
    @Override protected int coIleMs() { return 0; }
    private static boolean lista() { return MC.screen == null && MC.options.keyPlayerList.isDown() && MC.getConnection() != null && (!MC.isLocalServer() || MC.getConnection().getListedOnlinePlayers().size() > 1); }
    /** Ile ekranu od góry zajmuje wyspa, w pikselach okna; reszta rzeczy z góry staje pod nią. */
    static float dol() { return ja == null || !Hud.WYSPA.wl || !ja.pokaz() || ja.kotwX != 1 || ja.kotwY != 0 || ja.py > 60 * Styl.SKALE[Hud.baza()] ? 0 : ja.py + ja.ph; }

    @Override protected void odswiez() {
        long t = Zegar.ms();
        while (!KOLEJKA.isEmpty() && t - zdarzenieOd > (KOLEJKA.size() > 1 ? 1700 : 2900)) { KOLEJKA.poll(); zdarzenieOd = t; }
        Utwor u = Hud.MUZYKA.wl ? Muzyka.teraz() : null;
        boolean cisza = pakiet != 0 && t - pakiet > 3500 && !MC.isLocalServer() && Hud.W_SERWER.v, muz = u != null && (u.gra() || t - pauzaOd < 7000);
        int s = !KOLEJKA.isEmpty() ? ZDARZENIE : cisza ? SERWER : muz ? Hud.M_DUZE.v && t - utworOd < 4500 && !Walka.trwa() ? DUZA : MALA : Hud.W_SPOKOJ.v == 3 ? NIC : SPOKOJ;
        Object k = s == ZDARZENIE ? KOLEJKA.peek() : s;
        if (k != klucz && !k.equals(klucz)) { klucz = k; stan = s; stanOd = t; }
    }
    @Override protected boolean pokaz() { return !lista() && (stan != NIC || Zegar.ms() - rozmiarOd < 110) && !(MC.screen instanceof pl.licho.gui.OknoMuzyki); }

    @Override protected void rysuj(Rys r) {
        long t = Zegar.ms();
        Utwor u = Muzyka.teraz();
        if (stan >= MALA && stan <= DUZA && u == null) stan = SPOKOJ;
        zmierz(r, u);
        if (szer != dw || wys != dh) { zw = cw; zh = ch; dw = szer; dh = wys; rozmiarOd = t; }
        float p = Mth.clamp((t - rozmiarOd) / (dw * dh > zw * zh ? 140f : 110f), 0, 1); p = 1 - (1 - p) * (1 - p) * (1 - p);
        cw = Math.round((zw + (dw - zw) * p) / 2) * 2; ch = Math.round(zh + (dh - zh) * p); w = cw; h = ch;
        if (cw < 12 || ch < 12) return;
        boolean mini=stan==SPOKOJ && Hud.W_STYL.v!=2 && Hud.W_SPOKOJ.v<2;
        if(!mini)plakat(r,0,0,cw,ch);
        else if(Hud.W_STYL.v==0){
            r.prost(0,0,cw,ch,0x990e0c09);
            r.prost(0,0,3,ch,kolEtykiety.kolor());
        }
        float a = Mth.clamp((t - stanOd - 45) / 100f, 0, 1);
        if (a <= .02f || stan == NIC) return;
        r.wytnij(B, B, cw - 2 * B, ch - 2 * B);
        tresc(r, u, a, t);
        r.koniecWycinania();
    }
    /** Czarna tabliczka z rogami w schodki, jasnym brzegiem z góry i ciemnym z dołu. */
    public static void plakat(Rys r, int x, int y, int w, int h) {
        int b = B, br = 0xF00A0805, t = 0xEB14110A;
        r.prost(x + 2 * b, y + h, w - 4 * b, b, 0x55000000);
        r.prost(x + 2 * b, y, w - 4 * b, b, br); r.prost(x + 2 * b, y + h - b, w - 4 * b, b, br); r.prost(x, y + 2 * b, b, h - 4 * b, br); r.prost(x + w - b, y + 2 * b, b, h - 4 * b, br);
        r.prost(x + b, y + b, b, b, br); r.prost(x + w - 2 * b, y + b, b, b, br); r.prost(x + b, y + h - 2 * b, b, b, br); r.prost(x + w - 2 * b, y + h - 2 * b, b, b, br);
        r.prost(x + 2 * b, y + b, w - 4 * b, b, 0xF0584C2E); r.prost(x + 2 * b, y + h - 2 * b, w - 4 * b, b, 0xF0251F12);
        r.prost(x + b, y + 2 * b, w - 2 * b, h - 4 * b, t); r.prost(x + b, y + 2 * b, 1, h - 4 * b, 0x40F4EFDC);
    }
    private static String godzina() { LocalTime t = LocalTime.now(); return t.getHour() + ":" + (t.getMinute() < 10 ? "0" : "") + t.getMinute(); }
    private static String ping() { if (MC.getConnection() == null || MC.player == null || MC.isLocalServer()) return ""; var p = MC.getConnection().getPlayerInfo(MC.player.getUUID()); return p == null || p.getLatency() <= 0 ? "" : p.getLatency() + " ms"; }
    private static String napisSpokoju() { return switch (Hud.W_SPOKOJ.v) { case 0 -> godzina(); case 1 -> { String p = ping(); yield MC.getFps() + " FPS" + (p.isEmpty() ? "" : "   " + p); } default -> ""; }; }
    private static String cisza() { return String.format(java.util.Locale.ROOT, "Cisza od %.1f s", (Zegar.ms() - pakiet) / 1000f).replace('.', ','); }

    private void zmierz(Rys r, Utwor u) {
        switch (stan) {
            case SPOKOJ -> { String s = napisSpokoju();
                if(Hud.W_STYL.v!=2&&Hud.W_SPOKOJ.v<2){szer=r.szer(s,Styl.DUZA)+24;wys=29;break;}
                szer = 15 + 28 + 15 + (s.isEmpty() ? 0 : 12 + (r.szer(s, Styl.DUZA) + 5) / 6 * 6); wys = 39; }
            case MALA -> { szer = 10 + 24 + 12 + Math.min(210, r.szer(u.tytul(), Styl.DUZA)) + 14 + 22 + 14; wys = 42; }
            case DUZA -> { szer = 14 + 60 + 16 + Mth.clamp(Math.max(r.szer(u.tytul(), Styl.DUZA), r.szer(u.wykonawca(), Styl.MALA)), 130, 270) + 16 + 22 + 16; wys = 88; }
            case ZDARZENIE, SERWER -> { Zdarzenie z = KOLEJKA.peek(); String a = stan == SERWER ? "Serwer nie odpowiada" : z == null ? "" : z.tytul, b = stan == SERWER ? "Cisza od 00,0 s" : z == null ? "" : z.pod.get(); szer = 14 + 32 + 14 + Mth.clamp(Math.max(r.szer(a, Styl.DUZA), r.szer(b, Styl.MALA)), 90, 420) + 18; wys = 58; }
            default -> { szer = wys = 6; }
        }
        szer = (szer + 1) / 2 * 2;
    }
    private void tresc(Rys r, Utwor u, float a, long t) {
        int gl = kolEtykiety.kolor(), jasny = kolWartosci.kolor(), x0 = (cw - szer) / 2, y0 = (ch - wys) / 2;
        switch (stan) {
            case SPOKOJ -> {
                if(Hud.W_STYL.v!=2&&Hud.W_SPOKOJ.v<2){
                    r.cien(Styl.napis(napisSpokoju(),Styl.DUZA,r.skala),Styl.DUZA,x0+12,y0+7,Styl.alfa(jasny,a),cien.v);
                    break;
                }
                if (mrugOd == 0) mrugOd = t;
                r.oko(x0 + 15, y0 + 13, 2, Rys.mrug(mrugOd), Mth.sin(t % 600_000 / 1900f) * .8f, Styl.alfa(gl, a), Styl.alfa(Styl.CZERN, a));
                r.duzy(napisSpokoju(), x0 + 55, y0 + 12, Styl.alfa(jasny, a));
            }
            case MALA -> {
                int k = kolorMuzyki(gl); okladka(r, u, x0 + 10, y0 + 9, 24, a, k);
                int sz = Math.min(210, r.szer(u.tytul(), Styl.DUZA)); przewijany(r, u.tytul(), Styl.DUZA, x0 + 46, y0 + 13, sz, Styl.alfa(jasny, a), t - utworOd);
                slupki(r, x0 + 46 + sz + 14, y0 + 13, 16, u.gra(), Styl.alfa(k, a), t);
                if (u.dlugosc() > 0) r.prost(2 * B, ch - 2 * B, Math.round((cw - 4 * B) * u.postep()), B, Styl.alfa(k, a));
            }
            case DUZA -> {
                int k = kolorMuzyki(gl), sz = szer - 14 - 60 - 16 - 16 - 22 - 16, x = x0 + 90; okladka(r, u, x0 + 14, y0 + 14, 60, a, k);
                przewijany(r, u.tytul(), Styl.DUZA, x, y0 + 20, sz, Styl.alfa(jasny, a), t - stanOd); przewijany(r, u.wykonawca(), Styl.MALA, x, y0 + 43, sz, Styl.alfa(Styl.SZARY, a), t - stanOd);
                slupki(r, x + sz + 16, y0 + 18, 22, u.gra(), Styl.alfa(k, a), t);
                int dl = szer - 90 - 16; r.prost(x, y0 + 64, dl, 5, Styl.alfa(0xFF3A301A, a)); r.prost(x, y0 + 64, Math.round(dl * u.postep()), 5, Styl.alfa(k, a));
            }
            case ZDARZENIE, SERWER -> {
                Zdarzenie z = KOLEJKA.peek(); if (stan == ZDARZENIE && z == null) return;
                int k = stan == SERWER ? Styl.CZERWONY : z.kolor != 0 ? z.kolor : gl; float skok = Mth.clamp((t - stanOd - 45) / 160f, 0, 1); int gora = Math.round(6 * (1 - skok) * (1 - skok));
                if (a > .4f) {
                    if (stan == SERWER) Hud.przedmiot(r, ZEGAREK, x0 + 14, y0 + 13);
                    else if (z.rzecz != null) Hud.przedmiot(r, z.rzecz, x0 + 14, y0 + 13 - gora);
                    else r.g.blitSprite(RenderPipelines.GUI_TEXTURED, z.znaczek, x0 + 12, y0 + 11 - gora, 36, 36);
                }
                r.duzy(stan == SERWER ? "Serwer nie odpowiada" : z.tytul, x0 + 60, y0 + 14, Styl.alfa(k, a)); r.maly(stan == SERWER ? cisza() : z.pod.get(), x0 + 60, y0 + 36, Styl.alfa(jasny, a * .85f));
                if (stan == ZDARZENIE && t - stanOd < 260) { float bl = 1 - (t - stanOd) / 260f; r.prost(2 * B, B, cw - 4 * B, B, Styl.alfa(k, bl)); r.prost(2 * B, ch - 2 * B, cw - 4 * B, B, Styl.alfa(k, bl)); }
            }
            default -> { }
        }
    }
    private static final ItemStack ZEGAREK = new ItemStack(Items.CLOCK);
    public static int kolorMuzyki(int zwykly) { return Hud.M_KOLOR.v && Okladka.kolor != 0 ? Okladka.kolor : zwykly; }
    public static void okladka(Rys r, Utwor u, int x, int y, int roz, float a, int k) {
        if (Okladka.dla(u)) { boolean d = roz > 30; int b = d ? Okladka.BD : Okladka.BM; r.g.blit(RenderPipelines.GUI_TEXTURED, d ? Okladka.DUZA : Okladka.MALA, x, y, 0, 0, roz, roz, b, b, b, b, Styl.alfa(0xFFFFFFFF, a)); }
        else { int p = Math.max(2, roz / 12); r.prost(x, y, roz, roz, Styl.alfa(0xFF3A301A, a)); r.obraz(NUTA, x + (roz - 8 * p) / 2, y + (roz - 7 * p) / 2, p, Styl.alfa(k, a)); }
    }
    /** Słupki skaczą, gdy muzyka gra. To ozdoba: gra nie słyszy dźwięku z innych programów. */
    public static void slupki(Rys r, int x, int y, int wys, boolean gra, int k, long t) {
        for (int i = 0; i < 4; i++) {
            float s = gra ? .5f + .5f * Mth.sin(t % 600_000 / (118f + 23 * i) + i * 2.1f) * Mth.cos(t % 600_000 / (211f - 17 * i) + i) : 0; int h = Math.max(3, Math.round((.18f + .82f * s) * wys));
            r.prost(x + i * 6, y + wys - h, 4, h, k);
        }
    }
    /** Za długi napis powoli przesuwa się w bok i wraca na początek. */
    public static void przewijany(Rys r, String s, int rodzaj, int x, int y, int szer, int k, long od) {
        int dl = r.szer(s, rodzaj);
        if (dl <= szer) { r.tekst(s, rodzaj, x, y, k); return; }
        int kolko = dl + 48, prz = (int) (Math.max(0, od % (kolko * 26L + 1800) - 1800) / 26);
        r.wytnij(x, y - 6, szer, 30); r.tekst(s, rodzaj, x - prz, y, k); if (prz > 0) r.tekst(s, rodzaj, x - prz + kolko, y, k); r.koniecWycinania();
    }
    /** Pasek bossa schodzi pod wyspę. */
    static void boss(GuiGraphics g, Runnable gra) {
        float d = dol() / MC.getWindow().getGuiScale();
        if (d < 1) { gra.run(); return; }
        g.pose().pushMatrix(); g.pose().translate(0, Math.round(d) + 2); gra.run(); g.pose().popMatrix();
    }
    public static float[] polozenie() { return ja == null ? new float[]{0, 0, 60, 36} : new float[]{ja.px, ja.py, ja.cw, ja.ch}; }
}
