package pl.licho.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.GameType;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.Zegar;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Celownik, inny do każdej broni, ładowanie ciosu i znak trafienia, zawsze równo na środku ekranu. */
public final class Celownik {
    private static final Rys R = new Rys();
    private static final String[] PROSTE = {"Oko", "Krzyż", "Kropka", "Koło", "Same rogi", "T"};
    private static final String[][] RYSUNKI = {
        {"", "...XXXXXX...", ".XX......XX.", "X....XX....X", "X....XX....X", ".XX......XX.", "...XXXXXX..."},
        {"Krzyż z grotami", ".....#.....", "....###....", ".....#.....", "...........", ".#.......#.", "##...#...##", ".#.......#.", "...........", ".....#.....", "....###....", ".....#....."},
        {"Cienki krzyż", ".....#.....", ".....#.....", ".....#.....", ".....#.....", ".....#.....", "###########", ".....#.....", ".....#.....", ".....#.....", ".....#.....", ".....#....."},
        {"Krzyżyk", "#.......#", ".#.....#.", "..#...#..", ".........", "....#....", ".........", "..#...#..", ".#.....#.", "#.......#"},
        {"Kwadrat", "#########", "#.......#", "#.......#", "#.......#", "#...#...#", "#.......#", "#.......#", "#.......#", "#########"},
        {"Romb", "....#....", "...#.#...", "..#...#..", ".#.....#.", "#...#...#", ".#.....#.", "..#...#..", "...#.#...", "....#...."},
        {"Trójkąt", "......#......", ".....#.#.....", "....#...#....", "...#.....#...", "..#...#...#..", ".#.........#.", "#############"},
        {"Nawiasy", "..#.....#..", ".#.......#.", "#.........#", "#.........#", "#....#....#", "#.........#", "#.........#", ".#.......#.", "..#.....#.."},
        {"Strzałki do środka", "#.......#", "##.....##", ".##...##.", ".........", "....#....", ".........", ".##...##.", "##.....##", "#.......#"},
        {"Daszek", "....#....", "...###...", "..##.##..", ".##...##.", "##.....##"},
        {"Pierścień", "...#####...", "..#.....#..", ".#.......#.", "#.........#", "#.........#", "#....#....#", "#.........#", "#.........#", ".#.......#.", "..#.....#..", "...#####..."},
        {"Muszka łuku", "#.........#", "#.........#", "#.........#", "#....#....#", ".#...#...#.", "..##.#.##..", "....###....", ".....#.....", ".....#.....", "....###....", ".....#.....", ".....#.....", "....###...."},
        {"Shuriken", "....##...", "....##...", "....#....", "##..#....", "####.####", "....#..##", "....#....", "...##....", "...##...."},
        {"Pazury", "..#...#...#", "..#...#...#", ".##..##..##", ".#...#...#.", ".#...#...#.", ".#...#...#.", "##..##..##.", "#...#...#..", "#...#...#.."},
        {"Skrzyżowane ostrza", "##.......##", "###.....###", ".###...###.", "..##...##..", "...........", ".....#.....", "...........", "..##...##..", "#.##...##.#", ".##.....##.", "#.#.....#.#"},
        {"Topór", "...##...", "..####..", ".#####..", ".####.#.", "..##..#.", ".......#", "........"},
        {"Buława", "..#.#..", ".#####.", "##...##", ".#.#.#.", "##...##", ".#####.", "..#.#.."},
        {"Kryształ", "....#....", "...#.#...", "..#.#.#..", ".#.#.#.#.", "#.#.#.#.#", ".#.#.#.#.", "..#.#.#..", "...#.#...", "....#...."},
        {"Kotwica", "....###....", "....#.#....", "....###....", "..#######..", ".....#.....", "#....#....#", "##...#...##", ".#...#...#.", "..##.#.##..", "....###...."},
        {"Mikstura", "...###...", "....#....", "...#.#...", "..#...#..", ".#.....#.", ".#..#..#.", ".#.....#.", "..#...#..", "...###..."},
        {"Serce", ".##...##.", "#..#.#..#", "#...#...#", "#...#...#", ".#.....#.", "..#...#..", "...#.#...", "....#...."},
        {"Czaszka", "..#####..", ".#.....#.", "#.......#", "#.##.##.#", "#.##.##.#", "#...#...#", ".#.....#.", "..#.#.#..", "..#####.."},
        {"Rogi Licha", "#.........#", "#.........#", "##.......##", ".#..###..#.", "..##...##..", "..#..#..#..", "..#..#..#..", "..##...##..", "....###...."},
        {"Gwiazda", "....#....", "....#....", "...#.#...", "...#.#...", "###...###", "...#.#...", "...#.#...", "....#....", "....#...."},
        {"Śnieżynka", ".....#.....", ".#..###..#.", "..#..#..#..", "...#.#.#...", ".#..###..#.", "###########", ".#..###..#.", "...#.#.#...", "..#..#..#..", ".#..###..#.", ".....#....."},
        {"Błyskawica", "...###.", "..###..", ".###...", ".#####.", "...##..", "..##...", "..#....", ".#....."},
        {"Dwie kreski", "#...#...#", "#.......#", "#.......#", "#.......#", "#...#...#", "#.......#", "#.......#", "#.......#", "#...#...#"},
        {"Trzy kropki", "....#....", ".........", ".........", ".........", "....#....", ".........", "#.......#"}};
    /** Na rysunek: szerokość, wysokość i poziome biegi (x, y, długość). */
    private static final int[][] BIEGI = new int[RYSUNKI.length][];
    public static final int WLASNE = 3, BOK = 17, PIERWSZY = PROSTE.length + RYSUNKI.length - 1;
    public static final String[] STYLE = new String[PIERWSZY + WLASNE], DO_BRONI = new String[STYLE.length + 1];
    static {
        System.arraycopy(PROSTE, 0, STYLE, 0, PROSTE.length);
        for (int i = 0; i < RYSUNKI.length; i++) {
            BIEGI[i] = Obrazki.znak(i == 0 ? 'X' : '#', java.util.Arrays.copyOfRange(RYSUNKI[i], 1, RYSUNKI[i].length));
            if (i > 0) STYLE[PROSTE.length + i - 1] = RYSUNKI[i][0];
        }
        for (int i = 0; i < WLASNE; i++) STYLE[PIERWSZY + i] = "Własny " + (i + 1);
        DO_BRONI[0] = "Jak zwykły";
        System.arraycopy(STYLE, 0, DO_BRONI, 1, STYLE.length);
    }
    /** Styl złożony z kresek, który ma długość i przerwę. */
    public static boolean kreski(int styl) { return styl == 1 || styl == 3 || styl == 4 || styl == 5; }
    private Celownik() { }

