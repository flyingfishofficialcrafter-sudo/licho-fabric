package pl.licho.bron;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Rysuje broń z bliska: metal z odbiciami świata, dłoń, smugę i prawdziwy blask. Wszystko liczy karta graficzna. */
public final class Kuznia {
    /** Co ma trafić na ekran w tej klatce. */
    static final class Kadr {
        final Matrix4f baza = new Matrix4f();
        Model model;
        final Matrix4f[] czesci = {new Matrix4f(), new Matrix4f(), new Matrix4f()};
        final Vector4f stal = new Vector4f(1), blask = new Vector4f(1);
        final Vector3f r0 = new Vector3f(), r1 = new Vector3f();
        float czas, przod, blysk, zapal, styl, odbicia, blokowe, niebo, gruba, warstwa;
        /** Dla obrazka 16x16: jego bok razy dziesięć i sposób świecenia. Duża broń ma jedynkę. */
        float mini;
        /** Broń z pikseli: rząd palety, położenie jasnego pasa na ostrzu i czy miecz jest zaklęty. */
        float rzad, pas, zaklecie;
        Identifier skora;
        int dlon, smugi;
        ByteBuffer bDlon, bSmugi;
        /** Dłoń liczy się raz na kilka klatek, a między nimi jedzie razem z bronią. */
        final Matrix4f dlonG = new Matrix4f(), dlonRuch = new Matrix4f();
        final GpuBuffer[] dlonKarta = new GpuBuffer[3];
        int dlonNr, dlonOpis;
        float dlonOtw, dlonPlasko;
        long dlonOd;
        boolean dlonNowa;
        boolean jest;
    }
    static Kadr[] KADRY = {new Kadr(), new Kadr()};
    private static final int DLON_MAX = 4 * 24 * Dlon.NAJWIECEJ, SMUGI_MAX = 4 * 24 * 1400;

