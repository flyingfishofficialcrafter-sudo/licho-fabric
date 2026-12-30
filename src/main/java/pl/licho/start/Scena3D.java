package pl.licho.start;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Styl;

/**
 * Tapeta jako prawdziwa scena 3D. Bryły i światło są policzone w Blenderze, a tekstury bloków pochodzą z gry gracza,
 * więc klient ich nie rozdaje. Te same pliki i shadery ma launcher.
 */
final class Scena3D {
    private static final VertexFormat UKLAD = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("UV0", VertexFormatElement.UV0).add("Color", VertexFormatElement.COLOR).add("UV2", VertexFormatElement.UV2).build();
    private static final RenderPipeline P_BRYLA = potok("bryla", true, true, false), P_BRYLA2 = potok("bryla_z_obu_stron", false, true, false), P_WODA = potok("woda", false, true, true), P_MGLA = potok("mgla", false, false, true);
    private static final RenderPipeline P_ZRODLO = pelny("poswiata_zrodlo", "ZRODLO"), P_DOL = pelny("poswiata", null);
    private static RenderPipeline potok(String n, boolean cull, boolean glebia, boolean przezr) {
        var b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/scena_" + n)).withVertexShader(Styl.id("core/scena")).withFragmentShader(Styl.id("core/scena"))
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(glebia).withCull(cull).withVertexFormat(UKLAD, VertexFormat.Mode.QUADS);
        for (int i = 0; i < 4; i++) b.withSampler("Sampler" + i);
        if (przezr) b.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA); else b.withoutBlend();
        return RenderPipelines.register(b.build());
    }
    private static RenderPipeline pelny(String n, String d) {
        var b = RenderPipeline.builder().withLocation(Styl.id("pipeline/tapeta_" + n)).withVertexShader(Styl.id("core/pelny")).withFragmentShader(Styl.id("core/poswiata")).withSampler("Sampler0")
            .withoutBlend().withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        if (d != null) b.withShaderDefine(d);
        return RenderPipelines.register(b.build());
    }
    static void start() { }

    // ------------------------------------------------------------------ opis sceny
    private record Grupa(int od, int ile, String typ, boolean cull, String cz) { }
    private record Czesc(float[] sr, float[] os) { }
    private final List<Grupa> grupy = new ArrayList<>();
    private final java.util.Map<String, Czesc> czesci = new java.util.HashMap<>();
    private final float[] kam, shift, zx, zy, zz, mg, mgd, mglaSr;
    private final float kat, ogn, lustro;
    final float blask, eks;
    private final int mapaW, mapaH, ile;
    private boolean postac;
    private ByteBuffer punkty, atlas, spis;
    private int atlasW, atlasH;
    private Tapety.Obraz swiatlo, niebo;
    private GpuBuffer karta;
    private Tekstura tAtlas, tSpis, tSwiatlo;
    Tekstura tNiebo;
    record Tekstura(GpuTexture t, GpuTextureView w) {
        static Tekstura nowa(String n, int uz, TextureFormat f, int s, int w, int mipy) { GpuTexture t = RenderSystem.getDevice().createTexture("Licho: " + n, GpuTexture.USAGE_TEXTURE_BINDING | uz, f, Math.max(1, s), Math.max(1, w), 1, mipy); return new Tekstura(t, RenderSystem.getDevice().createTextureView(t)); }
        void zamknij() { w.close(); t.close(); }
    }

    private static float[] tab(JsonElement e) { JsonArray a = e.getAsJsonArray(); float[] t = new float[a.size()]; for (int i = 0; i < t.length; i++) t[i] = a.get(i).getAsFloat(); return t; }
    private static float f(JsonObject o, String k, float d) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsFloat() : d; }
    private static float[] mgla(JsonObject m, String k, float... d) { if (!m.has(k)) return d; JsonArray a = m.getAsJsonArray(k); float[] c = tab(a.get(0)); return new float[]{c[0], c[1], c[2], a.get(1).getAsFloat(), a.get(2).getAsFloat()}; }
    private static InputStream plik(String id, String n) throws IOException { InputStream s = Scena3D.class.getResourceAsStream("/assets/licho/tapety/" + id + "/" + n); if (s == null) throw new IOException("Brak pliku " + id + "/" + n); return s; }

    /** Wołane z boku, żeby gra nie czekała. */
    Scena3D(String id) throws IOException {
        JsonObject o;
        try (var r = new InputStreamReader(plik(id, "scena.json"), StandardCharsets.UTF_8)) { o = JsonParser.parseReader(r).getAsJsonObject(); }
        JsonObject m = o.getAsJsonObject("meta"), z = m.getAsJsonObject("zakres");
        kam = tab(m.get("kam")); shift = tab(m.get("shift")); kat = m.get("kat").getAsFloat(); ogn = m.get("F").getAsFloat(); lustro = f(m, "lustro", -999); blask = f(m, "blask", 1); eks = f(m, "eks", 1);
        zx = tab(z.get("x")); zy = tab(z.get("y")); zz = tab(z.get("z")); mglaSr = tab(m.get("mgla_sr"));
        mg = mgla(m, "mg", .02f, .03f, .052f, 1.1f, 1); mgd = mgla(m, "mgd", .05f, .066f, .10f, 1, .95f);
        mapaW = o.get("W").getAsInt(); mapaH = o.get("H").getAsInt();
        for (JsonElement e : o.getAsJsonArray("gru")) { JsonObject g = e.getAsJsonObject(); grupy.add(new Grupa(g.get("od").getAsInt(), g.get("ile").getAsInt(), g.get("typ").getAsString(), g.get("cull").getAsInt() == 1, g.has("cz") ? g.get("cz").getAsString() : null)); }
        for (var e : o.getAsJsonObject("cz").entrySet()) { JsonObject c = e.getValue().getAsJsonObject(); czesci.put(e.getKey(), new Czesc(tab(c.get("sr")), c.has("os") ? tab(c.get("os")) : null)); postac |= e.getKey().endsWith(":gora"); }
        try {
            ile = siatka(id);
            swiatlo = Tapety.dekoduj(plik(id, "swiatlo.jpg")); niebo = Tapety.dekoduj(plik(id, "niebo.jpg"));
            spisMaterialow(o.getAsJsonArray("mat"), obrazki(o.getAsJsonArray("tex")));
        } catch (Exception e) { zwolnij(); throw e instanceof IOException i ? i : new IOException(e); }
    }

    // ------------------------------------------------------------------ siatka
    private int siatka(String id) throws IOException {
        byte[] u; try (InputStream s = plik(id, "scena.bin")) { u = s.readAllBytes(); }
        int n = ByteBuffer.wrap(u).order(ByteOrder.LITTLE_ENDIAN).getInt(4), v = n * 4, o = 8, oU = o + v * 12, oL = oU + v * 4, oM = oL + v * 4;
        punkty = MemoryUtil.memAlloc(v * 28);
        int x = 0, y = 0, z = 0, w3 = v * 3, w2 = v * 2;
        for (int q = 0; q < n; q++) for (int k = 0; k < 4; k++) {
            int i = q * 4 + k; x += i32(u, o, w3, i); y += i32(u, o, w3, v + i); z += i32(u, o, w3, 2 * v + i);
            int a = (q * 4 + 3 - k) * 28; // odwrotna kolejność rogów, bo obraz powstaje do góry nogami
            punkty.putFloat(a, x / 2048f).putFloat(a + 4, y / 2048f).putFloat(a + 8, z / 2048f).putFloat(a + 12, u16(u, oU, w2, i) / 4096f).putFloat(a + 16, u16(u, oU, w2, v + i) / 4096f)
                .put(a + 20, u[oM + q]).put(a + 21, u[oM + n + q]).put(a + 22, (byte) 0).put(a + 23, (byte) 255).putShort(a + 24, (short) u16(u, oL, w2, i)).putShort(a + 26, (short) u16(u, oL, w2, v + i));
        }
        return n;
    }
    private static int i32(byte[] u, int o, int n, int i) { return u[o + i] & 255 | (u[o + n + i] & 255) << 8 | (u[o + 2 * n + i] & 255) << 16 | u[o + 3 * n + i] << 24; }
    private static int u16(byte[] u, int o, int n, int i) { return u[o + i] & 255 | (u[o + n + i] & 255) << 8; }

    // ------------------------------------------------------------------ tekstury bloków z gry gracza
    private static int pot(int v) { int k = 16; while (k < v) k *= 2; return k; }
    private static InputStream obrazek(String n) throws IOException {
        if (n.startsWith("@")) return plik("wspolne", n.substring(1));
        var s = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace("textures/" + n + ".png"));
        return s == null ? null : s.get();
    }
    /** Układa obrazki obok siebie. Boki po 16, 32, 64… sprawiają, że pomniejszenia się nie mieszają. */
    private int[][] obrazki(JsonArray t) throws IOException {
        int n = t.size(); int[][] r = new int[n][]; List<Integer> kol = new ArrayList<>();
        for (int i = 0; i < n; i++) { JsonObject o = t.get(i).getAsJsonObject(); r[i] = new int[]{0, 0, o.get("w").getAsInt(), o.get("h").getAsInt()}; kol.add(i); }
        kol.sort((a, b) -> pot(r[b][3]) != pot(r[a][3]) ? pot(r[b][3]) - pot(r[a][3]) : pot(r[b][2]) - pot(r[a][2]));
        atlasW = 256; for (int[] q : r) atlasW = Math.max(atlasW, pot(q[2]));
        int x = 0, y = 0, rz = 0;
        for (int i : kol) { int w = pot(r[i][2]), h = pot(r[i][3]); if (x + w > atlasW) { x = 0; y += rz; rz = 0; } r[i][0] = x; r[i][1] = y; x += w; rz = Math.max(rz, h); }
        atlasH = pot(y + rz);
        atlas = MemoryUtil.memCalloc(atlasW * atlasH * 4 * 3 / 2);
        for (int i = 0; i < n; i++) {
            InputStream s = obrazek(t.get(i).getAsJsonObject().get("n").getAsString());
            if (s == null) continue;
            Tapety.Obraz o = Tapety.dekoduj(s); int[] q = r[i]; long[] su = new long[4];
            int w = Math.min(q[2], o.w()), h = Math.min(q[3], o.h());
            for (int j = 0; j < h; j++) for (int k = 0; k < w; k++) { int c = o.b().getInt((j * o.w() + k) * 4); atlas.putInt(((q[1] + j) * atlasW + q[0] + k) * 4, c); if ((c >>> 24) > 127) { su[0] += c & 255; su[1] += c >> 8 & 255; su[2] += c >> 16 & 255; su[3]++; } }
            o.zwolnij();
            if (su[3] > 0 && su[3] < (long) w * h) { // przezroczyste miejsca dostają średni kolor, żeby z daleka nie ciemniały brzegi liści
                int sr = (int) (su[0] / su[3]) | (int) (su[1] / su[3]) << 8 | (int) (su[2] / su[3]) << 16;
                for (int j = 0; j < h; j++) for (int k = 0; k < w; k++) { int a = ((q[1] + j) * atlasW + q[0] + k) * 4; if (atlas.getInt(a) >>> 24 == 0) atlas.putInt(a, sr); }
            }
        }
        int od = 0; // pomniejszenia
        for (int p = 1, w = atlasW, h = atlasH; p < 5; p++) {
            int na = od + w * h * 4, w2 = w / 2, h2 = h / 2;
            for (int j = 0; j < h2; j++) for (int k = 0; k < w2; k++) for (int c = 0; c < 4; c++) { int a = od + (j * 2 * w + k * 2) * 4 + c; atlas.put(na + (j * w2 + k) * 4 + c, (byte) ((atlas.get(a) & 255) + (atlas.get(a + 4) & 255) + (atlas.get(a + w * 4) & 255) + (atlas.get(a + w * 4 + 4) & 255) + 2 >> 2)); }
            od = na; w = w2; h = h2;
        }
        return r;
    }
    private void spisMaterialow(JsonArray mat, int[][] r) {
        spis = MemoryUtil.memCalloc(256 * 5 * 4);
        for (int i = 0; i < mat.size(); i++) {
            JsonObject m = mat.get(i).getAsJsonObject(); int t = m.get("t").getAsInt(), ro = m.get("r").getAsInt(); int[] k = t >= 0 ? r[t] : new int[4];
            float[] b = tab(m.get("b")), e = tab(m.get("e")); float od = m.get("o").getAsFloat();
            if (m.has("rampa")) { float[] p = tab(m.getAsJsonArray("rampa").get(1)), q = tab(m.getAsJsonArray("rampa").get(3)); b = new float[]{p[1], p[2], p[3]}; e = new float[]{q[1], q[2], q[3]}; }
            wpis(i, 0, b(Math.sqrt(b[0])), b(Math.sqrt(b[1])), b(Math.sqrt(b[2])), ro);
            wpis(i, 1, b(Math.sqrt(e[0])), b(Math.sqrt(e[1])), b(Math.sqrt(e[2])), b(m.get("s").getAsFloat() / 16));
            wpis(i, 2, b(m.has("pion") ? m.get("pion").getAsFloat() / 4 : Math.max(0, od)), b(m.get("x").getAsFloat()), b(m.get("z").getAsFloat()), (m.get("a").getAsInt() != 0 && ro != 4 ? 1 : 0) | (m.get("m").getAsInt() != 0 ? 2 : 0) | (od == -1 ? 16 : 0) | (od == -2 ? 32 : 0));
            wpis(i, 3, k[0] & 255, k[0] >> 8, k[1] & 255, k[1] >> 8); wpis(i, 4, k[2] & 255, k[2] >> 8, k[3] & 255, k[3] >> 8);
        }
    }
    private static int b(double v) { return (int) Math.max(0, Math.min(255, Math.round(v * 255))); }
    private void wpis(int m, int w, int a, int b, int c, int d) { int i = (w * 256 + m) * 4; spis.put(i, (byte) a).put(i + 1, (byte) b).put(i + 2, (byte) c).put(i + 3, (byte) d); }

    // ------------------------------------------------------------------ karta graficzna
    void naKarte() {
        var d = RenderSystem.getDevice(); var c = d.createCommandEncoder();
        karta = d.createBuffer(() -> "Licho: scena tapety", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, punkty);
        tAtlas = Tekstura.nowa("bloki tapety", GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, atlasW, atlasH, 5);
        for (int p = 0, od = 0, w = atlasW, h = atlasH; p < 5; p++) { c.writeToTexture(tAtlas.t, atlas.slice(od, w * h * 4), NativeImage.Format.RGBA, p, 0, 0, 0, w, h); od += w * h * 4; w /= 2; h /= 2; }
        tSpis = Tekstura.nowa("materiały tapety", GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, 256, 5, 1); c.writeToTexture(tSpis.t, spis, NativeImage.Format.RGBA, 0, 0, 0, 0, 256, 5);
        tSwiatlo = obraz(c, "światło tapety", swiatlo); tNiebo = obraz(c, "niebo tapety", niebo);
        zwolnijPamiec();
    }
    private static Tekstura obraz(CommandEncoder c, String n, Tapety.Obraz o) { Tekstura t = Tekstura.nowa(n, GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, o.w(), o.h(), 1); c.writeToTexture(t.t, o.b(), NativeImage.Format.RGBA, 0, 0, 0, 0, o.w(), o.h()); return t; }
    private void zwolnijPamiec() {
        if (punkty != null) MemoryUtil.memFree(punkty); if (atlas != null) MemoryUtil.memFree(atlas); if (spis != null) MemoryUtil.memFree(spis); if (swiatlo != null) swiatlo.zwolnij(); if (niebo != null) niebo.zwolnij();
        punkty = atlas = spis = null; swiatlo = niebo = null;
    }
    void zwolnij() {
        zwolnijPamiec();
        if (karta != null) karta.close();
        for (Tekstura t : new Tekstura[]{tAtlas, tSpis, tSwiatlo, tNiebo}) if (t != null) t.zamknij();
        karta = null; tAtlas = tSpis = tSwiatlo = tNiebo = null;
    }

    // ------------------------------------------------------------------ płótna wspólne dla wszystkich scen
    static Tekstura kolor, glebia, odbicie, odbicieG;
    static final Tekstura[] BLASK = new Tekstura[6];
    private static boolean lustra;
    private static void plotna(int w, int h, int W, int H, boolean lu) {
        if (kolor == null || kolor.t.getWidth(0) != w || kolor.t.getHeight(0) != h) {
            if (kolor != null) { kolor.zamknij(); glebia.zamknij(); }
            kolor = Tekstura.nowa("scena", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, w, h, 1); glebia = Tekstura.nowa("głębia sceny", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, w, h, 1);
        }
        int ow = lu ? W : 1, oh = lu ? H : 1;
        if (odbicie == null || lustra != lu || odbicie.t.getWidth(0) != ow || odbicie.t.getHeight(0) != oh) {
            if (odbicie != null) { odbicie.zamknij(); odbicieG.zamknij(); }
            lustra = lu; odbicie = Tekstura.nowa("odbicie sceny", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, ow, oh, 1); odbicieG = Tekstura.nowa("głębia odbicia", GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, ow, oh, 1);
        }
        for (int i = 0; i < 6; i++) { int bw = Math.max(2, Math.round(W / (float) (2 << i))), bh = Math.max(2, Math.round(H / (float) (2 << i))); if (BLASK[i] == null || BLASK[i].t.getWidth(0) != bw || BLASK[i].t.getHeight(0) != bh) { if (BLASK[i] != null) BLASK[i].zamknij(); BLASK[i] = Tekstura.nowa("poświata " + i, GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, bw, bh, 1); } }
    }
    static void zwolnijPlotna() {
        for (Tekstura t : new Tekstura[]{kolor, glebia, odbicie, odbicieG}) if (t != null) t.zamknij();
        kolor = glebia = odbicie = odbicieG = null;
        for (int i = 0; i < 6; i++) if (BLASK[i] != null) { BLASK[i].zamknij(); BLASK[i] = null; }
    }

    // ------------------------------------------------------------------ kamera i rysowanie
    static final float BLISKO = .08f, DALEKO = 1600;
    /** Położenie kamery w tej klatce i to, o ile przez nią przesuwa się niebo oraz krople w powietrzu. */
    float niebX, niebY, powX, powY;
    private final Matrix4f kDol = new Matrix4f(), kLustro = new Matrix4f(), pom = new Matrix4f();
    private final Vector3f oko = new Vector3f();
    private static float zakres(float v, float[] z) { return v > 0 ? v * z[1] : -v * z[0]; }
    /** @param x y w położenie od -1 do 1: w bok, w górę i w głąb */
    void ustaw(float x, float y, float w, float fx, float fy) {
        float dx = zakres(x, zx), dy = zakres(w, zy), dz = zakres(y, zz), t = (float) Math.tan(Math.toRadians(kat / 2)), yaw = (float) Math.atan2(dx, ogn), pi = (float) Math.atan2(-dz, ogn);
        float cy = Mth.cos(yaw), sy = Mth.sin(yaw), cp = Mth.cos(pi), sp = Mth.sin(pi), q = 16f / 9;
        oko.set(kam[0] + dx, kam[1] + dy, kam[2] + dz);
        Vector3f pr = new Vector3f(cy, sy, 0), fw = new Vector3f(-sy * cp, cy * cp, sp), go = new Vector3f(sy * sp, -cy * sp, cp);
        Matrix4f v = new Matrix4f(pr.x, go.x, fw.x, 0, pr.y, go.y, fw.y, 0, pr.z, go.z, fw.z, 0, -pr.dot(oko), -go.dot(oko), -fw.dot(oko), 1);
        for (int i = 0; i < 2; i++) {
            float k = i == 0 ? -1 : 1;
            (i == 0 ? kDol : kLustro).set(1 / t / fx, 0, 0, 0, 0, k * q / t / fy, 0, 0, -2 * shift[0] / fx, -k * 2 * shift[1] * q / fy, (DALEKO + BLISKO) / (DALEKO - BLISKO), 1, 0, 0, -2 * DALEKO * BLISKO / (DALEKO - BLISKO), 0).mul(v);
        }
        niebX = (float) Math.tan(yaw) / (2 * t); niebY = (float) Math.tan(pi) / (2 * t) * q; powX = -dx / (2 * t) / 11 + niebX; powY = dz / (2 * t) * q / 11 + niebY;
    }
    private Matrix4f ruch(String n, float s, float gx) {
        Czesc c = czesci.get(n); pom.identity();
        if (n.endsWith(":glowa") && c.os != null) return pom.translation(c.os[0], c.os[1], .006f * Mth.sin(s * 1.5f)).rotateZ(gx).translate(-c.os[0], -c.os[1], 0);
        if (n.endsWith(":gora") || n.equals("?katana") && postac) return pom.translation(0, 0, .006f * Mth.sin(s * 1.5f));
        if (n.startsWith("jablko") || n.startsWith("zloto") || n.startsWith("diament")) return pom.translation(c.sr[0], c.sr[1], .10f * Mth.sin(s * 1.6f)).rotateZ(s * .9f).translate(-c.sr[0], -c.sr[1], 0);
        return pom;
    }
    /** Rysuje scenę, jej odbicie i poświatę. Obraz składa potem shader tapety. */
    void rysuj(int W, int H, float jakosc, float s, float gx) {
        boolean lu = lustro > -900;
        plotna(Math.round(W * jakosc), Math.round(H * jakosc), W, H, lu);
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer ind = q.getBuffer(ile * 6);
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        if (lu) przebieg(c, kLustro, true, odbicie, odbicieG, ind, q.type(), 1, s, gx);
        przebieg(c, kDol, false, kolor, glebia, ind, q.type(), 1 / jakosc, s, gx);
        GpuTextureView z = kolor.w;
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        for (int i = 0; i < 6; i++) try (RenderPass r = c.createRenderPass(() -> "Licho: poświata tapety", BLASK[i].w, OptionalInt.empty())) { r.setPipeline(i == 0 ? P_ZRODLO : P_DOL); r.bindTexture("Sampler0", z, gladko); r.draw(0, 3); z = BLASK[i].w; }
    }
    private void przebieg(CommandEncoder c, Matrix4f m, boolean odb, Tekstura na, Tekstura gl, GpuBuffer ind, VertexFormat.IndexType typ, float skala, float s, float gx) {
        Matrix4f tm = new Matrix4f(s, mapaW, mapaH, odb ? 1 : 0, mg[0], mg[1], mg[2], mg[3], mglaSr[0], mglaSr[1], mg[4], lustro, oko.x, oko.y, oko.z, .03f);
        Vector4f kol = new Vector4f(mgd[0], mgd[1], mgd[2], skala); Vector3f zero = new Vector3f();
        GpuBufferSlice[] u = new GpuBufferSlice[grupy.size()]; GpuBufferSlice stoi = null;
        for (int i = 0; i < u.length; i++) { Grupa g = grupy.get(i); u[i] = g.cz != null ? RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(m).mul(ruch(g.cz, s, gx)), kol, zero, tm) : stoi != null ? stoi : (stoi = RenderSystem.getDynamicUniforms().writeTransform(m, kol, zero, tm)); }
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR); var ostro = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST); var bloki = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true);
        try (RenderPass r = c.createRenderPass(() -> "Licho: scena tapety", na.w, OptionalInt.of(0), gl.w, OptionalDouble.of(1))) {
            RenderPipeline byl = null;
            for (int i = 0; i < u.length; i++) {
                Grupa g = grupy.get(i);
                if (odb && g.typ.equals("woda")) continue;
                RenderPipeline p = g.typ.equals("bryla") ? g.cull ? P_BRYLA : P_BRYLA2 : g.typ.equals("woda") || g.typ.equals("spad") ? P_WODA : P_MGLA;
                if (p != byl) {
                    r.setPipeline(byl = p); RenderSystem.bindDefaultUniforms(r);
                    r.bindTexture("Sampler0", tAtlas.w, bloki); r.bindTexture("Sampler1", tSwiatlo.w, gladko); r.bindTexture("Sampler2", tSpis.w, ostro);
                    r.bindTexture("Sampler3", odb ? tSpis.w : odbicie.w, gladko); // w odbiciu lustro nie jest czytane
                    r.setVertexBuffer(0, karta); r.setIndexBuffer(ind, typ);
                }
                r.setUniform("DynamicTransforms", u[i]);
                r.drawIndexed(0, g.od * 6, g.ile * 6, 1);
            }
        }
    }
}
