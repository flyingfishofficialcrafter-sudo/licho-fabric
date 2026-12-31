package pl.licho.efekt;

import static pl.licho.efekt.Duszki.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import pl.licho.ust.Moduly;

/** Animacje zabójstwa i małe aury z gładkiego światła, ognia, dymu, piór i kryształów. Dzieją się tylko na ekranie gracza. */
public final class ZGry {
    public static final String[] ZABOJSTWA = {"Fajerwerki", "Feniks", "Ognisty wir", "Supernowa", "Rozpad w żar", "Zorza polarna", "Fala uderzeniowa", "Błędne ogniki", "Wybuch", "Wielkie serce", "Kryształy", "Anielskie pióra", "Zaćmienie", "Kwiat lotosu", "Bliźniacze komety"};
    public static final String[] AURY = {"Błędne ogniki", "Płomyki", "Runy", "Gwiezdny pył", "Iskierki", "Płatki wiśni", "Śnieżynki", "Nuty", "Serca", "Iskry prądu", "Świetliki", "Złoty pył", "Liście", "Bańki", "Pióra", "Żar", "Światełka w moim kolorze"};
    public static final String[] KSZTALTY = {"Krąg u stóp", "Spirala", "Wokół pasa", "Nad głową", "Za butami"};
    /** Numer pierwszego z tych efektów na liście finisherów. Pod 11 jest „Za każdym razem inna”. */
    public static final int OD = 12;
    /** Najładniejsza chwila każdego pokazu, na zdjęcie w menu. */
    public static final float[] CHWILA = {1.05f, 1.15f, .95f, .72f, .5f, 1, .62f, 1.1f, .42f, 1.2f, .85f, 1.05f, .82f, .95f, .72f};
    private static final int BIALY = 0xFFFFFF;

    private static final class Pokaz { int styl = -1, id, zi; double x, y, z; float t, przed, h, w, R, kat, zapas; boolean okno, bez,classic; LivingEntityRenderState stan; }
    private static Pokaz[] P = {new Pokaz(), new Pokaz(), new Pokaz(), new Pokaz()};
    private static int nr;
    private static float faza, zostalo;
    private static int ktora;
    // pokaz, który właśnie się rysuje
    private static Pokaz p;
    private static float t, R, H, dt;
    private ZGry() { }

    private static float los() { return Iskry.los(); }
    private static float los(float a, float b) { return a + (b - a) * Iskry.los(); }
    static boolean jest() { if (Duszki.jest()) return true; for (Pokaz q : P) if (q.styl >= 0) return true; return false; }
    static void wyczysc() { for (Pokaz q : P) { q.styl = -1; q.stan = null; } Duszki.wyczysc(); }

    static void pokaz(int styl, LivingEntity e) {
        var d = e.getDimensions(net.minecraft.world.entity.Pose.STANDING); Pokaz q = poczatek(styl, e.getX(), e.getY(), e.getZ(), d.width(), d.height()); q.id = e.getId();
        var g = Minecraft.getInstance().player; if (g != null) q.kat = (float) Math.atan2(g.getZ() - e.getZ(), g.getX() - e.getX());
    }
    static float wOknie(int styl, double x, double y, double z, float kat) { Pokaz q = poczatek(styl, x, y, z, .6f, 1.8f); q.okno = true; q.kat = kat; return 2.7f; }
    private static Pokaz poczatek(int styl, double x, double y, double z, float w, float h) {
        Pokaz q = P[nr++ & 3]; q.classic=Moduly.FIN_KLASYCZNE.v; q.styl = styl; q.id = -1; q.zi = (int) (los() * 1000); q.x = x; q.y = y; q.z = z; q.t = 0; q.przed = -1; q.w = Math.max(.3f, w); q.h = Math.max(.4f, h); q.R = Mth.clamp(q.h / 1.8f, .55f, 1.9f) * Moduly.FIN_MC_ROZM.f() / 100; q.kat = 0; q.zapas = 0; q.okno = q.bez = false; q.stan = null; return q;
    }
    /** Pokonany stoi prosto, dopóki pokaz go nie zabierze. */
    static void opis(LivingEntity e, LivingEntityRenderState s) { for (Pokaz q : P) if (q.styl >= 0 && q.id == e.getId() && e.isDeadOrDying()) { s.deathTime = 0; s.hasRedOverlay = false; q.stan = s; return; } }
    static boolean schowany(Object s) { for (Pokaz q : P) if (q.styl >= 0 && q.stan == s && q.bez) return true; return false; }
    static boolean bezDymu(LivingEntity e) { for (Pokaz q : P) if (q.styl >= 0 && q.id == e.getId()) return true; return false; }

