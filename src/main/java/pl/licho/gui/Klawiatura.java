package pl.licho.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Konfig;
import pl.licho.ust.Modul;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Wszystkie klawisze gry i Licha na jednej narysowanej klawiaturze. */
public final class Klawiatura extends Screen {
    private interface Klik { void klik(int przycisk); }
    private record Strefa(int x, int y, int w, int h, Klik k) { boolean w(float a, float b) { return a >= x && a < x + w && b >= y && b < y + h; } }

    /** Klawisz narysowany na ekranie. x, y, w, h w szerokościach zwykłego klawisza. */
    private static final class Guzik {
        final InputConstants.Key k; final String n; final float x, y, w, h;
        float nac, naj;
        Guzik(InputConstants.Key k, String n, float x, float y, float w, float h) { this.k = k; this.n = n; this.x = x; this.y = y; this.w = w; this.h = h; }
    }
    private static final class Akcja {
        final String nazwa, krotko; final int karta; final String dzial; final boolean osobno;
        final KeyMapping gra; final Opcja.Klawisz nasz;
        float naj;
        Akcja(KeyMapping g, String nazwa, String krotko, int karta, String dzial, boolean osobno) { gra = g; nasz = null; this.nazwa = nazwa; this.krotko = krotko; this.karta = karta; this.dzial = dzial; this.osobno = osobno; }
        Akcja(Opcja.Klawisz o, String nazwa, String krotko, String dzial) { gra = null; nasz = o; this.nazwa = nazwa; this.krotko = krotko; karta = 1; this.dzial = dzial; osobno = false; }
        InputConstants.Key klawisz() { return gra != null ? InputConstants.getKey(gra.saveString()) : nasz.v == GLFW.GLFW_KEY_UNKNOWN ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(nasz.v); }
        boolean zwykly() { return gra != null ? gra.isDefault() : nasz.v == nasz.dom; }
        void domyslny() { if (gra != null) gra.setKey(gra.getDefaultKey()); else nasz.v = nasz.dom; }
        void ustaw(InputConstants.Key k) { if (gra != null) gra.setKey(k); else nasz.v = k.equals(InputConstants.UNKNOWN) ? GLFW.GLFW_KEY_UNKNOWN : k.getValue(); }
    }

    private static final String[] KARTY = {"Gra", "Licho", "Z klawiszem F3"};
    private static final int WIERSZ = 36;
    private static final Map<String, String> KROTKO = new HashMap<>();
    static {
        String[] s = {"key.forward", "przód", "key.back", "tył", "key.left", "lewo", "key.right", "prawo", "key.jump", "skok", "key.sneak", "kucanie", "key.sprint", "bieg", "key.inventory", "plecak", "key.swapOffhand", "zamiana", "key.drop", "wyrzuć",
            "key.use", "użyj", "key.attack", "atak", "key.pickItem", "wybierz", "key.chat", "czat", "key.playerlist", "gracze", "key.command", "komenda", "key.socialInteractions", "ludzie", "key.screenshot", "zrzut", "key.togglePerspective", "widok",
            "key.smoothCamera", "kamera", "key.fullscreen", "ekran", "key.advancements", "postępy", "key.quickActions", "akcje", "key.toggleGui", "HUD", "key.toggleSpectatorShaderEffects", "efekty", "key.debug.overlay", "F3"};
        for (int i = 0; i < s.length; i += 2) KROTKO.put(s[i], s[i + 1]);
        for (int i = 1; i <= 9; i++) KROTKO.put("key.hotbar." + i, "slot " + i);
    }

    private final Rys r = new Rys();
    private final Screen wroc;
    private final List<Strefa> strefy = new ArrayList<>();
    private final List<Guzik> guziki = new ArrayList<>();
    private final List<Akcja> akcje = new ArrayList<>();
    private final Map<InputConstants.Key, List<Akcja>> naKlawiszu = new HashMap<>();
    private final long otwarte = pl.licho.Zegar.nano();
    private Akcja czeka, podKursorem;
    private InputConstants.Key wybrany, podKlawiszem;
    private int karta;
    private float mx, my, przew, cel;
    private long klatka = pl.licho.Zegar.nano(), pytanie, uwagaOd;
    private String uwaga = "";
    private float dt;

