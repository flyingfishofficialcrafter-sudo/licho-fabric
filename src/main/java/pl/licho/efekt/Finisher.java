package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import pl.licho.Dzwieki;
import pl.licho.Potoki;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.ust.Moduly;

/** Pokaz po zabójstwie. Sam obraz i dźwięk u gracza, który wygrał: nic nie wysyła i niczego nie zmienia w walce. */
public final class Finisher {
    private static final Minecraft MC = Minecraft.getInstance();
    public static final int POLKNIECIE = 0, ROZDANIE = 1, CIECIE = 2, LESZY = 3, GROM = 4, DZIURA = 5, LOD = 6, LAPY = 7, SWIATLO = 8, ROZE = 9, DUSZA = 10, LOSOWO = 11;
    private static final float[] DLUGO = {2.5f, 2.7f, 2.0f, 2.6f, 2.1f, 2.2f, 2.3f, 2.2f, 1.7f, 2.4f, 2.8f};
    private static final int N = 4;
    static final class Pokaz {
        int rodz = -1, ziarno, swiatlo, kol, kol2, id = -1;
        long od;
        double x, y, z;
        float h = 1.8f, r = .3f, roz, tempo, glos, kat, pop;
        boolean ma, classic;
        final Cialo.Kopia cialo = new Cialo.Kopia();
        LivingEntityRenderState stan;
    }
    private static final String[] SOUNDS={"klap","tasowanie","ciach","trzask","grom","wir","mroz","lap","pyl","platki","chor"};
    private static Pokaz[] P = {new Pokaz(), new Pokaz(), new Pokaz(), new Pokaz()};
    private static int nr, ostatni = -1;
    private Finisher() { }

    static void wyczysc() { for (Pokaz p : P) { p.rodz = -1; p.stan = null; p.id = -1; } }
    static boolean jest() { for (Pokaz p : P) if (p.rodz >= 0) return true; return false; }

    // ------------------------------------------------------------------ początek
    public static boolean pasuje(LivingEntity e) { return Moduly.FINISHER.wl && (!Moduly.FIN_GRACZE.v || pl.licho.Gra.gracz(e)) && !Potoki.SWIATLO.zle; }
    public static void start(LivingEntity e) {
        int s = pl.licho.ust.Studio.finish(Moduly.FIN_STYL.v);
        if (s == LOSOWO) {
            // Losuj tylko raz, z pominięciem ostatnio wyświetlonej animacji.
            int ile = Moduly.FIN_STYL.nazwy.length - 1;
            int wynik = (int) (Iskry.los() * (ostatni < 0 ? ile : ile - 1));
            if (ostatni >= 0 && wynik >= ostatni) wynik++;
            ostatni = wynik;
            s = wynik < LOSOWO ? wynik : wynik + 1;
        }
        if (s > LOSOWO && s < 27 && Moduly.FIN_KLASYCZNE.v) { ZGry.pokaz(s - ZGry.OD, e); return; }
        var w = e.getDimensions(net.minecraft.world.entity.Pose.STANDING); // umierający gracz ma już wymiary leżącego
        Pokaz p = nowy(e.getX(), e.getY(), e.getZ(), w.width() / 2, w.height(), s);
        p.id = e.getId();
        p.swiatlo = MC.getEntityRenderDispatcher().getPackedLightCoords(e, 1);
        var g = MC.player;
        if (g != null) p.kat = (float) Math.atan2(g.getZ() - e.getZ(), g.getX() - e.getX());
    }
    private static Pokaz nowy(double x, double y, double z, float r, float h, int s) {
        Pokaz p = P[nr++ & N - 1];

        p.classic=s < LOSOWO && Moduly.FIN_KLASYCZNE.v; p.rodz = s; p.ziarno = (int) (Iskry.los() * 1000); p.od = Zegar.ms(); p.x = x; p.y = y; p.z = z; p.r = Math.max(.2f, r); p.h = Math.max(.4f, h);
        if (s > LOSOWO) {
            p.kol=0xff000000|Finale.primary(s);
            p.kol2=0xff000000|Finale.secondary(s);
            p.roz=Moduly.FIN_MC_ROZM.f()/100*Mth.clamp(p.h/1.8f,.55f,1.9f);
            p.tempo=1; p.glos=Moduly.FIN_MC_GLOS.f()/100;
        } else {
        p.kol = 0xFF000000 | Moduly.FIN_KOL[s].kolor(); p.kol2 = 0xFF000000 | Moduly.FIN_KOL2[s].kolor();
        p.roz = Moduly.FIN_ROZM[s].f() / 100 * Mth.clamp(p.h / 1.8f, .55f, 1.8f); p.tempo = 100 / Moduly.FIN_CZAS[s].f(); p.glos = Moduly.FIN_GLOS[s].f() / 100;
        }
        p.kat = 0; p.pop = -1; p.ma = false; p.stan = null; p.id = -1; p.swiatlo = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        return p;
    }
    /** Podgląd w menu: ciało pokonanego to model ustawiony przez podgląd. */
    static float wOknie(double x, double y, double z, float kat) { if (Moduly.FIN_STYL.v > LOSOWO && Moduly.FIN_STYL.v < 27 && Moduly.FIN_KLASYCZNE.v) return ZGry.wOknie(Moduly.FIN_STYL.v - ZGry.OD, x, y, z, kat); Pokaz p = nowy(x, y, z, .3f, 1.8f, Moduly.FIN_STYL.v == LOSOWO ? 0 : Moduly.FIN_STYL.v); p.kat = kat; return duration(p) / p.tempo; }
    static Cialo.Kopia doZdjecia() { for (Pokaz p : P) if (p.rodz >= 0 && !p.ma && p.id < 0) { p.ma = true; return p.cialo; } return null; }

    // ------------------------------------------------------------------ prawdziwe ciało znika, zostaje jego kopia
    /** Zaraz po tym, jak gra opisała istotę do narysowania. */
    public static void opis(LivingEntity e, LivingEntityRenderState s) {
        ZGry.opis(e, s);
        for (Pokaz p : P) if (p.rodz >= 0 && p.id == e.getId() && e.isDeadOrDying()) { p.stan = s; return; }
    }
    /** True, gdy tej istoty nie trzeba już rysować. */
    public static boolean zamiast(EntityRenderState s, CameraRenderState k, PoseStack ps) {
        if (ZGry.schowany(s)) return true;
        for (Pokaz p : P) {
            if (p.rodz < 0 || p.stan != s) continue;
            if (!p.ma) {
                p.stan.deathTime = 0; p.stan.hasRedOverlay = false;
                p.ma = Cialo.zlap(p.cialo, s, k, s.x - k.pos.x, s.y - k.pos.y, s.z - k.pos.z, ps, true);
                p.x = s.x; p.y = s.y; p.z = s.z; p.swiatlo = s.lightCoords;
            }
            return p.ma;
        }
        return false;
    }
    /** Obłoczek dymu na koniec umierania psułby pokaz. */
    public static boolean bezDymu(LivingEntity e) { for (Pokaz p : P) if (p.rodz >= 0 && p.id == e.getId()) return true; return ZGry.bezDymu(e); }

    // ------------------------------------------------------------------ klatka
    // Do czterech jednoczesnych pokazów na klatkę. Nie nadpisuj geometrii pierwszego.
    private static final Cialo.Kopia[] BR = new Cialo.Kopia[N * 3];
    static { java.util.Arrays.setAll(BR, i -> new Cialo.Kopia()); }
    private static int nb;
    private static final int MAX = 24;
    private static final Cialo.Kopia[] KTO = new Cialo.Kopia[MAX];
    private static final GpuBufferSlice[] DANE = new GpuBufferSlice[MAX];
    private static int ile;
    private static Matrix4f wid;
    private static float x, y, z, t, dt, R;
    private static Pokaz p;

