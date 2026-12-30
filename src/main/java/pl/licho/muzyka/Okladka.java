package pl.licho.muzyka;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Styl;

/** Okładka utworu pomniejszona do pikseli, jak obrazek z gry, i kolor, który jest na niej najmocniejszy. */
public final class Okladka {
    public static final Identifier DUZA = Styl.id("okladka/duza"), MALA = Styl.id("okladka/mala");
    public static final int BD = 64, BM = 24;
    private static byte[] teraz;
    private static boolean jest;
    /** Kolor z okładki; 0, gdy jej nie ma. */
    public static int kolor;
    private Okladka() { }

    private record Gotowa(NativeImage d, NativeImage m, int kolor) { }

    /** Czy jest co rysować dla tego utworu. Nowy obrazek otwiera się w tle. */
    public static boolean dla(Utwor u) {
        byte[] b = u == null ? null : u.okladka();
        if (b != teraz) {
            teraz = b; jest = false;
            if (b == null) kolor = 0;
            else CompletableFuture.supplyAsync(() -> zrob(b), Util.backgroundExecutor()).whenCompleteAsync((g, blad) -> {
                if (g == null) return;
                if (teraz != b) { g.d.close(); g.m.close(); return; }
                var tm = Minecraft.getInstance().getTextureManager();
                tm.register(DUZA, new DynamicTexture(() -> "Licho: okładka", g.d)); tm.register(MALA, new DynamicTexture(() -> "Licho: mała okładka", g.m));
                kolor = g.kolor; jest = true;
            }, Minecraft.getInstance());
        }
        return jest;
    }

    private static Gotowa zrob(byte[] b) {
        ByteBuffer we = MemoryUtil.memAlloc(b.length).put(b).flip();
        int[] w = new int[1], h = new int[1], k = new int[1];
        ByteBuffer o = null;
        try {
            if (!STBImage.stbi_info_from_memory(we, w, h, k) || (long) w[0] * h[0] > 40_000_000L) return null;
            o = STBImage.stbi_load_from_memory(we, w, h, k, 4);
            if (o == null) return null;
            int bok = Math.min(w[0], h[0]), x0 = (w[0] - bok) / 2, y0 = (h[0] - bok) / 2;
            NativeImage d = pomniejsz(o, w[0], x0, y0, bok, BD), m = pomniejsz(o, w[0], x0, y0, bok, BM);
            return new Gotowa(d, m, najmocniejszy(d));
        } finally { MemoryUtil.memFree(we); if (o != null) STBImage.stbi_image_free(o); }
    }
    private static NativeImage pomniejsz(ByteBuffer o, int w, int x0, int y0, int bok, int na) {
        NativeImage i = new NativeImage(na, na, false);
        for (int y = 0; y < na; y++) for (int x = 0; x < na; x++) {
            int xa = x0 + x * bok / na, xb = Math.max(xa + 1, x0 + (x + 1) * bok / na), ya = y0 + y * bok / na, yb = Math.max(ya + 1, y0 + (y + 1) * bok / na);
            long r = 0, g = 0, b = 0; int n = 0;
            for (int q = ya; q < yb; q++) for (int p = xa; p < xb; p++) { int j = (q * w + p) * 4; r += o.get(j) & 255; g += o.get(j + 1) & 255; b += o.get(j + 2) & 255; n++; }
            i.setPixel(x, y, 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
        }
        return i;
    }
    private static int najmocniejszy(NativeImage d) {
        float[] waga = new float[24], r = new float[24], g = new float[24], b = new float[24];
        for (int y = 0; y < BD; y++) for (int x = 0; x < BD; x++) {
            int c = d.getPixel(x, y); float R = (c >> 16 & 255) / 255f, G = (c >> 8 & 255) / 255f, B = (c & 255) / 255f, mx = Math.max(R, Math.max(G, B)), mn = Math.min(R, Math.min(G, B)), dl = mx - mn;
            if (mx < .22f || dl < .10f) continue;
            float hu = (mx == R ? (G - B) / dl + (G < B ? 6 : 0) : mx == G ? (B - R) / dl + 2 : (R - G) / dl + 4) * 4, s = dl / mx, wg = s * s * mx; int i = Math.min(23, (int) hu);
            waga[i] += wg; r[i] += R * wg; g[i] += G * wg; b[i] += B * wg;
        }
        int n = 0; for (int i = 1; i < 24; i++) if (waga[i] > waga[n]) n = i;
        if (waga[n] < 12) return 0;
        float R = r[n] / waga[n], G = g[n] / waga[n], B = b[n] / waga[n], mx = Math.max(R, Math.max(G, B)), j = Math.max(1, .92f / mx);
        float jas = .3f * R * j + .59f * G * j + .11f * B * j, do1 = jas < .42f ? (.42f - jas) / (1 - jas) : 0;
        return 0xFF000000 | kan(Mth.lerp(do1, R * j, 1)) << 16 | kan(Mth.lerp(do1, G * j, 1)) << 8 | kan(Mth.lerp(do1, B * j, 1));
    }
    private static int kan(float v) { return Mth.clamp(Math.round(v * 255), 0, 255); }
}
