package pl.licho.efekt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.szybko.Tlum;
import pl.licho.ust.Moduly;

/**
 * Nicki nad graczami po naszemu. Kogo widać i z jak daleka, dalej decyduje gra, a my zmieniamy tylko wygląd.
 * Ping pochodzi z listy graczy pod Tabem.
 */
public final class Nametagi {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int INNY = 0, KOLEGA = 1, JA = 2;
    /** Jeden nick do narysowania. */
    public record Wpis(Matrix4f m, float y, Component t, FormattedCharSequence znaki, int szer, boolean przez, int sw, double d, Identifier skora, int ping, int kto, int akcent, boolean oko) { }
    private static AvatarRenderState stan;
    private Nametagi() { }

    // ------------------------------------------------------------------ zbieranie
    public static void zacznij(AvatarRenderState s) { stan = s; }
    public static void koniec() { stan = null; }
    /** Nick zgłaszany właśnie przez grę albo null, gdy ma go narysować ona. */
    public static Wpis zglos(PoseStack p, Vec3 v, int y, Component t, boolean przez, int sw, double d, CameraRenderState k) {
        AvatarRenderState s = stan;
        if (s == null || v == null || !Moduly.NAZWY.wl) return null;
        var e = MC.level == null ? null : MC.level.getEntity(s.id);
        boolean ja = MC.player != null && s.id == MC.player.getId();
        int ping = -1, druzyna = 0;
        String nick = null;
        if (e instanceof Player g) {
            nick = g.getGameProfile().name();
            if (Moduly.NAZ_PING.v > 0 && MC.getConnection() != null) { var i = MC.getConnection().getPlayerInfo(g.getUUID()); if (i != null) ping = i.getLatency(); }
            if (g.getTeam() != null) druzyna = 0xFF000000 | g.getTeamColor();
        }
        nasz = !ja && Moduly.NAZ_LICHO.v && e instanceof Player && pl.licho.siec.Lobby.nasz(e.getUUID());
        return zrob(p, v, y, t, przez, sw, d, k.orientation, s.skin.body().texturePath(), ping, ja ? JA : kolega(nick) ? KOLEGA : INNY, druzyna);
    }
    private static boolean nasz;
    private static Wpis zrob(PoseStack p, Vec3 v, int y, Component t, boolean przez, int sw, double d, Quaternionfc obrot, Identifier skora, int ping, int kto, int druzyna) {
        float w = Moduly.NAZ_WIELKOSC.f() / 100 * (Moduly.NAZ_BLISKO.v ? Mth.clamp((float) Math.sqrt(d) / 4.5f, .55f, 1) : 1);
        p.pushPose();
        p.translate(v.x, v.y + .5 + .25 * (w - 1) + Moduly.NAZ_WYS.f() / 100, v.z);
        p.mulPose(obrot); p.scale(.025f * w, -.025f * w, .025f * w);
        FormattedCharSequence z = kto == JA && Moduly.NAZ_MOJ.v >= 2 ? kolorowy(t.getString(), Moduly.NAZ_MOJ.v == 3) : null;
        int akcent = switch (Moduly.NAZ_AKCENT.v) { case 1 -> Moduly.NAZ_KOLOR.kolor() | 0xFF000000; case 2 -> druzyna != 0 ? druzyna : Styl.akcent; default -> Styl.akcent; };
        if (kto == KOLEGA) akcent = Moduly.NAZ_KOLEGI.kolor() | 0xFF000000;
        Wpis r = new Wpis(new Matrix4f(p.last().pose()), y, t, z, Tlum.szer(MC.font, t, () -> MC.font.width(t)), przez, sw, d, Moduly.NAZ_GLOWA.v ? skora : null, ping, kto, akcent, kto == JA ? Moduly.NAZ_MOJ.v >= 1 : nasz);
        p.popPose(); nasz = false;
        return r;
    }
    /** Twój nick mieni się kolorem Licha albo tęczą. */
    private static FormattedCharSequence kolorowy(String s, boolean tecza) {
        List<FormattedCharSequence> l = new ArrayList<>();
        double t = Zegar.nano() / 1e9 % 3600; int i = 0;
        for (int c : s.codePoints().toArray()) {
            int k = tecza ? Mth.hsvToRgb((float) Mth.positiveModulo(t * .22 - i * .055, 1), .62f, 1) : Styl.miks(Styl.akcent, 0xFFFFFFFF, (float) Math.pow(.5 + .5 * Math.sin(t * 2.6 - i * .62), 3) * .85f);
            l.add(FormattedCharSequence.codepoint(c, Style.EMPTY.withColor(k & 0xFFFFFF))); i++;
        }
        return FormattedCharSequence.composite(l);
    }

