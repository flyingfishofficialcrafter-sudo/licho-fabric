package pl.licho.start;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import pl.licho.Dzwieki;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.konto.Konta;
import pl.licho.konto.Microsoft;
import pl.licho.mixin.DisconnectedScreenAccessor;

/** Serwer chciał sprawdzić konto u Mojang, a gra nie ma czym tego potwierdzić. Zamiast „Invalid session” widać, co zrobić. */
public final class EkranSesji extends Screen {
    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("licho-premium.json");
    private static final int SZER = 640;
    /** Serwer, na który gracz właśnie wchodził. */
    public static ServerData serwer;

    private final Screen wroc;
    private final Rys r = new Rys();
    private final String tytul;
    private final List<String> tresc;
    private final List<Guzik> guziki = new java.util.ArrayList<>();
    private float mx, my;
    private record Guzik(String t, Runnable co, int[] p) { }

    /** Zwraca null, gdy powód rozłączenia był inny. */
    public static Screen zamiast(DisconnectedScreen s) {
        DisconnectedScreenAccessor a = (DisconnectedScreenAccessor) s;
        return zlaSesja(a.licho$powod().reason()) ? new EkranSesji(a.licho$wroc()) : null;
    }
    private static boolean zlaSesja(Component c) {
        if (!(c.getContents() instanceof TranslatableContents t)) return false;
        if (t.getKey().equals("disconnect.loginFailedInfo.invalidSession") || t.getKey().equals("multiplayer.disconnect.unverified_username")) return true;
        for (Object o : t.getArgs()) if (o instanceof Component k && zlaSesja(k)) return true;
        return false;
    }

    public EkranSesji(Screen wroc) {
        super(Component.literal(pl.licho.Jezyk.t("Serwer sprawdza konto"))); this.wroc = wroc;
        String ja = Minecraft.getInstance().getUser().getName(), moje = Konta.kupionyNick();
        if (!Konta.bezKlucza() || moje == null || Microsoft.gotowe() && moje.equalsIgnoreCase(ja)) {
            tytul = "Logowanie wygasło";
            tresc = List.of("Serwer nie mógł sprawdzić konta " + ja + " u Mojang.", "Zamknij grę i włącz ją jeszcze raz z launchera.");
            guziki.add(new Guzik("Zamknij grę", () -> minecraft.stop(), new int[4]));
        } else if (Microsoft.gotowe()) {
            tytul = "Ten nick trzeba potwierdzić";
            tresc = List.of("Serwer pyta Mojang o konto " + ja + ", a Ty grasz na samym nicku.", "Zmień konto na " + moje + " i wejdź jeszcze raz.");
            guziki.add(new Guzik("Zmień konto", () -> minecraft.setScreen(new EkranKont(wroc)), new int[4]));
        } else if (moje.equalsIgnoreCase(ja)) {
            tytul = "Serwer sprawdza Twoje konto";
            tresc = List.of(ja + " to kupione konto, więc serwer pyta o nie Mojang. Gra włączona prosto z Licho nie może jeszcze tego potwierdzić.", "Zamknę grę i otworzę launcher Minecrafta. Wciśnij tam Graj, a Licho samo wejdzie na ten serwer.");
            guziki.add(new Guzik("Przełącz i wejdź", this::przelacz, new int[4]));
        } else {
            tytul = "Ten nick trzeba potwierdzić";
            tresc = List.of("Serwer pyta Mojang o konto " + ja + ", a Ty grasz na samym nicku.", "Wybierz inny nick albo wejdź jako " + moje + " przez launcher Minecrafta.");
            guziki.add(new Guzik("Wejdź jako " + moje, this::przelacz, new int[4]));
            guziki.add(new Guzik("Zmień nick", () -> minecraft.setScreen(new EkranKont(wroc)), new int[4]));
        }
        guziki.add(new Guzik("Wróć", this::onClose, new int[4]));
    }

