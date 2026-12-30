package pl.licho.podglad;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** Mała polana z klocków do podglądu w menu. Obrazki bierze z gry, więc pasuje też do paczki zasobów gracza. */
final class Teren {
    private static final int X0 = -30, X1 = 30, Z0 = -34, Z1 = 14, Y0 = -4, Y1 = 14, SX = X1 - X0, SY = Y1 - Y0, SZ = Z1 - Z0;
    private static final int TRAWA = 0x91BD59, LISC = 0x6FA437;
    /** Rodzaje klocków. */
    private static final byte NIC = 0, DARN = 1, ZIEMIA = 2, PIEN = 3, LISCIE = 4, CEGLY = 5, MECH = 6, PEKNIETE = 7, GLADKI = 8, OBSYDIAN = 9, PLYTA = 10;
    /** Które klocki ma dodać scena: 0 sama polana, 1 trzy klocki do obrysu, 2 obsydian pod kryształ, 3 podest pod kotwicę. */
    private final int wariant;
    private final byte[] b = new byte[SX * SY * SZ];
    private final Map<String, TextureAtlasSprite> obrazki = new HashMap<>();
    private final TextureAtlas atlas;
    private BufferBuilder q;
    GpuBuffer bufor;
    int scian;
    private float znakAtlasu;

    Teren(int wariant, TextureAtlas atlas) { this.wariant = wariant; this.atlas = atlas; }

    /** Po zmianie paczki zasobów obrazki leżą w innym miejscu, więc polana buduje się od nowa. */
    boolean aktualny() { TextureAtlasSprite s = s("grass_block_top", true); return bufor != null && znakAtlasu == s.getU0() * 31 + s.getV1(); }
    void zwolnij() { if (bufor != null) bufor.close(); bufor = null; }

    private int nr(int x, int y, int z) { return ((y - Y0) * SZ + z - Z0) * SX + x - X0; }
    private byte k(int x, int y, int z) { return x < X0 || x >= X1 || z < Z0 || z >= Z1 || y < Y0 ? DARN : y >= Y1 ? NIC : b[nr(x, y, z)]; }
    private void daj(int x, int y, int z, byte co) { if (x >= X0 && x < X1 && z >= Z0 && z < Z1 && y >= Y0 && y < Y1) b[nr(x, y, z)] = co; }
    private static boolean pelny(byte k) { return k != NIC && k != LISCIE && k != PLYTA; }
    private TextureAtlasSprite s(String n, boolean swiezy) {
        if (swiezy) obrazki.remove(n);
        return obrazki.computeIfAbsent(n, k -> atlas.getSprite(Identifier.withDefaultNamespace("block/" + k)));
    }

    private static float szum(float x, float z) { return (float) (Math.sin(x * .31 + 1.7) * Math.cos(z * .27 - .6) + .5 * Math.sin(x * .13 - z * .19 + 4)); }
    private static int wysokosc(int x, int z) {
        double d = Math.hypot(x + .5, (z + 3.5) * 1.05);
        return d < 10.5 ? 0 : (int) Math.max(0, Math.min(5, (d - 10.5) * .20 + szum(x, z) * 1.3));
    }

