package pl.licho.szybko;

import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.SimpleFrustum;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector4f;
import pl.licho.ust.Moduly;

/**
 * Lista widocznych kawałków świata liczona z małym zapasem na boki. Dopóki obraz mieści się w zapasie, lista jest dobra
 * i nie trzeba przeszukiwać świata od nowa przy każdym drgnięciu myszy.
 */
public final class Widok {
    private static final float SZERZEJ = .90f, WSTECZ = 1.6f;
    private static final long NAJDLUZEJ = 200_000_000L;
    private static final Vector4f[] BOKI = {new Vector4f(), new Vector4f(), new Vector4f(), new Vector4f()};
    private static final Matrix4f A = new Matrix4f(), B = new Matrix4f();
    private static final Vector4f R = new Vector4f();
    private static double x, y, z;
    private static int sx, sy, sz;
    private static float mgla;
    private static long od;
    private static boolean jest;
    private Widok() { }

    public static boolean wl() { return Moduly.PRZYSP.wl && Moduly.PRZ_WIDOK.v && !pl.licho.efekt.Shadery.wl(); }
    public static void zapomnij() { jest = false; }

    private static int s(double v) { return (int) Math.floor(v) >> 4; }

    /** Czy to, co widać teraz, mieści się w ostatnio policzonym zapasie. */
    public static boolean wystarczy(Camera k, ChunkRenderMatrices m, float zasieg) {
        if (!jest || !wl() || zasieg != mgla || System.nanoTime() - od > NAJDLUZEJ) return false;
        Vec3 p = k.position();
        if (s(p.x) != sx || s(p.y) != sy || s(p.z) != sz) return false;
        float dx = (float) (p.x - x), dy = (float) (p.y - y), dz = (float) (p.z - z);
        for (Vector4f b : BOKI) if (b.x * dx + b.y * dy + b.z * dz + b.w < .15f) return false;
        A.set(m.projection()).mul(m.modelView()).invert();
        for (int i = 0; i < 4; i++) {
            // Kierunek do rogu ekranu: różnica punktu dalekiego i bliskiego.
            float ex = (i & 1) == 0 ? -1 : 1, ey = (i & 2) == 0 ? -1 : 1;
            A.transform(ex, ey, 1, 1, R); float qx = R.x / R.w, qy = R.y / R.w, qz = R.z / R.w;
            A.transform(ex, ey, -1, 1, R); qx -= R.x / R.w; qy -= R.y / R.w; qz -= R.z / R.w;
            for (Vector4f b : BOKI) if (b.x * qx + b.y * qy + b.z * qz < 0) return false;
        }
        return true;
    }
    /** Kamera się ruszyła. Zwraca, czy listę trzeba policzyć od nowa. */
    public static boolean ruch(Camera k, ChunkRenderMatrices m, float zasieg) { return !wystarczy(k, m, zasieg); }

    // Żądania przebudowy od samego Sodium (także usunięcie sekcji) zawsze
    // obsługuje Sodium w bieżącej klatce. Oszczędzamy tylko na ruchach kamery.
    public static Viewport szerszy(Viewport v, Camera k, ChunkRenderMatrices m, float zasieg) {
        if (!wl()) { jest = false; return v; }
        Vec3 p = k.position();
        x = p.x; y = p.y; z = p.z; sx = s(x); sy = s(y); sz = s(z); mgla = zasieg; od = System.nanoTime(); jest = true;
        B.scaling(SZERZEJ, SZERZEJ, 1).mul(m.projection()).translate(0, 0, -WSTECZ).mul(m.modelView());
        for (int i = 0; i < 4; i++) { B.frustumPlane(i, BOKI[i]); }
        return new Viewport(new SimpleFrustum(new FrustumIntersection(B, false)), new Vector3d(x, y, z));
    }
}
