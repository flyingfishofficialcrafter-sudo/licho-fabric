package pl.licho.bron;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.licho.Dzwieki;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Bronie rysowane zamiast mieczy. Zmienia się tylko wygląd na ekranie gracza: zasięg, obrażenia i szybkość zostają z gry. */
public final class Zbrojownia {
    private static final Identifier IKONY = Styl.id("textures/bronie_cialo.png"), IKONY_BLASK = Styl.id("textures/bronie_blask.png");
    private static final float RAD = Mth.DEG_TO_RAD, STOP = .034f;
    /** Garda przy blokowaniu mieczem (stare serwery PvP). */
    private static final float[] GARDA = {.16f, -.22f, -.62f, 12, 58, 30};
    /** Barwa stali dla materiału miecza: drewno, kamień, miedź, złoto, żelazo, diament, netheryt. */
    private static final int[] STAL = {0xB08A58, 0x8E9094, 0xE08A5E, 0xF6C945, 0xF2F4F8, 0x8FE8DE, 0x8C90A0};

    /** Menu pokazuje wybraną broń w ręce, nawet gdy gracz nie trzyma miecza. */
    public static boolean podglad;
    /** Broń, na którą najechano w menu: widać ją w ręce, zanim ktoś ją wybierze. */
    public static int przymierz = -1;
    /** Ile zostaje z pełnej wielkości ruchu nagranego w Blenderze. Broń maleje do prawego dolnego rogu, więc środek ekranu jest wolny. */
    public static float zmniejsz = .62f;
    private static final float ROG_X = .82f, ROG_Y = -.59f, ROG_Z = -.72f;
    private static final ItemStack NA_POKAZ = new ItemStack(Items.NETHERITE_SWORD);
    /** W ustawieniach narzędzi podgląd pokazuje kilof. */
    public static int podgladRodzaj = -1;
    private static ItemStack wzorzec() { return podgladRodzaj < 0 ? NA_POKAZ : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(Kolorki.RODZAJE[podgladRodzaj].rzeczy()[Math.min(6, Kolorki.RODZAJE[podgladRodzaj].rzeczy().length - 1)]))); }

    private static float[] POZA = new float[Ruch.ILE], PRZED = new float[Ruch.ILE];
    private static final float[] PROBKA = new float[Ruch.ILE];
    private static Ruch ruch;
    private static boolean cios;
    /** Machnięcie, na które ręka jeszcze nie odpowiedziała. */
    static boolean nowyCios;
    private static long ruchOd, przejscieOd, wyjetaOd, pokazOd, ostatniCios, popKlatka, stopOd;
    private static float przejscieDl, stop, popCzas, garda, szarpniecie, szarpKier;
    private static long szarpOd, trafOd, lsniOd;
    private static float lsni;
    private static Object trzymane;
    private static Bron trzymanaBron;
    private static int losowa, nrCiosu, nrPokazu;
    private static final Vector3f V0 = new Vector3f(), V1 = new Vector3f();
    private static final Matrix4f M = new Matrix4f(), G = new Matrix4f(), C = new Matrix4f();
    private Zbrojownia() { }

    // ------------------------------------------------------------------ co zamieniamy
    /** Czy ten przedmiot ma być naszą bronią. Przedmioty z własnym modelem serwera zostają nietknięte. */
    public static boolean nasza(ItemStack s) { return ktora(s) != null; }
    /** Poza światem gra nie zna jeszcze grup przedmiotów, więc w menu poznajemy je po nazwie. */
    private static boolean miecz(ItemStack s) { return s.is(ItemTags.SWORDS) || nazwa(s, "_sword"); }
    private static boolean siekiera(ItemStack s) { return s.is(ItemTags.AXES) || nazwa(s, "_axe"); }
    private static boolean nazwa(ItemStack s, String k) { return Minecraft.getInstance().level == null && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith(k); }
    /** Co narysować zamiast tej rzeczy: duża broń albo ta sama rzecz z poświatą. Null zostawia to grze. */
    static Bron ktora(ItemStack s) {
        boolean bron = Moduly.BRON.wl, blask = Moduly.KOLORKI.wl && Moduly.KOL_BLASK.v && Moduly.POSW.wl;
        if (!bron && !blask || Bron.WSZYSTKIE.length == 0 || s.isEmpty() || pl.licho.Potoki.BRON.zle) return null;
        boolean miecz = bron && miecz(s);
        if (bron && Moduly.BRON_RODZAJ.v == 0 && (miecz || Moduly.BRON_SIEKIERY.v && siekiera(s))) return Kolorki.odSerwera(s) || pl.licho.Paczki.rzecz(s.getItem()) || Bron.WSZYSTKIE[wybrana()].zepsuta ? null : Bron.WSZYSTKIE[wybrana()];
        if (!miecz && !blask) return null;
        Bron b = Kolorki.wRece(s.getItem());
        return b == null || b.zepsuta || Kolorki.odSerwera(s) ? null : b;
    }
    public static int wybrana() { return podglad && przymierz >= 0 ? przymierz : Mth.clamp(Moduly.BRON_KTORA.v == Moduly.BRON_KTORA.nazwy.length - 1 ? losowa : Moduly.BRON_KTORA.v, 0, Bron.WSZYSTKIE.length - 1); }

    static int material(Item i) {
        if (Bron.MATERIAL.isEmpty()) {
            Item[] m = {Items.WOODEN_SWORD, Items.STONE_SWORD, Items.COPPER_SWORD, Items.GOLDEN_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD}, t = {Items.WOODEN_AXE, Items.STONE_AXE, Items.COPPER_AXE, Items.GOLDEN_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE};
            for (int j = 0; j < 7; j++) { Bron.MATERIAL.put(m[j], j); Bron.MATERIAL.put(t[j], j); }
        }
        return Bron.MATERIAL.getOrDefault(i, 4);
    }
    /** Rząd palety dla broni z pikseli. Miecz Licha ma własny czarno-żółty, dopóki gracz nie wybierze innego. */
    private static int rzad(ItemStack s, int bron) { int v = Moduly.BRON_METAL.v; return v > 0 ? v - 1 : Bron.WSZYSTKIE[bron].id.equals("licho") ? Piksele.LICHO : material(s.getItem()); }
    private static int stal(ItemStack s, Bron b) { return b.mini ? b.barwa ? Kolorki.rgb(b.rodzaj) : -1 : Moduly.BRON_KOLOR.v == 3 ? Moduly.BRON_WLASNY.kolor() : STAL[Moduly.BRON_KOLOR.v == 1 ? 6 : Moduly.BRON_KOLOR.v == 2 ? 4 : material(s.getItem())]; }
    private static int mieszaj(int a, int b, float u) {
        int o = 0xFF;
        for (int i = 16; i >= 0; i -= 8) { int x = a >> i & 255, y = b >> i & 255; o = o << 8 | Math.round(x + (y - x) * u); }
        return o;
    }

    // ------------------------------------------------------------------ sterowanie ruchem
    private static void zacznij(Ruch r, float przejscie) {
        System.arraycopy(POZA, 0, PRZED, 0, Ruch.ILE);
        przejscieOd = ruchOd = pl.licho.Zegar.nano();
        przejscieDl = przejscie; stop = 0; popCzas = -1;
        ruch = r; cios = false;
    }
    /** Klawisz pokazywania broni: dwa różne pokazy na zmianę. */
    public static boolean pokaz() { return pokaz((nrPokazu++ & 1) == 0 ? "pokaz1" : "pokaz2"); }
    public static boolean pokaz(String ktory) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !podglad && !nasza(mc.player.getMainHandItem())) return false;
        Bron b = ktora(nasza(mc.player.getMainHandItem()) ? mc.player.getMainHandItem() : wzorzec());
        if (b == null || b.ruchy.ruch(ktory) == null) return false;
        zacznij(b.ruchy.ruch(ktory), .12f);
        pokazOd = ruchOd;
        return true;
    }
    /** Machnięcie i pokaz w okienku menu, gdzie nie ma gracza. */
    public static void machnij() { nowyCios = true; }
    public static float pokazWOknie(String ktory) {
        Bron b = ktora(wzorzec());
        if (b == null || !b.gotowa() || b.ruchy.ruch(ktory) == null) return 0;
        zacznij(b.ruchy.ruch(ktory), .12f);
        pokazOd = ruchOd;
        return b.ruchy.ruch(ktory).dl / Math.max(.1f, Moduly.RUCHY_TEMPO.f() / 100);
    }
    /** Podgląd zaczyna od wyjęcia broni. */
    public static void odNowa() { film(); Ciecie.wyczysc(); ruch = null; cios = nowyCios = false; stop = szarpniecie = garda = 0; trafOd = lsniOd = ostatniCios = 0; }
    /** Broń w ręce biegnącej postaci. Zwraca false, gdy ma ją narysować gra. */
    public static boolean wDloni(PoseStack p, net.minecraft.client.renderer.MultiBufferSource.BufferSource c) {
        Bron b = Moduly.BRON.wl && Bron.WSZYSTKIE.length > 0 ? ktora(NA_POKAZ) : null;
        if (b == null || b.mini) return false;
        wReku(p, true, false, null, 0, NA_POKAZ, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, (typ, nr, f) -> f.accept(c.getBuffer(typ), p.last()));
        return true;
    }
    public static boolean gotowaWOknie() { Bron b = ktora(wzorzec()); return b == null || b.zepsuta || b.gotowa(); }
    public static ItemStack rzeczWOknie() { return wzorzec(); }
    public static void zabojstwo() { if (Moduly.RUCHY.wl && Moduly.RUCHY_ZABOJ.v && trzymane != null && trzymanaBron != null && trzymanaBron.ruchy.ruch("krotki") != null) zacznij(trzymanaBron.ruchy.ruch("krotki"), .10f); }
    public static void film() { trzymane = null; trzymanaBron = null; }
    public static void wybrano() { Ciecie.wyczysc(); Kolorki.odswiez(); przygotuj(); }
    /** Po zamknięciu menu nie trzymamy w pamięci broni, które tylko oglądano. */
    public static void posprzataj() { for (int i = 0; i < Bron.WSZYSTKIE.length; i++) if (i != wybrana() && i != nastepna) Bron.WSZYSTKIE[i].porzuc(); }
    private static int nastepna;
    private static void losujNastepna() { nastepna = ThreadLocalRandom.current().nextInt(Bron.WSZYSTKIE.length); Bron.WSZYSTKIE[nastepna].przygotuj(); }
    /** Wybrana broń jest gotowa, zanim wejdziesz do świata. */
    public static void przygotuj() {
        if (!Moduly.BRON.wl || Bron.WSZYSTKIE.length == 0) return;
        if (Moduly.BRON_RODZAJ.v == 1) { Bron b = ktora(NA_POKAZ); if (b != null) b.przygotuj(); return; }
        if (Moduly.BRON_KTORA.v == Moduly.BRON_KTORA.nazwy.length - 1) losujNastepna();
        Bron.WSZYSTKIE[wybrana()].przygotuj();
    }

    /** Serwer potwierdził trafienie: ręka na chwilę hamuje, lecą iskry i obraz lekko się przechyla. */
    public static void trafienie(boolean krytyk) {
        if (trzymane == null || Bron.WSZYSTKIE.length == 0 || !Moduly.BRON.wl) return;
        long t = pl.licho.Zegar.nano();
        float kx = (nrCiosu % 3) == 1 ? 1 : (nrCiosu % 3) == 0 ? -.75f : .2f, ky = (nrCiosu % 3) == 1 ? .15f : (nrCiosu % 3) == 0 ? -.6f : -1;
        if (cios && sek(ruchOd) < .3f) { stopOd = t; stop = STOP; }
        if (Moduly.POSW.wl && Moduly.POSW_ISKRY.v) Ciecie.iskry(t, kx, ky, krytyk);
        szarpOd = trafOd = t; szarpniecie = krytyk ? 1.5f : 1; szarpKier = kx > 0 ? 1 : -1;
        Dzwieki.bron(krytyk ? "trafienie_mocne" : "trafienie", .95f + ThreadLocalRandom.current().nextFloat() * .1f, 1);
    }
    /** Przechył obrazu w stopniach. Celownik zostaje na środku, więc celowanie się nie zmienia. */
    public static float przechyl() {
        if (szarpniecie == 0 || Moduly.RUCHY_SZARP.v == 0) return 0;
        float u = sek(szarpOd);
        if (u > .26f) { szarpniecie = 0; return 0; }
        return szarpKier * szarpniecie * Moduly.RUCHY_SZARP.f() / 100 * 1.1f * (float) (Math.exp(-u * 15) * Math.sin(Math.min(1, u / .03f) * Mth.HALF_PI + u * 22));
    }

    private static float sek(long od) { return (pl.licho.Zegar.nano() - od) / 1e9f; }
    private static float gladko(float u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    // ------------------------------------------------------------------ pierwsza osoba
    /** Przygotowuje broń w ręce. Zwraca false, gdy ma ją narysować gra. */
    public static boolean reka(AbstractClientPlayer g, InteractionHand r, float zamach, ItemStack s, float wys, PoseStack p, SubmitNodeCollector c, int swiatlo) {
        if (!Moduly.BRON.wl && !(Moduly.KOLORKI.wl && Moduly.KOL_BLASK.v) || Bron.WSZYSTKIE.length == 0) return false;
        boolean glowna = r == InteractionHand.MAIN_HAND;
        if (glowna) Bron.sprzatnij();
        // Jedzenie, picie i napinanie łuku rysuje gra.
        if (g != null && g.isUsingItem() && g.getUsedItemHand() == r && !s.is(ItemTags.SWORDS)) { Bron u = ktora(s); if (u == null || u.mini) return false; }
        if (!nasza(s)) {
            if (glowna) trzymane = null;
            if (!podglad && g != null || !glowna) return false;
            s = wzorzec();
        }
        if (g != null && g.isAutoSpinAttack()) return false;
        boolean prawa = glowna == ((g == null ? Minecraft.getInstance().options.mainHand().get() : g.getMainArm()) == HumanoidArm.RIGHT), wlasne;
        Bron b = ktora(s);
        if (b == null) return false;
        // Pierwsze wyjęcie: broń dochodzi z tła po kilku klatkach i dopiero wtedy zaczyna się jej ruch.
        if (!b.gotowa() && (pl.licho.Zegar.film == 0 || b.zepsuta)) {
            // Do tego czasu ręka jest pusta. Nigdy nie widać poprzedniej broni.
            return !b.zepsuta;
        }
        long t = pl.licho.Zegar.nano();
        wlasne = Moduly.RUCHY.wl && b.ruchy.ciosy.length > 0;
        float tempo = Moduly.RUCHY_TEMPO.f() / 100, skala = b.ruchy.skala, rozm = b.mini ? 1 : zmniejsz * Moduly.BRON_ROZM.f() / 100;
        if (glowna) {
            Object kto = s.getItem();
            if (kto != trzymane || b != trzymanaBron) {
                if (kto != trzymane && !b.mini && Moduly.BRON_KTORA.v == Moduly.BRON_KTORA.nazwy.length - 1) { losowa = nastepna; losujNastepna(); b = Bron.WSZYSTKIE[wybrana()]; }
                trzymane = kto; trzymanaBron = b; wyjetaOd = t; nowyCios = false;
                zacznij(wlasne && Moduly.RUCHY_WYJMIJ.v ? b.ruchy.ruch("wyjmij") : null, 0);
            }
            if (wlasne && Moduly.RUCHY_CIOS.v == 0 && b.ruchy.ciosy.length > 0) {
                if (nowyCios) {
                    nrCiosu = t - ostatniCios < 1_100_000_000L ? (nrCiosu + 1) % b.ruchy.ciosy.length : 0;
                    ostatniCios = t;
                    zacznij(b.ruchy.ciosy[nrCiosu], .04f);
                    cios = true;
                    if (Moduly.POSW.wl && Moduly.POSW_SMUGA.v) Ciecie.nowa(b, ruch, t, skala, !prawa);
                }
            }
            nowyCios = false;
            float czas = 0;
            if (ruch != null) {
                float prz = stop == 0 ? 0 : Math.min(stop, sek(stopOd));
                if (cios && stop != 0) Ciecie.czekaj(prz);
                czas = (sek(ruchOd) - prz) * (cios ? 1 : tempo);
                for (Ruch.Dzwiek d : ruch.dzwieki) if (d.t() > popCzas && d.t() <= czas) Dzwieki.bron(d.nazwa(), d.wys() * (.97f + ThreadLocalRandom.current().nextFloat() * .06f), d.glos());
                for (float[] l : ruch.blyski) if (l[0] > popCzas && l[0] <= czas) {
                    lsniOd = t; lsni = Math.min(1, l[1]);
                    if (!Moduly.POSW.wl) continue;
                    if (Moduly.POSW_BLYSK.v) Ciecie.gwiazda(t, l[1]);
                    if (Moduly.POSW_ISKRY.v) { ostrze(b, ruch, l[0], skala, V0, V1); if (l[1] >= 1) V0.lerp(V1, .9f); Ciecie.rozbryzg(t, V0, !prawa, l[1] >= 1 ? 16 : 9, l[1] >= 1 ? 1.5f : 1.1f); }
                }
                if (!cios && Moduly.POSW.wl && Moduly.POSW_ISKRY.v && popCzas >= 0) Ciecie.zar(b, ruch, popCzas, czas, skala, !prawa, t);
                popCzas = czas;
                if (czas >= ruch.dl) { ruch = null; cios = false; if (b.mini) { System.arraycopy(POZA, 0, PRZED, 0, Ruch.ILE); przejscieOd = t; przejscieDl = .16f; } }
            }
            if (ruch != null) ruch.wart(czas, POZA); else System.arraycopy(b.ruchy.stoi, 0, POZA, 0, Ruch.ILE);
            float u = przejscieDl <= 0 ? 1 : gladko(sek(przejscieOd) / przejscieDl);
            if (u < 1) for (int i = 0; i < Ruch.ILE; i++) { float d = PRZED[i] - POZA[i]; if (Ruch.KAT[i]) d = Mth.wrapDegrees(d); POZA[i] += d * (1 - u); }
            boolean blok = g != null && g.isUsingItem() && g.getUsedItemHand() == r;
            garda = Mth.clamp(garda + (blok ? 1 : -1) * Math.min(.1f, sek(popKlatka)) / .12f, 0, 1);
            popKlatka = t;
            if (garda > 0) { float v = gladko(garda); for (int i = 0; i < 6; i++) POZA[i] = Mth.lerp(v, POZA[i], GARDA[i]); }
        } else System.arraycopy(b.ruchy.stoi, 0, POZA, 0, Ruch.ILE);

        Kuznia.Kadr k = Kuznia.KADRY[glowna ? 0 : 1];
        p.pushPose();
        // Opuszczanie: pełne przy chowaniu, żadne przy naszym wyjmowaniu i ciosach.
        boolean chowa = glowna && !podglad && g != null && !g.getMainHandItem().is(s.getItem());
        if (chowa || !wlasne || !glowna) p.translate(0, -wys * .7f, 0);
        if (glowna && zamach > 0 && !(wlasne && Moduly.RUCHY_CIOS.v == 0)) zamachGry(p, zamach, prawa ? 1 : -1);
        k.baza.set(RenderSystem.getModelViewMatrix()).mul(p.last().pose());
        p.popPose();
        // Dłoń, ostrze, smuga i iskry idą przez tę samą macierz, więc maleją razem.
        if (rozm != 1) { float bx = prawa ? ROG_X : -ROG_X; k.baza.translate(bx, ROG_Y, ROG_Z).scale(rozm).translate(-bx, -ROG_Y, -ROG_Z); }

        // Spokojny oddech, żeby broń nigdy nie wisiała sztywno.
        float o = (t / 1_000_000L % 1_000_000L) / 1000f;
        POZA[1] += Mth.sin(o * 1.7f) * .0042f; POZA[0] += Mth.sin(o * .85f) * .003f; POZA[4] += Mth.sin(o * 1.1f) * .7f; POZA[3] += Mth.sin(o * 1.7f + .6f) * .6f;
        Poza.dlon(POZA, G);
        Model m = b.model();
        k.model = m;
        for (int i = 0; i < m.czesci.length; i++) {
            czesc(m, m.czesci[i], POZA, C);
            k.czesci[i].set(G).scale(skala).mul(C);
            if (!prawa) k.czesci[i].scaleLocal(-1, 1, 1);
        }
        PlayerSkin sk = g == null ? pl.licho.start.Postac.skin() : g.getSkin();
        k.skora = sk.body().texturePath();
        boolean rekaw = g == null || g.isModelPartShown(prawa ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
        float plasko = Mth.clamp(POZA[Ruch.D + 1], 0, 1);
        Ruch.Zestaw z = b.ruchy;
        boolean waska = sk.model() == PlayerModelType.SLIM;
        float otw = Mth.clamp(POZA[Ruch.D], 0, 2);
        if (!Moduly.BRON_REKA.v || g != null && g.isInvisible() || b.mini || m.piksele) k.dlon = 0;
        else if (!Kuznia.dlonPasuje(k, G, System.identityHashCode(z) * 8 + (waska ? 4 : 0) + (rekaw ? 2 : 0) + (prawa ? 1 : 0), otw, plasko, !prawa)) k.dlon = Dlon.zbuduj(Kuznia.dlonBufor(k), G, z.gx, z.gz, z.bok, z.gx1, otw, plasko, waska, rekaw, !prawa);
        // Odcinek rękojeści: od niego liczy się cień na dłoni.
        czesc(m, m.czesci.length == 1 ? m.czesci[0] : m.czesc("b"), POZA, C);
        M.set(G).scale(skala).mul(C);
        if (!prawa) M.scaleLocal(-1, 1, 1);
        M.transformPosition(z.bok * plasko / z.skala, z.r0, 0, k.r0); M.transformPosition(z.bok * plasko / z.skala, z.r1, 0, k.r1);
        k.gruba = Mth.lerp(plasko, z.gx, z.gx1); k.warstwa = !rekaw ? 0 : prawa ? 1 : 2;
        swiatlo(k, s, b, glowna, swiatlo, t);
        if (m.piksele) {
            Piksele.odswiez();
            k.rzad = rzad(s, wybrana()); k.zaklecie = s.hasFoil() ? 1 : 0;
            float od = sek(wyjetaOd) - .12f, o2 = lsniOd == 0 ? 9 : sek(lsniOd);
            // Jasny pas przelatuje po ostrzu przy wyjęciu, w popisach i co kilka sekund.
            k.pas = !glowna ? -9 : od >= 0 && od < .34f ? od / .34f * 1.3f - .15f : o2 < .30f ? o2 / .30f * 1.3f - .15f : t / 1_000_000L % 9000 < 420 ? t / 1_000_000L % 9000 / 420f * 1.3f - .15f : -9;
        }
        Ciecie.piksele = m.piksele;
        k.smugi = 0;
        if (glowna && Moduly.POSW.wl) {
            float moc = Moduly.POSW_SILA.f() / 100;
            java.nio.ByteBuffer sb = Kuznia.smugiBufor(k);
            k.smugi = Ciecie.dopisz(sb, t, .58f, moc);
            if (ruch != null && !cios && Moduly.POSW_SMUGA.v) k.smugi += Ciecie.wstegi(sb, b, ruch, popCzas, skala, !prawa, moc);
            Model.Czesc o1 = m.czesc("o");
            czesc(m, o1, POZA, C); M.set(G).scale(skala).mul(C);
            M.transformPosition(m.px, m.py, 0, V0); M.transformPosition(m.kx, m.ky, 0, V1);
            k.smugi += Ciecie.gwiazdy(sb, t, V0, V1, !prawa, moc);
        }
        k.jest = true;
        return true;
    }

    /** Położenie i wielkość z ustawień ręki i przedmiotów. bok: 1 prawa strona ekranu, -1 lewa. */
    public static void ustaw(PoseStack p, ItemStack s, boolean glowna, int bok) {
        if (Moduly.REKA.wl && (glowna || Moduly.REKA_DRUGA.v)) {
            float sk = Moduly.REKA_SKALA.f() / 100;
            p.translate(bok * Moduly.REKA_X.f() * .6f, Moduly.REKA_Y.f() * .6f, -Moduly.REKA_Z.f() * .6f);
            p.translate(bok * .56f, -.52f, -.72f);
            p.scale(sk, sk, sk);
            if (Moduly.REKA_OBR.v != 0) p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(bok * Moduly.REKA_OBR.f()));
            p.translate(-bok * .56f, .52f, .72f);
        }
        float mala = Kolorki.skala(s), wyzej = Kolorki.wyzej(s);
        if (mala != 1 || wyzej != 0) {
            p.translate(bok * (.56f - .05f * wyzej), -.52f + .22f * wyzej, -.72f);
            if (wyzej != 0) p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(bok * 34 * wyzej));
            p.scale(mala, mala, mala); p.translate(-bok * .56f, .52f, .72f);
        }
    }
    /** Zamach z gry, liczony wokół dłoni. */
    public static void zamachGry(PoseStack p, float f, int bok) {
        float a = Mth.sin(Mth.sqrt(f) * Mth.PI), b = Mth.sin(f * f * Mth.PI);
        p.translate(bok * -.4f * a, .2f * Mth.sin(Mth.sqrt(f) * Mth.TWO_PI), -.2f * Mth.sin(f * Mth.PI));
        p.translate(bok * .56f, -.52f, -.72f);
        M.identity().rotateY(bok * (45 + b * -20) * RAD).rotateZ(bok * a * -20 * RAD).rotateX(a * -80 * RAD).rotateY(bok * -45 * RAD);
        p.mulPose(M);
        p.translate(bok * -.56f, .52f, .72f);
    }

    private static void czesc(Model b, Model.Czesc cz, float[] v, Matrix4f m) {
        Model.Czesc p = b.czesci.length == 1 ? cz : b.czesc("b");
        Poza.czesc(cz.id, b.czesci.length == 1, p.ox, p.oy, p.oz, cz.ox, cz.oy, cz.oz, v, m);
    }
    /** Gdzie w chwili t jest zawias i koniec wolnej rączki motylka. */
    static void raczka(Bron b, Ruch r, float t, float skala, Vector3f zawias, Vector3f koniec) {
        Model m = b.model();
        Model.Czesc a = m.czesc("a");
        r.wart(t, PROBKA);
        Poza.dlon(PROBKA, M);
        czesc(m, a, PROBKA, C);
        M.scale(skala).mul(C);
        M.transformPosition(a.ox, a.oy, 0, zawias); M.transformPosition(a.ox, a.dol, 0, koniec);
    }
    /** Gdzie w chwili t jest nasada i czubek ostrza. */
    static void ostrze(Bron b, Ruch r, float t, float skala, Vector3f nasada, Vector3f czubek) { Model m = b.model(); ostrze(m, m.px, m.py, r, t, skala, nasada, czubek); }
    /** To samo dla smugi: od jej początku do czubka. */
    static void smuga(Bron b, Ruch r, float t, float skala, Vector3f nasada, Vector3f czubek) { Model m = b.model(); ostrze(m, m.sx, m.sy, r, t, skala, nasada, czubek); }
    private static void ostrze(Model m, float x, float y, Ruch r, float t, float skala, Vector3f nasada, Vector3f czubek) {
        r.wart(t, PROBKA);
        Poza.dlon(PROBKA, M);
        czesc(m, m.czesc("o"), PROBKA, C);
        M.scale(skala).mul(C);
        M.transformPosition(x, y, 0, nasada); M.transformPosition(m.kx, m.ky, 0, czubek);
    }

    private static int kolor(ItemStack s, Bron b) { return b.mini && Moduly.POSW_MINI_KOL.v == 0 ? jaskrawy(b.barwa ? stal(s, b) : b.swiatlo) : Moduly.POSW_KOL.kolor(); }
    /** Szary albo czarny przedmiot nie ma czym świecić, więc bierze kolor poświaty z menu. */
    private static int jaskrawy(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, m = Math.max(1, Math.max(r, Math.max(g, b)));
        return m - Math.min(r, Math.min(g, b)) < m * .28f ? Moduly.POSW_KOL.kolor() : r * 255 / m << 16 | g * 255 / m << 8 | b * 255 / m;
    }
    private static void swiatlo(Kuznia.Kadr k, ItemStack s, Bron b, boolean glowna, int swiatlo, long n) {
        boolean wl = Moduly.POSW.wl;
        int kol = kolor(s, b), st = stal(s, b);
        k.mini = b.mini ? b.model().n * 10 + 2 + Moduly.POSW_MINI.v : 1;
        k.blask.set((kol >> 16 & 255) / 255f, (kol >> 8 & 255) / 255f, (kol & 255) / 255f, wl ? Moduly.POSW_SILA.f() / 100 : 0);
        if (b.barwa) k.stal.set((st >> 16 & 255) / 255f, (st >> 8 & 255) / 255f, (st & 255) / 255f, 2); else k.stal.set(lin(st >> 16), lin(st >> 8), lin(st), 1);
        k.styl = Moduly.POSW_STYL.v;
        k.czas = (n / 1_000_000L % 3_600_000L) / 1000f * Moduly.POSW_SZYB.f();
        float cykl = 2.9f;
        k.przod = k.styl == 1 ? .5f + .5f * Mth.sin(k.czas * 2.2f) : -.15f + 1.9f * Math.min(1, k.czas % cykl / (cykl * .5f));
        float h = trafOd == 0 ? 9 : sek(trafOd);
        k.blysk = !glowna || !Moduly.POSW_BLYSK.v || h < 0 || h > .34f ? 0 : h < .04f ? h / .04f : 1 - (h - .04f) / .30f;
        float l = lsniOd == 0 ? 9 : sek(lsniOd);
        if (glowna && Moduly.POSW_BLYSK.v && l >= 0 && l < .30f) k.blysk = Math.max(k.blysk, lsni * .8f * (l < .03f ? l / .03f : 1 - (l - .03f) / .27f));
        float od = sek(wyjetaOd);
        k.zapal = !glowna || od > 1.4f ? 9 : (od - .22f) / .45f * 1.2f;
        k.odbicia = Moduly.BRON_ODB.v ? 1 : 0;
        k.blokowe = ((swiatlo & 0xFFFF) / 16f + .5f) / 16f; k.niebo = ((swiatlo >> 16 & 0xFFFF) / 16f + .5f) / 16f;
    }
    private static float lin(int v) { return (float) Math.pow((v & 255) / 255f, 2.2); }

    // ------------------------------------------------------------------ trzecia osoba
    private static final float[] POSTAC = new float[Ruch.ILE];
    /** Broń w ręce Twojej postaci: F5, ekwipunek i ekran startowy. Inni gracze trzymają u Ciebie to, co naprawdę mają. */
    public static boolean postac(Object stan, ItemStack s, HumanoidArm reka, PoseStack p, SubmitNodeCollector c, int swiatlo) {
        if (!(stan instanceof AvatarRenderState a) || a.isInvisible || !nasza(s)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && a.id != mc.player.getId()) return false;
        if (ktora(s).mini) return false;
        wReku(p, reka == HumanoidArm.RIGHT, reka == a.mainArm, reka == a.mainArm ? pokazywany() : null, czasPokazu(), s, swiatlo, (t, nr, f) -> c.order(nr).submitCustomGeometry(p, t, (q, v) -> f.accept(v, q)));
        return true;
    }
    /** Ekran startowy: postać trzyma wybraną broń i co jakiś czas się nią bawi. */
    public static void start(PoseStack p, net.minecraft.client.renderer.MultiBufferSource.BufferSource c) {
        if (!Moduly.BRON.wl || Bron.WSZYSTKIE.length == 0) return;
        float t = pl.licho.Zegar.ms() % 7000 / 1000f;
        Bron b = ktora(NA_POKAZ);
        if (b == null) return;
        Ruch r = b.ruchy.ruch("pokaz1");
        wReku(p, true, false, r != null && Moduly.RUCHY.wl && t < r.dl ? r : null, t, NA_POKAZ, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, (typ, nr, f) -> f.accept(c.getBuffer(typ), p.last()));
    }
    /** Pokaz broni, który właśnie trwa, i pozycja, od której się zaczyna. Na F5 kończy się sam, bo ręki z pierwszej osoby wtedy nie ma. */
    static Ruch pokazywany() { return ruch == null || cios || pokazOd != ruchOd || czasPokazu() > ruch.dl ? null : ruch; }
    static float czasPokazu() { return sek(ruchOd) * Moduly.RUCHY_TEMPO.f() / 100; }
    static float[] stoi() { return Bron.WSZYSTKIE[wybrana()].ruchy.stoi; }
    interface Rysownik { void daj(net.minecraft.client.renderer.rendertype.RenderType typ, int kolej, java.util.function.BiConsumer<com.mojang.blaze3d.vertex.VertexConsumer, PoseStack.Pose> co); }
    private static void wReku(PoseStack p, boolean prawa, boolean glowna, Ruch ruch, float czas, ItemStack s, int swiatlo, Rysownik c) {
        Bron b = ktora(s);
        Lekki l = b == null ? null : b.lekki();
        int rz = l != null && l.piksele ? rzad(s, wybrana()) : 0;
        if (l == null) return;
        if (ruch != null) ruch.wart(czas, POSTAC); else System.arraycopy(b.ruchy.stoi, 0, POSTAC, 0, Ruch.ILE);
        // Obrót dłoni z pierwszej osoby przechodzi na broń, więc pokaz wygląda tak samo z obu stron.
        float[] st0 = b.ruchy.stoi;
        G.identity().rotateZ(st0[4] * RAD).rotateX(-st0[3] * RAD).rotateY(st0[5] * RAD).invert();
        Matrix4f obrot = ruch == null ? new Matrix4f() : new Matrix4f(G).rotateZ(POSTAC[4] * RAD).rotateX(-POSTAC[3] * RAD).rotateY(POSTAC[5] * RAD);
        float skala = (.0125f + (b.ruchy.skala - .0128f) * .41f) * (b.mini ? 1.3f : Moduly.BRON_ROZM.f() / 100);
        if (l.piksele) skala = l.bok * Moduly.BRON_ROZM.f() / 100;
        int st = stal(s, b) | 0xFF000000, en = kolor(s, b) | 0xFF000000;
        Matrix4f dlon = NaPostaci.dlonTeraz(prawa, glowna);
        if (glowna && l.piksele) { Piksele.Rzecz z = Piksele.rzecz(b.id); NaPostaci.smuga(p, prawa, skala, z.px, z.py, z.kx, z.ky, rz, c); }
        Lekki.Czesc baza = l.czesci[0];
        for (Lekki.Czesc x : l.czesci) if (x.id.equals("b")) baza = x;
        for (Lekki.Czesc x : l.czesci) {
            Poza.czesc(x.id, l.czesci.length == 1, baza.ox, baza.oy, baza.oz, x.ox, x.oy, x.oz, POSTAC, C);
            Matrix4f m = new Matrix4f(dlon).mul(obrot).scale(skala).mul(C);
            if (l.piksele) { c.daj(l.wzor, 0, (v, q) -> Lekki.piksele(x, m, q, v, rz, swiatlo)); continue; }
            c.daj(l.wzor, 0, (v, q) -> Lekki.rysuj(x, m, q, v, false, -1, st, swiatlo));
            if (Moduly.POSW.wl) c.daj(l.swiatlo, 1, (v, q) -> Lekki.rysuj(x, m, q, v, true, en, st, swiatlo));
        }
    }

    // ------------------------------------------------------------------ ikony
    public static final int IKONA = 96;
    /** Ikona zamiast miecza w pasku i w ekwipunku. */
    public static boolean ikona(GuiGraphics g, ItemStack s, int x, int y) {
        if (!Moduly.BRON.wl || !Moduly.BRON_IKONY.v || Moduly.BRON_RODZAJ.v != 0) return false;
        Bron b = ktora(s);
        if (b == null || b.mini) return false;
        ikona(g, wybrana(), s, x, y, 16, s.hasFoil() ? .55f + .45f * Mth.sin((pl.licho.Zegar.ms() % 100_000) / 260f) : .15f);
        return true;
    }
    public static void ikona(GuiGraphics g, int bron, ItemStack s, int x, int y, int rozm, float jasno) {
        Piksele.Rzecz z = Piksele.wl() ? Piksele.rzecz(Bron.WSZYSTKIE[bron].id) : null;
        if (z != null) {
            Piksele.odswiez();
            g.blit(RenderPipelines.GUI_TEXTURED, Piksele.IKONY, x, y, z.nr * Piksele.IKONA, rzad(s, bron) * Piksele.IKONA, rozm, rozm, Piksele.IKONA, Piksele.IKONA, Bron.WSZYSTKIE.length * Piksele.IKONA, Piksele.RZEDY * Piksele.IKONA, -1);
            return;
        }
        int w = Moduly.BRON_KOLOR.v == 1 ? 6 : Moduly.BRON_KOLOR.v >= 2 ? 4 : material(s.getItem()), k = Moduly.BRON_KOLOR.v == 3 ? Moduly.BRON_WLASNY.kolor() | 0xFF000000 : -1;
        int tw = 18 * IKONA, th = 7 * IKONA;
        g.blit(RenderPipelines.GUI_TEXTURED, IKONY, x, y, bron * IKONA, w * IKONA, rozm, rozm, IKONA, IKONA, tw, th, k);
        int b = Moduly.POSW_KOL.kolor() | 0xFF000000;
        g.blit(RenderPipelines.GUI_TEXTURED, IKONY_BLASK, x, y, bron * IKONA, w * IKONA, rozm, rozm, IKONA, IKONA, tw, th, Moduly.POSW.wl ? mieszaj(b, 0xFFFFFBE6, Mth.clamp(jasno, 0, 1)) : 0xFF2A2C33);
    }
    public static ItemStack naPokaz() { ItemStack s = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem(); return nasza(s) ? s : NA_POKAZ; }
}
