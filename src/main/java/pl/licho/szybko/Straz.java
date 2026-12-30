package pl.licho.szybko;

import net.minecraft.client.Minecraft;
import pl.licho.ust.Moduly;

/** Pilnuje liczby klatek: gdy spada, przycina ozdoby po trochu, a gdy jest zapas, oddaje je z powrotem. */
public final class Straz {
    /** 0 nic nie przycina, 4 przycina najmocniej. */
    private static int stopien;
    private static long od, zmiana;
    private static int klatki, dobrze;
    private Straz() { }

    public static void klatka(Minecraft mc) {
        pl.licho.ust.Tune.klatka(mc);
        if (!Moduly.PILNUJ.wl || mc.level == null) { stopien = dobrze = klatki = 0; od = 0; return; }
        long t = System.nanoTime();
        if (od == 0 || !mc.isWindowActive() || mc.screen != null || mc.getOverlay() != null) { od = t; klatki = 0; return; }
        klatki++;
        if (t - od < 1_000_000_000L) return;
        double fps = klatki * 1e9 / (t - od), cel = Math.min(Moduly.PILN_CEL.v, Ekran.najwyzej(mc) - 3);
        fps = pl.licho.ust.Tune.ucz(mc, fps);
        od = t; klatki = 0;
        if (fps < cel * .94) { dobrze = 0; if (stopien < 4 && t - zmiana > 1_500_000_000L) { stopien++; zmiana = t; } }
        else if (fps >= Math.min(cel * 1.15, Ekran.najwyzej(mc) * .975)) { if (++dobrze >= 6 && stopien > 0) { stopien--; dobrze = 0; zmiana = t; } }
        else dobrze = 0;
    }
    public static int stopien() { return stopien; }
    /** Ile ozdób zostaje: od całości do jednej czwartej. */
    public static float ile() { return 1 - stopien * .19f; }
    /** Najdalej rysowane istoty w kratkach. Gracze nigdy nie znikają przez strażnika. */
    public static double istoty() { return stopien == 0 ? 1e9 : 112 - stopien * 20; }
}