    // ------------------------------------------------------------------ koledzy
    private static String ostatni = null;
    private static Set<String> lista = Set.of();
    private static Set<String> koledzy() { String v = Moduly.NAZ_LISTA.v; if (!v.equals(ostatni)) { ostatni = v; lista = new LinkedHashSet<>(); for (String x : v.split(",")) if (!x.isBlank()) lista.add(x); } return lista; }
    public static boolean kolega(String n) { return n != null && koledzy().contains(n); }
    /** Dodaje albo usuwa kolegę, na którego patrzysz. Lista zostaje tylko na tym komputerze. */
    public static boolean przelacz() {
        if (!Moduly.NAZWY.wl || MC.player == null || MC.screen != null || !(MC.crosshairPickEntity instanceof Player g)) return false;
        String n = g.getGameProfile().name();
        if (!n.matches("[A-Za-z0-9_.*-]{1,32}")) return false;
        Set<String> l = new LinkedHashSet<>(koledzy()); boolean dodany = l.add(n); if (!dodany) l.remove(n);
        Moduly.NAZ_LISTA.v = String.join(",", l); pl.licho.ust.Konfig.zapisz(false);
        MC.gui.setOverlayMessage(Component.literal(pl.licho.Jezyk.surowyPrzed(n, dodany ? " jest teraz Twoim kolegą" : " nie jest już kolegą")), false);
        return true;
    }

    // ------------------------------------------------------------------ rysowanie
    public static void rysuj(List<Wpis> l, MultiBufferSource b, Font f) {
        if (l.isEmpty()) return;
        l.sort(Comparator.comparingDouble(Wpis::d).reversed());
        // Kilka osób rysuje się po kolei, żeby bliższa zasłaniała dalszą. W tłumie wszystkie tła idą razem, bo tak jest szybciej.
        if (l.size() <= 14) for (Wpis w : l) grupa(List.of(w), b, f); else grupa(l, b, f);
    }
    private static void grupa(List<Wpis> l, MultiBufferSource b, Font f) {
        for (Wpis w : l) plytka(w, b.getBuffer(w.przez ? RenderTypes.textBackgroundSeeThrough() : RenderTypes.textBackground()));
        // ImmediatelyFast zbiera rysowanie i zmienia jego kolejność, a płytka musi trafić na ekran przed literami
        if (b instanceof MultiBufferSource.BufferSource z) z.endBatch();
        for (Wpis w : l) glowa(w, b, w.przez, w.przez ? 0x80 : 0xC0);
        for (Wpis w : l) tekst(w, b, f, w.przez, w.przez ? 0x80 : 0xC0);
        for (Wpis w : l) if (w.przez) glowa(w, b, false, 255);
        for (Wpis w : l) if (w.przez) tekst(w, b, f, false, 255);
    }
    private static int lewa(Wpis w) { return (w.oko ? 13 : 0) + (twarz(w) ? 11 : w.kto == KOLEGA ? 9 : 0); }
    private static boolean twarz(Wpis w) { return w.skora != null && !(w.kto == JA && w.oko); }
    private static int prawa(Wpis w) { return w.ping < 0 ? 0 : Moduly.NAZ_PING.v == 1 ? 13 : MC.font.width(w.ping + " ms") * 3 / 4 + 4; }
    private static float start(Wpis w) { return -(lewa(w) + w.szer + prawa(w)) / 2f; }

