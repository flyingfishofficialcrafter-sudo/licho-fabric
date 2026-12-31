package pl.licho.podglad;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.CachedPerspectiveProjectionMatrixBuffer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Dzwieki;
import pl.licho.Plotno;
import pl.licho.Potoki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.bron.Kuznia;
import pl.licho.bron.Obrona;
import pl.licho.bron.Zbrojownia;
import pl.licho.efekt.WOknie;
import pl.licho.hud.Celownik;
import pl.licho.hud.Hud;
import pl.licho.hud.Ostrzezenia;
import pl.licho.hud.Wskazniki;
import pl.licho.mixin.GameRendererAccessor;
import pl.licho.mixin.GuiGraphicsAccessor;
import pl.licho.start.Postac;
import pl.licho.ust.Konfig;
import pl.licho.ust.Modul;
import pl.licho.ust.Moduly;

/**
 * Żywy podgląd w oknie menu: mała polana z przeciwnikiem, na której ten sam kod co w grze rysuje broń i efekty z ustawieniami gracza.
 * Liczy się tylko wtedy, gdy okno jest na ekranie, a jego efekty nie mieszają się z tymi w świecie.
 */
public final class Podglad {
    private enum Scena { WALKA, BIEG, POSTAC, FINISHER, POWIETRZE, SLEPIA, NIEBO, NICKI, BRON, RZECZ, TARCZA, REKA, ZNAKI, OBRYS, KRYSZTAL, KOTWICA }
    private static final Map<Modul, Scena> SCENY = new HashMap<>();
    static {
        for (Modul m : List.of(Moduly.BLYSK, Moduly.CZASTKI, Moduly.OKO, Moduly.ZNACZNIK, Moduly.EFEKTY, Moduly.PVP_GOTOWE, Moduly.HITBOXY, Moduly.TRAFIENIE, Moduly.KOLTRAF, Moduly.MALO, Moduly.ENERGIA)) SCENY.put(m, Scena.WALKA);
        for (Modul m : List.of(Moduly.SLAD, Moduly.KREGI, Moduly.POWIDOK, Moduly.ZLEOKO, Moduly.WYGLADY)) SCENY.put(m, Scena.BIEG);
        for (Modul m : List.of(Moduly.SKORA, Moduly.BRZEG, Moduly.KRAZY, Moduly.PROMIENIE, Moduly.AUREOLA, Moduly.ROZPAD, Moduly.PELERYNA, Moduly.ROGI, Moduly.AURA.m, Moduly.MALA)) SCENY.put(m, Scena.POSTAC);
        SCENY.put(Moduly.FINISHER, Scena.FINISHER); SCENY.put(Moduly.NAZWY, Scena.NICKI);
        for (Modul m : List.of(Moduly.POWIETRZE, Moduly.WYSOKO)) SCENY.put(m, Scena.POWIETRZE);
        for (Modul m : List.of(Moduly.BRON, Moduly.POSW, Moduly.RUCHY)) SCENY.put(m, Scena.BRON);
        SCENY.put(Moduly.SLEPIA, Scena.SLEPIA); SCENY.put(Moduly.NIEBO, Scena.NIEBO); SCENY.put(Moduly.KOLORKI, Scena.RZECZ); SCENY.put(Moduly.TARCZA, Scena.TARCZA); SCENY.put(Moduly.REKA, Scena.REKA);
        SCENY.put(Moduly.WSKAZ, Scena.ZNAKI); SCENY.put(Moduly.OBRYS, Scena.OBRYS); SCENY.put(Moduly.KRYSZTAL, Scena.KRYSZTAL); SCENY.put(Moduly.KOTWICA, Scena.KOTWICA);
    }