    private static float duration(Pokaz q) { return q.classic ? DLUGO[q.rodz] : 2.15f; }
    /** Kiedy cios dochodzi celu. Dźwięk, ciało i fala uderzeniowa muszą ruszyć razem. */
    private static float contact(int style) { return switch(style){case 27->.74f;case 28->.55f;case 29->.66f;case 30->.55f;case 31->.44f;default->.80f;}; }
    private static void cinematicBody(int style,float age) {
        if(!p.ma)return;
        float h=p.h;
        switch(style){
            case 0 -> {
                float sink=od(.36f,1.17f);
                if(sink<1)cialo(Cialo.ZAPAD,sink,1,0,0,y+.016f,0,0,0,-h*1.2f*sink,0);
            }
            case 2,7,30 -> {
                float cut=style==30?od(contact(30),1.50f):od(.22f,1.29f),dx=-.45f*Mth.sin(p.kat),dz=.45f*Mth.cos(p.kat);
                if(cut<1){
                    cialo(Cialo.CIECIE,cut,1,0,dx,.82f,dz,h*.43f,-dx*cut,.19f*cut,-dz*cut);
                    cialo(Cialo.CIECIE,cut,1,0,-dx,-.82f,-dz,-h*.43f,dx*cut,-.19f*cut,dz*cut);
                }
            }
            case 4,15,24 -> {
                float impact = style==4?.29f:style==15?.344f:.258f;
                if(t<impact+1.42f)cialo(Cialo.WYLADOWANIE,li(impact,impact+1.42f),h,0,0,0,0,0,0,0,0);
            }
            case 16 -> {
                if(t<2.1f)cialo(Cialo.SPALENIE,li(.06f,2.1f),h,0,Mth.sin(p.kat),0,-Mth.cos(p.kat),0,0,0,0);
            }
            case 27,29 -> {
                float s=contact(style);if(t<s+.58f)cialo(Cialo.WIR,li(s,s+.58f),1,0,0,h*.53f,0,0,0,0,0);
            }
            case 28,31,32 -> {
                float impact=contact(style);
                float q=li(impact,impact+.96f),push=style==31?0:1.55f*q;
                if(q<1)cialo(Cialo.POPIOL,1.81f*q,style,1.22f,0,1.35f,.2f,2.1f,
                    -Mth.cos(p.kat)*push,style==31?2.45f*q:0,-Mth.sin(p.kat)*push);
            }
            case 5,14,26 -> {
                if(t<1.46f)cialo(Cialo.WIR,li(.16f,1.46f),1,0,0,h*.53f,0,0,0,0,0);
            }
            case 6,22 -> {
                float crack=li(.76f,1.85f);
                if(t<1.85f)cialo(Cialo.SZRON,crack*1.29f,od(.02f,.58f),1.42f,0,1.14f,0,4.7f,0,0,0);
            }
            case 10,17,19,23 -> {
                if(t<1.62f)cialo(Cialo.DUSZA,li(.19f,1.62f),2,0,0,0,0,0,0,1.08f*age,0);
            }
            case 1,8,9,12,18,20,21,25 -> {
                boolean shock=style==18||style==20;
                float step=li(shock?.32f:.05f,shock?1.31f:1.88f);
                if(step<1)cialo(Cialo.POPIOL,1.81f*step,style,shock?2.1f:.77f,style==1?-.93f:.74f,shock?1.22f:1.49f,.12f,shock?3.12f:.31f,0,0,0);
            }
            default -> {if(t<1.45f)cialo(Cialo.WYPAL,li(.16f,1.45f),1,0,0,0,0,0,0,0,0);}
        }
    }
    static void rysuj(Matrix4f widok, long ms, float d) {
        if (!jest()) return;
        wid = widok; ile = 0; dt = d;
        nb = (nb + 1) % BR.length;
        for (Pokaz q : P) {
            if (q.rodz < 0) continue;
            p = q; R = q.roz; t = (ms - q.od) / 1000f * q.tempo;
            if (t >= duration(q) || t < 0) { q.rodz = -1; q.stan = null; q.id = -1; continue; }
            x = (float) (q.x - kx); y = (float) (q.y - ky); z = (float) (q.z - kz);
            if (x * x + y * y + z * z > 80 * 80) continue;
            if (!p.classic) {
                int style=q.rodz;
                float age=t/duration(q);
                if(p.id>=0){
                    if(style<LOSOWO) dzwiek(style==0?.46f:.08f,SOUNDS[style],1,.78f);
                    else if(style>=27){
                        dzwiek(.07f,style==30?"ciach":style>=31?"cien":"wir",style==29?1.32f:.85f,.46f);
                        dzwiek(contact(style),style==30?"ciach":style==29?"pyl":style==27?"trzask":"grom",style==32?.69f:1.13f,.82f);
                    }
                    else if(raz(.09f))ZGry.sound(style-ZGry.OD,q.x,q.y,q.z);
                    if(style==0)dzwiek(0,"cien",.91f,.72f);
                }
                cinematicBody(style,age);
                Finale.draw(style,p.x,p.y,p.z,R,p.kat,age,p.ziarno,p.kol,p.kol2);
                q.pop=t;
                continue;
            }
            Cialo.otworzBryly(BR[nb]);
            switch (q.rodz) { case POLKNIECIE -> polkniecie(); case ROZDANIE -> rozdanie(); case CIECIE -> ciecie(); case LESZY -> leszy(); case GROM -> grom(); case DZIURA -> dziura(); case LOD -> lod(); case LAPY -> lapy(); case SWIATLO -> swiatlo(); case ROZE -> roze(); default -> dusza(); }
            q.pop = t;
            if (Cialo.zamknijBryly(BR[nb])) {
                KTO[ile] = BR[nb]; DANE[ile++] = Cialo.dane20(wid, p.swiatlo, y - .02f, p.kol);
                nb = (nb + 1) % BR.length;
            }
            if (ile > MAX - 6) break;
        }
        if (ile == 0) return;
        RenderTarget e = MC.getMainRenderTarget();
        CommandEncoder c = Cialo.karta();
        Cialo.przygotuj();
        try (RenderPass r = c.createRenderPass(() -> "Licho: finisher", e.getColorTextureView(), OptionalInt.empty(), e.getDepthTextureView(), OptionalDouble.empty())) {
            Cialo.zwiaz(r);
            for (int i = 0; i < ile; i++) Cialo.rysuj(r, KTO[i], DANE[i], false);
        }
    }

