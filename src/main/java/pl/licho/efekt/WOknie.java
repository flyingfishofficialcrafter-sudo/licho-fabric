package pl.licho.efekt;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Te same efekty co w grze, tylko sterowane przez podgląd w menu, a nie przez gracza i świat. */
public final class WOknie {
    private WOknie() { }

    public static void wyczysc() { Swiat.wyczysc(); Smuga.wyczysc(); Krag.wyczysc(); Energia.wyczysc(); Iskry.wyczysc(); Skora.wyczysc(); Ozdoby.wyczysc(); Aura.wyczysc(); ZGry.wyczysc(); Finisher.wyczysc(); }

    // ------------------------------------------------------------------ zdarzenia
    /** Cios wszedł w punkt v, a pod nim jest ziemia na wysokości ziem. */
    public static void trafienie(Vec3 v, boolean kryt, float ziem) {
        if (Moduly.ENERGIA.wl && Moduly.ENE_CIOS.v) Energia.znak(v, kryt); else Krag.trafienie(v, kryt);
        if (Moduly.CZASTKI.wl) Swiat.rozsyp(v, kryt, ziem);
    }
    public static void zabojstwo(AABB b) { if (Moduly.OKO.wl) Swiat.zabojstwo(b); }
    /** Zaczyna finisher; kat to kierunek od pokonanego do patrzącego. Zwraca, ile potrwa. */
    public static float finisher(double x, double y, double z, float kat) { return Finisher.wOknie(x, y, z, kat); }
    /** Ciało pokonanego, ustawione przez podgląd. Zwraca false, gdy nie ma go do czego brać. */
    public static void pokonany(net.minecraft.client.model.player.PlayerModel m, PoseStack p, net.minecraft.resources.Identifier skora, double x, double y, double z, double kx, double ky, double kz) {
        Cialo.Kopia k = Finisher.doZdjecia();
        if (k != null) Cialo.zModelu(k, m, p, skora, kx, ky, kz, (float) (x - kx), (float) (y - ky), (float) (z - kz), true);
    }
    public static void skok(double x, double y, double z, float kier) { if (Moduly.KREGI.wl) Krag.nowy(kier, x, y, z, 1); }
    public static void ladowanie(double x, double y, double z, float kier) { if (Moduly.KREGI.wl) Krag.nowy(kier, x, y, z, Moduly.KREGI_SILA.v ? 1.05f : 1); }
    /** Postać biegnie naładowana prądem. droga: ile przebiegła od poprzedniej klatki. */
    public static void prad(boolean wl, double droga, double x, double y, double z, float kier) {
        boolean nowy = wl && !Energia.pelny;
        Energia.pelny = wl;
        if (!wl || !Moduly.ENE_ODCISK.v) return;
        if (nowy) { Energia.droga = 0; Energia.odcisk(x, y, z, kier, 1.25f); return; }
        Energia.droga += droga;
        if (Energia.droga > Moduly.ENE_CO.f()) { Energia.droga = 0; Energia.odcisk(x, y, z, kier, 1); }
    }

    // ------------------------------------------------------------------ klatka
    /** Światła: smuga, kręgi, błyski, iskry i wszystko, co lata. bieg: położenie i ruch biegnącego albo null. */
    public static void noc(boolean n) { Powietrze.nocWOknie = n; }
    public static void swiatla(Matrix4f widok, double x, double y, double z, Quaternionf obrot, long n, long t, float dt, double[] bieg, Vec3 cel, float szer) {
        if (pl.licho.Potoki.SWIATLO.zle) return;
        Blask.zacznij(x, y, z, obrot, n);
        if (bieg != null) {
            boolean pedzi = Math.hypot(bieg[3], bieg[5]) > .2;
            Skora.rysuj(widok, t, pedzi);
            if (ZGry.jestAura()) ZGry.aura(bieg[0], bieg[1], bieg[2], bieg[3], bieg[5], 1.8f, dt);
            if (Aura.jest()) Aura.dodaj(bieg[0], bieg[1], bieg[2], bieg[3], bieg[5], dt, false);
            if (Ozdoby.jest()) Ozdoby.dodaj(bieg[0], bieg[1], bieg[2], bieg[3], bieg[4], bieg[5], (float) bieg[6], pedzi, bieg[1] <= .001, dt, false);
        }
        Finisher.rysuj(widok, t, dt);
        Krag.dodaj(t, 1);
        if (cel != null && Moduly.ZNACZNIK.wl && Moduly.ZNACZNIK_STYL.v == 0) { float zost = Moduly.ZNACZNIK_CZAS.f() * 1000 - (t - pl.licho.Walka.czasTrafienia); if (zost > 0) Krag.cel(cel, szer, t, zost); }
        Energia.dodaj(t);
        if (Moduly.WYSOKO.wl) Powietrze.wysoko(null);
        if (Moduly.POWIETRZE.wl) Powietrze.blisko(null);
        if (bieg != null && (Moduly.SLAD.wl || Energia.smuga())) Smuga.dodaj(bieg[0], bieg[1], bieg[2], bieg[3], bieg[4], bieg[5], true, t, false); else Smuga.wyczysc();
        if (Swiat.patrza()) Swiat.slepia(t);
        Iskry.dodaj(dt); ZGry.dodaj(dt);
        Blask.wyslij(widok);
        Pogoda.wOknie(widok, x, y, z, n, dt);
    }

