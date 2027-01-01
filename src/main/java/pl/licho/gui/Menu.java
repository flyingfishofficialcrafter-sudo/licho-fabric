package pl.licho.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.bron.Kolorki;
import pl.licho.bron.Zbrojownia;
import pl.licho.hud.Celownik;
import pl.licho.hud.Element;
import pl.licho.hud.Hud;
import pl.licho.start.Postac;
import pl.licho.stroj.Stroj;
import pl.licho.stroj.Ubior;
import pl.licho.start.Tapety;
import pl.licho.ust.Konfig;
import pl.licho.podglad.Podglad;
import pl.licho.ust.Modul;
import pl.licho.ust.Modul.Dzial;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Menu Licha: po lewej funkcje, obok ustawienia wybranej, a reszta ekranu to żywa gra i HUD do przesuwania. */
public final class Menu extends Screen {
    private interface Klik { void klik(int przycisk, float x, float y); }
    private record Strefa(int x, int y, int w, int h, Klik k) { boolean w(float a, float b) { return a >= x && a < x + w && b >= y && b < y + h; } }
    private interface Ciag { void ciag(float x, float y); }

    /** Szerokość paska działów i strony z ustawieniami oraz odstęp treści od brzegu. */
    private static final int W0 = 236, W2 = 528, RZAD = 46, BOK = 24, ODST = 18, PASEK = 48;
    /** Widoki od 0 do 7 to działy z Modul.Dzial. */
    private static final int ULUBIONE = 8, PROFILE = 9, SKROTY = 10, WIDOKOW = 11;
    /** Kolejność w pasku po lewej: najpierw to, czego gracze szukają najczęściej. */
    private static final int[] KOLEJNOSC = {SKROTY, Dzial.STROJ.ordinal(), Dzial.BRONIE.ordinal(), Dzial.PVP.ordinal(), Dzial.HUD.ordinal(), Dzial.EFEKTY.ordinal(), Dzial.GRA.ordinal(), Dzial.FPS.ordinal(), Dzial.WYGLAD.ordinal(), ULUBIONE, PROFILE};
    private static Dzial dzial = Dzial.STROJ;
    private static Modul wybrany;
    private static int widok = SKROTY;
    private static boolean ustawiaHud;
    private static final float[] PRZEW = new float[WIDOKOW];

    private final Rys r = new Rys();
    private final List<Strefa> strefy = new ArrayList<>();
    private String szukaj = "";
    private float przewSz, celSz, przewU, celU;
    private float mx, my;
    private Ciag ciag;
    private Element ruszany;
    private float chwytX, chwytY;
    private Opcja.Klawisz czekaNa;
    private Opcja.Kolor otwarty;
    private float hue, sat, val;
    private final long otwarte = pl.licho.Zegar.nano();
    private long zmianaWyboru = pl.licho.Zegar.nano();
    private Modul animowany;
    private long animOd;
    private int W, H, ly, ux, uh, wysU, wysL, przymiarka = -1;
    private float podsw = -1, strona;
    private long wejscieKart = pl.licho.Zegar.nano();
    private long przymiarkaOd;

    private final Screen wroc;
    /** Menu otwarte od razu na jednej funkcji zamyka się jednym Esc. */
    private final boolean odRazu = false;

    public Menu() { this(null); }
    /** wroc: ekran, na który menu ma wrócić po zamknięciu (np. ekran startowy). */
    public Menu(Screen wroc) { super(Component.literal("Licho Client")); this.wroc = wroc; }
    @Override public void onClose() { minecraft.setScreen(wroc); }

    /** Do nagrań: sam świat i ręka. */
    public static boolean schowajHud;
    /** HUD widać tylko wtedy, gdy się go ustawia. Gdzie indziej zasłaniałby broń i efekty. */
    public static boolean bezHudu() { return schowajHud || pl.licho.powtorki.Powtorka.bezHudu() || net.minecraft.client.Minecraft.getInstance().screen instanceof pl.licho.start.Pauza || net.minecraft.client.Minecraft.getInstance().screen instanceof Menu && !ustawiaHud && (wybrany == null || wybrany.dzial != Dzial.HUD && wybrany != Moduly.WYGLAD && wybrany != Moduly.CZCIONKI); }

    /** Obok ustawień stroju stoi postać, więc ręka z bronią by ją zasłaniała. */
    public static boolean przymierzalnia() { return net.minecraft.client.Minecraft.getInstance().screen instanceof pl.licho.start.Pauza || wybrany != null && wybrany.dzial == Dzial.STROJ && net.minecraft.client.Minecraft.getInstance().screen instanceof Menu; }

    public static void pokaz(Modul m) { wybrany = m; dzial = m.miejsce; widok = dzial.ordinal(); ustawiaHud = false; }
    /** Menu otwarte przez gracza zawsze zaczyna się od tej samej strony, więc wiadomo, gdzie co leży. */
    public static Menu naStart(Screen wroc) { wybrany = null; widok = SKROTY; PRZEW[SKROTY] = 0; ustawiaHud = false; return new Menu(wroc); }
    /** Karty całego działu, bez otwartych ustawień. */
    public static void pokaz(Dzial d) { wybrany = null; dzial = d; widok = d.ordinal(); ustawiaHud = false; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) {
        if (Moduly.MENU_BLUR.v && minecraft.level != null && wybrany == null && !ustawiaHud) renderBlurredBackground(g);
        if (minecraft.level == null) renderPanorama(g, d);
    }
    @Override public void removed() { ustawiaHud = false; Zbrojownia.podglad = false; Zbrojownia.podgladRodzaj = Zbrojownia.przymierz = -1; for (Ubior u : Ubior.WSZYSTKIE) u.przymierz = -1; Zbrojownia.posprzataj(); Konfig.zapisz(false); Dzwieki.powieka(false); }

    private static float sek(long od) { return (pl.licho.Zegar.nano() - od) / 1e9f; }
    public static void takt() { Klipy.takt(); pl.licho.podglad.Podglad.takt(); }
    private int skala() {
        var okno = minecraft.getWindow();
        int i = Styl.skala(okno.getHeight(), Moduly.MENU_SKALA.v - 1);
        while (i > 0 && (okno.getWidth() < 1040 * Styl.SKALE[i] || okno.getHeight() < 700 * Styl.SKALE[i])) i--;
        return i;
    }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        int sk = skala();
        float s = Styl.SKALE[sk], gs = minecraft.getWindow().getGuiScale();
        W = Math.round(minecraft.getWindow().getWidth() / s); H = Math.round(minecraft.getWindow().getHeight() / s);
        mx = (float) (minecraft.mouseHandler.xpos() * minecraft.getWindow().getWidth() / minecraft.getWindow().getScreenWidth() / s);
        my = (float) (minecraft.mouseHandler.ypos() * minecraft.getWindow().getHeight() / minecraft.getWindow().getScreenHeight() / s);
        strefy.clear();
        r.start(g, sk, 0, 0);
        boolean karty = wybrany == null && !ustawiaHud;
        float t = gladko(sek(otwarte) / .22f);
        strona += ((karty ? 0 : 1) - strona) * (Moduly.MENU_ANIM.v ? Math.min(1, 16f / Math.max(20, minecraft.getFps())) : 1);
        if (Math.abs((karty ? 0 : 1) - strona) < .01f) strona = karty ? 0 : 1;
        ux = W0; ly = 0; uh = H;
        boolean tune = wybrany == Moduly.TUNE && W >= 1000;
        if (tune) strona = 0;
        if (!ustawiaHud) tlo(t);
        hudRamki(s);
        Zbrojownia.podgladRodzaj = wybrany == Moduly.KOLORKI ? kolRodzaj : -1;
        Zbrojownia.podglad = Zbrojownia.podgladRodzaj >= 0 && Moduly.KOLORKI.wl || Moduly.BRON.wl && (wybrany == Moduly.BRON || wybrany == Moduly.POSW || wybrany == Moduly.RUCHY);
        if (wybrany != Moduly.BRON) przymiarka = -1;
        Zbrojownia.przymierz = przymiarka >= 0 && sek(przymiarkaOd) > .09f ? przymiarka : -1;
        for (Ubior u : Ubior.WSZYSTKIE) if (u.m != wybrany) u.przymierz = -1;