    // ------------------------------------------------------------------ narzędzia
    /** Płynne przejście od a do b. */
    private static float od(float a, float b) { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }
    private static float li(float a, float b) { return Mth.clamp((t - a) / (b - a), 0, 1); }
    /** Rośnie od a do b, znika od c do e. */
    private static float okno(float a, float b, float c, float e) { return od(a, b) * (1 - od(c, e)); }
    private static boolean raz(float kiedy) { return p.pop < kiedy && t >= kiedy; }
    private static void dzwiek(float kiedy, String n, float wys, float glos) { if (raz(kiedy)) Dzwieki.licho(n, wys * (.97f + Iskry.los() * .06f), glos * p.glos); }
    private static float los(int i) { int h = (i + p.ziarno) * 374761393 + p.ziarno * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535f; }
    private static int il(float n) { return Math.max(1, Math.round(n * Moduly.EFEKTY_ILE.f() / 100)); }
    private static void cialo(int tryb, float u, float skala, float a, float ex, float ey, float ez, float ew, double dx, double dy, double dz) {
        if (!p.ma || ile >= MAX) return;
        KTO[ile] = p.cialo;
        DANE[ile++] = Cialo.dane(wid, p.cialo, tryb, czas, u, Cialo.swiatlo(p.cialo), skala, p.kol, 1, p.kol2, a, ex, ey, ez, ew, dx, dy, dz);
    }
    private static void iskra(int rodz, double wx, double wy, double wz, float vx, float vy, float vz, float zycie, float roz, float graw, int k, int k2) { Iskry.dodaj(rodz, p.x + wx, p.y + wy, p.z + wz, vx, vy, vz, zycie, roz, graw, k, k2); }
    private static void wybuch(int rodz, int n, float wys, float sila, float zycie, float roz, float graw, int k, int k2) {
        for (int i = il(n); i > 0; i--) { float a = Iskry.los() * Mth.TWO_PI, b = Iskry.los() * 2 - .7f, s = sila * (.35f + .8f * Iskry.los()); iskra(rodz, 0, wys, 0, Mth.cos(a) * s, b * s, Mth.sin(a) * s, zycie * (.5f + Iskry.los() * .7f), roz * (.6f + .8f * Iskry.los()), graw, Iskry.los() < .4f ? k2 : k, k2); }
    }
    private static float ax, ay, az, bx, by, bz;
    /** Dwie osie prostopadłe do kierunku. */
    private static void osie(float dx, float dy, float dz) {
        float d = Mth.sqrt(dx * dx + dy * dy + dz * dz); if (d < 1e-5f) { ax = 1; ay = az = 0; bx = by = 0; bz = 1; return; }
        dx /= d; dy /= d; dz /= d;
        if (Math.abs(dy) < .95f) { ax = -dz; ay = 0; az = dx; } else { ax = 1; ay = -dx / dy; az = 0; }
        d = Mth.sqrt(ax * ax + ay * ay + az * az); ax /= d; ay /= d; az /= d;
        bx = dy * az - dz * ay; by = dz * ax - dx * az; bz = dx * ay - dy * ax;
    }
    /** Kawałek rogu, korzenia, kolca albo palca: graniastosłup, który zwęża się od a do b. */
    private static void kolec(float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, int k0, float zar0, int k1, float zar1) {
        osie(x1 - x0, y1 - y0, z1 - z0);
        Cialo.kolec(x + x0, y + y0, z + z0, x + x1, y + y1, z + z1, r0, r1, ax, ay, az, bx, by, bz, k0, zar0, k1, zar1);
    }
    private static final float[] LX = new float[16], LY = new float[16], LZ = new float[16];
    /** Wygięty róg albo korzeń z punktów LX, LY, LZ; ros mówi, ile już wyrosło. */
    private static void pnacze(int n, float ros, float gr, float grK, int k0, int k1, float zarKonca) {
        float m = (n - 1) * Mth.clamp(ros, 0, 1);
        for (int i = 0; i < n - 1; i++) {
            float w = Math.min(1, m - i); if (w <= .01f) return;
            float a = i / (n - 1f), b = (i + w) / (n - 1f), sk = Math.min(1, (m - i) * .5f + .25f), sk2 = Math.min(1, (m - i - w) * .5f + .25f * (m > n - 1.01f ? 0 : 1) + .02f), ga = Mth.lerp(a, gr, grK) * sk, gb = Mth.lerp(b, gr, grK) * sk2;
            kolec(LX[i], LY[i], LZ[i], Mth.lerp(w, LX[i], LX[i + 1]), Mth.lerp(w, LY[i], LY[i + 1]), Mth.lerp(w, LZ[i], LZ[i + 1]), ga, gb, Styl.miks(k0, k1, a * a), zarKonca * a * a, Styl.miks(k0, k1, b * b), zarKonca * b * b);
        }
    }
    private static void swiatelko(int rodz, int zi, float wx, float wy, float wz, float r, float kat, float wiek, float par, float alfa, int k, int k2) { if (alfa <= .004f || r <= 0) return; farba(rodz, zi, Styl.alfa(k, Math.min(1, alfa)), k2); obrazek(x + wx, y + wy, z + wz, r, kat, wiek, par); }
    private static void kaluza(float r, float w) { if (w > 0 && w < 1) dekal(12, p.ziarno, p.x, p.y, p.z, r, .8f, w, 0, p.kol, p.kol2); }

    private static final int CZERN = 0xFF15110B, KORA = 0xFF3B2A1A;

