package pl.licho.bron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.licho.Styl;

/** Broń na postaci: ta sama rzecz z daleka, dziesięć razy mniej trójkątów. Rysuje ją zwykły potok gry, więc działa też z shaderami. */
final class Lekki {
    static final class Czesc {
        final String id;
        final float ox, oy, oz;
        /** Na róg: x, y, z, u, v, nx, ny, nz. */
        final float[] rogi;
        /** Bit 0: stal, bit 1: świeci. */
        final byte[] co;
        private Czesc(float[] rogi, byte[] co) { id = "o"; ox = oy = oz = 0; this.rogi = rogi; this.co = co; }
        /** Broń z pikseli: tu jeden zapis to cały czworokąt, a u to kod koloru w palecie. */
        private Czesc(Piksele.Czesc c) { id = c.id; ox = c.ox; oy = c.oy; oz = 0; rogi = c.sciany(); co = null; }
        private Czesc(DataInputStream d) throws IOException {
            id = d.readUTF(); ox = d.readFloat(); oy = d.readFloat(); oz = d.readFloat();
            int n = d.readInt();
            rogi = new float[n * 24]; co = new byte[n];
            for (int i = 0; i < n * 3; i++) {
                for (int k = 0; k < 5; k++) rogi[i * 8 + k] = d.readFloat();
                for (int k = 5; k < 8; k++) rogi[i * 8 + k] = d.readByte() / 127f;
                co[i / 3] = d.readByte();
            }
        }
    }
    final Czesc[] czesci;
    final RenderType wzor, swiatlo;

