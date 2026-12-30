package pl.licho.start;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import pl.licho.Dzwieki;
import pl.licho.Ikony;
import pl.licho.Licho;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.bron.Piksele;
import pl.licho.ust.Konfig;

/** Co się zmieniło w nowej wersji. Pokazuje się samo raz po aktualizacji, potem z ekranu startowego. */
public final class Nowosci extends Screen {
    private record Wpis(String znak, String tytul, String opis, boolean lobby) { }
    private record Wydanie(String wersja, String tytul, boolean bronie, boolean stroj, Wpis[] zmiany) {
        /** O party piszemy dopiero wtedy, gdy da się z niego korzystać. */
        Wydanie bezLobby() { return new Wydanie(wersja, tytul, bronie, stroj, java.util.Arrays.stream(zmiany).filter(z -> !z.lobby).toArray(Wpis[]::new)); }
    }
    private static Wydanie[] wydania;
    private static boolean pokazane;

    private final Screen wroc;
    private final Rys r = new Rys();
    private float mx, my, przew, cel, wiecej;
    private final int[] zamknij = new int[4];
    private final long od = pl.licho.Zegar.ms();

    public Nowosci(Screen wroc) {
        super(Component.literal(pl.licho.Jezyk.t("Co nowego"))); this.wroc = wroc;
        pokazane = true; wydania = null;
        if (nieczytane()) { Konfig.nowosci = Licho.WERSJA; Konfig.zmieniono(); }
    }
    private static Wydanie[] wydania() {
        if (wydania == null) try (Reader o = new InputStreamReader(Nowosci.class.getResourceAsStream("/assets/licho/nowosci.json"), StandardCharsets.UTF_8)) { wydania = new Gson().fromJson(o, Wydanie[].class); if (!pl.licho.siec.Lobby.jest()) for (int i = 0; i < wydania.length; i++) wydania[i] = wydania[i].bezLobby(); }
        catch (Exception e) { wydania = new Wydanie[0]; }
        return wydania;
    }
    static boolean sa() { return wydania().length > 0; }
    static boolean nieczytane() { return !Licho.WERSJA.equals(Konfig.nowosci); }
    static boolean poAktualizacji() { return !pokazane && nieczytane() && sa(); }

