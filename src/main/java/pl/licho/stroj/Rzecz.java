package pl.licho.stroj;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3f;

/** Jedna rzecz do noszenia: kości, ściany i ruchy. Format i ruchy pochodzą z VenSkrzydła (autor: Wexvit). */
final class Rzecz {
    /** Na ścianę: cztery rogi, a w każdym x, y, z, u, v i kierunek. Gładkie rzeczy mają w każdym rogu inny. */
    static final int ROG = 8, SCIANA = 4 * ROG, WART = 9;
    record Kosc(int rodzic, Vector3f piwot, float[] obrot, int bok, float[] zwykle, float[] swieci) { }
    record Koniec(int kosc, Vector3f p) { }
    /** Ruch jednej kości: chwile, wartości (obrót, przesunięcie, rozciągnięcie), nachylenia i rodzaj przejścia. */
    static final class Sciezka {
        final float[] t; final float[][] w, s; final byte[] e;
        Sciezka(DataInputStream d, int dl, boolean petla) throws IOException {
            int n = d.readUnsignedShort();
            t = new float[n]; w = new float[n][WART]; s = new float[n][WART]; e = new byte[n];
            for (int i = 0; i < n; i++) { t[i] = d.readFloat(); for (int k = 0; k < WART; k++) w[i][k] = d.readFloat(); e[i] = d.readByte(); }
            int o = n - 1;
            for (int i = 0; i < n; i++) {
                boolean brzeg = i == 0 || i == o;
                if (n < 2 || brzeg && !petla || !brzeg && (e[i] == 1 || e[i + 1] == 1)) continue;
                int a = brzeg ? o - 1 : i - 1, b = brzeg ? 1 : i + 1;
                float szer = t[b] - t[a] + (brzeg ? dl : 0);
                for (int k = 0; k < WART; k++) { float x = w[i][k] - w[a][k], y = w[b][k] - w[i][k]; s[i][k] = x * y <= 0 ? 0 : (x + y) / szer; }
            }
        }
        void wart(float c, float[] o) {
            int n = t.length - 1;
            if (c <= t[0] || c >= t[n]) { System.arraycopy(w[c <= t[0] ? 0 : n], 0, o, 0, WART); return; }
            int i = 0;
            while (c >= t[i + 1]) i++;
            float dl = t[i + 1] - t[i], u = (c - t[i]) / dl;
            float[] a = w[i], b = w[i + 1];
            if (e[i + 1] != 0) {
                float v = e[i + 1] == 1 ? u * u * u : e[i + 1] == 2 ? 1 - (1 - u) * (1 - u) * (1 - u) : u;
                for (int k = 0; k < WART; k++) o[k] = a[k] + (b[k] - a[k]) * v;
                return;
            }
            float u2 = u * u, u3 = u2 * u, h0 = 2 * u3 - 3 * u2 + 1, h1 = (u3 - 2 * u2 + u) * dl, h2 = 3 * u2 - 2 * u3, h3 = (u3 - u2) * dl;
            for (int k = 0; k < WART; k++) o[k] = h0 * a[k] + h1 * s[i][k] + h2 * b[k] + h3 * s[i + 1][k];
        }
    }
    static final class Klip {
        final int dl; final boolean petla; final Sciezka[] kosci;
        Klip(DataInputStream d, int n) throws IOException {
            dl = d.readUnsignedShort(); petla = d.readBoolean(); kosci = new Sciezka[n];
            for (int i = d.readUnsignedByte(); i > 0; i--) { int k = d.readUnsignedByte(); kosci[k] = new Sciezka(d, dl, petla); }
        }
        void wart(int kosc, double c, float[] o) {
            if (kosci[kosc] == null) { java.util.Arrays.fill(o, 0); return; }
            kosci[kosc].wart((float) (petla ? c % dl : Math.min(c, dl)), o);
        }
    }

    final String id;
    final float skala;
    final Vector3f mocowanie;
    final Kosc[] kosci;
    final Koniec[] konce;
    final Map<String, Klip> klipy = new HashMap<>();
    final boolean swieci;

    private static final Map<String, Rzecz> GOTOWE = new HashMap<>();
    static Rzecz daj(String id) { return GOTOWE.computeIfAbsent(id, Rzecz::new); }

    private Rzecz(String id) {
        this.id = id;
        try (InputStream s = Rzecz.class.getResourceAsStream("/assets/licho/stroj/" + id + ".bin"); DataInputStream d = new DataInputStream(new BufferedInputStream(s, 1 << 16))) {
            skala = d.readFloat(); mocowanie = wek(d);
            kosci = new Kosc[d.readUnsignedByte()];
            boolean sw = false;
            for (int i = 0; i < kosci.length; i++) {
                int r = d.readByte(); Vector3f p = wek(d); float[] o = {d.readFloat(), d.readFloat(), d.readFloat()}; int b = d.readByte();
                kosci[i] = new Kosc(r, p, o, b, sciany(d), sciany(d));
                sw |= kosci[i].swieci.length > 0;
            }
            swieci = sw;
            konce = new Koniec[d.readUnsignedByte()];
            for (int i = 0; i < konce.length; i++) konce[i] = new Koniec(d.readUnsignedByte(), wek(d));
            for (int i = d.readUnsignedByte(); i > 0; i--) { String n = d.readUTF(); klipy.put(n, new Klip(d, kosci.length)); }
        } catch (IOException e) { throw new IllegalStateException("Nie da się wczytać rzeczy " + id, e); }
    }
    private static Vector3f wek(DataInputStream d) throws IOException { return new Vector3f(d.readFloat(), d.readFloat(), d.readFloat()); }
    private static float[] sciany(DataInputStream d) throws IOException {
        int n = d.readUnsignedShort();
        boolean gladka = n >= 32768; // najstarszy bit: kierunek osobno w każdym rogu
        float[] o = new float[(n & 32767) * SCIANA];
        for (int i = 0; i < o.length; i += SCIANA) {
            for (int j = 0; j < SCIANA; j += ROG) {
                for (int k = 0; k < 3; k++) o[i + j + k] = d.readShort() / 128f;
                o[i + j + 3] = d.readUnsignedShort() / 65535f; o[i + j + 4] = d.readUnsignedShort() / 65535f;
                if (gladka) for (int k = 5; k < 8; k++) o[i + j + k] = d.readByte() / 127f;
            }
            if (!gladka) for (int k = 5; k < 8; k++) { float x = d.readByte() / 127f; for (int j = 0; j < SCIANA; j += ROG) o[i + j + k] = x; }
        }
        return o;
    }
}
