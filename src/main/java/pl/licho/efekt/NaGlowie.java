package pl.licho.efekt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Kapelusz i rogi na głowie gracza. Widzi je tylko właściciel klienta. */
public final class NaGlowie extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final PlayerModel model;

    public NaGlowie(RenderLayerParent<AvatarRenderState, PlayerModel> r) { super(r); model = r.getModel(); }

    @Override public void submit(PoseStack ps, SubmitNodeCollector c, int swiatlo, AvatarRenderState s, float a, float b) {
        if (Cialo.lapie || !Moduly.KAPELUSZ.wl && !Moduly.ROGI.wl) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || s.id != mc.player.getId() || s.isInvisible) return;
        ps.pushPose();
        model.root().translateAndRotate(ps);
        model.getHead().translateAndRotate(ps);
        if (Moduly.ROGI.wl) c.submitCustomGeometry(ps, Pedzel.WYPELNIENIE_ROGI, NaGlowie::rogi);
        if (Moduly.KAPELUSZ.wl) c.submitCustomGeometry(ps, Moduly.KAPELUSZ_STYL.v == 0 ? Pedzel.WYPELNIENIE_ROGI : Pedzel.WYPELNIENIE, NaGlowie::kapelusz);
        ps.popPose();
    }

    /** To samo na postaci w menu i w oknach z podglądem. */
    public static void wOknie(PoseStack ps, PlayerModel m, net.minecraft.client.renderer.MultiBufferSource b) {
        if (!Moduly.KAPELUSZ.wl && !Moduly.ROGI.wl) return;
        ps.pushPose();
        m.root().translateAndRotate(ps); m.getHead().translateAndRotate(ps);
        if (Moduly.ROGI.wl) rogi(ps.last(), b.getBuffer(Pedzel.WYPELNIENIE_ROGI));
        if (Moduly.KAPELUSZ.wl) kapelusz(ps.last(), b.getBuffer(Moduly.KAPELUSZ_STYL.v == 0 ? Pedzel.WYPELNIENIE_ROGI : Pedzel.WYPELNIENIE));
        ps.popPose();
    }

    private static void w(VertexConsumer v, PoseStack.Pose p, float x, float y, float z, int k) { v.addVertex(p, x, y, z).setColor(k); }

    /** Rogi jako zwężające się gałęzie: x, y, z i grubość w pikselach modelu, dla prawej strony. */
    private static final float[][][] KSZTALTY = {
        {{2.6f, -7.3f, -.3f, 1.35f, 4.2f, -9.6f, .2f, 1.25f, 6.6f, -11.2f, .3f, 1.1f, 7.7f, -14, 0, .92f, 7.6f, -17.2f, -.4f, .62f, 6.7f, -20.6f, -.7f, .1f}, {4.2f, -9.6f, .2f, .9f, 4, -12.4f, 1.1f, .62f, 3, -15.4f, 1.3f, .1f}, {6.6f, -11.2f, .3f, .85f, 9.6f, -12.2f, .5f, .68f, 10.9f, -15.4f, .3f, .1f}},
        {{2.2f, -7.4f, 0, 1.15f, 3.6f, -10.5f, 1.2f, 1, 6.2f, -13.5f, 2, .88f, 8, -17, 1.2f, .72f, 8.2f, -20.5f, -.6f, .5f, 7.2f, -23.8f, -2, .12f}, {3.6f, -10.5f, 1.2f, .75f, 3.9f, -12.4f, -1.5f, .55f, 3.4f, -15, -3.3f, .1f}, {6.2f, -13.5f, 2, .75f, 5.2f, -16.6f, 1, .52f, 4.6f, -19.8f, -.4f, .1f}, {8, -17, 1.2f, .62f, 10.6f, -19, 1.6f, .45f, 12.2f, -22, 1, .1f}, {8.2f, -20.5f, -.6f, .45f, 9.8f, -22.8f, -.4f, .34f, 10.7f, -25.2f, -.9f, .08f}},
        {{3, -7.2f, -.6f, 1.7f, 4.6f, -9, 1, 1.75f, 6, -8.8f, 3.6f, 1.65f, 6.9f, -6.6f, 5.1f, 1.45f, 7.5f, -3.8f, 4.7f, 1.2f, 7.9f, -2, 2.6f, .95f, 8.3f, -2.1f, .3f, .7f, 8.8f, -3.7f, -1, .45f, 9.4f, -5.2f, -.6f, .1f}},
        {{2.6f, -7.3f, -2.2f, 1.25f, 4.4f, -9.6f, -3, 1.1f, 5.7f, -12.2f, -2.9f, .82f, 5.6f, -14.9f, -1.9f, .5f, 4.5f, -17.2f, -.7f, .08f}},
        {{2.3f, -7.3f, .2f, 1.2f, 3.6f, -11, 2.6f, 1.08f, 4.8f, -15, 5, .84f, 5.3f, -19.5f, 6.4f, .52f, 4.8f, -24, 6.2f, .08f}},
        {{1, -7.4f, -1.5f, 1, 1.5f, -12.5f, -2, .7f, 2, -16.4f, -2.4f, .05f}, {2.8f, -7.4f, .5f, 1.15f, 4.4f, -13.5f, .8f, .8f, 5.7f, -18.8f, 1, .05f}, {3.6f, -7, -2, .8f, 6.4f, -10.4f, -2.8f, .5f, 8.6f, -13, -3.4f, .05f}, {3.2f, -7, 2.6f, .85f, 5.2f, -11.4f, 4, .55f, 6.8f, -15.2f, 5, .05f}}};
    private static final int[][] BARWY = {{0xFF33291A, 0xFF9C8450}, {0xFF2A2114, 0xFFB59B6A}, {0xFF33291C, 0xFFC9B48A}, {0xFF1A0F10, 0xFF5A1D1C}, {0xFF14110E, 0xFF4A4238}, {0xFF17324A, 0xFF9FDCFF}};
    /** Końce rogów żarzą się i powoli oddychają. */
    private static int zar(int k, float t) {
        if (!Moduly.ROGI_SWIECA.v) return k;
        float o = .82f + .18f * Mth.sin((float) (pl.licho.Zegar.nano() / 1e9 % 3600) * 2.2f - t * 3), m = Mth.clamp((t - .42f) / .5f, 0, 1);
        int c = Moduly.ROGI_KOL.kolor() | 0xFF000000;
        return Styl.miks(Styl.miks(k, c, m * m * (3 - 2 * m) * o), 0xFFFFFFFF, m > .85f ? (m - .85f) * 3.2f * o : 0) | 0xFF000000;
    }
    /** Rogi ułożone z klocków wielkości piksela postaci: x, y, z, ściana i miejsce na gałęzi. Liczone raz dla każdego rodzaju. */
    private static final float[][] KLOCKI = new float[KSZTALTY.length][];
    private static final int[][] STRONY = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static float[] klocki(int k) {
        if (KLOCKI[k] != null) return KLOCKI[k];
        java.util.Map<Integer, Float> m = new java.util.LinkedHashMap<>();
        for (float[] g : KSZTALTY[k]) {
            int n = g.length / 4 - 1;
            for (int i = 0; i < n; i++) for (int j = 0; j <= 24; j++) {
                float u = j / 24f, r = Math.max(.5f, Mth.lerp(u, g[i * 4 + 3], g[i * 4 + 7]) * .86f), t = (i + u) / n;
                int[] o = new int[6];
                for (int q = 0; q < 3; q++) { float c = Mth.lerp(u, g[i * 4 + q], g[i * 4 + 4 + q]); o[q] = Math.round(c - r); o[q + 3] = Math.max(o[q] + 1, Math.round(c + r)); }
                for (int x = o[0]; x < o[3]; x++) for (int y = o[1]; y < o[4]; y++) for (int z = o[2]; z < o[5]; z++) m.merge(x + 64 | y + 64 << 8 | z + 64 << 16, t, Math::min);
            }
        }
        java.util.ArrayList<Float> l = new java.util.ArrayList<>();
        m.forEach((w, t) -> {
            int x = (w & 255) - 64, y = (w >> 8 & 255) - 64, z = (w >> 16) - 64;
            for (int s = 0; s < 6; s++) if (!m.containsKey(x + STRONY[s][0] + 64 | y + STRONY[s][1] + 64 << 8 | z + STRONY[s][2] + 64 << 16)) java.util.Collections.addAll(l, (float) x, (float) y, (float) z, (float) s, t);
        });
        float[] o = new float[l.size()];
        for (int i = 0; i < o.length; i++) o[i] = l.get(i);
        return KLOCKI[k] = o;
    }
    private static final float[] CIEN = {1, .5f, .8f, .8f, .66f, .66f};
    private static void rogi(PoseStack.Pose p, VertexConsumer v) {
        int rodz = Moduly.ROGI_KSZT.v;
        float roz = Moduly.ROGI_ROZM.f() / 100 / 16;
        float[] g = klocki(rodz);
        for (int i = 0; i < g.length; i += 5) {
            int x = (int) g[i], y = (int) g[i + 1], z = (int) g[i + 2], s = (int) g[i + 3], plama = (x * 7 + y * 13 + z * 5) % 5;
            float t = Mth.floor(g[i + 4] * 6) / 5f; // kilka wyraźnych tonów zamiast płynnego przejścia
            int k = zar(Styl.miks(0xFF000000, Styl.miks(BARWY[rodz][0], BARWY[rodz][1], Mth.clamp(t + (plama == 0 ? .16f : plama == 3 ? -.12f : 0), 0, 1)), CIEN[s]), t);
            for (int st = -1; st <= 1; st += 2) for (int r = 0; r < 4; r++) {
                int a = r == 1 || r == 2 ? 1 : 0, b = r > 1 ? 1 : 0;
                float X = s > 3 ? x + s - 4 : x + a, Y = s < 2 ? y + s : y + b, Z = s < 2 ? z + b : s < 4 ? z + s - 2 : z + a;
                w(v, p, X * st * roz, -.5f + (Y + 8) * roz, Z * roz, k);
            }
        }
    }

    /** Kapelusz z klocków wielkości piksela: plecione pasy, jasny brzeg i świecący czubek. */
    private static void zKlockow(PoseStack.Pose p, VertexConsumer v) {
        float r = Moduly.KAPELUSZ_PROM.f() * 16, px = 1 / 16f, y = -7.6f; int n = Mth.ceil(r), h = Math.max(1, Math.round(Moduly.KAPELUSZ_WYS.f() * 16));
        for (int X = -n; X < n; X++) for (int Z = -n; Z < n; Z++) {
            int g = wys(X, Z, r, h); if (g == 0) continue;
            float d = Mth.sqrt((X + .5f) * (X + .5f) + (Z + .5f) * (Z + .5f)), kat = (float) Math.atan2(Z + .5f, X + .5f) / Mth.TWO_PI + .5f;
            boolean brzeg = d > r - 1.1f; int pas = (int) (d / 2.2f), splot = (int) (kat * (6 + pas * 6)) + pas & 1;
            int k = Moduly.KAPELUSZ_KOL.kolor(kat) | 0xFF000000; k = brzeg ? Styl.miks(k, 0xFFFFFFFF, .45f) | 0xFF000000 : g == h ? Styl.miks(k, 0xFFFFFFFF, .7f) | 0xFF000000 : Pedzel.ciemniej(k, (splot == 0 ? .98f : .80f) - (pas % 3 == 2 ? .16f : 0));
            float x0 = X * px, x1 = x0 + px, z0 = Z * px, z1 = z0 + px, dol = y * px, gora = dol - g * px;
            w(v, p, x0, gora, z0, k); w(v, p, x0, gora, z1, k); w(v, p, x1, gora, z1, k); w(v, p, x1, gora, z0, k);
            if (Math.max(Math.abs(X + .5f), Math.abs(Z + .5f)) > 4) { int s = Pedzel.ciemniej(k, brzeg ? .75f : .48f); w(v, p, x0, dol, z0, s); w(v, p, x1, dol, z0, s); w(v, p, x1, dol, z1, s); w(v, p, x0, dol, z1, s); }
            for (int q = 0; q < 4; q++) {
                int o = wys(X + (q == 0 ? -1 : q == 1 ? 1 : 0), Z + (q == 2 ? -1 : q == 3 ? 1 : 0), r, h); if (o >= g) continue;
                float b = dol - o * px; int s = Pedzel.ciemniej(k, q < 2 ? .72f : .86f);
                if (q < 2) { float x = q == 0 ? x0 : x1; w(v, p, x, b, z0, s); w(v, p, x, gora, z0, s); w(v, p, x, gora, z1, s); w(v, p, x, b, z1, s); }
                else { float z = q == 2 ? z0 : z1; w(v, p, x0, b, z, s); w(v, p, x1, b, z, s); w(v, p, x1, gora, z, s); w(v, p, x0, gora, z, s); }
            }
        }
    }
    private static int wys(int x, int z, float r, int h) { float d = Mth.sqrt((x + .5f) * (x + .5f) + (z + .5f) * (z + .5f)); return d >= r ? 0 : Mth.clamp(Mth.ceil(h * (1 - d / r) * 1.12f), 1, h); }

    private static void kapelusz(PoseStack.Pose p, VertexConsumer v) {
        if (Moduly.KAPELUSZ_STYL.v == 0) { zKlockow(p, v); return; }
        int n = Moduly.KAPELUSZ_BOKI.i();
        float r = Moduly.KAPELUSZ_PROM.f(), y = -.5f, h = y - Moduly.KAPELUSZ_WYS.f(), gr = .035f;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n, x0 = Mth.cos(a) * r, z0 = Mth.sin(a) * r, x1 = Mth.cos(b) * r, z1 = Mth.sin(b) * r;
            int k = Moduly.KAPELUSZ_KOL.kolor(i / (float) n), kk = Pedzel.ciemniej(k, .7f + .3f * Math.abs(Mth.cos((a + b) / 2)));
            w(v, p, 0, h, 0, kk); w(v, p, 0, h, 0, kk); w(v, p, x0, y, z0, kk); w(v, p, x1, y, z1, kk);
            int o = Styl.miks(k, 0xFFFFFFFF, .4f) | 0xFF000000;
            w(v, p, x0, y, z0, o); w(v, p, x1, y, z1, o); w(v, p, x1, y + gr, z1, o); w(v, p, x0, y + gr, z0, o);
        }
    }
}
