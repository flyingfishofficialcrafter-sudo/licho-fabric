package pl.licho;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.lwjgl.glfw.GLFW;
import pl.licho.efekt.NaGlowie;
import pl.licho.efekt.Swiat;
import pl.licho.gui.Menu;
import pl.licho.hud.Hud;
import pl.licho.ust.Konfig;
import pl.licho.ust.Modul;
import pl.licho.ust.Moduly;

/** Start klienta. */
public final class Licho implements ClientModInitializer {
    /** Numer z pliku moda, więc przy nowej wersji nie trzeba go tu poprawiać. */
    public static final String WERSJA = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("licho").orElseThrow().getMetadata().getVersion().getFriendlyString().split("\\+")[0];

    /** Pierwsze uruchomienie w pustym folderze: język z systemu i rozsądna grafika. Gra czyta ten plik zaraz potem. */
    private static void pierwszeUstawienia() {
        java.nio.file.Path p = FabricLoader.getInstance().getGameDir().resolve("options.txt");
        if (java.nio.file.Files.exists(p)) return;
        String s = "version:" + net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version() + "\n"
            + (java.util.Locale.getDefault().getLanguage().equals("pl") ? "lang:pl_pl\n" : "") + "maxFps:260\nenableVsync:false\nrenderDistance:12\nsimulationDistance:8\n";
        try { java.nio.file.Files.writeString(p, s); } catch (java.io.IOException ignored) { }
    }