    private static void plytka(Wpis w, VertexConsumer q) {
        int styl = Moduly.NAZ_STYL.v, kr = Math.round(Moduly.NAZ_KRYCIE.f() * 2.55f), tlo = Moduly.NAZ_TLO.kolor() & 0xFFFFFF | kr << 24, sw = w.przez ? LightTexture.FULL_BRIGHT : w.sw;
        float x0 = start(w) - 4, x1 = -start(w) + 4, y0 = w.y - 3, y1 = w.y + 10; Matrix4f m = w.m;
        int ak = w.akcent & 0xFFFFFF | Math.min(255, kr + 70) << 24;
        switch (styl) {
            case 0 -> { sciety(m, q, x0, y0, x1, y1, tlo, sw); prost(m, q, x0 + 1, y1 - 1, x1 - 1, y1, .01f, ak, sw); }
            case 1 -> { sciety(m, q, x0, y0, x1, y1, tlo, sw); prost(m, q, x0 + 1, y0 - 1, x1 - 1, y0, 0, ak, sw); prost(m, q, x0 + 1, y1, x1 - 1, y1 + 1, 0, ak, sw); prost(m, q, x0 - 1, y0 + 1, x0, y1 - 1, 0, ak, sw); prost(m, q, x1, y0 + 1, x1 + 1, y1 - 1, 0, ak, sw);
                prost(m, q, x0, y0, x0 + 1, y0 + 1, 0, ak, sw); prost(m, q, x1 - 1, y0, x1, y0 + 1, 0, ak, sw); prost(m, q, x0, y1 - 1, x0 + 1, y1, 0, ak, sw); prost(m, q, x1 - 1, y1 - 1, x1, y1, 0, ak, sw); }
            case 2 -> { prost(m, q, x0, y0, x1, y1, 0, tlo, sw); prost(m, q, x0 - 2, y0, x0, y1, 0, ak, sw); }
            case 3 -> { int gora = Styl.miks(tlo, 0xFFFFFFFF, .22f) & 0xFFFFFF | kr / 3 << 24, dol = tlo & 0xFFFFFF | Math.min(255, kr + 30) << 24; pasy(m, q, x0, y0, x1, y1, gora, dol, sw); prost(m, q, x0, y0 - .5f, x1, y0, .01f, 0xFFFFFF | kr / 2 << 24, sw); }
            case 4 -> { float s = (x1 - x0) / 2; for (int i = 0; i < 10; i++) { float a = i / 10f, c = (i + 1) / 10f; int k = tlo & 0xFFFFFF | Math.round(kr * (1 - a * a)) << 24; prost(m, q, -s * c * 1.1f, y0, -s * a * 1.1f, y1, 0, k, sw); prost(m, q, s * a * 1.1f, y0, s * c * 1.1f, y1, 0, k, sw); } }
            default -> { }
        }
        float x = start(w);
        if (w.kto == KOLEGA) serce(m, q, w.skora != null ? x0 - 3 : x + (w.oko ? 13 : 0), w.skora != null ? y0 - 2 : w.y + 1, w.akcent, sw);
        if (w.ping >= 0 && Moduly.NAZ_PING.v == 1) {
            float px = -start(w) - 9; int k = pingKolor(w.ping), ile = w.ping < 60 ? 4 : w.ping < 120 ? 3 : w.ping < 220 ? 2 : 1;
            for (int i = 0; i < 4; i++) prost(m, q, px + i * 2.5f, w.y + 5.5f - i * 1.6f, px + i * 2.5f + 1.6f, w.y + 7, .02f, i < ile ? k : 0x60FFFFFF, sw);
        }
    }
    private static int pingKolor(int p) { return p < 60 ? 0xFF6BE35A : p < 120 ? 0xFFD8E34A : p < 220 ? 0xFFF2A03A : 0xFFEF4B3C; }
    private static void serce(Matrix4f m, VertexConsumer q, float x, float y, int k, int sw) {
        String[] s = {".kk.kk.", "krrkrrk", "krrrrrk", ".krrrk.", "..krk..", "...k..."};
        for (int j = 0; j < s.length; j++) for (int i = 0; i < 7; i++) { char c = s[j].charAt(i); if (c != '.') prost(m, q, x + i, y + j, x + i + 1, y + j + 1, .025f, c == 'k' ? 0xFF17130B : k, sw); }
    }
    private static void sciety(Matrix4f m, VertexConsumer q, float x0, float y0, float x1, float y1, int k, int sw) { prost(m, q, x0 + 1, y0, x1 - 1, y0 + 1, 0, k, sw); prost(m, q, x0, y0 + 1, x1, y1 - 1, 0, k, sw); prost(m, q, x0 + 1, y1 - 1, x1 - 1, y1, 0, k, sw); }
    private static void prost(Matrix4f m, VertexConsumer q, float x0, float y0, float x1, float y1, float z, int k, int sw) { pasy(m, q, x0, y0, x1, y1, z, k, k, sw); }
    private static void pasy(Matrix4f m, VertexConsumer q, float x0, float y0, float x1, float y1, int g, int d, int sw) { pasy(m, q, x0, y0, x1, y1, 0, g, d, sw); }
    private static void pasy(Matrix4f m, VertexConsumer q, float x0, float y0, float x1, float y1, float z, int g, int d, int sw) {
        q.addVertex(m, x0, y0, z).setColor(g).setLight(sw); q.addVertex(m, x0, y1, z).setColor(d).setLight(sw); q.addVertex(m, x1, y1, z).setColor(d).setLight(sw); q.addVertex(m, x1, y0, z).setColor(g).setLight(sw);
    }
    private static final Identifier ZNAK = Styl.id("textures/gui/znak_tab.png");
    /** Znak Licha, a za nim twarz ze skina: najpierw głowa, potem czapka ze skina odrobinę większa. */
    private static void glowa(Wpis w, MultiBufferSource b, boolean przez, int kr) {
        if (w.oko) {
            // Osobny obrazek, nie kwadraty w płytce: półprzezroczyste kwadraty gra sortuje i płytka potrafi zakryć znak.
            VertexConsumer q = b.getBuffer(przez ? RenderTypes.textSeeThrough(ZNAK) : RenderTypes.text(ZNAK));
            float x = start(w), y = w.y - 1.4f, s = 10.5f, r = 9.45f; int k = kr << 24 | 0xFFFFFF, sw = przez ? LightTexture.FULL_BRIGHT : LightTexture.lightCoordsWithEmission(w.sw, 2);
            q.addVertex(w.m, x, y, .02f).setColor(k).setUv(0, 0).setLight(sw); q.addVertex(w.m, x, y + s, .02f).setColor(k).setUv(0, 1).setLight(sw);
            q.addVertex(w.m, x + r, y + s, .02f).setColor(k).setUv(1, 1).setLight(sw); q.addVertex(w.m, x + r, y, .02f).setColor(k).setUv(1, 0).setLight(sw);
        }
        if (!twarz(w)) return;
        // W tłumie wszystkie twarze idą z jednego wspólnego obrazka, więc karta rysuje je za jednym razem.
        var wsp = pl.licho.szybko.Skory.twarz(w.skora); Identifier obraz = wsp != null ? pl.licho.szybko.Skory.ID : w.skora;
        VertexConsumer q = b.getBuffer(przez ? RenderTypes.textSeeThrough(obraz) : RenderTypes.text(obraz));
        float x = start(w) + (w.oko ? 13 : 0), y = w.y - .5f; int k = kr << 24 | 0xFFFFFF, sw = przez ? LightTexture.FULL_BRIGHT : LightTexture.lightCoordsWithEmission(w.sw, 2);
        for (int i = 0; i < 2; i++) {
            float r = i * .4f, u = (i == 0 ? 8 : 40) / 64f, z = .02f + i * .01f, u0 = wsp != null ? wsp.getU(u) : u, u1 = wsp != null ? wsp.getU(u + .125f) : u + .125f, v0 = wsp != null ? wsp.getV(.125f) : .125f, v1 = wsp != null ? wsp.getV(.25f) : .25f;
            q.addVertex(w.m, x - r, y - r, z).setColor(k).setUv(u0, v0).setLight(sw); q.addVertex(w.m, x - r, y + 8 + r, z).setColor(k).setUv(u0, v1).setLight(sw);
            q.addVertex(w.m, x + 8 + r, y + 8 + r, z).setColor(k).setUv(u1, v1).setLight(sw); q.addVertex(w.m, x + 8 + r, y - r, z).setColor(k).setUv(u1, v0).setLight(sw);
        }
    }
    private static void tekst(Wpis w, MultiBufferSource b, Font f, boolean przez, int kr) {
        float x = start(w) + lewa(w); int k = kr << 24 | (w.kto == KOLEGA && Moduly.NAZ_KOLNICK.v ? w.akcent & 0xFFFFFF : 0xFFFFFF), sw = przez ? w.sw : w.przez ? LightTexture.lightCoordsWithEmission(w.sw, 2) : w.sw;
        Font.DisplayMode tryb = przez ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
        boolean obrys = Moduly.NAZ_STYL.v == 5, cien = Moduly.NAZ_CIEN.v && !przez && !obrys;
        if (obrys && !przez) f.drawInBatch8xOutline(w.znaki != null ? w.znaki : w.t.getVisualOrderText(), x, w.y, k, kr << 24 | 0x120E08, w.m, b, sw);
        else if (w.znaki != null) f.drawInBatch(w.znaki, x, w.y, k, cien, w.m, b, tryb, 0, sw);
        else {
            Font.PreparedText l = cien ? null : Tlum.litery(f, w.t, x, w.y, k, 0);
            if (l == null) f.drawInBatch(w.t, x, w.y, k, cien, w.m, b, tryb, 0, sw); else l.visit(Font.GlyphVisitor.forMultiBufferSource(b, w.m, tryb, sw));
        }
        if (w.ping >= 0 && Moduly.NAZ_PING.v == 2) f.drawInBatch(w.ping + " ms", 0, 0, pingKolor(w.ping) & 0xFFFFFF | kr << 24, cien, new Matrix4f(w.m).translate(x + w.szer + 4, w.y + 1.4f, 0).scale(.75f), b, tryb, 0, sw);
    }

    // ------------------------------------------------------------------ okno z podglądem
    /** Nick nad postacią w oknie menu. Kto: 0 obcy, 1 kolega, 2 Ty. */
    public static void wOknie(PoseStack p, MultiBufferSource.BufferSource b, double x, double y, double z, Quaternionfc obrot, String nick, int kto, int ping, Identifier skora) {
        List<Wpis> l = new ArrayList<>(); l.add(zrob(p, new Vec3(x, y, z), 0, Component.literal(nick), true, LightTexture.FULL_BRIGHT, 16, obrot, skora, Moduly.NAZ_PING.v > 0 ? ping : -1, kto, 0xFF55AAFF));
        rysuj(l, b, MC.font); b.endBatch();
    }
}