    public Klawiatura(Screen wroc) {
        super(Component.literal(pl.licho.Jezyk.t("Klawisze")));
        this.wroc = wroc;
        uklad();
        Minecraft mc = Minecraft.getInstance();
        List<KeyMapping> w = new ArrayList<>(List.of(mc.options.keyMappings));
        java.util.Collections.sort(w);
        for (KeyMapping k : w) {
            boolean f3 = k.getCategory() == KeyMapping.Category.DEBUG && k != mc.options.keyDebugOverlay;
            boolean osobno = f3 || k.getCategory() == KeyMapping.Category.CREATIVE || k.getCategory() == KeyMapping.Category.SPECTATOR;
            akcje.add(new Akcja(k, Component.translatable(k.getName()).getString(), osobno ? null : KROTKO.get(k.getName()), f3 ? 2 : 0, k == mc.options.keyDebugOverlay ? KeyMapping.Category.MISC.label().getString() : k.getCategory().label().getString(), osobno));
        }
        akcje.add(new Akcja(Moduly.MENU_KL, "Menu Licha", "Licho", "Licho"));
        akcje.add(new Akcja(Moduly.NAZ_KOLEGA, "Dodaj kolegę", "nick kolega znajomy", "Licho"));
        akcje.add(new Akcja(Moduly.ZOOM_KL, "Przybliżenie", "zoom", "Licho"));
        akcje.add(new Akcja(Moduly.RUCHY_KL, "Pokaż broń", "pokaz", "Licho"));
        for (Modul.Dzial d : Modul.Dzial.values()) for (Modul m : Moduly.WSZYSTKIE) if (m.miejsce == d && !m.stala) akcje.add(new Akcja(m.skrot, m.nazwa, "Licho", "Włącz albo wyłącz: " + d.nazwa));
        policz();
    }

    // ------------------------------------------------------------------ układ klawiatury
    private float ux;
    private void rzad(float x, float y, Object... o) {
        ux = x;
        for (int i = 0; i < o.length; i++) {
            if (o[i] instanceof Float f) { ux += f; continue; }
            String n = (String) o[i]; int k = (Integer) o[++i];
            float w = i + 1 < o.length && o[i + 1] instanceof Double d ? d.floatValue() : 1;
            if (w != 1) i++;
            guziki.add(new Guzik(InputConstants.Type.KEYSYM.getOrCreate(k), n, ux, y, w, 1));
            ux += w;
        }
    }
    private void uklad() {
        rzad(0, 0, "Esc", 256, 1f, "F1", 290, "F2", 291, "F3", 292, "F4", 293, .5f, "F5", 294, "F6", 295, "F7", 296, "F8", 297, .5f, "F9", 298, "F10", 299, "F11", 300, "F12", 301, .3f, "PrtSc", 283, "Scroll", 281, "Pause", 284);
        rzad(0, 1.25f, "`", 96, "1", 49, "2", 50, "3", 51, "4", 52, "5", 53, "6", 54, "7", 55, "8", 56, "9", 57, "0", 48, "-", 45, "=", 61, "Backspace", 259, 2., .3f, "Insert", 260, "Home", 268, "PgUp", 266, .3f, "Num", 282, "/", 331, "*", 332, "-", 333);
        rzad(0, 2.25f, "Tab", 258, 1.5, "Q", 81, "W", 87, "E", 69, "R", 82, "T", 84, "Y", 89, "U", 85, "I", 73, "O", 79, "P", 80, "[", 91, "]", 93, "\\", 92, 1.5, .3f, "Delete", 261, "End", 269, "PgDn", 267, .3f, "7", 327, "8", 328, "9", 329);
        guziki.add(new Guzik(InputConstants.Type.KEYSYM.getOrCreate(334), "+", ux, 2.25f, 1, 2));
        rzad(0, 3.25f, "Caps", 280, 1.75, "A", 65, "S", 83, "D", 68, "F", 70, "G", 71, "H", 72, "J", 74, "K", 75, "L", 76, ";", 59, "'", 39, "Enter", 257, 2.25, 3.6f, "4", 324, "5", 325, "6", 326);
        rzad(0, 4.25f, "Shift", 340, 2.25, "Z", 90, "X", 88, "C", 67, "V", 86, "B", 66, "N", 78, "M", 77, ",", 44, ".", 46, "/", 47, "Prawy Shift", 344, 2.75, 1.3f, "↑", 265, 1.3f, "1", 321, "2", 322, "3", 323);
        guziki.add(new Guzik(InputConstants.Type.KEYSYM.getOrCreate(335), "Enter", ux, 4.25f, 1, 2));
        rzad(0, 5.25f, "Ctrl", 341, 1.25, "Win", 343, 1.25, "Alt", 342, 1.25, "Spacja", 32, 6.25, "AltGr", 346, 1.25, "Win", 347, 1.25, "Menu", 348, 1.25, "Prawy Ctrl", 345, 1.25, .3f, "←", 263, "↓", 264, "→", 262, .3f, "0", 320, 2., ",", 330);
        float m = 23.2f;
        mysz(0, "Lewy", m, 1.25f, 1.25f, 2); mysz(2, "Kółko", m + 1.25f, 1.25f, 1, 2); mysz(1, "Prawy", m + 2.25f, 1.25f, 1.25f, 2);
        mysz(4, "Bok 2", m, 3.25f, 1.75f, 1); mysz(3, "Bok 1", m, 4.25f, 1.75f, 1);
    }
    private void mysz(int nr, String n, float x, float y, float w, float h) { guziki.add(new Guzik(InputConstants.Type.MOUSE.getOrCreate(nr), n, x, y, w, h)); }
    private static final float SZER = 26.7f;