    @Override public void onClose() { Dzwieki.klik(); minecraft.setScreen(wroc); }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        Tlo.rysuj(g, false);
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1);
        float s = Styl.SKALE[sk];
        int uw = Math.round(W / s), uh = Math.round(H / s);
        mx = (float) (minecraft.mouseHandler.xpos() * W / minecraft.getWindow().getScreenWidth() / s);
        my = (float) (minecraft.mouseHandler.ypos() * H / minecraft.getWindow().getScreenHeight() / s);
        int w = Math.min(720, uw - 48) / 3 * 3, h = Math.min(690, uh - 72) / 3 * 3, x = (uw - w) / 6 * 3, y = (uh - h) / 6 * 3 + 6;
        r.start(g, sk, 0, 0);
        r.okno(x, y, w, h, 3);
        r.oko(x + w / 2 - 42, y - 21, 6, Rys.mrug(od), (mx - x - w / 2f) / 300f, Styl.akcent, Styl.CZERN);
        r.duzy("Co nowego", x + 30, y + 36, Styl.akcent);
        String v = "Licho Client " + Licho.WERSJA;
        r.maly(v, x + w - 30 - r.szer(v, Styl.MALA), y + 40, Styl.POMOC);

        int gora = y + 72, dol = y + h - 81, wid = dol - gora;
        cel = Mth.clamp(cel, 0, Math.max(0, wiecej)); przew += (cel - przew) * Math.min(1, 16f / Math.max(20, minecraft.getFps()));
        r.wytnij(x + 3, gora, w - 6, wid);
        int yy = gora - Math.round(przew), y0 = yy;
        for (int i = 0; i < wydania().length; i++) {
            Wydanie n = wydania()[i];
            if (i > 0) { yy += 12; r.prost(x + 30, yy, w - 60, 3, Styl.CZERN2); yy += 27; r.duzy("Licho Client " + n.wersja(), x + 30, yy, Styl.akcent); yy += 36; }
            if (!n.tytul().isEmpty()) { for (String t : zawin(n.tytul(), w - 60)) { r.maly(t, x + 30, yy + 3, Styl.BIEL); yy += 21; } yy += 12; }
            if (n.bronie() || n.stroj()) { pasek(x + 30, yy, w - 60, n.stroj()); yy += 87; }
            for (Wpis z : n.zmiany()) {
                r.obraz(ikona(z.znak()), x + 30, yy, 3, Styl.akcent);
                r.duzy(z.tytul(), x + 87, yy + 1, 0xFFFFF6DC);
                int o = yy + 27;
                for (String t : zawin(z.opis(), w - 132)) { r.maly(t, x + 87, o, Styl.POMOC); o += 20; }
                yy = Math.max(o, yy + 42) + 18;
            }
        }
        r.koniecWycinania();
        wiecej = yy - y0 - wid;
        if (wiecej > 0) { int dl = Math.max(30, wid * wid / (yy - y0)); r.prost(x + w - 15, gora, 3, wid, Styl.CZERN2); r.prost(x + w - 15, gora + Math.round((wid - dl) * przew / wiecej), 3, dl, Styl.akcent); }
        int bw = 210, bx = x + w / 2 - bw / 2, by = y + h - 66;
        zamknij[0] = bx; zamknij[1] = by; zamknij[2] = bw; zamknij[3] = 45;
        boolean nad = nad();
        r.zolta(bx, by + (nad ? 3 : 0), bw, 45, 3, 1);
        r.srodek("Gotowe", Styl.DUZA, bx + bw / 2, by + 15 + (nad ? 3 : 0), Styl.naTle(Styl.akcent));
        r.koniec();
    }
    /** Pasek ze wszystkimi broniami albo kosmetykami, powoli jedzie w lewo. */
    private void pasek(int x, int y, int w, boolean stroj) {
        r.prost(x, y, w, 66, Styl.CZERN2); r.prost(x, y, w, 3, 0xFF1A160D);
        int ile = stroj ? 21 : Piksele.ILE, krok = stroj ? 72 : 60, dl = ile * krok, p = (int) ((pl.licho.Zegar.ms() - od) / 24 % dl);
        r.wytnij(x, y, w, 66);
        for (int i = 0; i < ile * 2; i++) { int ix = x + 9 + i * krok - p; if (ix <= x - krok || ix >= x + w) continue; if (stroj) r.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.licho.stroj.Stroj.IKONY, ix, y + 2, i % ile % 8 * 128, i % ile / 8 * 128, 64, 64, 128, 128, 1024, 1024); else Piksele.ikona(r.g, i % ile, ix, y + 9, 48); }
        r.koniecWycinania();
    }
    private static int[] ikona(String n) {
        return switch (n) { case "miecz" -> Ikony.MIECZ; case "blyskawica" -> Ikony.BLYSKAWICA; case "plecak" -> Ikony.PLECAK; case "licho" -> Ikony.LICHO; case "gracz" -> Ikony.GRACZ; case "nuta" -> pl.licho.hud.Wyspa.NUTA; case "tryb" -> Ikony.TRYB; case "flaga" -> Ikony.FLAGA; default -> Ikony.ZWOJ; };
    }
    private List<String> zawin(String s, int w) { s = pl.licho.Jezyk.t(s);
        List<String> o = new ArrayList<>(); StringBuilder l = new StringBuilder();
        for (String a : s.split(" ")) { if (!l.isEmpty() && r.szer(l + " " + a, Styl.MALA) > w) { o.add(l.toString()); l.setLength(0); } if (!l.isEmpty()) l.append(' '); l.append(a); }
        if (!l.isEmpty()) o.add(l.toString());
        return o;
    }
    private boolean nad() { return mx >= zamknij[0] && mx < zamknij[0] + zamknij[2] && my >= zamknij[1] && my < zamknij[1] + zamknij[3]; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) { if (e.button() == 0 && nad()) onClose(); return true; }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { cel -= (float) sy * 60; return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_KP_ENTER || e.key() == GLFW.GLFW_KEY_SPACE) { onClose(); return true; }
        if (e.key() == GLFW.GLFW_KEY_DOWN || e.key() == GLFW.GLFW_KEY_UP) { cel += e.key() == GLFW.GLFW_KEY_DOWN ? 60 : -60; return true; }
        return super.keyPressed(e);
    }
}
