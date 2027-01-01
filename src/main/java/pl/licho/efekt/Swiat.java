package pl.licho.efekt;

import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import pl.licho.Obrazki;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Moduly;

/** Efekty w świecie: jedna paczka prostokątów i jedna paczka linii na klatkę, z twardymi limitami. */
public final class Swiat {
    private static final Minecraft MC = Minecraft.getInstance();
    static final Pedzel P = new Pedzel();
    private static final Random LOS = new Random();
    private Swiat() { }

    // ---- stan
    private static final int CZ_N = 1500;
    private static double[] cx = new double[CZ_N], cy = new double[CZ_N], cz = new double[CZ_N];
    private static float[] cvx = new float[CZ_N], cvy = new float[CZ_N], cvz = new float[CZ_N], czyc = new float[CZ_N], cmax = new float[CZ_N], croz = new float[CZ_N], cziem = new float[CZ_N], cgraw = new float[CZ_N];
    private static int[] ckol = new int[CZ_N], cksz = new int[CZ_N];
    private static int cIle;

    private static final int OKO_N = 8;
    private static double[] ox = new double[OKO_N], oy = new double[OKO_N], oz = new double[OKO_N];
    private static long[] ot = new long[OKO_N];
    private static int oNr;

    private static final int SL_N = 40;
    private static double[] lx = new double[SL_N], ly = new double[SL_N], lz = new double[SL_N];
    private static long[] lOd = new long[SL_N], lDo = new long[SL_N], lMrug = new long[SL_N];
    private static int[] lPatrzy = new int[SL_N];
    private static float[] lRoz = new float[SL_N];

    private static double[] ob = new double[6];
    private static boolean obMa;
    private static long poprzednia;
    private static Level swiat;

    private static final int[] GWIAZDA = Obrazki.biegi("...X...", "...X...", ".XXXXX.", "XXXXXXX", "..XXX..", ".XX.XX.", ".X...X."), SERCE = Obrazki.biegi(".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X...", ".......");

    public static void rejestruj() {
        WorldRenderEvents.END_MAIN.register(Swiat::rysuj);
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(Swiat::obrys);
    }

    public static void wyczysc() {
        cIle = 0; obMa = false;
        Smuga.wyczysc(); Krag.wyczysc(); Iskry.wyczysc(); Energia.wyczysc();
        java.util.Arrays.fill(ot, 0); java.util.Arrays.fill(lDo, 0);
    }