    // ------------------------------------------------------------------ stan
    private void policz() {
        naKlawiszu.clear();
        for (Akcja a : akcje) if (a.karta != 2) { InputConstants.Key k = a.klawisz(); if (!k.equals(InputConstants.UNKNOWN)) naKlawiszu.computeIfAbsent(k, q -> new ArrayList<>()).add(a); }
    }
    private static int ileNaraz(List<Akcja> l) { int n = 0; if (l != null) for (Akcja a : l) if (!a.osobno) n++; return n; }
    private boolean sporny(Akcja a) { return !a.osobno && ileNaraz(naKlawiszu.get(a.klawisz())) > 1; }

    private void przypisz(Akcja a, InputConstants.Key k) {
        if (a.nasz != null && k.getType() != InputConstants.Type.KEYSYM) { powiedz("Funkcje Licha działają tylko na klawiszach klawiatury."); return; }
        if (a.nasz == Moduly.MENU_KL && k.equals(InputConstants.UNKNOWN)) { powiedz("Menu Licha musi mieć klawisz."); return; }
        a.ustaw(k);
        KeyMapping.resetMapping();
        policz();
        czeka = null; wybrany = null;
        Dzwieki.klik();
        if (!k.equals(InputConstants.UNKNOWN) && sporny(a)) powiedz("Na klawiszu " + nazwa(k) + " są teraz dwie funkcje.");
        else uwaga = "";
    }
    private void powiedz(String s) { uwaga = s; uwagaOd = pl.licho.Zegar.nano(); }
    private String nazwa(InputConstants.Key k) {
        if (k.equals(InputConstants.UNKNOWN)) return "Brak";
        for (Guzik g : guziki) if (g.k.equals(k)) return k.getType() == InputConstants.Type.MOUSE ? switch (k.getValue()) { case 0 -> "Lewy przycisk"; case 1 -> "Prawy przycisk"; case 2 -> "Kółko"; default -> "Boczny " + (k.getValue() - 2); } : k.getValue() >= 320 && k.getValue() <= 335 ? "Num " + g.n : g.n;
        return k.getDisplayName().getString();
    }

