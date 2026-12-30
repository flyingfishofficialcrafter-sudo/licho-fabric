package pl.licho.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.start.Tlo;
import pl.licho.ust.Moduly;

/**
 * Ekwipunek, skrzynie i reszta okien w kolorach Licha. Nie ma tu żadnych gotowych obrazków: przy wczytywaniu przemalowuje te z gry gracza.
 * Rusza tylko oryginalne tekstury, więc paczki zasobów i okna z serwerów zostają takie, jak je ktoś zrobił.
 */
public final class Okna {
    private static final int[] SKALA = new int[256];
    static {
        int[][] p = {{0, 0x0A0804}, {55, 0x0B0905}, {85, 0x0F0C07}, {139, 0x292215}, {160, 0x241D12}, {198, 0x17130B}, {225, 0x302716}, {255, 0x4A3D20}};
        for (int i = 0, n = 0; i < 256; i++) { if (i > p[n + 1][0]) n++; SKALA[i] = Styl.miks(0xFF000000 | p[n][1], 0xFF000000 | p[n + 1][1], (i - p[n][0]) / (float) (p[n + 1][0] - p[n][0])); }
    }
    private static final Set<String> CIEMNE = ConcurrentHashMap.newKeySet();
    private static final String SKRZYNIA = "textures/gui/container/generic_54.png";
    private static final Identifier ORYGINAL = Styl.id("okna/skrzynia");
    private static NativeImage oryginal;
    private static boolean wgrany;
    /** Czy ciemne napisy okna trzeba teraz rozjaśnić. */
    public static boolean napisy;
    public static boolean zaladowane = true;
    private Okna() { }

    public static boolean wl() { return Moduly.INTERFEJS.wl && Moduly.INT_OKNA.v; }

    public static NativeImage obraz(Identifier id, Resource zrodlo, NativeImage o) {
        String p = id.getPath();
        if (!p.startsWith("textures/gui/") || !id.getNamespace().equals("minecraft")) return o;
        if (!p.startsWith("container/", 13) && !p.equals("textures/gui/recipe_book.png") && !p.equals("textures/gui/advancements/window.png")) return o;
        zaladowane = wl();
        if (!zaladowane || !zrodlo.sourcePackId().equals("vanilla")) { CIEMNE.remove(p); return o; }
        if (p.equals(SKRZYNIA)) synchronized (Okna.class) {
            if (oryginal == null) { oryginal = new NativeImage(o.getWidth(), o.getHeight(), false); oryginal.copyFrom(o); }
        }
        CIEMNE.add(p);
        if (p.endsWith("advancements/window.png")) maluj(o, 0); else okno(o, p.endsWith("recipe_book.png") ? 246 : 234);
        return o;
    }
    public static NativeImage ikona(Identifier id, Resource zrodlo, NativeImage o) {
        String p = id.getPath();
        if (!id.getNamespace().equals("minecraft") || !(p.startsWith("container/") || p.startsWith("recipe_book/") || p.startsWith("advancements/tab_")) || !wl() || !zrodlo.sourcePackId().equals("vanilla")) return o;
        if (p.startsWith("container/slot_highlight") || p.startsWith("container/bundle/slot_highlight")) return o;
        boolean postep = p.endsWith("burn_progress") || p.endsWith("brew_progress") || p.endsWith("bubbles") || p.endsWith("trade_arrow"), suwak = p.endsWith("/scroller");
        boolean najazd = p.endsWith("enchantment_slot_highlighted") || p.endsWith("pattern_highlighted") || p.endsWith("recipe_highlighted") || p.endsWith("beacon/button_highlighted");
        boolean tyl = p.contains("unselected") || p.contains("/tab_") && !p.contains("selected") || p.equals("recipe_book/tab");
        maluj(o, postep ? 1 : suwak || najazd ? 2 : p.startsWith("container/slot/") ? 3 : tyl ? 4 : 0);
        return o;
    }

