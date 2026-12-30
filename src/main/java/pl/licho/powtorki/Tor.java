package pl.licho.powtorki;

import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.util.Mth;

/** Droga własnej postaci z całego nagrania. Leży w pamięci, bo kamera pyta o dowolną chwilę. */
final class Tor {
    private int n, m;
    private int[] t = new int[4096], ot = new int[8192];
    private double[] p = new double[4096 * 3];
    private float[] k = new float[4096 * 2], ok = new float[8192 * 2];
    private byte[] f = new byte[4096 * 3];
    double x, y, z; int wejscie, stan, slot;

    void stan(int kiedy, byte[] b) {
        if (n == t.length) { t = Arrays.copyOf(t, n * 2); p = Arrays.copyOf(p, n * 6); k = Arrays.copyOf(k, n * 4); f = Arrays.copyOf(f, n * 6); }
        ByteBuffer w = ByteBuffer.wrap(b); t[n] = kiedy;
        for (int i = 0; i < 3; i++) p[n * 3 + i] = w.getDouble(); for (int i = 0; i < 2; i++) k[n * 2 + i] = w.getFloat(); for (int i = 0; i < 3; i++) f[n * 3 + i] = w.get();
        n++;
    }
    void obrot(int kiedy, byte[] b) {
        if (m == ot.length) { ot = Arrays.copyOf(ot, m * 2); ok = Arrays.copyOf(ok, m * 4); }
        ByteBuffer w = ByteBuffer.wrap(b); ot[m] = kiedy; ok[m * 2] = w.getFloat(); ok[m * 2 + 1] = w.getFloat(); m++;
    }
    private static int przed(int[] t, int n, double kiedy) { int a = 0, b = n - 1; while (a < b) { int s = a + b + 1 >>> 1; if (t[s] <= kiedy) a = s; else b = s - 1; } return a; }

    /** Miejsce w danej chwili, między dwoma zapisami po prostej. Teleport zostaje skokiem. */
    boolean w(double kiedy) {
        if (n == 0) return false;
        int i = przed(t, n, kiedy), j = Math.min(i + 1, n - 1); double d = t[j] - t[i], u = d <= 0 ? 0 : Mth.clamp((kiedy - Math.max(t[i], t[j] - 55)) / Math.min(d, 55), 0, 1);
        double a = p[i * 3], b = p[i * 3 + 1], c = p[i * 3 + 2], dx = p[j * 3] - a, dy = p[j * 3 + 1] - b, dz = p[j * 3 + 2] - c;
        if (dx * dx + dy * dy + dz * dz > 100) u = 0;
        x = a + dx * u; y = b + dy * u; z = c + dz * u; wejscie = f[i * 3]; stan = f[i * 3 + 1]; slot = f[i * 3 + 2]; return true;
    }
    float yaw, pitch;
    boolean patrzy(double kiedy) {
        if (m == 0) { if (n == 0) return false; int i = przed(t, n, kiedy); yaw = k[i * 2]; pitch = k[i * 2 + 1]; return true; }
        int i = przed(ot, m, kiedy), j = Math.min(i + 1, m - 1); double d = ot[j] - ot[i]; float u = d <= 0 ? 0 : (float) Mth.clamp((kiedy - Math.max(ot[i], ot[j] - 40)) / Math.min(d, 40), 0, 1), a = ok[i * 2], c = ok[i * 2 + 1];
        yaw = a + Mth.wrapDegrees(ok[j * 2] - a) * u; pitch = c + (ok[j * 2 + 1] - c) * u; return true;
    }
}
