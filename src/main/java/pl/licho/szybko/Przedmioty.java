package pl.licho.szybko;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.caffeinemc.mods.sodium.api.math.MatrixHelper;
import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.common.EntityVertex;
import net.caffeinemc.mods.sodium.client.model.quad.ModelQuadView;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import pl.licho.ust.Moduly;

/**
 * Model przedmiotu to kilkadziesiąt ścianek, a każda leży w pamięci w sześciu różnych miejscach i procesor czeka na każde z nich.
 * Tu wszystkie liczby jednego modelu leżą obok siebie i idą do bufora jedną paczką zamiast po jednej ściance.
 */
public final class Przedmioty {
    private static final int NARAZ = 64, B = EntityVertex.STRIDE;
    private static final long PAMIEC = MemoryUtil.nmemAllocChecked((long) NARAZ * 4 * B);
    private static final class Paczka {
        final int n;
        /** Po pięć liczb na róg: położenie i miejsce na teksturze. */
        final float[] rogi;
        final byte[] ktoraNormalna;
        final int[] normalne, swiatlo, barwa;
        final TextureAtlasSprite[] zywe;
        final int[] gotowe;
        Paczka(List<BakedQuad> l) {
            n = l.size(); rogi = new float[n * 20]; ktoraNormalna = new byte[n * 4]; swiatlo = new int[n]; barwa = new int[n];
            int[] nn = new int[n * 4]; int ile = 0;
            List<TextureAtlasSprite> z = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                BakedQuad b = l.get(i);
                ModelQuadView q = (ModelQuadView) (Object) b;
                swiatlo[i] = q.getMaxLightQuad(0); barwa[i] = b.isTinted() ? b.tintIndex() : -1;
                TextureAtlasSprite s = q.getSprite();
                if (s != null && SpriteUtil.INSTANCE.hasAnimation(s) && !z.contains(s)) z.add(s);
                for (int j = 0; j < 4; j++) {
                    int o = (i * 4 + j) * 5, m = q.getAccurateNormal(j), k = 0;
                    rogi[o] = q.getX(j); rogi[o + 1] = q.getY(j); rogi[o + 2] = q.getZ(j); rogi[o + 3] = q.getTexU(j); rogi[o + 4] = q.getTexV(j);
                    while (k < ile && nn[k] != m) k++;
                    if (k == ile) nn[ile++] = m;
                    ktoraNormalna[i * 4 + j] = (byte) k;
                }
            }
            normalne = ile > 127 ? null : java.util.Arrays.copyOf(nn, ile); gotowe = new int[ile]; zywe = z.toArray(new TextureAtlasSprite[0]);
        }
    }
    /** Ile modeli poszło paczką: dowód dla sprawdzianu, że ta droga naprawdę działa. */
    public static int uzyte;
    private Przedmioty() { }

    /** Prawda, gdy lista poszła do bufora paczką. Fałsz znaczy: rysuj po staremu. */
    public static boolean rysuj(PoseStack.Pose p, VertexConsumer c, List<BakedQuad> l, int[] kolory, int sw, int na) {
        if (l != Scianki.oddana || !Moduly.PRZ_PRZEDM.v) return false;
        VertexBufferWriter w = VertexBufferWriter.tryOf(c);
        if (w == null) return false;
        Object[] gdzie = Scianki.oddanePaczki;
        Paczka d = (Paczka) gdzie[Scianki.oddanaMaska];
        if (d == null) gdzie[Scianki.oddanaMaska] = d = new Paczka(l);
        if (d.normalne == null) return false;
        uzyte++;
        if (d.n == 0) return true;
        for (TextureAtlasSprite s : d.zywe) SpriteUtil.INSTANCE.markSpriteActive(s);
        int[] g = d.gotowe;
        for (int i = 0; i < g.length; i++) g[i] = MatrixHelper.transformNormal(p.normal(), false, d.normalne[i]);
        Matrix4f m = p.pose();
        float a0 = m.m00(), a1 = m.m01(), a2 = m.m02(), b0 = m.m10(), b1 = m.m11(), b2 = m.m12(), c0 = m.m20(), c1 = m.m21(), c2 = m.m22(), d0 = m.m30(), d1 = m.m31(), d2 = m.m32();
        float[] r = d.rogi;
        byte[] kn = d.ktoraNormalna;
        for (int od = 0; od < d.n; od += NARAZ) {
            int ile = Math.min(NARAZ, d.n - od);
            long t = PAMIEC;
            for (int i = od; i < od + ile; i++) {
                int k = d.barwa[i], kol = k < 0 ? -1 : ColorARGB.toABGR(k < kolory.length ? kolory[k] : -1), e = d.swiatlo[i];
                int s = e == 0 ? sw : Math.max(e & 65535, sw & 65535) | Math.max(e >> 16 & 65535, sw >> 16 & 65535) << 16;
                for (int j = i * 4, o = j * 5, kon = j + 4; j < kon; j++, o += 5, t += B) {
                    float x = r[o], y = r[o + 1], z = r[o + 2];
                    EntityVertex.write(t, a0 * x + (b0 * y + (c0 * z + d0)), a1 * x + (b1 * y + (c1 * z + d1)), a2 * x + (b2 * y + (c2 * z + d2)), kol, r[o + 3], r[o + 4], na, s, g[kn[j]]);
                }
            }
            try (MemoryStack st = MemoryStack.stackPush()) { w.push(st, PAMIEC, ile * 4, EntityVertex.FORMAT); }
        }
        return true;
    }
}