    private static int na(int a, int k) { return a << 24 | k & 0xFFFFFF; }
    /**
     * Samo okno: ciemne szkło, przez które widać tapetę, cienka ramka w kolorze klienta i osobne kafelki na przedmioty.
     * Kafelki znajduje po rysunku z gry, więc działa tak samo dla ekwipunku, skrzyni, pieca i handlu.
     */
    private static void okno(NativeImage o, int krycie) {
        int W = o.getWidth(), H = o.getHeight(), cialo = 0xFF14110A;
        int[] z = new int[W * H]; byte[] d = new byte[W * H]; boolean[] zajete = new boolean[W * H];
        for (int i = 0; i < z.length; i++) { z[i] = o.getPixel(i % W, i / W); d[i] = (byte) (z[i] >>> 24 == 0 ? 0 : 9); }
        for (int k = 0; k < 4; k++) { // odległość od brzegu okna
            byte[] n = d.clone();
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int i = y * W + x;
                if (d[i] == 0) continue;
                int m = Math.min(Math.min(x > 0 ? d[i - 1] : 0, x < W - 1 ? d[i + 1] : 0), Math.min(y > 0 ? d[i - W] : 0, y < H - 1 ? d[i + W] : 0));
                n[i] = (byte) Math.min(d[i], m + 1);
            }
            d = n;
        }
        java.util.List<int[]> kafle = new java.util.ArrayList<>();
        for (int y = 1; y < H - 1; y++) for (int x = 1; x < W - 1; x++) {
            int i = y * W + x;
            if (z[i] != 0xFF8B8B8B || zajete[i] || z[i - 1] != 0xFF373737 || z[i - W] != 0xFF373737 || z[i - W - 1] != 0xFF373737) continue;
            int w = 1, h = 1;
            while (x + w < W - 1 && z[i + w] == 0xFF8B8B8B) w++;
            while (y + h < H - 1 && z[i + h * W] == 0xFF8B8B8B) h++;
            if (w < 10 || h < 10) continue;
            kafle.add(new int[]{x - 1, y - 1, w + 2, h + 2});
            for (int b = y - 1; b <= y + h; b++) for (int a = x - 1; a <= x + w; a++) zajete[b * W + a] = true;
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x, k = z[i], a = k >>> 24;
            if (a == 0 || zajete[i]) continue;
            int r = k >> 16 & 255, g = k >> 8 & 255, b = k & 255, l = (r * 77 + g * 150 + b * 29) >> 8, n;
            float barwny = Mth.clamp((Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) - 14) / 26f, 0, 1);
            if (d[i] == 1) n = 0xFF080704;
            else if (d[i] == 2) n = Styl.KRAWEDZ;
            else if (l >= 190) n = na(krycie, cialo);
            else if (l < 30) n = 0xFF0B0906;
            else n = na(235, Styl.miks(0xFF0F0C07, 0xFF4A3D20, l / 255f));
            if (barwny > 0) n = na(Math.max(n >>> 24, Math.round(255 * barwny)), Styl.miks(n | 0xFF000000, k | 0xFF000000, barwny));
            o.setPixel(x, y, a < 255 ? na(a, n) : n);
        }
        int dol = -1, ile = 0;
        for (int[] s : kafle) if (s[2] == 18) dol = Math.max(dol, s[1]);
        for (int[] s : kafle) if (s[2] == 18 && s[1] == dol) ile++;
        for (int[] s : kafle) {
            boolean pasek = ile >= 9 && s[1] == dol && s[2] == 18; // rząd, który masz pod ręką, jest jaśniejszy
            for (int b = 0; b < s[3]; b++) for (int a = 0; a < s[2]; a++) {
                // Wgłębienie jak w grze: ciemna góra i lewa strona, jaśniejszy dół i prawa.
                boolean gora = b == 0 || a == 0, spod = b == s[3] - 1 || a == s[2] - 1;
                o.setPixel(s[0] + a, s[1] + b, gora && spod ? 0xFF241E12 : gora ? 0xFF0B0906 : spod ? (pasek ? 0xFF5E5036 : 0xFF40371F) : pasek ? 0xFF2C2518 : 0xFF211D14);
            }
        }
    }

    /** 0: szarości na czerń Licha, 1: jasne części na kolor klienta, 2: całość w kolorze klienta, 3: delikatny rysunek pustego miejsca, 4: jak 0, ale z tyłu. */
    private static void maluj(NativeImage o, int jak) {
        int zolty = Moduly.AKCENT.kolor() | 0xFF000000;
        for (int y = 0; y < o.getHeight(); y++) for (int x = 0; x < o.getWidth(); x++) {
            int k = o.getPixel(x, y), a = k >>> 24;
            if (a == 0) continue;
            int r = k >> 16 & 255, g = k >> 8 & 255, b = k & 255, l = (r * 77 + g * 150 + b * 29) >> 8;
            float barwny = Mth.clamp((Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) - 14) / 26f, 0, 1);
            int n = switch (jak) {
                case 1 -> l > 190 ? zolty : l > 145 ? Styl.miks(0xFF000000, zolty, .7f) : SKALA[l];
                case 2 -> Styl.miks(0xFF000000, zolty, l < 60 ? .06f : .2f + .65f * l / 255);
                case 3 -> 0xFF5C4F31;
                case 4 -> Styl.miks(0xFF000000, SKALA[l], .68f);
                default -> SKALA[l];
            };
            if (jak == 0 || jak == 4) n = Styl.miks(n, k | 0xFF000000, barwny);
            o.setPixel(x, y, a << 24 | n & 0xFFFFFF);
        }
    }

    /** Serwery rysują własne okna znakami w tytule. Pod takim oknem zostaje zwykła skrzynia, bo do niej było rysowane. */
    private static boolean wlasneOkno(Component tytul) {
        String s = tytul.getString();
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= 0xE000 && c <= 0xF8FF || c >= 0xDB80 && c <= 0xDBFF) return true; }
        return false;
    }
    public static void otwarte(net.minecraft.client.gui.screens.Screen e) {
        napisy = e instanceof ContainerScreen ? CIEMNE.contains(SKRZYNIA) && !wlasneOkno(e.getTitle()) : zaladowane && wl();
    }
    public static Identifier skrzynia(Identifier z, Component tytul) {
        if (!CIEMNE.contains(SKRZYNIA) || oryginal == null || !wlasneOkno(tytul)) return z;
        if (!wgrany) { wgrany = true; Minecraft.getInstance().getTextureManager().register(ORYGINAL, new DynamicTexture(() -> "Licho: zwykła skrzynia", oryginal)); }
        return ORYGINAL;
    }

    // ------------------------------------------------------------------ tapeta i rogi
    private static final Identifier OZDOBY = Styl.id("textures/gui/okna.png");
    private static Screen ktory;
    private static long ostT, otwarteOd, mrug, nastMrug;
    private static float zasl;
    /** Tapeta zakrywa cały ekran, więc świata i HUD-u nie trzeba teraz rysować. */
    private static boolean zaslania, stoi;
    private static boolean mozna(Screen e) { return e instanceof AbstractContainerScreen || e instanceof AdvancementsScreen; }

    /** Raz na klatkę, zanim gra weźmie się za świat. */
    public static void klatka(Minecraft mc) {
        zaslania = false;
        boolean stala = stoi; stoi = false;
        Screen e = mc.screen;
        if (mc.level == null || e == null) { ktory = null; zasl = 0; return; }
        if (e instanceof pl.licho.start.Pauza) { zaslania = Moduly.PAUZA_TLO.v == 2 && Tlo.gotowe() && !mc.debugEntries.isOverlayVisible(); return; }
        if (!Moduly.OKNA.wl || !mozna(e)) { ktory = null; zasl = 0; return; }
        long t = Zegar.ms();
        if (ktory == null) { otwarteOd = ostT = t; zasl = 0; }
        ktory = e;
        float dt = Math.clamp((t - ostT) / 1000f, 0, .1f); ostT = t;
        boolean chce = Moduly.OKN_TLO.v == 0 && !(Moduly.OKN_WALKA.v && Walka.trwa()) && Tlo.gotowe();
        zasl = Mth.clamp(zasl + (chce ? dt * 8 : -dt * 10), 0, 1);
        zaslania = zasl >= 1 && stala && !mc.debugEntries.isOverlayVisible();
    }
    public static boolean zaslania() { return zaslania; }
    public static boolean rozmyte(Screen e) { return Moduly.OKNA.wl && Moduly.OKN_TLO.v == 2 && mozna(e) && Minecraft.getInstance().level != null; }
    /** @return true, gdy tło już stoi i gra nie musi rysować swojego */
    public static boolean tlo(GuiGraphics g, Screen e) {
        if (!Moduly.OKNA.wl || !mozna(e) || zasl <= 0 || Moduly.OKN_TLO.v != 0) return false;
        if (zasl < 1) g.fillGradient(0, 0, e.width, e.height, 0xC0101010, 0xD0101010);
        Tlo.wOknie(g, zasl);
        stoi = zasl >= 1;
        return true;
    }

    private static boolean ozdabia(Screen e) { return Moduly.OKNA.wl && wl() && zaladowane && CIEMNE.contains(e instanceof ContainerScreen ? SKRZYNIA : "textures/gui/container/inventory.png") && !(e instanceof ContainerScreen && wlasneOkno(e.getTitle())); }
    private static boolean rogi(Screen e, int y) { return Moduly.OKN_ROGI.v && y >= 11 && !(e instanceof CreativeModeInventoryScreen); }
    /** Pod oknem: cień, tapeta w samym oknie, przyciemnienie i rogi, które wysuwają się zza krawędzi. */
    public static void podOknem(GuiGraphics g, Screen e, int x, int y, int w, int h) {
        if (!ozdabia(e)) return;
        for (int i = 1; i <= 5; i++) g.fill(x - i, y - i + 2, x + w + i, y + h + i + 2, 0x16000000);
        boolean wSrodku = Moduly.OKN_TLO.v == 1 && Tlo.gotowe();
        if (wSrodku) { g.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2); Tlo.wOknie(g, 1); g.disableScissor(); }
        float a = Moduly.OKN_CIEN.f() / 100;
        a = wSrodku ? a * .3f : Mth.lerp(zasl, Math.max(a, .55f), a);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, Math.round(255 * a) << 24 | 0x0B0905);
        if (!rogi(e, y)) return;
        float t = Moduly.SPOKOJ.wl ? 1 : Mth.clamp((Zegar.ms() - otwarteOd) / 260f, 0, 1), p = 1 - (1 - t) * (1 - t) * (1 - t);
        int k = Moduly.AKCENT.kolor() | 0xFF000000;
        int ry = y + 1 - Math.round(10 * p);
        g.enableScissor(x - 4, 0, x + w + 4, y + 1);
        g.blit(RenderPipelines.GUI_TEXTURED, OZDOBY, x - 2, ry, 0, 0, 12, 10, 12, 10, 64, 64, k);
        g.blit(RenderPipelines.GUI_TEXTURED, OZDOBY, x + w - 10, ry, 16, 0, 12, 10, 12, 10, 64, 64, k);
        g.disableScissor();
    }
    /** Oko na górnej krawędzi: otwiera się razem z oknem, mruga i patrzy za kursorem. */
    public static void nadOknem(GuiGraphics g, Screen e, int x, int y, int w, int mx, int my) {
        if (!ozdabia(e) || !rogi(e, y)) return;
        long t = Zegar.ms();
        if (t > nastMrug) { mrug = t; nastMrug = t + 3200 + (long) (Math.random() * 6000); }
        long q = t - mrug, od = t - otwarteOd;
        float o = Moduly.SPOKOJ.wl ? 1 : Math.min(Mth.clamp((od - 60) / 200f, 0, 1), q < 70 ? 1 - q / 70f : q < 160 ? (q - 70) / 90f : 1);
        int f = Math.round(o * 4), sx = x + w / 2, ox = sx - 8, oy = y - 4, k = Moduly.AKCENT.kolor() | 0xFF000000;
        g.blit(RenderPipelines.GUI_TEXTURED, OZDOBY, ox, oy, 32, f * 8, 16, 8, 16, 8, 64, 64, k);
        if (f == 0) return;
        int zx = sx + Mth.clamp(Math.round((mx - sx) / (w * .5f) * 4), -4, 4), gora = oy + (f == 4 ? 1 : f == 1 ? 3 : 2), spod = oy + (f == 4 ? 7 : 6);
        g.fill(zx - 1, gora, zx + 1, spod, 0xFF14110A);
    }
    public static int napis(int k) { return napisy && k == 0xFF404040 ? 0xFFD9CDA6 : k; }
}