    /** Zostawia launcherowi znak, żeby po zamknięciu gry otworzył launcher Minecrafta. */
    private void przelacz() {
        JsonObject o = new JsonObject(); o.addProperty("kiedy", System.currentTimeMillis() / 1000);
        if (serwer != null) { o.addProperty("ip", serwer.ip); o.addProperty("nazwa", serwer.name); }
        try { Files.writeString(PLIK, o.toString()); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się zapisać przejścia na konto premium"); }
        String exe = System.getProperty("licho.launcher.exe", "");
        if (!exe.isEmpty()) try { new ProcessBuilder(exe).start(); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się otworzyć launchera"); }
        minecraft.stop();
    }
    /** Po przejściu gra sama wchodzi na zapamiętany serwer. Tylko raz i tylko na koncie, które da się sprawdzić. */
    static boolean dokoncz(Screen s) {
        if (Konta.bezKlucza() || !Files.exists(PLIK)) return false;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(PLIK)).getAsJsonObject(); Files.delete(PLIK);
            if (!o.has("ip") || Math.abs(System.currentTimeMillis() / 1000 - o.get("kiedy").getAsLong()) > 1800 || !Minecraft.getInstance().allowsMultiplayer()) return false;
            ServerData d = new ServerData(o.get("nazwa").getAsString(), o.get("ip").getAsString(), ServerData.Type.OTHER);
            ConnectScreen.startConnecting(s, Minecraft.getInstance(), ServerAddress.parseString(d.ip), d, false, null);
            return true;
        } catch (IOException | RuntimeException e) { return false; }
    }

    @Override public void onClose() { minecraft.setScreen(wroc); }
    @Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }
    @Override public void render(GuiGraphics g, int gx, int gy, float d) {
        Tlo.rysuj(g, false);
        int W = minecraft.getWindow().getWidth(), H = minecraft.getWindow().getHeight(), sk = Styl.skala(Math.min(H, W * 3 / 4), 1);
        float s = Styl.SKALE[sk]; int uw = Math.round(W / s), uh = Math.round(H / s);
        mx = (float) (minecraft.mouseHandler.xpos() * W / minecraft.getWindow().getScreenWidth() / s); my = (float) (minecraft.mouseHandler.ypos() * H / minecraft.getWindow().getScreenHeight() / s);
        r.start(g, sk, 0, 0);
        int w = Math.min(SZER, uw - 40), x = (uw - w) / 2, xw = x + 40, ww = w - 80, wys = 122 + 58 * guziki.size() + 22;
        List<List<String>> akapity = tresc.stream().map(a -> zawin(a, ww)).toList();
        for (var a : akapity) wys += a.size() * 24 + 14;
        int y = (uh - wys) / 2;
        r.okno(x, y, w, wys, 3);
        r.oko(xw, y + 36, 4, Rys.mrug(0), 0, Styl.akcent, Styl.CZERN);
        r.duzy(tytul, xw + 76, y + 46, Styl.BIEL); y += 102;
        for (int i = 0; i < akapity.size(); i++) { for (String l : akapity.get(i)) { r.duzy(l, xw, y, i == 0 ? Styl.SZARY : Styl.BIEL); y += 24; } y += 14; }
        for (int i = 0; i < guziki.size(); i++) {
            Guzik k = guziki.get(i); int[] p = k.p; p[0] = xw; p[1] = y; p[2] = ww; p[3] = 48; y += 58;
            boolean zolty = i == 0 || nad(p);
            if (zolty) r.zolta(p[0], p[1], p[2], p[3], 3, 1); else r.ciemna(p[0], p[1], p[2], p[3], 3);
            r.srodek(k.t, Styl.DUZA, p[0] + p[2] / 2, p[1] + 17, zolty ? Styl.naTle(Styl.akcent) : Styl.BIEL);
        }
        r.koniec();
    }
    private boolean nad(int[] p) { return mx >= p[0] && mx < p[0] + p[2] && my >= p[1] && my < p[1] + p[3]; }
    private List<String> zawin(String s, int w) { s = pl.licho.Jezyk.t(s);
        List<String> o = new java.util.ArrayList<>(); StringBuilder l = new StringBuilder();
        for (String a : s.split(" ")) { if (!l.isEmpty() && r.szer(l + " " + a, Styl.DUZA) > w) { o.add(l.toString()); l.setLength(0); } if (!l.isEmpty()) l.append(' '); l.append(a); }
        o.add(l.toString()); return o;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dwa) {
        if (e.button() != 0) return false;
        for (Guzik k : guziki) if (nad(k.p)) { Dzwieki.klik(); k.co.run(); return true; }
        return true;
    }
}