    private static final RenderPipeline P_BRON = bron("bron", "bron", false), P_BRON_BLASK = bron("bron_blask", "bron", true), P_REKA = bron("reka", "reka", false), P_REKA_BLASK = bron("reka_blask", "reka", true);
    private static final RenderPipeline P_PIKSELE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/piksele")).withVertexShader(Styl.id("core/piksel")).withFragmentShader(Styl.id("core/piksel"))
        .withSampler("Sampler0").withSampler("Sampler4").withoutBlend().withCull(false).withVertexFormat(Model.UKLAD, VertexFormat.Mode.TRIANGLES).build());
    private static final RenderPipeline P_CIECIE = ciecie("ciecie", false), P_CIECIE_BLASK = ciecie("ciecie_blask", true);
    private static final RenderPipeline P_DOL = pelny("blask_dol", true), P_EKRAN = pelny("blask_ekran", false);

    private static RenderPipeline bron(String n, String f, boolean blask) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/bron")).withFragmentShader(Styl.id("core/" + f))
            .withSampler("Sampler0").withoutBlend().withCull(false).withVertexFormat(Model.UKLAD, f.equals("reka") ? VertexFormat.Mode.QUADS : VertexFormat.Mode.TRIANGLES);
        if (blask) b.withShaderDefine("BLASK");
        else { b.withSampler("Sampler4"); if (f.equals("bron")) b.withSampler("Sampler1").withSampler("Sampler2").withSampler("Sampler3"); }
        return RenderPipelines.register(b.build());
    }
    private static RenderPipeline ciecie(String n, boolean blask) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/ciecie")).withFragmentShader(Styl.id("core/ciecie"))
            .withBlend(blask ? BlendFunction.ADDITIVE : BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS);
        if (blask) b.withShaderDefine("BLASK");
        return RenderPipelines.register(b.build());
    }
    private static RenderPipeline pelny(String n, boolean dol) {
        RenderPipeline.Builder b = RenderPipeline.builder().withLocation(Styl.id("pipeline/" + n)).withVertexShader(Styl.id("core/pelny")).withFragmentShader(Styl.id("core/pelny")).withSampler("Sampler0")
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        if (dol) b.withoutBlend(); else b.withBlend(BlendFunction.ADDITIVE).withShaderDefine("EKRAN").withSampler("Sampler1").withSampler("Sampler2");
        return RenderPipelines.register(b.build());
    }
    public static void start() { }
    private Kuznia() { }

    // ------------------------------------------------------------------ płótna
    private record Plotno(GpuTexture t, GpuTextureView w) {
        static Plotno nowe(String n, int s, int w, TextureFormat f) {
            GpuDevice d = RenderSystem.getDevice();
            GpuTexture t = d.createTexture(() -> "Licho: " + n, GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING, f, Math.max(1, s), Math.max(1, w), 1, 1);
            return new Plotno(t, d.createTextureView(t));
        }
        void zamknij() { w.close(); t.close(); }
    }
    private static int szer, wys;
    private static long odbicieOd;
    private static boolean nowePlotna = true;
    private static Plotno odb0, odb1, glebia;
    /** Połowa, ćwierć, ósma i trzydziesta druga część ekranu. */
    private static Plotno[] BLASK = new Plotno[4];
    private static final int[] DZIEL = {2, 4, 8, 32};
    private static void plotna(int s, int w) {
        if (s == szer && w == wys) return;
        if (szer != 0) { odb0.zamknij(); odb1.zamknij(); glebia.zamknij(); for (Plotno p : BLASK) p.zamknij(); }
        szer = s; wys = w; nowePlotna = nowyBlask = true;
        odb0 = Plotno.nowe("odbicie", s / 4, w / 4, TextureFormat.RGBA8); odb1 = Plotno.nowe("odbicie 2", s / 10, w / 10, TextureFormat.RGBA8);
        glebia = Plotno.nowe("głębia blasku", s / 2, w / 2, TextureFormat.DEPTH32);
        for (int i = 0; i < 4; i++) BLASK[i] = Plotno.nowe("blask " + i, s / DZIEL[i], w / DZIEL[i], TextureFormat.RGBA8);
    }
    /** Trzy bufory na zmianę, żeby nie czekać na kartę. */
    private static GpuBuffer[] RUCHOME = new GpuBuffer[3];
    private static int nr;
    private static GpuBuffer ruchomy() {
        int i = nr;
        if (RUCHOME[i] == null) RUCHOME[i] = RenderSystem.getDevice().createBuffer(() -> "Licho: ruchome", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, 2L * SMUGI_MAX);
        return RUCHOME[i];
    }
    static ByteBuffer dlonBufor(Kadr k) { if (k.bDlon == null) k.bDlon = MemoryUtil.memAlloc(DLON_MAX); k.bDlon.clear(); return k.bDlon; }
    private static final Matrix4f ODW = new Matrix4f();
    /** Czy siatka dłoni z poprzedniej klatki jeszcze pasuje; jeśli tak, wystarczy ją przesunąć razem z bronią. */
    static boolean dlonPasuje(Kadr k, Matrix4f g, int opis, float otw, float plasko, boolean lustro) {
        long t = System.nanoTime();
        if (k.dlon > 0 && k.dlonOpis == opis && t - k.dlonOd < 7_500_000L && Math.abs(otw - k.dlonOtw) < .02f && Math.abs(plasko - k.dlonPlasko) < .02f && rozni(g, k.dlonG) < .035f) {
            k.dlonG.invert(ODW); k.dlonRuch.set(g).mul(ODW);
            if (lustro) k.dlonRuch.scale(-1, 1, 1).scaleLocal(-1, 1, 1);
            return true;
        }
        k.dlonG.set(g); k.dlonRuch.identity(); k.dlonOpis = opis; k.dlonOtw = otw; k.dlonPlasko = plasko; k.dlonOd = t; k.dlonNowa = true;
        return false;
    }
    private static float rozni(Matrix4f a, Matrix4f b) {
        return Math.max(Math.max(Math.abs(a.m30() - b.m30()), Math.max(Math.abs(a.m31() - b.m31()), Math.abs(a.m32() - b.m32()))),
            Math.max(Math.max(Math.abs(a.m00() - b.m00()), Math.abs(a.m01() - b.m01())), Math.max(Math.max(Math.abs(a.m10() - b.m10()), Math.abs(a.m11() - b.m11())), Math.max(Math.abs(a.m02() - b.m02()), Math.abs(a.m12() - b.m12())))));
    }
    static ByteBuffer smugiBufor(Kadr k) { if (k.bSmugi == null) k.bSmugi = MemoryUtil.memAlloc(SMUGI_MAX); k.bSmugi.clear(); return k.bSmugi; }

    // ------------------------------------------------------------------ rysowanie
    private static GpuTextureView obraz(Identifier i) { return Minecraft.getInstance().getTextureManager().getTexture(i).getTextureView(); }

    /** Wołane zaraz po narysowaniu ręki przez grę: głębia jest już czysta, a świat gotowy. */
    public static void rysuj() {
        if (!KADRY[0].jest && !KADRY[1].jest) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget e = mc.getMainRenderTarget();
        CommandEncoder c = RenderSystem.getDevice().createCommandEncoder();
        // Broń z pikseli nie potrzebuje odbić ani blasku, więc całość to jedno rysowanie zamiast siedmiu.
        boolean gladka = KADRY[0].jest && !KADRY[0].model.piksele || KADRY[1].jest && !KADRY[1].model.piksele;
        nr = (nr + 1) % 3;
        if (gladka) { plotna(e.width, e.height); obszar(e.width, e.height); }
        // Odbicie w stali jest mocno rozmyte, więc wystarczy je odświeżać 90 razy na sekundę.
        long t = pl.licho.Zegar.nano();
        if (gladka && (nowePlotna || Math.abs(t - odbicieOd) > 11_000_000L)) { pelny(c, e.getColorTextureView(), odb0, 0); pelny(c, odb0.w, odb1, 0); odbicieOd = t; nowePlotna = false; }
        GpuBufferSlice[][] dane = new GpuBufferSlice[2][];
        for (int i = 0; i < 2; i++) if (KADRY[i].jest) dane[i] = przygotuj(KADRY[i], i, c);
        try (RenderPass r = c.createRenderPass(() -> "Licho: broń", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) { for (int i = 0; i < 2; i++) if (dane[i] != null) sceny(r, KADRY[i], i, dane[i], false); }
        float moc = Math.max(KADRY[0].blask.w, KADRY[1].blask.w);
        if (gladka && moc > 0) {
            // Powyżej 220 klatek na sekundę poświata z poprzedniej klatki nie różni się niczym widocznym, a to pięć z siedmiu rysowań broni.
            if (nowyBlask || !Moduly.PRZYSP.wl || !Moduly.PRZ_POSW.v || System.nanoTime() - blaskOd > 4_500_000L) {
                blaskOd = System.nanoTime(); nowyBlask = false;
                bx0 = ox0; by0 = oy0; bx1 = ox1; by1 = oy1;
                try (RenderPass r = c.createRenderPass(() -> "Licho: źródła blasku", BLASK[0].w, OptionalInt.of(0xFF000000), glebia.w, OptionalDouble.of(1))) { wytnij(r, 2); for (int i = 0; i < 2; i++) if (dane[i] != null && !KADRY[i].model.piksele) sceny(r, KADRY[i], i, dane[i], true); }
                for (int i = 1; i < 4; i++) pelny(c, BLASK[i - 1].w, BLASK[i], DZIEL[i]);
            }
            ox0 = bx0; oy0 = by0; ox1 = bx1; oy1 = by1;
            try (RenderPass r = pl.licho.szybko.Plotna.wl() ? c.createRenderPass(() -> "Licho: blask", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty()) : c.createRenderPass(() -> "Licho: blask", e.getColorTextureView(), OptionalInt.empty())) {
                r.setPipeline(P_EKRAN);
                wytnij(r, 1);
                for (int i = 1; i < 4; i++) r.bindTexture("Sampler" + (i - 1), BLASK[i].w, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                r.draw(0, 3);
            }
        }
        if (!gladka || moc <= 0) nowyBlask = true;
        KADRY[0].jest = KADRY[1].jest = false;
    }
    private static void pelny(CommandEncoder c, GpuTextureView z, Plotno na, int dziel) {
        try (RenderPass r = c.createRenderPass(() -> "Licho: rozmycie", na.w, dziel == 0 ? OptionalInt.empty() : OptionalInt.of(0xFF000000))) {
            r.setPipeline(P_DOL);
            if (dziel != 0) wytnij(r, dziel);
            r.bindTexture("Sampler0", z, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            r.draw(0, 3);
        }
    }

    // ------------------------------------------------------------------ obszar blasku
    private static int ox0, oy0, ox1, oy1, bx0, by0, bx1, by1;
    private static long blaskOd;
    private static boolean nowyBlask = true;
    private static float mnx, mny, mxx, mxy;
    private static final Vector3f PKT = new Vector3f();
    private static final Matrix4f MAC = new Matrix4f();
    /** Broń zajmuje kawałek ekranu, więc blask też liczy się tylko tam. */
    private static void obszar(int s, int w) {
        mnx = mny = 9; mxx = mxy = -9;
        float fy = 1 / (float) Math.tan(Math.toRadians(35)), fx = fy * w / s;
        for (Kadr k : KADRY) {
            if (!k.jest) continue;
            for (int j = 0; j < k.model.czesci.length; j++) {
                float[] g = k.model.czesci[j].granice;
                MAC.set(k.baza).mul(k.czesci[j]);
                for (int i = 0; i < 8; i++) punkt(MAC.transformPosition(g[(i & 1) * 3], g[1 + (i >> 1 & 1) * 3], g[2 + (i >> 2) * 3], PKT), fx, fy);
            }
            ByteBuffer b = k.bSmugi;
            for (int i = 0, n = k.smugi * 4; i < n; i++) punkt(k.baza.transformPosition(b.getFloat(i * 24), b.getFloat(i * 24 + 4), b.getFloat(i * 24 + 8), PKT), fx, fy);
        }
        float m = .22f;
        ox0 = Math.clamp((int) ((mnx - m * w / s + 1) * .5f * s), 0, s); ox1 = Math.clamp((int) ((mxx + m * w / s + 1) * .5f * s), 0, s);
        oy0 = Math.clamp((int) ((mny - m + 1) * .5f * w), 0, w); oy1 = Math.clamp((int) ((mxy + m + 1) * .5f * w), 0, w);
    }
    private static void punkt(Vector3f p, float fx, float fy) {
        // Tuż przy oku rzut ucieka w nieskończoność; wtedy bierzemy brzeg ekranu.
        float z = Math.max(.05f, -p.z), x = Math.clamp(p.x * fx / z, -1, 1), y = Math.clamp(p.y * fy / z, -1, 1);
        if (x < mnx) mnx = x; if (x > mxx) mxx = x; if (y < mny) mny = y; if (y > mxy) mxy = y;
    }
    private static void wytnij(RenderPass r, int d) {
        int s = Math.max(1, szer / d), w = Math.max(1, wys / d), x = Math.max(0, ox0 / d - 1), y = Math.max(0, oy0 / d - 1);
        r.enableScissor(x, y, Math.max(1, Math.min(s, ox1 / d + 2) - x), Math.max(1, Math.min(w, oy1 / d + 2) - y));
    }

    private static GpuBufferSlice[] przygotuj(Kadr k, int i, CommandEncoder c) {
        // Wczytywanie tekstur i buforów musi się skończyć, zanim zacznie się rysowanie.
        if (k.dlon > 0) obraz(k.skora);
        if (k.dlon > 0 || k.smugi > 0) RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).getBuffer(Math.max(k.dlon, k.smugi) * 6);
        GpuBuffer b = ruchomy();
        long od = (long) i * SMUGI_MAX;
        if (k.dlon > 0 && k.dlonNowa) {
            k.dlonNr = (k.dlonNr + 1) % 3; k.dlonNowa = false;
            if (k.dlonKarta[k.dlonNr] == null) k.dlonKarta[k.dlonNr] = RenderSystem.getDevice().createBuffer(() -> "Licho: dłoń", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, DLON_MAX);
            k.bDlon.flip(); c.writeToBuffer(k.dlonKarta[k.dlonNr].slice(0, k.bDlon.remaining()), k.bDlon);
        }
        if (k.smugi > 0) { k.bSmugi.flip(); c.writeToBuffer(b.slice(od, k.bSmugi.remaining()), k.bSmugi); }
        float kam = Minecraft.getInstance().gameRenderer.getMainCamera().yRot() * ((float) Math.PI / 180);
        Matrix4f t = new Matrix4f(k.blask.x, k.blask.y, k.blask.z, k.blask.w, k.czas, k.przod, k.blysk, k.zapal, k.stal.x, k.stal.y, k.stal.z, k.stal.w, k.blokowe, k.niebo, kam, k.styl);
        Vector4f o = new Vector4f(k.model.py, k.model.ky - k.model.py, k.odbicia, k.mini);
        Vector3f zero = new Vector3f();
        GpuBufferSlice[] s = new GpuBufferSlice[5];
        if (k.model.piksele) { o.set(k.rzad, k.blysk, k.pas, k.zaklecie); t.m00(k.blokowe).m01(k.niebo).m02(k.czas); }
        for (int j = 0; j < k.model.czesci.length; j++) s[j] = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(k.baza).mul(k.czesci[j]), o, zero, t);
        if (k.dlon > 0) {
            Vector3f a = k.baza.transformPosition(k.r0, new Vector3f()), e = k.baza.transformPosition(k.r1, new Vector3f());
            s[3] = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(k.baza).mul(k.dlonRuch), o, zero, new Matrix4f(k.blask.x, k.blask.y, k.blask.z, k.blysk, a.x, a.y, a.z, k.gruba, e.x, e.y, e.z, k.warstwa, k.blokowe, k.niebo, 0, 0));
        }
        if (k.smugi > 0) {
            if (k.model.piksele) for (int j = 0; j < 3; j++) {
                // Trzy równe barwy smugi: takie jak na ostrzu albo z koloru gracza.
                int b2 = pl.licho.ust.Moduly.POSW_BARWA.v == 0 ? Piksele.kolor((int) k.rzad, 5 - j) : 0;
                float m = j == 0 ? 1 : j == 1 ? .86f : .62f, bi = j == 0 ? .5f : 0;
                if (pl.licho.ust.Moduly.POSW_BARWA.v == 0) t.setColumn(j, new Vector4f((b2 >> 16 & 255) / 255f, (b2 >> 8 & 255) / 255f, (b2 & 255) / 255f, 0));
                else t.setColumn(j, new Vector4f(k.blask.x * m + (1 - k.blask.x) * bi, k.blask.y * m + (1 - k.blask.y) * bi, k.blask.z * m + (1 - k.blask.z) * bi, 0));
            }
            s[4] = RenderSystem.getDynamicUniforms().writeTransform(k.baza, new Vector4f(k.blask.x, k.blask.y, k.blask.z, k.model.piksele ? 2 : 1), zero, t);
        }
        return s;
    }

    private static void sceny(RenderPass r, Kadr k, int i, GpuBufferSlice[] u, boolean blask) {
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        var zblizenia = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuTextureView lm = Minecraft.getInstance().gameRenderer.lightTexture().getTextureView();
        GpuBuffer ruchome = ruchomy();
        int od = i * SMUGI_MAX / 24;
        boolean piksele = k.model.piksele;
        r.setPipeline(piksele ? P_PIKSELE : blask ? P_BRON_BLASK : P_BRON);
        RenderSystem.bindDefaultUniforms(r);
        r.bindTexture("Sampler0", piksele ? obraz(Piksele.PALETA) : k.model.kolor, piksele ? RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST) : zblizenia);
        if (piksele) r.bindTexture("Sampler4", lm, gladko);
        else if (!blask) {
            r.bindTexture("Sampler1", k.model.metal, zblizenia); r.bindTexture("Sampler2", k.model.normalna, zblizenia);
            r.bindTexture("Sampler3", odb1.w, gladko); r.bindTexture("Sampler4", lm, gladko);
        }
        for (int j = 0; j < k.model.czesci.length; j++) {
            Model.Czesc c = k.model.czesci[j];
            r.setUniform("DynamicTransforms", u[j]);
            r.setVertexBuffer(0, c.punkty);
            r.setIndexBuffer(c.indeksy, VertexFormat.IndexType.INT);
            r.drawIndexed(0, 0, c.ile, 1);
        }
        if (k.dlon > 0) {
            GpuBuffer ind = q.getBuffer(k.dlon * 6);
            r.setPipeline(blask ? P_REKA_BLASK : P_REKA);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u[3]);
            r.bindTexture("Sampler0", obraz(k.skora), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            if (!blask) r.bindTexture("Sampler4", lm, gladko);
            r.setVertexBuffer(0, k.dlonKarta[k.dlonNr]);
            r.setIndexBuffer(ind, q.type());
            r.drawIndexed(0, 0, k.dlon * 6, 1);
        }
        if (k.smugi > 0) {
            GpuBuffer ind = q.getBuffer(k.smugi * 6);
            r.setPipeline(blask ? P_CIECIE_BLASK : P_CIECIE);
            RenderSystem.bindDefaultUniforms(r);
            r.setUniform("DynamicTransforms", u[4]);
            r.setVertexBuffer(0, ruchome);
            r.setIndexBuffer(ind, q.type());
            r.drawIndexed(od, 0, k.smugi * 6, 1);
        }
    }
}
