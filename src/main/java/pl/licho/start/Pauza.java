package pl.licho.start;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Dialogs;
import net.minecraft.tags.DialogTags;
import net.minecraft.util.Mth;
import pl.licho.Dzwieki;
import pl.licho.Ikony;
import pl.licho.Licho;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.gui.Menu;
import pl.licho.ust.Moduly;

/** Menu pod ESC w stylu ekranu startowego. Jest odmianą zwykłego menu pauzy, więc gra i inne mody traktują je tak samo. */
public final class Pauza extends PauseScreen {
    /** Ustawione, gdy gracz sam poprosił o zwykłe menu gry. */
    public static boolean zwykle;
    private final Rys r = new Rys();
    private final Lista lista = new Lista();
    private float lx, ly, obrot = 24, obrotCel = 24;
    private boolean ciagnie, pewne, wychodzi;
    private long pytanieOd;

    public Pauza() { super(true); }

    @Override protected void init() {
        Minecraft mc = minecraft;
        lista.czysc();
        boolean sam = mc.isLocalServer(), lan = mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished();
        lista.dodaj(Ikony.GRAJ, "Wróć do gry", this::onClose);
        lista.przerwa();
        lista.dodaj(Ikony.MIECZ, "Licho Studio", "F8", () -> mc.setScreen(new pl.licho.arena.Panel(this)));
        lista.dodaj(Ikony.LICHO, "Ustawienia Licha", () -> { mc.setScreen(Menu.naStart(this)); Dzwieki.powieka(true); });
        lista.dodaj(Ikony.TRYB, "Ustawienia gry", () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        lista.przerwa();
        if (pl.licho.siec.Lobby.jest()) lista.dodaj(Ikony.DYMEK, "Party ze znajomymi", () -> mc.setScreen(new pl.licho.siec.EkranParty(this)));
        lista.dodaj(Ikony.PUCHAR, "Osiągnięcia", () -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements(), this)));
        lista.dodaj(Ikony.SLUPKI, "Statystyki", () -> mc.setScreen(new StatsScreen(this, mc.player.getStats())));
        if (lan) lista.dodaj(Ikony.SIEC, "Otwórz świat w sieci", () -> mc.setScreen(new ShareToLanScreen(this)));
        else lista.dodaj(Ikony.DYMEK, "Gracze i zgłoszenia", () -> mc.setScreen(new SocialInteractionsScreen(this)));
        serwerowe().ifPresent(d -> lista.dodaj(Ikony.FLAGA, d.value().common().computeExternalTitle().getString(), () -> mc.player.connection.showDialog(d, this)));
        lista.przerwa();
        lista.dodaj(Ikony.DRZWI, () -> wychodzi ? "Wychodzę…" : pyta() ? "Na pewno? Kliknij znowu" : sam ? "Zapisz i wyjdź" : "Rozłącz się", () -> wyjdz(sam));
        lista.maly("Zwykłe menu gry", () -> { zwykle = true; mc.setScreen(new PauseScreen(true)); });
    }

    /** To, co serwer dodaje do menu pauzy: jego okno albo linki. */
    private Optional<? extends Holder<Dialog>> serwerowe() {
        var spis = minecraft.player.connection.registryAccess().lookupOrThrow(Registries.DIALOG);
        var d = spis.get(DialogTags.PAUSE_SCREEN_ADDITIONS);
        if (d.isPresent() && d.get().size() > 0) return d.get().size() == 1 ? Optional.of(d.get().get(0)) : spis.get(Dialogs.CUSTOM_OPTIONS);
        return minecraft.player.connection.serverLinks().isEmpty() ? Optional.empty() : spis.get(Dialogs.SERVER_LINKS);
    }
    private boolean pyta() { return pewne && pl.licho.Zegar.ms() - pytanieOd < 3000; }
    private void wyjdz(boolean sam) {
        if (wychodzi) return;
        if (!sam && Moduly.PAUZA_PEWNE.v && !pyta()) { pewne = true; pytanieOd = pl.licho.Zegar.ms(); return; }
        wychodzi = true;
        Runnable koniec = () -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
        minecraft.getReportingContext().draftReportHandled(minecraft, this, koniec, true);
        if (minecraft.screen != this) wychodzi = false;
    }
    @Override public void onClose() { minecraft.setScreen(null); minecraft.mouseHandler.grabMouse(); }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) {
        if (Moduly.PAUZA_TLO.v == 1) renderBlurredBackground(g);
        else if (Moduly.PAUZA_TLO.v == 2) Tlo.rysuj(g, true);
    }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1);
        lista.dopasuj(W, H, sk, true, false);
        float s = lista.skala, gs = minecraft.getWindow().getGuiScale();
        int uw = Math.round(W / s), uh = Math.round(H / s);
        lx = (float) (minecraft.mouseHandler.xpos() * W / minecraft.getWindow().getScreenWidth() / s);
        ly = (float) (minecraft.mouseHandler.ypos() * H / minecraft.getWindow().getScreenHeight() / s);
        r.start(g, sk, 0, 0); lista.skala(r);
        if (Moduly.PAUZA_TLO.v != 2) {
            // Ciemniej tylko pod listą. Dalej widać grę, więc nikt nie podejdzie niezauważony.
            float c = Moduly.PAUZA_CIEN.f() / 100;
            Lista.cienPod(r, uw, uh, Math.min(.96f, 1.3f * c), .5f * c);
        } else Lista.cienPod(r, uw, uh, .86f, 0);
        boolean postac = Moduly.PAUZA_POSTAC.v && uw > 1000 && (Moduly.PAUZA_TLO.v != 2 || Tlo.pusta());
        if (postac) {
            // cień z pikseli pod stopami
            int sx = Math.round(uw * .74f), sy = Math.round(uh * .86f) / 3 * 3 - 6;
            for (int i = 0; i < 5; i++) { int pol = new int[]{54, 75, 84, 75, 54}[i]; r.prost(sx - pol, sy - 6 + i * 3, 2 * pol, 3, 0x70000000); }
            r.koniec();
            obrot += (obrotCel - obrot) * Math.min(1, 12f / Math.max(12, minecraft.getFps()));
            float px = W * .74f, dol = H * .86f, wy = H * .52f, ox = Mth.clamp((lx * s - px) / (W * .4f), -1, 1), oy = Mth.clamp((ly * s - dol + wy * .85f) / (H * .5f), -.7f, .7f);
            boolean tyl = Math.abs(Mth.wrapDegrees(obrot)) > 90;
            Postac.rysuj(g, px / gs, dol / gs, wy / gs, obrot, -5, (tyl ? -.5f : .6f) * ox, oy * .5f, Moduly.BRON.wl);
            r.start(g, sk, 0, 0); lista.skala(r);
        }
        r.znak(lista.x + 15, lista.gora, lista.piksel, lx, lista.pelny);
        Lista.cien(r, gdzie(), lista.x + 15, lista.y - 33, Styl.POMOC);
        lista.rysuj(r, lx, ly);
        if (postac) {
            String nick = minecraft.getUser().getName();
            int sr = Math.round(uw * .74f), dy = Math.round(uh * .86f) + 30;
            r.srodek(nick, Styl.DUZA, sr + 2, dy + 2, 0xB0000000); r.srodek(nick, Styl.DUZA, sr, dy, Styl.akcent);
            String t = "Czas gry: " + czas(pl.licho.Zegar.ms() - Licho.dolaczyl);
            r.srodek(t, Styl.MALA, sr + 1, dy + 32, 0xB0000000); r.srodek(t, Styl.MALA, sr, dy + 30, Styl.POMOC);
        }
        r.koniec();
        if (rendersNowPlayingToast()) NowPlayingToast.renderToast(g, font);
    }
    /** Nazwa świata albo serwera i to, co warto o nim wiedzieć. */
    private String gdzie() {
        long dzien = minecraft.level.getDayTime() / 24000 + 1;
        if (minecraft.hasSingleplayerServer()) return minecraft.getSingleplayerServer().getWorldData().getLevelName() + ", dzień " + dzien;
        var s = minecraft.getCurrentServer();
        int ile = minecraft.player.connection.getOnlinePlayers().size();
        var ja = minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
        return (s == null ? "Serwer" : s.name) + ", " + (ile == 1 ? "jesteś sam" : "graczy: " + ile) + (ja == null || ja.getLatency() <= 0 ? "" : ", ping " + ja.getLatency() + " ms");
    }
    private static String czas(long ms) { long m = ms / 60000; return m < 1 ? "mniej niż minuta" : m < 60 ? m + " min" : m / 60 + " godz. " + m % 60 + " min"; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (e.button() != 0) return false;
        float s = lista.skala > 0 ? lista.skala : Styl.SKALE[r.skala], gs = minecraft.getWindow().getGuiScale(), x = (float) e.x() * gs / s, y = (float) e.y() * gs / s;
        if (lista.klik(r, x, y)) return true;
        ciagnie = Moduly.PAUZA_POSTAC.v && e.x() * gs > minecraft.getWindow().getWidth() * .5f;
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (ciagnie) { obrotCel += (float) dx * minecraft.getWindow().getGuiScale() * .6f; obrot = obrotCel; } return ciagnie; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { ciagnie = false; return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (lista.klawisz(e)) return true;
        if (e.key() == Moduly.MENU_KL.v) { minecraft.setScreen(Menu.naStart(this)); Dzwieki.powieka(true); return true; }
        return super.keyPressed(e);
    }
}
