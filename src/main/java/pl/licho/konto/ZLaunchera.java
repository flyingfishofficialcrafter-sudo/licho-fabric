package pl.licho.konto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import pl.licho.ust.GotoweWyglady;
import pl.licho.ust.Konfig;
import pl.licho.ust.Moduly;

/** Peleryna i gotowy wygląd wybrane w launcherze. Każdy wybór wchodzi raz, potem rządzą ustawienia w grze. */
public final class ZLaunchera {
    private static final Path PLIK = FabricLoader.getInstance().getGameDir().resolve("launcher").resolve("wyglad.json");
    private ZLaunchera() { }

    public static void wczytaj() {
        try {
            if (!Files.exists(PLIK)) return;
            JsonObject j = JsonParser.parseString(Files.readString(PLIK)).getAsJsonObject();
            String nr = j.get("numer").getAsString(); if (nr.equals(Konfig.zLaunchera)) return;
            Konfig.zLaunchera = nr;
            if (j.has("zestaw")) { int z = j.get("zestaw").getAsInt(); if (z < 0) GotoweWyglady.cofnij(); else if (z < GotoweWyglady.NAZWY.length) GotoweWyglady.zestaw(z); }
            if (j.has("peleryna")) {
                int p = j.get("peleryna").getAsInt();
                Moduly.PELERYNA.wl = p >= 0;
                if (p >= 0 && p < Moduly.PEL_WZOR.nazwy.length) { Moduly.PEL_WZOR.v = p; Moduly.PEL_ODCIEN.v = 0; }
                Moduly.PELERYNA.poZmianie.run();
            }
            Konfig.zmieniono();
        } catch (java.io.IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("licho").warn("Pomijam wygląd z launchera", e); }
    }
}
