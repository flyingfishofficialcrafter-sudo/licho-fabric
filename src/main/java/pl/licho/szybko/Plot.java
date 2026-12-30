package pl.licho.szybko;

import com.mojang.blaze3d.buffers.GpuFence;
import org.lwjgl.opengl.GL33C;
import pl.licho.ust.Moduly;

/**
 * Jeden znacznik końca pracy karty na klatkę, wspólny dla wszystkich buforów i dla pilnowania kolejki klatek.
 * Gra stawia ich kilkanaście co klatkę, a każdy to osobne zatrzymanie sterownika.
 */
public final class Plot implements GpuFence {
    private static Plot teraz = new Plot(), ostatni;
    private long znak;
    private boolean minal;
    private int ile;
    private Plot() { }

    public static GpuFence nowy() { teraz.ile++; return teraz; }

    /** Tuż przed pokazaniem klatki. Od tej chwili znacznik obejmuje wszystko, co w niej narysowano. */
    public static void koniecKlatki() {
        if (Moduly.MYSZ.wl) { teraz.ile++; if (ostatni != null) ostatni.close(); ostatni = teraz; }
        if (teraz.ile == 0) return;
        teraz.postaw();
        teraz = new Plot();
    }
    /** Znacznik klatki, która właśnie poszła na ekran. Kto go bierze, ten go zamyka. */
    static Plot wez() { Plot p = ostatni; ostatni = null; return p; }

    private void postaw() { if (znak == 0 && !minal) znak = GL33C.glFenceSync(GL33C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0); }
    private void zdejmij() { if (znak != 0) { GL33C.glDeleteSync(znak); znak = 0; } minal = true; }

    @Override public boolean awaitCompletion(long ns) { return czekaj(ns, 0); }
    boolean czekaj(long ns, int jak) {
        if (minal) return true;
        // Bufor obrócił się trzy razy w jednej klatce: znacznik jest potrzebny od razu.
        if (znak == 0) { postaw(); GL33C.glFlush(); if (teraz == this) teraz = new Plot(); }
        int w = GL33C.glClientWaitSync(znak, jak, ns);
        if (w == GL33C.GL_TIMEOUT_EXPIRED) return false;
        if (w == GL33C.GL_WAIT_FAILED) throw new IllegalStateException("Karta nie odpowiada na znacznik klatki");
        zdejmij();
        return true;
    }
    @Override public void close() { if (--ile > 0 || teraz == this) return; zdejmij(); }
}
