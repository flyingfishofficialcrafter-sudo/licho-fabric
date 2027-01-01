package pl.licho.bron;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import pl.licho.Paczki;
import pl.licho.Styl;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Zwykłe tekstury z gry albo z paczki gracza, tylko w innym kolorze. Kształt zostaje, a zmianę widzi sam gracz. */
public final class Kolorki {
    private enum Co { BEZ_PATYKA, DREWNO, BEZ_OGONKA, BEZ_ZIELENI, NASYCONE, WSZYSTKO }
    /** Rodzaj rzeczy: jakie obrazki, który punkt obrazka jest barwiony i czy wolno ją narysować z poświatą. */
    public record Rodzaj(String id, String nazwa, int dom, Co co, String pokaz, String[] tekstury, String[] rzeczy) {
        Rodzaj(String id, String nazwa, int dom, Co co, String pokaz, String... t) { this(id, nazwa, dom, co, pokaz, t, t); }
    }
    private static String[] materialy(String... n) {
        String[] m = {"wooden", "stone", "copper", "golden", "iron", "diamond", "netherite"}, o = new String[n.length * m.length];
        for (int i = 0; i < o.length; i++) o[i] = m[i % 7] + "_" + n[i / 7];
        return o;
    }
    public static final int MIECZ = 0, NARZ = 1, LUK = 2, KRYSZTAL = 9;
    public static final Rodzaj[] RODZAJE = {
        new Rodzaj("miecze", "Miecze", 1, Co.BEZ_PATYKA, "netherite_sword", materialy("sword")),
        new Rodzaj("narzedzia", "Narzędzia", 0, Co.BEZ_PATYKA, "netherite_pickaxe", materialy("pickaxe", "axe", "shovel", "hoe")),
        new Rodzaj("luki", "Łuk i kusza", 0, Co.DREWNO, "bow", new String[] {"bow", "bow_pulling_0", "bow_pulling_1", "bow_pulling_2", "crossbow_standby", "crossbow_pulling_0", "crossbow_pulling_1", "crossbow_pulling_2", "crossbow_arrow", "crossbow_firework"}, new String[] {"bow", "crossbow"}),
        new Rodzaj("zlote", "Złote jabłko", 0, Co.BEZ_OGONKA, "golden_apple", "golden_apple"),
        new Rodzaj("koks", "Koks", 7, Co.BEZ_OGONKA, "golden_apple", new String[0], new String[] {"enchanted_golden_apple"}),
        new Rodzaj("jedzenie", "Jedzenie", 0, Co.BEZ_ZIELENI, "cooked_beef", "apple", "golden_carrot", "cooked_beef", "cooked_porkchop", "cooked_chicken", "cooked_mutton", "bread", "baked_potato"),
        new Rodzaj("totem", "Totem", 0, Co.BEZ_ZIELENI, "totem_of_undying", "totem_of_undying"),
        new Rodzaj("perla", "Perła", 0, Co.WSZYSTKO, "ender_pearl", "ender_pearl"),
        new Rodzaj("butelka", "Butelka z expem", 0, Co.NASYCONE, "experience_bottle", "experience_bottle"),
        new Rodzaj("krysztal", "Kryształ", 0, Co.WSZYSTKO, "end_crystal", "end_crystal"),
        new Rodzaj("wiatr", "Ładunek wiatru", 0, Co.WSZYSTKO, "wind_charge", "wind_charge")};
    public static final String[] BARWY = {"Z gry", "Cień", "Biel", "Żółty Licha", "Pomarańcz", "Czerwień", "Róż", "Fiolet", "Błękit", "Granat", "Morski", "Zieleń", "Tęcza", "Własny"};
    private static final int[] RGB = {0xFFFFFF, 0x3A3A46, 0xE6EBF2, 0xF2CB2E, 0xF08A24, 0xE0322E, 0xF263B0, 0x8A4CF0, 0x35B6F2, 0x2D52D8, 0x2CC9A0, 0x4FC23A};
    public static final int TECZA = 12, WLASNY = 13;
    /** Zupełnie nowe wyglądy: płaskie obrazki 16 na 16, część z nich się rusza. */
    public record Wzor(String id, String nazwa, int klatek, int czas) { }
    /** Wyglądy dla każdego rodzaju rzeczy. Pusta tablica znaczy, że można zmienić tylko kolor. */
    public static final Wzor[][] WZORY = new Wzor[RODZAJE.length][];
    static {
        java.util.List<java.util.List<Wzor>> l = new java.util.ArrayList<>();
        for (Rodzaj r : RODZAJE) l.add(new java.util.ArrayList<>());
        try (var r = new java.io.InputStreamReader(Kolorki.class.getResourceAsStream("/assets/licho/bron/wzory.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (var e : com.google.gson.JsonParser.parseReader(r).getAsJsonArray()) {
                var o = e.getAsJsonArray();
                Wzor w = new Wzor(o.get(0).getAsString(), o.get(2).getAsString(), o.get(3).getAsInt(), o.get(4).getAsInt());
                for (int i = 0; i < RODZAJE.length; i++) if (RODZAJE[i].id.equals(o.get(1).getAsString()) || o.get(1).getAsString().equals("jablko") && (RODZAJE[i].id.equals("zlote") || RODZAJE[i].id.equals("koks"))) l.get(i).add(w);
            }
        } catch (IOException e) { throw new IllegalStateException("wzory.json", e); }
        for (int i = 0; i < WZORY.length; i++) WZORY[i] = l.get(i).toArray(Wzor[]::new);
    }
    /** Wybrany nowy wygląd albo null, gdy zostaje ten z gry. */
    static Wzor wzor(int rodzaj) {
        if (rodzaj == KRYSZTAL && Moduly.KRYSZTAL.wl && Moduly.KRYSZTAL_RECE.v) return Moduly.KRYSZTAL_WZOR.v == 0 ? null : WZORY[rodzaj][Moduly.KRYSZTAL_WZOR.v - 1];
        int n = Moduly.KOL_WZOR[rodzaj].v; return Moduly.KOLORKI.wl && n > 0 ? WZORY[rodzaj][n - 1] : null;
    }
    private Kolorki() { }

    // ------------------------------------------------------------------ kolor
    /** Tęcza idzie co kilka stopni, żeby gra nie rysowała ikony od nowa w każdej klatce. */
    public static int rgb(int barwa, Opcja.Kolor wlasny) {
        if (barwa == TECZA) return java.awt.Color.HSBtoRGB((pl.licho.Zegar.ms() / 160 % 40) / 40f, .78f, 1) & 0xFFFFFF;
        return barwa == WLASNY ? wlasny.kolor() & 0xFFFFFF : RGB[Math.max(0, barwa)];
    }
    public static int rgb(int rodzaj) { return rodzaj == KRYSZTAL && Obrona.malowanyKrysztal() ? Moduly.KRYSZTAL_SZKLO.kolor() & 0xFFFFFF : rgb(Moduly.KOL[rodzaj].v, Moduly.KOL_WLASNE[rodzaj]); }
    static boolean zmieniony(int rodzaj) { return rodzaj == KRYSZTAL && Obrona.malowanyKrysztal() || Moduly.KOLORKI.wl && Moduly.KOL[rodzaj].v > 0; }

    // ------------------------------------------------------------------ podmiana wyglądu
    private static final Map<Item, Integer> KTORY = new IdentityHashMap<>();
    private static final Map<Item, Identifier> PODMIANA = new IdentityHashMap<>();
    private static final Map<Item, Bron> W_RECE = new IdentityHashMap<>();
    private static boolean jest;
    private static volatile boolean nowePaczki;
    /** Totem wyskakujący na ekran rysuje się jak rzecz w ramce, a też ma być w kolorze gracza. */
    public static boolean swoj;

    private static Integer ktory(Item i) {
        if (KTORY.isEmpty()) for (int r = 0; r < RODZAJE.length; r++) for (String n : RODZAJE[r].rzeczy) BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(n)).ifPresent(dodaj(r));
        return KTORY.get(i);
    }
    private static java.util.function.Consumer<Item> dodaj(int r) { return i -> KTORY.put(i, r); }
    /** Po każdej zmianie w menu i po zmianie paczek. W trakcie gry zostaje jedno zajrzenie do małej tablicy. */
    public static void odswiez() {
        nowePaczki = false;
        Obrona.odswiez();
        PODMIANA.clear();
        for (Bron b : W_RECE.values()) if (b != null) b.zwolnij();
        W_RECE.clear();
        ktory(null);
        if (Minecraft.getInstance().getResourceManager() != null) for (Map.Entry<Item, Integer> e : KTORY.entrySet())
            if (Paczki.rzecz(e.getKey())) continue;
            else if (wzor(e.getValue()) != null) PODMIANA.put(e.getKey(), Styl.id("wz/" + wzor(e.getValue()).id));
            else if (zmieniony(e.getValue()) && !Paczki.model(e.getKey())) PODMIANA.put(e.getKey(), Styl.id("kol/" + BuiltInRegistries.ITEM.getKey(e.getKey()).getPath()));
        PODMIANA.remove(net.minecraft.world.item.Items.SHIELD); PODMIANA.remove(net.minecraft.world.item.Items.RESPAWN_ANCHOR);
        if (Moduly.TARCZA.wl && !Paczki.tarcza()) PODMIANA.put(net.minecraft.world.item.Items.SHIELD, Styl.id("tarcza"));
        if (Obrona.zmienionaKotwica()) PODMIANA.put(net.minecraft.world.item.Items.RESPAWN_ANCHOR, Styl.id("kotwica/" + Obrona.KOTWICE[Moduly.KOTWICA_WZOR.v]));
        jest = !PODMIANA.isEmpty();
    }
    static boolean odSerwera(ItemStack s) { return Moduly.BRON_SERWER.v && (s.has(DataComponents.CUSTOM_MODEL_DATA) || !java.util.Objects.equals(s.get(DataComponents.ITEM_MODEL), s.getItem().components().get(DataComponents.ITEM_MODEL))); }
    /** Na ziemi użyj wyglądu z paska. Nie zmieniaj przedmiotów w ramkach ani w rękach innych graczy. */
    public static Identifier wyglad(Identifier z, ItemStack s, ItemDisplayContext gdzie, ItemOwner czyje) {
        if (nowePaczki) odswiez();
        if (!jest) return z;
        Identifier n = PODMIANA.get(s.getItem());
        if (n == null || odSerwera(s) || Obrona.zostaw(s)) return z;
        if (swoj || gdzie == ItemDisplayContext.GUI || gdzie == ItemDisplayContext.GROUND || gdzie.firstPerson()) return n;
        return czyje != null && czyje.asLivingEntity() == Minecraft.getInstance().player && czyje.asLivingEntity() != null ? n : z;
    }
    /** Wielkość rzeczy w ręce. Dużych broni nie dotyczy. */
    public static float skala(ItemStack s) {
        if (!Moduly.KOLORKI.wl || Moduly.KOL_ROZM.v == 100 || s.isEmpty() || ktory(s.getItem()) == null) return 1;
        Bron b = Zbrojownia.ktora(s);
        return b != null && !b.mini ? 1 : Moduly.KOL_ROZM.f() / 100;
    }