    @Override public boolean isPauseScreen() { return true; }
    @Override public void onClose() { minecraft.setScreen(wroc); }
    @Override public void removed() { minecraft.options.save(); Konfig.zmieniono(); Konfig.zapisz(false); }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { if (minecraft.level == null) renderPanorama(g, d); else renderBlurredBackground(g); }

    private boolean nad(float x, float y, float w, float h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private float plyn(float v, float c, float szyb) { return !Moduly.MENU_ANIM.v ? c : Math.abs(c - v) < .004f ? c : v + (c - v) * (1 - (float) Math.exp(-dt * szyb)); }

    // ------------------------------------------------------------------ rysowanie
    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        int sk = Styl.skala(minecraft.getWindow().getHeight(), Moduly.MENU_SKALA.v - 1);
        while (sk > 0 && (minecraft.getWindow().getHeight() / Styl.SKALE[sk] < 900 || minecraft.getWindow().getWidth() / Styl.SKALE[sk] < 1300)) sk--;
        float s = Styl.SKALE[sk];
        int W = Math.round(minecraft.getWindow().getWidth() / s), H = Math.round(minecraft.getWindow().getHeight() / s);
        mx = (float) (minecraft.mouseHandler.xpos() * minecraft.getWindow().getWidth() / minecraft.getWindow().getScreenWidth() / s);
        my = (float) (minecraft.mouseHandler.ypos() * minecraft.getWindow().getHeight() / minecraft.getWindow().getScreenHeight() / s);
        long n = pl.licho.Zegar.nano();
        dt = Math.clamp((n - klatka) / 1e9f, 0, .1f); klatka = n;
        strefy.clear();
        r.start(g, sk, 0, 0);
        r.prost(0, 0, W, H, 0xD014110A);

        int u = Math.min(62, (int) ((W - 80) / SZER)), kw = Math.round(SZER * u), kx = (W - kw) / 2, ky = 122;
        naglowek(kx, kw);
        InputConstants.Key bylKlawisz = podKlawiszem;
        podKlawiszem = null;
        r.prost(kx - 16, ky - 16, kw + 32, Math.round(6.25f * u) + 32, 0xF014110A);
        float t = (n - otwarte) / 1e9f;
        for (Guzik q : guziki) guzik(q, kx, ky, u, t, bylKlawisz);
        podKursorem = null;
        lista(kx - 16, ky + Math.round(6.25f * u) + 32, kw + 32, H - 24);
        r.koniec();
        if (Moduly.NAJAZD.wl) { Najazd.ramka(); Najazd.rysujIskry(g); }
    }