    private Lekki(String id, DataInputStream d) throws IOException {
        piksele = false;
        czesci = new Czesc[d.readInt()];
        for (int i = 0; i < czesci.length; i++) czesci[i] = new Czesc(d);
        Identifier a = Styl.id("textures/bron/" + id + "_d.png"), b = Styl.id("textures/bron/" + id + "_e.png");
        wzor = RenderTypes.entityCutoutNoCull(a); swiatlo = RenderTypes.entityTranslucentEmissive(b);
    }
    private Identifier wlasnaA, wlasnaB;
    void zwolnij() { if (wlasnaA != null) { var t = net.minecraft.client.Minecraft.getInstance().getTextureManager(); t.release(wlasnaA); t.release(wlasnaB); wlasnaA = null; } }
    /** Zwykła rzecz na postaci. Druga tekstura ma tylko te punkty, które świecą. */
    Lekki(String klucz, Kolorki.Obraz o, boolean barwa) {
        piksele = false;
        int n = o.n;
        java.util.List<float[]> l = new java.util.ArrayList<>();
        java.util.List<Byte> c = new java.util.ArrayList<>();
        com.mojang.blaze3d.platform.NativeImage a = new com.mojang.blaze3d.platform.NativeImage(n, n, true), b = new com.mojang.blaze3d.platform.NativeImage(n, n, true);
        float gr = o.bok() / 2, w = .7071f;
        int[] sx = {1, 0, -1, 0}, sy = {0, 1, 0, -1}, rx = {1, 1, 0, 0, 1}, ry = {0, 1, 1, 0, 0};
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int e = o.swieci(x, y);
            a.setPixel(x, y, barwa && o.barwione[y * n + x] && o.p[y * n + x] != 0 ? o.jasny(y * n + x) : o.p[y * n + x]);
            b.setPixel(x, y, e == 0 ? 0 : (e == 2 ? 0xD0 : 0x38) << 24 | 0xFFFFFF);
            if (!o.jest(x, y)) continue;
            float u = (x + .5f) / n, v = (y + .5f) / n;
            for (int s = -2; s < 4; s++) {
                if (s >= 0 && o.jest(x + sx[s], y + sy[s])) continue;
                float h = s == -2 ? gr : -gr, nx = s < 0 ? 0 : (sx[s] + sy[s]) * w, ny = s < 0 ? 0 : (sx[s] - sy[s]) * w, nz = s == -2 ? 1 : s == -1 ? -1 : 0;
                float[][] r = new float[4][];
                for (int i = 0; i < 4; i++) {
                    float px = s < 0 ? x + (i == 1 || i == 2 ? 1 : 0) : x + rx[s + (i == 1 || i == 2 ? 1 : 0)], py = s < 0 ? y + (i > 1 ? 1 : 0) : y + ry[s + (i == 1 || i == 2 ? 1 : 0)];
                    r[i] = new float[] {o.mx(px, py), o.my(px, py), s < 0 ? h : i < 2 ? gr : -gr, u, v, nx, ny, nz};
                }
                byte k = (byte) ((barwa && o.barwione[y * n + x] ? 1 : 0) | (e > 0 ? 2 : 0));
                for (int i : new int[] {0, 1, 2, 0, 2, 3}) l.add(r[i]);
                c.add(k); c.add(k);
            }
        }
        float[] rogi = new float[l.size() * 8];
        for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, rogi, i * 8, 8);
        byte[] co = new byte[c.size()];
        for (int i = 0; i < co.length; i++) co[i] = c.get(i);
        czesci = new Czesc[] {new Czesc(rogi, co)};
        String nazwa = "kol_postac/" + klucz + (barwa ? "_k" : "");
        Identifier ia = wlasnaA = Styl.id(nazwa), ib = wlasnaB = Styl.id(nazwa + "_e");
        var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
        tm.register(ia, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "Licho: " + nazwa, a));
        tm.register(ib, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "Licho: " + nazwa + " blask", b));
        wzor = RenderTypes.entityCutoutNoCull(ia); swiatlo = RenderTypes.entityTranslucentEmissive(ib);
    }
    final boolean piksele;
    /** Ile kratek na postaci ma jeden centymetr broni. */
    float bok;
    Lekki(Piksele.Rzecz r) {
        piksele = true; bok = r.postac; Piksele.odswiez();
        czesci = new Czesc[r.czesci.length];
        for (int i = 0; i < czesci.length; i++) czesci[i] = new Czesc(r.czesci[i]);
        wzor = RenderTypes.entityCutoutNoCull(Piksele.PALETA); swiatlo = null;
    }
    /** Jeden przebieg w świetle świata; rząd palety mówi, z czego jest ostrze. */
    static void piksele(Czesc c, Matrix4f m, PoseStack.Pose p, VertexConsumer q, int rzad, int swiatlo) {
        Matrix4f x = new Matrix4f(p.pose()).mul(m);
        Matrix3f n = new Matrix3f(p.normal()).mul(new Matrix3f(m).normal());
        Vector3f v = new Vector3f(), w = new Vector3f();
        float[] r = c.rogi;
        for (int o = 0; o < r.length; o += 8) {
            x.transformPosition(r[o], r[o + 1], r[o + 2], v);
            if (o % 32 == 0) n.transform(r[o + 5], r[o + 6], r[o + 7], w).normalize();
            q.addVertex(v.x, v.y, v.z, -1, (r[o + 3] + .5f) / 66, (rzad + .5f) / Piksele.RZEDY, OverlayTexture.NO_OVERLAY, swiatlo, w.x, w.y, w.z);
        }
    }
    private Lekki() { piksele = false; czesci = new Czesc[0]; wzor = swiatlo = null; }
    /** Zamiast brakującego modelu: nic nie rysuje i nie przewraca gry. */
    static Lekki pusty() { return new Lekki(); }
    static Lekki wczytaj(String id) {
        if (Lekki.class.getResource("/assets/licho/bron/" + id + ".lod") == null) throw new IllegalStateException("Nie ma broni " + id);
        try (InputStream s = Lekki.class.getResourceAsStream("/assets/licho/bron/" + id + ".lod"); DataInputStream d = new DataInputStream(new BufferedInputStream(s, 1 << 16))) { return new Lekki(id, d); }
        catch (IOException e) { throw new IllegalStateException("Nie da się wczytać broni " + id, e); }
    }

    /** Dwa przebiegi: zwykły w świetle świata i drugi tylko dla miejsc, które świecą. */
    static void rysuj(Czesc c, Matrix4f m, PoseStack.Pose p, VertexConsumer q, boolean swieci, int kolor, int stal, int swiatlo) {
        Matrix4f x = new Matrix4f(p.pose()).mul(m);
        Matrix3f n = new Matrix3f(p.normal()).mul(new Matrix3f(m).normal());
        Vector3f v = new Vector3f(), w = new Vector3f();
        float[] r = c.rogi;
        for (int i = 0; i < c.co.length; i++) {
            if (swieci && (c.co[i] & 2) == 0) continue;
            int k = !swieci && (c.co[i] & 1) != 0 ? stal : kolor;
            // Potok gry rysuje czworokąty, więc trzeci róg idzie dwa razy.
            for (int j = 0; j < 4; j++) {
                int o = (i * 3 + Math.min(j, 2)) * 8;
                x.transformPosition(r[o], r[o + 1], r[o + 2], v);
                n.transform(r[o + 5], r[o + 6], r[o + 7], w).normalize();
                q.addVertex(v.x, v.y, v.z, k, r[o + 3], r[o + 4], OverlayTexture.NO_OVERLAY, swieci ? LightTexture.FULL_BRIGHT : swiatlo, w.x, w.y, w.z);
            }
        }
    }
}
