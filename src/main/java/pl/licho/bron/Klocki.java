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
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.licho.Styl;

/** Rzecz z klocków i pikseli. Ścianki rysuje zwykły potok gry, a każdy świecący piksel jest osobno, więc światło może po nich płynąć. */
final class Klocki {
    static final String[] EFEKTY = {"Stałe", "Tętno", "Fala", "Tęcza", "Iskrzenie", "Płomień"};
    static final RenderType SWIATLO = RenderTypes.eyes(Styl.id("textures/misc/bialy.png"));
    static final class Czesc {
        final char id;
        /** Na ściankę: cztery rogi po x, y, z, u, v. */
        final float[] sc;
        final byte[] scN;
        /** Na świecący piksel: cztery rogi po x, y, z. */
        final float[] sw;
        final int[] kol;
        /** Gra oświetla ściankę od strony, z której rogi idą przeciwnie do zegara, więc kolejność musi się zgadzać z normalną. */
        private void przod(int o, int n) {
            float ax = sc[o + 5] - sc[o], ay = sc[o + 6] - sc[o + 1], az = sc[o + 7] - sc[o + 2], bx = sc[o + 15] - sc[o], by = sc[o + 16] - sc[o + 1], bz = sc[o + 17] - sc[o + 2];
            if ((ay * bz - az * by) * scN[n] + (az * bx - ax * bz) * scN[n + 1] + (ax * by - ay * bx) * scN[n + 2] >= 0) return;
            for (int k = 0; k < 5; k++) { float t = sc[o + 5 + k]; sc[o + 5 + k] = sc[o + 15 + k]; sc[o + 15 + k] = t; }
        }
        private Czesc(DataInputStream d) throws IOException {
            id = d.readUTF().charAt(0);
            int n = d.readInt();
            sc = new float[n * 20]; scN = new byte[n * 3];
            for (int i = 0; i < n; i++) { for (int k = 0; k < 20; k++) sc[i * 20 + k] = d.readFloat(); d.readFully(scN, i * 3, 3); przod(i * 20, i * 3); }
            n = d.readInt();
            sw = new float[n * 12]; kol = new int[n];
            for (int i = 0; i < n; i++) { for (int k = 0; k < 12; k++) sw[i * 12 + k] = d.readFloat(); d.skipBytes(3); kol[i] = d.readInt(); }
        }
    }
    final Czesc[] czesci;
    final RenderType wzor;

    private Klocki(String id, DataInputStream d) throws IOException {
        czesci = new Czesc[d.readInt()];
        for (int i = 0; i < czesci.length; i++) czesci[i] = new Czesc(d);
        wzor = RenderTypes.entityCutoutNoCull(Styl.id("textures/bron/ob/" + id + ".png"));
    }
    private Klocki() { czesci = new Czesc[0]; wzor = null; }
    /** Gdy pliku brakuje, nic nie rysuje i nie przewraca gry. */
    static Klocki wczytaj(String id) {
        try (InputStream s = Klocki.class.getResourceAsStream("/assets/licho/bron/ob/" + id + ".kl")) {
            if (s != null) return new Klocki(id, new DataInputStream(new BufferedInputStream(s, 1 << 16)));
            org.slf4j.LoggerFactory.getLogger("Licho").error("Brak modelu {}", id);
        } catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Licho").error("Nie da się wczytać modelu {}", id, e); }
        return new Klocki();
    }

    static void sciany(Czesc c, Matrix4f m, PoseStack.Pose p, VertexConsumer q, int swiatlo) {
        Matrix4f x = new Matrix4f(p.pose()).mul(m);
        Matrix3f n = new Matrix3f(p.normal()).mul(new Matrix3f(m).normal());
        Vector3f v = new Vector3f(), w = new Vector3f();
        for (int i = 0; i < c.scN.length / 3; i++) {
            n.transform(c.scN[i * 3], c.scN[i * 3 + 1], c.scN[i * 3 + 2], w).normalize();
            for (int j = 0; j < 4; j++) {
                int o = i * 20 + j * 5;
                x.transformPosition(c.sc[o], c.sc[o + 1], c.sc[o + 2], v);
                q.addVertex(v.x, v.y, v.z, -1, c.sc[o + 3], c.sc[o + 4], OverlayTexture.NO_OVERLAY, swiatlo, w.x, w.y, w.z);
            }
        }
    }
    /** Światło nie zna cieni, więc każda ścianka udaje, że patrzy w górę. kolor: -1 zostawia barwy modelu, inaczej wszystko świeci w tym kolorze. t to czas w tickach. */
    static void swiatla(Czesc c, Matrix4f m, PoseStack.Pose p, VertexConsumer q, int efekt, float t, int kolor, float moc) {
        Matrix4f x = new Matrix4f(p.pose()).mul(m);
        Vector3f v = new Vector3f();
        float tetno = .35f + .65f * (.5f + .5f * Mth.sin(t * .14f));
        for (int i = 0; i < c.kol.length; i++) {
            int o = i * 12, k = c.kol[i];
            float cx = (c.sw[o] + c.sw[o + 6]) / 2 + (c.sw[o + 2] + c.sw[o + 8]) / 2, cy = (c.sw[o + 1] + c.sw[o + 7]) / 2, a = 1, bialy = 0;
            if (kolor != -1) { float l = ((k >> 16 & 255) * .3f + (k >> 8 & 255) * .59f + (k & 255) * .11f) / 255; k = kolor; bialy = Math.max(0, l - .8f) * 2; }
            switch (efekt) {
                case 1 -> a = tetno;
                case 2 -> { float s = Math.max(0, Mth.sin((cx * .5f - cy) * .24f + t * .22f)); a = .28f + .72f * s * s; bialy = Math.max(bialy, (s - .93f) * 6); }
                case 3 -> { k = java.awt.Color.HSBtoRGB(((cx - cy) * .018f + t * .012f) % 1, .72f, 1); bialy = 0; }
                case 4 -> { float h = (i * 0x9E3779B9 >>> 8) / 16777216f, s = Math.max(0, Mth.sin(t * (.08f + .10f * h) + h * 40)); s *= s; a = .22f + .78f * s * s; bialy = Math.max(bialy, (s - .85f) * 4); }
                case 5 -> a = .52f + .48f * Mth.sin(cy * .55f - t * .42f + Mth.sin(cx * .8f + t * .1f) * 1.4f);
                default -> { }
            }
            int al = Math.round(255 * Math.min(1, a * moc));
            if (al < 10) continue;
            int r = k >> 16 & 255, g = k >> 8 & 255, b = k & 255;
            if (bialy > 0) { bialy = Math.min(1, bialy); r += (int) ((255 - r) * bialy); g += (int) ((255 - g) * bialy); b += (int) ((255 - b) * bialy); }
            int barwa = al << 24 | r << 16 | g << 8 | b;
            for (int j = 0; j < 4; j++) {
                x.transformPosition(c.sw[o + j * 3], c.sw[o + j * 3 + 1], c.sw[o + j * 3 + 2], v);
                q.addVertex(v.x, v.y, v.z, barwa, .5f, .5f, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0, 1, 0);
            }
        }
    }
}
