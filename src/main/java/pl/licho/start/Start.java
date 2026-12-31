package pl.licho.start;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.util.Mth;
import com.mojang.realmsclient.RealmsMainScreen;
import pl.licho.Dzwieki;
import pl.licho.Ikony;
import pl.licho.Licho;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.gui.Menu;
import pl.licho.ust.Konfig;
import pl.licho.ust.Moduly;

/** Ekran startowy: las, Twoja postać i wielkie Licho, które patrzy na kursor. */
public final class Start extends TitleScreen {

    private final Lista lista = new Lista();
    private final Rys r = new Rys();
    private float lx, ly;
    private String powod = "", party = "";
    private boolean lobby;

    @Override protected void init() {
        Minecraft mc = minecraft;
        lista.czysc(); powod = ""; party = pl.licho.siec.Party.podpis(); lobby = pl.licho.siec.Lobby.jest();
        boolean siec = mc.allowsMultiplayer();
        lista.dodaj(null, pl.licho.Jezyk.surowy(mc.getUser().getName()), "konta", () -> mc.setScreen(new EkranKont(this)));
        lista.przerwa();
        if (siec && Moduly.START_OSTATNI.v && !Konfig.ostatniIp.isEmpty()) lista.dodaj(Ikony.WROC, "Wróć na serwer", Konfig.ostatniNazwa, this::wroc);
        lista.dodaj(Ikony.GRACZ, "Jeden gracz", () -> mc.setScreen(new SelectWorldScreen(this)));
        if (siec) lista.dodaj(Ikony.SERWERY, "Serwery", () -> mc.setScreen(mc.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
        else powod = "To konto nie może teraz grać na serwerach.";
        if (siec && pl.licho.siec.Lobby.jest()) lista.dodaj(Ikony.DYMEK, "Party", party, () -> mc.setScreen(new pl.licho.siec.EkranParty(this)));
        lista.dodaj(Ikony.MIECZ, "Arena Licho", () -> mc.setScreen(new pl.licho.arena.Panel(this)));
        lista.dodaj(Ikony.GRAJ, "Powtórki", () -> mc.setScreen(new pl.licho.powtorki.EkranPowtorek(this)));
        lista.przerwa();
        lista.dodaj(Ikony.LICHO, "Ustawienia Licha", () -> { mc.setScreen(Menu.naStart(this)); Dzwieki.powieka(true); });
        lista.dodaj(Ikony.TRYB, "Ustawienia gry", () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        lista.przerwa();
        lista.dodaj(Ikony.DRZWI, "Wyjdź", mc::stop);
        if (Nowosci.sa()) { if (Nowosci.nieczytane()) lista.nowa = 0; lista.maly("Co nowego", () -> mc.setScreen(new Nowosci(this))); }
        lista.maly("Zmień tapetę", () -> { Tapety.nastepna(); Konfig.zmieniono(); });
        if (siec && mc.allowsRealms()) lista.maly("Realms", () -> mc.setScreen(new RealmsMainScreen(this)));
        lista.maly("Autorzy gry", () -> mc.setScreen(new net.minecraft.client.gui.screens.CreditsAndAttributionScreen(this)));
    }

    /** Po aktualizacji najpierw widać, co się zmieniło. Tylko raz. */
    @Override public void tick() { super.tick(); if(pl.licho.arena.Arena.auto(minecraft))return; if (lobby != pl.licho.siec.Lobby.jest() || !party.equals(pl.licho.siec.Party.podpis())) init(); if (Nowosci.poAktualizacji()) minecraft.setScreen(new Nowosci(this)); else EkranSesji.dokoncz(this); }

    private void wroc() {
        ServerData d = new ServerData(Konfig.ostatniNazwa, Konfig.ostatniIp, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(d.ip), d, false, null);
    }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }

    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        Tlo.rysuj(g, true);
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight();
        if (Moduly.START_POSTAC.v && W > H && Tlo.zPostacia()) postac(g, H);
        int sk = Styl.skala(Math.min(H, W * 3 / 4), 1);
        lista.dopasuj(W, H, sk, false, !powod.isEmpty());
        float s = lista.skala;
        int uh = Math.round(H / s), uw = Math.round(W / s);
        lx = (float) (minecraft.mouseHandler.xpos() * W / minecraft.getWindow().getScreenWidth() / s);
        ly = (float) (minecraft.mouseHandler.ypos() * H / minecraft.getWindow().getScreenHeight() / s);
        r.start(g, sk, 0, 0); lista.skala(r);
        Lista.cienPod(r, uw, uh, .86f, 0);
        r.pion(0, uh - 120, uw, 120, 0x0014110A, 0xD014110A);
        r.znak(lista.x + 15, lista.gora, lista.piksel, lx, lista.pelny);
        r.prost(lista.x + 15, lista.dolY - 17, 36, 2, Styl.akcent);
        r.prost(lista.x + 51, lista.dolY - 17, Lista.SZER - 51, 2, 0x705D5441);
        lista.rysuj(r, lx, ly);
        if (!powod.isEmpty()) Lista.cien(r, powod, lista.x + 15, lista.dolY - 30, Styl.akcent);
        if (uw > 1060) {
            String a = "Licho Client " + Licho.WERSJA + ", Minecraft " + SharedConstants.getCurrentVersion().name(), b = "Nieoficjalny klient. Minecraft należy do Mojang.";
            Lista.cien(r, a, uw - 28 - r.szer(a, Styl.MALA), lista.dolY - 21, Styl.POMOC);
            Lista.cien(r, b, uw - 28 - r.szer(b, Styl.MALA), lista.dolY, Styl.POMOC);
        }
        r.koniec();
    }

    /** Postać gracza stoi tyłem i patrzy na Licho. */
    private void postac(GuiGraphics g, int H) {
        float gs = minecraft.getWindow().getGuiScale();
        Postac.rysuj(g, Tlo.sr / gs, (Tlo.dol + Tlo.wy * .02f) / gs, Tlo.wy * .97f / gs, 180, -4, -Tlo.mx * .45f, Mth.clamp(-.22f + Tlo.my * .2f, -.5f, .3f), Moduly.BRON.wl);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (e.button() != 0) return false;
        float s = lista.skala > 0 ? lista.skala : Styl.SKALE[r.skala], gs = minecraft.getWindow().getGuiScale();
        if (!lista.klik(r, (float) e.x() * gs / s, (float) e.y() * gs / s) && Tlo.wLicho((float) e.x() * gs, (float) e.y() * gs)) Dzwieki.powieka(false);
        return true;
    }
    /** Obrazek upuszczony na okno od razu zostaje tapetą. */
    @Override public void onFilesDrop(List<java.nio.file.Path> p) { if (!p.isEmpty()) { String s = Tapety.dodaj(p.getFirst()); powod = s == null ? "" : s; Konfig.zmieniono(); } }
    @Override public boolean keyPressed(KeyEvent e) {
        if (lista.klawisz(e)) return true;
        if (e.key() == Moduly.MENU_KL.v) { minecraft.setScreen(Menu.naStart(this)); Dzwieki.powieka(true); return true; }
        return super.keyPressed(e);
    }
}
