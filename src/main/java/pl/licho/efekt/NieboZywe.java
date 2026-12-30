package pl.licho.efekt;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/**
 * Nieba liczone na żywo: prawdziwe chmury ze światłem, zorza i czarna dziura.
 * Ciężka część powstaje po małym kawałku na klatkę w obrazie obok, a na ekran trafia gotowy obraz.
 * Dwa ostatnie obrazy przenikają się i płyną z wiatrem, więc ruch jest gładki przy każdej liczbie klatek.
 */
final class NieboZywe {
    /** Numer 0 to żywa doba: niebo idzie za porą dnia i pogodą w grze. */
    static final int DOBA = 0;
    private static final Identifier BRYLA = Styl.id("textures/niebo/bryla.png"), DROGA = Styl.id("textures/niebo/droga.png"), TARCZE = Styl.id("textures/niebo/tarcze.png");
    private static final int[] BOK = {384, 512, 768, 1024}, KROKI = {30, 44, 64, 96};

    /** Jedno niebo: czym je policzyć i jakim światłem. */
    static final class Wzor {
        String id, licz;
        float az, el, rozm, wiatr, kat;
        /** pokrycie, gęstość, spód, góra, mgła | moc, ekspozycja | światło rgb | otoczenie rgb | powietrze */
        final float[] w = new float[14];
        int mgla, barwa;
        float jasno;
        boolean burza, gwiazdy, droga, tarcza;
        Identifier obraz;
        RenderPipeline sklad;
    }
    static final Wzor[] W;
    private static final RenderPipeline P_CHMURY, P_ZORZA, P_DZIURA;