    void zbuduj() {
        zwolnij(); obrazki.clear(); java.util.Arrays.fill(b, NIC);
        for (int x = X0; x < X1; x++) for (int z = Z0; z < Z1; z++) { int h = wysokosc(x, z); for (int y = Y0; y < h - 1; y++) daj(x, y, z, ZIEMIA); daj(x, h - 1, z, DARN); }
        int[][] drzewa = {{-7, -13, 5}, {-12, -9, 6}, {-3, -16, 6}, {6, -14, 5}, {11, -10, 5}, {2, -21, 6}, {-10, -19, 5}, {13, -18, 6}, {-17, -14, 6}, {18, -13, 5}, {-15, -3, 5}, {15, -4, 6}, {8, -23, 5}, {-6, -25, 6}, {-20, -22, 5}, {22, -21, 6}, {-22, -7, 5}, {23, -6, 5}, {-1, -29, 5}, {14, -27, 6}, {-14, -28, 6}, {-27, -16, 6}, {28, -15, 5}, {-13, 5, 5}, {14, 5, 5}};
        for (int[] d : drzewa) drzewo(d[0], wysokosc(d[0], d[1]), d[1], d[2]);
        ruina();
        if (wariant == 1) { daj(-2, 0, -4, CEGLY); daj(0, 0, -4, PIEN); daj(2, 0, -4, PLYTA); }
        if (wariant == 2) daj(0, 0, -5, OBSYDIAN);

        ByteBufferBuilder pam = new ByteBufferBuilder(1 << 21);
        q = new BufferBuilder(pam, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        scian = 0;
        for (int y = Y0; y < Y1; y++) for (int z = Z0; z < Z1; z++) for (int x = X0; x < X1; x++) if (b[nr(x, y, z)] != NIC) klocek(x, y, z, b[nr(x, y, z)]);
        rosliny();
        try (pam; MeshData d = q.buildOrThrow()) { bufor = RenderSystem.getDevice().createBuffer(() -> "Licho: polana", GpuBuffer.USAGE_VERTEX, d.vertexBuffer()); }
        q = null;
        TextureAtlasSprite s = s("grass_block_top", false);
        znakAtlasu = s.getU0() * 31 + s.getV1();
    }
    private void drzewo(int x, int y, int z, int h) {
        for (int i = -2; i <= 1; i++) {
            int r = i < 0 ? 2 : 1;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                boolean rog = Math.abs(dx) == r && Math.abs(dz) == r;
                if (rog && (i == 1 || (x * 7 + z * 13 + dx * 3 + dz * 5 + i) % 3 != 0)) continue;
                if (k(x + dx, y + h + i - 1, z + dz) == NIC) daj(x + dx, y + h + i - 1, z + dz, LISCIE);
            }
        }
        for (int i = 0; i < h; i++) daj(x, y + i, z, PIEN);
        if (k(x, y - 1, z) == DARN) daj(x, y - 1, z, ZIEMIA);
    }
    /** Resztki muru z lewej strony, żeby polana miała charakter. */
    private void ruina() {
        int[][] m = {{-8, -6, 3}, {-7, -7, 4}, {-6, -8, 2}, {-5, -9, 1}, {-8, -5, 1}, {7, -8, 3}, {8, -7, 2}, {6, -9, 1}};
        for (int[] s : m) for (int y = 0; y < s[2]; y++) { int l = Math.floorMod(s[0] * 5 + s[1] * 11 + y * 7, 5); daj(s[0], y, s[1], l == 0 ? PEKNIETE : l < 3 ? CEGLY : MECH); }
    }