    // ------------------------------------------------------------------ 0: Licho połyka duszę
    private static void polkniecie() {
        dzwiek(0, "cien", 1, .8f); dzwiek(.32f, "dusza", 1, .6f); dzwiek(1.22f, "klap", 1, 1); dzwiek(1.75f, "chichot", 1, .75f);
        kaluza(1.45f * R, t < 1.95f ? Math.min(.78f, t * .8f) : .78f + (t - 1.95f) / .5f * .22f);
        if (t < 1.15f) cialo(Cialo.ZAPAD, od(.05f, .9f), 1, 0, 0, y + .01f, 0, 0, 0, -p.h * 1.12f * od(.12f, 1.02f), 0);
        float wy = okno(.25f, .85f, 1.95f, 2.4f), H = 1.75f * R, zamk = od(1.16f, 1.27f), gl = od(1.95f, 2.4f) * 1.4f * R;
        // rogi wychodza po bokach, patrzac od zwyciezcy
        float bok = p.kat + Mth.HALF_PI, cx = Mth.cos(bok), cz = Mth.sin(bok), fx = Mth.cos(p.kat), fz = Mth.sin(p.kat);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 9; i++) { float u = i / 8f, a = .62f * R + .50f * R * Mth.sin(u * 2.5f) - .18f * R * u, hh = H * (float) Math.pow(u, .85) * wy - .1f * R - gl; LX[i] = cx * a * s; LY[i] = hh; LZ[i] = cz * a * s; }
            pnacze(9, 1, .17f * R, .035f * R, CZERN, p.kol, 1);
        }
        // zeby dookola kaluzy, na koniec klapia
        int zb = 12;
        for (int i = 0; i < zb; i++) {
            float a = i * Mth.TWO_PI / zb + .2f, w = okno(.55f + .02f * i, .95f + .02f * i, 1.75f, 2.1f), r0 = .92f * R, dl = (.62f + .14f * (i & 1)) * R * w, po = Mth.lerp(zamk, .30f, 1.62f) + .05f * Mth.sin(czas * 7 + i), ca = Mth.cos(a), sa = Mth.sin(a);
            if (w > .02f) kolec(ca * r0, -.05f, sa * r0, ca * (r0 - Mth.sin(po) * dl * 1.3f), -.05f + Mth.cos(po) * dl + .10f * zamk, sa * (r0 - Mth.sin(po) * dl * 1.3f), .10f * R, .012f, CZERN, 0, Styl.miks(0xFFEFE3BE, p.kol, .25f), .55f);
        }
        // dusza ucieka w gore, a potem paszcza ja wciaga
        float du = od(.30f, .85f), wc = li(.98f, 1.22f); wc *= wc;
        float dy = Mth.lerp(du, p.h * .55f, p.h + .75f * R) * (1 - wc) + .1f * wc;
        if (t > .28f && t < 1.24f) {
            float rr = .36f * R * (1 - .65f * wc), kr = Mth.sin(t * 9) * .10f * (1 - wc), dr = 0;
            int m = 14;
            for (int i = 0; i < m; i++) { float u = i / (m - 1f); X[i] = x + cx * Mth.sin(t * 9 - u * 4) * .12f * u + cx * kr; Y[i] = y + dy + (wc > 0 ? u * 1.1f * R : -u * .9f * R); Z[i] = z + cz * Mth.sin(t * 9 - u * 4) * .12f * u + cz * kr; U[i] = u; W[i] = u; S[i] = .26f * R; dr += u; }
            farba(16, p.ziarno, p.kol, p.kol2); doKamery(m); wstega(m, 0);
            swiatelko(47, p.ziarno, cx * kr, dy, cz * kr, rr, kr, 0, wc > 0 ? 1 : .8f, Math.min(1, li(.28f, .4f)), Styl.miks(p.kol, 0xFFFFFFFF, .35f) | 0xFF000000, p.kol2);
        }
        // oko miedzy rogami: patrzy na dusze, potem na zwyciezce i mruga na pozegnanie
        float ot = od(.75f, .95f) * (1 - .92f * okno(1.20f, 1.25f, 1.27f, 1.36f)) * (1 - .95f * okno(1.72f, 1.78f, 1.80f, 1.88f)) * (1 - od(1.98f, 2.2f)), yy = .98f * R - gl * .6f;
        if (ot > .01f) swiatelko(61, 512 + (int) (400 * (t < 1.2f ? .9f * du * (1 - wc) - .5f * wc : 0)), fx * .12f, yy, fz * .12f, .82f * R, 0, .5f, ot, 1, p.kol, p.kol2);
        if (raz(1.24f)) { wybuch(40, 26, .25f, 3.4f * R, .7f, .05f, 5, p.kol, p.kol2); iskra(50, 0, .5f, 0, 0, 0, 0, .35f, 1.5f * R, 0, p.kol, p.kol2); }
        if (t < 1.9f && Iskry.los() < dt * 26 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = (.6f + .5f * Iskry.los()) * R; iskra(40, Mth.cos(a) * r, .05f, Mth.sin(a) * r, 0, .5f + Iskry.los(), 0, .7f + Iskry.los() * .5f, .03f * R, -.4f, p.kol, p.kol2); }
    }

    // ------------------------------------------------------------------ 1: talia kart
    private static void rozdanie() {
        dzwiek(0, "tasowanie", 1, .9f); dzwiek(1.28f, "klaps", 1, 1); dzwiek(1.80f, "ciach", 1, .9f);
        cialo(Cialo.ROZLOT, t * 1.25f, 1, 1.3f, 0, 1.5f, 0, .2f, 0, 0, 0);
        int n = 26;
        float zb = od(.98f, 1.30f), jh = 1.30f * R;
        if (t < 1.32f) for (int i = 0; i < n; i++) {
            float st = i * .020f, u = Mth.clamp((t - st) / .95f, 0, 1); if (u <= 0) continue;
            float e = 1 - (1 - u) * (1 - u), a = i * 2.399f + e * 5.2f + t * 1.6f, r = (.35f + 1.05f * e) * R * (1 - zb), hh = Mth.lerp(zb, (.15f + (.35f + .65f * los(i)) * 2.1f * e) * R, jh), o = t * (7 + 4 * los(i + 50)) * (1 - zb) + i, ca = Mth.cos(a), sa = Mth.sin(a);
            float tx = -sa * Mth.cos(o) + ca * Mth.sin(o), tz = ca * Mth.cos(o) + sa * Mth.sin(o), pr = .17f * R * (1 - .3f * zb), wy = .245f * R * (1 - .3f * zb), nx = tz, nz = -tx, X0 = ca * r, Z0 = sa * r, poch = .5f * Mth.sin(o * .7f + i);
            boolean tyl = nx * (x + X0) + nz * (z + Z0) < 0; float s = tyl ? -1 : 1;
            farba(59, (i * 11 & 63) | (tyl ? 64 : 0), Styl.alfa(p.kol, Math.min(1, u * 8)), p.kol2);
            kartka(x + X0, y + hh, z + Z0, tx * pr * s, 0, tz * pr * s, nx * wy * poch, wy * (1 - .2f * Math.abs(poch)), nz * wy * poch, .97f, .25f * zb);
        }
        if (raz(1.28f)) { iskra(50, 0, jh, 0, 0, 0, 0, .32f, 2.2f * R, 0, p.kol2, p.kol); wybuch(41, 26, jh, 4.5f * R, .7f, .09f, 2, p.kol2, p.kol); }
        // jedna wielka karta z Lichem, a potem ciecie na skos
        if (t > 1.26f) {
            float u = t - 1.26f, sk = (u < .12f ? Mth.lerp(u / .12f, .25f, 1.18f) : 1 + .18f * Math.max(0, 1 - (u - .12f) / .14f)) * .92f * R, c = li(1.80f, 1.90f), ro = li(1.90f, 2.62f), k = p.kat + .35f * Mth.sin(u * 2.6f) * (1 - c), px = -Mth.sin(k), pz = Mth.cos(k), zn = 1 - li(2.30f, 2.65f);
            // twarza do zwyciezcy
            float nx = pz, nz = -px; if (nx * -x + nz * -z < 0) { px = -px; pz = -pz; }
            if (c < 1) { farba(24, 0, p.kol, p.kol2); kartka(x, y + jh, z, px * sk * .69f, 0, pz * sk * .69f, 0, sk, 0, 1, c); }
            else for (int s = 1; s <= 2; s++) {
                float g = s == 1 ? 1 : -1, kr = g * .55f * ro * ro + g * .04f, prz = g * (.12f + .75f * ro) * R * .55f, sp = -(s == 1 ? .15f : .75f) * ro * ro * R, cc = Mth.cos(kr), ss = Mth.sin(kr);
                farba(24, s, Styl.alfa(p.kol, zn), p.kol2);
                kartka(x + px * prz * .6f, y + jh + g * .10f * ro * R + sp, z + pz * prz * .6f, px * sk * .69f * cc, sk * .69f * ss, pz * sk * .69f * cc, -px * sk * ss, sk * cc, -pz * sk * ss, 1, Math.max(.02f, 1 - ro * 1.6f));
            }
            if (raz(1.80f)) { Iskry.dodaj(49, p.x, p.y + jh, p.z, 0, 0, 0, .5f, 2.3f * R, 0, .50f, 0xFFFFFFFF, p.kol2); wybuch(40, 22, jh, 3, .7f, .045f, 6, 0xFFFFF3C4, p.kol2); }
            if (t > 1.95f && t < 2.5f && Iskry.los() < dt * 40) iskra(40, px * (Iskry.los() - .5f) * R, jh + (Iskry.los() - .5f) * R, pz * (Iskry.los() - .5f) * R, 0, -.2f, 0, .6f, .03f, 1, 0xFFFFE9A0, p.kol2);
        }
        swiatelko(40, 1, 0, .9f * R, 0, 1.5f * R, 0, 0, 0, .35f * okno(0, .2f, .9f, 1.3f), p.kol2, p.kol);
    }

    // ------------------------------------------------------------------ 2: jedno cięcie katany
    private static void ciecie() {
        dzwiek(0, "ciach", .92f, 1); dzwiek(1.45f, "schowanie", 1, .8f);
        // plaszczyzna idzie na skos i zawiera kierunek patrzenia, wiec rozciecie widac od strony zwyciezcy
        float bok = p.kat + Mth.HALF_PI, cx = Mth.cos(bok), cz = Mth.sin(bok), sk = .62f, nx = -cx * Mth.sin(sk), ny = Mth.cos(sk), nz = -cz * Mth.sin(sk), dx = cx * Mth.cos(sk), dy = Mth.sin(sk), dz = cz * Mth.cos(sk), sr = p.h * .56f, d0 = ny * sr;
        float ro = od(.16f, .75f), op = li(.5f, 1.35f), zn = li(.72f, 1.55f), prz = .30f * R * ro, sp = op * op * .5f;
        if (t < .10f) cialo(Cialo.WYPAL, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0);
        else {
            cialo(Cialo.CIECIE, zn, 1, 0, nx, ny, nz, d0, (dx + nx * .35f) * prz, (dy * .6f + ny * .35f) * prz - sp * .25f, (dz + nz * .35f) * prz);
            cialo(Cialo.CIECIE, zn, 1, 0, -nx, -ny, -nz, -d0, -dx * prz * .5f, 0, -dz * prz * .5f);
        }
        float dl = 2.1f * R, w = li(0, .62f);
        // samo ciecie: cienkie, dlugie i oslepiajaco biale, potem zwija sie do punktu
        if (w < 1) {
            int m = 40; float cz0 = Mth.clamp(t / .09f, 0, 1);
            for (int i = 0; i < m; i++) { float u = i / (m - 1f), a = (u - .5f) * 2 * dl, luk = .35f * R * (1 - 4 * (u - .5f) * (u - .5f)); X[i] = x + dx * a + Mth.cos(p.kat) * luk; Y[i] = y + sr + dy * a; Z[i] = z + dz * a + Mth.sin(p.kat) * luk; U[i] = u; W[i] = w; S[i] = .34f * R; }
            farba(15, p.ziarno, 0xFFFFFFFF, p.kol); doKamery(m); wstega(m, cz0);
        }
        float sz = okno(.05f, .10f, .55f, 1.30f), zw = 1 - od(.85f, 1.45f);
        if (sz > 0) { // szczelina w powietrzu
            int m = 12; for (int i = 0; i < m; i++) { float u = i / (m - 1f), a = (u - .5f) * 2 * dl * .8f * zw; X[i] = x + dx * a; Y[i] = y + sr + dy * a; Z[i] = z + dz * a; U[i] = u; W[i] = 0; S[i] = .16f * R * Mth.sin(Mth.PI * u) * sz; }
            farba(18, p.ziarno, Styl.alfa(0xFFFFFFFF, sz), p.kol); doKamery(m); wstega(m, 0);
        }
        if (raz(.06f)) {
            iskra(50, 0, sr, 0, 0, 0, 0, .28f, 1.9f * R, 0, 0xFFFFFFFF, p.kol);
            for (int i = il(34); i > 0; i--) { float a = (Iskry.los() * 2 - 1) * dl * .7f, s = 1.5f + Iskry.los() * 3.5f, g = Iskry.los() < .5f ? 1 : -1; iskra(i % 3 == 0 ? 41 : 40, dx * a, sr + dy * a, dz * a, (dx * g + nx) * s * .6f, (dy * g + ny) * s * .6f, (dz * g + nz) * s * .6f, .4f + Iskry.los() * .7f, .04f + Iskry.los() * .03f, 4, p.kol, p.kol2); }
        }
        if (raz(1.45f)) { iskra(41, 0, sr, 0, 0, 0, 0, .5f, .55f * R, 0, 0xFFFFFFFF, p.kol); wybuch(40, 14, sr, 1.8f, .6f, .04f, 1, p.kol, p.kol2); }
        if (t > .75f && t < 1.5f && Iskry.los() < dt * 60 * Moduly.EFEKTY_ILE.f() / 100) iskra(40, (Iskry.los() - .5f) * p.r * 2, Iskry.los() * p.h, (Iskry.los() - .5f) * p.r * 2, 0, .4f + Iskry.los() * .7f, 0, .7f, .035f, -.5f, p.kol, p.kol2);
    }

    // ------------------------------------------------------------------ 3: klątwa leszego
    private static void leszy() {
        dzwiek(0, "trzask", 1, 1); dzwiek(.95f, "ryk", 1.1f, .7f); dzwiek(1.45f, "trzask", .8f, .7f);
        dekal(13, p.ziarno, p.x, p.y, p.z, 1.7f * R, .8f, Mth.clamp(t / 2.6f, .001f, .999f), 0, p.kol, p.kol2);
        float ros = okno(.12f, .85f, 1.45f, 2.25f), sciska = od(.70f, 1.15f), ciag = od(1.15f, 1.95f);
        cialo(Cialo.ZAPAD, od(.4f, 1.5f) * .85f, 1, 0, 0, y + .01f, 0, 0, 0, -p.h * 1.12f * ciag, 0);
        int n = 9;
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + los(i) * .4f, r0 = (1.05f + .25f * los(i + 9)) * R, hh = (1.75f + .75f * los(i + 20)) * R, zak = (1.1f + 1.3f * los(i + 30)) * ((i & 1) == 0 ? 1 : -1);
            for (int j = 0; j < 9; j++) {
                float u = j / 8f, wyg = Mth.sin(u * 2.2f), rr = r0 * (1 - u * (.52f + .30f * sciska)) + .18f * R * wyg * (1 - sciska), k = a + zak * u * (.55f + .6f * sciska) + .05f * Mth.sin(czas * 3 + i + j);
                LX[j] = Mth.cos(k) * rr + .06f * R * (los(i * 17 + j) - .5f); LY[j] = -.12f * R + hh * u * (1 - .10f * sciska) - ciag * hh * .55f; LZ[j] = Mth.sin(k) * rr + .06f * R * (los(i * 23 + j) - .5f);
            }
            float g = (.115f + .05f * los(i + 40)) * R;
            pnacze(9, ros, g, .022f * R, Styl.miks(KORA, 0xFF22170E, los(i + 60)), p.kol, .9f);
            // odrosty
            if (ros > .55f) for (int q = 3; q < 7; q += 3) { float s = (ros - .55f) / .45f, ka = a + q * 2.1f, l = (.26f + .16f * los(i * 5 + q)) * R * s; kolec(LX[q], LY[q], LZ[q], LX[q] + Mth.cos(ka) * l, LY[q] + l * .8f, LZ[q] + Mth.sin(ka) * l, .04f * R, .008f, KORA, 0, p.kol, .7f); }
        }
        float ot = okno(.90f, 1.05f, 1.55f, 1.75f) * (1 - .9f * okno(1.28f, 1.32f, 1.33f, 1.40f));
        if (ot > .01f) swiatelko(61, 512 + (int) (60 * Mth.sin(t * 9)), Mth.cos(p.kat) * .75f * R, 1.45f * R, Mth.sin(p.kat) * .75f * R, .62f * R, .06f * Mth.sin(t * 40) * okno(.95f, 1.0f, 1.2f, 1.4f), .5f, ot, 1, p.kol, p.kol2);
        if (raz(.05f)) wybuch(40, 16, .1f, 2.6f, .6f, .04f, 7, p.kol, p.kol2);
        if (t < 2.0f && Iskry.los() < dt * 34 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = (.4f + .9f * Iskry.los()) * R; iskra(43, Mth.cos(a) * r, (.3f + 1.8f * Iskry.los()) * R, Mth.sin(a) * r, -Mth.sin(a) * 1.3f, .2f, Mth.cos(a) * 1.3f, 1.1f + Iskry.los() * .6f, .055f + .03f * Iskry.los(), 1.1f, Styl.miks(p.kol2, 0xFF3E4A1C, Iskry.los() * .6f) | 0xFF000000, p.kol); }
        if (raz(2.0f)) wybuch(43, 20, .3f, 2.4f, 1.1f, .06f, 2, p.kol2, p.kol);
    }

    // ------------------------------------------------------------------ 4: grom z nieba
    private static void grom() {
        dzwiek(0, "ladunek", 1, .55f); dzwiek(.24f, "grom", 1, 1);
        float u = t - .24f;
        if (u < 0) { cialo(Cialo.WYPAL, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0); swiatelko(40, 1, 0, .1f, 0, 1.2f * R * li(0, .24f), 0, 0, 0, .8f, p.kol, p.kol2); }
        else cialo(Cialo.BLYSK, Math.min(1, u / 1.55f), 1, 0, 0, 0, 0, 0, 0, 0, 0);
        dekal(2, p.ziarno, p.x, p.y, p.z, 2.6f * R, 1, Mth.clamp((t - .22f) / .75f, .001f, .999f), 0, p.kol, p.kol2);
        if (u > 0 && u < .62f) {
            float jas = u < .10f ? 1 : u < .15f ? .25f : u < .26f ? 1 : Math.max(0, 1 - (u - .26f) / .36f);
            // trzy lamane ida z nieba w jedno miejsce; ksztalt zmienia sie skokiem
            int kl = u < .12f ? 0 : u < .26f ? 1 : 2;
            for (int g = 0; g < 4; g++) {
                int m = 26; float hh = (g == 0 ? 26 : 9 + 6 * los(g + kl * 7)) * R, ka = los(g * 3 + kl) * Mth.TWO_PI, od = g == 0 ? 0 : (2.5f + 2 * los(g + 70)) * R;
                for (int i = 0; i < m; i++) {
                    float v = i / (m - 1f), am = g == 0 ? 1.15f * R : .7f * R, s = v * (g == 0 ? 1 : v);
                    X[i] = x + Mth.cos(ka) * od * s + am * (los(i * 13 + g * 91 + kl * 331) - .5f) * Math.min(1, v * 6); Y[i] = y + (g == 0 ? hh * v : (1.2f + 5 * los(g + 5)) * R + (hh * .5f) * v * (los(g) - .3f)); Z[i] = z + Mth.sin(ka) * od * s + am * (los(i * 29 + g * 57 + kl * 177) - .5f) * Math.min(1, v * 6);
                    U[i] = v; W[i] = g == 0 ? 0 : v * .8f; S[i] = (g == 0 ? .30f : .13f) * R * (1 - .3f * v);
                }
                farba(18, g * 31, Styl.alfa(0xFFFFFFFF, jas), p.kol); doKamery(m); wstega(m, 0);
            }
            swiatelko(40, 0, 0, 1 * R, 0, 3.4f * R, 0, 0, 0, jas * .85f, p.kol, p.kol2);
        }
        if (raz(.24f)) { iskra(50, 0, .9f * R, 0, 0, 0, 0, .4f, 2.6f * R, 0, 0xFFFFFFFF, p.kol); wybuch(41, 24, .3f, 6 * R, .6f, .08f, 6, p.kol, p.kol2); wybuch(40, 30, .5f, 4.5f, .9f, .045f, 8, p.kol, p.kol2); }
        // iskry pelzna po zweglonym ciele
        if (u > .1f && u < .95f) for (int i = 0; i < 3; i++) {
            int kl = (int) (t * 16) + i * 100, m = 9; float a0 = los(kl) * Mth.TWO_PI, h0 = los(kl + 1) * p.h;
            for (int j = 0; j < m; j++) { float v = j / (m - 1f), a = a0 + v * 2.4f, r = (p.r + .12f) + .10f * los(kl + j * 5); X[j] = x + Mth.cos(a) * r; Y[j] = y + Mth.clamp(h0 + v * .7f + .22f * (los(kl + j * 9) - .5f), .05f, p.h + .1f); Z[j] = z + Mth.sin(a) * r; U[j] = v; W[j] = 0; S[j] = .055f; }
            farba(18, i, Styl.alfa(0xFFFFFFFF, 1 - u), p.kol); doKamery(m); wstega(m, 0);
        }
        if (u > .5f && u < 1.5f && Iskry.los() < dt * 60 * Moduly.EFEKTY_ILE.f() / 100) iskra(40, (Iskry.los() - .5f) * p.r * 2, Iskry.los() * p.h, (Iskry.los() - .5f) * p.r * 2, (Iskry.los() - .5f) * .6f, .5f + Iskry.los() * .6f, (Iskry.los() - .5f) * .6f, .8f + Iskry.los() * .5f, .04f, -.2f, Iskry.los() < .35f ? p.kol : 0xFF4A4541, 0xFF24211F);
    }

    // ------------------------------------------------------------------ 5: czarna dziura
    private static void dziura() {
        dzwiek(0, "wir", 1, .9f); dzwiek(1.58f, "implozja", 1, 1);
        float hh = Math.max(.9f, p.h * .62f), sila = okno(.0f, .45f, 1.42f, 1.62f), pul = 1 + .04f * Mth.sin(t * 23) * li(.8f, 1.5f);
        if (t < 1.5f) cialo(Cialo.WIR, li(.18f, 1.45f), 1, 0, 0, hh, 0, 0, 0, 0, 0);
        if (sila > .01f) swiatelko(62, p.ziarno, 0, hh, 0, 1.75f * R * pul, 0, 0, sila, 1, p.kol, p.kol2);
        // swiatlo splywa do srodka po spirali
        for (int g = 0; g < 7; g++) {
            int m = 22; float f = (t * .95f + g * .143f) % 1, a0 = g * 2.4f + t * 1.5f, na = (los(g) - .5f) * 1.5f;
            for (int i = 0; i < m; i++) { float v = Math.max(0, f - i * .016f), r = 2.3f * R * (1 - v) * (1 - v) + .1f, a = a0 + 5.5f * v * v + v * 2; X[i] = x + Mth.cos(a) * r; Y[i] = y + hh + na * r * Mth.sin(a * .5f + g) * .5f; Z[i] = z + Mth.sin(a) * r; U[i] = i / (m - 1f); W[i] = i / (m - 1f); S[i] = .045f * R; }
            farba(13, g * 77, Styl.alfa(g % 2 == 0 ? p.kol : p.kol2, sila * Mth.sin(Mth.PI * f)), p.kol2); doKamery(m); wstega(m, 0);
        }
        if (t < 1.4f && Iskry.los() < dt * 55 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = (1.3f + Iskry.los()) * R, b = (Iskry.los() - .4f) * 1.6f * R; iskra(40, Mth.cos(a) * r, hh + b, Mth.sin(a) * r, -Mth.cos(a) * r * 2.6f - Mth.sin(a) * 2, -b * 2.4f, -Mth.sin(a) * r * 2.6f + Mth.cos(a) * 2, .42f, .035f * R, 0, p.kol, p.kol2); }
        if (raz(1.58f)) { iskra(50, 0, hh, 0, 0, 0, 0, .45f, 2.8f * R, 0, 0xFFFFFFFF, p.kol); wybuch(41, 40, hh, 7 * R, .8f, .10f, 1.5f, p.kol, p.kol2); wybuch(40, 26, hh, 4, 1, .05f, 1, p.kol2, p.kol); }
        float fa = (t - 1.56f) / .6f;
        if (fa > 0 && fa < 1) { // pierscien uderzenia
            int m = 49; float r = (.3f + 3.2f * (float) Math.sqrt(fa)) * R; for (int i = 0; i < m; i++) { float a = i * Mth.TWO_PI / (m - 1); X[i] = x + Mth.cos(a) * r; Y[i] = y + hh + .25f * r * Mth.sin(a + 1); Z[i] = z + Mth.sin(a) * r; U[i] = i * .3f; W[i] = fa; S[i] = .22f * R * (1 - fa * .6f); }
            farba(9, 5, Styl.alfa(p.kol, 1 - fa), p.kol2); doKamery(m); wstega(m, 0);
        }
    }

    // ------------------------------------------------------------------ 6: lodowy grób
    private static void lod() {
        dzwiek(0, "mroz", 1, .9f); dzwiek(1.25f, "pekniecie", 1, 1);
        float zm = od(0, .55f), pe = Math.max(0, t - 1.25f);
        cialo(Cialo.LOD, pe * 1.15f, zm * 1.05f, 2.2f, 0, 1.1f, 0, 5.5f, 0, 0, 0);
        int n = 13; int ja = Styl.miks(p.kol, 0xFFFFFFFF, .55f) | 0xFF000000, ci = Styl.miks(p.kol, 0xFF10304C, .45f) | 0xFF000000;
        float ro = okno(.12f, .60f, 1.25f, 1.42f);
        if (ro > .01f) for (int i = 0; i < n; i++) {
            float a = i * 2.399f + .4f, r = (.42f + .55f * los(i)) * R, w = Mth.clamp(ro * 1.5f - los(i + 30) * .5f, 0, 1), dl = (.55f + 1.15f * los(i + 11) * (i < 5 ? 1.25f : .8f)) * R * w, po = .16f + .5f * r / R, ca = Mth.cos(a), sa = Mth.sin(a), g = (.10f + .10f * los(i + 21)) * R * w;
            kolec(ca * r, -.06f, sa * r, ca * (r + dl * po), dl * .8f, sa * (r + dl * po), g, g * .8f, ci, .52f, p.kol, .66f);
            kolec(ca * (r + dl * po), dl * .8f, sa * (r + dl * po), ca * (r + dl * po * 1.3f), dl * 1.12f, sa * (r + dl * po * 1.3f), g * .8f, .004f, p.kol, .66f, ja, .95f);
        }
        if (raz(1.25f)) {
            iskra(50, 0, .9f * R, 0, 0, 0, 0, .3f, 2.0f * R, 0, 0xFFFFFFFF, p.kol);
            for (int i = il(34); i > 0; i--) { float a = Iskry.los() * Mth.TWO_PI, s = 1.6f + Iskry.los() * 4; iskra(i % 3 == 0 ? 58 : 57, Mth.cos(a) * .3f, .2f + Iskry.los() * 1.5f, Mth.sin(a) * .3f, Mth.cos(a) * s, .6f + Iskry.los() * 3, Mth.sin(a) * s, .6f + Iskry.los() * .6f, (.06f + .08f * Iskry.los()) * R, 8, Iskry.los() < .5f ? ja : p.kol, p.kol2); }
            wybuch(41, 18, .9f, 3, .9f, .08f, 1, 0xFFFFFFFF, p.kol);
        }
        dekal(2, p.ziarno, p.x, p.y, p.z, 2.1f * R, .8f, Mth.clamp(t / .8f, .001f, .999f), 0, p.kol, p.kol2);
        if (t < 1.9f && Iskry.los() < dt * 40 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = (.3f + 1.1f * Iskry.los()) * R; iskra(46, Mth.cos(a) * r, .2f + 2 * Iskry.los(), Mth.sin(a) * r, .1f, -.25f, .1f, 1.2f, .05f + .03f * Iskry.los(), .1f, 0xFFFFFFFF, p.kol); }
        swiatelko(40, 0, 0, .25f, 0, 1.7f * R, 0, 0, 0, .35f * okno(0, .4f, 1.2f, 1.7f), p.kol, p.kol2);
    }

    // ------------------------------------------------------------------ 7: łapy z cienia
    private static void lapy() {
        dzwiek(0, "cien", 1.1f, .8f); dzwiek(.62f, "lap", 1, .9f); dzwiek(1.0f, "szept", 1, .7f);
        kaluza(1.55f * R, t < 1.7f ? Math.min(.78f, t * .9f) : .78f + (t - 1.7f) / .45f * .22f);
        float ciag = od(.80f, 1.60f); ciag *= ciag;
        float szarp = .04f * Mth.sin(t * 38) * okno(.62f, .7f, .9f, 1.2f);
        cialo(Cialo.ZAPAD, od(.5f, 1.4f) * .8f, 1, 0, 0, y + .01f, 0, 0, szarp, -p.h * 1.12f * ciag, 0);
        int n = 6;
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + .3f, w = Mth.clamp((t - .10f - .05f * i) / .42f, 0, 1); w = w * w * (3 - 2 * w); if (w <= .02f) continue;
            float chwyt = od(.50f + .03f * i, .68f + .03f * i), cel = (.55f + .22f * (i % 3)) * p.h - ciag * p.h * 1.05f, ca = Mth.cos(a), sa = Mth.sin(a), r0 = 1.0f * R, wys = (1.55f + .35f * los(i)) * R;
            for (int j = 0; j < 9; j++) {
                float u = j / 8f, rr = Mth.lerp(u, r0, Mth.lerp(chwyt, r0 * 1.15f, p.r + .13f)) + .28f * R * Mth.sin(u * Mth.PI) * (1 - .4f * chwyt), hh = Mth.lerp(chwyt, wys * (float) Math.pow(u, .8), (cel + (Mth.sin(u * Mth.PI) * .75f) * R) * Math.min(1, u * 2.2f) * (u < .45f ? 1 : 1) + (u >= .45f ? 0 : 0)), k = a + .20f * Mth.sin(u * 4 + t * 5 + i) * (1 - chwyt);
                LX[j] = Mth.cos(k) * rr; LY[j] = hh * w - .1f * R - (1 - w) * .3f; LZ[j] = Mth.sin(k) * rr;
            }
            pnacze(9, 1, .115f * R, .075f * R, CZERN, 0xFF1D1710, 0);
            // dlon z czterema pazurami
            float hx = LX[8], hy = LY[8], hz = LZ[8], dx = LX[8] - LX[7], dy = LY[8] - LY[7], dz = LZ[8] - LZ[7], dd = Math.max(.001f, Mth.sqrt(dx * dx + dy * dy + dz * dz)); dx /= dd; dy /= dd; dz /= dd;
            float tx = -sa, tz = ca;
            for (int q = 0; q < 4; q++) {
                float s = (q - 1.5f) * .11f * R, zg = Mth.lerp(chwyt, .55f, -.25f), l = .24f * R, mx = hx + tx * s + dx * l * .7f + ca * l * zg, my = hy + dy * l * .7f + l * .35f * (1 - chwyt), mz = hz + tz * s + dz * l * .7f + sa * l * zg;
                kolec(hx + tx * s * .6f, hy, hz + tz * s * .6f, mx, my, mz, .040f * R, .034f * R, CZERN, 0, CZERN, 0);
                kolec(mx, my, mz, mx + tx * s * .4f - ca * l * Mth.lerp(chwyt, -.2f, .75f), my - l * .30f * chwyt + l * .5f * (1 - chwyt), mz + tz * s * .4f - sa * l * Mth.lerp(chwyt, -.2f, .75f), .034f * R, .004f, CZERN, .2f, p.kol, 1);
            }
        }
        // oczy otwieraja sie w cieniu
        for (int i = 0; i < 5; i++) { float a = i * 2.4f + .9f, r = (.75f + .45f * los(i + 3)) * R, ot = okno(.30f + .11f * i, .42f + .11f * i, 1.55f, 1.75f) * (Mth.sin(t * 5 + i * 3) > .93f ? .1f : 1); if (ot > .02f) swiatelko(61, 400, Mth.cos(a) * r, .20f * R + .12f * los(i + 8), Mth.sin(a) * r, .17f * R, 0, .5f + .3f * Mth.sin(t * 3 + i), ot, 1, p.kol, p.kol2); }
        if (raz(1.52f)) wybuch(40, 24, .1f, 2.8f, .7f, .045f, 5, p.kol, p.kol2);
        if (t < 1.6f && Iskry.los() < dt * 24 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = Iskry.los() * 1.2f * R; iskra(40, Mth.cos(a) * r, .04f, Mth.sin(a) * r, 0, .5f + Iskry.los() * .7f, 0, .8f, .03f, -.3f, p.kol, p.kol2); }
    }

    // ------------------------------------------------------------------ 8: rozpad w światło
    private static void swiatlo() {
        dzwiek(0, "pyl", 1, .9f);
        cialo(Cialo.ROZLOT, t * .92f, 1, .85f * R, .35f, 1.9f, .15f, -.3f, 0, 0, 0);
        for (int i = 0; i < 12; i++) { // jasne kreski uciekaja w gore
            float st = .10f * i * .8f, u = (t - st) / .8f; if (u <= 0 || u >= 1) continue;
            float a = los(i) * Mth.TWO_PI, r = p.r * (.3f + .9f * los(i + 20)), h0 = p.h * (1 - .08f * i) * .9f + 2.2f * u * u * R, dl = (.5f + .5f * los(i + 40)) * R; int m = 6;
            for (int j = 0; j < m; j++) { float v = j / (m - 1f); X[j] = x + Mth.cos(a) * r + .3f * u; Y[j] = y + h0 + dl * v; Z[j] = z + Mth.sin(a) * r; U[j] = v; W[j] = 0; S[j] = .045f * R; }
            farba(18, i * 13, Styl.alfa(0xFFFFFFFF, Mth.sin(Mth.PI * u)), p.kol); doKamery(m); wstega(m, 0);
        }
        float s = okno(0, .15f, .6f, 1.3f); swiatelko(40, 0, 0, p.h * .55f, 0, 1.7f * R, 0, 0, 0, .4f * s, p.kol, p.kol2);
        if (t < 1.1f && Iskry.los() < dt * 80 * Moduly.EFEKTY_ILE.f() / 100) iskra(Iskry.los() < .6f ? 57 : 41, (Iskry.los() - .5f) * p.r * 2.4f, p.h * Mth.clamp(1.05f - t * .9f + Iskry.los() * .3f, .1f, 1), (Iskry.los() - .5f) * p.r * 2.4f, .4f + Iskry.los() * .5f, .9f + Iskry.los() * 1.4f, .2f, .8f + Iskry.los() * .7f, .05f + .05f * Iskry.los(), -.6f, Iskry.los() < .4f ? 0xFFFFFFFF : p.kol, p.kol2);
        dekal(2, p.ziarno, p.x, p.y, p.z, 1.8f * R, .8f, Mth.clamp(t / .9f, .001f, .999f), 0, p.kol, p.kol2);
    }

    // ------------------------------------------------------------------ 9: płatki róży
    private static void roze() {
        dzwiek(0, "platki", 1, .9f); dzwiek(1.05f, "akord", 1, .6f);
        cialo(Cialo.WYPAL, li(.25f, 1.25f), 1, 0, 0, 0, 0, 0, 0, 0, 0);
        dekal(6, p.ziarno, p.x, p.y, p.z, 2.0f * R, .8f, Mth.clamp(t / 2.4f, .001f, .999f), 0, p.kol, p.kol2);
        // wir platkow podnosi sie razem z linia, na ktorej znika cialo, a na koniec zamyka sie w kwiat i peka
        int n = 64; float ros = li(.1f, 1.15f), zb = od(1.05f, 1.45f), pe = Math.max(0, t - 1.55f), hq = 1.5f * R;
        for (int i = 0; i < n; i++) {
            float l = los(i), st = l * .55f, u = Mth.clamp((t - st) / .5f, 0, 1); if (u <= 0) continue;
            float a = i * 2.399f + t * (3.6f - 1.4f * l), hh = Mth.clamp(ros * 2.1f - .6f * los(i + 70), 0, 1.9f) * R * (.35f + .65f * l) * 1.1f + .1f, r = (.55f + .55f * los(i + 140) + .15f * Mth.sin(t * 3 + i)) * R;
            float w = (float) i / n, kw = i * 2.399f + t * .8f, kr = (.06f + .42f * (float) Math.sqrt(w)) * R * (1 + pe * 2.6f), fx = Mth.lerp(zb, Mth.cos(a) * r, Mth.cos(kw) * kr), fy = Mth.lerp(zb, hh, hq + (.16f - .30f * w) * R - pe * pe * 1.4f * (0.4f + l) + pe * .5f * l), fz = Mth.lerp(zb, Mth.sin(a) * r, Mth.sin(kw) * kr);
            float f = t * (3 + 3 * l) * (1 - zb) + i, sf = Mth.sin(f), cf = Mth.cos(f), roz = (.115f + .05f * los(i + 33)) * R * u * (1 + .45f * zb), al = pe > 0 ? Mth.clamp(1 - pe / .75f, 0, 1) : 1;
            // w wirze platek koziolkuje, w kwiecie stoi rowno na zewnatrz
            float ck = Mth.cos(kw), sk = Mth.sin(kw), poch = .35f + .9f * w, ex = Mth.lerp(zb, cf, -sk), ey = Mth.lerp(zb, sf * .5f, 0), ez = Mth.lerp(zb, sf, ck), gx = Mth.lerp(zb, -sf * .4f, ck * Mth.sin(poch)), gy = Mth.lerp(zb, cf, Mth.cos(poch)), gz = Mth.lerp(zb, .5f, sk * Mth.sin(poch));
            farba(42, i, Styl.alfa(Styl.miks(p.kol, p.kol2, .55f * los(i + 200)) | 0xFF000000, al), p.kol2);
            kartka(x + fx, y + fy, z + fz, ex * roz, ey * roz, ez * roz, gx * roz, gy * roz, gz * roz, 0, 0);
        }
        swiatelko(40, 0, 0, hq, 0, 1.5f * R, 0, 0, 0, .45f * okno(1.1f, 1.5f, 1.6f, 2.1f), p.kol, p.kol2);
        if (raz(1.55f)) { wybuch(42, 34, hq, 3.2f, 1.5f, .08f, 1.6f, p.kol, p.kol2); wybuch(41, 12, hq, 3, .8f, .07f, .5f, 0xFFFFFFFF, p.kol2); }
    }

    // ------------------------------------------------------------------ 10: dusza idzie do nieba
    private static void dusza() {
        dzwiek(0, "chor", 1, .9f);
        cialo(Cialo.WYPAL, li(.35f, 1.35f), 1, 0, 0, 0, 0, 0, 0, 0, 0);
        float w = od(.20f, 2.5f), hh = (.05f + 2.5f * w) * R, zn = li(1.75f, 2.65f), k = p.kat, bok = k + Mth.HALF_PI, jas = okno(.0f, .35f, 2.1f, 2.75f);
        if (t > .18f) cialo(Cialo.DUSZA, zn, 1, 0, 0, 0, 0, 0, Mth.cos(k) * .02f, hh, Mth.sin(k) * .02f);
        farba(25, p.ziarno, Styl.alfa(p.kol, jas * .8f), p.kol2);
        { float d = Math.max(.1f, Mth.sqrt(x * x + z * z)), px = -z / d, pz = x / d, sz = 1.15f * R, wy = 4.2f * R; kartka(x, y + wy, z, px * sz, 0, pz * sz, 0, wy, 0, 0, 0); }
        float ot = okno(.45f, .95f, 1.9f, 2.6f), gy = y + hh + p.h * .74f, cx = Mth.cos(bok), cz = Mth.sin(bok), tx = -Mth.cos(k), tz = -Mth.sin(k);
        if (ot > .01f) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 13; i++) { // skrzydla z promieni
            float f = i / 12f, ka = (Mth.lerp(f, -58, 72) + 7 * Mth.sin(t * 3.4f)) * Mth.DEG_TO_RAD * (.45f + .55f * ot), dl = (.62f + .38f * Mth.sin(Mth.PI * (.12f + f * .76f))) * ((i & 1) == 0 ? 1 : .8f) * 1.75f * R * ot; int m = 7;
            for (int j = 0; j < m; j++) { float u = j / (m - 1f), r = dl * u, a = Mth.cos(ka) * r + .05f, q = .10f + .35f * u * u * dl; X[j] = x + cx * a * s + tx * q; Y[j] = gy + Mth.sin(ka) * r; Z[j] = z + cz * a * s + tz * q; U[j] = u; W[j] = 0; S[j] = .11f * R * (1 - .3f * u); }
            farba(18, i * 7 + (s > 0 ? 300 : 0), Styl.alfa(0xFFFFFFFF, ot), p.kol); doKamery(m); wstega(m, 0);
        }
        farba(60, 0, Styl.alfa(p.kol, okno(.55f, .9f, 2.0f, 2.6f)), p.kol2); { float r = .46f * R, py = y + hh + p.h + .26f * R; kartka(x, py, z, r, .05f * r, 0, 0, .10f * r, r, 0, t * .1f % 1); }
        if (t < 2.2f && Iskry.los() < dt * 46 * Moduly.EFEKTY_ILE.f() / 100) { float a = Iskry.los() * Mth.TWO_PI, r = Iskry.los() * .9f * R; iskra(Iskry.los() < .5f ? 41 : 40, Mth.cos(a) * r, Iskry.los() * 1.2f, Mth.sin(a) * r, 0, 1 + Iskry.los() * 1.6f, 0, 1.1f, .04f + .03f * Iskry.los(), -.5f, Iskry.los() < .5f ? 0xFFFFFFFF : p.kol, p.kol2); }
    }
}