    // ------------------------------------------------------------------ narzędzia pokazu
    /** True dokładnie raz, gdy pokaz mija tę chwilę. */
    private static boolean raz(float sek) { return p.przed < sek && t >= sek; }
    /** Ile sztuk wypuścić w tej klatce, gdy między a i b ma lecieć tyle na sekundę. */
    private static int leci(float a, float b, float naSek) { if (t < a || t > b) return 0; p.zapas += dt * naSek * Moduly.FIN_MC_ILE.f() / 100; int n = (int) p.zapas; p.zapas -= n; return n; }
    private static int ile(int n) { return Math.max(1, Math.round(n * Moduly.FIN_MC_ILE.f() / 100)); }
    private static D nowa(int co, float x, float y, float z, float vx, float vy, float vz, float zyje, float roz, int k) { return Duszki.nowy(co, p.x + x * R, p.y + y * R, p.z + z * R, vx * R, vy * R, vz * R, zyje, roz * R, k); }
    private static void dzwiek(String n, float glos, float wys) {
        float g = glos * Moduly.FIN_MC_GLOS.f() / 100; var s = Minecraft.getInstance().level;
        if (g > 0 && !p.okno && s != null) s.playLocalSound(p.x, p.y, p.z, SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(n)), SoundSource.PLAYERS, g, wys * los(.97f, 1.03f), false);
    }
    private static double X(float u, float v) { return p.x + (u * -Mth.sin(p.kat) + v * Mth.cos(p.kat)) * R; }
    private static double Y(float y) { return p.y + y * R; }
    private static double Z(float u, float v) { return p.z + (u * Mth.cos(p.kat) + v * Mth.sin(p.kat)) * R; }
    private static float bx, by, bz;
    /** Losowe miejsce w ciele: głowa, tułów, ręce i nogi postaci albo bryła zwierzęcia. */
    private static void cialo() {
        float u, y, v, s = p.h / 1.8f;
        if (p.w / p.h > .45f) { u = los(-.5f, .5f) * p.w; y = los(.1f, 1) * p.h; v = los(-.5f, .5f) * p.w; }
        else { float q = los(); boolean b = los() < .5f; if (q < .17f) { u = los(-.23f, .23f); y = los(1.4f, 1.86f); v = los(-.23f, .23f); } else if (q < .5f) { u = los(-.24f, .24f); y = los(.7f, 1.4f); v = los(-.12f, .12f); } else if (q < .72f) { u = (b ? 1 : -1) * los(.24f, .47f); y = los(.7f, 1.4f); v = los(-.12f, .12f); } else { u = los(-.23f, .23f); y = los(0, .7f); v = los(-.12f, .12f); } u *= s; y *= s; v *= s; }
        bx = u * -Mth.sin(p.kat) + v * Mth.cos(p.kat); by = y; bz = u * Mth.cos(p.kat) + v * Mth.sin(p.kat);
    }
    /** Ciało zamienia się w świecący pył, który najpierw trzyma jego kształt. */
    private static void pyl(int n, int k, int k2, float roz, float zyje, java.util.function.Consumer<D> co) { for (int i = ile(n); i > 0; i--) { cialo(); D d = Duszki.nowy(BLASK, p.x + bx, p.y + by, p.z + bz, 0, 0, 0, zyje * los(.65f, 1.25f), roz * R * los(.6f, 1.35f), k).do_(k2).wejscie(.03f); co.accept(d); } }
    /** Rozrzuca równo we wszystkie strony od punktu. */
    private static void rozlot(int co, int n, float u, float y, float sila, float gora, float zyje, float roz, int k, int k2, java.util.function.Consumer<D> jak) {
        n = ile(n); float ob = los() * 6;
        for (int i = 0; i < n; i++) { float b = 1 - (i + .5f) * 2 / n, c = Mth.sqrt(1 - b * b), a = i * 2.39996f + ob, s = sila * los(.72f, 1.08f); D d = Duszki.nowy(co, X(u, 0), Y(y), Z(u, 0), Mth.cos(a) * c * s * R, (b * s + gora) * R, Mth.sin(a) * c * s * R, zyje * los(.7f, 1.15f), roz * R * los(.75f, 1.2f), k).do_(k2); jak.accept(d); }
    }
    private static void blysk(float u, float y, float roz, float zyje, int k) { Duszki.nowy(BLASK, X(u, 0), Y(y), Z(u, 0), 0, 0, 0, zyje, roz * R, k).urosnie(1.35f).wejscie(.015f).ogon(0, .5f).moc(.8f); }
    private static void naZiemi(float promien, float u, float grub, int k, int k2, float moc) { Duszki.krag(p.x, p.y + .04, p.z, promien * R, 0, 0, 0, 0, promien * R, u, grub, k, k2, moc); }
    /** Para skrzydeł z prawdziwych piór. rozp 0 złożone, 1 rozłożone. */
    private static void skrzydla(float y, float wielk, float rozp, float klap, int k, int k2, float moc, float swieci) {
        for (int w = 0; w < 2; w++) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 11; i++) {
            float q = i / 10f, r = .35f + .65f * rozp, u = (.07f + .66f * q * r) * wielk, h = (.32f * Mth.sin(q * 2.3f) * r + klap * q * .5f) * wielk, kat = Mth.lerp(rozp, -1.5f, Mth.lerp(q * q, -1.42f, .5f)) + klap * .55f * q, dl = (w == 0 ? .5f + .72f * Mth.sin(q * 1.7f + .25f) : .3f + .3f * Mth.sin(q * 2 + .2f)) * wielk, sz = dl * (w == 0 ? .62f : .9f), c = Mth.cos(kat) * s, v = -.22f * q * q * wielk - .03f + w * .03f;
            float ax = -Mth.sin(p.kat), az = Mth.cos(p.kat), sn = Mth.sin(kat);
            Duszki.pioro(PIORO + (i & 1), X(u * s, v), Y(y + h), Z(u * s, v), ax * c * dl * R, sn * dl * R, az * c * dl * R, ax * sn * sz * R, -c * sz * R, az * sn * sz * R, w == 0 ? k : k2, moc, swieci);
        }
    }
    private static float od(float a, float b) { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }

    // ------------------------------------------------------------------ klatka
    private static final String[] SOUNDS={"entity.firework_rocket.launch","entity.blaze.shoot","item.firecharge.use","block.beacon.power_select","block.fire.extinguish","block.amethyst_block.chime","item.mace.smash_ground_heavy","particle.soul_escape","entity.generic.explode","block.amethyst_block.chime","block.amethyst_cluster.place","block.amethyst_block.resonate","block.beacon.deactivate","block.amethyst_block.chime","entity.player.attack.sweep"};
    static boolean reusable() {
        if (Duszki.jest()) return false;
        for(Pokaz q:P) if(q.styl>=0 && (q.classic||q.okno||q.przed<0))return false;
        return true;
    }
    static void dodaj(float d) {
        dt = d;
        for (Pokaz q : P) {
            if (q.styl < 0) continue;
            p = q; t = q.t += d; R = q.R; H = q.h / R;
            if(q.classic) scena();
            else {
                if(raz(.08f)) dzwiek(SOUNDS[q.styl],.72f,1.07f);
                q.bez=t>=.34f;
                Finale.draw(q.styl+OD,q.x,q.y,q.z,R,q.kat,t/2.35f,q.zi,0,0);
            }
            q.przed = t;
            if (t > 2.6f) { q.styl = -1; q.stan = null; }
        }
        Duszki.dodaj(d);
    }

    private static void zacmienie() {
        float w = od(.05f, .50f) * (1 - od(1.12f, 1.48f)), y = .52f * H + .35f * od(0, 1.35f);
        if (raz(.04f)) dzwiek("block.beacon.deactivate", .56f, .85f);
        if (raz(.24f)) {
            p.bez = true;
            pyl(74, 0xFFD890, 0xC84271, .06f, .62f, d -> {
                d.vx = -bx * 2; d.vz = -bz * 2; d.vy = (.55f * p.h - by) * 2;
            });
        }
        if (w > 0) {
            naZiemi(1.9f, .55f * w, .15f, 0xFFB343, 0x9F2869, w * .72f);
            Duszki.zacmienie(p.x, Y(y), p.z, 3.25f * R * w, t / 1.5f, w);
            for (int i = leci(.16f, 1.1f, 44); i > 0; i--) {
                float a = los() * Mth.TWO_PI, h = los(.82f, 1.45f);
                Duszki.nowy(ISKRA, X(h * Mth.cos(a), -.1f), Y(y + h * Mth.sin(a)), Z(h * Mth.cos(a), -.1f),
                    0, .2f, 0, .38f, .17f * R, 0xFFF0B7).do_(0xFF7248).mruga(12);
            }
        }
        if (raz(1.4f)) {
            dzwiek("block.amethyst_block.resonate", .72f, .75f);
            rozlot(SMUGA, 42, 0, y, 3.6f, .5f, .74f, .08f, 0xFFDD86, 0xF44469, d -> d.ogon(.13f, .65f).ciezar(3, 1.6f));
        }
    }

    private static void lotos() {
        float m = od(.02f, .34f) * (1 - od(1.15f, 1.64f));
        if (raz(.06f)) dzwiek("block.amethyst_cluster.place", .55f, 1.3f);
        if (raz(.32f)) {
            p.bez = true;
            pyl(72, 0xFFE6FA, 0xF754AC, .06f, .85f, d -> { d.vy = .7f; d.wir(.35f); });
        }
        if (m > 0) {
            naZiemi(2.2f, .66f * od(0, .86f), .1f, 0x81FFEF, 0x257ED3, m * .65f);
            // Dwa okółki, każdy płatek rozwija się od łodygi do czubka.
            for (int j = 0; j < 16; j++) {
                float otw = od(.06f + (j % 4) * .045f, .76f + (j % 4) * .06f);
                float a = j * Mth.PI / 4 + (j < 8 ? 0 : Mth.PI / 8) + .38f * t;
                float szer = otw * (j < 8 ? 1.34f : .76f);
                float h = (j < 8 ? 1.02f : 1.66f) * otw;
                for (int bok = -1; bok <= 1; bok += 2) {
                    for (int i = 0; i < 16; i++) {
                        float u = i / 15f, v = szer * u, b = .29f * Mth.sin(u * Mth.PI) * bok * otw;
                        Duszki.punkt(i, p.x + (Mth.cos(a) * v - Mth.sin(a) * b) * R,
                            Y(.065f + h * u * u), p.z + (Mth.sin(a) * v + Mth.cos(a) * b) * R);
                    }
                    Duszki.wstega(16, .025f * R, .083f * R, 0xFFDFEB, j < 8 ? 0xE635A7 : 0x975CFF, m, .27f);
                }
            }
            Duszki.kula(p.x, Y(.63f), p.z, 2.3f * R, 0xF657BA, .68f * m, .26f);
        }
        if (raz(1.12f)) {
            dzwiek("block.amethyst_block.chime", .78f, 1.25f);
            rozlot(PLATEK, 38, 0, .78f, 1.9f, 1.6f, 1.45f, .22f, 0xFFF4FA, 0xEE70B2, d -> {
                d.kat = los(0, 6); d.vkat = los(-4, 4); d.ciezar(3, 1).lata();
            });
        }
    }

    private static void komety() {
        float y = H * .58f;
        if (raz(.03f)) { p.bez = true; dzwiek("entity.player.attack.sweep", .68f, .72f); }
        if (t <= 1.14f) for (int s = -1; s <= 1; s += 2) {
            int k = s == 1 ? 0x45E8FF : 0xFF8250;
            float m = od(0, .22f) * (1 - od(.94f, 1.14f));
            for (int i = 0; i < 32; i++) {
                float u = Mth.clamp((t - (31 - i) * .016f) / 1.02f, 0, 1);
                float a = u * 7.8f, rad = 1.34f * Mth.sin(Mth.PI * u);
                float b = s * rad * Mth.cos(a), v = s * rad * Mth.sin(a);
                double x = X(b, v), z = Z(b, v), h = Y(.13f + u * (y - .13f) + 1.45f * Mth.sin(Mth.PI * u));
                Duszki.punkt(i, x, h, z);
                if (i == 31) Duszki.kula(x, h, z, .83f * R, k, m, 1);
            }
            Duszki.wstega(32, .012f * R, .19f * R, k, s == 1 ? 0x3934FD : 0xEE1965, m, .8f);
        }
        if (raz(.99f)) {
            dzwiek("entity.firework_rocket.blast", .76f, 1.3f);
            blysk(0, y, 2.4f, .25f, 0xFFEECE);
            for (int k : new int[]{0x62EEFF, 0xFF8962})
                rozlot(SMUGA, 32, 0, y, 4, .45f, 1, .1f, 0xFFFAE5, k, d -> d.ogon(.18f, .55f).ciezar(2.2f, 1.6f));
        }
        if (t >= 1 && t < 1.62f) naZiemi(2.4f, .9f * od(1, 1.62f), .15f, BIALY, 0x7FEFFF, 1 - od(1, 1.62f));
    }

    private static void scena() {
        float v = p.kat;
        switch (p.styl) {
            case 0 -> { // rakieta i trzy kwiaty na niebie
                if (raz(.01f)) { dzwiek("entity.firework_rocket.launch", 1, 1); blysk(0, .6f * H, 2.2f, .3f, 0xFFC45A); pyl(150, 0xFFE9A8, 0xFF7A2A, .07f, .8f, d -> { d.vy = los(.6f, 2.4f); d.wir(.7f).ciezar(0, 1); }); p.bez = true; nowa(SMUGA, 0, .5f, 0, 0, 5.6f, 0, .46f, .16f, 0xFFF0C0).do_(0xFF8A2A).ogon(.3f, 1); }
                for (int i = leci(0, .44f, 170); i > 0; i--) nowa(BLASK, los(-.03f, .03f), .5f + t * 5.6f - los(0, .1f), los(-.03f, .03f), los(-.3f, .3f), los(-1.2f, -.2f), los(-.3f, .3f), los(.3f, .7f), .07f, 0xFFD98A).do_(0xFF5A1A).ciezar(1, 1);
                for (int i = 0; i < 3; i++) if (raz(.46f + i * .24f)) {
                    float u = new float[] {0, -1.15f, 1.1f}[i], y = new float[] {2.75f, 2.2f, 2.35f}[i]; int k = new int[] {0xFFD04A, 0x4AC8FF, 0xFF4FA0}[i], k2 = new int[] {0xFF5A14, 0x3A4CFF, 0x9A2AFF}[i];
                    dzwiek(i == 0 ? "entity.firework_rocket.large_blast" : "entity.firework_rocket.blast", 1, 1 + i * .1f); blysk(u, y, i == 0 ? 3 : 2.3f, .28f, k);
                    rozlot(SMUGA, i == 0 ? 110 : 72, u, y, i == 0 ? 4.6f : 3.6f, .3f, 1.25f, .11f, k, k2, d -> d.ciezar(1.5f, 2.3f).ogon(.2f, .45f)); rozlot(SMUGA, 34, u, y, 2.2f, .3f, 1, .09f, 0xFFF0D8, k, d -> d.ciezar(1.5f, 2.3f).ogon(.18f, .45f)); rozlot(ISKRA, 34, u, y, i == 0 ? 3.6f : 2.8f, -.1f, 1.5f, .3f, 0xFFF4D8, k, d -> d.ciezar(.9f, 2.2f).mruga(26).od(.25f));
                    if (i == 2) dzwiek("entity.firework_rocket.twinkle", .8f, 1);
                }
            }
            case 1 -> { // z ognia podnosi się feniks
                if (raz(.01f)) dzwiek("item.firecharge.use", .8f, .8f);
                for (int i = leci(0, .55f, 60); i > 0; i--) { float a = los() * Mth.TWO_PI, r = los(.05f, .42f); nowa(OGIEN, Mth.cos(a) * r, los(.1f, 1.1f) * H, Mth.sin(a) * r, 0, 1.1f, 0, los(.35f, .55f), los(.6f, 1), 0xFF7A14).do_(0xB01404).moc(.75f); }
                if (raz(.32f)) { p.bez = true; dzwiek("entity.blaze.shoot", .7f, .7f); blysk(0, .6f * H, 3.2f, .35f, 0xFF8A2A); pyl(190, 0xFFC860, 0xC02A08, .06f, 1, d -> { d.vy = los(.3f, 1.8f); d.wir(1).ciezar(-.6f, 1); }); }
                if (t > .32f && t < 2.05f) {
                    float s = t - .32f, w = od(.32f, .72f), y = .75f + 1.75f * od(.3f, 1.7f), kl = Mth.sin(s * 8.4f) * .75f, m = 1 - od(1.7f, 2.05f);
                    Duszki.kula(X(0, -.1f), Y(y + .1f), Z(0, -.1f), 3.1f * R, 0xFF5A14, .5f * m, 0); skrzydla(y, 1.25f * (.5f + .5f * w), w, kl, 0xFF7A1C, 0xFFC24A, .95f * m, .8f);
                    for (int j = -1; j <= 1; j++) { for (int i = 0; i < 10; i++) { float q = 1 - i / 9f; Duszki.punkt(i, X(j * .17f * q + .07f * Mth.sin(s * 7 - q * 4 + j) * q, 0), Y(y - .05f - q * 1.15f), Z(j * .17f * q + .07f * Mth.sin(s * 7 - q * 4 + j) * q, 0)); } Duszki.wstega(10, .03f * R, .13f * R, 0xFFC050, 0xE02A08, .9f * m, .8f); }
                    Duszki.kula(X(0, 0), Y(y + .08f), Z(0, 0), .75f * R, 0xFFB040, m, .8f); Duszki.kula(X(0, .04f), Y(y + .42f), Z(0, .04f), .42f * R, 0xFFD070, m, 1); for (int j = -1; j <= 1; j++) { for (int i = 0; i < 6; i++) { float q = 1 - i / 5f; Duszki.punkt(i, X(j * .13f * q, 0), Y(y + .46f + q * (.34f - .05f * j * j)), Z(j * .13f * q, 0)); } Duszki.wstega(6, .012f * R, .05f * R, 0xFFE08A, 0xFF5A14, m, .9f); }
                    for (int i = leci(.4f, 1.9f, 120); i > 0; i--) { float q = los(-1, 1), a = Math.abs(q); D d = nowa(los() < .3f ? OGIEN : BLASK, -Mth.sin(v) * q * 1.3f * w, y + .3f * Mth.sin(a * 2.3f) + kl * a * .6f - los(0, .4f), Mth.cos(v) * q * 1.3f * w, 0, -.35f, 0, los(.4f, .9f), .05f, 0xFFB84A).do_(0xD02A06).wir(.6f); if (d.co == OGIEN) { d.roz = d.roz2 = .5f * R; d.zyje *= .6f; d.moc = .6f; d.kol = 0xFF7A14; } }
                }
                if (raz(1.75f)) { blysk(0, 2.5f, 2.6f, .4f, 0xFF9A3A); rozlot(SMUGA, 60, 0, 2.5f, 3.2f, .4f, .9f, .06f, 0xFFD070, 0xFF3A0A, d -> d.ciezar(2, 2).ogon(.16f, .45f)); }
            }
            case 2 -> { // trąba z ognia wciąga i spala
                if (raz(.01f)) { dzwiek("item.firecharge.use", 1, .7f); dzwiek("entity.blaze.burn", .8f, .6f); }
                float m = od(0, .25f) * (1 - od(1.45f, 1.8f));
                Duszki.kula(p.x, Y(.9f), p.z, 3.6f * R, 0xFF4A0C, .3f * m, 0); naZiemi(1.5f, .55f + .06f * Mth.sin(t * 13), .5f, 0xFF7A1E, 0xB01A04, .8f * m);
                for (int i = leci(0, 1.45f, 130); i > 0; i--) { D d = nowa(OGIEN, 0, .22f, 0, 0, los(1.7f, 2.5f), 0, los(.75f, 1.1f), los(.5f, .72f), 0xFF7010).do_(0xA81004).moc(.5f).urosnie(1.7f).wokol(p.x, p.z, los(.12f, .34f) * R, los() * Mth.TWO_PI, 8.5f, .52f * R); d.wej = .1f; }
                for (int i = leci(.1f, 1.6f, 75); i > 0; i--) nowa(SMUGA, 0, los(0, .4f), 0, 0, los(1.6f, 2.8f), 0, los(.7f, 1.15f), .06f, 0xFFD27A).do_(0xFF3A08).ogon(.13f, 1).wokol(p.x, p.z, los(.3f, .6f) * R, los() * Mth.TWO_PI, 9, .55f * R);
                for (int i = leci(.5f, 1.6f, 14); i > 0; i--) nowa(DYM, 0, 2, 0, 0, 1.1f, 0, 1.2f, 1, 0x3A3230).urosnie(1.8f).moc(.5f).wokol(p.x, p.z, .4f * R, los() * Mth.TWO_PI, 3, .4f * R);
                if (raz(.5f)) { p.bez = true; pyl(170, 0xFFC45A, 0xB01A04, .06f, .9f, d -> { d.vy = los(1.2f, 2.6f); d.wir(.8f); d.wokol(p.x, p.z, Mth.sqrt(bx * bx + bz * bz), (float) Math.atan2(bz, bx), 7, .25f * R); }); }
            }
            case 3 -> { // światło zapada się w punkt i wybucha gwiazdą
                float y = .55f * H;
                if (raz(.01f)) dzwiek("block.beacon.power_select", .7f, 1.5f);
                for (int i = leci(0, .36f, 210); i > 0; i--) { float a = los() * Mth.TWO_PI, b = los(-1, 1), c = Mth.sqrt(1 - b * b), r = los(1.3f, 2.2f), z = .3f; nowa(SMUGA, Mth.cos(a) * c * r, y + b * r, Mth.sin(a) * c * r, -Mth.cos(a) * c * r / z, -b * r / z, -Mth.sin(a) * c * r / z, z, .07f, 0xBFD8FF).do_(0x7A4CFF).ogon(.12f, 1); }
                if (t < .46f) Duszki.kula(p.x, Y(y), p.z, (.3f + 2 * od(0, .44f)) * R, 0xA08CFF, od(0, .3f), 1);
                if (raz(.4f)) p.bez = true;
                if (raz(.44f)) {
                    dzwiek("entity.generic.explode", .4f, 1.5f); dzwiek("entity.firework_rocket.large_blast", .8f, .7f); blysk(0, y, 7, .45f, 0xC8B8FF);
                    int[] k = {0x7A3CFF, 0xFF3F9E, 0x2A9CFF, 0xB04CFF}; for (int i = ile(26); i > 0; i--) { float a = los() * Mth.TWO_PI, b = los(-.8f, .8f), c = Mth.sqrt(1 - b * b), s = los(1, 3.6f); D d = nowa(DYM, 0, y, 0, Mth.cos(a) * c * s, b * s, Mth.sin(a) * c * s, los(1.2f, 1.9f), los(.7f, 1.2f), k[i & 3]).urosnie(1.9f).swieci(.7f).moc(.5f).ciezar(0, 2.6f); d.kat = los() * 6; d.vkat = los(-.5f, .5f); }
                    rozlot(SMUGA, 110, 0, y, 7, 0, .8f, .07f, BIALY, 0x8A5CFF, d -> d.ciezar(0, 2.6f).ogon(.14f, .45f)); rozlot(ISKRA, 70, 0, y, 3.4f, 0, 1.9f, .28f, 0xE8E0FF, 0xFF8AD0, d -> d.ciezar(0, 2.2f).mruga(20));
                }
                if (t > .44f && t < 1.5f) {
                    float s = (t - .44f) / 1.06f, m = (1 - s) * (1 - s), g = 1 - (1 - s) * (1 - s) * (1 - s); if (s < .5f) Duszki.obraz(ISKRA, p.x, Y(y), p.z, 9 * R * (1 - s * 1.6f), .35f, 0xE8E0FF, 1 - s * 2, 1);
                    for (int i = 0; i < 2; i++) { float a = v + (i == 0 ? .5f : -.7f), q = i == 0 ? .3f : 1.1f, r = (i == 0 ? 3 : 2.4f) * R; Duszki.krag(p.x, Y(y), p.z, Mth.cos(a) * r, 0, Mth.sin(a) * r, -Mth.sin(a) * Mth.cos(q) * r, Mth.sin(q) * r, Mth.cos(a) * Mth.cos(q) * r, .05f + g * .9f, .16f, i == 0 ? 0xBFD0FF : 0xFFB0E0, i == 0 ? 0x5A3CFF : 0xC02AA0, m); }
                }
            }
            case 4 -> { // ciało rozwiewa się w żar od głowy w dół
                if (raz(.02f)) { dzwiek("block.fire.extinguish", .5f, .7f); dzwiek("item.firecharge.use", .5f, .6f); }
                if (raz(.1f)) {
                    p.bez = true; float wx = -Mth.sin(v) * R, wz = Mth.cos(v) * R; blysk(0, .6f * H, 2.4f, .4f, 0xFF6A1E);
                    pyl(620, 0xFF9A3A, 0x7A1204, .062f, .95f, d -> { d.vx = wx * los(.5f, 1.6f); d.vz = wz * los(.5f, 1.6f); d.vy = los(.1f, .9f); d.wir(1.5f).ciezar(-.7f, .7f).czeka(.08f + (1 - by / p.h) * .75f + los(0, .12f)); d.mruga = los() < .4f ? 14 : 0; });
                    pyl(46, 0x4A4240, 0x4A4240, .3f, 1.1f, d -> { d.co = DYM; d.kol2 = 0xFF5A14; d.swieci = 0; d.vx = wx * los(.6f, 1.3f); d.vz = wz * los(.6f, 1.3f); d.vy = .4f; d.urosnie(2).moc(.5f).wir(.6f).czeka(.1f + (1 - by / p.h) * .75f); });
                }
                float l = H * (1 - Mth.clamp((t - .2f) / .75f, 0, 1)); for (int i = leci(.12f, .95f, 70); i > 0; i--) nowa(OGIEN, los(-.3f, .3f), l + los(-.1f, .15f), los(-.3f, .3f), -Mth.sin(v) * .7f, .7f, Mth.cos(v) * .7f, los(.25f, .45f), los(.3f, .55f), 0xFF7A18).do_(0xA81204).moc(.7f);
                if (t < 1.1f) Duszki.kula(p.x, Y(l), p.z, 1.7f * R, 0xFF5A14, .5f * od(.05f, .2f) * (1 - od(.85f, 1.1f)), 0);
            }
            case 5 -> { // zasłony zorzy tańczą wokół, a ciało odpływa w światło
                float m = od(0, .45f) * (1 - od(1.75f, 2.35f)); if (raz(.01f)) dzwiek("block.amethyst_block.chime", 1, .6f); if (raz(.5f)) dzwiek("block.amethyst_block.resonate", 1, .8f);
                Duszki.kula(p.x, Y(.8f), p.z, 4 * R, 0x1FD08A, .28f * m, 0);
                for (int j = 0; j < 3; j++) { float r = (.75f + j * .38f) * R, a0 = t * (j == 1 ? -.9f : .7f) + j * 2.1f, wys = (2.3f + j * .35f) * od(j * .1f, .6f + j * .1f) * R; for (int i = 0; i < 18; i++) { float u0 = i / 18f, u1 = (i + 1) / 18f, a = a0 + u0 * 4.4f, b = a0 + u1 * 4.4f, ra = r * (1 + .16f * Mth.sin(u0 * 14 + t * 3 + j)), rb = r * (1 + .16f * Mth.sin(u1 * 14 + t * 3 + j)), kr = Math.min(1, Math.min(u0 + .03f, 1 - u0) * 5); Duszki.zorza(p.x + Mth.cos(a) * ra, p.z + Mth.sin(a) * ra, p.x + Mth.cos(b) * rb, p.z + Mth.sin(b) * rb, p.y + .03 + .12f * R * Mth.sin(u0 * 9 + t * 2), wys, u0, u1, p.zi + j * 60, t * .16f + j * .2f, j == 1 ? 0x2AE8C8 : 0x38F28A, j == 2 ? 0xFF4AB8 : 0x8A4CFF, .72f * m * kr, .72f * m * Math.min(1, Math.min(u1 + .03f, 1 - u1) * 5)); } }
                if (raz(.45f)) { p.bez = true; blysk(0, .6f * H, 2.4f, .5f, 0x2AC07A); pyl(330, 0xA8FFD8, 0x8A5CFF, .06f, 1.5f, d -> { d.vy = los(.2f, 1.3f); d.wir(.55f).ciezar(-.5f, .8f).czeka(by / p.h * .3f); d.mruga = los() < .4f ? 11 : 0; }); }
                for (int i = leci(.1f, 1.7f, 26); i > 0; i--) nowa(ISKRA, los(-1.2f, 1.2f), los(.1f, 2.2f), los(-1.2f, 1.2f), 0, .25f, 0, los(.6f, 1.1f), los(.14f, .3f), 0xD8FFF0).do_(0xC8A0FF);
            }
            case 6 -> { // jedno uderzenie: krąg po ziemi, kurz i świetlna kopuła
                float cx = Mth.cos(v), cz = Mth.sin(v), y = .5f * H;
                if (raz(.01f)) dzwiek("entity.warden.sonic_charge", .4f, 1.9f);
                if (t < .32f) { Duszki.kula(p.x, Y(y), p.z, (1.9f - 1.4f * od(0, .3f)) * R, 0x8AD8FF, od(0, .12f), 1); Duszki.kragPrzodem(p.x, Y(y), p.z, 1.7f * R, 1 - od(0, .3f) * .9f, .2f, 0xD8F4FF, 0x2A8CFF, od(0, .15f)); }
                if (raz(.32f)) {
                    p.bez = true; dzwiek("entity.warden.sonic_boom", .4f, 1.25f); dzwiek("item.mace.smash_ground_heavy", 1, .9f); blysk(0, y, 5, .3f, 0xBFE8FF);
                    for (int i = ile(34), n = i; i > 0; i--) { float a = i * Mth.TWO_PI / n + los(-.08f, .08f), s = los(3.6f, 5.2f); D d = nowa(DYM, Mth.cos(a) * .3f, .22f, Mth.sin(a) * .3f, Mth.cos(a) * s, los(.1f, .5f), Mth.sin(a) * s, los(.9f, 1.5f), los(.5f, .8f), 0xB8AC98).urosnie(2).moc(.62f).ciezar(0, 2.7f).ziemia(p.y); d.kat = los() * 6; d.vkat = los(-1, 1); }
                    rozlot(SMUGA, 90, 0, y, 7.5f, .4f, .55f, .07f, BIALY, 0x3A9CFF, d -> d.ciezar(0, 2.4f).ogon(.13f, .45f));
                    pyl(280, 0xE0F6FF, 0x2A7CFF, .06f, .9f, d -> { float s = los(1.5f, 6.5f); d.vx = -cx * s + los(-1.2f, 1.2f); d.vz = -cz * s + los(-1.2f, 1.2f); d.vy = los(-.3f, 2.2f); d.ciezar(3, 1.9f).ziemia(p.y); if (los() < .5f) { d.co = SMUGA; d.ogon(.12f, 1); } });
                }
                if (t > .32f && t < 1.35f) { float s = (t - .32f) / 1.03f, g = 1 - (1 - s) * (1 - s) * (1 - s), m = (1 - s) * (1 - s); naZiemi(4, .03f + g * .93f, .14f, 0xE8F8FF, 0x2A8CFF, m); if (s > .12f) naZiemi(2.8f, g * .85f, .1f, 0xA8E0FF, 0x1A5CE0, m * .7f); Duszki.kragPrzodem(p.x, Y(y), p.z, 2.7f * R, .05f + g * .9f, .3f, 0xBFE8FF, 0x2A7CFF, m * .7f); }
            }
            case 7 -> { // ogniki z wstęgami wirują i łączą się w górze
                if (raz(.02f)) dzwiek("particle.soul_escape", 1.6f, .8f); if (raz(.6f)) dzwiek("particle.soul_escape", 1.4f, 1.1f);
                if (raz(.3f)) { p.bez = true; blysk(0, .55f * H, 2.6f, .5f, 0x4AC8FF); pyl(280, 0xC8F6FF, 0x2A5CFF, .055f, 1.1f, d -> { d.vy = los(.3f, 1.5f); d.wir(.7f).ciezar(-.5f, .9f); }); }
                float m = od(.05f, .3f) * (1 - od(1.72f, 1.8f));
                if (m > 0) for (int j = 0; j < 7; j++) {
                    int k = j % 3 == 0 ? 0x5AE8FF : j % 3 == 1 ? 0x5A9CFF : 0xA07AFF, k2 = j % 3 == 2 ? 0x5A1AC0 : 0x1A3CD0; double hx = 0, hy = 0, hz = 0;
                    for (int i = 0; i < 22; i++) { float s = Math.max(0, t - (1 - i / 21f) * .5f), q = s / 1.7f, a = j * .8976f + s * (4.6f + (j & 1) * .9f), r = (.16f + .82f * Mth.sin(Math.min(1, q) * Mth.PI) * (.75f + .08f * j % .5f)) * R; hx = p.x + Mth.cos(a) * r; hy = Y(.15f + q * 2.1f + .16f * Mth.sin(s * 5 + j * 2) * (1 - q)); hz = p.z + Mth.sin(a) * r; Duszki.punkt(i, hx, hy, hz); }
                    Duszki.wstega(22, .02f * R, .13f * R, k, k2, .85f * m, .7f); Duszki.kula(hx, hy, hz, .85f * R, k, .75f * m, .9f); if (leci(0, 1.65f, 7) > 0) Duszki.nowy(BLASK, hx, hy, hz, 0, -.2f, 0, .7f, .07f * R, k).do_(k2).wir(.4f);
                }
                if (raz(1.72f)) { dzwiek("block.amethyst_block.chime", 1, 1.5f); blysk(0, 2.25f, 4, .5f, 0x7AD0FF); rozlot(SMUGA, 70, 0, 2.25f, 3.6f, .2f, .8f, .06f, 0xE8FCFF, 0x4A6CFF, d -> d.ciezar(.8f, 2.4f).ogon(.16f, .45f)); rozlot(ISKRA, 30, 0, 2.25f, 2.2f, .2f, 1.1f, .3f, 0xD8F4FF, 0x8A8CFF, d -> d.ciezar(.4f, 2).mruga(22)); }
            }
            case 8 -> { // prawdziwa kula ognia
                if (t < .14f) Duszki.kula(p.x, Y(.5f * H), p.z, (.6f + 2.4f * od(0, .13f)) * R, 0xFF9A3A, od(0, .1f), 1);
                if (raz(.12f)) {
                    p.bez = true; dzwiek("entity.generic.explode", .7f, 1); blysk(0, .5f * H, 7, .3f, 0xFFC070);
                    for (int i = ile(15); i > 0; i--) { float a = los() * Mth.TWO_PI, b = los(-.15f, 1), c = Mth.sqrt(1 - b * b), s = los(.8f, 3.4f); D d = nowa(WYBUCH, 0, .75f, 0, Mth.cos(a) * c * s, b * s, Mth.sin(a) * c * s, los(.75f, 1.25f), los(1, 1.6f), 0x4A4240).do_(0xFF6A14).urosnie(1.55f).ciezar(-.7f, 2.8f).wejscie(.02f).ziemia(p.y); d.kat = los() * 6; d.vkat = los(-.7f, .7f); }
                    for (int i = ile(9); i > 0; i--) { D d = nowa(DYM, los(-.6f, .6f), los(.6f, 1.5f), los(-.6f, .6f), los(-.5f, .5f), los(.6f, 1.2f), los(-.5f, .5f), los(1.3f, 2), los(1, 1.5f), 0x4C4644).urosnie(1.8f).moc(.6f).wejscie(.4f).od(.25f); d.kat = los() * 6; d.vkat = los(-.4f, .4f); }
                    rozlot(SMUGA, 95, 0, .7f, 7, 1.6f, 1, .065f, 0xFFE0A0, 0xFF4A0A, d -> d.ciezar(9, .8f).ogon(.1f, .45f).ziemia(p.y)); rozlot(BLASK, 90, 0, .8f, 2.6f, .9f, 1.7f, .06f, 0xFFB04A, 0xA01A04, d -> d.ciezar(-.3f, 1.4f).wir(1.2f));
                }
                if (t > .12f && t < .75f) { float s = (t - .12f) / .63f; naZiemi(3.4f, .05f + .9f * (1 - (1 - s) * (1 - s)), .2f, 0xFFD8A0, 0xE04A0A, (1 - s) * (1 - s)); Duszki.kula(p.x, Y(.8f), p.z, 4.4f * R, 0xFF6A1E, .7f * (1 - s), 0); }
            }
            case 9 -> { // duże serce bije dwa razy i pęka
                if (raz(.02f)) dzwiek("block.note_block.chime", .7f, 1); for (int i = 0; i < 2; i++) if (raz(.6f + i * .45f)) dzwiek("entity.warden.heartbeat", 1.6f, 1.3f);
                if (raz(.25f)) { p.bez = true; blysk(0, .55f * H, 2.8f, .5f, 0xFF5A8A); pyl(240, 0xFFD0E0, 0xFF2A6A, .055f, 1, d -> { d.vy = los(.4f, 1.6f); d.wir(.6f).ciezar(0, .8f); }); }
                float bij = 0; for (int i = 0; i < 2; i++) { float s = t - .6f - i * .45f; if (s > 0) bij += (float) Math.exp(-s * 9) * Mth.sin(s * 16) * .5f; }
                if (t > .28f && t < 1.52f) { float r = (od(.28f, .55f) * 1.2f + bij) * R, y = .7f + .45f * od(.28f, 1.3f); Duszki.kula(p.x, Y(y), p.z, r * 2.9f, 0xFF2A62, .55f, 0); Duszki.obraz(SERCE, p.x, Y(y), p.z, r, 0, BIALY, 1, 0); }
                for (int j = 0; j < 2; j++) { float m = od(.1f, .4f) * (1 - od(1.3f, 1.6f)); if (m > 0) { for (int i = 0; i < 20; i++) { float s = Math.max(0, t - (1 - i / 19f) * .45f), a = s * 5 + j * Mth.PI; Duszki.punkt(i, p.x + Mth.cos(a) * .75f * R, Y(.1f + s * 1.35f), p.z + Mth.sin(a) * .75f * R); } Duszki.wstega(20, .02f * R, .1f * R, 0xFFA8C8, 0xFF1A5A, .8f * m, .8f); } }
                for (int i = leci(.15f, 1.3f, 17); i > 0; i--) { D d = nowa(SERCE, 0, los(0, .4f), 0, 0, los(.9f, 1.4f), 0, 1.2f, los(.16f, .3f), BIALY).wokol(p.x, p.z, los(.6f, .95f) * R, los() * Mth.TWO_PI, 2.2f, 0); d.kat = los(-.3f, .3f); }
                if (raz(1.5f)) { dzwiek("block.amethyst_cluster.break", 1, 1.3f); blysk(0, 1.15f, 4.4f, .4f, 0xFF6A9A); rozlot(SERCE, 34, 0, 1.15f, 3, .8f, 1.1f, .26f, BIALY, BIALY, d -> { d.ciezar(3, 1.6f); d.kat = los(-.6f, .6f); d.vkat = los(-2, 2); }); rozlot(SMUGA, 70, 0, 1.15f, 4.6f, .3f, .7f, .055f, 0xFFE0EC, 0xFF2A6A, d -> d.ciezar(1, 2.2f).ogon(.14f, .45f)); }
            }
            case 10 -> { // kryształy wyrastają z ziemi i pękają
                if (raz(.03f)) dzwiek("block.amethyst_block.break", 1, .7f); if (raz(.35f)) dzwiek("block.amethyst_block.chime", 1, .9f);
                float bl = od(.98f, 1.1f); java.util.Random l = new java.util.Random(p.zi); float duze = Math.max(1, p.w / R / .7f);
                if (t < 1.1f) { Duszki.kula(p.x, Y(.7f), p.z, 3.6f * R, 0x7A5CFF, .5f * od(.05f, .5f) + .4f * bl, 0); for (int i = 0; i < 15; i++) {
                    float a = i * 2.39996f + l.nextFloat() * .4f, r = (i == 0 ? 0 : .2f + .42f * l.nextFloat()) * duze, po = i == 0 ? .05f : .16f + r * .75f, dl = (i == 0 ? H + .55f : .65f + 1.05f * l.nextFloat()) * od(.03f + i * .022f, .34f + i * .03f), gr = (i == 0 ? .42f * duze : .1f + .09f * l.nextFloat()) * Math.min(1, dl * 1.4f + .1f), c = Mth.cos(po), s = Mth.sin(po); int q = i % 3;
                    if (dl > .02f) Duszki.krysztal(p.x + Mth.cos(a) * r * R, p.y - .05, p.z + Mth.sin(a) * r * R, Mth.cos(a) * s, c, Mth.sin(a) * s, dl * R, gr * R, .82f, .72f, l.nextFloat() * 6, q == 0 ? 0x9A7CFF : q == 1 ? 0x5AC8FF : 0xD07CFF, 0xE8E0FF, i == 0 ? .6f : .85f, bl * .8f, i * 37);
                } }
                for (int i = leci(.1f, 1.1f, 30); i > 0; i--) nowa(ISKRA, los(-.8f, .8f), los(.1f, 1.9f), los(-.8f, .8f), 0, .1f, 0, los(.3f, .6f), los(.15f, .4f), 0xF0E8FF).do_(0xA8C8FF);
                if (raz(1.1f)) {
                    p.bez = true; dzwiek("block.glass.break", 1, 1.1f); dzwiek("block.amethyst_cluster.break", 1.2f, .8f); blysk(0, .6f * H, 5.5f, .35f, 0xC8B8FF);
                    for (int i = ile(120); i > 0; i--) { float a = los() * Mth.TWO_PI, s = los(.8f, 4.4f), r = los(0, .35f); D d = nowa(KRYSZTAL, Mth.cos(a) * r, los(.05f, 1.05f) * H, Mth.sin(a) * r, Mth.cos(a) * s, los(.4f, 4), Mth.sin(a) * s, los(.9f, 1.6f), los(.14f, .42f), i % 3 == 0 ? 0x9A7CFF : i % 3 == 1 ? 0x5AC8FF : 0xD07CFF).do_(0xE8E0FF).ciezar(10, .5f).ziemia(p.y); d.kat = los() * 6; d.vkat = los(-9, 9); }
                    rozlot(ISKRA, 60, 0, .6f * H, 3, .5f, 1.4f, .24f, 0xF0E8FF, 0x8AB8FF, d -> d.ciezar(1.6f, 1.8f).mruga(24)); for (int i = ile(10); i > 0; i--) nowa(DYM, los(-.4f, .4f), los(.1f, 1.2f), los(-.4f, .4f), los(-1, 1), los(.1f, .5f), los(-1, 1), 1.3f, .9f, 0xB8B0FF).urosnie(1.8f).moc(.35f).swieci(.6f).ciezar(0, 1.5f).ziemia(p.y);
                }
            }
            case 12 -> zacmienie();
            case 13 -> lotos();
            case 14 -> komety();
            default -> { // rozkładają się skrzydła, a po błysku zostają spadające pióra
                float w = od(.12f, .6f), m = od(.08f, .3f) * (1 - od(1.15f, 1.4f)), y = .62f * H + .5f * od(.6f, 1.4f); if (raz(.02f)) dzwiek("block.beacon.activate", .6f, 1.6f); if (raz(.2f)) dzwiek("entity.ender_dragon.flap", .5f, 1.4f);
                float s = od(0, .3f) * (1 - od(1.3f, 1.9f)); for (int i = 0; i < 6; i++) Duszki.punkt(i, p.x, p.y + i * 1.6 * R, p.z); Duszki.wstega(6, 1.1f * R, .8f * R, 0xFFE9B0, 0xFFD890, .5f * s, .25f); naZiemi(1.6f, .62f, .5f, 0xFFF0C8, 0xE0A040, .7f * s);
                if (m > 0) { Duszki.kula(X(0, -.15f), Y(y + .1f), Z(0, -.15f), 3.4f * R, 0xFFE0A0, .45f * m, 0); skrzydla(y, 1.3f, w, .14f * Mth.sin(t * 5), 0xF4F0EA, BIALY, m, .3f); }
                if (raz(.75f)) { p.bez = true; dzwiek("block.amethyst_block.resonate", 1, 1.3f); blysk(0, .6f * H, 3.6f, .5f, 0xFFE8B8); pyl(330, 0xFFF6DC, 0xFFB84A, .055f, 1.3f, d -> { d.vy = los(.5f, 2); d.wir(.45f).ciezar(-.4f, .7f).czeka(by / p.h * .25f); d.mruga = los() < .4f ? 12 : 0; }); }
                if (raz(1.2f)) for (int i = ile(34); i > 0; i--) { float q = los(-1, 1); D d = nowa(PIORO + (i & 1), -Mth.sin(v) * q * 1.3f, y + los(-.3f, .5f), Mth.cos(v) * q * 1.3f, los(-1, 1), los(0, 1.2f), los(-1, 1), los(1.6f, 2.8f), los(.32f, .6f), BIALY).ciezar(1.1f, 1.7f).wir(.35f).lata().ziemia(p.y); d.kat = los() * 6; d.vkat = los(-1.6f, 1.6f); }
                for (int i = leci(.1f, 1.6f, 28); i > 0; i--) nowa(ISKRA, los(-1.1f, 1.1f), los(.1f, 2.2f), los(-1.1f, 1.1f), 0, .35f, 0, los(.5f, .9f), los(.12f, .3f), 0xFFF4D0).do_(0xFFC860);
            }
        }
    }

    // ------------------------------------------------------------------ małe aury
    private static final int[] A_CO = {SMUGA, OGIEN, RUNA, BLASK, ISKRA, PLATEK, SNIEG, NUTA, SERCE, LUK, BLASK, BLASK, LISC, BANKA, PIORO, BLASK, SMUGA}, A_WAR = {1, 1, 6, 1, 1, 2, 2, 2, 1, 1, 1, 1, 2, 1, 2, 1, 1};
    private static final int[] A_KOL = {0x6AE0FF, 0xFF7A18, 0xFFCF4A, 0x9AB0FF, 0xFFE9A0, BIALY, 0xE8F6FF, BIALY, BIALY, 0xA8E0FF, 0xE8FF6A, 0xFFD87A, BIALY, BIALY, BIALY, 0xFF8A2A, BIALY}, A_KOL2 = {0x2A4CFF, 0xA81204, 0xFF8A1A, 0xFF6AD0, 0xFFB04A, BIALY, 0xA8D8FF, BIALY, BIALY, 0x2A6CFF, 0x5AC02A, 0xFF9A2A, BIALY, BIALY, BIALY, 0xA01A04, BIALY};
    private static final float[] A_ZYJE = {1.3f, .75f, 1.5f, 1.4f, .9f, 1.8f, 1.8f, 1.3f, 1.3f, .32f, 2.2f, 1.4f, 1.8f, 1.7f, 1.9f, 1.3f, 1.3f}, A_ROZ = {.15f, .5f, .3f, .11f, .34f, .26f, .24f, .3f, .24f, .24f, .15f, .08f, .32f, .26f, .4f, .09f, .15f}, A_VY = {.22f, .35f, .14f, .1f, .05f, -.2f, -.16f, .3f, .24f, .1f, .06f, .25f, -.2f, .26f, -.14f, .4f, .22f}, A_GEST = {.35f, 1, .5f, 3, 1.2f, 1.3f, 1.1f, .5f, .7f, .8f, .9f, 3.4f, 1, .8f, .8f, 2.6f, .35f};
    static boolean jestAura() { return Moduly.MALA.wl; }
    /** Światła krążą razem z graczem, więc nie zostają w tyle. Tylko układ za butami zostawia je na ziemi. */
    static void aura(double x, double y, double z, double vx, double vz, float h, float dt) {
        Duszki.gracz(x, y, z);
        int co = Moduly.MALA_CO.v, uk = Moduly.MALA_KSZT.v; float szyb = Moduly.MALA_SZYB.f(), r = .74f * Moduly.MALA_ROZM.f() / 100, m = .7f + .3f * Moduly.MALA_ROZM.f() / 100;
        faza += dt * 2.6f * szyb;
        if (uk == 4 && vx * vx + vz * vz < .002) { zostalo = 0; return; }
        zostalo = Math.min(9, zostalo + dt * Moduly.MALA_ILE.f() * A_GEST[co]);
        for (; zostalo >= 1; zostalo--) {
            int n = ktora++; boolean slad = uk == 1, pyl = A_CO[co] == BLASK; float a = slad ? faza + (n & 1) * Mth.PI : n % 987 * 2.39996f, py = switch (uk) { case 0 -> .16f; case 1 -> h * (.5f - .5f * Mth.cos(faza * .45f)); case 2 -> h * .5f; case 3 -> h + .32f; default -> .12f; } + (pyl ? los(-.12f, .12f) : los(-.03f, .03f)), pr = (uk == 3 ? r * .55f : r) * (pyl ? los(.85f, 1.15f) : 1);
            int typ = A_CO[co] + (int) (los() * A_WAR[co]), k = co == 7 ? Mth.hsvToRgb(n % 12 / 12f, .5f, 1) & 0xFFFFFF : co == 16 ? Moduly.MALA_KOL.kolor() & 0xFFFFFF : A_KOL[co], k2 = co == 7 || co == 16 ? k : A_KOL2[co];
            D d = uk == 4 ? Duszki.nowy(typ, x + los(-.22f, .22f), y + py, z + los(-.22f, .22f), los(-.25f, .25f), Math.abs(A_VY[co]), los(-.25f, .25f), A_ZYJE[co] * los(.8f, 1.2f), A_ROZ[co] * m * los(.8f, 1.2f), k)
                : Duszki.nowy(typ, 0, py, 0, 0, A_VY[co] * (slad ? .3f : 1), 0, A_ZYJE[co] * los(.8f, 1.2f), A_ROZ[co] * m * los(.8f, 1.2f), k).wokol(0, 0, pr, a, (slad ? .4f : co == 0 || co == 16 ? 2.4f : 1.1f) * szyb, 0);
            d.do_(k2).wejscie(.18f); d.gracz = uk != 4;
            switch (co) {
                case 0, 16 -> d.ogon(.42f, .9f); case 1 -> d.moc(.85f); case 2 -> d.mruga(5); case 3, 11 -> { d.mruga = los() < .5f ? 9 : 0; if (los() < .12f) { d.co = ISKRA; d.swieci = 1; d.roz = d.roz2 = .22f * m; } } case 4 -> d.mruga(14);
                case 5, 12, 14 -> { d.lata(); d.kat = los() * 6; d.vkat = los(-1.4f, 1.4f); } case 6 -> d.vkat = los(-.9f, .9f); case 7, 8 -> d.kat = los(-.25f, .25f); case 9 -> { d.kat = los() * 6; d.wejscie(.03f); } case 10 -> { d.mruga(4.5f); d.wir(.2f); } case 15 -> { d.mruga(12); d.wir(.35f); } default -> { }
            }
        }
    }
}