    static {
        List<Wzor> l = new ArrayList<>();
        Wzor d = new Wzor();
        d.id = "doba"; d.licz = "CHMURY"; d.wiatr = 1; d.burza = d.gwiazdy = d.droga = d.tarcza = true; d.jasno = -1; d.obraz = DROGA;
        d.sklad = sklad(d, List.of("DOBA"), 0);
        l.add(d);
        try (var r = new InputStreamReader(NieboZywe.class.getResourceAsStream("/assets/licho/niebo/zywe.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonArray()) l.add(wzor(e.getAsJsonObject()));
        } catch (Exception e) { throw new IllegalStateException("niebo/zywe.json", e); }
        W = l.toArray(new Wzor[0]);
        P_CHMURY = kafel("chmury", null); P_ZORZA = kafel("zorza", "ZORZA"); P_DZIURA = kafel("dziura", "DZIURA");
    }
    private static float f(JsonObject o, String k, float dom) { return o.has(k) ? o.get(k).getAsFloat() : dom; }
    private static void tab(JsonObject o, String k, float[] w, int od) { if (o.has(k)) { JsonArray a = o.getAsJsonArray(k); for (int i = 0; i < a.size(); i++) w[od + i] = a.get(i).getAsFloat(); } }
    private static Wzor wzor(JsonObject o) {
        Wzor w = new Wzor();
        w.id = o.get("id").getAsString(); w.licz = o.has("licz") ? o.get("licz").getAsString() : null;
        w.az = f(o, "az", 0); w.el = f(o, "el", 40); w.rozm = f(o, "rozmiar", .03f); w.wiatr = f(o, "wiatr", 1); w.kat = f(o, "kat", 0); w.jasno = f(o, "jasno", 1);
        w.w[3] = 3; w.w[2] = 1; w.w[7] = w.w[8] = w.w[9] = 1;
        tab(o, "chmury", w.w, 0); w.w[5] = f(o, "moc", 1); w.w[6] = f(o, "eks", 1); tab(o, "swiatlo", w.w, 7); tab(o, "otoczenie", w.w, 10); w.w[13] = f(o, "powietrze", 0);
        w.mgla = Integer.parseInt(o.get("mgla").getAsString(), 16); w.barwa = Integer.parseInt(o.get("barwa").getAsString(), 16);
        List<String> t = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("tlo")) t.add(e.getAsString());
        for (String s : t) { w.burza |= s.startsWith("BURZA"); w.gwiazdy |= s.startsWith("GWIAZDY"); w.droga |= s.startsWith("DROGA"); w.tarcza |= s.equals("KSIEZYC") || s.equals("SATURN") || s.equals("ZACMIENIE"); }
        w.obraz = o.has("obraz") ? Styl.id("textures/niebo/" + o.get("obraz").getAsString() + ".png") : w.droga ? DROGA : TARCZE;
        w.sklad = sklad(w, t, f(o, "faza", 0));
        return w;
    }
    private static RenderPipeline sklad(Wzor w, List<String> tlo, float faza) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/zywe_" + w.id)).withVertexShader(Styl.id("core/niebo")).withFragmentShader(Styl.id("core/niebo2"))
            .withSampler("Sampler0").withSampler("Sampler1").withSampler("Sampler2").withSampler("Sampler3").withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS);
        for (String s : tlo) { int i = s.indexOf(' '); if (i < 0) b.withShaderDefine(s); else b.withShaderDefine(s.substring(0, i), Float.parseFloat(s.substring(i + 1))); }
        b.withShaderDefine("FAZA", faza);
        if (w.licz == null) b.withShaderDefine("BEZ_CHMUR");
        return RenderPipelines.register(b.build());
    }
    private static RenderPipeline kafel(String n, String co) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(Styl.id("pipeline/kafel_" + n)).withVertexShader(Styl.id("core/pelny")).withFragmentShader(Styl.id("core/zywe"))
            .withSampler("Sampler0").withoutBlend().withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        if (co != null) b.withShaderDefine(co);
        return RenderPipelines.register(b.build());
    }
    private NieboZywe() { }
    static void start() { }

    // ------------------------------------------------------------------ obrazy nieba
    private static final GpuTexture[] T = new GpuTexture[3];
    private static final GpuTextureView[] V = new GpuTextureView[3];
    private static final double[] WX = new double[3], WZ = new double[3];
    /** Starszy, nowszy, właśnie liczony i zatrzymany na czas przejścia do innego nieba. */
    private static int a = -1, b = -1, r = -1, z = -1, zDla = -1, dla = -1, bok, kroki, poz;
    private static double wx = 11, wz = 9, zapas, okres = 2;
    private static long ostatnio, zamiana;
    private static int[] kafelki = {};
    private static final Vector3f CEL = new Vector3f(), SWIECI = new Vector3f();
    private static final float[] P = new float[14];
    private static int mglaDoby = 0xC4DDF2, barwaDoby = 0xFFFFFF;
    static long policzone;

    static int mgla(int nr) { return nr == DOBA ? mglaDoby : W[nr].mgla; }
    static int barwa(int nr) { return nr == DOBA ? barwaDoby : W[nr].barwa; }
    static boolean gotowe(int nr) { return W[nr].licz == null || dla == nr && b >= 0; }
    static void poPrzejsciu() { z = -1; }
    static void zwolnij() {
        if (bok == 0) return;
        for (int i = 0; i < 3; i++) { if (V[i] != null) V[i].close(); if (T[i] != null) T[i].close(); V[i] = null; T[i] = null; }
        bok = 0; a = b = r = z = dla = -1;
        TextureManager t = Minecraft.getInstance().getTextureManager();
        t.release(BRYLA); t.release(TARCZE); for (Wzor w : W) t.release(w.obraz);
    }

    private static float dl(int s, float u, float v) { float y = s == 0 ? -1 : s == 1 ? -v : s == 2 ? v : s == 3 ? 1 : s == 4 ? u : -u; return y / Mth.sqrt(1 + u * u + v * v); }
    private static void kierunek(int s, float u, float v, Vector3f o) {
        switch (s) { case 0 -> o.set(u, -1, v); case 1 -> o.set(u, -v, -1); case 2 -> o.set(u, v, 1); case 3 -> o.set(u, 1, -v); case 4 -> o.set(1, u, v); default -> o.set(-1, -u, v); }
        o.normalize();
    }
    /** Tylko te kawałki, które widać nad ziemią, a przy czarnej dziurze tylko jej okolica. */
    private static int[] wybierz(Wzor w) {
        int n = bok / 128, ile = 0;
        int[] k = new int[6 * n * n];
        Vector3f o = new Vector3f();
        float c = w.kat > 0 ? Mth.cos((w.kat + 80f / n) * Mth.DEG_TO_RAD) : -2;
        for (int s = 1; s < 6; s++) for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            float u0 = 2f * x / n - 1, u1 = 2f * (x + 1) / n - 1, v0 = 2f * y / n - 1, v1 = 2f * (y + 1) / n - 1;
            if (Math.max(Math.max(dl(s, u0, v0), dl(s, u1, v0)), Math.max(dl(s, u0, v1), dl(s, u1, v1))) < -.012f) continue;
            kierunek(s, (u0 + u1) / 2, (v0 + v1) / 2, o);
            if (o.dot(CEL) < c) continue;
            k[ile++] = s << 16 | y << 8 | x;
        }
        return java.util.Arrays.copyOf(k, ile);
    }

    /** Raz na klatkę, zanim niebo trafi na ekran. */
    static void takt(int nr, long n) {
        Wzor w = W[nr];
        double dt = Mth.clamp((n - ostatnio) / 1e9, 0, .1);
        ostatnio = n;
        double v = w.wiatr * Moduly.NIEBO_WIATR.v * dt;
        wx += v * .012; wz += v * .005;
        ustal(nr);
        if (w.licz == null) return;
        int q = Moduly.NIEBO_JAKOSC.v, naRaz = 0;
        if (bok != BOK[q]) {
            zwolnij();
            bok = BOK[q]; kroki = KROKI[q];
            var g = RenderSystem.getDevice();
            for (int i = 0; i < 3; i++) {
                T[i] = g.createTexture("Licho: niebo " + i, GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, bok * 3, bok * 2, 1, 1);
                g.createCommandEncoder().clearColorTexture(T[i], 0xFF000000);
                V[i] = g.createTextureView(T[i]);
            }
            naRaz = 9999;
        }
        if (nr != dla) {
            if (b >= 0 && dla >= 0 && z < 0) { z = b; zDla = dla; }
            a = b = r = -1; dla = nr;
        }
        okres = "ZORZA".equals(w.licz) ? .9 : "DZIURA".equals(w.licz) ? .22 : 2;
        if (r < 0) {
            for (int i = 0; i < 3; i++) if (i != a && i != b && i != z) r = i;
            if (r < 0) return;
            kafelki = wybierz(w); poz = 0; zapas = 0; WX[r] = wx; WZ[r] = wz;
            if (w.kat > 0) RenderSystem.getDevice().createCommandEncoder().clearColorTexture(T[r], 0xFF000000); // poza okolicą celu ma nie zostać poprzednie niebo
            // cały obraz liczy się dla jednej chwili, inaczej kawałki nie pasowałyby do siebie
            U_KOL.set(kroki, P[6], bok, 0); U_CZAS.set((float) (n / 1e9 % 40000), (float) wx, (float) wz);
            U_TM.set(P[0], P[1], P[2], P[3], SWIECI.x, SWIECI.y, SWIECI.z, P[5], P[7], P[8], P[9], P[4], P[10], P[11], P[12], P[13]);
        }
        int len = kafelki.length;
        if (poz < len) {
            if (b < 0) naRaz = Math.max(naRaz, pl.licho.Zegar.film != 0 && pl.licho.Plotno.inne == null ? len : Math.max(6, len / 8)); // pierwszy obraz ma być od razu
            else { zapas += len * dt / okres * 1.12; naRaz = Math.max(naRaz, (int) zapas); zapas -= (int) zapas; }
            if (naRaz > 0) policz(w, Math.min(len, poz + naRaz));
        }
        if (poz >= len && (b < 0 || n - zamiana >= okres * 1e9)) { a = b < 0 ? r : b; b = r; r = -1; zamiana = n; }
    }
    private static void policz(Wzor w, int doKtorego) {
        var t = Minecraft.getInstance().getTextureManager().getTexture(BRYLA).getTextureView();
        // zapisane ustawienia żyją jedną klatkę, więc przed każdą porcją idą od nowa
        GpuBufferSlice u = swieze();
        try (RenderPass p = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Licho: kawałek nieba", V[r], OptionalInt.empty())) {
            p.setPipeline("ZORZA".equals(w.licz) ? P_ZORZA : "DZIURA".equals(w.licz) ? P_DZIURA : P_CHMURY);
            RenderSystem.bindDefaultUniforms(p);
            p.setUniform("DynamicTransforms", u);
            p.bindTexture("Sampler0", t, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            for (; poz < doKtorego; poz++) {
                int k = kafelki[poz], s = k >> 16;
                p.enableScissor(s % 3 * bok + (k & 255) * 128, s / 3 * bok + (k >> 8 & 255) * 128, 128, 128);
                p.draw(0, 3); policzone++;
            }
        }
    }
    private static final Matrix4f U_TM = new Matrix4f();
    private static final Vector4f U_KOL = new Vector4f();
    private static final Vector3f U_CZAS = new Vector3f();
    private static GpuBufferSlice swieze() { return RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), U_KOL, U_CZAS, U_TM); }

    // ------------------------------------------------------------------ światło
    private static final float[] KATY = {30, 9, 3.5f, -1, -6, -10, -16};
    private static final float[][] DZIEN = {
        {.54f, .95f, 1.5f, 4.3f, .020f, 19, .62f, 1, .96f, .88f, .20f, .30f, .46f, 1},
        {.54f, .92f, 1.6f, 4.4f, .016f, 20, .70f, 1, .74f, .46f, .18f, .20f, .32f, 1},
        {.55f, .85f, 1.7f, 4.6f, .012f, 21, .80f, 1, .50f, .20f, .16f, .13f, .20f, 1},
        {.55f, .75f, 1.8f, 4.6f, .010f, 20, 1.02f, 1, .30f, .32f, .13f, .085f, .22f, 1},
        {.54f, .70f, 1.7f, 4.4f, .012f, 11, 1.10f, .55f, .24f, .42f, .045f, .050f, .14f, 1},
        {.52f, .60f, 1.6f, 4.2f, .015f, 0, 1.05f, .24f, .31f, .44f, .014f, .020f, .046f, .8f},
        {.50f, .55f, 1.6f, 4.0f, .016f, .55f, 1, .24f, .31f, .44f, .010f, .015f, .030f, .55f}};
    private static final int[] MGLY = {0xC4DDF2, 0xD2D2CC, 0xDDB898, 0xBE95A2, 0x4C4B74, 0x1A2234, 0x121A2A}, BARWY = {0xFFFFFF, 0xFFE9CC, 0xFFD0A0, 0xFFC8C8, 0xC4C0F0, 0xB0C0F0, 0xA8C0F0};
    private static final float[] DESZCZ = {1.12f, 1.3f, .8f, 5.4f, .022f, 3.2f, .62f, .62f, .70f, .80f, .060f, .076f, .092f, .5f};
    private static float faza, burzy;

    private static boolean nocWMenu;
    private static void ustal(int nr) {
        // W menu bez świata przełącznik pory ma działać od razu, a nie po dwóch obrazach.
        if (nr == DOBA && nocWMenu != Powietrze.nocWOknie) { nocWMenu = Powietrze.nocWOknie; if (Minecraft.getInstance().level == null) dla = -1; }
        Wzor w = W[nr];
        float ile = Moduly.NIEBO_CHM_ILE.f() / 100;
        if (nr != DOBA) {
            System.arraycopy(w.w, 0, P, 0, 14);
            float az = w.az * Mth.DEG_TO_RAD, el = w.el * Mth.DEG_TO_RAD;
            CEL.set(Mth.sin(az) * Mth.cos(el), Mth.sin(el), Mth.cos(az) * Mth.cos(el)); SWIECI.set(CEL);
        } else {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel l = mc.level;
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            long pora = l != null ? l.getDayTime() : Powietrze.nocWOknie ? 209500 : 195500; // bez świata niebo widać tylko w okienku menu
            if (Moduly.NIEBO_CZAS_WL.v) pora = pora / 24000 * 24000 + (long) ((Moduly.NIEBO_CZAS.v + 18) % 24 * 1000);
            // ta sama droga słońca co w grze: wschód na +x, w południe nad głową
            double f = (pora % 24000 + (Moduly.NIEBO_CZAS_WL.v ? 0 : pt)) / 24000 - .25; f -= Math.floor(f);
            double k = (f + (.5 - Math.cos(f * Math.PI) / 2 - f) / 3) * Math.PI * 2;
            CEL.set((float) -Math.sin(k), (float) Math.cos(k), 0);
            float el = (float) Math.asin(CEL.y) * Mth.RAD_TO_DEG;
            int i = 0;
            while (i < KATY.length - 2 && el < KATY[i + 1]) i++;
            float m = Mth.clamp((KATY[i] - el) / (KATY[i] - KATY[i + 1]), 0, 1);
            for (int j = 0; j < 14; j++) P[j] = Mth.lerp(m, DZIEN[i][j], DZIEN[i + 1][j]);
            mglaDoby = Styl.miks(0xFF000000 | MGLY[i], 0xFF000000 | MGLY[i + 1], m) & 0xFFFFFF; barwaDoby = Styl.miks(0xFF000000 | BARWY[i], 0xFF000000 | BARWY[i + 1], m) & 0xFFFFFF;
            faza = (pora / 24000 % 8) / 8f;
            SWIECI.set(CEL);
            if (el < -10) { SWIECI.negate(); P[5] *= .30f + .70f * Math.abs(1 - 2 * faza); }
            // każdy dzień jest trochę inny: raz prawie czyste niebo, raz dużo chmur
            long dz = pora / 24000 * 0x9E3779B97F4A7C15L; float los = (dz >>> 40 & 0xFFFF) / 65535f;
            P[0] += (los - .45f) * .16f;
            burzy = Moduly.NIEBO_POGODA.v && l != null ? l.getRainLevel(pt) : 0;
            if (burzy > 0) {
                float dzien = Mth.clamp((el + 8) / 16, .05f, 1);
                for (int j = 0; j < 14; j++) P[j] = Mth.lerp(burzy, P[j], DESZCZ[j] * (j == 5 || j >= 10 && j < 13 ? dzien : 1));
                mglaDoby = Styl.miks(0xFF000000 | mglaDoby, 0xFF000000 | Styl.miks(0xFF10151B, 0xFF465058, dzien), burzy * .85f) & 0xFFFFFF;
            }
        }
        P[0] = ile <= 0 ? 0 : P[0] <= 0 ? 0 : Math.max(.02f, P[0] + (ile - 1) * .42f);
    }

    // ------------------------------------------------------------------ na ekran
    private static final Vector3f BLYSK = new Vector3f();
    private static long blyskOd, spadOd;
    private static int spadNr = 1;
    /** Błyskawica: ostry błysk, przygaśnięcie i drugi, dłuższy. */
    private static float blysk(long n, boolean burza) {
        ThreadLocalRandom l = ThreadLocalRandom.current();
        if (burza && n > blyskOd + 6e8) { blyskOd = n + (long) (2.2e9 + l.nextDouble() * 6e9); nowyBlysk(l); }
        float t = (n - blyskOd) / 1e9f;
        return t < 0 || t > .6f ? 0 : t < .05f ? 1 : t < .10f ? .22f : t < .16f ? .85f : (float) Math.pow(1 - (t - .16f) / .44f, 1.6) * .8f;
    }
    private static void nowyBlysk(ThreadLocalRandom l) { float k = l.nextFloat() * Mth.TWO_PI; BLYSK.set(Mth.sin(k), .26f, Mth.cos(k)).normalize(); }

    static void rysuj(int nr, float krycie, float odslona, Matrix4f widok, long n, GpuBuffer kostka) {
        Wzor w = W[nr];
        int s0 = a, s1 = b;
        if (w.licz != null) {
            if (dla != nr || b < 0) { if (z < 0 || zDla != nr) return; s0 = s1 = z; }
        }
        Minecraft mc = Minecraft.getInstance();
        TextureManager tm = mc.getTextureManager();
        float kat = Moduly.NIEBO_KAT.f() * Mth.DEG_TO_RAD, j = Moduly.NIEBO_JASN.f() / 100, bl = 0;
        if ("droga".equals(w.id) || "mglawica".equals(w.id)) kat += (float) (n / 1e9 * Moduly.NIEBO_OBROT.v / 360 % (Math.PI * 2));
        if (nr == DOBA) kat = 0;
        if (w.burza && Moduly.NIEBO_BLYSKI.v) {
            if (nr == DOBA) { if (Niebo.grzmot) { Niebo.grzmot = false; if (n - blyskOd > 6e8) { nowyBlysk(ThreadLocalRandom.current()); blyskOd = n; } } }
            bl = blysk(n, nr != DOBA);
        }
        if (bl <= 0 && w.gwiazdy && Moduly.NIEBO_GWIAZDY.v) { // spadająca gwiazda: numer w całości, czas lotu w ułamku
            float t = (n - spadOd) / 1.1e9f;
            if (t > 1) { spadOd = n + (long) (2e9 + ThreadLocalRandom.current().nextDouble() * 7e9); spadNr = 2 + ThreadLocalRandom.current().nextInt(900); }
            else if (t > 0) bl = spadNr + Math.min(t, .999f);
        }
        float wys = Mth.lerp(.35f, w.licz == null ? 1 : P[2], w.licz == null ? 2 : P[3]), miesz = s0 == s1 ? 1 : Mth.clamp((float) ((n - zamiana) / 1e9 / okres), 0, 1);
        int mg = mgla(nr), od = Moduly.NIEBO_ODC_WL.v ? Moduly.NIEBO_ODC.kolor() : 0xFFFFFF;
        boolean chm = w.licz == null || "CHMURY".equals(w.licz);
        float rozm = Moduly.NIEBO_TARCZA.f() / 100, dx0 = 0, dz0 = 0, dx1 = 0, dz1 = 0;
        if (w.licz != null && chm) { dx0 = (float) (wx - WX[s0]); dz0 = (float) (wz - WZ[s0]); dx1 = (float) (wx - WX[s1]); dz1 = (float) (wz - WZ[s1]); }
        Matrix4f p = new Matrix4f(dx0, dz0, dx1, dz1, miesz, odslona, Moduly.NIEBO_KONTR.f() / 100, Moduly.NIEBO_NASYC.f() / 100, CEL.x, CEL.y, CEL.z, nr == DOBA ? Math.round(rozm * 100) + faza : w.rozm * ("DZIURA".equals(w.licz) ? 1 : rozm), BLYSK.x, BLYSK.y, BLYSK.z, bl);
        if (nr != dla && z >= 0) { float az = w.az * Mth.DEG_TO_RAD, el = w.el * Mth.DEG_TO_RAD; if (nr != DOBA) p.m20(Mth.sin(az) * Mth.cos(el)).m21(Mth.sin(el)).m22(Mth.cos(az) * Mth.cos(el)); }
        if ("oko".equals(w.id)) wzrok(p, kat, n);
        GpuBufferSlice u = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(widok).rotateY(kat), new Vector4f(j * odc(od, 16), j * odc(od, 8), j * odc(od, 0), krycie), new Vector3f((float) (n / 1e9 % 7200), mg, wys), p);
        var tarcze = tm.getTexture(TARCZE).getTextureView(); var droga = tm.getTexture(w.obraz).getTextureView();
        RenderTarget e = mc.getMainRenderTarget();
        RenderSystem.AutoStorageIndexBuffer q = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indeksy = q.getBuffer(36);
        var gladko = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try (RenderPass o = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Licho: żywe niebo", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            o.setPipeline(w.sklad);
            RenderSystem.bindDefaultUniforms(o);
            o.setUniform("DynamicTransforms", u);
            o.bindTexture("Sampler0", w.licz == null ? tarcze : V[s0], gladko); o.bindTexture("Sampler1", w.licz == null ? tarcze : V[s1], gladko);
            o.bindTexture("Sampler2", droga, gladko); o.bindTexture("Sampler3", tarcze, gladko);
            o.setVertexBuffer(0, kostka);
            o.setIndexBuffer(indeksy, q.type());
            o.drawIndexed(0, 0, 36, 1);
        }
    }
    private static final Vector3f PATRZY = new Vector3f();
    private static float okoX, okoY;
    private static long mrug, okoOd;
    /** Źrenica oka Licha idzie za tym, gdzie patrzysz, a powieka czasem mruga. */
    private static void wzrok(Matrix4f p, float kat, long n) {
        Minecraft.getInstance().gameRenderer.getMainCamera().rotation().transform(0, 0, -1, PATRZY);
        PATRZY.rotateY(-kat);
        float m = 1 - (float) Math.exp(-Math.clamp((n - okoOd) / 1e9, 0, .1) * 3.5);
        okoOd = n;
        okoX += (Mth.clamp(-PATRZY.x, -1, 1) * .34f - okoX) * m; okoY += (Mth.clamp(PATRZY.y - .54f, -1, .6f) * .20f - okoY) * m;
        if (n > mrug + 450_000_000L) mrug = n + 4_000_000_000L + ThreadLocalRandom.current().nextLong(8_000_000_000L);
        p.m30(okoX).m31(okoY).m32(Mth.sin(Mth.clamp((n - mrug) / 4.2e8f, 0, 1) * Mth.PI));
    }
    /** Odcień użytkownika tylko barwi, a jasność nieba zostaje. */
    static float odc(int k, int s) { int m = Math.max(1, Math.max(k >> 16 & 255, Math.max(k >> 8 & 255, k & 255))); return .30f + .70f * (k >> s & 255) / m; }
}