    // ------------------------------------------------------------------ własne rysunki
    /** Rysunek zapisany jest tekstem: 17 wierszy po 4 znaki, każdy znak to 5 kratek. Ten sam tekst idzie do schowka. */
    private static final String ZNAKI = "0123456789abcdefghijklmnopqrstuv";
    private static final String[] BYLO = new String[WLASNE];
    private static final int[][] SWOJE = new int[WLASNE][];
    public static int[] czytaj(String s) {
        int[] w = new int[BOK];
        if (s.length() == BOK * 4) for (int i = 0; i < BOK * 4; i++) w[i / 4] = w[i / 4] << 5 | Math.max(0, ZNAKI.indexOf(s.charAt(i)));
        for (int i = 0; i < BOK; i++) w[i] &= (1 << BOK) - 1;
        return w;
    }
    public static String pisz(int[] w) { StringBuilder b = new StringBuilder(); for (int v : w) for (int i = 15; i >= 0; i -= 5) b.append(ZNAKI.charAt(v >> i & 31)); return b.toString(); }
    /** Kod od kolegi. Null, gdy to nie jest rysunek celownika. */
    public static String kod(String s) {
        s = s == null ? "" : s.trim();
        if (!s.startsWith("licho-celownik:")) return null;
        s = s.substring(15);
        return s.length() == BOK * 4 && s.chars().allMatch(c -> ZNAKI.indexOf(c) >= 0) ? pisz(czytaj(s)) : null;
    }
    private static int[] swoj(int i) {
        String s = Moduly.CEL_WLASNY[i].v;
        if (s != BYLO[i]) {
            int[] w = czytaj(s);
            String[] t = new String[BOK];
            for (int y = 0; y < BOK; y++) { StringBuilder b = new StringBuilder(); for (int x = 0; x < BOK; x++) b.append((w[y] >> x & 1) != 0 ? '#' : '.'); t[y] = b.toString(); }
            SWOJE[i] = Obrazki.znak('#', t); BYLO[i] = s;
        }
        return SWOJE[i];
    }
    /** Dowolny styl przeniesiony na kratkę, żeby dało się go przerobić. */
    public static String naKratke(int styl) {
        int g = Math.max(1, Moduly.CEL_GRUB.i());
        zbieraj = new int[BOK];
        ksztalt(null, styl, 1, Math.max(1, Math.round(Moduly.CEL_DL.f() / g)), Math.round(Moduly.CEL_PRZERWA.f() / g), 0, 0);
        int[] w = zbieraj;
        zbieraj = null;
        return pisz(w);
    }
    private static int[] zbieraj;
    /** Mały obrazek stylu do menu, zawsze tej samej wielkości. */
    public static void miniatura(Rys r, int styl, int kolor) { ksztalt(r, styl, 2, 6, 3, 0, kolor); }

