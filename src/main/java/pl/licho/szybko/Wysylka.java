package pl.licho.szybko;

import com.mojang.blaze3d.GraphicsWorkarounds;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.lwjgl.system.MemoryUtil;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;

/**
 * Gra oddaje karcie każdą siatkę osobno przez sterownik, który ją kopiuje i czasem czeka. Tu wszystkie siatki klatki
 * trafiają jedna za drugą do pamięci widocznej dla karty, a rysowanie dostaje tylko numer pierwszego rogu.
 */
public final class Wysylka {
    private static final int NAJWIECEJ = 32 << 20;
    private static MappableRingBuffer krag;
    private static int ma = 2 << 20, zajete, chciane;
    private static boolean uzyty;
    /** Od którego rogu zaczyna się siatka oddana jako ostatnia. */
    public static int pierwszy;
    public static int uzyte;
    private Wysylka() { }

    public static GpuBuffer daj(ByteBuffer b, int rog) {
        pierwszy = 0;
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_WYSYLKA.v || Shadery.wl()) return null;
        int n = b.remaining(), skok = rog * 4, od = (zajete + skok - 1) / skok * skok;
        chciane = Math.max(chciane, od + n);
        GpuDevice d = RenderSystem.getDevice();
        if (krag == null) {
            if (GraphicsWorkarounds.get(d).alwaysCreateFreshImmediateBuffer()) return null;
            krag = new MappableRingBuffer(() -> "Licho: siatki klatki", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, ma);
        }
        if (od + n > krag.size()) return null;
        GpuBuffer k = krag.currentBuffer();
        try (GpuBuffer.MappedView w = d.createCommandEncoder().mapBuffer(k.slice(od, n), false, true)) { MemoryUtil.memCopy(MemoryUtil.memAddress(b), MemoryUtil.memAddress(w.data()), n); }
        zajete = od + n; uzyty = true; pierwszy = od / rog; uzyte++;
        return k;
    }
    /** Tuż przed pokazaniem klatki: następna pisze do kolejnego bufora, a gdy brakło miejsca, dostaje większy. */
    public static void koniec() {
        if (uzyty) { krag.rotate(); uzyty = false; }
        if (krag != null && chciane > krag.size() && krag.size() < NAJWIECEJ) {
            while (ma < chciane && ma < NAJWIECEJ) ma <<= 1;
            krag.close(); krag = null;
        }
        zajete = chciane = 0;
    }
}
