package pl.licho.efekt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Rysowanie prostych kształtów w świecie. Współrzędne liczone od kamery. Zawsze z testem głębi: ściany zasłaniają. */
public final class Pedzel {
    static final com.mojang.blaze3d.pipeline.RenderPipeline PRZEZROCZYSTE = potok("przezroczyste", false), PELNE = potok("pelne", true);
    private static com.mojang.blaze3d.pipeline.RenderPipeline potok(String n, boolean glebia) {
        return RenderPipelines.register(com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET).withLocation(pl.licho.Styl.id("pipeline/" + n)).withCull(false).withDepthWrite(glebia).build());
    }

    /** Te same ustawienia co w grze, tylko bez kosztownego sortowania co klatkę. */
    public static final RenderType WYPELNIENIE = RenderType.create("licho_wypelnienie", RenderSetup.builder(PRZEZROCZYSTE).createRenderSetup());

    /** Pełne kolory z zapisem głębi, do rzeczy na postaci. */
    public static final RenderType WYPELNIENIE_ROGI = RenderType.create("licho_pelne", RenderSetup.builder(PELNE).createRenderSetup());

    public PoseStack.Pose p;
    public VertexConsumer q, l;
    private final Vector3f prawo = new Vector3f(), gora = new Vector3f();
    public double kx, ky, kz;

    void kamera(Quaternionf o, double x, double y, double z) {
        o.transform(1, 0, 0, prawo); o.transform(0, 1, 0, gora);
        kx = x; ky = y; kz = z;
    }

    public void w(float x, float y, float z, int k) { q.addVertex(p, x, y, z).setColor(k); }
    public void czworokat(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int k) { w(x0, y0, z0, k); w(x1, y1, z1, k); w(x2, y2, z2, k); w(x3, y3, z3, k); }

    /** Płaski prostokąt na ziemi. */
    public void ziemia(float x0, float z0, float x1, float z1, float y, int k) { czworokat(x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, k); }

    /** Kostka; rysowane są tylko trzy ściany widoczne z kamery. */
    public void kostka(float x, float y, float z, float s, int k) { pudelko(x - s, y - s, z - s, x + s, y + s, z + s, k, true); }
    public void pudelko(float x0, float y0, float z0, float x1, float y1, float z1, int k, boolean cienie) {
        if (y1 < 0) sciana(1, x0, y1, z0, x1, y1, z1, k); else if (y0 > 0) sciana(1, x0, y0, z0, x1, y0, z1, cienie ? ciemniej(k, .5f) : k);
        int kx = cienie ? ciemniej(k, .65f) : k, kz = cienie ? ciemniej(k, .82f) : k;
        if (x0 > 0) sciana(0, x0, y0, z0, x0, y1, z1, kx); else if (x1 < 0) sciana(0, x1, y0, z0, x1, y1, z1, kx);
        if (z0 > 0) sciana(2, x0, y0, z0, x1, y1, z0, kz); else if (z1 < 0) sciana(2, x0, y0, z1, x1, y1, z1, kz);
    }
    /** Wszystkie sześć ścian, do przezroczystego wypełnienia. */
    public void cale(float x0, float y0, float z0, float x1, float y1, float z1, int k) {
        sciana(1, x0, y0, z0, x1, y0, z1, k); sciana(1, x0, y1, z0, x1, y1, z1, k);
        sciana(0, x0, y0, z0, x0, y1, z1, k); sciana(0, x1, y0, z0, x1, y1, z1, k);
        sciana(2, x0, y0, z0, x1, y1, z0, k); sciana(2, x0, y0, z1, x1, y1, z1, k);
    }
    private void sciana(int os, float x0, float y0, float z0, float x1, float y1, float z1, int k) {
        if (os == 1) czworokat(x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0, k);
        else if (os == 0) czworokat(x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, k);
        else czworokat(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, k);
    }
    public static int ciemniej(int k, float f) { return k & 0xFF000000 | (int) ((k >> 16 & 255) * f) << 16 | (int) ((k >> 8 & 255) * f) << 8 | (int) ((k & 255) * f); }

    /** Prostokąt zwrócony do kamery, a..b i c..d to odległości od środka w prawo i w górę. */
    public void przodem(float x, float y, float z, float a, float b, float c, float d, int k) {
        czworokat(x + prawo.x * a + gora.x * c, y + prawo.y * a + gora.y * c, z + prawo.z * a + gora.z * c,
            x + prawo.x * b + gora.x * c, y + prawo.y * b + gora.y * c, z + prawo.z * b + gora.z * c,
            x + prawo.x * b + gora.x * d, y + prawo.y * b + gora.y * d, z + prawo.z * b + gora.z * d,
            x + prawo.x * a + gora.x * d, y + prawo.y * a + gora.y * d, z + prawo.z * a + gora.z * d, k);
    }
    /** Obrazek z pikseli zwrócony do kamery. */
    public void obraz(int[] biegi, int szer, int wys, float x, float y, float z, float px, int k) {
        for (int i = 0; i < biegi.length; i += 3) {
            float a = (biegi[i] - szer / 2f) * px, c = (wys / 2f - biegi[i + 1] - 1) * px;
            przodem(x, y, z, a, a + biegi[i + 2] * px, c, c + px, k);
        }
    }
    /** Pierścień z kwadratowych pikseli leżący na ziemi. */
    public void pierscien(float x, float y, float z, float r1, float r2, float px, int k) {
        int n = (int) Math.ceil(r2 / px);
        for (int i = -n; i < n; i++) {
            float zz = (i + .5f) * px, d = zz * zz;
            if (d >= r2 * r2) continue;
            int zew = Math.round((float) Math.sqrt(r2 * r2 - d) / px), wew = d >= r1 * r1 ? 0 : Math.round((float) Math.sqrt(r1 * r1 - d) / px);
            if (zew <= wew) continue;
            float z0 = z + i * px, z1 = z0 + px;
            if (wew == 0) ziemia(x - zew * px, z0, x + zew * px, z1, y, k);
            else { ziemia(x - zew * px, z0, x - wew * px, z1, y, k); ziemia(x + wew * px, z0, x + zew * px, z1, y, k); }
        }
    }

    public void linia(float x0, float y0, float z0, float x1, float y1, float z1, int k, float gr) {
        float nx = x1 - x0, ny = y1 - y0, nz = z1 - z0, d = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (d < 1e-5f) return;
        nx /= d; ny /= d; nz /= d;
        l.addVertex(p, x0, y0, z0).setColor(k).setNormal(p, nx, ny, nz).setLineWidth(gr);
        l.addVertex(p, x1, y1, z1).setColor(k).setNormal(p, nx, ny, nz).setLineWidth(gr);
    }
    public void ramka(float x0, float y0, float z0, float x1, float y1, float z1, int k, float gr) {
        podstawa(x0, y0, z0, x1, z1, k, gr); podstawa(x0, y1, z0, x1, z1, k, gr);
        linia(x0, y0, z0, x0, y1, z0, k, gr); linia(x1, y0, z0, x1, y1, z0, k, gr); linia(x0, y0, z1, x0, y1, z1, k, gr); linia(x1, y0, z1, x1, y1, z1, k, gr);
    }
    public void podstawa(float x0, float y, float z0, float x1, float z1, int k, float gr) { linia(x0, y, z0, x1, y, z0, k, gr); linia(x1, y, z0, x1, y, z1, k, gr); linia(x1, y, z1, x0, y, z1, k, gr); linia(x0, y, z1, x0, y, z0, k, gr); }
    public void rogi(float x0, float y0, float z0, float x1, float y1, float z1, int k, float gr) {
        float dx = (x1 - x0) * .28f, dy = (y1 - y0) * .2f, dz = (z1 - z0) * .28f;
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) == 0 ? x0 : x1, y = (i & 2) == 0 ? y0 : y1, z = (i & 4) == 0 ? z0 : z1;
            linia(x, y, z, x + ((i & 1) == 0 ? dx : -dx), y, z, k, gr);
            linia(x, y, z, x, y + ((i & 2) == 0 ? dy : -dy), z, k, gr);
            linia(x, y, z, x, y, z + ((i & 4) == 0 ? dz : -dz), k, gr);
        }
    }
    float x(double v) { return (float) (v - kx); }
    float y(double v) { return (float) (v - ky); }
    float z(double v) { return (float) (v - kz); }
    boolean widac(net.minecraft.client.renderer.culling.Frustum f, AABB b) { return f == null || f.isVisible(b); }
}