    // ------------------------------------------------------------------ ściany
    /** Kierunek ściany i dwie osie leżące na niej. */
    private static final int[][] S = {{0, 1, 0, 1, 0, 0, 0, 0, 1}, {0, -1, 0, 1, 0, 0, 0, 0, -1}, {0, 0, 1, 1, 0, 0, 0, -1, 0}, {0, 0, -1, -1, 0, 0, 0, -1, 0}, {1, 0, 0, 0, 0, -1, 0, -1, 0}, {-1, 0, 0, 0, 0, 1, 0, -1, 0}};
    private static final float[] CIEN = {1, .5f, .8f, .8f, .6f, .6f}, ROG = {.50f, .68f, .84f, 1};
    private void klocek(int x, int y, int z, byte k) {
        for (int i = 0; i < 6; i++) {
            int[] s = S[i];
            byte o = k(x + s[0], y + s[1], z + s[2]);
            if (pelny(o) && !(k == PLYTA && i == 0) || k == LISCIE && o == LISCIE && i != 0) continue;
            String n = switch (k) {
                case DARN -> i == 0 ? "grass_block_top" : i == 1 ? "dirt" : "grass_block_side";
                case ZIEMIA -> "dirt"; case PIEN -> i < 2 ? "oak_log_top" : "oak_log"; case LISCIE -> "oak_leaves"; case CEGLY -> "stone_bricks"; case MECH -> "mossy_stone_bricks"; case PEKNIETE -> "cracked_stone_bricks"; case OBSYDIAN -> "obsidian";
                case PLYTA -> i < 2 ? "smooth_stone" : "smooth_stone_slab_side"; default -> "smooth_stone";
            };
            int barwa = k == DARN && i == 0 ? TRAWA : k == LISCIE ? LISC : 0xFFFFFF;
            sciana(x, y, z, i, s(n, false), barwa, k == PLYTA);
            if (k == DARN && i > 1) sciana(x, y, z, i, s("grass_block_side_overlay", false), TRAWA, false);
        }
    }
    private void sciana(int x, int y, int z, int i, TextureAtlasSprite t, int barwa, boolean pol) {
        int[] s = S[i];
        float[] j = new float[4];
        int[][] rogi = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
        for (int r = 0; r < 4; r++) {
            int a = rogi[r][0], c = rogi[r][1], nx = x + s[0], ny = y + s[1], nz = z + s[2];
            boolean p1 = lity(nx + a * s[3], ny + a * s[4], nz + a * s[5]), p2 = lity(nx + c * s[6], ny + c * s[7], nz + c * s[8]), p3 = lity(nx + a * s[3] + c * s[6], ny + a * s[4] + c * s[7], nz + a * s[5] + c * s[8]);
            j[r] = CIEN[i] * ROG[p1 && p2 ? 0 : 3 - (p1 ? 1 : 0) - (p2 ? 1 : 0) - (p3 ? 1 : 0)] * (i == 0 && zakryte(x, y, z) ? .74f : 1);
        }
        // jaśniejsza przekątna, tak jak w grze
        int od = j[0] + j[2] > j[1] + j[3] ? 0 : 1;
        for (int n = 0; n < 4; n++) {
            int r = n + od & 3, a = rogi[r][0], c = rogi[r][1];
            float px = x + .5f + .5f * (s[0] + a * s[3] + c * s[6]), py = y + .5f + .5f * (s[1] + a * s[4] + c * s[7]), pz = z + .5f + .5f * (s[2] + a * s[5] + c * s[8]), v = c < 0 ? 0 : 1;
            if (pol && py > y + .5f) { py = y + .5f; if (i > 1) v = .5f; }
            pkt(px, py, pz, t.getU(a < 0 ? 0 : 1), t.getV(v), barwa, j[r]);
        }
        scian++;
    }
    private boolean lity(int x, int y, int z) { byte k = k(x, y, z); return k != NIC && k != PLYTA; }
    private boolean zakryte(int x, int y, int z) { for (int i = y + 1; i < Math.min(Y1, y + 9); i++) if (k(x, i, z) == LISCIE) return true; return false; }
    private void pkt(float x, float y, float z, float u, float v, int k, float j) { q.addVertex(x, y, z).setUv(u, v).setColor((k >> 16 & 255) / 255f * j, (k >> 8 & 255) / 255f * j, (k & 255) / 255f * j, 1); }

    // ------------------------------------------------------------------ trawa i kwiaty
    private void rosliny() {
        Random l = new Random(41);
        String[] kwiaty = {"poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet"};
        for (int z = Z0 + 1; z < 9; z++) for (int x = X0 + 1; x < X1 - 1; x++) {
            float a = l.nextFloat(), dx = (l.nextFloat() - .5f) * .4f, dz = (l.nextFloat() - .5f) * .4f;
            int h = wysokosc(x, z), kw = l.nextInt(kwiaty.length);
            double d = Math.hypot(x + .5, z + 1.8);
            if (k(x, h, z) != NIC || k(x, h - 1, z) != DARN || a > (d < 4.6 ? 0 : d < 7 ? .16f : .30f)) continue;
            boolean kwiat = a < (d < 7 ? .03f : .035f), wysoka = !kwiat && a > .27f && k(x, h + 1, z) == NIC;
            if (wysoka) { krzyz(x + dx, h, z + dz, s("tall_grass_bottom", false), TRAWA); krzyz(x + dx, h + 1, z + dz, s("tall_grass_top", false), TRAWA); }
            else krzyz(x + dx, h, z + dz, s(kwiat ? kwiaty[kw] : a % .05f < .008f ? "fern" : "short_grass", false), kwiat ? 0xFFFFFF : TRAWA);
        }
    }
    private void krzyz(float x, float y, float z, TextureAtlasSprite t, int k) {
        float a = .1464f, c = 1 - a, u0 = t.getU0(), u1 = t.getU1(), v0 = t.getV0(), v1 = t.getV1();
        for (int i = 0; i < 2; i++) {
            float z0 = i == 0 ? a : c, z1 = i == 0 ? c : a;
            pkt(x + a, y + 1, z + z0, u0, v0, k, 1); pkt(x + a, y, z + z0, u0, v1, k, .82f); pkt(x + c, y, z + z1, u1, v1, k, .82f); pkt(x + c, y + 1, z + z1, u1, v0, k, 1);
            scian++;
        }
    }
}