    private static final RenderPipeline P_NIEBO = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/podglad_niebo")).withVertexShader(Styl.id("core/podglad")).withFragmentShader(Styl.id("core/podglad"))
        .withShaderDefine("NIEBO").withoutBlend().withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES).build());
    private static final RenderPipeline P_TEREN = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/podglad_teren")).withVertexShader(Styl.id("core/podglad")).withFragmentShader(Styl.id("core/podglad"))
        .withSampler("Sampler0").withoutBlend().withCull(false).withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).build());
    public static void start() { }
    private Podglad() { }

    // ------------------------------------------------------------------ pamięć
    private static final Minecraft MC = Minecraft.getInstance();
    /** Osobny stan dla okna i osobny dla zdjęć na kartach, żeby jedno nie psuło drugiego. */
    private static Stan stan, stanKart, zmienneKart;
    private static TextureTarget cel;
    private static final Teren[] TERENY = new Teren[4];
    private static CachedPerspectiveProjectionMatrixBuffer rzutSwiata, rzutReki;
    private static PlayerModel szeroki, waski;
    private static final ItemStackRenderState RZECZ = new ItemStackRenderState();
    private static final java.util.Set<Modul> ZEPSUTE = new java.util.HashSet<>();
    /** Wybór gracza: 0 pora sama z ustawień, 1 dzień, 2 noc. */
    private static int pora;

    private static Modul teraz;
    private static int broniTeraz;
    private static long od, klatka, uzyty;
    private static int krok, krokow;
    private static float faza;
    private static double chod;

    /** Czy okno tej funkcji umie pokazać ją na żywo. */
    public static boolean ma(Modul m) { return !ZEPSUTE.contains(m) && !Potoki.PODGLAD.zle && SCENY.containsKey(m); }
    public static boolean noc(Modul m) { return pora == 0 ? SCENY.get(m) == Scena.SLEPIA || m == Moduly.POWIETRZE && Moduly.POWIETRZE_NOC.v || m == Moduly.NIEBO && Moduly.NIEBO_KIEDY.v == 1 : pora == 2; }
    /** Przycisk pory dnia ma sens tylko tam, gdzie widać okolicę i niebo nie jest z ustawień. */
    public static boolean zmieniaPore(Modul m) { return m != Moduly.NIEBO || MC.level == null && Moduly.NIEBO_KTORE.v == 1 && !Moduly.NIEBO_CZAS_WL.v; }
    public static void przelaczPore(Modul m) { pora = noc(m) ? 1 : 2; Konfig.wersja++; }
    public static void takt() {
        long n = System.currentTimeMillis();
        for (TextureTarget o : ODPADY) o.destroyBuffers();
        ODPADY.clear();
        if (cel != null && n - uzyty > 1500) { cel.destroyBuffers(); cel = null; teraz = null; }
        if (n - Math.max(uzyty, kartyUzyte) < 30_000) return;
        for (Karta k : KARTY.values()) k.zwolnij();
        KARTY.clear(); robiona = null;
        for (int i = 0; i < TERENY.length; i++) { if (TERENY[i] != null) TERENY[i].zwolnij(); TERENY[i] = null; }
    }

    // ------------------------------------------------------------------ okno
    /** Rysuje podgląd w menu. jedn: ile pikseli ekranu ma jednostka menu. rogi: ile ściąć z rogów. Zwraca false, gdy trzeba pokazać nagranie. */
    public static boolean rysuj(GuiGraphics g, Modul m, int x, int y, int w, int h, float jedn, int rogi, int kolor) {
        if (!ma(m)) return false;
        uzyty = System.currentTimeMillis();
        int pw = Math.max(16, Math.round(w * jedn)), ph = Math.max(16, Math.round(h * jedn));
        // Małe okno liczy się dwa razy większe, więc krawędzie są gładkie, a obraz nie jest rozmyty.
        if (pw * ph < 420_000) { pw *= 2; ph *= 2; }
        long n = Zegar.nano();
        boolean nowe = cel == null || cel.width != pw || cel.height != ph;
        if (nowe) { if (cel != null) ODPADY.add(cel); cel = new TextureTarget("Licho: podgląd", pw, ph, true); }
        if (nowe || m != teraz || Math.abs(n - klatka) > 7_000_000L) klatka(m, n);
        if (ZEPSUTE.contains(m)) return false;
        obraz(g, cel, x, y, w, h, rogi, kolor);
        znaki(g, m, x, y, w, h, false);
        return true;
    }
    private static void obraz(GuiGraphics g, TextureTarget c, int x, int y, int w, int h, int rogi, int kolor) {
        var a = (GuiGraphicsAccessor) g;
        var s = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        float ru = rogi / (float) w, rv = rogi / (float) h;
        a.licho$obraz(RenderPipelines.GUI_TEXTURED, c.getColorTextureView(), s, x + rogi, y, x + w - rogi, y + h, ru, 1 - ru, 1, 0, kolor);
        if (rogi <= 0) return;
        a.licho$obraz(RenderPipelines.GUI_TEXTURED, c.getColorTextureView(), s, x, y + rogi, x + rogi, y + h, 0, ru, 1 - rv, 0, kolor);
        a.licho$obraz(RenderPipelines.GUI_TEXTURED, c.getColorTextureView(), s, x + w - rogi, y + rogi, x + w, y + h, 1 - ru, 1, 1 - rv, 0, kolor);
    }

    // ------------------------------------------------------------------ karty
    /** Zdjęcie na karcie: ta sama scena zatrzymana w dobrej chwili. Robi się po kawałku i tylko wtedy, gdy zmienią się ustawienia. */
    private static final class Karta { long widziana;
        TextureTarget obraz, nowy;
        int wersja = -1, podpis, liczony, krok = -1, nr;
        long od, start;
        float[] czasy;
        void zwolnij() { if (obraz != null) ODPADY.add(obraz); if (nowy != null) ODPADY.add(nowy); obraz = nowy = null; }
    }
    private static final Map<Modul, Karta> KARTY = new HashMap<>();
    private static final java.util.List<TextureTarget> ODPADY = new java.util.ArrayList<>();
    private static Karta robiona;
    private static long kartyUzyte, kartyKlatka, kartyCzas;
    private static boolean nieboGotowe;

    public static boolean karta(GuiGraphics g, Modul m, int x, int y, int w, int h, float jedn, int rogi, int kolor) {
        if (!ma(m)) return false;
        long n = System.nanoTime();
        kartyUzyte = System.currentTimeMillis();
        // Najwyżej 3 ms na klatkę, więc menu zostaje płynne.
        if (n - kartyKlatka > 3_500_000L) { kartyKlatka = n; kartyCzas = 0; }
        int pw = Math.max(16, Math.round(w * jedn)) * 2, ph = Math.max(16, Math.round(h * jedn)) * 2;
        Karta k = KARTY.computeIfAbsent(m, q -> new Karta());
        if (k.wersja != Konfig.wersja || k.obraz != null && k.nowy == null && (k.obraz.width != pw || k.obraz.height != ph)) {
            k.wersja = Konfig.wersja;
            int p = (podpis(m) * 31 + pw) * 31 + ph;
            if (p != k.podpis || k.obraz == null) { k.podpis = p; if (k.nowy != null) { ODPADY.add(k.nowy); k.nowy = null; } k.krok = 0; if (robiona == k) robiona = null; }
        }
        k.widziana = n;
        // Karta, która zniknęła z ekranu w połowie zdjęcia, zwalnia miejsce innym i zacznie od nowa, gdy wróci.
        if (robiona != null && robiona != k && n - robiona.widziana > 250_000_000L) { robiona.krok = 0; robiona = null; }
        if (k.krok >= 0 && kartyCzas < 3_000_000L && (robiona == null || robiona == k)) {
            przygotuj();
            robiona = k;
            if (k.nowy == null) k.nowy = new TextureTarget("Licho: karta", pw, ph, true);
            long a = System.nanoTime();
            zdjecie(m, k);
            kartyKlatka = System.nanoTime(); kartyCzas += kartyKlatka - a;
        }
        if (ZEPSUTE.contains(m)) return false;
        if (k.obraz == null) {
            // Zanim zdjęcie się zrobi, po karcie przesuwa się spokojny połysk.
            float faza = (System.nanoTime() / 1_000_000L % 1600) / 1600f; int sz = Math.max(24, w * 2 / 3), px = x + Math.round((w + sz) * faza) - sz;
            for (int i = 0; i < 24; i++) { int a = Math.max(x, px + i * sz / 24), c = Math.min(x + w, px + (i + 1) * sz / 24); if (c > a) g.fill(a, y + 1, c, y + h, (int) (20 * Math.pow(Mth.sin(Mth.PI * (i + .5f) / 24), 2)) << 24 | 0xF4EFDC); }
            return true;
        }
        float u = Mth.clamp((n - k.od) / 2e8f, 0, 1);
        obraz(g, k.obraz, x, y, w, h, rogi, Styl.alfa(kolor, u));
        if (u >= 1) znaki(g, m, x, y, w, h, true);
        return true;
    }
    /** Dla sprawdzianu: czy zdjęcie na kartę jest już gotowe. */
    public static boolean gotowa(Modul m) { Karta k = KARTY.get(m); return k != null && k.obraz != null; }
    private static void zdjecie(Modul m, Karta k) {
        long film = Zegar.film, a = System.nanoTime();
        TextureTarget c = cel;
        zmienneKart.zamien();
        cel = k.nowy;
        try {
            if (k.krok == 0) { teraz = null; k.start = Zegar.nano() + dobraChwila(m); k.czasy = czasy(m); k.nr = 0; }
            do {
                Zegar.film = k.start + (long) (k.czasy[Math.min(k.krok, k.czasy.length - 1)] * 1e9);
                nieboGotowe = true;
                klatka(m, Zegar.film, stanKart);
                k.nr++;
                // Broń i niebo wczytują się w tle, więc zdjęcie na nie czeka.
                boolean czeka = k.nr < 400 && (k.krok == 0 ? !Zbrojownia.gotowaWOknie() : k.krok >= k.czasy.length - 1 && !nieboGotowe);
                if (!czeka) k.krok++;
                if (czeka || ZEPSUTE.contains(m)) break;
            } while (k.krok < k.czasy.length && System.nanoTime() - a < 2_500_000L);
        } finally {
            Zegar.film = film;
            cel = c;
            zmienneKart.zamien();
        }
        if (k.krok < k.czasy.length && !ZEPSUTE.contains(m)) return;
        if (k.obraz != null) ODPADY.add(k.obraz); else k.od = System.nanoTime();
        k.obraz = k.nowy; k.nowy = null; k.krok = -1; robiona = null;
    }
    static int motyle = 407, wysoko = 666;
    /** To, co lata, jest co chwilę gdzie indziej, więc zdjęcie trafia w chwilę, w której coś widać. */
    private static long dobraChwila(Modul m) {
        if (m != Moduly.POWIETRZE && m != Moduly.WYSOKO) return 0;
        return Math.floorMod((m == Moduly.POWIETRZE ? motyle : wysoko) * 1000L - Zegar.ms(), 100_000_000L) * 1_000_000L;
    }
    /** Chwile, które trzeba przejść, żeby na zdjęciu było to, o co chodzi. */
    private static float[] czasy(Modul m) {
        Scena s = SCENY.get(m);
        float koniec = m == Moduly.OKO ? .98f : m == Moduly.ZNACZNIK ? .95f : m == Moduly.CZASTKI ? .70f : m == Moduly.BLYSK ? .60f : .64f;
        if (s == Scena.WALKA && m != Moduly.HITBOXY && m != Moduly.MALO) return kroki(koniec, .04f, 0, .47f);
        if (s == Scena.BIEG) return kroki(m == Moduly.KREGI ? 2.16f : 2.3f, .05f, 0);
        if (s == Scena.FINISHER && (!Moduly.FIN_KLASYCZNE.v || Moduly.FIN_STYL.v>=27)) {
            int id=Moduly.FIN_STYL.v;
            float seconds=id>=27?1.95f:id>11?.75f:.75f*Moduly.FIN_CZAS[id==11?0:id].f()/100;
            return kroki(.45f+seconds,.045f,0,.43f,.47f);
        }
        if (s == Scena.FINISHER && Moduly.FIN_STYL.v > 11) return kroki(.45f + pl.licho.efekt.ZGry.CHWILA[Moduly.FIN_STYL.v - 12], .045f, 0, .43f, .47f);
        if (s == Scena.FINISHER) return kroki(.45f + FIN_CHWILA[Math.min(10, Moduly.FIN_STYL.v == 11 ? 0 : Moduly.FIN_STYL.v)] * Moduly.FIN_CZAS[Math.min(10, Moduly.FIN_STYL.v == 11 ? 0 : Moduly.FIN_STYL.v)].f() / 100, .045f, 0, .43f, .47f);
        // Skóra, obrys, peleryna i rogi nie zostawiają śladów, więc wystarczy im parę klatek.
        if (m == Moduly.SKORA || m == Moduly.BRZEG || m == Moduly.PELERYNA || m == Moduly.ROGI || m == Moduly.AUREOLA) return kroki(.15f, .05f, 0);
        if (s == Scena.POSTAC) return kroki(1.35f, .05f, 0);
        if (m == Moduly.RUCHY) return kroki(4.1f, .06f, 0, 1.2f, 1.32f, 2.05f, 2.77f, 3.49f);
        if (m == Moduly.POSW) return kroki(1.46f, .04f, 0, 1.2f, 1.31f);
        return kroki(m == Moduly.KOTWICA ? 3.5f : m == Moduly.TARCZA ? 2.6f : m == Moduly.SLEPIA ? 2.2f : 1.2f, .05f, 0, m == Moduly.KOTWICA ? 3.45f : m == Moduly.TARCZA ? 2.3f : m == Moduly.SLEPIA ? 2.1f : 1.1f);
    }
    private static float[] kroki(float koniec, float co, float... naPoczatek) {
        float od = naPoczatek[naPoczatek.length - 1];
        int n = Math.max(1, Math.round((koniec - od) / co));
        float[] w = java.util.Arrays.copyOf(naPoczatek, naPoczatek.length + n);
        for (int i = 1; i <= n; i++) w[naPoczatek.length - 1 + i] = od + (koniec - od) * i / n;
        return w;
    }
    /** Skrót ustawień, od których zależy zdjęcie: ta funkcja, broń w ręce, strój i kolor klienta. */
    private static int podpis(Modul m) {
        int h = Styl.akcent * 31 + pora;
        for (Modul z : Moduly.WSZYSTKIE) {
            boolean bron = z == Moduly.BRON || z == Moduly.POSW || z == Moduly.RUCHY || z == Moduly.KOLORKI || z == Moduly.REKA || z == Moduly.CELOWNIK;
            if (z != m && !bron && !razem(m, z) && z.dzial != Modul.Dzial.STROJ && (!calosc(m) || z.dzial != Modul.Dzial.EFEKTY && z != Moduly.HITBOXY && z != Moduly.TRAFIENIE)) continue;
            if (z != m) h = h * 31 + (z.wl ? 1 : 2);
            for (var o : z.opcje) { var e = o.zapisz(); if (e != null) h = h * 31 + e.hashCode(); }
        }
        return h;
    }

    private static final Rys R = new Rys();
    /** To, co gra rysuje na ekranie, a nie w świecie: znaki na celowniku i pulsujące brzegi. W prawdziwej wielkości. */
    private static void znaki(GuiGraphics g, Modul m, int x, int y, int w, int h, boolean zdjecie) {
        if (m != Moduly.TRAFIENIE && m != Moduly.MALO && m != Moduly.WSKAZ && !calosc(m)) return;
        float gs = MC.getWindow().getGuiScale();
        var a = g.pose().transformPosition(new org.joml.Vector2f(x, y)).mul(gs);
        var b = g.pose().transformPosition(new org.joml.Vector2f(x + w, y + h)).mul(gs);
        g.pose().pushMatrix();
        g.pose().identity();
        Stan s = zdjecie ? stanKart : stan;
        s.zamien();
        long teraz = Zegar.ms(), trafienie = Walka.czasTrafienia;
        boolean kryt = Walka.krytyk;
        if (zdjecie) { Walka.czasTrafienia = teraz - 90; Walka.krytyk = false; }
        try {
            if (m == Moduly.MALO) {
                R.start(g, Hud.baza(), a.x, a.y);
                float sk = Styl.SKALE[R.skala];
                Ostrzezenia.brzegi(R, 0, 0, Math.round((b.x - a.x) / sk), Math.round((b.y - a.y) / sk), Math.max(.5f, Moduly.MALO_PROG.f() * .5f), teraz);
            } else {
                R.start(g, Hud.baza(), (a.x + b.x) / 2, (a.y + b.y) / 2);
                if (Moduly.CELOWNIK.wl) Celownik.rysuj(R, Moduly.CEL_KOL.kolor()); else { R.prost(-1, -9, 2, 18, -1); R.prost(-9, -1, 18, 2, -1); }
                if (m == Moduly.TRAFIENIE || calosc(m)) { if (m == Moduly.TRAFIENIE || Moduly.TRAFIENIE.wl) Celownik.znakTrafienia(g, teraz); } else if (zdjecie) Wskazniki.wOknie(R, 1, .75f); else Wskazniki.wOknie(R, znak(), faza);
            }
            R.koniec();
        } finally { Walka.czasTrafienia = trafienie; Walka.krytyk = kryt; s.zamien(); g.pose().popMatrix(); }
    }
    /** Co pokazują znaki przy celowniku: 0 łuk, 1 krytyk, 2 buława. */
    private static int znak() { return krok % 3; }

    // ------------------------------------------------------------------ klatka
    private static float dt, t;
    private static long ms;
    private static boolean noc;
    private static double kx, ky, kz;
    private static final Quaternionf OBROT = new Quaternionf();
    private static final Matrix4f WIDOK = new Matrix4f();

    private static void przygotuj() {
        if (stan != null) return;
        zmienneKart = new Stan().tylko(Podglad.class, "teraz", "broniTeraz", "od", "klatka", "krok", "krokow", "faza", "chod", "zamachOd", "popisDo");
        stanKart = stanEfektow();
        stan = stanEfektow();
        rzutSwiata = new CachedPerspectiveProjectionMatrixBuffer("Licho: podgląd", .05f, 160);
        rzutReki = new CachedPerspectiveProjectionMatrixBuffer("Licho: podgląd ręki", .05f, 160);
        szeroki = new PlayerModel(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        waski = new PlayerModel(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    /** Te dwie karty pokazują wszystko naraz, tak jak jest włączone. */
    private static boolean calosc(Modul m) { return m == Moduly.EFEKTY || m == Moduly.PVP_GOTOWE; }
    /** Zestawy postaci pokazują naraz wszystkie efekty postaci. */
    private static boolean razem(Modul m, Modul z) { return m == Moduly.WYGLADY && z.grupa.equals(m.grupa); }
    private static Stan stanEfektow() {
        try {
            Stan w = new Stan();
            for (String s : new String[]{"Iskry", "Krag", "Energia", "Smuga", "Swiat", "Blask", "Powietrze", "Skora", "Ozdoby", "Aura", "Finisher", "ZGry", "Duszki"}) w.bez(Class.forName("pl.licho.efekt." + s));
            return w.bez(Class.forName("pl.licho.bron.Ciecie")).bez(Kuznia.class).bez(Zbrojownia.class, "podglad", "przymierz", "podgladRodzaj", "zmniejsz").tylko(Obrona.class, "podniesiona", "kiedy").bez(Walka.class);
        } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
    }

    private static void klatka(Modul m, long n) { przygotuj(); klatka(m, n, stan); }
    private static void klatka(Modul m, long n, Stan stan) {
        boolean nowa = m != teraz || Zbrojownia.wybrana() != broniTeraz && SCENY.get(m) == Scena.BRON;
        dt = nowa ? 0 : Mth.clamp((n - klatka) / 1e9f, 0, .1f);
        klatka = n; ms = Zegar.ms();
        if (nowa) { teraz = m; broniTeraz = Zbrojownia.wybrana(); od = n; krok = krokow = 0; faza = 0; chod = 0; }
        t = (n - od) / 1e9f;
        noc = noc(m);

        // Inne efekty milkną, więc w oknie widać dokładnie to, co się ustawia.
        List<Modul> wsz = Moduly.WSZYSTKIE;
        boolean[] wl = new boolean[wsz.size()];
        for (int i = 0; i < wl.length; i++) { Modul z = wsz.get(i); wl[i] = z.wl; if (!calosc(m) && !razem(m, z) && z.dzial == Modul.Dzial.EFEKTY && z != m && z != Moduly.EFEKTY) z.wl = false; }
        if (m != Moduly.KOLTRAF && !calosc(m)) m.wl = true;
        if (SCENY.get(m) == Scena.BRON) Moduly.BRON.wl = true;

        Dzwieki.Slad sl = Dzwieki.slad;
        GpuBufferSlice mgla = RenderSystem.getShaderFog();
        var wyjscie = RenderSystem.outputColorTextureOverride; var glebia = RenderSystem.outputDepthTextureOverride;
        MultiBufferSource.BufferSource b = MC.renderBuffers().bufferSource();
        Matrix4fStack mv = RenderSystem.getModelViewStack();
        b.endBatch();
        RenderSystem.outputColorTextureOverride = null; RenderSystem.outputDepthTextureOverride = null;
        RenderSystem.backupProjectionMatrix();
        mv.pushMatrix();
        Dzwieki.slad = (a, c, d) -> { };
        RenderTarget poprz = Plotno.inne;
        stan.zamien();
        Plotno.inne = cel;
        try {
            WOknie.noc(noc);
            if (nowa) { WOknie.wyczysc(); Zbrojownia.odNowa(); Walka.czasTrafienia = 0; Walka.combo = 0; }
            RenderSystem.setShaderFog(((GameRendererAccessor) MC.gameRenderer).licho$mgla().getBuffer(FogRenderer.FogMode.NONE));
            // Bez świata gra nie wie jeszcze, skąd pada światło.
            if (MC.level == null) MC.gameRenderer.getLighting().updateLevel(DimensionType.CardinalLightType.DEFAULT);
            MC.gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
            scena(m, b);
        } catch (RuntimeException e) {
            ZEPSUTE.add(m);
            org.slf4j.LoggerFactory.getLogger("licho").warn("Żywy podgląd funkcji {} nie działa, więc menu pokaże nagranie", m.id, e);
        } finally {
            Plotno.inne = poprz;
            stan.zamien();
            Dzwieki.slad = sl;
            mv.popMatrix();
            RenderSystem.restoreProjectionMatrix();
            if (mgla != null) RenderSystem.setShaderFog(mgla);
            RenderSystem.outputColorTextureOverride = wyjscie; RenderSystem.outputDepthTextureOverride = glebia;
            for (int i = 0; i < wl.length; i++) wsz.get(i).wl = wl[i];
        }
    }

    // ------------------------------------------------------------------ sceny
    /** Zlicza zdarzenia co okres sekund, pierwsze po czasie start. Zwraca true w klatce, w której przypada następne. */
    private static boolean co(float okres, float start) {
        faza = t < start ? 0 : (t - start) % okres;
        int k = t < start ? 0 : (int) ((t - start) / okres) + 1;
        if (k == krok) return false;
        krok = k;
        return true;
    }
    private static void scena(Modul m, MultiBufferSource.BufferSource b) {
        Scena s = SCENY.get(m);
        // Energetyk pokazuje na zmianę znak przy ciosie i ślady w biegu.
        if (m == Moduly.ENERGIA) {
            boolean ciosy = Moduly.ENE_CIOS.v, bieg = Moduly.ENE_BIEG.v;
            int cz = !ciosy ? 1 : !bieg ? 0 : t % 9.5f < 4.2f ? 0 : 1;
            if (cz != krokow) { krokow = cz; WOknie.wyczysc(); }
            s = cz == 1 ? Scena.BIEG : Scena.WALKA;
        }
        switch (s) {
            case WALKA -> walka(m, b);
            case BIEG -> bieg(m, b);
            case POSTAC -> postac(m, b);
            case FINISHER -> finisher(m, b);
            case POWIETRZE -> { rozgladaj(Mth.sin(t * .35f) * 14, m == Moduly.WYSOKO ? -24 : -4); tlo(m, 70, 0, b); swiatla(null, null); }
            case SLEPIA -> { rozgladaj(Mth.sin(t * .3f) * 12, 1); tlo(m, 62, 0, b); WOknie.ksztalty(b, poza(), kx, ky, kz, OBROT, ms, dt, null, .6f, 1.8f, 0, !noc && Moduly.SLEPIA_NOC.v ? null : oczy(), ms - (long) (t * 1000)); if (noc || !Moduly.SLEPIA_NOC.v) swiatla(null, null); }
            case NIEBO -> { rozgladaj(Mth.sin(t * .16f) * 40, -19); tlo(m, 80, 0, b); }
            case BRON -> bron(m, b);
            case NICKI -> {
                kamera(0, 1.75, 0, Mth.sin(t * .4f) * 5, 1); tlo(m, 62, 0, b);
                double[][] kto = {{-1.25, -3.3, 1, 38}, {1.2, -3.1, 0, 140}, {-.05, -2.35, 2, 21}}; String[] n = {"Kolega", "Rywal_PL", MC.getUser().getName()};
                for (int i = 0; i < 3; i++) { if (i < 2) manekin(b, kto[i][0], 0, kto[i][1], 0, 0, false); else postac(b, kto[i][0], 0, kto[i][1], 180 + Mth.sin(t * .5f) * 20); }
                for (int i = 0; i < 3; i++) pl.licho.efekt.Nametagi.wOknie(poza(), b, kto[i][0] - kx, 1.8 - ky, kto[i][1] - kz, OBROT, n[i], (int) kto[i][2], (int) kto[i][3], Postac.skin().body().texturePath());
            }
            case RZECZ -> { Moduly.BRON.wl = false; kamera(0, 1.62, 0, 0, 0); tlo(m, 70, 0, b); manekin(b, 0, 0, -3.2, 0, 0, false); if (co(2.4f, 1.4f) && krok > 0) zamach(); reka(Zbrojownia.rzeczWOknie(), true); }
            case TARCZA -> { kamera(0, 1.62, 0, 0, 0); tlo(m, 70, 0, b); manekin(b, 0, 0, -3.2, 0, 0, false); rekaCzysc(); tarcza(t % 4 > 2); zReki(MIECZ, true); }
            case REKA -> { kamera(0, 1.62, 0, 0, 0); tlo(m, 70, 0, b); manekin(b, 0, 0, -3.2, 0, 0, false); if (co(1.9f, 1) && krok > 0) zamach(); rekaCzysc(); if (Moduly.REKA_DRUGA.v) zReki(TOTEM, false); zReki(MIECZ, true); }
            case ZNAKI -> { kamera(0, 1.62, 0, 0, 0); tlo(m, 70, 0, b); manekin(b, 0, 0, -3.2, 0, 0, false); co(2.2f, 0); reka(znak() == 1 ? LUK : znak() == 2 ? MIECZ : BULAWA, true); }
            case OBRYS -> obrys(b);
            case KRYSZTAL -> krysztal(b);
            case KOTWICA -> kotwica(b);
        }
    }
    private static final ItemStack MIECZ = new ItemStack(Items.NETHERITE_SWORD), TOTEM = new ItemStack(Items.TOTEM_OF_UNDYING), LUK = new ItemStack(Items.BOW), BULAWA = new ItemStack(Items.MACE), TARCZA = new ItemStack(Items.SHIELD);

    private static long zamachOd;
    private static void zamach() { zamachOd = klatka; Zbrojownia.machnij(); }

    /** Przeciwnik stoi przed oczami i co chwilę obrywa. */
    private static void walka(Modul m, MultiBufferSource.BufferSource b) {
        kamera(0, 1.62, 0, 0, 3);
        boolean oko = m == Moduly.OKO, hitbox = m == Moduly.HITBOXY || calosc(m) && Moduly.HITBOXY.wl;
        float okres = oko ? Moduly.OKO_CZAS.f() + 1.6f : m == Moduly.ZNACZNIK ? Math.min(3.2f, Moduly.ZNACZNIK_CZAS.f() + .4f) : 1.25f;
        double x = 0, z = -2.7;
        float kier = 0;
        if (m == Moduly.HITBOXY) { x = Mth.sin(t * .9f) * .8; kier = -Mth.cos(t * .9f) * 40; chod += dt * 7 * Math.abs(Mth.cos(t * .9f)); }
        boolean bije = m != Moduly.HITBOXY && m != Moduly.MALO;
        if (bije && co(okres, .5f) && krok > 0) {
            zamach();
            boolean kryt = krok % 3 == 0;
            Walka.czasTrafienia = ms; Walka.krytyk = kryt; Walka.combo++;
            Vec3 v = new Vec3((krok % 3 - 1) * .12, 1.28 + (krok % 2) * .12, z + .34);
            WOknie.trafienie(v, kryt, 0);
            Zbrojownia.trafienie(kryt);
            if (oko) WOknie.zabojstwo(new AABB(-.3, 0, z - .3, .3, 1.8, z + .3));
        }
        // po ciosie odskakuje i wraca, a trafiony na śmierć przewraca się i znika
        float u = krok == 0 || !bije ? 9 : faza;
        double y = 0;
        if (u < .75f && !oko) { z -= .42 * (u < .13f ? u / .13f : 1 - gladko((u - .13f) / .62f)); y = u < .32f ? .13 * Mth.sin(Mth.PI * u / .32f) : 0; }
        tlo(m, 70, 0, b);
        boolean jest = !oko || u > okres - .55f || !Moduly.OKO_ROZSYP.v && u < .9f;
        if (jest) manekin(b, x, y, z, kier, oko && u < .9f ? gladko(u / .55f) * 90 : 0, u < .45f);
        Vec3 c = new Vec3(x, y, z);
        WOknie.ksztalty(b, poza(), kx, ky, kz, OBROT, ms, dt, c, .6f, 1.8f, !hitbox ? 0 : t % 5 < 2.5f ? 1 : 2, null, 0);
        swiatla(null, c);
        if (m != Moduly.HITBOXY) reka(MIECZ, true);
    }

    private static final double[] BIEG = new double[7];
    /** Twoja postać biega w kółko, a kamera patrzy z góry. */
    private static void bieg(Modul m, MultiBufferSource.BufferSource b) {
        boolean skoki = m == Moduly.KREGI;
        if (skoki) kamera(0, 3.3, 4.4, 0, 23); else if (m != Moduly.SLAD && m != Moduly.ENERGIA) kamera(0, 2.1, 3.0, 0, 15); else kamera(0, 2.5, 3.9, 0, 20);
        double obieg = 2.05, a = -t * obieg, rx = 3.1, rz = 1.85, x = Math.cos(a) * rx, z = -1.5 + Math.sin(a) * rz, vx = Math.sin(a) * rx * obieg, vz = -Math.cos(a) * rz * obieg, y = 0;
        float kier = (float) Math.toDegrees(Math.atan2(-vx, vz));
        if (skoki) {
            float okres = 1.35f, skok = .62f, f = t % okres;
            boolean start = co(okres, 0);
            if (f < skok) { y = 5 * f / skok * (1 - f / skok); chod += dt * 5; }
            if (start && Moduly.KREGI_SKOK.v) WOknie.skok(x, 0, z, kier);
            if (f >= skok && f - dt < skok && t > skok && Moduly.KREGI_LAD.v) WOknie.ladowanie(x, 0, z, kier);
        }
        double v = Math.hypot(vx, vz);
        if (y == 0) chod += dt * 20 * .95;
        if (m == Moduly.ENERGIA) WOknie.prad(true, v * dt, x, 0, z, kier);
        tlo(m, 62, 0, b);
        postac(b, x, y, z, kier);
        BIEG[0] = x; BIEG[1] = y; BIEG[2] = z; BIEG[3] = vx / 20; BIEG[4] = 0; BIEG[5] = vz / 20; BIEG[6] = kier;
        swiatla(BIEG, null);
        WOknie.ksztalty(b, poza(), kx, ky, kz, OBROT, ms, dt, null, .6f, 1.8f, 0, null, 0);
    }

    /** Chwila, w której dany finisher wygląda najlepiej na małym zdjęciu. */
    private static final float[] FIN_CHWILA = {1.06f, .74f, .34f, 1.12f, .36f, 1.0f, 1.0f, .82f, .62f, .95f, 1.45f};
    private static float finKoniec;
    /** Pokonany stoi, znika w finisherze i po chwili wraca. */
    private static void finisher(Modul m, MultiBufferSource.BufferSource b) {
        kamera(.35, 1.75, 1.15, 3, 8);
        double z = -2.9;
        tlo(m, 66, 0, b);
        if (t < .45f || t > finKoniec && finKoniec > 0) { if (t > finKoniec + .75f) finKoniec = t + WOknie.finisher(0, 0, z, (float) Math.atan2(4.05, .35)); else if (t < .45f) finKoniec = -.3f; }
        else if (finKoniec <= 0) finKoniec = t + WOknie.finisher(0, 0, z, (float) Math.atan2(4.05, .35));
        boolean jest = t > finKoniec || finKoniec <= 0;
        manekin(b, 0, 0, z, 8, 0, !jest, !jest);
        swiatla(null, null);
    }

    /** Twoja postać stoi blisko, obraca się i co kilka sekund podskakuje. */
    private static void postac(Modul m, MultiBufferSource.BufferSource b) {
        boolean plecy = m == Moduly.PROMIENIE || m == Moduly.PELERYNA;
        boolean glowa = m == Moduly.ROGI;
        if (glowa) kamera(0, 2.05, .02, 0, 1); else if (m == Moduly.PELERYNA) kamera(0, 1.35, .75, 0, 7); else if (m == Moduly.AURA.m) kamera(0, 2.1, 2.9, 0, 11); else kamera(0, plecy ? 1.75 : 1.55, plecy ? 2.0 : 1.35, 0, plecy ? 9 : 10);
        float okres = 4.2f, skok = .62f, f = t % okres, kier = glowa ? 14 + Mth.sin(t * .6f) * 34 : plecy ? 180 + Mth.sin(t * .55f) * 58 : 205 + Mth.sin(t * .45f) * 75;
        double y = !glowa && m != Moduly.AURA.m && t > okres && f < skok ? 5 * f / skok * (1 - f / skok) : 0, vy = y > 0 ? 5 / skok * (1 - 2 * f / skok) / 20 : 0;
        tlo(m, 62, 0, b);
        chod += dt * 3 * (y > 0 ? 1 : 0);
        postac(b, 0, y, -1.5, kier);
        BIEG[0] = 0; BIEG[1] = y; BIEG[2] = -1.5; BIEG[3] = 0; BIEG[4] = vy; BIEG[5] = 0; BIEG[6] = kier;
        swiatla(BIEG, null);
    }

    /** Broń: kilka cięć, trafienie, a potem popis. */
    private static float popisDo;
    private static void bron(Modul m, MultiBufferSource.BufferSource b) {
        kamera(0, 1.62, 0, 0, 2);
        if (!Zbrojownia.gotowaWOknie()) { od = klatka; t = 0; }
        if (t == 0) popisDo = 0;
        // Po wyjęciu: trzy ciosy, popis, chwila spokoju i od nowa.
        float okres = .72f;
        double z = -2.7;
        boolean tylkoRuch = m != Moduly.POSW;
        if (t > popisDo + 1.3f + okres * krok && popisDo >= 0) {
            if (krok < 3) {
                krok++; zamach();
                boolean kryt = krok == 3;
                Walka.czasTrafienia = ms; Walka.krytyk = kryt;
                Zbrojownia.trafienie(kryt);
                if (!tylkoRuch || Moduly.EFEKTY.wl) WOknie.trafienie(new Vec3(0, 1.35, z + .34), kryt, 0);
            } else { float dl = Zbrojownia.pokazWOknie((krokow++ & 1) == 0 ? "pokaz1" : "pokaz2"); popisDo = t + dl; krok = 0; }
        }
        float u = (ms - Walka.czasTrafienia) / 1000f;
        if (u < .6f) z -= .3 * (u < .12f ? u / .12f : 1 - gladko((u - .12f) / .48f));
        tlo(m, 70, 0, b);
        manekin(b, 0, 0, z, 0, 0, u < .4f);
        swiatla(null, null);
        reka(Zbrojownia.rzeczWOknie(), true);
    }

    private static final double[][] BLOKI = {{-1.5, .5, -3.5}, {.5, .5, -3.5}, {2.5, .25, -3.5}};
    private static void obrys(MultiBufferSource.BufferSource b) {
        float okres = 1.9f, f = t % okres;
        int i = (int) (t / okres) % 3, p = (i + 2) % 3;
        float u = t < okres ? 1 : gladko(f / .45f);
        double x = Mth.lerp(u, BLOKI[p][0], BLOKI[i][0]), y = Mth.lerp(u, BLOKI[p][1], BLOKI[i][1]);
        patrz(.4, 1.62, -.3, x, y + .1, -3.5);
        tlo(Moduly.OBRYS, 62, 1, b);
        int na = u > .5f ? i : p;
        WOknie.obrys(b, poza(), kx, ky, kz, OBROT, na == 2 ? Shapes.box(0, 0, 0, 1, .5, 1) : Shapes.block(), new BlockPos((int) Math.floor(BLOKI[na][0]), 0, -4));
    }
    private static void krysztal(MultiBufferSource.BufferSource b) {
        patrz(.5 + Math.sin(t * .4) * 1.5, 2.1, -1.0, .5, 1.95, -4.5);
        tlo(Moduly.KRYSZTAL, 58, 2, b);
        EndCrystalRenderState s = new EndCrystalRenderState();
        s.x = .5; s.y = 1; s.z = -4.5; s.ageInTicks = t * 20; s.showsBottom = false; s.lightCoords = LightTexture.FULL_BRIGHT;
        CameraRenderState k = new CameraRenderState();
        k.pos = new Vec3(kx, ky, kz); k.orientation = new Quaternionf(OBROT); k.initialized = true;
        PoseStack p = poza();
        p.translate(s.x - kx, s.y - ky, s.z - kz);
        Obrona.krysztal(s, p, MC.gameRenderer.getSubmitNodeStorage(), k);
        MC.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
        b.endBatch();
    }
    private static void kotwica(MultiBufferSource.BufferSource b) {
        patrz(.5 + Math.sin(t * .4) * 1.4, 1.75, -1.3, .5, .55, -3.5);
        tlo(Moduly.KOTWICA, 58, 0, b);
        PoseStack p = poza();
        p.translate(-kx, -ky, -4 - kz);
        MC.getBlockRenderer().renderSingleBlock(Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, (int) (t / 1.1f) % 5), p, b, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        b.endBatch();
    }

    // ------------------------------------------------------------------ kamera i okolica
    private static float gladko(float u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
    /** Kąt 0 patrzy na polanę; dodatni obraca w prawo, a dodatnie pochylenie patrzy w dół. */
    private static void kamera(double x, double y, double z, float kat, float dol) {
        kx = x; ky = y; kz = z;
        OBROT.rotationYXZ(-kat * Mth.DEG_TO_RAD, -dol * Mth.DEG_TO_RAD, 0);
        OBROT.conjugate(new Quaternionf()).get(WIDOK);
    }
    private static void rozgladaj(float kat, float dol) { kamera(0, 1.62, 1.5, kat, dol); }
    private static void patrz(double x, double y, double z, double na, double nb, double nc) {
        double dx = na - x, dy = nb - y, dz = nc - z;
        kamera(x, y, z, (float) Math.toDegrees(Math.atan2(dx, -dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }
    private static PoseStack poza() { return new PoseStack(); }
    private static void swiatla(double[] bieg, Vec3 c) { WOknie.swiatla(WIDOK, kx, ky, kz, OBROT, klatka, ms, dt, bieg, c, .6f); }

    private static final Matrix4f DANE = new Matrix4f();
    private static Vector3f rgb(int k) { return new Vector3f((k >> 16 & 255) / 255f, (k >> 8 & 255) / 255f, (k & 255) / 255f); }
    /** Niebo i polana. Ustawia też kamerę dla wszystkiego, co przyjdzie potem. */
    private static void tlo(Modul m, float pole, int wariant, MultiBufferSource.BufferSource b) {
        var c = RenderSystem.getDevice().createCommandEncoder();
        c.clearColorAndDepthTextures(cel.getColorTexture(), 0xFF000000, cel.getDepthTexture(), 1);
        RenderSystem.setProjectionMatrix(rzutSwiata.getBuffer(cel.width, cel.height, pole), ProjectionType.PERSPECTIVE);
        RenderSystem.getModelViewStack().identity().mul(WIDOK);
        int dol = noc ? 0x141C2E : 0xB4D2F7, gora = noc ? 0x05070F : 0x6C9BF0;
        // Własne niebo jest prawdziwe; dopóki się liczy, stoi zwykłe.
        boolean wlasne = m == Moduly.NIEBO || calosc(m) && Moduly.NIEBO.wl;
        if (wlasne) dol = WOknie.horyzont();
        Vector3f d = rgb(dol), g = rgb(gora);
        DANE.zero(); DANE.m00(d.x).m01(d.y).m02(d.z).m03(t % 3600).m10(g.x).m11(g.y).m12(g.z).m13(noc ? 1 : 0);
        float j = wlasne ? Mth.clamp(.35f + (d.x + d.y + d.z) / 3 * .9f, .4f, 1) : noc ? .36f : 1;
        Vector4f barwa = wlasne ? new Vector4f(j, j, j, 1) : noc ? new Vector4f(.30f, .35f, .52f, 1) : new Vector4f(1, 1, 1, 1);
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(WIDOK, barwa, new Vector3f((float) kx, (float) ky, (float) kz), DANE);
        TextureAtlas atlas = (TextureAtlas) MC.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        Teren te = TERENY[wariant];
        if (te == null) te = TERENY[wariant] = new Teren(wariant, atlas);
        if (!te.aktualny()) te.zbuduj();
        try (RenderPass r = c.createRenderPass(() -> "Licho: niebo podglądu", cel.getColorTextureView(), OptionalInt.empty())) {
            r.setPipeline(P_NIEBO);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.draw(0, 3);
        }
        if (wlasne) { nieboGotowe = WOknie.niebo(WIDOK); u = RenderSystem.getDynamicUniforms().writeTransform(WIDOK, barwa, new Vector3f((float) kx, (float) ky, (float) kz), DANE); }
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indeksy = q.getBuffer(te.scian * 6);
        var obrazek = atlas.getTextureView();
        try (RenderPass r = c.createRenderPass(() -> "Licho: polana", cel.getColorTextureView(), OptionalInt.empty(), cel.getDepthTextureView(), OptionalDouble.empty())) {
            r.setPipeline(P_TEREN);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u);
            r.bindTexture("Sampler0", obrazek, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true));
            r.setVertexBuffer(0, te.bufor);
            r.setIndexBuffer(indeksy, q.type());
            r.drawIndexed(0, 0, te.scian * 6, 1);
        }
    }
    private static double[][] oczyGdzie;
    /** Miejsca między drzewami, w których mogą zapalić się oczy. */
    private static double[][] oczy() {
        if (oczyGdzie == null) {
            oczyGdzie = new double[40][];
            for (int i = 0; i < 40; i++) { double a = Math.toRadians(-46 + (i * 37 % 41) * 2.3), d = 9.5 + (i * 23 % 11) * .55; oczyGdzie[i] = new double[]{Math.sin(a) * d, .9 + (i * 17 % 7) * .22, 1.5 - Math.cos(a) * d}; }
        }
        return oczyGdzie;
    }

    // ------------------------------------------------------------------ postacie
    private static final Identifier CIEN = Identifier.withDefaultNamespace("textures/misc/shadow.png");
    private static void cien(MultiBufferSource.BufferSource b, double x, double y, double z) {
        float a = .42f * (float) Math.max(0, 1 - y / 2), r = .5f, px = (float) (x - kx), py = (float) (.012 - ky), pz = (float) (z - kz);
        VertexConsumer q = b.getBuffer(RenderTypes.entityShadow(CIEN));
        PoseStack.Pose p = poza().last();
        for (int i = 0; i < 4; i++) { float sx = i == 0 || i == 1 ? -1 : 1, sz = i == 1 || i == 2 ? 1 : -1; q.addVertex(p, px + sx * r, py, pz + sz * r).setColor(1f, 1f, 1f, a).setUv(sx * .5f + .5f, sz * .5f + .5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0); }
    }
    private static AvatarRenderState poza(PlayerSkin s, float szybko) {
        AvatarRenderState a = new AvatarRenderState();
        a.skin = s; a.id = -7; a.ageInTicks = t * 20; a.walkAnimationPos = (float) chod; a.walkAnimationSpeed = szybko;
        return a;
    }
    private static int barwa() { return noc ? 0xFF5F6B94 : -1; }
    private static void ustaw(PoseStack p, double x, double y, double z, float kier) {
        p.translate(x - kx, y - ky, z - kz);
        p.mulPose(Axis.YP.rotationDegrees(180 - kier));
    }
    private static final PlayerSkin OBCY = DefaultPlayerSkin.getDefaultSkin();
    private static void manekin(MultiBufferSource.BufferSource b, double x, double y, double z, float kier, float pada, boolean boli) { manekin(b, x, y, z, kier, pada, boli, false); }
    /** doFinishera: model tylko się ustawia i idzie do kopii, a rysuje go finisher. */
    private static void manekin(MultiBufferSource.BufferSource b, double x, double y, double z, float kier, float pada, boolean boli, boolean doFinishera) {
        PlayerModel m = OBCY.model() == PlayerModelType.SLIM ? waski : szeroki;
        if (!doFinishera) cien(b, x, y, z);
        PoseStack p = poza();
        ustaw(p, x, y, z, kier);
        if (pada > 0) p.mulPose(Axis.ZP.rotationDegrees(pada));
        p.scale(-1, -1, 1); p.scale(.9375f, .9375f, .9375f); p.translate(0, -1.501f, 0);
        m.setupAnim(poza(OBCY, kier == 0 || SCENY.get(teraz) == Scena.FINISHER ? 0 : .5f));
        if (doFinishera) { WOknie.pokonany(m, p, OBCY.body().texturePath(), x, y, z, kx, ky, kz); return; }
        m.renderToBuffer(p, b.getBuffer(RenderTypes.entityTranslucent(OBCY.body().texturePath())), LightTexture.FULL_BRIGHT, OverlayTexture.pack(0, OverlayTexture.v(boli)), barwa());
        b.endBatch();
    }
    /** Twoja postać: skórka, strój i to, co trzymasz. */
    private static void postac(MultiBufferSource.BufferSource b, double x, double y, double z, float kier) {
        PlayerSkin s = Postac.skin();
        PlayerModel m = s.model() == PlayerModelType.SLIM ? waski : szeroki;
        cien(b, x, y, z);
        PoseStack p = poza();
        ustaw(p, x, y, z, kier);
        p.scale(-1, -1, 1); p.scale(.9375f, .9375f, .9375f); p.translate(0, -1.501f, 0);
        m.setupAnim(poza(s, SCENY.get(teraz) == Scena.POSTAC ? 0 : 1));
        m.rightArm.xRot = m.rightArm.xRot * .5f - Mth.PI / 10;
        m.renderToBuffer(p, b.getBuffer(RenderTypes.entityTranslucent(s.body().texturePath())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, barwa());
        pl.licho.efekt.Skora.wOknie(m, p, s.body().texturePath(), x, y, z, kx, ky, kz);
        Postac.dodatki(p, m, b);
        p.pushPose();
        m.root().translateAndRotate(p); m.rightArm.translateAndRotate(p);
        p.mulPose(Axis.XP.rotationDegrees(-90)); p.mulPose(Axis.YP.rotationDegrees(180));
        p.translate(1 / 16f, .125f, -.625f);
        if (!Zbrojownia.wDloni(p, b)) rzecz(p, MIECZ, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        p.popPose();
        b.endBatch();
    }

    // ------------------------------------------------------------------ ręka
    /** Ręka ma w grze własną głębię i stałe pole widzenia, więc tutaj też. */
    private static void rekaCzysc() {
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(cel.getDepthTexture(), 1);
        RenderSystem.setProjectionMatrix(rzutReki.getBuffer(cel.width, cel.height, 70), ProjectionType.PERSPECTIVE);
        RenderSystem.getModelViewStack().identity();
    }
    private static void reka(ItemStack s, boolean glowna) { rekaCzysc(); zReki(s, glowna); }
    private static void zReki(ItemStack s, boolean glowna) {
        int bok = (MC.options.mainHand().get() == HumanoidArm.RIGHT) == glowna ? 1 : -1;
        float f = glowna ? (klatka - zamachOd) / 3e8f : 1;
        if (f < 0 || f >= 1) f = 0;
        PoseStack p = poza();
        Zbrojownia.ustaw(p, s, glowna, bok);
        if (glowna && Zbrojownia.reka(null, InteractionHand.MAIN_HAND, f, s, 0, p, MC.gameRenderer.getSubmitNodeStorage(), LightTexture.FULL_BRIGHT)) { Kuznia.rysuj(); return; }
        if (f > 0) Zbrojownia.zamachGry(p, f, bok);
        p.translate(bok * .56f, -.52f, -.72f);
        // Jak przy patrzeniu na wschód: wtedy światło pada na płaską stronę przedmiotu.
        PoseStack q = poza();
        q.mulPose(Axis.YP.rotationDegrees(-90)); q.mulPose(p.last().pose());
        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix().rotateY(Mth.HALF_PI);
        try { rzecz(q, s, bok > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND); } finally { mv.popMatrix(); }
    }
    private static void tarcza(boolean blok) {
        int bok = MC.options.mainHand().get() == HumanoidArm.RIGHT ? -1 : 1;
        PoseStack p = poza();
        Obrona.ustawTarcze(p, bok, blok);
        Zbrojownia.ustaw(p, TARCZA, false, bok);
        p.translate(bok * .56f, -.52f, -.72f);
        rzecz(p, TARCZA, bok > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
    }
    private static void rzecz(PoseStack p, ItemStack s, ItemDisplayContext gdzie) {
        RZECZ.clear();
        MC.getItemModelResolver().updateForTopItem(RZECZ, s, gdzie, null, null, 0);
        RZECZ.submit(p, MC.gameRenderer.getSubmitNodeStorage(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        MC.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
        MC.renderBuffers().bufferSource().endBatch();
    }
}