    /** Rzeczy bez rękojeści gra trzyma tak nisko, że pół obrazka ucieka pod ekran. Tu wchodzą wyżej i bardziej przodem. */
    public static float wyzej(ItemStack s) {
        if (!Moduly.KOLORKI.wl || Moduly.KOL_WYS.v == 0 || s.isEmpty()) return 0;
        Integer r = ktory(s.getItem());
        return r == null || r <= LUK ? 0 : Moduly.KOL_WYS.f() / 100;
    }

    /** Kolor rodzaju rzeczy dla modelu z gry. */
    public record Barwa(int kat) implements ItemTintSource {
        public static final MapCodec<Barwa> KODEK = Codec.INT.fieldOf("kat").xmap(Barwa::new, Barwa::kat);
        @Override public int calculate(ItemStack s, ClientLevel l, LivingEntity e) { if (kat >= 100) return (kat == 100 ? Moduly.KOTWICA_KAMIEN : Moduly.KOTWICA_LADUNEK).kolor() | 0xFF000000; return rgb(kat) | 0xFF000000; }
        @Override public MapCodec<Barwa> type() { return KODEK; }
    }

    // ------------------------------------------------------------------ który punkt barwić
    private static float nasycenie(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, m = Math.max(r, Math.max(g, b)); return m == 0 ? 0 : (m - Math.min(r, Math.min(g, b))) / (float) m; }
    private static float odcien(int c) { return java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null)[0] * 360; }
    /** Trzonek z gry ma zawsze te same proporcje brązu. */
    private static boolean patyk(int c) { float r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return r > 0 && r < 170 && g / r > .66f && g / r < .84f && b / r > .16f && b / r < .44f; }
    private static float jasnosc(int c) { return (c >> 16 & 255) * .30f + (c >> 8 & 255) * .59f + (c & 255) * .11f; }
    /** Trzonek to te punkty, które w każdym materiale wyglądają tak samo. Liczone z paczki, której używa gracz. */
    private static final Map<String, boolean[]> TRZONKI = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean[] trzonek(ResourceManager rm, String tekstura, int ile) {
        int k = tekstura.indexOf('_');
        if (k < 0) return new boolean[0];
        boolean[] t = TRZONKI.computeIfAbsent(tekstura.substring(k), co -> {
            java.util.List<int[]> l = new java.util.ArrayList<>();
            for (String m : new String[] {"stone", "copper", "golden", "iron", "diamond"}) try (InputStream s = rm.open(Identifier.withDefaultNamespace("textures/item/" + m + co + ".png")); NativeImage o = NativeImage.read(s)) {
                int[] p = o.getPixels();
                if (l.isEmpty() || l.get(0).length == p.length) l.add(p);
            } catch (IOException e) { }
            if (l.size() < 3) return new boolean[0];
            boolean[] w = new boolean[l.get(0).length];
            for (int i = 0; i < w.length; i++) { int n = 0; for (int a = 0; a < l.size(); a++) for (int b = 0; b < a; b++) if (podobne(l.get(a)[i], l.get(b)[i])) n++; w[i] = n >= 3; }
            return w;
        });
        return t.length == ile ? t : new boolean[0];
    }
    private static boolean podobne(int a, int b) { return a >>> 24 > 16 && b >>> 24 > 16 && Math.abs((a >> 16 & 255) - (b >> 16 & 255)) < 12 && Math.abs((a >> 8 & 255) - (b >> 8 & 255)) < 12 && Math.abs((a & 255) - (b & 255)) < 12; }
    private static boolean[] maska(ResourceManager rm, String tekstura, int[] p, int w, int h, Co co) {
        boolean[] m = new boolean[p.length], trz = co == Co.BEZ_PATYKA ? trzonek(rm, tekstura, p.length) : null;
        if (trz != null && trz.length > 0) { for (int i = 0; i < p.length; i++) m[i] = p[i] >>> 24 >= 16 && !trz[i]; return m; }
        int ile = 0, pelne = 0;
        for (int i = 0; i < p.length; i++) {
            if (p[i] >>> 24 < 16) continue;
            int y = i / w % w; pelne++;
            float o = odcien(p[i]), n = nasycenie(p[i]);
            m[i] = switch (co) {
                case BEZ_PATYKA -> !patyk(p[i]);
                case DREWNO -> n > .35f && o > 15 && o < 52;
                case BEZ_OGONKA -> !(y < w * .38f && patyk(p[i])) && !(o > 75 && o < 170 && n > .3f);
                case BEZ_ZIELENI -> !(o > 75 && o < 175 && n > .3f);
                case NASYCONE -> n > .35f && !(y < w * .32f);
                case WSZYSTKO -> true;
            };
            if (m[i]) ile++;
        }
        // drewniane narzędzie jest całe w kolorze trzonka
        if (ile < pelne * .3f) for (int i = 0; i < p.length; i++) m[i] = p[i] >>> 24 >= 16 && (co != Co.BEZ_PATYKA || i % w + w - 1 - i / w % w >= w * (co == Co.BEZ_PATYKA ? .95f : 0));
        return m;
    }
    /** Jasność punktu od 0 do 1 w obrębie barwionej części: cienie i odblaski tekstury zostają na swoich miejscach. */
    private static float[] jasnosci(int[] p, boolean[] m) {
        float a = 255, b = 0;
        for (int i = 0; i < p.length; i++) if (m[i]) { a = Math.min(a, jasnosc(p[i])); b = Math.max(b, jasnosc(p[i])); }
        float[] t = new float[p.length];
        for (int i = 0; i < p.length; i++) if (m[i]) t[i] = b - a < 8 ? .6f : (jasnosc(p[i]) - a) / (b - a);
        return t;
    }
    static final float PROG = .62f;
    private static int podklad(float t) { return Math.round(255 * (.16f + .84f * Math.min(1, t / PROG))); }
    private static int odblask(float t) { return Math.round(255 * .5f * Math.max(0, (t - PROG) / (1 - PROG))); }

    // ------------------------------------------------------------------ obrazki dla atlasu gry
    /** Z każdej tekstury robi dwie: część do pokolorowania i resztę z odblaskami. Bierze ją z tej paczki, której używa gracz. */
    public record Zrodlo() implements SpriteSource {
        public static final MapCodec<Zrodlo> KODEK = MapCodec.unit(new Zrodlo());
        @Override public void run(ResourceManager m, Output o) {
            nowePaczki = true;
            TRZONKI.clear();
            for (Rodzaj r : RODZAJE) for (String t : r.tekstury) {
                Optional<Resource> z = m.getResource(Identifier.withDefaultNamespace("textures/item/" + t + ".png"));
                if (z.isEmpty()) continue;
                for (boolean barwna : new boolean[] {true, false}) { Identifier id = Styl.id("item/kol/" + t + (barwna ? "_b" : "_r")); o.add(id, l -> warstwa(m, t, id, z.get(), r.co, barwna)); }
            }
        }
        @Override public MapCodec<Zrodlo> codec() { return KODEK; }
    }
    private static SpriteContents warstwa(ResourceManager rm, String tekstura, Identifier id, Resource z, Co co, boolean barwna) {
        try (InputStream s = z.open()) {
            var d = z.metadata();
            Optional<AnimationMetadataSection> a = d.getSection(AnimationMetadataSection.TYPE);
            NativeImage o = NativeImage.read(s);
            int w = o.getWidth(), h = o.getHeight();
            int[] p = new int[w * h];
            for (int i = 0; i < p.length; i++) p[i] = o.getPixel(i % w, i / w);
            boolean[] m = maska(rm, tekstura, p, w, h, co);
            float[] t = jasnosci(p, m);
            for (int i = 0; i < p.length; i++) {
                int al = p[i] & 0xFF000000;
                o.setPixel(i % w, i / w, barwna ? m[i] ? al | podklad(t[i]) * 0x10101 : 0 : m[i] ? odblask(t[i]) << 24 | 0xFFFFFF : p[i]);
            }
            return new SpriteContents(id, a.map(x -> x.calculateFrameSize(w, h)).orElse(new FrameSize(w, h)), o, a, List.of(), d.getSection(TextureMetadataSection.TYPE));
        } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("licho").warn("Nie da się pokolorować {}", id, e); return null; }
    }

    // ------------------------------------------------------------------ na ekranach
    private static void obrazek(net.minecraft.client.gui.GuiGraphics g, Identifier id, int x, int y, int b, int k) {
        TextureAtlas a = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, a.getSprite(id), x, y, b, b, k);
    }
    public static void rysujWzor(net.minecraft.client.gui.GuiGraphics g, int rodzaj, int nr, int x, int y, int b) { if (nr == 0) rysuj(g, rodzaj, Moduly.KOL[rodzaj].v, x, y, b); else obrazek(g, Styl.id("item/wz/" + WZORY[rodzaj][nr - 1].id), x, y, b, -1); }
    /** Rzecz w podanym kolorze, narysowana tak samo, jak będzie wyglądała w pasku. */
    public static void rysuj(net.minecraft.client.gui.GuiGraphics g, int rodzaj, int barwa, int x, int y, int b) {
        String t = RODZAJE[rodzaj].pokaz;
        if (barwa == 0) { obrazek(g, Identifier.withDefaultNamespace("item/" + t), x, y, b, -1); return; }
        obrazek(g, Styl.id("item/kol/" + t + "_b"), x, y, b, barwa < 0 ? barwa : rgb(barwa, Moduly.KOL_WLASNE[rodzaj]) | 0xFF000000); obrazek(g, Styl.id("item/kol/" + t + "_r"), x, y, b, -1);
    }

    // ------------------------------------------------------------------ rzecz w ręce z poświatą
    private static Ruch.Zestaw zMiecza, zGry;
    private static int zKtory = -1;
    private static final float[] POZA = {.6306f, -.631f, -.762f, -20, 0, -90};
    private static final float SKALA = .01417f;
    private static final float[] CHWYT = {.040f, .0215f, 0, .040f, -6, 6};
    private static final String[] RUCHY = {"", "szabla", "katana", "licho", "rapier", "sztylet", "kosa"};
    private static Ruch.Zestaw zestaw(boolean miecz) {
        int k = miecz && Moduly.BRON.wl ? Moduly.MINI_RUCH.v : 0;
        if (k == 0) { if (zGry == null) zGry = new Ruch.Zestaw(null, SKALA, CHWYT, POZA); return zGry; }
        if (k != zKtory) { zKtory = k; zMiecza = new Ruch.Zestaw(Bron.WSZYSTKIE[Bron.ktora(RUCHY[k])].ruchy, SKALA, CHWYT, POZA); }
        return zMiecza;
    }
    /** Rzecz rysowana z poświatą albo null, gdy ma ją narysować gra. */
    static Bron wRece(Item i) {
        if (nowePaczki) odswiez();
        Bron b = W_RECE.get(i);
        if (b != null || W_RECE.containsKey(i)) return b;
        Integer r = ktory(i);
        String n = BuiltInRegistries.ITEM.getKey(i).getPath(), t = n.equals("enchanted_golden_apple") ? "golden_apple" : n;
        boolean obca = Paczki.rzecz(i);
        if (r != null && !obca && wzor(r) != null) b = Bron.zeWzoru(wzor(r), r, zestaw(false));
        else if (r != null && !n.equals("crossbow") && !Paczki.model(i) && !rusza(t)) b = new Bron(t, r, zestaw(r == MIECZ), !obca && zmieniony(r));
        W_RECE.put(i, b);
        return b;
    }
    private static boolean rusza(String t) {
        Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(Identifier.withDefaultNamespace("textures/item/" + t + ".png"));
        try { return r.isEmpty() || r.get().metadata().getSection(AnimationMetadataSection.TYPE).isPresent(); } catch (IOException e) { return true; }
    }

    /** Punkty obrazka: które są barwione, a które świecą. Wiersz zero jest na górze. */
    static final class Obraz {
        final int n;
        final int[] p;
        final boolean[] barwione, ostrze;
        /** Kolor, którym obrazek świeci, gdy nikt go nie przemalował. */
        final int swiatlo;
        Obraz(String tekstura, int rodzaj, boolean barwa) throws IOException {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            boolean[] cala, mala;
            if (tekstura.startsWith("wz/")) {
                int kr = tekstura.indexOf('#'), y0 = 16 * Integer.parseInt(tekstura.substring(kr + 1));
                n = 16; p = new int[256]; barwione = new boolean[256];
                try (InputStream s = rm.open(Styl.id("textures/item/" + tekstura.substring(0, kr) + ".png")); NativeImage o = NativeImage.read(s)) {
                    for (int i = 0; i < 256; i++) { int c = o.getPixel(i % 16, y0 + i / 16); p[i] = c >>> 24 < 60 ? 0 : c | 0xFF000000; barwione[i] = p[i] != 0; }
                }
                ostrze = barwione.clone(); swiatlo = swiatlo();
                return;
            }
            try (InputStream s = rm.open(Identifier.withDefaultNamespace("textures/item/" + tekstura + ".png")); NativeImage o = NativeImage.read(s)) {
                int w = o.getWidth();
                n = w <= 16 ? 16 : w <= 32 ? 32 : 64;
                p = new int[n * n]; mala = new boolean[n * n];
                int[] duzy = o.getPixels();
                cala = maska(rm, tekstura, duzy, w, o.getHeight(), RODZAJE[rodzaj].co);
                for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int i = y * w / n * w + x * w / n, c = duzy[i]; p[y * n + x] = (c >>> 24) < 100 ? 0 : c | 0xFF000000; mala[y * n + x] = cala[i] && p[y * n + x] != 0; }
            }
            if (java.util.Arrays.stream(p).allMatch(c -> c == 0)) throw new IOException("pusty obrazek");
            barwione = mala;
            ostrze = barwione.clone();
            // świeci samo ostrze, bez jelca
            if (rodzaj == MIECZ) for (int i = 0; i < p.length; i++) ostrze[i] &= i % n + n - 1 - i / n >= n * .72f;
            swiatlo = swiatlo();
            if (barwa) { float[] t = jasnosci(p, barwione); for (int i = 0; i < p.length; i++) if (barwione[i]) p[i] = 0xFF000000 | Math.round(t[i] * 255) * 0x10101; }
        }
        private int swiatlo() {
            float r = 0, g = 0, b = 0;
            for (int i = 0; i < p.length; i++) if (ostrze[i]) {
                float x = (p[i] >> 16 & 255) / 255f, y = (p[i] >> 8 & 255) / 255f, z = (p[i] & 255) / 255f, mx = Math.max(x, Math.max(y, z)), zyw = mx - Math.min(x, Math.min(y, z)), k = zyw * zyw * mx + .002f * mx;
                r += x * k; g += y * k; b += z * k;
            }
            float m = Math.max(.001f, Math.max(r, Math.max(g, b)));
            return Math.round(r / m * 255) << 16 | Math.round(g / m * 255) << 8 | Math.round(b / m * 255);
        }
        int jasny(int i) { return podklad((p[i] & 255) / 255f) * 0x10101 | 0xFF000000; }
        boolean jest(int x, int y) { return x >= 0 && y >= 0 && x < n && y < n && p[y * n + x] != 0; }
        /** 0: nic, 1: środek, 2: obrys. */
        int swieci(int x, int y) {
            if (!ostrze[y * n + x] || p[y * n + x] == 0) return 0;
            return jest(x - 1, y) && jest(x + 1, y) && jest(x, y - 1) && jest(x, y + 1) ? 1 : 2;
        }
        /** Rogi punktu w centymetrach, dłoń w zerze: skos obrazka staje się osią ostrza. */
        float mx(float x, float y) { return (x - (n - y)) * bok() / 1.41421f; }
        float my(float x, float y) { return (x + (n - y)) * bok() / 1.41421f - DLON; }
        float bok() { return 48f / n; }
    }
    static final float DLON = 10.6f;
}
