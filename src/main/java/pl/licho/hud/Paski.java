package pl.licho.hud;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.ust.Modul;
import pl.licho.ust.Opcja;

/** Życie, głód, zbroja, powietrze i doświadczenie: żółte znaki jak nasze oczy albo świetlne paski. */
public final class Paski {
    private static final RenderPipeline PASEK = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(Styl.id("pipeline/paski")).withVertexShader("core/position_tex_color").withFragmentShader(Styl.id("core/paski"))
        .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA).withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).build());
    private static final int[] WIELK = {16, 24, 32, 40, 48};
    private static final Identifier[] ARK = new Identifier[WIELK.length];
    static { for (int i = 0; i < WIELK.length; i++) ARK[i] = Styl.id("textures/hud/ikony_" + WIELK[i] + ".png"); }
    static final int KOL = 12, WIE = 8;
    /** Wyglądy ze świecących pasków. Liczby to numery w paski.fsh. */
    static final String[] SWIETLNE = {"Szkło", "Neon", "Płytki", "Energia", "Lawa"};

    /** Jeden pasek: jego funkcja, znaki do wyboru i to, co się z nim ostatnio działo. */
    public static final class Rodzaj {
        public final Modul m; public final Opcja.Wybor styl; public final Opcja.Kolor kolor;
        public final Opcja.Tak ruch, liczba;
        final int[] znaki; final boolean prawa;
        private final int[] byly = new int[60]; private final long[] kiedy = new long[60]; private final boolean[] strata = new boolean[60];
        private float pokaz = -1, slad = -1; private long zmiana, ost;
        Rodzaj(Modul m, String nazwa, boolean prawa, int domyslny, int[] znaki, String[] nazwy, boolean kula) {
            this.m = m; this.znaki = znaki; this.prawa = prawa;
            String[] n = java.util.Arrays.copyOf(nazwy, nazwy.length + SWIETLNE.length + (kula ? 1 : 0));
            System.arraycopy(SWIETLNE, 0, n, nazwy.length, SWIETLNE.length);
            if (kula) n[n.length - 1] = "Kula";
            styl = m.wybor("styl", nazwa, domyslny, n);
            kolor = m.kolor("kolor", "Kolor", 255);
            ruch = m.tak("ruch", "Rusza się przy zmianie", true);
            liczba = m.tak("liczba", "Liczba obok", false);
        }
        /** Numer świetlnego paska od 1 albo 0, gdy wybrane są znaki. */
        int pasek() { return Math.max(0, styl.v - znaki.length + 1); }
        int pasek(int s) { return Math.max(0, s - znaki.length + 1); }
    }
    static Rodzaj ZYCIE, GLOD, ZBROJA, POWIETRZE, DOSW;
    public static final java.util.List<Rodzaj> WSZYSTKIE = new java.util.ArrayList<>();
    public static Opcja.Tak GLOD_PODGLAD, GLOD_NASYC;

    private Paski() { }
    private static Rodzaj rodzaj(Rodzaj r) { WSZYSTKIE.add(r); return r; }
    static void ustaw(Modul zycie, Modul glod, Modul zbroja, Modul powietrze, Modul dosw) {
        ZYCIE = rodzaj(new Rodzaj(zycie, "Wygląd życia", false, 0, new int[]{-1, 19, 0, 2, 1, 3, 4, 5}, new String[]{"Oczy", "Głowy Licha", "Serca", "Krople", "Płomienie", "Czaszki", "Gwiazdy", "Pioruny"}, true));
        GLOD = rodzaj(new Rodzaj(glod, "Wygląd głodu", true, 0, new int[]{7, 8, 6, 9, 10, 11, 12, 13}, new String[]{"Puszki z pazurami", "Puszki z bykiem", "Udka", "Pizza", "Burgery", "Pączki", "Jabłka", "Ciastka"}, true));
        GLOD_PODGLAD = glod.tak("podglad", "Pokaż, ile da jedzenie w ręce", true); GLOD_NASYC = glod.tak("nasyc", "Pokaż nasycenie", true);
        ZBROJA = rodzaj(new Rodzaj(zbroja, "Wygląd zbroi", false, 0, new int[]{14, 20, 15, 16}, new String[]{"Tarcze", "Rogate hełmy", "Napierśniki", "Diamenty"}, false));
        POWIETRZE = rodzaj(new Rodzaj(powietrze, "Wygląd powietrza", true, 0, new int[]{17, 21, 18}, new String[]{"Bąbelki", "Bąble z okiem", "Rybki"}, false));
        DOSW = rodzaj(new Rodzaj(dosw, "Wygląd paska", false, 1, new int[0], new String[0], false));
    }

    private static Player gracz() { return Minecraft.getInstance().getCameraEntity() instanceof Player p ? p : null; }
    private static float gs() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    // ------------------------------------------------------------------ znaki
    private static void znak(GuiGraphics g, int nr, int stan, float x, float y, int s, float skala, float kat, int kolor) {
        int a = 0; while (a < WIELK.length - 1 && WIELK[a] < s) a++;
        int w = WIELK[a], k = nr * 3 + stan;
        if (skala != 1 || kat != 0) {
            g.pose().pushMatrix(); g.pose().translate(x + s / 2f, y + s / 2f); g.pose().rotate(kat); g.pose().scale(skala, skala);
            g.blit(RenderPipelines.GUI_TEXTURED, ARK[a], -s / 2, -s / 2, k % KOL * w, k / KOL * w, s, s, w, w, KOL * w, WIE * w, kolor);
            g.pose().popMatrix();
        } else g.blit(RenderPipelines.GUI_TEXTURED, ARK[a], Math.round(x), Math.round(y), k % KOL * w, k / KOL * w, s, s, w, w, KOL * w, WIE * w, kolor);
    }
    /**
     * Rząd znaków w pikselach ekranu. ile i dod liczą połówki, a fala to numer znaku, który właśnie podskakuje przy leczeniu.
     */
    private static void rzad(GuiGraphics g, Rodzaj r, float x0, float y0, int znakow, int ile, int zwyklych, int podglad, int kolor, float wysR, int fala, boolean drzy) {
        float gs = gs(); int s = Math.round(8 * gs), nr = r.znaki[r.styl.v]; long t = Zegar.ms();
        g.pose().pushMatrix(); g.pose().scale(1 / gs, 1 / gs);
        for (int i = Math.min(znakow, 60) - 1; i >= 0; i--) {
            int w = Mth.clamp(ile - 2 * i, 0, 2);
            if (w != r.byly[i]) { r.strata[i] = w < r.byly[i]; if (!r.ruch.v || r.kiedy[i] == 0) r.kiedy[i] = 1; else r.kiedy[i] = t + (r.strata[i] ? 0 : (i % 10) * 25L); }
            else if (r.kiedy[i] == 0) r.kiedy[i] = 1;
            int przed = r.byly[i]; r.byly[i] = w;
            float x = Math.round(i % 10 * 8.1f * gs), y = y0 - Math.round(i / 10 * wysR * gs), sk = 1; x = r.prawa ? x0 - s - x : x0 + x;
            if (drzy && r.ruch.v) y += ((t / 60 * 31 + i * 17) % 3 - 1) * Math.max(1, gs / 3);
            if (i % 12 == fala) y -= Math.round(2 * gs);
            long od = t - r.kiedy[i];
            int kol = i >= zwyklych ? Styl.miks(kolor, 0xFFFFFFFF, .75f) : kolor;
            if (r.kiedy[i] > 1 && !r.strata[i] && od >= 0 && od < 260) { float u = od / 260f; sk = 1 + .5f * (1 - u) * (1 - u) * Mth.cos(u * 7); kol = Styl.miks(0xFFFFFFFF, kol, u); }
            if (r.kiedy[i] > 1 && r.strata[i] && od < 110) kol = 0xFFFFFFFF;
            znak(g, nr, 2 - w, x, y, s, sk, 0, w == 0 ? 0xFFF4E4B4 : kol);
            if (podglad > ile && w < 2 && 2 * i < podglad) znak(g, nr, podglad - 2 * i >= 2 ? 0 : 1, x, y, s, 1, 0, Styl.alfa(kol, .30f + .28f * Mth.sin(t % 100000 / 160f)));
            // stracony znak odpada i spada
            if (r.kiedy[i] > 1 && r.strata[i] && od < 520 && przed >= w) { float u = od / 520f; znak(g, nr, 0, x + (i % 2 * 2 - 1) * u * 5 * gs, y + (u * u * 26 - u * 9) * gs, s, 1 - .25f * u, (i % 2 * 2 - 1) * u * 1.3f, Styl.alfa(kol, 1 - u)); }
        }
        g.pose().popMatrix();
    }

    // ------------------------------------------------------------------ świetlne paski
    /** x, y, w, h w punktach interfejsu; poświata wychodzi 6 punktów poza pasek. */
    public static void pasek(GuiGraphics g, int styl, int x, int y, int w, int h, float ile, float slad, int kolor, boolean lustro) {
        if (pl.licho.Potoki.PASKI.zle) { int d = Math.round(w * Mth.clamp(ile, 0, 1)); g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xD814110A); g.fill(lustro ? x + w - d : x, y, lustro ? x + w : x + d, y + h, kolor | 0xFF000000); return; }
        float u = 4 * (styl + 32 * w) + 1, v = 4 * (Math.round(Mth.clamp(slad, 0, 1) * 255) + 256 * h) + 1;
        g.blit(PASEK, ARK[0], x - 6, y - 6, lustro ? u + 1 : u, v, w + 12, h + 12, lustro ? -1 : 1, 1, 1, 1, kolor & 0xFFFFFF | Math.round(Mth.clamp(ile, 0, 1) * 255) << 24);
    }
    private static void swietlny(GuiGraphics g, Rodzaj r, int x, int y, int w, int h, float ile, int kolor) {
        long t = Zegar.ms(); float dt = Mth.clamp((t - r.ost) / 1000f, 0, .1f); boolean nowy = t - r.ost > 1500 || !r.ruch.v; r.ost = t;
        if (r.pokaz < 0 || nowy) { r.pokaz = r.slad = ile; }
        if (ile < r.pokaz - .004f && r.pokaz - ile > .02f) r.zmiana = t;
        r.pokaz += (ile - r.pokaz) * Math.min(1, dt * 16);
        if (r.slad < r.pokaz) r.slad = r.pokaz; else if (t - r.zmiana > 380) r.slad += (r.pokaz - r.slad) * Math.min(1, dt * 6);
        float bl = r.ruch.v ? Math.max(0, 1 - (t - r.zmiana) / 160f) : 0;
        pasek(g, r.pasek(), x, y, w, h, Math.abs(ile - r.pokaz) < .003f ? ile : r.pokaz, r.slad, Styl.miks(kolor, 0xFFFFFFFF, bl * .8f), r.prawa && r.pasek() < 6);
    }
    private static final Rys R = new Rys();
    /** Liczba przy końcu paska, a przy kuli w środku. */
    private static void liczba(GuiGraphics g, Rodzaj r, String s, float x, float y, int kolor) {
        if (!r.liczba.v) return;
        float gs = gs(); int sk = Hud.baza(); R.start(g, sk, x * gs, y * gs);
        Styl.Napis n = Styl.napis(s, r.pasek() == 6 ? Styl.DUZA : Styl.MALA, sk);
        int rodz = r.pasek() == 6 ? Styl.DUZA : Styl.MALA;
        R.cien(n, rodz, r.pasek() == 6 ? -n.szer() / 2 : r.prawa ? 0 : -n.szer(), rodz == Styl.DUZA ? -7 : -5, r.pasek() == 6 ? 0xFFFFFFFF : kolor, true);
        R.koniec();
    }
    private static void kula(GuiGraphics g, Rodzaj r, Player p, float ile, String s, int kolor) {
        Minecraft mc = Minecraft.getInstance(); boolean lewa = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT, reka = !p.getOffhandItem().isEmpty() && lewa != r.prawa;
        boolean cios = mc.options.attackIndicator().get() == net.minecraft.client.AttackIndicatorStatus.HOTBAR && lewa == r.prawa;
        int R0 = 34, od = 91 + 7 + (reka ? 29 : 0) + (cios ? 22 : 0), x = r.prawa ? g.guiWidth() / 2 + od : g.guiWidth() / 2 - od - R0, y = g.guiHeight() - R0 - 4;
        swietlny(g, r, x, y, R0, R0, ile, kolor);
        liczba(g, r, s, x + R0 / 2f, y + R0 / 2f, kolor);
    }

    // ------------------------------------------------------------------ każdy pasek z osobna
    private static int kolorZycia(Player p, int zwykly) { return p.hasEffect(MobEffects.POISON) ? 0xFF9BC43A : p.hasEffect(MobEffects.WITHER) ? 0xFF8A7F8E : p.isFullyFrozen() ? 0xFF9FE3F2 : zwykly; }
    private static int rzedy(Player p) { return Mth.ceil((Mth.ceil((float) p.getAttributeValue(Attributes.MAX_HEALTH) / 2) + Mth.ceil(p.getAbsorptionAmount() / 2)) / 10f); }

    static void zycie(GuiGraphics g) {
        Player p = gracz(); if (p == null) return;
        float gs = gs(), hp = p.getHealth(), max = Math.max(1, (float) p.getAttributeValue(Attributes.MAX_HEALTH)), abs = p.getAbsorptionAmount();
        int k = kolorZycia(p, ZYCIE.kolor.kolor() | 0xFF000000), lx = g.guiWidth() / 2 - 91, y = g.guiHeight() - 39;
        String s = Integer.toString(Mth.ceil(hp)) + (abs > 0 ? "+" + Mth.ceil(abs) : "");
        if (ZYCIE.pasek() == 6) { kula(g, ZYCIE, p, hp / max, s, k); return; }
        if (ZYCIE.pasek() > 0) {
            swietlny(g, ZYCIE, lx, y + 1, 81, 7, hp / max, k);
            if (abs > 0) { int w = Math.round(77 * Math.min(1, abs / max)); g.fill(lx + 2, y + 1, lx + 2 + w, y + 2, 0xFFFFF3C4); }
        } else if (ZYCIE.styl.v == 0) Zycie.rysuj(g, k, ZYCIE.ruch.v);
        else {
            int serc = Mth.ceil(max / 2), dod = Mth.ceil(abs / 2), pol = Mth.ceil(hp), rz = rzedy(p);
            // zwykłe i dodatkowe serca stoją obok siebie, więc niepełne zwykłe zostawia dziurę przed dodatkowymi
            rzad(g, ZYCIE, lx * gs, Math.round(y * gs), serc, pol, serc, 0, k, Math.max(10 - (rz - 2), 3), p.hasEffect(MobEffects.REGENERATION) ? (int) (Zegar.ms() / 70 % (serc + 8)) : -1, pol <= 4);
            int st = Math.round(8 * gs), nr = ZYCIE.znaki[ZYCIE.styl.v], pa = Mth.ceil(abs);
            g.pose().pushMatrix(); g.pose().scale(1 / gs, 1 / gs);
            for (int i = 0; i < dod && i < 60; i++) { int q = serc + i; znak(g, nr, pa - 2 * i >= 2 ? 0 : 1, lx * gs + Math.round(q % 10 * 8.1f * gs), Math.round(y * gs) - Math.round(q / 10 * Math.max(10 - (rz - 2), 3) * gs), st, 1, 0, 0xFFFFF3C4); }
            g.pose().popMatrix();
        }
        liczba(g, ZYCIE, s, lx - 4, y + 4.5f, k);
    }
    static void glod(GuiGraphics g) {
        Player p = gracz(); if (p == null) return;
        float gs = gs(); int j = p.getFoodData().getFoodLevel(), px = g.guiWidth() / 2 + 91, y = g.guiHeight() - 39;
        int k = p.hasEffect(MobEffects.HUNGER) ? 0xFF9BA84A : GLOD.kolor.kolor() | 0xFF000000, pod = 0;
        float nas = p.getFoodData().getSaturationLevel();
        if (GLOD_PODGLAD.v && j < 20) {
            FoodProperties f = p.getMainHandItem().get(DataComponents.FOOD); if (f == null) f = p.getOffhandItem().get(DataComponents.FOOD);
            if (f != null) pod = Math.min(20, j + f.nutrition());
        }
        if (GLOD.pasek() == 6) { kula(g, GLOD, p, j / 20f, Integer.toString(j), k); return; }
        if (GLOD.pasek() > 0) {
            swietlny(g, GLOD, px - 81, y + 1, 81, 7, j / 20f, k);
            if (pod > j) { int a = Math.round(77 * j / 20f), b = Math.round(77 * pod / 20f); g.fill(px - 2 - b, y + 3, px - 2 - a, y + 6, Styl.alfa(k, .35f + .3f * Mth.sin(Zegar.ms() % 100000 / 160f))); }
        } else rzad(g, GLOD, px * gs, Math.round(y * gs), 10, j, 10, pod, k, 10, -1, nas <= 0 && j < 20 && Zegar.ms() / 1000 % (j / 3 + 2) == 0);
        if (GLOD_NASYC.v && nas > 0) { int w = Math.round(80 * gs * Math.min(1, nas / 20)); g.pose().pushMatrix(); g.pose().scale(1 / gs, 1 / gs); int by = Math.round((y + 9) * gs), bx = Math.round(px * gs), gr = Math.max(1, Math.round(gs / 2)); g.fill(bx - w - 1, by - 1, bx + 1, by + gr + 1, 0xC014110A); g.fill(bx - w, by, bx, by + gr, 0xFFF4EFDC); g.pose().popMatrix(); }
        liczba(g, GLOD, Integer.toString(j), px + 4, y + 4.5f, k);
    }
    static void zbroja(GuiGraphics g) {
        Player p = gracz(); if (p == null) return;
        int a = p.getArmorValue(); if (a <= 0) return;
        float gs = gs(); int rz = rzedy(p), lx = g.guiWidth() / 2 - 91, k = ZBROJA.kolor.kolor() | 0xFF000000;
        int y = ZYCIE.m.wl && ZYCIE.pasek() == 6 ? g.guiHeight() - 39 : g.guiHeight() - 39 - (ZYCIE.m.wl && ZYCIE.pasek() > 0 ? 0 : (rz - 1) * Math.max(10 - (rz - 2), 3)) - 10;
        if (ZBROJA.pasek() > 0) swietlny(g, ZBROJA, lx, y + 2, 81, 5, a / 20f, k); else rzad(g, ZBROJA, lx * gs, Math.round(y * gs), 10, a, 10, 0, k, 10, -1, false);
        liczba(g, ZBROJA, Integer.toString(a), lx - 4, y + 4.5f, k);
    }
    static void powietrze(GuiGraphics g) {
        Player p = gracz(); if (p == null) return;
        int max = p.getMaxAirSupply(), a = Mth.clamp(p.getAirSupply(), 0, max);
        if (!p.isEyeInFluid(FluidTags.WATER) && a >= max) return;
        float gs = gs(); int px = g.guiWidth() / 2 + 91, y = g.guiHeight() - (GLOD.m.wl && GLOD.pasek() == 6 ? 39 : 49), k = POWIETRZE.kolor.kolor() | 0xFF000000;
        if (POWIETRZE.pasek() > 0) swietlny(g, POWIETRZE, px - 81, y + 2, 81, 5, a / (float) max, k);
        else rzad(g, POWIETRZE, px * gs, Math.round(y * gs), 10, Mth.ceil(a * 20f / max), 10, 0, k, 10, -1, a < max / 5);
        liczba(g, POWIETRZE, a * 15 / max + " s", px + 4, y + 4.5f, k);
    }
    /** Zwraca true, gdy pasek doświadczenia narysował klient. */
    public static boolean dosw(GuiGraphics g) {
        Player p = gracz(); if (DOSW == null || !DOSW.m.wl || p == null || pl.licho.Paczki.doswiadczenie()) return false;
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 29;
        swietlny(g, DOSW, x, y, 182, 5, p.experienceProgress, DOSW.kolor.kolor() | 0xFF000000);
        liczba(g, DOSW, Math.round(p.experienceProgress * 100) + "%", x - 4, y + 2.5f, DOSW.kolor.kolor());
        return true;
    }

    /** Poziom doświadczenia czcionką i kolorem klienta. */
    public static boolean poziom(GuiGraphics g, int ile) {
        if (DOSW == null || !DOSW.m.wl) return false;
        float gs = gs(); int sk = Hud.baza(); R.start(g, sk, g.guiWidth() / 2f * gs, (g.guiHeight() - 33) * gs);
        Styl.Napis n = Styl.napis(Integer.toString(ile), Styl.DUZA, sk);
        R.cien(n, Styl.DUZA, -n.szer() / 2, -7, DOSW.kolor.kolor() | 0xFF000000, true);
        R.koniec();
        return true;
    }

    /** Próbka do kafelka w menu, w jednostkach klienta. */
    public static void wzor(Rys r, Rodzaj q, int s, int x, int y, int b, int h) {
        GuiGraphics g = r.g; int k = q.kolor.kolor() | 0xFF000000, p = q.pasek(s);
        if (p == 0 && q.znaki[s] >= 0) { int w = 48; znak(g, q.znaki[s], 0, x + (b - w) / 2, y + (h - w) / 2, w, 1, 0, k); return; }
        if (p == 0) { g.blit(RenderPipelines.GUI_TEXTURED, Zycie.HUD, x + (b - 44) / 2, y + (h - 22) / 2, 0, 41, 44, 22, 22, 11, 96, 64, 0xFF14110A); g.blit(RenderPipelines.GUI_TEXTURED, Zycie.HUD, x + (b - 44) / 2, y + (h - 22) / 2, 66, 41, 44, 22, 22, 11, 96, 64, k); return; }
        float ile = .62f + .2f * Mth.sin(Zegar.ms() % 1000000 / 900f); int w = p == 6 ? 22 : Math.round((b - 16) / 2.4f), wy = p == 6 ? 22 : 7; float sk = p == 6 ? 2 : 2.4f;
        g.pose().pushMatrix(); g.pose().translate(x + (b - w * sk) / 2, y + (h - wy * sk) / 2); g.pose().scale(sk, sk);
        pasek(g, p, 0, 0, w, wy, ile, ile, k, false);
        g.pose().popMatrix();
    }
}