    @Override public void onInitializeClient() {
        pierwszeUstawienia();
        pl.licho.arena.Arena.register();
        pl.licho.bron.Bron.wczytaj();
        Moduly.start();
        Konfig.wczytaj();
        pl.licho.konto.ZLaunchera.wczytaj();
        pl.licho.mixin.ItemTintSourcesAccessor.licho$zrodla().put(Styl.id("barwa"), pl.licho.bron.Kolorki.Barwa.KODEK);
        pl.licho.mixin.SpriteSourcesAccessor.licho$zrodla().put(Styl.id("kolorki"), pl.licho.bron.Kolorki.Zrodlo.KODEK);
        pl.licho.mixin.SpriteSourcesAccessor.licho$zrodla().put(Styl.id("kotwica"), pl.licho.bron.Obrona.Zrodlo.KODEK);
        for (var m : new pl.licho.ust.Modul[] {Moduly.BRON, Moduly.KOLORKI}) m.poZmianie = pl.licho.bron.Zbrojownia::wybrano;
        Moduly.KOLTRAF.poZmianie = Gra::kolorTrafienia;
        Hud.rejestruj();
        Swiat.rejestruj();
        pl.licho.efekt.Niebo.start();
        pl.licho.start.Tapety.start();
        pl.licho.efekt.Blask.start();
        pl.licho.efekt.Pogoda.start();
        pl.licho.efekt.Skora.start();
        pl.licho.bron.Kuznia.start();
        pl.licho.podglad.Podglad.start();
        pl.licho.bron.Obrona.start();
        pl.licho.efekt.Shadery.start();
        ClientTickEvents.END_CLIENT_TICK.register(Licho::tick);
        ResourceLoader.registerBuiltinPack(Styl.id("interfejs"), FabricLoader.getInstance().getModContainer("licho").orElseThrow(), Component.literal("Licho: przyciski i paski"), PackActivationType.DEFAULT_ENABLED);
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> { Konfig.odblokuj(mc); pl.licho.ust.Gotowe.zLaunchera(); pl.licho.ust.Studio.load(); pl.licho.bron.Zbrojownia.wybrano(); Gra.kolorTrafienia(); Gra.pilnujInterfejsu(mc); pl.licho.konto.Konta.start(); });
        ClientPlayConnectionEvents.JOIN.register((h, w, mc) -> {
            dolaczyl = Zegar.ms();
            ServerData d = mc.getCurrentServer();
            if (d != null && !d.isRealm() && !d.isLan()) { Konfig.ostatniNazwa = d.name; Konfig.ostatniIp = d.ip; Konfig.zmieniono(); }
            String p = d == null ? null : pl.licho.ust.Profile.wejscie(d.ip);
            if (p != null) mc.gui.setOverlayMessage(Component.literal(pl.licho.Jezyk.t("Włączam profil: ") + p), false);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Konfig.zapisz(true); pl.licho.siec.Licznik.koniec(); });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((typ, r, pomoc, ctx) -> { if (r instanceof AvatarRenderer<?> a) { pomoc.register(new NaGlowie(a)); pomoc.register(new pl.licho.stroj.Stroj(a)); } });
    }

    /** Kiedy gracz wszedł do tego świata albo na ten serwer. */
    public static long dolaczyl;

    private static void tick(Minecraft mc) {
        pl.licho.szybko.Takt.nr++;
        Konfig.tick();
        Paczki.tik(mc);
        pl.licho.konto.Skorka.takt();
        Swiat.tick();
        pl.licho.stroj.Stroj.tick();
        pl.licho.ust.Studio.tick(mc);
        Walka.tick(mc);
        pl.licho.gui.Sortowanie.tick();
        pl.licho.hud.Wyspa.tick();
        pl.licho.efekt.Pogoda.tick();
        Zoom.tick(mc); Rozgladanie.tick(mc);
        pl.licho.siec.Lobby.tick(); pl.licho.siec.Party.tick(); pl.licho.siec.Licznik.tick();
        pl.licho.start.Tapety.takt(); Menu.takt();
        // Po powrocie z launchera peleryna i zestaw wchodzą od razu, bez ponownego uruchamiania gry.
        boolean okno = mc.isWindowActive(); if (okno && !oknoBylo) pl.licho.konto.ZLaunchera.wczytaj(); oknoBylo = okno;
        pl.licho.arena.Arena.flush(mc);
    }

    private static boolean oknoBylo = true;
    /** Naciśnięcie klawisza w grze. Zwraca true, gdy klawisz obsłużył klient. */
    public static boolean klawisz(Minecraft mc, int k) {
        if (mc.level == null || k == GLFW.GLFW_KEY_UNKNOWN) return false;
        if (k == Moduly.MENU_KL.v) { otworzMenu(mc); return true; }
        if (k == GLFW.GLFW_KEY_F8) { mc.setScreen(new pl.licho.arena.Panel(null)); return true; }
        boolean cos = k == Moduly.RUCHY_KL.v && Moduly.RUCHY.wl && pl.licho.bron.Zbrojownia.pokaz();
        cos |= k == Moduly.SKRZYDLA_KL.v && pl.licho.stroj.Stroj.popis();
        if (k == Moduly.POW_KL.v && pl.licho.powtorki.Nagrywanie.znacznik("moment")) { Dzwieki.klik(); cos = true; }
        if (k == Moduly.PARTY_OKNO.v && pl.licho.siec.Lobby.jest()) { mc.setScreen(new pl.licho.siec.EkranParty(null)); return true; }
        if (k == Moduly.PARTY_CICHO.v && pl.licho.siec.Party.jest()) { Dzwieki.przelacznik(pl.licho.siec.Glos.wycisz()); cos = true; }
        if (Hud.MUZYKA.wl) cos |= muzyka(mc, k);
        cos |= k == Moduly.NAZ_KOLEGA.v && pl.licho.efekt.Nametagi.przelacz();
        for (Modul x : Moduly.WSZYSTKIE) if (x.skrot.v == k) { x.przelacz(); Dzwieki.przelacznik(x.wl); cos = true; }
        return cos;
    }
    private static boolean muzyka(Minecraft mc, int k) {
        if (k == Hud.M_OKNO.v) mc.setScreen(new pl.licho.gui.OknoMuzyki());
        else if (k == Hud.M_PAUZA.v) pl.licho.muzyka.Muzyka.przelacz();
        else if (k == Hud.M_DALEJ.v) pl.licho.muzyka.Muzyka.nastepny();
        else if (k == Hud.M_WSTECZ.v) pl.licho.muzyka.Muzyka.poprzedni();
        else return false;
        return true;
    }
    public static void otworzMenu(Minecraft mc) { mc.setScreen(Menu.naStart(null)); Dzwieki.powieka(true); }
}