        if (ustawiaHud) { pasekHudu(); r.koniec(); return; }
        if (karty) { if (widok == PROFILE && szukaj.isEmpty()) profile(); else if (widok == SKROTY && szukaj.isEmpty()) skroty(); else karty(); }
        else if (tune) ustawieniaTune();
        else {
            float u = gladko(sek(zmianaWyboru) / .2f);
            if (u < 1) r.wytnij(ux, 0, Math.round(W2 * u), H);
            ustawienia(d);
            if (u < 1) r.koniecWycinania();
            if (wybrany == Moduly.AURA.m && Podglad.ma(wybrany)) duzyPodglad();
            else if (wybrany.dzial == Dzial.STROJ) przymierzalnia(g, ux + W2 + 20, W, H, s / gs);
            else if (minecraft.level == null) duzyPodglad();
        }
        dzialy(t);
        r.koniec();
    }
    private static float gladko(float u) { if (!Moduly.MENU_ANIM.v) return 1; u = 1 - Mth.clamp(u, 0, 1); return 1 - u * u * u; }

    /** Za kartami gra jest przyciemniona cała, a przy ustawieniach tylko z lewej, żeby po prawej było widać efekt na żywo. */
    private void tlo(float t) {
        float c = Moduly.MENU_CIEN.f() / 100 * t, kart = (.38f + .62f * c) * t * (1 - strona);
        r.prost(0, 0, W, H, Math.round(255 * kart) << 24 | 0x0B0905);
        r.cienWPrawo(W0 + W2, 0, Math.min(720, W - W0 - W2), H, 200 * strona * Math.min(1, .35f + c), 0, 0x0B0905);
    }

    // ------------------------------------------------------------------ działy po lewej
    private static final String[] NAZWY_DZIALOW = new String[WIDOKOW];
    static { for (Dzial d : Dzial.values()) NAZWY_DZIALOW[d.ordinal()] = d.nazwa; NAZWY_DZIALOW[ULUBIONE] = "Ulubione"; NAZWY_DZIALOW[PROFILE] = "Profile"; NAZWY_DZIALOW[SKROTY] = "Na skróty"; }
    private final float[] najDzialu = new float[WIDOKOW];
    private void idz(int n) {
        focus=-1;scrollToFocus=false;visibleCards.clear();
        if (n != widok || wybrany != null || !szukaj.isEmpty()) wejscieKart = pl.licho.Zegar.nano();
        widok = n; if (n < 8) dzial = Dzial.values()[n];
        szukaj = ""; celSz = przewSz = PRZEW[n]; usuwany = null; wybrany = null; otwarty = null; czekaNa = null;
        if (n == PROFILE) pl.licho.ust.Profile.odswiez();
        Dzwieki.klik();
    }
    private void dzialy(float t) {
        int x0 = -Math.round(W0 * (1 - t));
        r.prost(x0, 0, W0, H, 0xFA0D0B07);
        r.znak(x0 + 19, 38, 6, mx, true);
        strefy.add(new Strefa(x0, 0, W0, 148, (b, a, e) -> idz(SKROTY)));
        boolean szuka = !szukaj.isEmpty() && wybrany == null;
        int y = 158, cel = 0;
        for (int n : KOLEJNOSC) { if (n == ULUBIONE) y += 18; if (n == widok) cel = y; y += RZAD; }
        if (podsw < 0) podsw = cel;
        podsw = plynnie(podsw, cel);
        if (!szuka) {
            int py = Math.round(podsw);
            r.prost(x0, py, W0, RZAD, Styl.akcent);
            r.prost(x0, py, W0, 2, Styl.miks(Styl.akcent, 0xFFFFFFFF, .52f));
            r.prost(x0, py + RZAD - 4, W0, 4, Styl.miks(Styl.akcent, 0xFF3A1E00, .48f));
        }
        y = 158;
        for (int n : KOLEJNOSC) {
            int nr = n; if (n == ULUBIONE) { r.prost(x0 + BOK, y + 8, W0 - 2 * BOK, 2, Styl.CZERN2); y += 18; }
            boolean nad = nad(0, y, W0, RZAD);
            // Napis ciemnieje dopiero wtedy, gdy podświetlenie naprawdę do niego dojedzie.
            float pod = szuka ? 0 : Mth.clamp(1 - Math.abs(podsw - y) / RZAD, 0, 1);
            najDzialu[n] = plynnie(najDzialu[n], nad || n == widok ? 1 : 0);
            int k = pod > .5f ? Styl.naTle(Styl.akcent) : nad ? Styl.BIEL : Styl.SZARY, w = 0, dx = Math.round(6 * najDzialu[n]); int[] o = Obrazki.DZIALY[n];
            for (int b = 1; b < o.length; b += 3) w = Math.max(w, o[b] + 1);
            r.obraz(o, x0 + 28 + dx, y + (RZAD - w * 2) / 2, 2, k);
            r.duzy(NAZWY_DZIALOW[n], x0 + 62 + dx, y + 17, k);
            strefy.add(new Strefa(0, y, W0, RZAD, (b, a, e) -> idz(nr)));
            y += RZAD;
        }
        // Tryb skupienia zawsze pod ręką.
        int h = 72; y = H - h; if (y < 158 + WIDOKOW * RZAD + 18) return;
        Modul f = Moduly.SKUPIENIE; boolean nad = nad(0, y, W0, h);
        r.prost(x0, y, W0, h, f.wl || nad ? Styl.CZERN2 : 0xFF14110A);
        r.duzy("Skupienie", x0 + 28, y + 19, f.wl ? Styl.akcent : Styl.BIEL); r.maly(f.wl ? "ozdoby schowane" : "chowa ozdoby w walce", x0 + 28, y + 43, Styl.SZARY);
        powieka(x0 + W0 - 70, y + 14, 3, f.wl, f);
        strefy.add(new Strefa(0, y, W0, h, (b, a, e) -> { if (b == 1) { idz(Dzial.PVP.ordinal()); wybierz(f); return; } przelacz(f); }));
    }
    private void przelacz(Modul m) { m.przelacz(); Moduly.ruszony(m); animowany = m; animOd = pl.licho.Zegar.nano(); Dzwieki.przelacznik(m.wl); }
    private static float plynnie(float v, float cel) { return !Moduly.MENU_ANIM.v || Math.abs(cel - v) < .002f ? cel : v + (cel - v) * Math.min(1, 16f / Math.max(20, net.minecraft.client.Minecraft.getInstance().getFps())); }
    private void wielki(String s, int x, int y, int k) { r.g.pose().pushMatrix(); r.g.pose().translate(x, y); r.g.pose().scale(2, 2); r.duzy(s, 0, 0, k); r.g.pose().popMatrix(); }

    // ------------------------------------------------------------------ karty funkcji
    private int pole(String tresc, String pusty, int[] znak, int x, int y, int w, Runnable kasuj) {
        r.prost(x, y, w, 46, 0xF21B170D);
        if (!tresc.isEmpty()) r.prost(x, y + 43, w, 3, Styl.akcent);
        r.obraz(znak, x + 14, y + 16, 2, Styl.SZARY);
        if (tresc.isEmpty()) r.duzy(pusty, x + 42, y + 17, Styl.CIEMNY);
        else {
            int max=Math.max(8,w-92);
            int start=0;
            while(start<tresc.length() && r.szer(tresc.substring(start),Styl.DUZA)>max) start=tresc.offsetByCodePoints(start,1);
            tresc=tresc.substring(start);
            r.duzy(tresc, x + 42, y + 17, Styl.BIEL);
            r.obraz(Obrazki.KRZYZYK, x + w - 28, y + 18, 2, nad(x + w - 44, y, 44, 46) ? Styl.BIEL : Styl.SZARY);
            strefy.add(new Strefa(x + w - 44, y, 44, 46, (b, a, e) -> kasuj.run()));
        }
        if (pl.licho.Zegar.ms() / 500 % 2 == 0) r.prost(x + 43 + (tresc.isEmpty() ? -4 : r.szer(tresc, Styl.DUZA)), y + 13, 2, 20, tresc.isEmpty() ? Styl.CIEMNY : Styl.akcent);
        return x;
    }
    private String szukaneSlowo = "";
    private List<Modul> szukaneFunkcje = List.of();
    private List<Modul> naLiscie() {
        String q = szukaj.isEmpty()?"":Moduly.uprosc(szukaj.trim());
        if (!q.isEmpty()) {
            if (q.equals(szukaneSlowo)) return szukaneFunkcje;
            List<Modul> m = new ArrayList<>();
            // Bez trafień skraca słowo, więc „peleryny” i „czapkę” też znajdą swoje funkcje.
            for (String s = q; m.isEmpty() && s.length() >= Math.min(q.length(), 4) && s.length() > q.length() - 4; s = s.substring(0, s.length() - 1)) {
                String t = s; for (Modul z : Moduly.WSZYSTKIE) if (z.trafnosc(t) >= 0 && z.widac.getAsBoolean()) m.add(z);
                m.sort(java.util.Comparator.comparingInt(z -> z.trafnosc(t)));
            }
            szukaneSlowo = q; szukaneFunkcje = m;
            return m;
        }
        Dzial d = widok == SKROTY && wybrany != null ? wybrany.miejsce : dzial;
        List<Modul> source=widok==ULUBIONE?Moduly.WSZYSTKIE:sections.computeIfAbsent(d,section->{
            List<Modul> result=new ArrayList<>();
            for(Modul z:Moduly.WSZYSTKIE) if(z.miejsce==section)result.add(z);
            result.sort(java.util.Comparator.comparingInt((Modul z)->Moduly.GRUPY.indexOf(z.grupa)).thenComparingInt(z->z.kolej));
            return result;
        });
        List<Modul> result=new ArrayList<>(source.size());
        for(Modul z:source) if((widok!=ULUBIONE||z.ulubiona)&&z.widac.getAsBoolean())result.add(z);
        return result;
    }
    /** Pole stoi na każdej stronie w tym samym miejscu, a pisać można od razu. */
    private int poleSzukania(int x0, int w) { int px = x0 + w - Math.min(440, w / 2); pole(szukaj, w > 800 ? "Szukaj  /  Ctrl+F" : "Szukaj", Obrazki.LUPA, px, 36, x0 + w - px, this::resetSearch); return px; }

    // ------------------------------------------------------------------ pierwsza strona
    /** Duży kafelek: nazwa słowami gracza, funkcja z obrazka i miejsce, do którego prowadzi. */
    private record Skrot(String nazwa, Modul obraz, Modul funkcja, Dzial dzial) { }
    private static final Skrot[] NA_SKROTY = {
        new Skrot("Peleryna", Moduly.PELERYNA, Moduly.PELERYNA, null), new Skrot("Skrzydła i czapki", Moduly.SKRZYDLA.m, null, Dzial.STROJ),
        new Skrot("Broń", Moduly.BRON, Moduly.BRON, null), new Skrot("Celownik", Moduly.CELOWNIK, Moduly.CELOWNIK, null),
        new Skrot("Niebo", Moduly.NIEBO, Moduly.NIEBO, null), new Skrot("Paski i liczniki", Hud.ZYCIE, null, Dzial.HUD),
        new Skrot("Więcej FPS", Moduly.GOTOWE, null, Dzial.FPS), new Skrot("Tapeta w menu", Moduly.START, Moduly.START, null)};
    private final float[] najSkrotu = new float[NA_SKROTY.length];
    private void quick(String text,int x,int w,boolean hot,Runnable action){
        boolean hover=nad(x,100,w,44);
        int color=hover?Styl.BIEL:hot?Styl.akcent:0xF2221C10;
        kafelek(x,100,w,44,color);
        int size=r.szer(text,Styl.DUZA)<=w-14?Styl.DUZA:Styl.MALA;
        r.srodek(text,size,x+w/2,size==Styl.DUZA?115:118,hover||hot?Styl.naTle(color):Styl.BIEL);
        strefy.add(new Strefa(x,100,w,44,(b,a,e)->{action.run();Dzwieki.klik();}));
    }
    private void skroty() {
        int x0 = W0 + 44, w = W - x0 - 44, g0 = 156, wid = H - g0;
        wielki(NAZWY_DZIALOW[SKROTY], x0, 40, Styl.BIEL); poleSzukania(x0, w);
        int width=(w-24)/4;
        quick("Anime",x0,width,true,()->{wybierz(Moduly.FINISHER);finishGroup=0;});
        quick("Smugi",x0+width+8,width,false,()->wybierz(Moduly.SLAD));
        quick("Licho Tune",x0+2*(width+8),width,false,()->wybierz(Moduly.TUNE));
        quick(minecraft.player==null?"HUD":"Edytuj HUD",x0+3*(width+8),width,false,()->{
            if(minecraft.player==null)idz(Dzial.HUD.ordinal());else ustawiaHud=true;
        });
        kol = w >= 880 ? 4 : w >= 705 ? 3 : w >= 455 ? 2 : 1;
        int kw = (w - ODST * (kol - 1)) / kol, kh = kw * 9 / 16 + PASEK, y = 20;
        // Funkcje z dużych kafelków już tu są, więc niżej stoją tylko inne.
        List<Modul> ost = new ArrayList<>();
        for (Modul z : Moduly.OSTATNIE) { boolean jest = ost.size() >= kol; for (Skrot s : NA_SKROTY) jest |= s.funkcja == z; if (!jest) ost.add(z); }
        int rzedy = (NA_SKROTY.length + kol - 1) / kol, dol = y + rzedy * (kh + ODST);
        reveal(y+Math.max(0,focus)/kol*(kh+ODST),kh,wid);
        wysL = dol + (ost.isEmpty() ? 20 : 52 + kh + 40);
        celSz = Mth.clamp(celSz, 0, Math.max(0, wysL - wid)); przewSz = plyn(przewSz, celSz); PRZEW[SKROTY] = celSz;
        r.wytnij(W0, g0, W - W0, wid);
        int dy = g0 - Math.round(przewSz); float t = sek(wejscieKart);
        for (int i = 0; i < NA_SKROTY.length; i++) {
            int x = x0 + i % kol * (kw + ODST), yy = y + i / kol * (kh + ODST) + dy;
            if (yy + kh < g0 || yy > H) { najSkrotu[i] = 0; continue; }
            if(focus==i)r.ramka(x-5,yy-5,kw+10,kh+10,4,Styl.akcent);
            kafelSkrotu(i, x, yy, kw, kh, gladko((t - .022f * (i % kol + i / kol * 1.6f)) / .24f), g0);
        }
        if (!ost.isEmpty()) {
            if (dol + dy < H) r.duzy("Ostatnio zmieniane", x0, dol + 12 + dy, Styl.SZARY);
            for (int i = 0; i < ost.size(); i++) { int yy = dol + 52 + dy; if (yy + kh < g0 || yy > H) ost.get(i).najazd = 0; else karta(ost.get(i), x0 + i * (kw + ODST), yy, kw, kh, gladko((t - .022f * (i + rzedy * 1.6f)) / .24f), g0); }
        }
        r.koniecWycinania();
        suwakBoczny(W - 14, g0 + 10, wid - 20, wysL, przewSz, v -> celSz = przewSz = v);
    }
    private void kafelSkrotu(int nr, int x, int y, int w, int h, float u, int g0) {
        if (u <= 0) return;
        Skrot s = NA_SKROTY[nr]; int ph = h - PASEK, gora = Math.max(y, g0);
        boolean nad = u > .9f && my >= g0 && nad(x, y, w, h);
        float n = najSkrotu[nr] = plynnie(najSkrotu[nr], nad ? 1 : 0);
        var p = r.g.pose(); p.pushMatrix(); p.translate(0, (1 - u) * 34 - 5 * n);
        if (n > .05f) {
            int rw = Math.round(24 * n);
            r.wytnij(x, y - 40, w, 40);
            r.obraz(ROG, x + 14, y - rw + 1, 4, Styl.akcent); r.obraz(ROG_P, x + w - 38, y - rw + 1, 4, Styl.akcent);
            r.koniecWycinania();
            kafel(x - 3, y - 3, w + 6, h + 6, Styl.alfa(Styl.akcent, n));
        }
        kafel(x, y, w, h, Styl.alfa(Styl.miks(0xFF1B170D, 0xFF2B2415, n), u));
        if (!obrazek(s.obraz, x, y, w, ph, nad && n > .4f, Styl.alfa(0xFFFFFFFF, u))) { r.prost(x + 4, y, w - 8, 4, 0xFF221C10); r.prost(x, y + 4, w, ph - 4, 0xFF221C10); }
        opis(s.nazwa, x + 16, y + ph + 18, w-54, Styl.alfa(nad ? Styl.akcent : Styl.BIEL, u));
        r.obraz(Obrazki.STRZALKA, x + w - 26, y + ph + 17, 3, nad ? Styl.akcent : Styl.SZARY);
        p.popMatrix();
        if (y + h > gora) strefy.add(new Strefa(x, gora, w, y + h - gora, (b, a, e) -> openShortcut(nr)));
    }

    private int kol = 5, focus=-1;
    private boolean scrollToFocus;
    private int[] cardX=new int[16],cardY=new int[16];
    private final java.util.Map<Dzial,List<Modul>> sections=new java.util.EnumMap<>(Dzial.class);
    private final List<Modul> visibleCards=new ArrayList<>();
    private boolean shortcuts(){return widok==SKROTY && szukaj.isEmpty();}
    private void reveal(int top,int height,int space){
        if(!scrollToFocus || focus<0)return;
        scrollToFocus=false;
        if(top<celSz+8)celSz=Math.max(0,top-12);
        else if(top+height>celSz+space-8)celSz=top+height-space+12;
    }
    private void openShortcut(int i){
        Skrot s=NA_SKROTY[i];
        if(s.funkcja==null)idz(s.dzial.ordinal());
        else {Dzwieki.klik();wybierz(s.funkcja);}
    }
    private void resetSearch(){
        szukaj=""; focus=-1; scrollToFocus=false;
        celSz=przewSz=PRZEW[widok];
    }
    private boolean moveFocus(int key){
        if(wybrany!=null || ustawiaHud || widok==PROFILE&&szukaj.isEmpty())return false;
        int n=shortcuts()?NA_SKROTY.length:visibleCards.size();
        if(n==0)return false;
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){
            if(focus<0&&szukaj.isEmpty())return false;
            focus=Mth.clamp(focus,0,n-1);
            if(shortcuts())openShortcut(focus);
            else {wybierz(visibleCards.get(focus));Dzwieki.klik();}
            return true;
        }
        switch(key){
            case GLFW.GLFW_KEY_HOME -> focus=0;
            case GLFW.GLFW_KEY_END -> focus=n-1;
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> focus=focus<0?0:Math.floorMod(focus+(key==GLFW.GLFW_KEY_LEFT?-1:1),n);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN -> {
                int step=key==GLFW.GLFW_KEY_DOWN?1:-1;
                if(focus<0||focus>=n)focus=step>0?0:n-1;
                else if(shortcuts())focus=Mth.clamp(focus+kol*step,0,n-1);
                else {
                    int next=focus+step;
                    while(next>=0&&next<n&&cardY[next]==cardY[focus])next+=step;
                    if(next>=0&&next<n){
                        int best=next;
                        for(int i=next;i>=0&&i<n&&cardY[i]==cardY[next];i+=step)
                            if(Math.abs(cardX[i]-cardX[focus])<Math.abs(cardX[best]-cardX[focus]))best=i;
                        focus=best;
                    }
                }
            }
            default -> {return false;}
        }
        scrollToFocus=true;
        return true;
    }
    private void karty() {
        boolean szuka = !szukaj.isEmpty(), naglowki = !szuka && widok < 8;
        List<Modul> m = naLiscie();
        if (naglowki && widok == Dzial.STROJ.ordinal()) m.remove(Moduly.WYGLADY); // te wyglądy są na górze, każdy na swoim obrazku
        // Pasek grup: na długich stronach jeden klik przewija od razu do właściwej części.
        List<String> grupy = new ArrayList<>(); if (naglowki) for (Modul z : m) if (!z.grupa.isEmpty() && !grupy.contains(z.grupa)) grupy.add(z.grupa);
        int x0 = W0 + 44, w = W - x0 - 44, gx = x0, gy = 98; int[] gpx = new int[grupy.size()], gpy = new int[grupy.size()];
        if (grupy.size() < 2) grupy.clear();
        for (int i = 0; i < grupy.size(); i++) { int gw = r.szer(grupy.get(i), Styl.MALA) + 28; if (gx + gw > x0 + w && gx > x0) { gx = x0; gy += 40; } gpx[i] = gx; gpy[i] = gy; gx += gw + 6; }
        int g0 = grupy.isEmpty() ? 104 : gy + 46, wid = H - g0;
        kol = Mth.clamp((w + ODST) / (290 + ODST), 1, 6);
        int kw = Math.min(360, (w - ODST * (kol - 1)) / kol), kh = kw * 9 / 16 + PASEK;
        wielki(szuka ? "Wyniki" : NAZWY_DZIALOW[widok], x0, 40, Styl.BIEL);
        int px = poleSzukania(x0, w);
        if (!szuka && widok == Dzial.HUD.ordinal() && minecraft.player != null) { int bw = r.szer("Ustaw na ekranie", Styl.DUZA) + 40; if (px - bw - 14 > x0 + 2*r.szer(NAZWY_DZIALOW[widok],Styl.DUZA)+8) guzikDuzy("Ustaw na ekranie", px - bw - 14, 36, bw, true, () -> ustawiaHud = true); }

        // Najpierw miejsca, potem rysowanie, bo wysokość jest potrzebna do przewijania.
        visibleCards.clear();visibleCards.addAll(m);
        if(m.size()>cardX.length){cardX=new int[m.size()+8];cardY=new int[m.size()+8];}
        int[] mx0=cardX,my0=cardY; List<Object[]> tytuly = new ArrayList<>();
        boolean wyglady = naglowki && widok == Dzial.STROJ.ordinal(); int wh = Mth.clamp((w - 5 * 10) / 6 * 4 / 5, 90, 190);
        int y = wyglady ? 28 + 40 + wh + 34 : 28, k = 0; String pop = null;
        for (int i = 0; i < m.size(); i++) {
            Modul z = m.get(i);
            if (naglowki && !z.grupa.equals(pop)) { if (k > 0) { k = 0; y += kh + ODST; } if (!z.grupa.isEmpty()) { if (pop != null) y += 18; tytuly.add(new Object[]{z.grupa, y - 6}); y += 46; } pop = z.grupa; }
            if (k == kol) { k = 0; y += kh + ODST; }
            mx0[i] = x0 + k * (kw + ODST); my0[i] = y; k++;
        }
        if(focus>=m.size())focus=-1;
        if(focus>=0)reveal(my0[focus],kh,wid);
        wysL = m.isEmpty() ? 0 : y + kh + 40;
        celSz = Mth.clamp(celSz, 0, Math.max(0, wysL - wid)); przewSz = plyn(przewSz, celSz);
        if (!szuka) PRZEW[widok] = celSz;
        r.wytnij(W0, g0, W - W0, wid);
        int dy = g0 - Math.round(przewSz);
        if (wyglady && 28 + 40 + wh + dy > g0) wygladyNaStart(x0, 28 + dy, w, wh, g0);
        for (Object[] o : tytuly) if ((int) o[1] + dy > g0 - 30 && (int) o[1] + dy < H) r.duzy((String) o[0], x0, (int) o[1] + dy, Styl.SZARY);
        float t = sek(wejscieKart);
        for (int i = 0; i < m.size(); i++) {
            int yy = my0[i] + dy;
            if (yy + kh < g0 || yy > H) { m.get(i).najazd = 0; continue; }
            if(focus==i)r.ramka(mx0[i]-5,yy-5,kw+10,kh+10,4,Styl.akcent);
            karta(m.get(i), mx0[i], yy, kw, kh, gladko((t - .022f * ((mx0[i] - x0) / (float) kw + Math.max(0, yy - g0) / (float) kh * 1.6f)) / .24f), g0);
        }
        if (m.isEmpty()) {
            wielki(szuka ? "Nie ma takiej funkcji" : "Jeszcze pusto", x0, g0 + 60, Styl.SZARY);
            r.duzy(szuka ? "Spróbuj: hitbox, ślad, zbroja albo fps." : "Kliknij serce na dowolnej karcie, a znajdziesz ją tutaj.", x0, g0 + 112, Styl.SZARY);
        }
        r.koniecWycinania();
        int tu = -1; for (int i = 0; i < tytuly.size(); i++) if ((int) tytuly.get(i)[1] - przewSz < wid / 3f) tu = i;
        if (przewSz >= Math.max(0, wysL - wid) - 2 && wysL > wid) tu = Math.max(tu, tytuly.size() - 1);
        for (int i = 0; i < grupy.size(); i++) {
            String n = grupy.get(i); int gw = r.szer(n, Styl.MALA) + 28, cel = 0; for (Object[] o : tytuly) if (o[0].equals(n)) cel = (int) o[1] - 14;
            boolean nadG = nad(gpx[i], gpy[i], gw, 34), wyb = tu == i; int c = cel;
            kafelek(gpx[i], gpy[i], gw, 34, wyb ? Styl.akcent : nadG ? Styl.CZERN3 : 0xF21B170D);
            r.maly(n, gpx[i] + 14, gpy[i] + 12, wyb ? Styl.naTle(Styl.akcent) : nadG ? Styl.BIEL : Styl.SZARY);
            strefy.add(new Strefa(gpx[i], gpy[i], gw, 34, (b, aa, e) -> { celSz = Math.max(0, c); Dzwieki.klik(); }));
        }
        suwakBoczny(W - 14, g0 + 10, wid - 20, wysL, przewSz, v -> celSz = przewSz = v);
    }
    /** Pasek całych wyglądów na górze Postaci: obrazek z gry i jeden klik. */
    private static final net.minecraft.resources.Identifier ZDJ_WYGLADOW = Styl.id("textures/wyglady.png");
    private final float[] najWygladu = new float[6];
    private void wygladyNaStart(int x, int y, int w, int h, int g0) {
        String[] n = pl.licho.ust.GotoweWyglady.NAZWY; int odst = 10, b = (w - odst * (n.length - 1)) / n.length, teraz = pl.licho.ust.GotoweWyglady.teraz();
        r.duzy("Cały wygląd jednym kliknięciem", x, y, Styl.SZARY);
        if (pl.licho.ust.GotoweWyglady.mozeCofnac()) { String t = "Wróć do moich ustawień"; int tw = r.szer(t, Styl.DUZA); boolean nad = y >= g0 && nad(x + w - tw, y - 8, tw, 32); r.duzy(t, x + w - tw, y, nad ? Styl.BIEL : Styl.akcent); if (y >= g0) strefy.add(new Strefa(x + w - tw, y - 8, tw, 32, (q, a, e) -> { pl.licho.ust.GotoweWyglady.cofnij(); Dzwieki.klik(); })); }
        y += 34;
        for (int i = 0; i < n.length; i++) {
            int bx = x + i * (b + odst), nr = i, gora = Math.max(y, g0); int[] c = pl.licho.ust.GotoweWyglady.BARWY[i]; boolean nad = my >= g0 && nad(bx, y, b, h), wyb = i == teraz;
            najWygladu[i] = plynnie(najWygladu[i], nad || wyb ? 1 : 0); float u = najWygladu[i];
            if (u > .02f) kafel(bx - 3, y - 3, b + 6, h + 6, Styl.alfa(wyb ? Styl.akcent : 0xFF000000 | (nr >= 4 ? c[1] : c[0]), u));
            kafel(bx, y, b, h, Styl.CZERN2);
            // kadr trzyma proporcje i lekko się przybliża pod kursorem
            float pr = b / (float) h, sw = Math.min(400, 300 * pr), sh = Math.min(300, 400 / pr), z = 1 - .08f * u; sw *= z; sh *= z;
            float su = i % 3 * 400 + (400 - sw) / 2, sv = i / 3 * 300 + (300 - sh) / 2;
            r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ZDJ_WYGLADOW, bx + 2, y + 2, su, sv, b - 4, h - 4, Math.round(sw), Math.round(sh), 1200, 600);
            r.prost(bx, y + h - 34, b, 34, wyb ? Styl.akcent : 0xE014110A); r.prost(bx, y + h - 37, b / 2, 3, 0xFF000000 | c[0]); r.prost(bx + b / 2, y + h - 37, b - b / 2, 3, 0xFF000000 | c[1]);
            r.duzy(n[i], bx + 12, y + h - 23, wyb ? Styl.naTle(Styl.akcent) : Styl.BIEL);
            if (y + h > gora) strefy.add(new Strefa(bx, gora, b, y + h - gora, (q, a, e) -> { if (q == 1) { Dzwieki.klik(); wybierz(Moduly.WYGLADY); return; } if (nr == pl.licho.ust.GotoweWyglady.teraz()) pl.licho.ust.GotoweWyglady.cofnij(); else pl.licho.ust.GotoweWyglady.zestaw(nr); Dzwieki.klik(); }));
        }
    }
    private void kafelek(int x, int y, int w, int h, int k) { r.prost(x + 2, y, w - 4, h, k); r.prost(x, y + 2, 2, h - 4, k); r.prost(x + w - 2, y + 2, 2, h - 4, k); }
    /** Prostokąt ze ściętymi rogami, jak kafelek z gry. */
    private void kafel(int x, int y, int w, int h, int k) { r.prost(x + 4, y, w - 8, h, k); r.prost(x, y + 4, 4, h - 8, k); r.prost(x + w - 4, y + 4, 4, h - 8, k); }
    private static final int[] ROG = Obrazki.biegi("X.....", "XX....", "XX....", "XXX...", ".XXXX.", "..XXXX"), ROG_P = Obrazki.biegi(".....X", "....XX", "....XX", "...XXX", ".XXXX.", "XXXX..");

    /** Karta to mały stwór: po najechaniu wyrastają jej rogi, a oko włącza funkcję. */
    private void karta(Modul z, int x, int y, int w, int h, float u, int g0) {
        if (u <= 0) return;
        int ph = h - PASEK;
        boolean nad = u > .9f && my >= g0 && nad(x, y, w, h);
        z.najazd = plynnie(z.najazd, nad ? 1 : 0);
        float n = z.najazd;
        var p = r.g.pose(); p.pushMatrix(); p.translate(0, (1 - u) * 34 - 5 * n);
        int kol = z.wl ? Styl.akcent : nad ? Styl.BIEL : Styl.SZARY;
        if (n > .05f) {
            int rw = Math.round(24 * n), ramka = z.wl ? Styl.akcent : Styl.BIEL;
            r.wytnij(x, y - 40, w, 40);
            r.obraz(ROG, x + 14, y - rw + 1, 4, ramka); r.obraz(ROG_P, x + w - 38, y - rw + 1, 4, ramka);
            r.koniecWycinania();
            kafel(x - 3, y - 3, w + 6, h + 6, Styl.alfa(ramka, n));
        }
        kafel(x, y, w, h, Styl.alfa(Styl.miks(0xFF1B170D, 0xFF2B2415, n), u));
        int jasno = Styl.alfa(Styl.miks(z.wl || z.stala ? 0xFFFFFFFF : 0xFF958D7A, 0xFFFFFFFF, n), u);
        if (!obrazek(z, x, y, w, ph, nad && n > .4f, jasno)) {
            r.prost(x + 4, y, w - 8, 4, 0xFF221C10); r.prost(x, y + 4, w, ph - 4, 0xFF221C10);
            int[] o = Obrazki.DZIALY[z.miejsce.ordinal()]; int ow = 0, oh = 0; for (int b = 0; b < o.length; b += 3) { ow = Math.max(ow, o[b] + o[b + 2]); oh = Math.max(oh, o[b + 1] + 1); }
            r.obraz(o, x + (w - ow * 8) / 2, y + (ph - oh * 8) / 2, 8, Styl.miks(Styl.CZERN3, kol, .25f + .5f * n));
        }
        // Nazwa i oko.
        boolean oko = nad && !z.stala && mx >= x + w - 82 && my >= y + ph - 8, serce = nad && !oko && mx >= x + w - 46 && my < y + 44;
        if (oko) r.prost(x + w - 82, y + ph, 78, PASEK, Styl.CZERN3);
        List<String> nz = dwaRazy(z.nazwa, w - (z.stala ? 56 : 98));
        for (int i = 0; i < nz.size(); i++) r.duzy(nz.get(i), x + 16, y + ph + (nz.size() == 1 ? 18 : 8 + 20 * i), Styl.alfa(kol, u));
        if (z.stala) r.obraz(Obrazki.STRZALKA, x + w - 26, y + ph + 17, 3, nad ? Styl.akcent : Styl.CIEMNY); else powieka(x + w - 71, y + ph + 10, 4, z.wl, z);
        if (nad || z.ulubiona) { r.obraz(Obrazki.SERCE, x + w - 34, y + 14, 2, 0xB0000000); r.obraz(Obrazki.SERCE, x + w - 35, y + 12, 2, serce ? Styl.BIEL : z.ulubiona ? Styl.akcent : Styl.SZARY); }
        // W wynikach szukania widać, w którym dziale leży funkcja.
        int zn = x + 10;
        if (!szukaj.isEmpty() || widok == SKROTY) { String s = z.miejsce.nazwa; int kw = r.szer(s, Styl.MALA) + 14; r.prost(zn, y + 10, kw, 24, 0xE614110A); r.maly(s, zn + 7, y + 17, Styl.akcent); zn += kw + 6; }
        if (z.skrot.v != GLFW.GLFW_KEY_UNKNOWN) { String s = klawisz(z.skrot.v); int kw = r.szer(s, Styl.MALA) + 14; r.prost(zn, y + 10, kw, 24, 0xE614110A); r.maly(s, zn + 7, y + 17, Styl.BIEL); }
        p.popMatrix();
        int gora = Math.max(y, g0); if (y + h <= gora) return;
        strefy.add(new Strefa(x, gora, w, y + h - gora, (b, a, e) -> {
            if (b == 0 && a >= x + w - 46 && e < y + 44) { z.ulubiona = !z.ulubiona; Konfig.zmieniono(); Dzwieki.klik(); }
            else if (!z.stala && (b == 1 || b == 0 && a >= x + w - 82 && e >= y + ph - 8)) przelacz(z);
            else { Dzwieki.klik(); wybierz(z); }
        }));
    }
    /** Nagranie z gry albo żywy napis HUD-u na tle z gry. */
    private boolean obrazek(Modul z, int x, int y, int w, int h, boolean gra, int k) {
        Element el = null; if (z.dzial == Dzial.HUD) for (Element e : Hud.ELEMENTY) if (e.modul == z) el = e;
        String id = el != null && Klipy.ma("hud") ? "hud" : z.id;
        if (el == null && (gra ? Podglad.rysuj(r.g, z, x, y, w, h, Styl.SKALE[r.skala], 4, k) : Podglad.karta(r.g, z, x, y, w, h, Styl.SKALE[r.skala], 4, k))) return true;
        if (!Klipy.ma(id)) return false;
        float a = 4f / w, b = 4f / h; boolean j = Klipy.rysuj(r.g, id, gra && el == null, x + 4, y, w - 8, h, a, 0, 1 - a, 1, k);
        if (j) { Klipy.rysuj(r.g, id, gra && el == null, x, y + 4, 4, h - 4, 0, b, a, 1, k); Klipy.rysuj(r.g, id, gra && el == null, x + w - 4, y + 4, 4, h - 4, 1 - a, b, 1, 1, k); }
        if (j && el != null) el.miniatura(r, x + 16, y + 14, w - 32, h - 28);
        return j;
    }
    /** Z ekranu startowego nie widać gry, więc podgląd jest duży. */
    private void duzyPodglad() {
        if (!Podglad.ma(wybrany) && !Klipy.ma(wybrany.id)) return;
        int x0 = ux + W2 + 60, w = Math.min(W - x0 - 60, 960), h = w * 9 / 16; if (w < 200) return;
        int x = x0 + (W - 60 - x0 - w) / 2, y = (H - h) / 2;
        kafel(x - 4, y - 4, w + 8, h + 8, Styl.CZERN); okno(wybrany, x, y, w, h);
    }
    /** Żywy podgląd z Twoimi ustawieniami, a gdy go nie ma, nagranie z gry. */
    private boolean okno(Modul m, int x, int y, int w, int h) {
        if (!Podglad.rysuj(r.g, m, x, y, w, h, Styl.SKALE[r.skala], 0, -1)) return Klipy.rysuj(r.g, m.id, true, x, y, w, h, 0, 0, 1, 1, -1);
        if (!Podglad.zmieniaPore(m)) return true;
        String t = Podglad.noc(m) ? "Noc" : "Dzień";
        int bw = r.szer(t, Styl.MALA) + 24, bx = x + w - bw - 10, by = y + h - 38;
        boolean nad = nad(bx, by, bw, 28);
        r.prost(bx, by, bw, 28, nad ? Styl.akcent : 0xD014110A); r.maly(t, bx + 12, by + 9, nad ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefy.add(new Strefa(bx, by, bw, 28, (b, a, e) -> { Podglad.przelaczPore(m); Dzwieki.klik(); }));
        return true;
    }
    private void guzikDuzy(String t, int x, int y, int w, boolean zolty, Runnable co) {
        boolean nad = nad(x, y, w, 46);
        r.prost(x, y, w, 46, nad ? Styl.BIEL : zolty ? Styl.akcent : 0xF21B170D);
        r.srodek(t, Styl.DUZA, x + w / 2, y + 17, nad ? Styl.CZERN : zolty ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefy.add(new Strefa(x, y, w, 46, (b, a, e) -> { co.run(); Dzwieki.klik(); }));
    }

    // ------------------------------------------------------------------ profile
    private String nazwaProfilu = "", profilMowi = "", usuwany;
    private long profilOd;
    private void profilPowiedz(String s) { profilMowi = s; profilOd = pl.licho.Zegar.ms(); Dzwieki.klik(); }
    private int guzik(String t, int x, int y, boolean zolty, Runnable co) {
        int w = r.szer(t, Styl.MALA) + 26; boolean nad = nad(x, y, w, 34);
        r.prost(x, y, w, 34, zolty || nad ? Styl.akcent : Styl.CZERN3);
        r.maly(t, x + 13, y + 12, zolty || nad ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefy.add(new Strefa(x, y, w, 34, (b, a, e) -> co.run()));
        return x + w + 6;
    }
    private void zapiszProfil() { if (pl.licho.ust.Profile.utworz(nazwaProfilu)) { profilPowiedz("Zapisany: " + pl.licho.ust.Profile.obecny); nazwaProfilu = ""; } else profilPowiedz("Wpisz inną, wolną nazwę"); }
    private void profile() {
        List<String> n = pl.licho.ust.Profile.lista();
        int x0 = W0 + 44, w = W - x0 - 44, g0 = 214;
        wielki("Profile", x0, 40, Styl.BIEL);
        int pw = Math.min(420, w);
        pole(nazwaProfilu, "Nazwa nowego profilu", Obrazki.PIORO, x0, 104, pw, () -> nazwaProfilu = "");
        int gx = x0 + pw + 10, a1 = r.szer("Zapisz obecne ustawienia", Styl.DUZA) + 40, a2 = r.szer("Wklej kod", Styl.DUZA) + 40;
        boolean drugi = gx + a1 + a2 + 10 > x0 + w;
        if (drugi) { gx = x0; g0 += 56; }
        int rzad = drugi ? 160 : 104;
        guzikDuzy("Zapisz obecne ustawienia", gx, rzad, a1, !nazwaProfilu.isEmpty(), this::zapiszProfil);
        guzikDuzy("Wklej kod", gx + a1 + 10, rzad, a2, false, () -> profilPowiedz(pl.licho.ust.Profile.zKodu(minecraft.keyboardHandler.getClipboard(), nazwaProfilu) ? "Włączony: " + pl.licho.ust.Profile.obecny : "Nie udało się wczytać kodu"));
        boolean nowe = pl.licho.Zegar.ms() - profilOd < 3500 && !profilMowi.isEmpty();
        r.duzy(nowe ? profilMowi : "Profil pamięta wszystkie ustawienia i położenie HUD-u. Możesz go przypiąć do serwera.", x0, g0 - 42, nowe ? Styl.akcent : Styl.SZARY);
        int kol = Math.max(1, (w + ODST) / (400 + ODST)), kw = Math.min(520, (w - ODST * (kol - 1)) / kol), kh = 156, wid = H - g0;
        wysL = (n.size() + kol - 1) / kol * (kh + ODST) + 30;
        celSz = Mth.clamp(celSz, 0, Math.max(0, wysL - wid)); przewSz = plyn(przewSz, celSz);
        r.wytnij(W0, g0, W - W0, wid);
        var ser = minecraft.getCurrentServer();
        String ip = ser == null || ser.isLan() || ser.isRealm() ? null : ser.ip.toLowerCase(java.util.Locale.ROOT);
        for (int i = 0; i < n.size(); i++) {
            String s = n.get(i); int x = x0 + i % kol * (kw + ODST), y = g0 + 6 + i / kol * (kh + ODST) - Math.round(przewSz);
            if (y + kh < g0 || y > H) continue;
            boolean tu = s.equals(pl.licho.ust.Profile.obecny), nad = nad(x, y, kw, kh) && my >= g0;
            if (tu || nad) kafel(x - 3, y - 3, kw + 6, kh + 6, tu ? Styl.akcent : Styl.CZERN3);
            kafel(x, y, kw, kh, 0xFF1B170D);
            r.obraz(Obrazki.DZIALY[PROFILE], x + 18, y + 22, 2, tu ? Styl.akcent : Styl.SZARY); r.duzy(pl.licho.Jezyk.surowy(s), x + 50, y + 23, tu ? Styl.akcent : Styl.BIEL);
            boolean tutaj = ip != null && s.equals(pl.licho.ust.Profile.SERWERY.get(ip)); long ile = pl.licho.ust.Profile.SERWERY.values().stream().filter(s::equals).count();
            if (ile > 0) r.prawy(tutaj ? "włącza się na tym serwerze" : ile == 1 ? "ma swój serwer" : "serwery: " + ile, Styl.MALA, x + kw - 16, y + 48, Styl.SZARY);
            int gora = Math.max(y, g0); if (y + kh <= gora) continue;
            strefy.add(new Strefa(x, gora, kw, y + kh - gora, (b, a, e) -> profilPowiedz(pl.licho.ust.Profile.wczytaj(s) ? "Włączony: " + s : "Nie da się wczytać: " + s)));
            if (y + 66 < g0) continue;
            int bx = x + 16, by = y + 66;
            if (tu) bx = guzik("Zapisz zmiany", bx, by, false, () -> profilPowiedz(pl.licho.ust.Profile.zapisz(s) ? "Zapisany: " + s : "Nie udało się zapisać"));
            bx = guzik("Kopiuj kod", bx, by, false, () -> { String kod = pl.licho.ust.Profile.kod(s); if (kod.isEmpty()) { profilPowiedz("Nie udało się skopiować"); return; } minecraft.keyboardHandler.setClipboard(kod); profilPowiedz("Kod jest w schowku. Możesz go wysłać znajomym."); });
            bx = x + 16; by += 40;
            if (ip != null) bx = guzik(tutaj ? "Odepnij" : "Na ten serwer", bx, by, false, () -> { if (tutaj) pl.licho.ust.Profile.SERWERY.remove(ip); else pl.licho.ust.Profile.SERWERY.put(ip, s); Konfig.zmieniono(); Dzwieki.klik(); });
            guzik(s.equals(usuwany) ? "Na pewno?" : "Usuń", bx, by, false, () -> { if (s.equals(usuwany)) { boolean ok = pl.licho.ust.Profile.usun(s); usuwany = null; profilPowiedz(ok ? "Usunięty: " + s : "Nie udało się usunąć"); } else { usuwany = s; Dzwieki.klik(); } });
        }
        if (n.isEmpty()) { wielki("Zrób pierwszy", x0, g0 + 40, Styl.SZARY); r.duzy("Jeden na walkę, drugi na budowanie. Przełączysz je jednym kliknięciem.", x0, g0 + 92, Styl.SZARY); }
        r.koniecWycinania();
        suwakBoczny(W - 14, g0 + 10, wid - 20, wysL, przewSz, v -> celSz = przewSz = v);
    }

    // ------------------------------------------------------------------ ustawianie HUD-u na ekranie
    private void pasekHudu() {
        String t = "Przeciągnij, żeby przesunąć. Kółko zmienia wielkość, prawy przycisk otwiera ustawienia.";
        var fo = r.szer(t, Styl.DUZA) < W - 120 ? Styl.DUZA : Styl.MALA; int a = r.szer(t, fo), b1 = r.szer("Wszystko na swoje miejsca", Styl.DUZA) + 40, b2 = r.szer("Gotowe", Styl.DUZA) + 56, w = Math.max(a, b1 + b2 + 10) + 48, x = (W - w) / 2, y = 28;
        kafel(x, y, w, 132, 0xF514110A);
        r.srodek(t, fo, W / 2, y + 24, Styl.SZARY);
        int bx = (W - b1 - b2 - 10) / 2;
        guzikDuzy("Wszystko na swoje miejsca", bx, y + 62, b1, false, () -> { for (Element e : Hud.ELEMENTY) e.naMiejsce(); });
        guzikDuzy("Gotowe", bx + b1 + 10, y + 62, b2, true, () -> { ustawiaHud = false; wejscieKart = pl.licho.Zegar.nano(); });
        strefy.add(0, new Strefa(x, y, w, 132, (b, e, f) -> { }));
    }

    private void wybierz(Modul z) {
        if (z == wybrany) return;
        if(z==Moduly.FINISHER){
            finishGroup=groupOf(Moduly.FIN_STYL.v);
            if(!szukaj.isEmpty()){
                String query=Moduly.uprosc(szukaj.trim());
                for(int i=27;i<Moduly.FIN_STYL.nazwy.length;i++)
                    if(Moduly.uprosc(Moduly.FIN_STYL.nazwy[i]).contains(query))finishGroup=0;
            }
        }
        if (z == null) wejscieKart = pl.licho.Zegar.nano();
        else if (szukaj.isEmpty() && widok != ULUBIONE && widok != SKROTY && z.miejsce != dzial) { dzial = z.miejsce; widok = dzial.ordinal(); }
        ustawiaHud = false; wybrany = z; zmianaWyboru = pl.licho.Zegar.nano(); celU = przewU = 0; wysU = 0; otwarty = null; czekaNa = null; edytowana = null; spisz(z);
    }

    /** Przełącznik-powieka. p to wielkość piksela. */
    private void powieka(int x, int y, int p, boolean on, Object kto) {
        float t = kto == animowany && Moduly.MENU_ANIM.v ? Math.min(1,sek(animOd)/.12f) : 1;
        float v = on ? t : 1-t;
        int barwa=Styl.miks(Styl.KRAWEDZ,Styl.akcent,v);
        r.prost(x+p,y,12*p,7*p,barwa);
        r.prost(x,y+p,14*p,5*p,barwa);
        int a=x+p+Math.round(7*p*v);
        r.prost(a,y+p,5*p,5*p,Styl.miks(Styl.BIEL,Styl.naTle(Styl.akcent),v));
    }

    // ------------------------------------------------------------------ ustawienia wybranej funkcji
    private void powrotDoKart(Modul m, int x, int y, int w) {
        // powrót do kart, serce i ustawienia fabryczne
        String dokad = !szukaj.isEmpty() ? "Wyniki" : NAZWY_DZIALOW[widok]; boolean nadW = nad(x - 8, y - 14, r.szer(dokad, Styl.DUZA) + 48, 42);
        r.obraz(Obrazki.STRZALKA_L, x, y - 1, 3, nadW ? Styl.akcent : Styl.SZARY); r.duzy(dokad, x + 24, y, nadW ? Styl.akcent : Styl.SZARY);
        strefa(x - 8, y - 14, r.szer(dokad, Styl.DUZA) + 48, 42, (b, a, e) -> { Dzwieki.klik(); wybierz(null); });
        int ps = x + w - 20;
        r.obraz(Obrazki.SERCE, ps, y, 2, nad(ps - 8, y - 14, 34, 42) ? Styl.BIEL : m.ulubiona ? Styl.akcent : Styl.CIEMNY);
        strefa(ps - 8, y - 14, 34, 42, (b, a, e) -> { m.ulubiona = !m.ulubiona; Konfig.zmieniono(); Dzwieki.klik(); });
        if (m.zmieniony()) {
            boolean nz = nad(ps - 44, y - 14, 34, 42);
            r.obraz(Obrazki.POWROT, ps - 36, y, 2, nz ? Styl.BIEL : Styl.SZARY);
            if (nz) r.prawy("Przywróć domyślne", Styl.MALA, ps - 50, y + 3, Styl.BIEL);
            strefa(ps - 44, y - 14, 34, 42, (b, a, e) -> { m.domyslne(); zapamietaj(m); otwarty = null; Dzwieki.klik(); });
        }
        if (!zmiany.isEmpty() && zmiany.peek().m == m) {
            String c = "Cofnij"; int cw = r.szer(c, Styl.MALA), cx = ps - (m.zmieniony() ? 56 : 20) - cw; boolean nc = nad(cx - 6, y - 14, cw + 12, 42);
            if (!m.zmieniony() || !nad(ps - 44, y - 14, 34, 42)) { r.tekst(c, Styl.MALA, cx, y + 3, nc ? Styl.akcent : Styl.SZARY); strefa(cx - 6, y - 14, cw + 12, 42, (b, a, e) -> cofnijZmiane()); }
        }
    }

    private static final net.minecraft.resources.Identifier[] SCENY = java.util.stream.IntStream.rangeClosed(1,4)
        .mapToObj(i -> Styl.id("textures/tapety/" + pl.licho.ust.Tune.tapeta(i) + ".png"))
        .toArray(net.minecraft.resources.Identifier[]::new);

    private final pl.licho.ust.Rozmowa rozmowa = new pl.licho.ust.Rozmowa();
    private record Wpis(String pytanie, String odpowiedz) {}
    private final ArrayList<Wpis> historia = new ArrayList<>();
    private String wiadomosc = "";
    private int wpis = -1;

    private void wyslij(String s) {
        if (s.isBlank()) return;
        String pytanie = s.strip();
        historia.add(new Wpis(pytanie, rozmowa.odpowiedz(pytanie)));
        if (historia.size() > 12) historia.removeFirst();
        wpis = historia.size() - 1;
        wiadomosc = "";
        przewU = celU = 0;
    }
    private void dopisz(String tekst) {
        int limit = Math.max(0, 180 - wiadomosc.length());
        StringBuilder b = new StringBuilder(wiadomosc);
        tekst.codePoints().limit(limit).filter(c -> c >= 32 && c < 0xffff && c != 167 && !Character.isISOControl(c)
            && Character.getType(c) != Character.FORMAT && !Character.isSurrogate((char)c)).forEach(b::appendCodePoint);
        wiadomosc = b.toString().stripLeading();
        celU = 0;
    }
    private int czat(int x, int y, int w) {
        boolean en = pl.licho.Jezyk.angielski();
        boolean maly = w < 700;
        int bw = maly ? 100 : 138;
        int pw = w - bw * 2 - 20;
        String powitanie = en ? "Tell me what to change. Press Enter to apply or type undo." :
            "Napisz, co mam zmienić. Enter zastosuje ustawienia. Możesz napisać „cofnij”.";
        String odp = wpis < 0 ? powitanie : historia.get(wpis).odpowiedz;
        var linie = zawin(pl.licho.Jezyk.surowy(odp), w - 136, Styl.DUZA);
        int h = 30 + linie.size() * 23 + (wpis >= 0 ? 34 : 0);
        kafel(x, y, w, h, 0xF21B170D);
        int a = y + 17;
        if (wpis >= 0) {
            r.duzy(en ? "You" : "Ty", x + 18, a, Styl.SZARY);
            r.wytnij(x + 112, a - 5, w - 255, 26);
            r.duzy(pl.licho.Jezyk.surowy(historia.get(wpis).pytanie), x + 112, a, Styl.BIEL);
            r.koniecWycinania();
            int bx = x + w - 118;
            r.srodek((wpis+1) + "/" + historia.size(), Styl.MALA, bx + 46, a + 3, Styl.SZARY);
            for (int d : new int[]{-1, 1}) {
                int px = bx + (d == 1 ? 76 : 0);
                if (wpis + d < 0 || wpis + d >= historia.size()) continue;
                r.obraz(d == 1 ? Obrazki.STRZALKA : Obrazki.STRZALKA_L, px, a, 3,
                    nad(px - 6, a - 8, 30, 30) ? Styl.BIEL : Styl.akcent);
                strefa(px - 6, a - 8, 30, 30, (b,c,e) -> wpis += d);
            }
            a += 34;
        }
        r.duzy("Licho", x + 18, a, Styl.akcent);
        for (String l : linie) { r.duzy(l, x + 112, a, Styl.BIEL); a += 23; }
        y += h + 8;
        String widok = wiadomosc;
        while (!widok.isEmpty() && r.szer(pl.licho.Jezyk.surowy(widok), Styl.DUZA) > pw - 98)
            widok = widok.substring(1);
        String podpowiedz = maly ? (en ? "Chat" : "Czat") :
            (en ? "Chat · More FPS in crowds, keep my style" : "Czat · Więcej FPS w tłumie, zostaw mój styl");
        if (r.szer(podpowiedz, Styl.DUZA) > pw - 56) podpowiedz = en ? "Chat" : "Czat";
        pole(pl.licho.Jezyk.surowy(widok), podpowiedz, Obrazki.PIORO, x, y, pw, () -> wiadomosc = "");
        guzikDuzy(en ? "Send" : "Wyślij", x + pw + 10, y, bw, true, () -> wyslij(wiadomosc));
        guzikDuzy(en ? "Undo" : "Cofnij", x + w - bw, y, bw, false, () -> wyslij(en ? "undo" : "cofnij"));
        return y + 46;
    }

    private void ustawieniaTune() {
        Modul m = Moduly.TUNE;
        int x = W0 + 44, w = W - x - 44;
        celU = Mth.clamp(celU, 0, Math.max(0, wysU - uh));
        przewU = plyn(przewU, celU);
        int y = 30 - Math.round(przewU), start = y;
        powrotDoKart(m, x, y, w);
        y += 48;
        wielki(m.nazwa, x, y, Styl.BIEL);
        y += 48;
        y = czat(x, y, w) + 26;
        var cel = Moduly.TUNE_CEL;
        r.duzy(cel.nazwa, x, y, Styl.BIEL);
        y += 32;
        int bw = (w - ODST * 2) / 3;
        for (int n = 0; n < 3; n++) {
            int nr = n;
            guzikDuzy(cel.nazwy[n], x + n * (bw + ODST), y, bw, cel.v == n,
                () -> { cel.v = nr; zmiana(m); Dzwieki.probka(cel); });
        }
        y += 80;
        var styl = Moduly.TUNE_STYL;
        r.duzy(styl.nazwa, x, y + 16, Styl.BIEL);
        int reset = r.szer(styl.nazwy[0], Styl.DUZA) + 40;
        guzikDuzy(styl.nazwy[0], x + w - reset, y, reset, styl.v == 0,
            () -> { styl.v = 0; zmiana(m); });
        y += 64;
        int kolumny = w >= 940 ? 4 : 2;
        int kw = (w - (kolumny - 1) * ODST) / kolumny;
        int ph = Math.min(256, kw * 9 / 16);
        for (int n = 0; n < SCENY.length; n++) {
            int nr = n + 1, bx = x + n % kolumny * (kw + ODST);
            int by = y + n / kolumny * (ph + PASEK + ODST);
            int h = ph + PASEK;
            boolean wybrana = styl.v == nr, nad = nad(bx, by, kw, h);
            if (nad || wybrana) kafel(bx - 3, by - 3, kw + 6, h + 6, Styl.akcent);
            kafel(bx, by, kw, h, wybrana ? Styl.akcent : nad ? 0xFF2B2415 : 0xFF1B170D);
            int cw = nad && Moduly.MENU_ANIM.v ? 236 : 256;
            int ch = Math.max(1, cw * ph / kw);
            r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCENY[n],
                bx, by, (256 - cw) / 2f, (144 - ch) / 2f, kw, ph, cw, ch, 256, 144);
            int kolor = wybrana ? Styl.naTle(Styl.akcent) : nad ? Styl.akcent : Styl.BIEL;
            r.duzy(styl.nazwy[nr], bx + 16, by + ph + 18, kolor);
            r.obraz(Obrazki.STRZALKA, bx + kw - 26, by + ph + 17, 3, kolor);
            strefa(bx, by, kw, h, (b, a, e) -> {
                styl.v = b == 1 || styl.v == nr ? 0 : nr;
                zmiana(m); Dzwieki.probka(styl);
            });
        }
        y += (4 / kolumny) * (ph + PASEK + ODST) + 12;
        int pol = (w - ODST) / 2;
        kafel(x, y, pol, 174, 0xF21B170D);
        int lewa = y + 18, prawa = y - 4;
        for (Opcja o : m.opcje) {
            if (o instanceof Opcja.Tak) lewa = opcja(m, o, x + 20, lewa, pol - 40);
            if (o instanceof Opcja.Akcja) prawa = opcja(m, o, x + pol + ODST, prawa, pol);
        }
        wysU = Math.max(lewa, prawa) - start + 54;
        suwakBoczny(W - 14, 10, H - 20, wysU, przewU, v -> celU = przewU = v);
    }

    private void ustawienia(float d) {
        Modul m = wybrany;
        r.prost(ux, 0, W2, H, 0xF514110A);
        celU = Mth.clamp(celU, 0, Math.max(0, wysU - uh));
        przewU = plyn(przewU, celU);
        int y = 30 - Math.round(przewU), x = ux + BOK, w = W2 - 2 * BOK - 6, y0 = y;
        powrotDoKart(m, x, y, w);
        y += 48;
        for (String l : dwaRazy(m.nazwa, w / 2)) { wielki(l, x, y, Styl.akcent); y += 40; }
        y += 6;
        if (m == Moduly.TUNE) y = czat(x, y, w);
        else for (String l : zawin(m.opis, w, Styl.DUZA)) { r.duzy(l, x, y, Styl.SZARY); y += 22; }
        y += 14;
        if (!m.stala) {
            boolean n = nad(x, y, w, 52); int ty = y;
            r.prost(x, y, w, 52, n ? Styl.CZERN3 : Styl.CZERN2); if (m.wl) r.prost(x, y, 4, 52, Styl.akcent);
            r.duzy(m.wl ? "Włączone" : "Wyłączone", x + 20, y + 20, m.wl ? Styl.akcent : Styl.SZARY); powieka(x + w - 76, y + 12, 4, m.wl, m);
            strefa(x, ty, w, 52, (b, a, e) -> przelacz(m)); y += 66;
        }
        if (minecraft.level != null && podgladWPanelu(m)) { int h = w * 9 / 16; if (okno(m, x, y, w, h)) y += h + 16; }
        if (m == Moduly.PVP_GOTOWE) y = zestawy(x, y, w);
        if (m == Moduly.WYGLADY) y = wyglady(x, y, w);
        if (m == Moduly.CELOWNIK) { y = podgladCelownika(x, y, w); y = wyborCelownika(m, Moduly.CEL_STYL, 0, x, y, w); y = rysowanieCelownika(m, x, y, w); }
        if (m == Moduly.CEL_BRONIE) y = celownikiBroni(m, x, y, w);
        if (m == Moduly.BRON) {
            y = opcja(m, Moduly.BRON_RODZAJ, x, y, w);
            y = Moduly.BRON_RODZAJ.v == 0 ? wyborBroni(x, y, w) : wyborBarwy(Kolorki.MIECZ, x, y, w);
        }
        if (m == Moduly.KOLORKI) { y = wyborRodzaju(x, y, w); y = wyborWzoru(kolRodzaj, x, y, w); if (Moduly.KOL_WZOR[kolRodzaj].v == 0) y = wyborBarwy(kolRodzaj, x, y, w); }
        if (m == Moduly.NIEBO) y = wyborNieba(x, y, w);
        if (m == Moduly.PELERYNA) y = wyborPeleryny(x, y, w);
        if (m == Moduly.TARCZA) y = wyborZdjecia(m, Moduly.TARCZA_WZOR, 5, x, y, w, (nr, a, b, s) -> pl.licho.bron.Obrona.ikona(r.g, false, nr, a, b, s));
        if (m == Moduly.KRYSZTAL) y = wyborZdjecia(m, Moduly.KRYSZTAL_WZOR, 5, x, y, w, (nr, a, b, s) -> pl.licho.bron.Obrona.ikona(r.g, true, nr, a, b, s));
        if (m == Moduly.KOTWICA) y = wyborZdjecia(m, Moduly.KOTWICA_WZOR, 6, x, y, w, (nr, a, b, s) -> pl.licho.bron.Obrona.ikonaKotwicy(r.g, nr, a, b, s));
        if (m == Moduly.START) y = wyborTapety(x, y, w);
        for (var q : pl.licho.hud.Paski.WSZYSTKIE) if (q.m == m) y = wyborPaska(q, x, y, w);
        if (m == Moduly.CZCIONKI) { y = wyborCzcionki(Moduly.CZC_KLIENTA, x, y, w); y = wyborCzcionki(Moduly.CZC_GRY, x, y, w); }
        for (Ubior u : Ubior.WSZYSTKIE) if (u.m == m) y = wyborStroju(u, x, y, w);
        if ((m == Moduly.BRON || m == Moduly.POSW || m == Moduly.RUCHY) && minecraft.player != null) y = pokazBron(x, y, w);
        for (Opcja o : m.opcje) if (o != Moduly.BRON_KTORA && o != Moduly.NIEBO_KTORE && o != Moduly.PEL_WZOR && !strojowa(o) && o.widoczna()) y = opcja(m, o, x, y, w);
        if (!m.stala) y = klaw(m, m.skrot, x, y, w);
        wysU = y - y0 + 34;
        suwakBoczny(ux + W2 - 8, ly + 8, uh - 16, wysU, przewU, v -> celU = przewU = v);
    }

    /** Podgląd w panelu tylko tam, gdzie zmiany nie widać od razu za menu. */
    private static boolean podgladWPanelu(Modul m) { return m == Moduly.KOLORKI || m == Moduly.TARCZA || m == Moduly.KRYSZTAL || m == Moduly.KOTWICA || (Podglad.ma(m) || Klipy.ma(m.id)) && switch (m.dzial) { case EFEKTY -> m != Moduly.NIEBO; case GRA, FPS -> true; case PVP -> m != Moduly.CELOWNIK && m != Moduly.CEL_BRONIE && m != Moduly.PVP_GOTOWE; case WYGLAD -> !m.stala; default -> false; }; }
    private List<String> dwaRazy(String s, int w) { s = pl.licho.Jezyk.t(s);
        if (r.szer(s, Styl.DUZA) <= w) return List.of(s);
        String[] a = s.split(" "); int naj = 0, ile = 9999;
        for (int i = 1; i < a.length; i++) { int d = Math.max(r.szer(String.join(" ", java.util.Arrays.copyOfRange(a, 0, i)), Styl.DUZA), r.szer(String.join(" ", java.util.Arrays.copyOfRange(a, i, a.length)), Styl.DUZA)); if (d < ile) { ile = d; naj = i; } }
        return naj == 0 ? List.of(s) : List.of(String.join(" ", java.util.Arrays.copyOfRange(a, 0, naj)), String.join(" ", java.util.Arrays.copyOfRange(a, naj, a.length)));
    }

    // ------------------------------------------------------------------ celowniki
    /** Wszystkie celowniki na kafelkach. "od" to liczba pozycji przed pierwszym stylem, na przykład "Jak zwykły". */
    private int wyborCelownika(Modul m, Opcja.Wybor c, int od, int x, int y, int w) {
        int kol = 7, odst = 5, b = (w - odst * (kol - 1)) / kol, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (b + odst), b, b)) pod = i;
        r.duzy(od == 0 ? "Gotowe i własne" : c.nazwa, x, y + 4, Styl.BIEL); r.prawy(c.nazwy[pod >= 0 ? pod : c.v], Styl.MALA, x + w, y + 8, Styl.SZARY);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i, styl = i < od ? Moduly.CEL_STYL.v : i - od;
            boolean tu = i == c.v && m.wl;
            r.prost(bx, by, b, b, tu || i == pod ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            r.g.pose().pushMatrix(); r.g.pose().translate(bx + b / 2, by + b / 2);
            Celownik.miniatura(r, styl, i < od ? Styl.SZARY : styl >= Celownik.PIERWSZY ? Styl.akcent : Styl.BIEL);
            r.g.pose().popMatrix();
            strefa(bx, by, b, b, (q, a, e) -> { c.v = nr; cofanie.clear(); if (!m.wl) m.ustaw(true); zmiana(m); Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (b + odst) + 8;
    }
    private final java.util.ArrayDeque<String> cofanie = new java.util.ArrayDeque<>();
    private String komunikat = "";
    private long komunikatDo;
    private void powiedz(String s) { komunikat = s; komunikatDo = pl.licho.Zegar.ms() + 2500; }
    private int przycisk(String n, int x, int y, int w, boolean wazny, Runnable co) {
        boolean nad = nad(x, y, w, 36);
        r.prost(x, y, w, 36, nad || wazny ? Styl.akcent : Styl.CZERN2);
        boolean d = r.szer(n, Styl.DUZA) <= w - 16; r.srodek(n, d ? Styl.DUZA : Styl.MALA, x + w / 2, y + (d ? 10 : 13), nad || wazny ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefa(x, y, w, 36, (b, a, e) -> { co.run(); Dzwieki.klik(); });
        return y + 42;
    }
    /** Rysowanie własnego celownika na kratce albo przerobienie gotowego. */
    private int rysowanieCelownika(Modul m, int x, int y, int w) {
        int styl = Moduly.CEL_STYL.v, nr = styl - Celownik.PIERWSZY, p = (w - 6) / 2;
        if (nr < 0) {
            return przycisk("Przerób ten celownik po swojemu", x, y, w, false, () -> {
                int cel = Celownik.WLASNE - 1;
                for (int i = Celownik.WLASNE - 1; i >= 0; i--) if (Moduly.CEL_WLASNY[i].czyDomyslna()) cel = i;
                String wzor = Celownik.naKratke(styl);
                cofanie.clear(); cofanie.push(Moduly.CEL_WLASNY[cel].v);
                Moduly.CEL_WLASNY[cel].v = wzor; Moduly.CEL_STYL.v = Celownik.PIERWSZY + cel; zmiana(m);
            }) + 6;
        }
        Opcja.Nazwa o = Moduly.CEL_WLASNY[nr];
        int n = Celownik.BOK, k = w / n, x0 = x + (w - k * n) / 2, y0 = y;
        int[] kr = Celownik.czytaj(o.v);
        r.prost(x0, y0, k * n, k * n, Styl.CZERN2);
        r.prost(x0 + n / 2 * k, y0, k, k * n, Styl.CZERN3); r.prost(x0, y0 + n / 2 * k, k * n, k, Styl.CZERN3);
        for (int i = 0; i <= n; i++) { r.prost(x0 + i * k, y0, 1, k * n + 1, 0xFF3A3322); r.prost(x0, y0 + i * k, k * n + 1, 1, 0xFF3A3322); }
        int kol = Moduly.CEL_KOL.kolor() | 0xFF000000;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) if ((kr[j] >> i & 1) != 0) r.prost(x0 + i * k + 1, y0 + j * k + 1, k - 1, k - 1, kol);
        if (nad(x0, y0, k * n, k * n)) { int i = (int) (mx - x0) / k, j = (int) (my - y0) / k; for (int l = 0; l < odbic(); l++) r.ramka(x0 + odb(i, l & 1) * k, y0 + odb(j, l >> 1) * k, k + 1, k + 1, 2, l == 0 ? Styl.akcent : Styl.alfa(Styl.akcent, .45f)); }
        strefa(x0, y0, k * n, k * n, (b, a, e) -> {
            int i0 = Mth.clamp((int) (a - x0) / k, 0, n - 1), j0 = Mth.clamp((int) (e - y0) / k, 0, n - 1);
            boolean rysuje = b != 1 && (Celownik.czytaj(o.v)[j0] >> i0 & 1) == 0;
            if (cofanie.size() > 40) cofanie.removeLast();
            cofanie.push(o.v);
            float[] byl = {a, e};
            ciag = (cx, cy) -> {
                int[] t = Celownik.czytaj(o.v);
                // Szybki ruch myszą też zostawia ciągłą kreskę.
                int kroki = 1 + (int) (Math.max(Math.abs(cx - byl[0]), Math.abs(cy - byl[1])) / (k / 2f));
                for (int s = 0; s <= kroki; s++) {
                    int i = (int) Math.floor((byl[0] + (cx - byl[0]) * s / kroki - x0) / k), j = (int) Math.floor((byl[1] + (cy - byl[1]) * s / kroki - y0) / k);
                    if (i < 0 || j < 0 || i >= n || j >= n) continue;
                    for (int l = 0; l < odbic(); l++) { int q = 1 << odb(i, l & 1), z = odb(j, l >> 1); t[z] = rysuje ? t[z] | q : t[z] & ~q; }
                }
                byl[0] = cx; byl[1] = cy;
                o.v = Celownik.pisz(t); zmiana(m);
            };
            ciag.ciag(a, e);
        });
        y += k * n + 8;
        r.maly(pl.licho.Zegar.ms() < komunikatDo ? komunikat : "Lewy przycisk rysuje, prawy zmazuje.", x, y + 2, pl.licho.Zegar.ms() < komunikatDo ? Styl.akcent : Styl.SZARY);
        y = opcja(m, Moduly.CEL_LUSTRO, x, y + 16, w);
        przycisk("Cofnij", x, y, p, false, () -> { if (!cofanie.isEmpty()) { o.v = cofanie.pop(); zmiana(m); } });
        y = przycisk("Wyczyść", x + p + 6, y, p, false, () -> { cofanie.push(o.v); o.domyslna(); zmiana(m); });
        przycisk("Kopiuj kod", x, y, p, false, () -> { minecraft.keyboardHandler.setClipboard("licho-celownik:" + o.v); powiedz("Kod jest w schowku. Możesz go wysłać."); });
        y = przycisk("Wklej kod", x + p + 6, y, p, false, () -> { String s = Celownik.kod(minecraft.keyboardHandler.getClipboard()); if (s == null) powiedz("W schowku nie ma kodu celownika."); else { cofanie.push(o.v); o.v = s; zmiana(m); powiedz("Wczytany."); } });
        return y + 8;
    }
    private static int odbic() { return Moduly.CEL_LUSTRO.v == 0 ? 1 : Moduly.CEL_LUSTRO.v == 1 ? 2 : 4; }
    private static int odb(int i, int czy) { return czy == 0 ? i : Celownik.BOK - 1 - i; }

    private static final net.minecraft.world.item.Item[] CB_RZECZ = {net.minecraft.world.item.Items.NETHERITE_SWORD, net.minecraft.world.item.Items.NETHERITE_AXE, net.minecraft.world.item.Items.BOW, net.minecraft.world.item.Items.MACE, net.minecraft.world.item.Items.END_CRYSTAL, net.minecraft.world.item.Items.RESPAWN_ANCHOR, net.minecraft.world.item.Items.ENDER_PEARL, net.minecraft.world.item.Items.SPLASH_POTION};
    private int cbKtory;
    /** Najpierw broń, pod nią jej celownik. */
    /** Style walki jako kafelki z przedmiotami. */
    private int zestawy(int x, int y, int w) {
        String[] n = pl.licho.ust.GotowePvp.NAZWY;
        for (int i = 0; i < n.length; i++) {
            int nr = i; List<String> op = zawin(pl.licho.ust.GotowePvp.OPISY[i], w - 108);
            int h = Math.max(62, 38 + op.size() * 19);
            boolean tu = Moduly.PVP_KTORY.v == i + 1, nad = nad(x, y, w, h);
            r.prost(x, y, w, h, tu || nad ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.prost(x, y, 4, h, Styl.akcent);
            var rz = pl.licho.ust.GotowePvp.RZECZY[i];
            for (int k = rz.length - 1; k >= 0; k--) Hud.przedmiot(r, new net.minecraft.world.item.ItemStack(rz[k]), x + (rz.length == 1 ? 32 : 18 + k * 30), y + h / 2 - 16);
            r.duzy(n[i], x + 96, y + 13, tu ? Styl.akcent : Styl.BIEL);
            for (int k = 0; k < op.size(); k++) r.maly(op.get(k), x + 96, y + 37 + k * 19, Styl.SZARY);
            strefa(x, y, w, h, (b, a, e) -> { pl.licho.ust.GotowePvp.zestaw(nr); Dzwieki.klik(); });
            y += h + 6;
        }
        if (pl.licho.ust.GotowePvp.mozeCofnac()) y = przyciski(new String[]{"Wróć do moich ustawień"}, -1, x, y + 6, w, i -> pl.licho.ust.GotowePvp.cofnij());
        return y + 6;
    }

    /** Gotowe wyglądy postaci: peleryna z zestawu, jego kolory i opis. */
    private int wyglady(int x, int y, int w) {
        String[] n = pl.licho.ust.GotoweWyglady.NAZWY; int o = 128;
        for (int i = 0; i < n.length; i++) {
            int nr = i, h = 96; int[] b = pl.licho.ust.GotoweWyglady.BARWY[i];
            boolean tu = pl.licho.ust.GotoweWyglady.teraz() == i, nad = nad(x, y, w, h);
            r.prost(x, y, w, h, tu || nad ? Styl.CZERN3 : Styl.CZERN2);
            r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ZDJ_WYGLADOW, x, y, i % 3 * 400, i / 3 * 300, o, h, 400, 300, 1200, 600);
            r.prost(x + o, y, 5, h / 2, 0xFF000000 | b[0]); r.prost(x + o, y + h / 2, 5, h / 2, 0xFF000000 | b[1]);
            if (tu) r.ramka(x, y, w, h, 2, Styl.akcent);
            r.duzy(n[i], x + o + 18, y + 12, tu ? Styl.akcent : Styl.BIEL);
            List<String> op = zawin(pl.licho.ust.GotoweWyglady.OPISY[i], w - o - 30);
            for (int k = 0; k < op.size(); k++) r.maly(op.get(k), x + o + 18, y + 35 + k * 17, Styl.SZARY);
            strefa(x, y, w, h, (q, a, e) -> { pl.licho.ust.GotoweWyglady.zestaw(nr); Dzwieki.klik(); });
            y += h + 6;
        }
        if (pl.licho.ust.GotoweWyglady.mozeCofnac()) y = przyciski(new String[]{"Wróć do moich ustawień"}, -1, x, y + 6, w, i -> pl.licho.ust.GotoweWyglady.cofnij());
        return y + 6;
    }

    private int celownikiBroni(Modul m, int x, int y, int w) {
        int odst = 6, kol = 4, b = (w - odst * (kol - 1)) / kol, h = 58;
        for (int i = 0; i < Moduly.CB.length; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (h + odst), nr = i, v = Moduly.CB[i].v;
            r.prost(bx, by, b, h, i == cbKtory || nad(bx, by, b, h) ? Styl.CZERN3 : Styl.CZERN2);
            if (i == cbKtory) r.ramka(bx, by, b, h, 2, Styl.akcent);
            Hud.przedmiot(r, new net.minecraft.world.item.ItemStack(CB_RZECZ[i]), bx + 8, by + 13);
            r.g.pose().pushMatrix(); r.g.pose().translate(bx + b - 26, by + h / 2);
            Celownik.miniatura(r, v == 0 ? Moduly.CEL_STYL.v : v - 1, v == 0 ? Styl.SZARY : Styl.BIEL);
            r.g.pose().popMatrix();
            strefa(bx, by, b, h, (q, a, e) -> { cbKtory = nr; Dzwieki.klik(); });
        }
        return wyborCelownika(m, Moduly.CB[cbKtory], 1, x, y + 2 * (h + odst) + 8, w) + 4;
    }

    private int podgladCelownika(int x, int y, int w) {
        r.pion(x, y, w, 120, 0xFF7FA6C9, 0xFFBFD4DC);
        r.prost(x, y + 74, w, 46, 0xFF4D7040); r.prost(x, y + 74, w, 4, 0xFF5B8048);
        for (int i = 0; i < 2; i++) {
            r.g.pose().pushMatrix();
            r.g.pose().translate(x + w * (i == 0 ? .3f : .7f), y + (i == 0 ? 44 : 60));
            if (i == 1) { r.prost(-16, -44, 32, 32, 0xFFB09873); r.prost(-10, -34, 6, 4, 0xFF3A2A1C); r.prost(4, -34, 6, 4, 0xFF3A2A1C); r.prost(-16, -12, 32, 72, 0xFFB59A55); }
            Celownik.rysuj(r, i == 0 || !Moduly.CEL_ISTOTA_WL.v ? Moduly.CEL_KOL.kolor() : Moduly.CEL_KOL_ISTOTA.kolor());
            r.g.pose().popMatrix();
        }
        return y + 134;
    }

    private static final java.util.Set<Opcja> OBRAZKOWE = new java.util.HashSet<>(java.util.List.of(Moduly.KOL));
    static { OBRAZKOWE.addAll(java.util.List.of(Moduly.START_TAPETA, Moduly.TARCZA_WZOR, Moduly.KRYSZTAL_WZOR, Moduly.KOTWICA_WZOR, Moduly.CEL_STYL, Moduly.CEL_LUSTRO)); OBRAZKOWE.addAll(java.util.List.of(Moduly.CEL_WLASNY)); OBRAZKOWE.addAll(java.util.List.of(Moduly.CB)); }
    static { OBRAZKOWE.add(Moduly.BRON_RODZAJ); OBRAZKOWE.add(Moduly.PVP_KTORY); OBRAZKOWE.addAll(java.util.List.of(Moduly.KOL_WLASNE)); OBRAZKOWE.addAll(java.util.List.of(Moduly.KOL_WZOR)); }
    private static boolean strojowa(Opcja o) { if (OBRAZKOWE.contains(o)) return true; for (var q : pl.licho.hud.Paski.WSZYSTKIE) if (q.styl == o) return true; for (Ubior u : Ubior.WSZYSTKIE) if (u.ktory == o) return true; return false; }
    private final float[] najStroju = new float[24];
    /** Kratki ze strojem. Najechana rzecz od razu ląduje na postaci. */
    private int wyborStroju(Ubior u, int x, int y, int w) {
        int kol = 5, odst = 6, b = (w - odst * (kol - 1)) / kol, ile = u.id.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (b + odst), b, b)) pod = i;
        u.przymierz = pod;
        r.duzy(u.ktory.nazwy[pod >= 0 ? pod : u.ktory.v], x, y + 4, Styl.BIEL);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i;
            boolean tu = i == u.ktory.v && u.m.wl;
            float cel = i == pod ? 1 : 0;
            najStroju[i] = !Moduly.MENU_ANIM.v ? cel : najStroju[i] + (cel - najStroju[i]) * Math.min(1, 14f / Math.max(14, minecraft.getFps()));
            r.prost(bx, by, b, b, tu ? Styl.CZERN3 : Styl.miks(Styl.CZERN2, Styl.CZERN3, najStroju[i]));
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            int s = u == Moduly.AURA ? b - 6 : b - 14 + Math.round(najStroju[i] * 12), ik = u.ikony[i];
            r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, Stroj.IKONY, bx + (b - s) / 2, by + (b - s) / 2, ik % 8 * 128, ik / 8 * 128, s, s, 128, 128, 1024, 1024);
            strefa(bx, by, b, b, (q, a, e) -> { u.ktory.v = nr; if (!u.m.wl) u.m.ustaw(true); zmiana(u.m); Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (b + odst) + 8;
    }

    private float obrotPostaci, obrotCel = 25, ostObrot;
    private Modul obrotDla;
    /** Twoja postać obok ustawień. Przeciągnij, żeby ją obrócić. */
    private void przymierzalnia(GuiGraphics g, int x0, int x1, int H, float jedn) {
        if (x1 - x0 < 220) return;
        // Skrzydła i peleryna pokazują się od tyłu, czapki od przodu.
        if (obrotDla != wybrany) { obrotDla = wybrany; obrotCel = wybrany == Moduly.SKRZYDLA.m || wybrany == Moduly.PELERYNA ? 205 : 25; }
        obrotPostaci = plyn(obrotPostaci, obrotCel);
        int sr = (x0 + x1) / 2, dol = Math.round(H * .80f), wys = Math.min(Math.round(H * .42f), Math.round((x1 - x0) * .46f));
        float ox = Mth.clamp((mx - sr) / 500f, -1, 1), oy = Mth.clamp((my - (dol - wys * .85f)) / 500f, -.7f, .7f);
        boolean tyl = Math.abs(Mth.wrapDegrees(obrotPostaci)) > 90;
        Postac.rysuj(g, sr * jedn, dol * jedn, wys * jedn, obrotPostaci + Mth.sin(pl.licho.Zegar.ms() % 1000000 / 1900f) * 6, -5, (tyl ? -.5f : .6f) * ox, oy * .5f, Moduly.BRON.wl);
        r.srodek("Przeciągnij, żeby obrócić", Styl.MALA, sr, dol + 40, 0xC0F4EFDC);
        strefy.add(0, new Strefa(x0, 0, x1 - x0, H, (b, a, e) -> { ostObrot = a; ciag = (cx, cy) -> { obrotCel += (cx - ostObrot) * .6f; obrotPostaci = obrotCel; ostObrot = cx; }; }));
    }

    private final float[] najNieba = new float[Moduly.NIEBO_KTORE.nazwy.length];
    /** Małe widoki nieb. Najechany przybliża się, a kliknięty od razu widać w grze. */
    private int wyborNieba(int x, int y, int w) {
        Opcja.Wybor c = Moduly.NIEBO_KTORE;
        int odst = 8, b = (w - 2 * odst) / 3, h = b * 9 / 16, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % 3 * (b + odst), y + 30 + i / 3 * (h + odst), b, h)) pod = i;
        r.duzy(c.nazwy[pod >= 0 ? pod : c.v], x, y + 4, Styl.BIEL);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % 3 * (b + odst), by = y + i / 3 * (h + odst), nr = i;
            float cel = i == pod ? 1 : 0;
            najNieba[i] = !Moduly.MENU_ANIM.v ? cel : najNieba[i] + (cel - najNieba[i]) * Math.min(1, 12f / Math.max(12, minecraft.getFps()));
            if (i == 0) {
                r.pion(bx, by, b, h, 0xFF78A7FF, 0xFFC0D8FF);
                int p = h / 6;
                r.prost(bx + b - 3 * p, by + p, 2 * p, 2 * p, 0xFFFFF4B0);
                r.prost(bx + p, by + 2 * p, 4 * p, p, 0xFFFFFFFF); r.prost(bx + 2 * p, by + 3 * p, 5 * p, p, 0xFFFFFFFF);
            } else {
                int n = i - 1, cw = 256 - Math.round(68 * najNieba[i]), ch = cw * 9 / 16;
                r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.licho.efekt.Niebo.MINIATURY, bx, by, n % 4 * 256 + (256 - cw) / 2f, n / 4 * 144 + (144 - ch) / 2f, b, h, cw, ch, 1024, 864);
            }
            if (i == c.v) r.ramka(bx, by, b, h, 3, Styl.akcent); else if (i == pod) r.ramka(bx, by, b, h, 2, Styl.BIEL);
            strefa(bx, by, b, h, (q, a, e) -> { c.v = nr; if (nr > 0 && !Moduly.NIEBO.wl) Moduly.NIEBO.ustaw(true); zmiana(Moduly.NIEBO); Dzwieki.klik(); });
        }
        y += (ile + 2) / 3 * (h + odst) + 4;
        if (pl.licho.efekt.Shadery.wl() && c.v > 0) for (String l : zawin("Masz włączone shadery: niebo jest nasze, ale światło i odbicia w wodzie liczy paczka shaderów.", w)) { r.maly(l, x, y, Styl.SZARY); y += 19; }
        return y + 6;
    }

    /** Peleryny na kafelkach, od razu w ruchu. Ostatni kafelek otwiera okno wyboru pliku. */
    private int wyborPeleryny(int x, int y, int w) {
        Opcja.Wybor c = Moduly.PEL_WZOR;
        int kol = 5, odst = 8, b = (w - odst * (kol - 1)) / kol, h = b * 16 / 10, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (h + odst), b, h)) pod = i;
        r.duzy(c.nazwy[pod >= 0 ? pod : c.v], x, y + 4, Styl.BIEL);
        y += 30;
        if (Moduly.PELERYNA.wl) pl.licho.stroj.Peleryna.klatka();
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (h + odst), nr = i;
            if (i == c.v && Moduly.PELERYNA.wl && (i < ile - 1 || !Moduly.PEL_PLIK.v.isEmpty()) && pl.licho.stroj.Peleryna.teraz() != pl.licho.Gra.PELERYNA) r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.licho.stroj.Peleryna.ZYWA, bx, by, 1, 1, b, h, 10, 16, 64, 32);
            else if (i < ile - 1) r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.licho.stroj.Peleryna.KAFELKI, bx, by, i % 5 * 200, i / 5 * 320, b, h, 200, 320, 1000, 640);
            else { r.prost(bx, by, b, h, Styl.CZERN3); int s = b / 5; r.prost(bx + b / 2 - s / 6, by + h / 2 - s, s / 3, 2 * s, Styl.akcent); r.prost(bx + b / 2 - s, by + h / 2 - s / 6, 2 * s, s / 3, Styl.akcent); }
            if (i == c.v) r.ramka(bx, by, b, h, 3, Styl.akcent); else if (i == pod) r.ramka(bx, by, b, h, 2, Styl.BIEL);
            strefa(bx, by, b, h, (q, a, e) -> {
                Dzwieki.klik();
                if (nr < c.nazwy.length - 1) { c.v = nr; if (!Moduly.PELERYNA.wl) Moduly.PELERYNA.ustaw(true); zmiana(Moduly.PELERYNA); }
                else Tapety.wybierzPlik("Wybierz obrazek na peleryne", pl.licho.stroj.Peleryna::dodaj, k -> { klopotPel = k == null ? "" : k; if (k == null) { if (!Moduly.PELERYNA.wl) Moduly.PELERYNA.ustaw(true); zmiana(Moduly.PELERYNA); } });
            });
        }
        y += (ile + kol - 1) / kol * (h + odst) + 4;
        if (!klopotPel.isEmpty()) { r.maly(klopotPel, x, y, 0xFFFF8A70); y += 20; }
        for (String l : zawin("Pasuje każdy PNG lub JPG, także gotowy plik peleryny z internetu.", w)) { r.maly(l, x, y, Styl.SZARY); y += 19; }
        return y + 6;
    }
    private String klopotPel = "";

    private List<String> wlasneTapety = List.of();
    private long wlasneOd;
    private String klopot = "";
    /** Tapety z klienta, las i obrazki gracza. Kliknięta od razu pojawia się za menu. */
    private int wyborTapety(int x, int y, int w) {
        if (pl.licho.Zegar.ms() - wlasneOd > 2000) { wlasneTapety = Tapety.wlasne(); wlasneOd = pl.licho.Zegar.ms(); }
        int odst = 8, b = (w - odst) / 2, h = b * 9 / 16, n = Tapety.WZORY.size(), ile = n + 1 + wlasneTapety.size() + 1;
        String napis = "";
        for (int i = 0; i < ile; i++) {
            int bx = x + i % 2 * (b + odst), by = y + 30 + i / 2 * (h + odst);
            boolean dodaj = i == ile - 1, moja = !dodaj && i > n, nad = nad(bx, by, b, h);
            String id = dodaj ? "" : i < n ? Tapety.WZORY.get(i).id : i == n ? Tapety.LAS : Tapety.WLASNA + wlasneTapety.get(i - n - 1), nazwa = dodaj ? "Dodaj własny obrazek" : i < n ? Tapety.WZORY.get(i).nazwa : i == n ? "Nocny las" : wlasneTapety.get(i - n - 1);
            boolean tu = !dodaj && (Moduly.START_TAPETA.v.equals(id) || i == n && Tapety.las());
            if (nad || tu && napis.isEmpty()) napis = nazwa;
            r.prost(bx, by, b, h, nad ? Styl.CZERN3 : Styl.CZERN2);
            if (dodaj) {
                int c = nad ? Styl.akcent : Styl.SZARY, sx = bx + b / 2, sy = by + h / 2 - 12;
                r.prost(sx - 14, sy - 2, 28, 4, c); r.prost(sx - 2, sy - 14, 4, 28, c);
                r.srodek("Dodaj własny obrazek", Styl.MALA, sx, by + h - 28, nad ? Styl.BIEL : Styl.SZARY);
            } else {
                net.minecraft.resources.Identifier m = i < n ? Tapety.WZORY.get(i).miniatura() : i == n ? Tapety.LAS_MINI : Tapety.miniatura(wlasneTapety.get(i - n - 1));
                if (m != null) { int cw = nad ? 228 : 256, ch = cw * 9 / 16; r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, m, bx, by, (256 - cw) / 2f, (144 - ch) / 2f, b, h, cw, ch, 256, 144); }
                if (tu) r.ramka(bx, by, b, h, 3, Styl.akcent); else if (nad) r.ramka(bx, by, b, h, 2, Styl.BIEL);
            }
            String plik = moja ? wlasneTapety.get(i - n - 1) : null;
            strefa(bx, by, b, h, (q, a, e) -> {
                Dzwieki.klik(); klopot = "";
                if (dodaj) Tapety.wybierzPlik(k -> { klopot = k == null ? "" : k; wlasneOd = 0; zmiana(Moduly.START); });
                else if (q == 1 && plik != null) { Tapety.usun(plik); wlasneOd = 0; zmiana(Moduly.START); }
                else { Moduly.START_TAPETA.v = id; if (!Moduly.START.wl) Moduly.START.ustaw(true); zmiana(Moduly.START); }
            });
        }
        r.wytnij(x, y, w, 26); r.duzy(napis, x, y + 4, Styl.BIEL); r.koniecWycinania();
        y += 30 + (ile + 1) / 2 * (h + odst) + 4;
        if (!klopot.isEmpty()) for (String l : zawin(klopot, w)) { r.maly(l, x, y, Styl.akcent); y += 19; }
        for (String l : zawin(wlasneTapety.isEmpty() ? "Obrazek możesz też przeciągnąć myszką na okno gry." : "Obrazek możesz też przeciągnąć na okno gry. Prawy przycisk usuwa własny z listy.", w)) { r.maly(l, x, y, Styl.SZARY); y += 19; }
        return y + 8;
    }
    @Override public void onFilesDrop(List<java.nio.file.Path> p) {
        if (p.isEmpty()) return;
        String k = Tapety.dodaj(p.getFirst());
        klopot = k == null ? "" : k; wlasneOd = 0; pokaz(Moduly.START); zmiana(Moduly.START);
    }

    /** Wygląd paska: znaki i świecące paski, które ruszają się już na kafelku. */
    private int wyborPaska(pl.licho.hud.Paski.Rodzaj q, int x, int y, int w) {
        int kol = 4, odst = 6, b = (w - odst * (kol - 1)) / kol, h = 60, ile = q.styl.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (h + odst), b, h)) pod = i;
        r.duzy(q.styl.nazwy[pod >= 0 ? pod : q.styl.v], x, y + 4, Styl.BIEL);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (h + odst), nr = i;
            boolean tu = i == q.styl.v && q.m.wl;
            r.prost(bx, by, b, h, tu || i == pod ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.ramka(bx, by, b, h, 2, Styl.akcent);
            pl.licho.hud.Paski.wzor(r, q, i, bx, by, b, h);
            strefa(bx, by, b, h, (c, a, e) -> { q.styl.v = nr; if (!q.m.wl) q.m.ustaw(true); zmiana(q.m); Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (h + odst) + 8;
    }

    /** Każda czcionka podpisana swoimi literami. Przy tej dla całej gry pierwszy kafelek zostawia zwykłą. */
    private int wyborCzcionki(Opcja.Nazwa o, int x, int y, int w) {
        var l = pl.licho.Pismo.KROJE;
        int zwykla = o == Moduly.CZC_GRY ? 1 : 0, odst = 6, b = (w - odst) / 2, h = 40, ile = l.size() + zwykla;
        r.maly(o.nazwa, x, y + 4, Styl.SZARY);
        y += 24;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % 2 * (b + odst), by = y + i / 2 * (h + odst);
            var k = i < zwykla ? null : l.get(i - zwykla);
            String n = k == null ? "" : k.nazwa();
            boolean tu = o.v.equals(n), nad = nad(bx, by, b, h);
            r.prost(bx, by, b, h, tu ? Styl.akcent : nad ? Styl.CZERN3 : Styl.CZERN2);
            int kol = tu ? Styl.naTle(Styl.akcent) : nad ? Styl.BIEL : Styl.SZARY;
            net.minecraft.network.chat.Component c = net.minecraft.network.chat.Component.literal(pl.licho.Jezyk.t(k == null ? "Zwykła z gry" : n));
            r.wytnij(bx, by, b - 6, h);
            if (k == null) { r.g.pose().pushMatrix(); r.g.pose().translate(bx + 12, by + 12); r.g.pose().scale(2, 2); r.g.drawString(minecraft.font, c.copy().withStyle(pl.licho.Pismo.wzor(null, 0)), 0, 0, kol, false); r.g.pose().popMatrix(); }
            else r.g.drawString(minecraft.font, c.copy().withStyle(pl.licho.Pismo.wzor(k, r.skala)), bx + 12, by + 13 + 8, kol, false);
            r.koniecWycinania();
            strefa(bx, by, b, h, (q, a, e) -> { if (!o.v.equals(n)) { o.v = n; zmiana(Moduly.CZCIONKI); } Dzwieki.klik(); });
        }
        return y + (ile + 1) / 2 * (h + odst) + 10;
    }

    // ------------------------------------------------------------------ kolory zwykłych przedmiotów
    private static int kolRodzaj;
    /** Rzeczy do pokolorowania, każda od razu w swoim kolorze. */
    private int wyborRodzaju(int x, int y, int w) {
        int kol = 6, odst = 6, b = (w - odst * (kol - 1)) / kol, ile = Moduly.KOL.length;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i, s = nad(bx, by, b, b) ? 40 : 32;
            r.prost(bx, by, b, b, i == kolRodzaj ? Styl.CZERN3 : Styl.CZERN2);
            if (i == kolRodzaj) r.ramka(bx, by, b, b, 2, Styl.akcent);
            Kolorki.rysujWzor(r.g, i, Moduly.KOL_WZOR[i].v, bx + (b - s) / 2, by + (b - s) / 2, s);
            strefa(bx, by, b, b, (q, a, e) -> { kolRodzaj = nr; Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (b + odst) + 14;
    }
    /** Nowe wyglądy tej rzeczy. Ruszają się już tutaj. */
    private interface Zdjecie { void rysuj(int nr, int x, int y, int b); }
    private int wyborZdjecia(pl.licho.ust.Modul m, Opcja.Wybor c, int kol, int x, int y, int w, Zdjecie z) {
        int odst = 6, b = (w - odst * (kol - 1)) / kol, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (b + odst), b, b)) pod = i;
        r.duzy("Wygląd", x, y + 4, Styl.BIEL); r.prawy(c.nazwy[pod >= 0 ? pod : c.v], Styl.MALA, x + w, y + 8, Styl.SZARY);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i, s = b - (i == pod ? 8 : 16);
            boolean tu = i == c.v && m.wl;
            r.prost(bx, by, b, b, tu || i == pod ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            z.rysuj(i, bx + (b - s) / 2, by + (b - s) / 2, s);
            strefa(bx, by, b, b, (q, a, e) -> { c.v = nr; if (!m.wl) m.ustaw(true); zmiana(m); Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (b + odst) + 8;
    }
    private int wyborWzoru(int rodzaj, int x, int y, int w) {
        Opcja.Wybor c = Moduly.KOL_WZOR[rodzaj];
        int kol = 6, odst = 6, b = (w - odst * (kol - 1)) / kol, ile = c.nazwy.length, pod = -1;
        if (ile < 2) return y;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (b + odst), b, b)) pod = i;
        r.duzy("Wygląd", x, y + 4, Styl.BIEL); r.prawy(c.nazwy[pod >= 0 ? pod : c.v], Styl.MALA, x + w, y + 8, Styl.SZARY);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i, s = i == pod ? 48 : 40;
            boolean tu = i == c.v && Moduly.KOLORKI.wl;
            r.prost(bx, by, b, b, tu || i == pod ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            Kolorki.rysujWzor(r.g, rodzaj, i, bx + (b - s) / 2, by + (b - s) / 2, s);
            strefa(bx, by, b, b, (q, a, e) -> { c.v = nr; if (!Moduly.KOLORKI.wl) Moduly.KOLORKI.ustaw(true); zmiana(Moduly.KOLORKI); Dzwieki.klik(); });
        }
        return y + (ile + kol - 1) / kol * (b + odst) + 8;
    }
    /** Ten sam przedmiot w każdym kolorze. */
    private int wyborBarwy(int rodzaj, int x, int y, int w) {
        Opcja.Wybor c = Moduly.KOL[rodzaj];
        int kol = 7, odst = 6, b = (w - odst * (kol - 1)) / kol, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % kol * (b + odst), y + 30 + i / kol * (b + odst), b, b)) pod = i;
        r.duzy(c.nazwa, x, y + 4, Styl.BIEL); r.prawy(c.nazwy[pod >= 0 ? pod : c.v], Styl.MALA, x + w, y + 8, Styl.SZARY);
        y += 30;
        for (int i = 0; i < ile; i++) {
            int bx = x + i % kol * (b + odst), by = y + i / kol * (b + odst), nr = i, s = i == pod ? 40 : 32;
            boolean tu = i == c.v && Moduly.KOLORKI.wl;
            r.prost(bx, by, b, b, tu || i == pod ? Styl.CZERN3 : Styl.CZERN2);
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            Kolorki.rysuj(r.g, rodzaj, i, bx + (b - s) / 2, by + (b - s) / 2, s);
            strefa(bx, by, b, b, (q, a, e) -> { c.v = nr; if (!Moduly.KOLORKI.wl) Moduly.KOLORKI.ustaw(true); zmiana(Moduly.KOLORKI); Dzwieki.klik(); });
        }
        y += (ile + kol - 1) / kol * (b + odst) + 8;
        if (Moduly.POSW.wl) y = opcja(Moduly.POSW, Moduly.POSW_MINI, x, y, w);
        if (c.v == Kolorki.WLASNY) y = opcja(Moduly.KOLORKI, Moduly.KOL_WLASNE[rodzaj], x, y, w);
        if (wybrany == Moduly.KOLORKI) {
            boolean n = nad(x, y, w, 40);
            r.prost(x, y, w, 40, n ? Styl.CZERN3 : Styl.CZERN2); r.srodek("Ten kolor na wszystko", Styl.MALA, x + w / 2, y + 14, n ? Styl.akcent : Styl.BIEL);
            strefa(x, y, w, 40, (q, a, e) -> { for (int i = 0; i < Moduly.KOL.length; i++) { Moduly.KOL[i].v = c.v; Moduly.KOL_WLASNE[i].argb = Moduly.KOL_WLASNE[rodzaj].argb; Moduly.KOL_WLASNE[i].tryb = Moduly.KOL_WLASNE[rodzaj].tryb; } zmiana(Moduly.KOLORKI); Dzwieki.klik(); });
            y += 54;
        }
        return y;
    }

    private static final int KOL_BRONI = 5;
    /** Kratki z bronią. Najechana rośnie, a po jej linii biegnie światło. */
    private int wyborBroni(int x, int y, int w) {
        Opcja.Wybor c = Moduly.BRON_KTORA;
        int odst = 6, b = (w - odst * (KOL_BRONI - 1)) / KOL_BRONI, ile = c.nazwy.length, pod = -1;
        for (int i = 0; i < ile; i++) if (nad(x + i % KOL_BRONI * (b + odst), y + 30 + i / KOL_BRONI * (b + odst), b, b)) pod = i;
        int co = pod >= 0 && pod < ile - 1 ? pod : -1;
        if (co != przymiarka) { przymiarka = co; przymiarkaOd = pl.licho.Zegar.nano(); }
        r.duzy(c.nazwy[pod >= 0 ? pod : c.v], x, y + 4, Styl.BIEL);
        y += 30;
        net.minecraft.world.item.ItemStack miecz = Zbrojownia.naPokaz();
        for (int i = 0; i < ile; i++) {
            int bx = x + i % KOL_BRONI * (b + odst), by = y + i / KOL_BRONI * (b + odst), nr = i;
            boolean tu = i == c.v;
            float cel = i == pod ? 1 : 0;
            najazd[i] = !Moduly.MENU_ANIM.v ? cel : najazd[i] + (cel - najazd[i]) * Math.min(1, 14f / Math.max(14, minecraft.getFps()));
            r.prost(bx, by, b, b, tu ? Styl.CZERN3 : Styl.miks(Styl.CZERN2, Styl.CZERN3, najazd[i]));
            if (tu) r.ramka(bx, by, b, b, 2, Styl.akcent);
            if (i == ile - 1) {
                r.srodek("?", Styl.DUZA, bx + b / 2, by + b / 2 - 8, tu || i == pod ? Styl.akcent : Styl.SZARY);
            } else {
                int s = b - 12 + Math.round(najazd[i] * 12);
                Zbrojownia.ikona(r.g, i, miecz, bx + (b - s) / 2, by + (b - s) / 2, s, i == pod ? .5f + .5f * Mth.sin((pl.licho.Zegar.nano() / 1_000_000L % 100_000L) / 110f) : .1f);
            }
            strefa(bx, by, b, b, (q, a, e) -> { if (c.v != nr) { c.v = nr; Zbrojownia.wybrano(); zmiana(Moduly.BRON); } if (nr < ile - 1) Zbrojownia.pokaz(); Dzwieki.klik(); });
        }
        return y + (ile + KOL_BRONI - 1) / KOL_BRONI * (b + odst) + 8;
    }
    private final float[] najazd = new float[Moduly.BRON_KTORA.nazwy.length];
    private int pokazBron(int x, int y, int w) {
        boolean nad = nad(x, y, w, 40);
        r.prost(x, y, w, 40, nad ? Styl.akcent : Styl.CZERN2);
        r.srodek("Zakręć bronią", Styl.DUZA, x + w / 2, y + 12, nad ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefa(x, y, w, 40, (b, a, e) -> { Zbrojownia.pokaz(); Dzwieki.klik(); });
        return y + 52;
    }

    private int opcja(Modul m, Opcja o, int x, int y, int w) {
        if (!(o instanceof Opcja.Schowek)) stan.computeIfAbsent(o, Opcja::zapisz);
        switch (o) {
            case Opcja.Liczba l -> {
                boolean pisze = edytowana == l; String ile = pisze ? liczba + (pl.licho.Zegar.ms() / 450 % 2 == 0 ? "_" : " ") + l.jedn : l.tekst();
                int lw = Math.max(r.szer(ile, Styl.DUZA), 30); boolean nadL = nad(x + w - lw - 8, y - 2, lw + 14, 28);
                opis(l.nazwa, x, y + 8, w - lw - 12, Styl.BIEL);
                if (pisze || nadL) r.prost(x + w - lw - 8, y - 2, lw + 14, 28, pisze ? Styl.CZERN : Styl.CZERN2);
                r.prawy(ile, Styl.DUZA, x + w, y + 8, pisze || nadL ? Styl.BIEL : Styl.akcent);
                strefa(x + w - lw - 8, y - 2, lw + 14, 28, (b, a, e) -> { if (b == 1) { l.domyslna(); zmiana(m); } else edytuj(m, l); });
                float u = (float) ((l.v - l.min) / (l.max - l.min));
                int p = Math.round(u * (w - 12));
                boolean nad = nad(x - 6, y + 26, w + 12, 36);
                r.prost(x, y + 40, w, 6, Styl.CZERN3); r.prost(x, y + 40, p, 6, Styl.akcent);
                r.prost(x + p - 3, y + 31, 18, 24, Styl.CZERN); r.prost(x + p, y + 31, 12, 24, nad ? Styl.BIEL : Styl.akcent);
                strefa(x - 6, y + 26, w + 12, 36, (b, a, e) -> {
                    if (b == 1) { l.domyslna(); zmiana(m); return; }
                    ciag = (cx, cy) -> { l.ustaw(l.min + Mth.clamp((cx - x - 6) / (w - 12), 0, 1) * (l.max - l.min)); zmiana(m); };
                    ciag.ciag(a, e);
                });
                return y + 70;
            }
            case Opcja.Tak t -> {
                boolean nad = nad(x - 8, y, w + 16, 44);
                if (nad) r.prost(x - 8, y, w + 16, 44, Styl.CZERN2);
                opis(t.nazwa, x, y + 15, w - 58, t.v ? Styl.BIEL : Styl.SZARY);
                powieka(x + w - 42, y + 12, 3, t.v, t);
                strefa(x - 8, y, w + 16, 44, (b, a, e) -> { t.v = !t.v; Dzwieki.przelacznik(t.v); zmiana(m); });
                return y + 46;
            }
            case Opcja.Wybor c -> {
                if(c==Moduly.FIN_STYL)return finishPicker(x,y,w);
                opis(c.nazwa, x, y + 10, w, Styl.BIEL);
                return przyciski(c.nazwy, c.v, x, y + 36, w, i -> { c.v = i; zmiana(m); Dzwieki.probka(c); }) + 10;
            }
            case Opcja.Kolor k -> { return kolor(m, k, x, y, w); }
            case Opcja.Klawisz k -> { return klaw(m, k, x, y, w); }
            case Opcja.Akcja a -> {
                boolean nad = nad(x, y + 4, w, 44);
                boolean zastosuj = m == Moduly.TUNE && a.nazwa.equals(Moduly.TUNE_APPLY);
                if (zastosuj) {
                    int kolor = nad ? Styl.miks(Styl.akcent, Styl.BIEL, .18f) : Styl.akcent;
                    r.prost(x + 4, y + 4, w - 8, 44, Styl.miks(kolor, 0xFF3A1E00, .52f));
                    r.prost(x + 4, y + 4, w - 8, 4, Styl.miks(kolor, 0xFFFFFFFF, .55f));
                    r.prost(x, y + 8, w, 36, kolor);
                } else r.prost(x, y + 4, w, 44, nad ? Styl.akcent : Styl.CZERN2);
                r.srodek(a.nazwa, Styl.DUZA, x + w / 2, y + 20, nad || zastosuj ? Styl.naTle(Styl.akcent) : Styl.BIEL);
                strefa(x, y + 4, w, 44, (b, c, e) -> { a.co.run(); Dzwieki.klik(); });
                return y + 58;
            }
            default -> { return y; }
        }
    }

    /** Nazwa ustawienia: duża, a gdy się nie mieści, mała. */
    private void opis(String s, int x, int y, int w, int k) { if (r.szer(s, Styl.DUZA) <= w) r.duzy(s, x, y, k); else r.maly(s, x, y + 3, k); }

    private static final String[] FIN_GROUPS={"Anime","Sceny","Żywioły","Blask"};
    private static final int[] FIRST={27,0,12,20}, LAST={32,10,19,26};
    private int finishGroup=-1;
    private static int groupOf(int i){return i>=27?0:i<12?1:i<20?2:3;}
    private void selectFinish(int i){
        var c=Moduly.FIN_STYL;
        c.v=i;
        if(i!=11)finishGroup=groupOf(i);
        zmiana(Moduly.FINISHER);
        Dzwieki.probka(c);
    }
    private void nextFinish(int direction){
        int n=Moduly.FIN_STYL.nazwy.length;
        int i=Math.floorMod(Moduly.FIN_STYL.v+direction,n);
        if(i==11)i+=direction;
        selectFinish(i);
    }
    private int finishPicker(int x,int y,int w){
        var c=Moduly.FIN_STYL;
        if(finishGroup<0)finishGroup=groupOf(c.v);
        int group=finishGroup;
        r.prost(x,y,w,46,Styl.CZERN2);
        r.srodek(c.nazwy[c.v],r.szer(c.nazwy[c.v],Styl.DUZA)<w-112?Styl.DUZA:Styl.MALA,x+w/2,y+17,Styl.akcent);
        for(int dir=-1;dir<=1;dir+=2){
            int d=dir,bx=x+(dir<0?0:w-48);
            r.prost(bx,y,48,46,nad(bx,y,48,46)?Styl.CZERN3:Styl.CZERN);
            r.srodek(dir<0?"<":">",Styl.DUZA,bx+24,y+17,Styl.BIEL);
            strefa(bx,y,48,46,(b,a,e)->nextFinish(d));
        }
        y+=58;
        int cell=(w-18)/4;
        for(int j=0;j<4;j++){
            int bx=x+j*(cell+6),g=j;
            r.prost(bx,y,cell,40,nad(bx,y,cell,40)?Styl.CZERN3:Styl.CZERN2);
            if(g==group)r.prost(bx,y+37,cell,3,Styl.akcent);
            r.srodek(FIN_GROUPS[g],Styl.MALA,bx+cell/2,y+15,g==group?Styl.akcent:Styl.BIEL);
            strefa(bx,y,cell,40,(b,a,e)->{finishGroup=g;Dzwieki.klik();});
        }
        y+=50;
        int cw=(w-8)/2;
        for(int i=FIRST[group];i<=LAST[group];i++){
            int nr=i,slot=i-FIRST[group],bx=x+slot%2*(cw+8),by=y+slot/2*46;
            boolean selected=i==c.v;
            int color=selected?Styl.akcent:nad(bx,by,cw,40)?Styl.CZERN3:Styl.CZERN2;
            kafelek(bx,by,cw,40,color);
            String name=c.nazwy[i];
            int size=r.szer(name,Styl.DUZA)>cw-20?Styl.MALA:Styl.DUZA;
            r.srodek(name,size,bx+cw/2,by+(size==Styl.DUZA?14:16),selected?Styl.naTle(color):Styl.BIEL);
            strefa(bx,by,cw,40,(b,a,e)->selectFinish(nr));
        }
        y+=((LAST[group]-FIRST[group]+2)/2)*46;
        r.prost(x,y,w,38,c.v==11?Styl.akcent:nad(x,y,w,38)?Styl.CZERN3:Styl.CZERN2);
        r.srodek(c.nazwy[11],Styl.MALA,x+w/2,y+14,c.v==11?Styl.naTle(Styl.akcent):Styl.SZARY);
        strefa(x,y,w,38,(b,a,e)->selectFinish(11));
        return y+56;
    }

    private int przyciski(String[] n, int ktory, int x, int y, int w, java.util.function.IntConsumer co) {
        int bx = x, by = y;
        for (int i = 0; i < n.length; i++) {
            int sz = r.szer(n[i], Styl.DUZA) + 24, nr = i;
            if (bx + sz > x + w && bx > x) { bx = x; by += 46; }
            boolean tu = i == ktory, nad = nad(bx, by, sz, 40);
            r.prost(bx, by, sz, 40, tu ? Styl.akcent : nad ? Styl.CZERN3 : Styl.CZERN2);
            r.duzy(n[i], bx + 12, by + 14, tu ? Styl.naTle(Styl.akcent) : nad ? Styl.BIEL : Styl.SZARY);
            strefa(bx, by, sz, 40, (b, a, e) -> { co.accept(nr); Dzwieki.klik(); });
            bx += sz + 6;
        }
        return by + 46;
    }

    private static final String[] TRYBY = {"Klienta", "Własny", "Tęcza"};
    private int kolor(Modul m, Opcja.Kolor k, int x, int y, int w) {
        boolean nad = nad(x - 8, y, w + 16, 44);
        if (nad || otwarty == k) r.prost(x - 8, y, w + 16, 44, Styl.CZERN2);
        opis(k.nazwa, x, y + 15, w - 76, Styl.BIEL);
        szachownica(x + w - 60, y + 9, 60, 26);
        r.prost(x + w - 60, y + 9, 60, 26, k.kolor());
        strefa(x - 8, y, w + 16, 44, (b, a, e) -> { if (b == 1) { k.domyslna(); zmiana(m); } otwarty = otwarty == k && b == 0 ? null : k; zKoloru(k); Dzwieki.klik(); });
        y += 48;
        if (otwarty != k) return y;
        boolean glowny = k == Moduly.AKCENT;
        if (glowny) y = przyciski(new String[]{"Własny", "Tęcza"}, k.tryb == Opcja.Kolor.TECZA ? 1 : 0, x, y, w, i -> { k.tryb = i + 1; zmiana(m); });
        else y = przyciski(TRYBY, k.tryb, x, y, w, i -> { if (i == 1 && k.tryb == 0) { k.argb = k.kolor(); zKoloru(k); } k.tryb = i; zmiana(m); });
        if (k.tryb == Opcja.Kolor.WLASNY) {
            int hh = 130, kol = 52;
            for (int i = 0; i < kol; i++) {
                int a = x + w * i / kol, b = x + w * (i + 1) / kol;
                r.pion(a, y, b - a, hh, 0xFF000000 | Mth.hsvToRgb(hue, (i + .5f) / kol, 1), 0xFF000000);
            }
            int kx = x + Math.round(sat * (w - 1)), ky = y + Math.round((1 - val) * (hh - 1));
            r.ramka(kx - 7, ky - 7, 14, 14, 2, Styl.CZERN); r.ramka(kx - 5, ky - 5, 10, 10, 2, 0xFFFFFFFF);
            int y1 = y;
            strefa(x, y, w, hh, (b, a, e) -> { ciag = (cx, cy) -> { sat = Mth.clamp((cx - x) / w, 0, 1); val = 1 - Mth.clamp((cy - y1) / hh, 0, 1); doKoloru(k, m); }; ciag.ciag(a, e); });
            y += hh + 10;
            for (int i = 0; i < 48; i++) { int a = x + w * i / 48, b = x + w * (i + 1) / 48; r.prost(a, y, b - a, 18, 0xFF000000 | Mth.hsvToRgb((i + .5f) / 48, 1, 1)); }
            znacznik(x + Math.round(hue * (w - 1)), y, 18);
            strefa(x, y - 3, w, 24, (b, a, e) -> { ciag = (cx, cy) -> { hue = Mth.clamp((cx - x) / w, 0, .999f); doKoloru(k, m); }; ciag.ciag(a, e); });
            y += 28;
        }
        if (!glowny) {
            szachownica(x, y, w, 18);
            int rgb = k.kolor() & 0xFFFFFF;
            for (int i = 0; i < 32; i++) { int a = x + w * i / 32, b = x + w * (i + 1) / 32; r.prost(a, y, b - a, 18, Math.round(255 * (i + .5f) / 32) << 24 | rgb); }
            znacznik(x + Math.round((k.argb >>> 24) / 255f * (w - 1)), y, 18);
            strefa(x, y - 3, w, 24, (b, a, e) -> { ciag = (cx, cy) -> { k.argb = Math.round(255 * Mth.clamp((cx - x) / w, 0, 1)) << 24 | k.argb & 0xFFFFFF; zmiana(m); }; ciag.ciag(a, e); });
            y += 28;
        }
        r.maly(String.format("#%06X", k.kolor() & 0xFFFFFF), x, y + 2, Styl.SZARY);
        if (!glowny) r.prawy("Krycie " + Math.round((k.argb >>> 24) / 2.55f) + "%", Styl.MALA, x + w, y + 2, Styl.SZARY);
        return y + 26;
    }
    private void znacznik(int x, int y, int h) { r.prost(x - 4, y - 4, 8, h + 8, Styl.CZERN); r.prost(x - 2, y - 2, 4, h + 4, 0xFFFFFFFF); }
    private void szachownica(int x, int y, int w, int h) { r.prost(x, y, w, h, 0xFF8A8A8A); for (int i = 0; i * 6 < w; i++) for (int j = i & 1; j * 6 < h; j += 2) r.prost(x + i * 6, y + j * 6, Math.min(6, w - i * 6), Math.min(6, h - j * 6), 0xFFC4C4C4); }
    private void zKoloru(Opcja.Kolor k) {
        float a = (k.argb >> 16 & 255) / 255f, b = (k.argb >> 8 & 255) / 255f, c = (k.argb & 255) / 255f, mx = Math.max(a, Math.max(b, c)), mn = Math.min(a, Math.min(b, c)), dd = mx - mn;
        val = mx; sat = mx == 0 ? 0 : dd / mx;
        if (dd > 0) { float h = mx == a ? (b - c) / dd : mx == b ? 2 + (c - a) / dd : 4 + (a - b) / dd; hue = (h / 6 + 1) % 1; }
    }
    private void doKoloru(Opcja.Kolor k, Modul m) { k.argb = k.argb & 0xFF000000 | Mth.hsvToRgb(hue, sat, val) & 0xFFFFFF; zmiana(m); }

    private int klaw(Modul m, Opcja.Klawisz k, int x, int y, int w) {
        boolean czeka = czekaNa == k;
        String s = czeka ? "Naciśnij klawisz" : k.v == GLFW.GLFW_KEY_UNKNOWN ? "Brak" : klawisz(k.v);
        int sz = r.szer(s, Styl.DUZA) + 28;
        opis(k.nazwa, x, y + 17, w - sz - 12, Styl.BIEL);
        boolean nad = nad(x + w - sz, y + 4, sz, 40);
        r.prost(x + w - sz, y + 4, sz, 40, czeka ? Styl.akcent : nad ? Styl.CZERN3 : Styl.CZERN2);
        r.duzy(s, x + w - sz + 14, y + 18, czeka ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefa(x + w - sz, y + 4, sz, 40, (b, a, e) -> { if (b == 1) { k.v = k.dom; zmiana(m); } else czekaNa = k; Dzwieki.klik(); });
        return y + 52;
    }
    public static String klawisz(int k) { return InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString(); }

    private void zmiana(Modul m) { zapamietaj(m); m.poZmianie.run(); Moduly.ruszony(m); Konfig.zmieniono(); }

    // ------------------------------------------------------------------ cofanie zmian: Ctrl+Z albo strzałka obok serca
    private record Zmiana(Modul m, Opcja o, com.google.gson.JsonElement bylo, long kiedy) {}
    private final java.util.ArrayDeque<Zmiana> zmiany = new java.util.ArrayDeque<>();
    private final java.util.IdentityHashMap<Opcja, com.google.gson.JsonElement> stan = new java.util.IdentityHashMap<>();
    private void spisz(Modul m) { if (m != null) for (Opcja o : m.opcje) if (!(o instanceof Opcja.Schowek)) stan.put(o, o.zapisz()); }
    /** Przeciąganie suwaka to jedna zmiana, nie sto. */
    private void zapamietaj(Modul m) {
        long t = pl.licho.Zegar.ms();
        for (Opcja o : m.opcje) {
            if (o instanceof Opcja.Schowek) continue;
            var jest = o.zapisz(); var bylo = stan.put(o, jest);
            if (bylo == null || bylo.equals(jest)) continue;
            var z = zmiany.peek();
            if (z != null && z.o == o && t - z.kiedy < 700) { zmiany.pop(); bylo = z.bylo; }
            zmiany.push(new Zmiana(m, o, bylo, t)); while (zmiany.size() > 60) zmiany.removeLast();
        }
    }
    private void cofnijZmiane() {
        var z = zmiany.poll(); if (z == null) return;
        z.o.wczytaj(z.bylo); stan.put(z.o, z.o.zapisz()); otwarty = null; edytowana = null;
        z.m.poZmianie.run(); Konfig.zmieniono(); Dzwieki.klik();
        if (wybrany != z.m) wybierz(z.m);
    }

    // ------------------------------------------------------------------ dokładna wartość suwaka z klawiatury
    private Opcja.Liczba edytowana; private Modul edytowanaW; private String liczba = "";
    private void edytuj(Modul m, Opcja.Liczba l) { edytowana = l; edytowanaW = m; liczba = ""; Dzwieki.klik(); }
    private void przyjmij() {
        try { edytowana.ustaw(Double.parseDouble(liczba.replace(',', '.'))); zmiana(edytowanaW); } catch (NumberFormatException e) { }
        edytowana = null;
    }

    /** Strefa w oknie ustawień, przycięta do widocznej części. */
    private void strefa(int x, int y, int w, int h, Klik k) {
        int a = Math.max(y, ly), b = Math.min(y + h, ly + uh);
        if (b > a) strefy.add(new Strefa(x, a, w, b - a, k));
    }
    private boolean nad(int x, int y, int w, int h) { return ciag == null && ruszany == null && mx >= x && mx < x + w && my >= y && my < y + h; }
    private static float plyn(float v, float cel) { return !Moduly.MENU_ANIM.v || Math.abs(cel - v) < .6f ? cel : v + (cel - v) * Math.min(1, 22f / Math.max(20, net.minecraft.client.Minecraft.getInstance().getFps())); }

    private void suwakBoczny(int x, int y, int h, int cale, float przew, java.util.function.Consumer<Float> co) {
        if (cale <= h + 16) return;
        int dl = Math.max(30, h * h / cale), yy = y + Math.round((h - dl) * przew / (cale - h));
        r.prost(x, yy, 4, dl, Styl.akcent);
        strefy.add(new Strefa(x - 5, y, 14, h, (b, a, e) -> { ciag = (cx, cy) -> co.accept(Mth.clamp((cy - y - dl / 2f) / (h - dl), 0, 1) * (cale - h)); ciag.ciag(a, e); }));
    }

    private List<String> zawin(String s, int w) { return zawin(s, w, Styl.MALA); }
    private List<String> zawin(String s, int w, int kroj) { s = pl.licho.Jezyk.t(s);
        List<String> o = new ArrayList<>();
        StringBuilder l = new StringBuilder();
        for (String a : s.split(" ")) {
            if (!l.isEmpty() && r.szer(l + " " + a, kroj) > w) { o.add(l.toString()); l.setLength(0); }
            if (!l.isEmpty()) l.append(' ');
            l.append(a);
        }
        o.add(l.toString());
        return o;
    }

    // ------------------------------------------------------------------ przesuwanie HUD-u
    private void hudRamki(float s) {
        if (minecraft.player == null || bezHudu()) return;
        Element n = ruszany != null ? ruszany : hudPod(mx, my, s);
        for (Element e : Hud.ELEMENTY) if (e.modul.wl) {
            int x = Math.round(e.px / s) - 6, y = Math.round(e.py / s) - 6, w = Math.round(e.pw / s) + 12, h = Math.round(e.ph / s) + 12;
            if (e == n) { r.prost(x, y, w, h, 0x30FFFFFF & (Styl.akcent | 0xFF000000)); r.ramka(x, y, w, h, 2, Styl.akcent); }
            else kreski(x, y, w, h);
        }
        if (ruszany != null) {
            int cx = Math.round((ruszany.px + ruszany.pw / 2) / s), cy = Math.round((ruszany.py + ruszany.ph / 2) / s);
            if (Math.abs(cx - W / 2) <= 1) r.prost(W / 2 - 1, 0, 2, H, Styl.alfa(Styl.akcent, .6f));
            if (Math.abs(cy - H / 2) <= 1) r.prost(0, H / 2 - 1, W, 2, Styl.alfa(Styl.akcent, .6f));
        }
    }
    private void kreski(int x, int y, int w, int h) {
        int k = 0x60F4EFDC;
        for (int i = 0; i < w; i += 12) { int d = Math.min(6, w - i); r.prost(x + i, y, d, 1, k); r.prost(x + i, y + h - 1, d, 1, k); }
        for (int i = 0; i < h; i += 12) { int d = Math.min(6, h - i); r.prost(x, y + i, 1, d, k); r.prost(x + w - 1, y + i, 1, d, k); }
    }
    private Element hudPod(float x, float y, float s) {
        if (bezHudu() || !ustawiaHud && x < ux + W2) return null;
        Element n = null;
        for (Element e : Hud.ELEMENTY) if (e.modul.wl && x * s >= e.px - 6 && x * s < e.px + e.pw + 6 && y * s >= e.py - 6 && y * s < e.py + e.ph + 6) n = e;
        return n;
    }

    // ------------------------------------------------------------------ mysz i klawisze
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean podwojne) {
        if(e.button()==3&&czekaNa==null){
            if(ustawiaHud)ustawiaHud=false;
            else if(wybrany!=null)wybierz(null);
            else if(!szukaj.isEmpty())resetSearch();
            else if(widok!=SKROTY)idz(SKROTY);
            else onClose();
            return true;
        }
        focus=-1;scrollToFocus=false;
        float s = Styl.SKALE[skala()], gs = minecraft.getWindow().getGuiScale();
        float x = (float) e.x() * gs / s, y = (float) e.y() * gs / s;
        if (czekaNa != null) { czekaNa = null; return true; }
        for (int i = strefy.size() - 1; i >= 0; i--) if (strefy.get(i).w(x, y)) { strefy.get(i).k.klik(e.button(), x, y); return true; }
        Element h = minecraft.player == null ? null : hudPod(x, y, s);
        if (h != null) {
            if (!ustawiaHud || e.button() == 1) wybierz(h.modul);
            if (e.button() == 0) { ruszany = h; chwytX = x * s - h.px; chwytY = y * s - h.py; }
        }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        float s = Styl.SKALE[skala()], gs = minecraft.getWindow().getGuiScale();
        float x = (float) e.x() * gs, y = (float) e.y() * gs;
        if (ciag != null) { ciag.ciag(x / s, y / s); return true; }
        if (ruszany == null) return false;
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight();
        float nx = przyciagnij(x - chwytX, ruszany.pw, W, s, true), ny = przyciagnij(y - chwytY, ruszany.ph, H, s, false);
        ruszany.postaw(Mth.clamp(nx, 0, W - ruszany.pw), Mth.clamp(ny, 0, H - ruszany.ph), Hud.baza(), W, H);
        return true;
    }
    /** Przyciąga do marginesu, środka ekranu i krawędzi innych elementów. Shift wyłącza. */
    private float przyciagnij(float v, float dl, int cale, float s, boolean poziom) {
        if (minecraft.hasShiftDown()) return v;
        float prog = 8 * s, naj = prog, o = v, mar = 24 * s;
        float[] cele = {mar, cale - mar - dl, (cale - dl) / 2f};
        for (float c : cele) if (Math.abs(c - v) < naj) { naj = Math.abs(c - v); o = c; }
        for (Element e : Hud.ELEMENTY) if (e != ruszany && e.modul.wl) {
            float a = poziom ? e.px : e.py, b = a + (poziom ? e.pw : e.ph);
            for (float c : new float[]{a, b - dl}) if (Math.abs(c - v) < naj) { naj = Math.abs(c - v); o = c; }
        }
        return o;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (ruszany != null) Konfig.zmieniono();
        ciag = null; ruszany = null;
        return true;
    }
    @Override public boolean mouseScrolled(double gx, double gy, double sx, double sy) {
        if (sy == 0) return true;
        float s = Styl.SKALE[skala()];
        if (wybrany == null && !ustawiaHud) celSz -= (float) sy * 130;
        else if (!ustawiaHud && (mx < ux + W2 || wybrany == Moduly.TUNE && W >= 1000)) celU -= (float) sy * 70;
        else if (minecraft.player != null) {
            Element h = hudPod(mx, my, s);
            if (h != null) { h.rozmiar.v = Mth.clamp(h.rozmiar.v + (sy > 0 ? 1 : -1), 0, h.rozmiar.nazwy.length - 1); Konfig.zmieniono(); }
        }
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (czekaNa != null) {
            czekaNa.v = k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE ? (czekaNa == Moduly.MENU_KL ? czekaNa.dom : GLFW.GLFW_KEY_UNKNOWN) : k;
            czekaNa = null; Konfig.zmieniono(); Dzwieki.klik();
            return true;
        }
        if (edytowana != null) {
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_TAB) { przyjmij(); return true; }
            if (k == GLFW.GLFW_KEY_ESCAPE) { edytowana = null; return true; }
            if (k == GLFW.GLFW_KEY_BACKSPACE && !liczba.isEmpty()) liczba = liczba.substring(0, liczba.length() - 1);
            return true;
        }
        if (k == GLFW.GLFW_KEY_Z && e.hasControlDown() && !ustawiaHud && wybrany != Moduly.TUNE) { cofnijZmiane(); return true; }
        if (wybrany == Moduly.TUNE && !ustawiaHud) {
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { wyslij(wiadomosc); return true; }
            if (k == GLFW.GLFW_KEY_ESCAPE && !wiadomosc.isEmpty()) { wiadomosc = ""; return true; }
            if (k == GLFW.GLFW_KEY_BACKSPACE) {
                if (!wiadomosc.isEmpty()) wiadomosc = e.hasControlDown() ? "" : wiadomosc.substring(0, wiadomosc.length()-1);
                return true;
            }
            if (k == GLFW.GLFW_KEY_V && e.hasControlDown()) { dopisz(minecraft.keyboardHandler.getClipboard()); return true; }
            if (k == GLFW.GLFW_KEY_UP || k == GLFW.GLFW_KEY_DOWN) {
                if (!historia.isEmpty()) wpis = Mth.clamp(wpis + (k == GLFW.GLFW_KEY_UP ? -1 : 1),0,historia.size()-1);
                celU = 0;
                return true;
            }
            if (k != GLFW.GLFW_KEY_ESCAPE && k != Moduly.MENU_KL.v) return true;
        }
        if (k == GLFW.GLFW_KEY_ESCAPE && ustawiaHud) { ustawiaHud = false; wejscieKart = pl.licho.Zegar.nano(); return true; }
        if (k == GLFW.GLFW_KEY_ESCAPE && wybrany != null && !odRazu) { wybierz(null); Dzwieki.klik(); return true; }
        if (k == GLFW.GLFW_KEY_ESCAPE && wybrany == null && !szukaj.isEmpty()) { resetSearch(); return true; }
        if (k == GLFW.GLFW_KEY_ESCAPE || k == Moduly.MENU_KL.v) { onClose(); return true; }
        if (widok == PROFILE && szukaj.isEmpty()) {
            if (k == GLFW.GLFW_KEY_BACKSPACE && !nazwaProfilu.isEmpty()) { nazwaProfilu = e.hasControlDown() ? "" : nazwaProfilu.substring(0, nazwaProfilu.length() - 1); return true; }
            if ((k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) && !nazwaProfilu.isEmpty()) { zapiszProfil(); return true; }
        }
        if (ustawiaHud)return true;
        if (k==GLFW.GLFW_KEY_BACKSPACE && !szukaj.isEmpty()) {
            if(wybrany!=null)wybierz(null);
            szukaj=e.hasControlDown()?"":szukaj.substring(0,szukaj.offsetByCodePoints(szukaj.length(),-1));
            if(szukaj.isEmpty())resetSearch();
            else {focus=-1;celSz=0;visibleCards.clear();}
            return true;
        }
        if(wybrany==Moduly.FINISHER && (k==GLFW.GLFW_KEY_LEFT||k==GLFW.GLFW_KEY_RIGHT)){
            nextFinish(k==GLFW.GLFW_KEY_RIGHT?1:-1);return true;
        }
        if(k==GLFW.GLFW_KEY_F&&e.hasControlDown()){idz(SKROTY);return true;}
        if(k==GLFW.GLFW_KEY_PAGE_UP||k==GLFW.GLFW_KEY_PAGE_DOWN){
            int dir=k==GLFW.GLFW_KEY_PAGE_DOWN?1:-1;
            focus=-1;
            if(wybrany==null)celSz+=dir*Math.max(120,H-220);else celU+=dir*Math.max(80,uh-60);
            return true;
        }
        if(wybrany!=null && (k==GLFW.GLFW_KEY_HOME||k==GLFW.GLFW_KEY_END)){
            celU=k==GLFW.GLFW_KEY_HOME?0:Math.max(0,wysU-uh);return true;
        }
        if(moveFocus(k))return true;
        if (k == GLFW.GLFW_KEY_TAB) { int i = 0; while (KOLEJNOSC[i] != widok) i++; idz(KOLEJNOSC[(i + (e.hasShiftDown() ? WIDOKOW - 1 : 1)) % WIDOKOW]); return true; }
        if (k == GLFW.GLFW_KEY_DOWN || k == GLFW.GLFW_KEY_UP) {
            List<Modul> m = widok == PROFILE && szukaj.isEmpty() ? List.of() : naLiscie();
            if (wybrany == null) celSz += k == GLFW.GLFW_KEY_DOWN ? 200 : -200;
            else if (!m.isEmpty()) wybierz(m.get(Math.floorMod(m.indexOf(wybrany) + (k == GLFW.GLFW_KEY_DOWN ? 1 : -1), m.size())));
            return true;
        }
        if (k == GLFW.GLFW_KEY_ENTER && wybrany == null && !szukaj.isEmpty()) { List<Modul> m = naLiscie(); if (!m.isEmpty()) wybierz(m.getFirst()); return true; }
        if (k == GLFW.GLFW_KEY_ENTER && wybrany != null && !wybrany.stala) { wybrany.przelacz(); Moduly.ruszony(wybrany); animowany = wybrany; animOd = pl.licho.Zegar.nano(); Dzwieki.przelacznik(wybrany.wl); return true; }
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (czekaNa != null || ustawiaHud || !e.isAllowedChatCharacter()) return false;
        if (edytowana != null) { String z = e.codepointAsString(); if (liczba.length() < 7 && "0123456789.,-".contains(z)) liczba += z; return true; }
        if (wybrany == Moduly.TUNE) { dopisz(e.codepointAsString()); return true; }
        if (wybrany != null) { if (e.codepoint() == ' ') return false; szukaj = ""; wybierz(null); }
        if (szukaj.length() >= 24) return false;
        if (szukaj.isEmpty() && nazwaProfilu.isEmpty() && e.codepoint() == ' ') return false;
        if (widok == PROFILE && szukaj.isEmpty()) { if (nazwaProfilu.length() < 24) nazwaProfilu += e.codepointAsString(); return true; }
        focus=-1;visibleCards.clear();szukaj += e.codepointAsString(); celSz = 0; wejscieKart = pl.licho.Zegar.nano() - 400_000_000L;
        return true;
    }
}