    private void naglowek(int x, int w) {
        String t; int kol = Styl.BIEL;
        List<Akcja> l = podKlawiszem != null ? naKlawiszu.get(podKlawiszem) : null;
        if (czeka != null) { t = "Naciśnij klawisz dla: " + czeka.nazwa; kol = Styl.akcent; }
        else if (wybrany != null) { t = nazwa(wybrany) + ": kliknij na liście, co ma robić"; kol = Styl.akcent; }
        else if (!uwaga.isEmpty() && pl.licho.Zegar.nano() - uwagaOd < 5_000_000_000L) { t = uwaga; kol = Styl.CZERWONY; }
        else if (podKlawiszem != null) {
            StringBuilder b = new StringBuilder(nazwa(podKlawiszem)).append(": ");
            if (l == null) b.append("wolny"); else for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : ", ").append(l.get(i).nazwa);
            t = b.toString(); if (ileNaraz(l) > 1) kol = Styl.CZERWONY;
        } else t = "Kliknij klawisz albo funkcję, żeby ją zmienić.";
        r.duzy("Klawisze", x, 34, Styl.akcent);
        r.duzy(t, x, 66, kol);
        int px = x + w;
        px = przyciskP("Gotowe", px, 40, this::onClose);
        boolean pyta = pl.licho.Zegar.nano() - pytanie < 3_000_000_000L;
        przyciskP(pyta ? "Na pewno? Kliknij jeszcze raz" : "Przywróć domyślne", px - 10, 40, () -> {
            if (pl.licho.Zegar.nano() - pytanie > 3_000_000_000L) { pytanie = pl.licho.Zegar.nano(); return; }
            for (Akcja a : akcje) if (a.karta == karta) a.domyslny();
            KeyMapping.resetMapping(); policz(); pytanie = 0; czeka = null; wybrany = null;
        });
    }
    private int przyciskP(String s, int prawo, int y, Runnable co) {
        int w = r.szer(s, Styl.DUZA) + 32, x = prawo - w;
        boolean nad = nad(x, y, w, 40);
        r.prost(x, y, w, 40, nad ? Styl.akcent : Styl.CZERN3);
        r.duzy(s, x + 16, y + 13, nad ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        strefy.add(new Strefa(x, y, w, 40, b -> { co.run(); Dzwieki.klik(); }));
        return x;
    }

    private void guzik(Guzik q, int kx, int ky, int u, float t, InputConstants.Key byl) {
        if (Moduly.MENU_ANIM.v && t < .55f) { float o = t * 26 - q.x * .28f - q.y * .5f; if (o <= 0) return; if (o < 2) { int cx = kx + Math.round((q.x + q.w / 2) * u), cy = ky + Math.round((q.y + q.h / 2) * u); r.prost(cx - 8, cy - 8, 16, 16, Styl.akcent); return; } }
        int x = kx + Math.round(q.x * u), y = ky + Math.round(q.y * u), w = kx + Math.round((q.x + q.w) * u) - x - 5, h = ky + Math.round((q.y + q.h) * u) - y - 5;
        boolean nad = nad(x, y, w + 5, h + 5);
        long okno = minecraft.getWindow().handle();
        boolean wcisk = q.k.getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(okno, q.k.getValue()) == 1 : InputConstants.isKeyDown(minecraft.getWindow(), q.k.getValue());
        if (nad) podKlawiszem = q.k;
        q.naj = plyn(q.naj, nad ? 1 : 0, 22);
        q.nac = plyn(q.nac, wcisk ? 1 : 0, 40);
        List<Akcja> l = naKlawiszu.get(q.k);
        boolean spor = ileNaraz(l) > 1, tu = q.k.equals(wybrany) || czeka != null && q.k.equals(czeka.klawisz()), zListy = podZListy != null && podZListy.equals(q.k);
        int tlo = l == null ? 0xFF1C180E : Styl.CZERN3, bok = l == null ? 0xFF0E0C07 : 0xFF241D0F, pis = l == null ? Styl.CIEMNY : Styl.BIEL;
        if (spor) { tlo = 0xFF5A2A1E; bok = 0xFF38180F; pis = Styl.CZERWONY; }
        float zl = Math.max(q.naj, zListy ? 1 : 0);
        if (tu) zl = Mth.sin(pl.licho.Zegar.ms() % 900 / 900f * Mth.TWO_PI) * .25f + .75f;
        if (zl > 0) { tlo = Styl.miks(tlo, Styl.akcent, zl); bok = Styl.miks(bok, 0xFF9A7C12, zl); if (zl > .45f) pis = Styl.naTle(Styl.akcent); }
        int dol = Math.round(4 * (1 - q.nac)) + Math.round(3 * q.naj * (1 - q.nac)), yy = y + 4 - dol;
        r.prost(x, y + 4, w, h - 4 + 4, bok);
        r.prost(x, yy, w, h - 4, tlo);
        r.prost(x, yy, w, 2, Styl.alfa(0xFFFFFFFF, l == null ? .05f : .14f));
        r.maly(q.n, x + 7, yy + 8, pis);
        if (l != null && w >= 44) {
            String k = null;
            for (Akcja a : l) if (a.krotko != null) { k = a.krotko; break; }
            if (spor) k = ileNaraz(l) + " naraz";
            if (k != null && r.szer(k, Styl.MALA) <= w - 8) r.maly(k, x + 7, yy + h - 22, spor && zl < .45f ? Styl.CZERWONY : zl > .45f ? pis : Styl.akcent);
        }
        strefy.add(new Strefa(x, y - 3, w + 5, h + 8, b -> klikKlawisza(q.k)));
    }
    private void klikKlawisza(InputConstants.Key k) {
        if (czeka != null) { przypisz(czeka, k); return; }
        wybrany = k.equals(wybrany) ? null : k;
        Dzwieki.klik();
    }

    private InputConstants.Key podZListy;
    private void lista(int x, int y, int w, int dol) {
        r.prost(x, y, w, dol - y, 0xF014110A);
        int kx = x + 22;
        for (int i = 0; i < KARTY.length; i++) {
            int sz = r.szer(KARTY[i], Styl.DUZA), nr = i;
            boolean nad = nad(kx - 10, y, sz + 20, 48);
            r.duzy(KARTY[i], kx, y + 18, i == karta ? Styl.akcent : nad ? Styl.BIEL : Styl.SZARY);
            if (i == karta) r.prost(kx, y + 43, sz, 3, Styl.akcent);
            strefy.add(new Strefa(kx - 10, y, sz + 20, 48, b -> { karta = nr; cel = przew = 0; czeka = null; Dzwieki.klik(); }));
            kx += sz + 34;
        }
        int gora = y + 56, wid = dol - gora - 10, kol = 3, odst = 26, kw = (w - 44 - (kol - 1) * odst) / kol;
        List<Object> el = new ArrayList<>();
        String dz = null;
        for (Akcja a : akcje) if (a.karta == karta) { if (!a.dzial.equals(dz)) { el.add(a.dzial); dz = a.dzial; } el.add(a); }
        int suma = 0;
        for (Object o : el) suma += o instanceof String ? WIERSZ + 8 : WIERSZ;
        int naKol = Math.max(suma / kol + WIERSZ + 8, 1), najw = 0;
        cel = Mth.clamp(cel, 0, Math.max(0, wysokosc - wid));
        przew = plyn(przew, cel, 18);
        r.wytnij(x, gora, w, wid);
        int k = 0, yy = 0;
        InputConstants.Key zListy = null;
        for (Object o : el) {
            if (yy >= naKol && k < kol - 1) { najw = Math.max(najw, yy); k++; yy = 0; }
            int ax = x + 22 + k * (kw + odst), ay = gora + yy - Math.round(przew);
            if (o instanceof String s) { if (yy > 0) { yy += 8; ay += 8; } r.maly(s, ax, ay + 14, Styl.SZARY); yy += WIERSZ; continue; }
            Akcja a = (Akcja) o;
            if (ay + WIERSZ > gora && ay < gora + wid) if (wiersz(a, ax, ay, kw, gora, gora + wid)) zListy = a.klawisz();
            yy += WIERSZ;
        }
        wysokosc = Math.max(najw, yy) + 6;
        podZListy = zListy;
        r.koniecWycinania();
        if (wysokosc > wid) {
            int sh = Math.max(30, wid * wid / wysokosc), sy = gora + Math.round((wid - sh) * przew / (wysokosc - wid));
            r.prost(x + w - 6, sy, 4, sh, Styl.CZERN3);
        }
    }
    private int wysokosc;

    private boolean wiersz(Akcja a, int x, int y, int w, int gora, int dol) {
        boolean nad = nad(x - 8, y, w + 8, WIERSZ) && my >= gora && my < dol, naKl = podKlawiszem != null && podKlawiszem.equals(a.klawisz()) && a.karta != 2, spor = sporny(a), czekam = a == czeka;
        a.naj = plyn(a.naj, nad || naKl || czekam ? 1 : 0, nad ? 26 : 12);
        if (a.naj > .01f) {
            r.prost(x - 8, y, Math.round((w + 8) * a.naj), WIERSZ, Styl.alfa(Styl.CZERN3, .7f * a.naj));
            r.prost(x - 8, y + 6, 3, Math.round((WIERSZ - 12) * a.naj), Styl.akcent);
        }
        String k = czekam ? "Naciśnij klawisz" : nazwa(a.klawisz());
        int kw = r.szer(k, Styl.MALA) + 18, kx = x + w - kw - 4, kol = czekam ? Styl.akcent : spor ? 0xFF5A2A1E : Styl.CZERN3;
        boolean brak = !czekam && a.klawisz().equals(InputConstants.UNKNOWN);
        if (nad && !czekam) {
            int bx = kx - 34;
            if (!a.zwykly()) { String z = "Domyślny"; int zw = r.szer(z, Styl.MALA) + 14; bx = kx - zw - 6; boolean n2 = nad(bx, y + 5, zw, 26); r.maly(z, bx + 7, y + 13, n2 ? Styl.akcent : Styl.SZARY); int fx = bx; dodaj(fx, y, zw, gora, dol, b -> { a.domyslny(); KeyMapping.resetMapping(); policz(); Dzwieki.klik(); }); bx -= 30; }
            if (!brak && a.nasz != Moduly.MENU_KL) { boolean n2 = nad(bx, y + 5, 28, 26); r.obraz(pl.licho.Obrazki.KRZYZYK, bx + 8, y + 12, 2, n2 ? Styl.CZERWONY : Styl.SZARY); dodajPozniej(bx, y, 28, gora, dol, b -> { a.ustaw(InputConstants.UNKNOWN); KeyMapping.resetMapping(); policz(); Dzwieki.klik(); }); }
        }
        r.tekst(a.nazwa, Styl.DUZA, x + 6 + Math.round(5 * a.naj), y + 11, spor ? Styl.CZERWONY : nad || naKl || czekam ? Styl.BIEL : 0xFFDDD5BB);
        if (!brak || nad) { r.prost(kx, y + 5, kw, 26, kol); r.maly(k, kx + 9, y + 13, czekam ? Styl.naTle(Styl.akcent) : spor ? Styl.CZERWONY : Styl.BIEL); }
        strefy.add(poz >= 0 ? poz : strefy.size(), new Strefa(x - 8, Math.max(y, gora), w + 8, Math.min(y + WIERSZ, dol) - Math.max(y, gora), b -> {
            if (wybrany != null) { przypisz(a, wybrany); return; }
            if (b == 1) { a.domyslny(); KeyMapping.resetMapping(); policz(); } else czeka = a == czeka ? null : a;
            Dzwieki.klik();
        }));
        poz = -1;
        return nad;
    }
    /** Małe przyciski leżą na wierszu, więc ich strefy idą po strefie wiersza. */
    private int poz = -1;
    private void dodaj(int x, int y, int w, int gora, int dol, Klik k) { if (poz < 0) poz = strefy.size(); strefy.add(new Strefa(x, Math.max(y, gora), w, Math.min(y + WIERSZ, dol) - Math.max(y, gora), k)); }
    private void dodajPozniej(int x, int y, int w, int gora, int dol, Klik k) { dodaj(x, y, w, gora, dol, k); }

    // ------------------------------------------------------------------ mysz i klawisze
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean podwojne) {
        for (int i = strefy.size() - 1; i >= 0; i--) if (strefy.get(i).w(mx, my)) {
            boolean naMyszy = czeka != null && e.button() > 1;
            if (naMyszy) przypisz(czeka, InputConstants.Type.MOUSE.getOrCreate(e.button())); else strefy.get(i).k.klik(e.button());
            return true;
        }
        if (czeka != null && e.button() > 1) przypisz(czeka, InputConstants.Type.MOUSE.getOrCreate(e.button()));
        else { czeka = null; wybrany = null; }
        return true;
    }
    @Override public boolean mouseScrolled(double gx, double gy, double sx, double sy) { cel -= (float) sy * WIERSZ * 2; return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (czeka != null || wybrany != null) { czeka = null; wybrany = null; } else onClose();
            return true;
        }
        InputConstants.Key k = InputConstants.getKey(e);
        if (czeka != null) przypisz(czeka, k); else wybrany = k.equals(wybrany) ? null : k;
        return true;
    }
}