    // ------------------------------------------------------------------ w grze
    private static float rozchyl, obrot;
    private static long klatka;
    /** Celownik do tego, co trzymasz. */
    private static int styl(ItemStack s) {
        if (Moduly.CEL_BRONIE.wl) {
            Opcja.Wybor w = s.is(ItemTags.SWORDS) ? Moduly.CB_MIECZ : s.is(ItemTags.AXES) ? Moduly.CB_TOPOR : s.is(Items.MACE) || s.is(Items.WIND_CHARGE) ? Moduly.CB_MACE
                : s.getItem() instanceof ProjectileWeaponItem || s.is(Items.TRIDENT) ? Moduly.CB_LUK : s.is(Items.END_CRYSTAL) || s.is(Items.OBSIDIAN) ? Moduly.CB_KRYSZT : s.is(Items.RESPAWN_ANCHOR) || s.is(Items.GLOWSTONE) ? Moduly.CB_KOTW
                : s.is(Items.ENDER_PEARL) ? Moduly.CB_PERLA : s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION) ? Moduly.CB_MIKST : null;
            if (w != null && w.v > 0) return w.v - 1;
        }
        return Moduly.CEL_STYL.v;
    }
    static void wGrze(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() && !Moduly.CEL_F5.v) return;
        if (mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SPECTATOR && mc.crosshairPickEntity == null) return;
        if (mc.screen instanceof pl.licho.gui.Menu || mc.getDebugOverlay().showDebugScreen() && !mc.showOnlyReducedInfo()) return;
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        R.start(g, Hud.baza(), W / 2, H / 2);
        LocalPlayer p = mc.player;
        float czesc = d.getGameTimeDeltaPartialTick(false), a = p.getAttackStrengthScale(czesc);
        long t = Zegar.ms();
        float dt = Math.clamp((t - klatka) / 1000f, 0, .1f), od = (t - Walka.czasTrafienia) / 1000f;
        klatka = t;
        ItemStack s = p.getMainHandItem();
        boolean istota = Moduly.CEL_ISTOTA_WL.v && mc.crosshairPickEntity instanceof LivingEntity l && l.isAlive() && !l.isInvisibleTo(p);
        int k = istota ? Moduly.CEL_KOL_ISTOTA.kolor() : Moduly.CEL_KOL.kolor();
        int ruch = Moduly.CEL_RUCH.v;
        float cel = ruch == 1 ? (1 - a) * 9 : ruch == 2 ? Math.min(10, (float) p.getDeltaMovement().horizontalDistance() * 34 + (p.onGround() ? 0 : 3)) : 0;
        rozchyl += (cel - rozchyl) * Math.min(1, dt * 18);
        float zoom = ruch == 3 && od >= 0 && od < .22f ? 1 + .45f * (float) Math.sin(od / .22f * Math.PI) : 1;
        obrot = ruch == 4 && od >= 0 && od < .32f ? (1 - (1 - od / .32f) * (1 - od / .32f)) * 90 : 0;
        boolean przekszt = zoom != 1 || obrot != 0;
        if (przekszt) { g.pose().pushMatrix(); g.pose().scale(zoom, zoom); g.pose().rotate(obrot * Mth.DEG_TO_RAD); }
        rysuj(R, styl(s), k, Math.round(rozchyl));
        if (przekszt) g.pose().popMatrix();
        if (Moduly.CEL_ATAK.v && a < 1) ladowanie(a);
        if (Moduly.WSKAZ.wl) Wskazniki.rysuj(R, p, s, czesc, a, t);
        R.koniec();
    }
    private static final int TLO = 0xA014110A;
    private static void ladowanie(float a) {
        switch (Moduly.CEL_ATAK_JAK.v) {
            case 1 -> luk(R, 25, 4, 0, 1, a, Styl.akcent);
            case 2 -> { int h = Math.round(30 * a); for (int b = -1; b <= 1; b += 2) { R.prost(b * 26 - 2, -15, 4, 30, TLO); R.prost(b * 26 - 2, 15 - h, 4, h, Styl.akcent); } }
            case 3 -> { int o = Math.round(20 + 16 * (1 - a)); for (int b = -1; b <= 1; b += 2) { R.prost(b * o - 1, -5, 3, 11, Styl.akcent); R.prost(b * o - (b < 0 ? -2 : 3), -5, 4, 3, Styl.akcent); R.prost(b * o - (b < 0 ? -2 : 3), 3, 4, 3, Styl.akcent); } }
            case 4 -> { for (int i = 0; i < 5; i++) R.prost(-17 + i * 7, 22, 6, 5, a * 5 >= i + 1 ? Styl.akcent : TLO); }
            default -> { R.prost(-15, 22, 30, 4, TLO); R.prost(-15, 22, Math.round(30 * a), 4, Styl.akcent); }
        }
    }
    /** Kawałek pierścienia od góry zgodnie z zegarem. Składa się z krótkich, obróconych kresek. */
    static void luk(Rys r, float prom, int gr, float od, float pelny, float ile, int k) {
        int n = Math.max(12, Math.round(prom * 1.6f * pelny));
        float dl = (float) (2 * Math.PI * prom * pelny / n) + .6f;
        for (int i = 0; i < n; i++) {
            float u = (i + .5f) / n;
            r.g.pose().pushMatrix(); r.g.pose().rotate((od + u * pelny) * Mth.TWO_PI); r.g.pose().translate(-dl / 2, -prom); r.g.pose().scale(dl / 8, 1);
            r.g.fill(0, 0, 8, gr, u <= ile ? k : TLO);
            r.g.pose().popMatrix();
        }
    }

    private static boolean odwroc;
    private static void p(Rys r, int x, int y, int w, int h, int k) {
        if (w <= 0 || h <= 0) return;
        if (zbieraj != null) { for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) if (Math.abs(i) <= BOK / 2 && Math.abs(j) <= BOK / 2) zbieraj[j + BOK / 2] |= 1 << i + BOK / 2; return; }
        if (odwroc) r.g.fill(RenderPipelines.GUI_INVERT, x, y, x + w, y + h, k); else r.g.fill(x, y, x + w, y + h, k);
    }

    /** Rysuje celownik wokół punktu (0,0). */
    public static void rysuj(Rys r, int kolor) { rysuj(r, Moduly.CEL_STYL.v, kolor, 0); }
    public static void rysuj(Rys r, int styl, int kolor, int szerzej) {
        odwroc = Moduly.CEL_ODWROT.v;
        int gr = Moduly.CEL_GRUB.i(), dl = Moduly.CEL_DL.i(), pr = Moduly.CEL_PRZERWA.i() + szerzej;
        if (Moduly.CEL_OBWOD.v && !odwroc) ksztalt(r, styl, gr, dl, pr, 1, 0xC014110A);
        ksztalt(r, styl, gr, dl, pr, 0, kolor);
        odwroc = false;
    }
    private static void ksztalt(Rys r, int styl, int g, int dl, int pr, int o, int k) {
        int a = -g / 2;
        if (styl == 0 || styl >= PROSTE.length) {
            boolean wlasny = styl >= PIERWSZY;
            int i = styl == 0 ? 0 : styl - PROSTE.length + 1, px = Math.max(1, g);
            int[] b = wlasny ? swoj(styl - PIERWSZY) : BIEGI[i];
            int x = -((wlasny ? BOK : RYSUNKI[i][1].length()) * px) / 2, y = -((wlasny ? BOK : RYSUNKI[i].length - 1) * px) / 2;
            for (int j = 0; j < b.length; j += 3) p(r, x + b[j] * px - o, y + b[j + 1] * px - o, b[j + 2] * px + 2 * o, px + 2 * o, k);
            return;
        }
        switch (styl) {
            case 1, 5 -> {
                p(r, a - pr - dl - o, a - o, dl + 2 * o, g + 2 * o, k); p(r, a + g + pr - o, a - o, dl + 2 * o, g + 2 * o, k);
                if (styl == 1) p(r, a - o, a - pr - dl - o, g + 2 * o, dl + 2 * o, k);
                p(r, a - o, a + g + pr - o, g + 2 * o, dl + 2 * o, k);
            }
            case 2 -> { int d = g + 2; p(r, -d / 2 - o, -d / 2 - o, d + 2 * o, d + 2 * o, k); }
            case 3 -> {
                int prom = dl + pr;
                int kr = Math.max(16, prom * 4);
                int ox = Integer.MIN_VALUE, oy = 0;
                for (int i = 0; i < kr; i++) {
                    double u = Math.PI * 2 * i / kr;
                    int x = (int) Math.round(Math.cos(u) * prom) + a, y = (int) Math.round(Math.sin(u) * prom) + a;
                    if (x == ox && y == oy) continue;
                    ox = x; oy = y;
                    p(r, x - o, y - o, g + 2 * o, g + 2 * o, k);
                }
            }
            case 4 -> {
                int d = pr + dl;
                for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
                    int x = sx < 0 ? -d : d - dl, y = sy < 0 ? -d : d - g;
                    p(r, x - o, y - o, dl + 2 * o, g + 2 * o, k);
                    int x2 = sx < 0 ? -d : d - g, y2 = sy < 0 ? -d + g : d - dl;
                    p(r, x2 - o, y2 - o, g + 2 * o, dl - g + 2 * o, k);
                }
            }
            default -> { }
        }
        if (Moduly.CEL_KROPKA.v && styl != 2) p(r, a - o, a - o, g + 2 * o, g + 2 * o, k);
    }

    /** Krótki znak nad celownikiem. */
    static void trafienie(GuiGraphics g) {
        if (!Moduly.TRAFIENIE.wl) return;
        long teraz = Zegar.ms();
        Minecraft mc = Minecraft.getInstance();
        if (Moduly.TRAF_TARCZA.v && teraz - Walka.czasTarczy < 900) {
            float u = (teraz - Walka.czasTarczy) / 900f;
            R.start(g, Hud.baza(), mc.getWindow().getWidth() / 2, mc.getWindow().getHeight() / 2);
            int k = Styl.alfa(Moduly.TRAF_KRYT.kolor(), u < .6f ? 1 : (1 - u) / .4f), dx = u < .12f ? 0 : 3;
            for (int o = 1; o >= 0; o--) for (int c = 0; c < 2; c++) { int[] b = PEKLA[c]; for (int j = 0; j < b.length; j += 3) R.prost(-11 + b[j] * 2 + (c == 0 ? -dx : dx) - o, -58 + b[j + 1] * 2 + (c == 0 ? 0 : dx) - o, b[j + 2] * 2 + 2 * o, 2 + 2 * o, o == 1 ? Styl.alfa(0xFF14110A, (k >>> 24) / 300f) : k); }
            R.koniec();
        }
        R.start(g, Hud.baza(), mc.getWindow().getWidth() / 2, mc.getWindow().getHeight() / 2);
        znakTrafienia(g, teraz);
        R.koniec();
    }
    /** Znak wokół punktu (0,0). Tak samo w grze i w okienku menu. */
    public static void znakTrafienia(GuiGraphics g, long teraz) {
        float u = (teraz - Walka.czasTrafienia) / (Moduly.TRAF_CZAS.f() * 1000);
        if (u >= 1 || u < 0) return;
        R.g = g;
        int k = Styl.alfa(Walka.krytyk ? Moduly.TRAF_KRYT.kolor() : Moduly.TRAF_KOL.kolor(), u < .5f ? 1 : 2 - 2 * u);
        int n = Moduly.TRAF_ROZM.i(), od = 8 + (u < .15f ? 2 : 0);
        // Najpierw ciemna obwódka, żeby znak było widać także na jasnym błysku.
        int cien = Styl.alfa(0xFF14110A, (k >>> 24) / 255f * .85f);
        znak(g, u, n, od, cien, 1); znak(g, u, n, od, k, 0);
    }
    /** e poszerza każdą kreskę o tyle pikseli z każdej strony. */
    private static void znak(GuiGraphics g, float u, int n, int od, int k, int e) {
        int f = 2 * e;
        switch (Moduly.TRAF_STYL.v) {
            case 1 -> { od += 4; for (int b = 0; b < 4; b++) { g.pose().pushMatrix(); g.pose().rotate(b * Mth.HALF_PI); R.prost(-1 - e, -od - n - e, 3 + f, n + f, k); g.pose().popMatrix(); } }
            case 2 -> { int d = od + 6 + Math.round(6 * u); for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) { R.prost((sx < 0 ? -d : d - n) - e, (sy < 0 ? -d : d - 3) - e, n + f, 3 + f, k); R.prost((sx < 0 ? -d : d - 3) - e, (sy < 0 ? -d + 3 + e : d - n - e), 3 + f, n - 3, k); } }
            case 3 -> luk(R, 12 + n + 9 * u + e, 3 + f, 0, 1, 1, k);
            case 4 -> { for (int i = -1; i <= 1; i++) for (int j = 0; j < 14 + n; j++) if (j < (14 + n) * Math.min(1, u * 5)) R.prost(9 - j + i * 9 - e, -12 + j + Math.abs(i) * 2 - (e > 0 ? 1 : 0), 3 + f, e > 0 && j < 13 + n ? 1 : 2 + f, k); }
            default -> { for (int i = 0; i < n; i++) { int q = od + i, h = e > 0 && i < n - 1 ? 1 : 2 + f; for (int sx = -1; sx <= 1; sx += 2) { int x = (sx < 0 ? -q - 2 : q) - e; R.prost(x, q - e, 2 + f, h, k); R.prost(x, -q - 2 + (e > 0 && i < n - 1 ? 2 : -e), 2 + f, h, k); } } }
        }
    }
    private static final int[][] PEKLA = {Obrazki.biegi("XXXXX......", "XXXXXX.....", "XXXXX......", "XXXX.......", "XXXXX......", "XXXXXX.....", ".XXXX......", ".XXX.......", "..XXX......", "...XX......"),
        Obrazki.biegi(".......XXXX", "........XXX", ".......XXXX", "......XXXXX", ".......XXXX", "........XXX", ".......XXX.", "......XXXX.", "......XXX..", "......XX...")};
}
