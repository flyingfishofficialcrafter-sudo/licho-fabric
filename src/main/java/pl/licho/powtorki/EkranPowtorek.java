package pl.licho.powtorki;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import pl.licho.Dzwieki;
import pl.licho.Jezyk;
import pl.licho.Obrazki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.start.Tlo;
import pl.licho.ust.Konfig;
import pl.licho.ust.Moduly;

/** Lista nagrań z tego komputera. */
public final class EkranPowtorek extends Screen {
    private static final int WIERSZ = 106;
    private final Screen wroc; private final Rys r = new Rys(); private List<Opis> lista = new ArrayList<>(); private final Map<String, Identifier> obrazki = new HashMap<>(); private boolean zamkniety;
    private Runnable[] akcje = new Runnable[32]; private int[][] pola = new int[32][]; private int ile; private float mx, my, przew, cel; private Opis usuwany, wczytuje; private String mowi = "";

    public EkranPowtorek(Screen wroc) { super(Component.literal(Jezyk.t("Powtórki"))); this.wroc = wroc; }
    @Override protected void init() { lista = Opis.wszystkie(); zamkniety = false; }
    @Override public void onClose() { minecraft.setScreen(wroc); }
    @Override public void removed() { zamkniety = true; for (Identifier i : obrazki.values()) if (i != null) minecraft.getTextureManager().release(i); obrazki.clear(); }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }

    private void pole(int x, int y, int w, int h, Runnable co) { if (ile == akcje.length) { akcje = Arrays.copyOf(akcje, ile * 2); pola = Arrays.copyOf(pola, ile * 2); } akcje[ile] = co; pola[ile++] = new int[]{x, y, w, h}; }
    private boolean nad(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void guzik(String t, int x, int y, int w, boolean zolty, Runnable co) {
        boolean n = nad(x, y, w, 40); if (zolty) r.zolta(x, y, w, 40, 3, n ? 1 : .94f); else r.tabliczka(x, y, w, 40, 3, n ? 0xFF3A301A : 0xFF2A2418, n ? 0xFF6A5C38 : 0xFF49402B, 0xFF1A160D);
        r.srodek(t, Styl.MALA, x + w / 2, y + 13, zolty ? Styl.naTle(Styl.akcent) : Styl.BIEL); pole(x, y, w, 40, () -> { Dzwieki.klik(); co.run(); });
    }
    private Identifier obrazek(Opis o) {
        String k = o.plik.getName(); if (obrazki.containsKey(k)) return obrazki.get(k); obrazki.put(k, null); File f = o.obok(".png");
        if (f.exists()) Util.ioPool().execute(() -> {
            try (FileInputStream s = new FileInputStream(f)) { NativeImage n = NativeImage.read(s); minecraft.execute(() -> { if (zamkniety) { n.close(); return; } Identifier i = Identifier.fromNamespaceAndPath("licho", "powtorka/" + Integer.toHexString(k.hashCode())); minecraft.getTextureManager().register(i, new DynamicTexture(() -> "Licho: powtorka", n)); obrazki.put(k, i); }); } catch (IOException e) { Nagrywanie.LOG.debug("Brak obrazka powtórki", e); }
        });
        return null;
    }
    private void otworz(Opis o) {
        if (wczytuje != null) return; wczytuje = o; mowi = "";
        Util.ioPool().execute(() -> {
            try { Tor t = Powtorka.przejrzyj(o); minecraft.execute(() -> { wczytuje = null; if (minecraft.screen == this) Powtorka.start(o, t, this); if (!Powtorka.trwa()) mowi = "Tej powtórki nie da się otworzyć. Mogła powstać w innej wersji gry."; }); }
            catch (IOException | RuntimeException e) { Nagrywanie.LOG.error("Powtórka się nie wczytała", e); minecraft.execute(() -> { wczytuje = null; mowi = "Tego pliku nie da się odczytać."; }); }
        });
    }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        Tlo.rysuj(g, false); var o = minecraft.getWindow(); int W = o.getWidth(), H = o.getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1); float s = Styl.SKALE[sk];
        int uw = Math.round(W / s), uh = Math.round(H / s); mx = (float) (minecraft.mouseHandler.xpos() * W / o.getScreenWidth() / s); my = (float) (minecraft.mouseHandler.ypos() * H / o.getScreenHeight() / s);
        ile = 0; int w = Math.min(980, uw - 48), h = Math.min(uh - 60, 780), x = (uw - w) / 2, y0 = (uh - h) / 2, xw = x + 26, ww = w - 52; r.start(g, sk, 0, 0); r.okno(x, y0, w, h, 3);
        r.obraz(Obrazki.STRZALKA_L, xw, y0 + 27, 3, nad(xw - 10, y0 + 14, 40, 44) ? Styl.akcent : Styl.SZARY); pole(xw - 10, y0 + 14, 40, 44, () -> { Dzwieki.klik(); onClose(); }); r.duzy("Powtórki", xw + 32, y0 + 28, Styl.BIEL);
        guzik("Otwórz folder", x + w - 26 - 150, y0 + 18, 150, false, () -> Util.getPlatform().openFile(Opis.folder()));
        int y = y0 + 76, wid = h - 76 - 84, cale = lista.size() * WIERSZ; cel = Mth.clamp(cel, 0, Math.max(0, cale - wid)); przew += (cel - przew) * Math.min(1, 16f / Math.max(20, minecraft.getFps()));
        if (lista.isEmpty()) { r.srodek("Nie masz jeszcze żadnej powtórki", Styl.DUZA, x + w / 2, y + wid / 2 - 34, Styl.BIEL); r.srodek(Moduly.POWT.wl ? "Wejdź na serwer albo do świata. Gra nagra się sama." : "Włącz nagrywanie na dole, a potem wejdź do gry.", Styl.MALA, x + w / 2, y + wid / 2, Styl.SZARY); }
        r.wytnij(x, y, w, wid); int yy = y - Math.round(przew);
        for (Opis p : lista) { if (yy + WIERSZ > y && yy < y + wid) wiersz(p, xw, yy, ww, y, y + wid); yy += WIERSZ; }
        r.koniecWycinania(); if (cale > wid) { int dl = Math.max(30, wid * wid / cale); r.prost(x + w - 10, y + Math.round((wid - dl) * przew / (cale - wid)), 4, dl, Styl.akcent); }
        int yd = y0 + h - 62; guzik(Moduly.POWT.wl ? "Nagrywanie włączone" : "Nagrywanie wyłączone", xw, yd, 220, Moduly.POWT.wl, () -> { Moduly.POWT.przelacz(); Konfig.zmieniono(); });
        r.maly(!mowi.isEmpty() ? mowi : wczytuje != null ? "Wczytuję powtórkę…" : "Nagrania zostają tylko na Twoim komputerze.", xw + 236, yd + 13, mowi.isEmpty() ? Styl.SZARY : 0xFFF0785A); r.koniec();
    }
    private void wiersz(Opis p, int x, int y, int w, int g0, int g1) {
        int h = WIERSZ - 8; boolean n = nad(x, y, w, h) && my >= g0 && my < g1; r.prost(x, y, w, h, n ? Styl.CZERN3 : Styl.CZERN2); Identifier i = obrazek(p);
        if (i != null) r.g.blit(RenderPipelines.GUI_TEXTURED, i, x + 8, y + 8, 0, 0, 146, 82, 480, 270, 480, 270); else r.prost(x + 8, y + 8, 146, 82, Styl.CZERN);
        int a = x + 172; r.duzy(p.nazwa.isEmpty() ? "Powtórka" : p.nazwa, a, y + 14, Styl.BIEL); int z = p.ile("zabojstwo"), s = p.ile("smierc");
        r.maly(new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(p.data)) + "   " + EkranPowtorki.czas(p.dlugosc - p.poczatek), a, y + 42, Styl.SZARY);
        r.maly("Zabójstwa: " + z + "   Śmierci: " + s + "   " + Math.max(1, p.plik.length() / 1_000_000) + " MB", a, y + 64, Styl.SZARY);
        int b = x + w - 110; {
            int przed = ile; guzik("Otwórz", b, y + 6, 100, true, () -> otworz(p)); guzik(usuwany == p ? "Na pewno?" : "Usuń", b, y + 51, 100, false, () -> { if (usuwany == p) { p.usun(); usuwany = null; lista = Opis.wszystkie(); } else usuwany = p; });
            guzik(p.zachowaj ? "Zachowana" : "Zachowaj", b - 116, y + 51, 108, false, () -> { p.zachowaj = !p.zachowaj; p.zapisz(); });
            for (int k = przed; k < ile; k++) { int d = Math.max(g0, pola[k][1]), e = Math.min(g1, pola[k][1] + pola[k][3]); pola[k][1] = d; pola[k][3] = Math.max(0, e - d); }
        }
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) { for (int i = ile - 1; i >= 0; i--) if (nad(pola[i][0], pola[i][1], pola[i][2], pola[i][3])) { akcje[i].run(); return true; } usuwany = null; return true; }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) { if (e.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER && !lista.isEmpty()) { otworz(lista.get(0)); return true; } return super.keyPressed(e); }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { cel -= (float) b * 70; return true; }
}