    /** Rzeczy z kwadratów i linii: hitbox, znacznik, ślepia, cząstki i oko. */
    public static void ksztalty(MultiBufferSource.BufferSource c, PoseStack p, double x, double y, double z, Quaternionf obrot, long t, float dt, Vec3 cel, float szer, float wys, int hitbox, double[][] slepia, long start) {
        Pedzel P = Swiat.P;
        P.kamera(obrot, x, y, z);
        P.p = p.last(); P.q = c.getBuffer(Pedzel.WYPELNIENIE);
        float gr = Moduly.HIT_GRUB.f(), r = szer / 2;
        int k = hitbox == 2 && Moduly.HIT_CEL_WL.v ? Moduly.HIT_CEL.kolor() : Moduly.HIT_KOL.kolor(), styl = Moduly.HIT_STYL.v;
        if (hitbox > 0 && Moduly.HIT_WYP.v > 0) Swiat.box(P.x(cel.x - r), P.y(cel.y), P.z(cel.z - r), P.x(cel.x + r), P.y(cel.y + wys), P.z(cel.z + r), k, gr, styl, false);
        if (cel != null && Moduly.ZNACZNIK.wl && Moduly.ZNACZNIK_STYL.v > 0) Swiat.znacznik(cel, wys, szer, t);
        if (Moduly.SLEPIA.wl && slepia != null) { Swiat.oczyWOknie(slepia, t, start); }
        Swiat.czastki(dt);
        if (Moduly.OKO.wl) Swiat.oczy(t);
        if (hitbox > 0) {
            P.l = c.getBuffer(RenderTypes.linesTranslucent());
            Swiat.box(P.x(cel.x - r), P.y(cel.y), P.z(cel.z - r), P.x(cel.x + r), P.y(cel.y + wys), P.z(cel.z + r), k, gr, styl, true);
            float oko = P.y(cel.y + wys * .9f);
            if (Moduly.HIT_OCZY.v) P.podstawa(P.x(cel.x - r), oko, P.z(cel.z - r), P.x(cel.x + r), P.z(cel.z + r), 0xFFFF5A3C, gr);
            if (Moduly.HIT_WZROK.v) P.linia(P.x(cel.x), oko, P.z(cel.z), P.x(cel.x + .5), oko - .1f, P.z(cel.z + 1.9), 0xFF6FD0E8, gr);
        }
        P.q = P.l = null;
        c.endBatch();
    }
    public static void obrys(MultiBufferSource.BufferSource c, PoseStack p, double x, double y, double z, Quaternionf obrot, VoxelShape s, BlockPos b) {
        Pedzel P = Swiat.P;
        P.kamera(obrot, x, y, z); P.p = p.last();
        Swiat.obrys(c, s, b);
        c.endBatch();
    }

    // ------------------------------------------------------------------ niebo
    /** Prawdziwe niebo z ustawień. Zwraca false, dopóki nie jest policzone. */
    public static boolean niebo(Matrix4f widok) { return Niebo.podglad(widok); }
    public static int horyzont() { return Niebo.horyzontWOknie(); }
}