    // ------------------------------------------------------------------ zdarzenia
    private static float ziemiaPod(Entity e, Vec3 v) {
        BlockHitResult h = e.level().clip(new ClipContext(v, v.add(0, -14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        return h.getType() == HitResult.Type.MISS ? (float) v.y - 14 : (float) h.getLocation().y;
    }

    private static void czastka(double x, double y, double z, float vx, float vy, float vz, float zycie, float rozm, float ziem, float graw, int kol, int ksz) {
        int i = cIle < CZ_N ? cIle++ : LOS.nextInt(CZ_N);
        cx[i] = x; cy[i] = y; cz[i] = z; cvx[i] = vx; cvy[i] = vy; cvz[i] = vz; czyc[i] = cmax[i] = zycie; croz[i] = rozm; cziem[i] = ziem; cgraw[i] = graw; ckol[i] = kol; cksz[i] = ksz;
    }

    public static void trafienie(Entity e, Vec3 v, boolean kryt) {
        if (!Energia.trafienie(v, kryt)) Krag.trafienie(v, kryt);
        if (Moduly.CZASTKI.wl) rozsyp(v, kryt, ziemiaPod(e, v));
    }
    static void rozsyp(Vec3 v, boolean kryt, float ziem) {
        int n = Moduly.CZASTKI_ILE.i() * (kryt && Moduly.CZASTKI_KRYT.v ? 2 : 1);
        float sila = Moduly.CZASTKI_SILA.f(), rozm = Moduly.CZASTKI_ROZM.f();
        if (Moduly.CZASTKI_KSZT.v == 0) {
            int k = Moduly.CZASTKI_KOL.kolor(), d = Blask.brzeg(k);
            for (int i = 0; i < n; i++) {
                float a = LOS.nextFloat() * Mth.TWO_PI, s = (1 + LOS.nextFloat() * 3.4f) * sila;
                Iskry.dodaj(i % 4 == 0 ? 41 : 40, v.x, v.y, v.z, Mth.cos(a) * s, .6f + LOS.nextFloat() * 3.6f * sila, Mth.sin(a) * s, Moduly.CZASTKI_CZAS.f() * (.4f + LOS.nextFloat() * .7f), (i % 4 == 0 ? .10f : .038f) * (.6f + LOS.nextFloat() * .9f) * rozm, Moduly.CZASTKI_GRAW.v ? 9 : 1, k, d);
            }
            return;
        }
        for (int i = 0; i < n; i++) {
            float a = LOS.nextFloat() * Mth.TWO_PI, s = (.7f + LOS.nextFloat() * 2.4f) * sila;
            int k = Moduly.CZASTKI_KOL.kolor(i / (float) n);
            if (i % 5 == 0) k = Styl.miks(k, 0xFFFFFFFF, .7f); else if (i % 5 == 1) k = Pedzel.ciemniej(k, .6f);
            czastka(v.x, v.y, v.z, Mth.cos(a) * s, 1.2f + LOS.nextFloat() * 3.4f * sila, Mth.sin(a) * s, Moduly.CZASTKI_CZAS.f() * (.6f + LOS.nextFloat() * .6f), (.022f + LOS.nextFloat() * .03f) * rozm, ziem, Moduly.CZASTKI_GRAW.v ? 13 : 1.5f, k, Moduly.CZASTKI_KSZT.v - 1);
        }
    }

    public static void zabojstwo(LivingEntity e) { zabojstwo(e.getBoundingBox()); }
    static void zabojstwo(AABB b) {
        int i = oNr++ % OKO_N;
        ox[i] = (b.minX + b.maxX) / 2; oz[i] = (b.minZ + b.maxZ) / 2; oy[i] = b.minY + Moduly.OKO_WYS.v;
        ot[i] = pl.licho.Zegar.ms();
        if (!Moduly.OKO_ROZSYP.v) return;
        int n = (int) Mth.clamp(b.getXsize() * b.getYsize() * b.getZsize() * 150, 40, 220);
        for (int j = 0; j < n; j++) {
            double x = Mth.lerp(LOS.nextDouble(), b.minX, b.maxX), y = Mth.lerp(LOS.nextDouble(), b.minY, b.maxY), z = Mth.lerp(LOS.nextDouble(), b.minZ, b.maxZ);
            float w = (float) ((y - b.minY) / Math.max(.1, b.getYsize()));
            czastka(x, y, z, (LOS.nextFloat() - .5f) * .5f, .25f + LOS.nextFloat() * .9f, (LOS.nextFloat() - .5f) * .5f, .7f + w * .6f + LOS.nextFloat() * .7f, .035f + LOS.nextFloat() * .045f, -4096, -1.4f, j % 4 == 0 ? Moduly.OKO_KOL.kolor() : j % 4 == 1 ? Styl.CZERN3 : Styl.CZERN, 0);
        }
    }

    // ------------------------------------------------------------------ co tick
    public static void tick() {
        LocalPlayer p = MC.player;
        Skora.tick();
        if (MC.level != swiat) { swiat = MC.level; wyczysc(); Finisher.wyczysc(); ZGry.wyczysc(); Walka.wyczysc(); }
        if (p == null || MC.level == null) return;
        Krag.tick(p);
        Energia.tick(p);
        pl.licho.Dzwieki.serce(p);
        if (Moduly.SLEPIA.wl) slepiaTick(p);
    }

    private static void slepiaTick(LocalPlayer p) {
        long t = pl.licho.Zegar.ms();
        Level w = p.level();
        int n = Moduly.SLEPIA_ILE.i(), wolne = -1, zywe = 0;
        double maks = Moduly.SLEPIA_ODL.v;
        Vec3 oko = p.getEyePosition(), wzrok = p.getViewVector(1);
        for (int i = 0; i < SL_N; i++) {
            if (lDo[i] < t) { wolne = i; continue; }
            zywe++;
            double dx = lx[i] - oko.x, dy = ly[i] - oko.y, dz = lz[i] - oko.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if ((dx * wzrok.x + dy * wzrok.y + dz * wzrok.z) / d > .994) lPatrzy[i]++;
            if (d < 7 || d > maks + 10 || lPatrzy[i] > 30) lDo[i] = Math.min(lDo[i], t + 250);
            if (t > lMrug[i] + 150) lMrug[i] = LOS.nextInt(60) == 0 ? t : lMrug[i];
        }
        if (wolne < 0 || zywe >= n) return;
        long pora = w.getDayTime() % 24000;
        if (Moduly.SLEPIA_NOC.v && (w.dimension() != Level.OVERWORLD || pora < 13200 || pora > 22800)) return;
        for (int proba = 0; proba < 3; proba++) {
            double a = LOS.nextDouble() * Math.PI * 2, d = 11 + LOS.nextDouble() * (maks - 11);
            int x = Mth.floor(p.getX() + Math.cos(a) * d), zz = Mth.floor(p.getZ() + Math.sin(a) * d);
            BlockPos b = new BlockPos(x, 0, zz);
            if (!w.hasChunkAt(b)) continue;
            int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zz);
            if (Math.abs(y - p.getY()) > 14) continue;
            b = new BlockPos(x, y, zz);
            if (w.getBrightness(LightLayer.BLOCK, b) > 4 || !w.getFluidState(b.below()).isEmpty()) continue;
            boolean las = !w.canSeeSky(b.above());
            if (!las && LOS.nextInt(4) != 0) continue;
            int i = wolne;
            lx[i] = x + .5; lz[i] = zz + .5; ly[i] = y + .7 + LOS.nextDouble() * (las ? 1.6 : .7);
            if (!w.getBlockState(BlockPos.containing(lx[i], ly[i], lz[i])).getCollisionShape(w, b).isEmpty()) continue;
            lOd[i] = t; lDo[i] = t + 8000 + LOS.nextInt(20000); lMrug[i] = 0; lPatrzy[i] = 0; lRoz[i] = .7f + LOS.nextFloat() * .7f;
            return;
        }
    }

    // ------------------------------------------------------------------ co klatkę
    private static boolean przygotuj(WorldRenderContext c) {
        if (c.consumers() == null || c.matrices() == null) return false;
        Camera k = MC.gameRenderer.getMainCamera();
        Vec3 v = k.position();
        P.kamera(new org.joml.Quaternionf(k.rotation()), v.x, v.y, v.z);
        P.p = c.matrices().last();
        return true;
    }

    private static void rysuj(WorldRenderContext c) {
        LocalPlayer p = MC.player;
        long n = pl.licho.Zegar.nano(), t = pl.licho.Zegar.ms();
        float dt = Math.clamp((n - poprzednia) / 1e9f, 0, .1f);
        poprzednia = n;
        if (p == null || MC.level == null) return;
        // Nie otwieraj bufora geometrii i nie kopiuj kamery w pustej klatce.
        boolean oko = false;
        if (Moduly.OKO.wl) for (long start : ot) if (start != 0) { oko = true; break; }
        boolean cel = Moduly.ZNACZNIK.wl && Moduly.ZNACZNIK_STYL.v > 0 && Walka.cel != null;
        if (cIle == 0 && !Moduly.HITBOXY.wl && !cel && !oko) return;
        if (!przygotuj(c)) return;
        float pt = MC.gameRenderer.getMainCamera().getPartialTickTime();
        boolean pierwsza = MC.options.getCameraType().isFirstPerson();

        boolean hit = Moduly.HITBOXY.wl;
        P.q = c.consumers().getBuffer(Pedzel.WYPELNIENIE);
        if (hit && Moduly.HIT_WYP.v > 0) hitboxy(pt, pierwsza, false);
        if (cel) znacznik(Walka.cel, pt, t);
        if (cIle > 0) czastki(dt);
        if (oko) oczy(t);
        if (hit) { P.l = c.consumers().getBuffer(RenderTypes.linesTranslucent()); hitboxy(pt, pierwsza, true); }
        P.q = P.l = null;
    }

    static void czastki(float dt) {
        for (int i = 0; i < cIle; i++) {
            czyc[i] -= dt;
            if (czyc[i] <= 0) {
                int o = --cIle;
                cx[i] = cx[o]; cy[i] = cy[o]; cz[i] = cz[o]; cvx[i] = cvx[o]; cvy[i] = cvy[o]; cvz[i] = cvz[o]; czyc[i] = czyc[o]; cmax[i] = cmax[o]; croz[i] = croz[o]; cziem[i] = cziem[o]; cgraw[i] = cgraw[o]; ckol[i] = ckol[o]; cksz[i] = cksz[o];
                i--; continue;
            }
            cvy[i] -= cgraw[i] * dt;
            cx[i] += cvx[i] * dt; cy[i] += cvy[i] * dt; cz[i] += cvz[i] * dt;
            if (cy[i] < cziem[i] + croz[i]) { cy[i] = cziem[i] + croz[i]; if (cvy[i] < -1) cvy[i] *= -.35f; else cvy[i] = 0; cvx[i] *= .55f; cvz[i] *= .55f; }
            float u = czyc[i] / cmax[i], s = croz[i] * (u < .35f ? (float) Math.ceil(u / .35f * 3) / 3 : 1);
            float x = P.x(cx[i]), y = P.y(cy[i]), z = P.z(cz[i]);
            switch (cksz[i]) {
                case 0 -> P.kostka(x, y, z, s, ckol[i]);
                case 1 -> { P.obraz(Obrazki.POWIEKA[u < .2f ? 1 : 2], 14, 7, x, y, z, s * .3f, ckol[i]); if (u >= .2f) P.przodem(x, y, z, -s * .3f, s * .3f, -s * .45f, s * .45f, Styl.CZERN); }
                default -> P.obraz(cksz[i] == 2 ? GWIAZDA : SERCE, 7, 7, x, y, z, s * .5f, ckol[i]);
            }
        }
    }

    /** Oko z czarną obwódką; faza 0 zamknięte, 1 przymknięte, 2 otwarte. */
    private static void oko(float x, float y, float z, float px, int faza, int kol, float alfa, float zx, float zy) {
        int[] o = Obrazki.POWIEKA[2], b = Obrazki.POWIEKA[faza];
        int cz = Styl.alfa(Styl.CZERN, alfa);
        for (int i = 0; i < o.length; i += 3) {
            float a = (o[i] - 7) * px, c = (3.5f - o[i + 1] - 1) * px;
            P.przodem(x, y, z, a - px, a + (o[i + 2] + 1) * px, c - (o[i + 1] == 6 ? px : 0), c + px + (o[i + 1] == 0 ? px : 0), cz);
        }
        P.obraz(b, 14, 7, x, y, z, px, Styl.alfa(kol, alfa));
        if (faza == 2) P.przodem(x, y, z, (zx - 1) * px, (zx + 1) * px, (zy - 1.5f) * px, (zy + 1.5f) * px, cz);
    }

    static void oczy(long t) {
        float czas = Moduly.OKO_CZAS.f() * 1000;
        for (int i = 0; i < OKO_N; i++) {
            if (ot[i] == 0) continue;
            float u = t - ot[i];
            if (u > czas) { ot[i] = 0; continue; }
            int f = u < 90 || czas - u < 90 ? 0 : u < 180 || czas - u < 180 ? 1 : 2;
            if (f == 2 && u > czas * .55f && u < czas * .55f + 130) f = 0;
            float w = u < 700 ? 0 : u < 1100 ? -2 : u < 1500 ? 2 : 0;
            oko(P.x(ox[i]), P.y(oy[i]), P.z(oz[i]), Moduly.OKO_ROZM.f() / 14, f, Moduly.OKO_KOL.kolor(), 1, w, 0);
        }
    }

    private static void znacznik(Entity e, float pt, long t) { if (!e.isInvisible()) znacznik(e.getPosition(pt), e.getBbHeight(), e.getBbWidth(), t); }
    static void znacznik(Vec3 v, float h, float szer, long t) {
        float zost = Moduly.ZNACZNIK_CZAS.f() * 1000 - (t - Walka.czasTrafienia), a = Mth.clamp((float) Math.ceil(zost / 400 * 5) / 5, 0, 1);
        if (a <= 0) return;
        float x = P.x(v.x), y = P.y(v.y), z = P.z(v.z), r = szer / 2 + .3f, s = t % 1000000 / 1000f * Moduly.ZNACZNIK_SZYB.f();
        switch (Moduly.ZNACZNIK_STYL.v - 1) {
            case 0 -> {
                float f = Mth.sin(s * 2.4f), kier = Mth.cos(s * 2.4f) > 0 ? -1 : 1;
                for (int i = 0; i < 6; i++) P.pierscien(x, y + h * (.5f + .48f * f) + kier * i * .055f, z, r, r + 1 / 16f, 1 / 16f, Styl.alfa(Moduly.ZNACZNIK_KOL.kolor(i * .05f), a * (1 - i / 6f) * (i == 0 ? 1 : .55f)));
            }
            case 1 -> {
                for (int i = 0; i < 3; i++) {
                    float k = s * 1.8f + i * Mth.TWO_PI / 3;
                    int f = (t / 130 + i * 9) % 23 == 0 ? 0 : 2;
                    oko(x + Mth.cos(k) * (r + .15f), y + h * .62f + Mth.sin(s * 3 + i) * .12f, z + Mth.sin(k) * (r + .15f), .024f, f, Moduly.ZNACZNIK_KOL.kolor(i / 3f), a, 0, 0);
                }
            }
            default -> {
                for (int i = 0; i < 3; i++) for (int j = 0; j < 10; j++) {
                    float k = s * 3.2f + i * Mth.TWO_PI / 3 - j * .13f, yy = y + h * (.5f + .4f * Mth.sin(s * 2 + i * 2.1f - j * .09f));
                    P.kostka(x + Mth.cos(k) * r, yy, z + Mth.sin(k) * r, .045f * (1 - j / 11f), Styl.alfa(Moduly.ZNACZNIK_KOL.kolor(j * .03f), a * (1 - j / 10f)));
                }
            }
        }
    }

    /** Oczy między drzewami w podglądzie: stoją w stałych miejscach i co jakiś czas mrugają. */
    static void oczyWOknie(double[][] gdzie, long t, long start) {
        int n = Math.min(Moduly.SLEPIA_ILE.i(), gdzie.length);
        for (int i = 0; i < SL_N; i++) {
            if (i >= n) { lDo[i] = 0; continue; }
            lx[i] = gdzie[i][0]; ly[i] = gdzie[i][1]; lz[i] = gdzie[i][2]; lRoz[i] = .7f + i * 37 % 10 * .07f;
            lOd[i] = start + i * 90L; lDo[i] = t < lOd[i] ? 0 : t + 9000;
            long m = (t + i * 1713L) % 3700; lMrug[i] = m < 130 ? t - m : 0;
        }
    }
    static boolean patrza() { long t = pl.licho.Zegar.ms(); if (Moduly.SLEPIA.wl) for (long l : lDo) if (l >= t) return true; return false; }
    /** Rogaty łeb z dymu z jednym okiem. Rysuje się razem ze światłami, więc świat go zasłania. */
    static void slepia(long t) {
        float roz = Moduly.SLEPIA_ROZM.f() * 1.35f;
        int kol = 0xFF000000 | Moduly.SLEPIA_KOL.kolor(), dr = Blask.brzeg(kol);
        for (int i = 0; i < SL_N; i++) {
            if (lDo[i] < t) continue;
            float od = (t - lOd[i]) / 700f, doo = (lDo[i] - t) / 500f, jest = Mth.clamp(Math.min(od, doo), 0, 1), pow = Mth.clamp(Math.min(od * 2 - 1.2f, doo * 2 - .8f), 0, 1), m = (t - lMrug[i]) / 75f;
            if (m >= 0 && m < 2) pow *= Math.abs(m - 1);
            float r = roz * lRoz[i];
            Blask.farba(63, i * 37, kol, dr);
            Blask.obrazek((float) (lx[i] - Blask.kx), (float) (ly[i] - Blask.ky) + r * .35f, (float) (lz[i] - Blask.kz), r, 0, jest * jest * (3 - 2 * jest), Math.max(.04f, pow * pow * (3 - 2 * pow)));
        }
    }

    // ------------------------------------------------------------------ hitboxy
    private static boolean pokazac(Entity e, boolean pierwsza) {
        if (e.isInvisible()) return false;
        if (e == MC.getCameraEntity()) return !pierwsza && Moduly.HIT_JA.v;
        if (pl.licho.Gra.gracz(e)) return Moduly.HIT_GRACZE.v;
        if (e instanceof ItemEntity || e instanceof ExperienceOrb) return Moduly.HIT_PRZEDM.v;
        if (e instanceof Projectile) return Moduly.HIT_POCISKI.v;
        if (e instanceof LivingEntity && !(e instanceof ArmorStand)) return Moduly.HIT_MOBY.v;
        return Moduly.HIT_INNE.v;
    }

    private static void hitboxy(float pt, boolean pierwsza, boolean linie) {
        double odl = Moduly.HIT_ODL.v * Moduly.HIT_ODL.v;
        float gr = Moduly.HIT_GRUB.f();
        // to, co za plecami, nie trafia do rysowania
        org.joml.Vector3fc przod = MC.gameRenderer.getMainCamera().forwardVector();
        int zwykly = Moduly.HIT_KOL.kolor(), cel = Moduly.HIT_CEL.kolor(), styl = Moduly.HIT_STYL.v;
        for (Entity e : MC.level.entitiesForRendering()) {
            double ex = e.getX() - P.kx, ey = e.getY() - P.ky, ez = e.getZ() - P.kz;
            if (ex * ex + ey * ey + ez * ez > odl || ex * przod.x() + ey * przod.y() + ez * przod.z() < -4 || !pokazac(e, pierwsza)) continue;
            int k = Moduly.HIT_CEL_WL.v && e == MC.crosshairPickEntity ? cel : zwykly;
            if (e instanceof EnderDragon s) { for (EnderDragonPart c : s.getSubEntities()) box(c, pt, k, gr, styl, linie); continue; }
            box(e, pt, k, gr, styl, linie);
            if (!linie) continue;
            Vec3 v = e.getPosition(pt);
            float x = P.x(v.x), y = P.y(v.y), z = P.z(v.z), r = e.getBbWidth() / 2, oko = y + e.getEyeHeight();
            if (Moduly.HIT_OCZY.v && e instanceof LivingEntity) P.podstawa(x - r, oko, z - r, x + r, z + r, 0xFFFF5A3C, gr);
            if (Moduly.HIT_WZROK.v && e instanceof LivingEntity) { Vec3 w = e.getViewVector(pt); P.linia(x, oko, z, x + (float) w.x * 2, oko + (float) w.y * 2, z + (float) w.z * 2, 0xFF6FD0E8, gr); }
        }
    }

    private static void box(Entity e, float pt, int k, float gr, int styl, boolean linie) {
        AABB b = e.getBoundingBox();
        Vec3 v = e.getPosition(pt);
        double dx = v.x - e.getX() - P.kx, dy = v.y - e.getY() - P.ky, dz = v.z - e.getZ() - P.kz;
        box((float) (b.minX + dx), (float) (b.minY + dy), (float) (b.minZ + dz), (float) (b.maxX + dx), (float) (b.maxY + dy), (float) (b.maxZ + dz), k, gr, styl, linie);
    }
    static void box(float x0, float y0, float z0, float x1, float y1, float z1, int k, float gr, int styl, boolean linie) {
        if (!linie) {
            int w = Styl.alfa(k, Moduly.HIT_WYP.f() / 100);
            if (styl == 2) P.ziemia(x0, z0, x1, z1, y0 + .02f, w); else P.cale(x0, y0, z0, x1, y1, z1, w);
        } else if (styl == 0) P.ramka(x0, y0, z0, x1, y1, z1, k, gr);
        else if (styl == 1) P.rogi(x0, y0, z0, x1, y1, z1, k, gr);
        else P.podstawa(x0, y0 + .02f, z0, x1, z1, k, gr);
    }

    // ------------------------------------------------------------------ obrys bloku
    private static long obCzas;
    private static boolean obrys(WorldRenderContext c, BlockOutlineRenderState o) {
        if (!Moduly.OBRYS.wl || o == null) return true;
        if (!przygotuj(c)) return true;
        VoxelShape s = o.shape();
        if (s.isEmpty()) return true;
        obrys(c.consumers(), s, o.pos());
        return false;
    }
    static void obrys(net.minecraft.client.renderer.MultiBufferSource c, VoxelShape s, BlockPos p) {
        AABB b = s.bounds();
        double[] cel = {p.getX() + b.minX, p.getY() + b.minY, p.getZ() + b.minZ, p.getX() + b.maxX, p.getY() + b.maxY, p.getZ() + b.maxZ};
        long n = pl.licho.Zegar.nano();
        float dt = (n - obCzas) / 1e9f;
        obCzas = n;
        boolean ruch = false;
        if (!obMa || dt > .15f || !Moduly.OBRYS_PLYN.v || Math.abs(cel[0] - ob[0]) + Math.abs(cel[1] - ob[1]) + Math.abs(cel[2] - ob[2]) > 6) System.arraycopy(cel, 0, ob, 0, 6);
        else {
            double k = 1 - Math.exp(-dt * 26);
            for (int i = 0; i < 6; i++) { ob[i] += (cel[i] - ob[i]) * k; if (Math.abs(cel[i] - ob[i]) > .004) ruch = true; else ob[i] = cel[i]; }
        }
        obMa = true;
        int kol = Moduly.OBRYS_KOL.kolor();
        float gr = Moduly.OBRYS_GRUB.f(), m = .003f;
        if (Moduly.OBRYS_WYP.v > 0) {
            P.q = c.getBuffer(Pedzel.WYPELNIENIE);
            int w = Styl.alfa(kol, Moduly.OBRYS_WYP.f() / 100);
            if (ruch) P.cale(P.x(ob[0]) - m, P.y(ob[1]) - m, P.z(ob[2]) - m, P.x(ob[3]) + m, P.y(ob[4]) + m, P.z(ob[5]) + m, w);
            else s.forAllBoxes((x0, y0, z0, x1, y1, z1) -> P.cale(P.x(p.getX() + x0) - m, P.y(p.getY() + y0) - m, P.z(p.getZ() + z0) - m, P.x(p.getX() + x1) + m, P.y(p.getY() + y1) + m, P.z(p.getZ() + z1) + m, w));
        }
        P.l = c.getBuffer(RenderTypes.linesTranslucent());
        if (ruch) P.ramka(P.x(ob[0]), P.y(ob[1]), P.z(ob[2]), P.x(ob[3]), P.y(ob[4]), P.z(ob[5]), kol, gr);
        else s.forAllEdges((x0, y0, z0, x1, y1, z1) -> P.linia(P.x(p.getX() + x0), P.y(p.getY() + y0), P.z(p.getZ() + z0), P.x(p.getX() + x1), P.y(p.getY() + y1), P.z(p.getZ() + z1), kol, gr));
        P.q = P.l = null;
    }
}
