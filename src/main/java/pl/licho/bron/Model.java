package pl.licho.bron;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Siatka i tekstury broni na karcie graficznej. Jednostka to centymetr, dłoń w zerze, ostrze w górę. */
final class Model {
    static final VertexFormat UKLAD = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("UV0", VertexFormatElement.UV0).add("Normal", VertexFormatElement.NORMAL).padding(1).build();
    private static final int POZIOMY = 4;

    /** Wszystko, co da się zrobić poza wątkiem gry: czytanie, rozpakowanie obrazów i ich pomniejszone wersje. */
    static final class Dane {
        final float[] ostrze = new float[4];
        final String[] id;
        final float[][] os, granice;
        final ByteBuffer[] punkty, indeksy;
        /** Kolor z energią, matowość ze stalą, normalna. */
        final ByteBuffer[][] obrazy = new ByteBuffer[3][POZIOMY];
        final int[] rozm = new int[3];
        int n;
        boolean piksele;

        Dane(String n) throws IOException {
            try (DataInputStream d = plik(n + ".bin")) {
                for (int i = 0; i < 4; i++) ostrze[i] = d.readFloat();
                int c = d.readInt();
                id = new String[c]; os = new float[c][4]; granice = new float[c][]; punkty = new ByteBuffer[c]; indeksy = new ByteBuffer[c];
                for (int i = 0; i < c; i++) {
                    id[i] = d.readUTF();
                    for (int j = 0; j < 3; j++) os[i][j] = d.readFloat();
                    int ile = d.readInt();
                    ByteBuffer b = MemoryUtil.memAlloc(ile * 24);
                    float[] g = granice[i] = new float[] {999, 999, 999, -999, -999, -999};
                    for (int k = 0; k < ile; k++) { for (int j = 0; j < 5; j++) { float v = d.readFloat(); b.putFloat(v); if (j < 3) { g[j] = Math.min(g[j], v); g[j + 3] = Math.max(g[j + 3], v); } } b.putInt(Integer.reverseBytes(d.readInt())); }
                    os[i][3] = Math.min(0, g[1]);
                    punkty[i] = b.flip();
                    ile = d.readInt();
                    b = MemoryUtil.memAlloc(ile * 4);
                    for (int k = 0; k < ile; k++) b.putInt(d.readInt());
                    indeksy[i] = b.flip();
                }
            }
            try (DataInputStream d = plik(n + ".tex")) {
                obraz(0, jpeg(d, 3), jpeg(d, 1)); obraz(1, jpeg(d, 3), jpeg(d, 1)); obraz(2, jpeg(d, 3), null);
            }
        }
        /** Broń z pikseli: same ściany, kolory bierze z palety. */
        Dane(Piksele.Rzecz r) {
            int c = r.czesci.length;
            piksele = true;
            id = new String[c]; os = new float[c][4]; granice = new float[c][]; punkty = new ByteBuffer[c]; indeksy = new ByteBuffer[c];
            ostrze[0] = r.px; ostrze[1] = r.py; ostrze[2] = r.kx; ostrze[3] = r.ky;
            for (int i = 0; i < c; i++) {
                id[i] = r.czesci[i].id; os[i][0] = r.czesci[i].ox; os[i][1] = r.czesci[i].oy;
                float[] s = r.czesci[i].sciany(), g = granice[i] = new float[] {999, 999, 999, -999, -999, -999};
                int n = s.length / 32;
                ByteBuffer b = MemoryUtil.memAlloc(n * 4 * 24), q = MemoryUtil.memAlloc(n * 6 * 4);
                for (int k = 0; k < n * 4; k++) {
                    int o = k * 8;
                    for (int j = 0; j < 5; j++) b.putFloat(s[o + j]);
                    b.put((byte) (s[o + 5] * 127)).put((byte) (s[o + 6] * 127)).put((byte) (s[o + 7] * 127)).put((byte) 0);
                    for (int j = 0; j < 3; j++) { g[j] = Math.min(g[j], s[o + j]); g[j + 3] = Math.max(g[j + 3], s[o + j]); }
                }
                for (int k = 0; k < n * 4; k += 4) q.putInt(k).putInt(k + 1).putInt(k + 2).putInt(k).putInt(k + 2).putInt(k + 3);
                os[i][3] = Math.min(0, g[1]);
                punkty[i] = b.flip(); indeksy[i] = q.flip();
            }
        }
        /** Płytka z obrazka: przód, tył i ścianki tam, gdzie obrazek się kończy. */
        Dane(Kolorki.Obraz o) {
            id = new String[] {"o"}; os = new float[1][4]; granice = new float[][] {{999, 999, 999, -999, -999, -999}}; punkty = new ByteBuffer[1]; indeksy = new ByteBuffer[1];
            this.n = o.n;
            int n = o.n, r = 256, k = r / n, scian = 0;
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) if (o.jest(x, y)) for (int s = -2; s < 4; s++) if (s < 0 || !o.jest(x + SX[s], y + SY[s])) scian++;
            ByteBuffer b = punkty[0] = MemoryUtil.memAlloc(scian * 4 * 24), q = indeksy[0] = MemoryUtil.memAlloc(scian * 6 * 4);
            float gr = o.bok() / 2, y0 = 999, y1 = -999, w = .7071f;
            byte[] c = new byte[r * r * 4], m = new byte[r * r * 4], z = new byte[r * r * 4];
            int nr = 0;
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                int kol = o.p[y * n + x], e = o.swieci(x, y);
                for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) {
                    int a = ((y * k + j) * r + x * k + i) * 4;
                    c[a] = (byte) (kol >> 16); c[a + 1] = (byte) (kol >> 8); c[a + 2] = (byte) kol; c[a + 3] = (byte) (e == 2 ? 255 : e == 1 ? 115 : 0);
                    m[a] = -1; m[a + 1] = (byte) 150; m[a + 3] = (byte) (o.barwione[y * n + x] ? 255 : 0);
                    z[a] = z[a + 1] = (byte) 128; z[a + 2] = -1; z[a + 3] = -1;
                }
                if (kol == 0) continue;
                if (e > 0) { y0 = Math.min(y0, o.my(x, y + 1)); y1 = Math.max(y1, o.my(x + 1, y)); }
                float u0 = (x + .1f) / n, u1 = (x + .9f) / n, v0 = (y + .1f) / n, v1 = (y + .9f) / n;
                for (int s = -2; s < 4; s++) {
                    if (s >= 0 && o.jest(x + SX[s], y + SY[s])) continue;
                    float h = s == -2 ? gr : -gr;
                    float[] xs = s < 0 ? new float[] {x, x + 1, x + 1, x} : new float[] {x + RX[s], x + RX[s + 1], x + RX[s + 1], x + RX[s]}, ys = s < 0 ? new float[] {y, y, y + 1, y + 1} : new float[] {y + RY[s], y + RY[s + 1], y + RY[s + 1], y + RY[s]};
                    float nx = s < 0 ? 0 : (SX[s] + SY[s]) * w, ny = s < 0 ? 0 : (SX[s] - SY[s]) * w, nz = s == -2 ? 1 : s == -1 ? -1 : 0;
                    for (int i = 0; i < 4; i++) {
                        float a = o.mx(xs[i], ys[i]), d = o.my(xs[i], ys[i]), f = s < 0 ? h : i < 2 ? gr : -gr;
                        b.putFloat(a).putFloat(d).putFloat(f).putFloat(i == 0 || i == 3 ? u0 : u1).putFloat(i < 2 ? v0 : v1).put((byte) (nx * 127)).put((byte) (ny * 127)).put((byte) (nz * 127)).put((byte) 0);
                        float[] g = granice[0];
                        g[0] = Math.min(g[0], a); g[3] = Math.max(g[3], a); g[1] = Math.min(g[1], d); g[4] = Math.max(g[4], d); g[2] = -gr; g[5] = gr;
                    }
                    q.putInt(nr).putInt(nr + 1).putInt(nr + 2).putInt(nr).putInt(nr + 2).putInt(nr + 3);
                    nr += 4;
                }
            }
            b.flip(); q.flip();
            os[0][3] = Math.min(0, granice[0][1]);
            ostrze[1] = Math.max(6, y0); ostrze[3] = Math.max(ostrze[1] + 6, y1);
            poziomy(0, r, c); poziomy(1, r, m); poziomy(2, r, z);
        }
        /** Cztery boki punktu: prawo, dół, lewo, góra, i rogi, między którymi leżą. */
        private static final int[] SX = {1, 0, -1, 0}, SY = {0, 1, 0, -1}, RX = {1, 1, 0, 0, 1}, RY = {0, 1, 1, 0, 0};
        private static DataInputStream plik(String n) { return new DataInputStream(new BufferedInputStream(Model.class.getResourceAsStream("/assets/licho/bron/" + n), 1 << 16)); }
        private static ByteBuffer jpeg(DataInputStream d, int kanaly) throws IOException {
            byte[] t = new byte[d.readInt()];
            d.readFully(t);
            ByteBuffer b = MemoryUtil.memAlloc(t.length).put(t).flip();
            try (MemoryStack s = MemoryStack.stackPush()) {
                IntBuffer w = s.mallocInt(1), h = s.mallocInt(1), k = s.mallocInt(1);
                ByteBuffer o = STBImage.stbi_load_from_memory(b, w, h, k, kanaly);
                if (o == null) throw new IOException("Uszkodzony obraz broni: " + STBImage.stbi_failure_reason());
                return o;
            } finally { MemoryUtil.memFree(b); }
        }
        private void obraz(int nr, ByteBuffer rgb, ByteBuffer alfa) {
            int r = (int) Math.round(Math.sqrt(rgb.remaining() / 3.0));
            rozm[nr] = r;
            byte[] c = new byte[rgb.remaining()], a = alfa == null ? null : new byte[r * r], x = new byte[r * r * 4];
            rgb.get(c); if (a != null) alfa.get(a);
            STBImage.stbi_image_free(rgb.rewind()); if (alfa != null) STBImage.stbi_image_free(alfa.rewind());
            for (int i = 0, n = r * r; i < n; i++) { x[i * 4] = c[i * 3]; x[i * 4 + 1] = c[i * 3 + 1]; x[i * 4 + 2] = c[i * 3 + 2]; x[i * 4 + 3] = a == null ? -1 : a[i]; }
            poziomy(nr, r, x);
        }
        private void poziomy(int nr, int r, byte[] x) {
            rozm[nr] = r;
            for (int p = 0; ; p++) {
                obrazy[nr][p] = MemoryUtil.memAlloc(x.length).put(x).flip();
                if (p == POZIOMY - 1) break;
                int s = r / 2;
                byte[] y = new byte[s * s * 4];
                for (int j = 0; j < s; j++) for (int i = 0; i < s; i++) for (int k = 0; k < 4; k++) {
                    int o = (j * 2 * r + i * 2) * 4 + k;
                    y[(j * s + i) * 4 + k] = (byte) ((x[o] & 255) + (x[o + 4] & 255) + (x[o + r * 4] & 255) + (x[o + r * 4 + 4] & 255) + 2 >> 2);
                }
                x = y; r = s;
            }
        }
        /** Po wgraniu, albo gdy nikt już tej broni nie chce. */
        void zwolnij() {
            for (ByteBuffer b : punkty) MemoryUtil.memFree(b);
            for (ByteBuffer b : indeksy) MemoryUtil.memFree(b);
            for (ByteBuffer[] o : obrazy) for (ByteBuffer b : o) MemoryUtil.memFree(b);
        }
    }

    static final class Czesc {
        /** dol: najniższy punkt, czyli koniec rączki. */
        final String id; final float ox, oy, oz, dol; final int ile;
        final GpuBuffer punkty, indeksy;
        /** Pudełko, w którym mieści się ta część: najmniejsze i największe x, y, z. */
        final float[] granice;
        Czesc(Dane d, int i) {
            GpuDevice g = RenderSystem.getDevice();
            granice = d.granice[i]; id = d.id[i]; ox = d.os[i][0]; oy = d.os[i][1]; oz = d.os[i][2]; dol = d.os[i][3]; ile = d.indeksy[i].remaining() / 4;
            punkty = g.createBuffer(() -> "Licho: broń", GpuBuffer.USAGE_VERTEX, d.punkty[i]);
            indeksy = g.createBuffer(() -> "Licho: broń", GpuBuffer.USAGE_INDEX, d.indeksy[i]);
        }
    }

    final Czesc[] czesci;
    /** Bok obrazka 16x16, z którego zrobiono płytkę; zero dla dużej broni. */
    final int n;
    /** Broń z obrazka 16x16 w palecie: bez tekstur, odbić i blasku. */
    final boolean piksele;
    /** Początek i czubek ostrza. */
    final float px, py, kx, ky;
    /** Skąd zaczyna się smuga. Kosa ma ostrze w poprzek drogi, więc jej smuga idzie od dłoni, a nie wzdłuż stali. */
    final float sx, sy;
    final GpuTextureView kolor, metal, normalna;
    private final GpuTexture[] tekstury = new GpuTexture[3];

    /** Wołane na wątku gry; samo kopiowanie na kartę. */
    Model(Dane d) {
        n = d.n; piksele = d.piksele;
        px = d.ostrze[0]; py = d.ostrze[1]; kx = d.ostrze[2]; ky = d.ostrze[3];
        float dx = kx - px, dy = ky - py;
        boolean wPoprzek = dx * kx + dy * ky < .8f * Math.sqrt((dx * dx + dy * dy) * (kx * kx + ky * ky));
        sx = wPoprzek ? kx * .08f : px; sy = wPoprzek ? ky * .08f : py;
        czesci = new Czesc[d.id.length];
        for (int i = 0; i < czesci.length; i++) czesci[i] = new Czesc(d, i);
        GpuDevice g = RenderSystem.getDevice();
        GpuTextureView[] w = new GpuTextureView[3];
        for (int i = 0; i < 3 && !piksele; i++) {
            int r = d.rozm[i];
            tekstury[i] = g.createTexture(() -> "Licho: broń", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, r, r, 1, POZIOMY);
            w[i] = g.createTextureView(tekstury[i]);
        }
        kolor = w[0]; metal = w[1]; normalna = w[2];
        dane = d;
    }
    private Dane dane;
    private int obraz, poziom, rzad;
    private static final int NARAZ = 1 << 21;
    /** Wgrywa kolejny kawałek tekstur, najwyżej 2 MB, żeby żadna klatka nie trwała dłużej. Zwraca true, gdy to już wszystko. */
    boolean dalej() {
        if (dane == null) return true;
        if (piksele) { dane.zwolnij(); dane = null; return true; }
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        for (int zostalo = NARAZ; zostalo > 0 && obraz < 3; ) {
            int r = dane.rozm[obraz] >> poziom, h = Math.min(r - rzad, Math.max(1, zostalo / (r * 4)));
            ByteBuffer b = dane.obrazy[obraz][poziom].duplicate().position(rzad * r * 4).limit((rzad + h) * r * 4);
            c.writeToTexture(tekstury[obraz], b.slice(), NativeImage.Format.RGBA, poziom, 0, 0, rzad, r, h);
            zostalo -= h * r * 4; rzad += h;
            if (rzad == r) { rzad = 0; if (++poziom == POZIOMY) { poziom = 0; obraz++; } }
        }
        if (obraz < 3) return false;
        dane.zwolnij(); dane = null;
        return true;
    }
    void zamknij() {
        if (dane != null) { dane.zwolnij(); dane = null; }
        for (Czesc c : czesci) { c.punkty.close(); c.indeksy.close(); }
        if (piksele) return;
        kolor.close(); metal.close(); normalna.close();
        for (GpuTexture t : tekstury) t.close();
    }
    Czesc czesc(String id) { for (Czesc c : czesci) if (c.id.equals(id)) return c; return null; }
}
