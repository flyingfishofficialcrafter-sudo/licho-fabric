package pl.licho.stroj;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Ruch noszonej rzeczy: miesza postawy, dodaje kołysanie przy skrętach i liczy położenie kości. */
final class Stan {
    static final int STOI = 0, IDZIE = 1, BIEGNIE = 2, SKACZE = 3, LECI = 4, SZYBUJE = 5, KUCA = 6;
    private static final String[] NAZWY = {"idle", "walk", "sprint", "air", "fly", "glide", "sneak"};
    /** Gdy rzecz nie ma jakiegoś ruchu, bierze najbliższy. */
    private static final int[] BLISKI = {-1, STOI, IDZIE, STOI, SKACZE, LECI, STOI};
    private static final float RAD = (float) (Math.PI / 180);

    final Rzecz r;
    private final Rzecz.Klip[] pozy = new Rzecz.Klip[7];
    private final float[] wagi = {1, 0, 0, 0, 0, 0, 0}, przed = wagi.clone(), W = new float[Rzecz.WART], C = new float[Rzecz.WART];
    private int poza;
    private Rzecz.Klip akcja;
    private double zegar, zegarP, czas, czasP;
    private float moc, mocP, kolys, kolysP, wznos, wznosP;
    private boolean odchodzi;
    private final Matrix4f[] uklad, cale;
    private final Vector3f[] rozc;
    private static final Matrix4f X = new Matrix4f();
    private static final Vector3f v = new Vector3f();
    /** Rzeczy, które zwisają albo stoją luźno: strona i kierunek każdej takiej kości, a potem sprężyny. */
    private final float[] zwisX, zwisZ, zwisS;
    private final float[] spr = new float[4], sprP = new float[4], sprV = new float[4];

    Stan(Rzecz r) {
        this.r = r;
        for (int i = 0; i < 7; i++) for (int j = i; j >= 0 && pozy[i] == null; j = BLISKI[j]) pozy[i] = r.klipy.get(NAZWY[j]);
        uklad = new Matrix4f[r.kosci.length]; cale = new Matrix4f[r.kosci.length]; rozc = new Vector3f[r.kosci.length];
        for (int i = 0; i < uklad.length; i++) { uklad[i] = new Matrix4f(); cale[i] = new Matrix4f(); rozc[i] = new Vector3f(1); }
        zwisX = new float[uklad.length]; zwisZ = new float[uklad.length]; zwisS = new float[uklad.length];
        for (int i = 0; i < uklad.length; i++) {
            if (Math.abs(r.kosci[i].bok()) < 2) continue;
            float[] w = r.kosci[i].zwykle(); float y = 0;
            for (int o = 1; o < w.length; o += Rzecz.ROG) y += w[o];
            Vector3f p = r.kosci[i].piwot(); float d = Math.max(1, (float) Math.hypot(p.x, p.z));
            zwisX[i] = p.x / d; zwisZ[i] = p.z / d; zwisS[i] = (y < 0 ? -1 : 1) * r.kosci[i].bok() / 8f;
        }
        zagraj("open", true);
    }
    boolean zagraj(String k, boolean odRazu) {
        Rzecz.Klip a = r.klipy.get(k);
        if (a == null) return false;
        akcja = a; czas = czasP = 0; odchodzi = false;
        if (odRazu) moc = mocP = 1;
        return true;
    }
    /** Wstążki, pompony i uszy gonią ruch gracza: skręt, bieg w bok i do przodu, spadanie. */
    private void sprezyna(int i, float cel) { sprP[i] = spr[i]; sprV[i] = (sprV[i] + (cel - spr[i]) * .22f) * .78f; spr[i] += sprV[i]; }
    void ruch(float skret, float bok, float przod, float gora) { sprezyna(0, Mth.clamp(skret, -40, 40)); sprezyna(1, Mth.clamp(bok, -1, 1)); sprezyna(2, Mth.clamp(przod, -1, 1)); sprezyna(3, Mth.clamp(gora, -1.2f, 1.2f)); }
    void tick(int poza, float skret, float gora, float tempo) {
        this.poza = poza;
        kolysP = kolys; wznosP = wznos;
        kolys += (Mth.clamp(skret, -22, 22) - kolys) * .25f; wznos += (Mth.clamp(gora, -24, 24) - wznos) * .25f;
        System.arraycopy(wagi, 0, przed, 0, 7);
        for (int i = 0; i < 7; i++) { float c = i == poza ? 1 : 0; wagi[i] += (c - wagi[i]) * .3f; if (Math.abs(c - wagi[i]) < .02f) wagi[i] = c; }
        zegarP = zegar; zegar += tempo; mocP = moc; czasP = czas;
        if (akcja == null) return;
        czas += 1;
        if (!akcja.petla && czas >= akcja.dl) odchodzi = true;
        moc = Mth.clamp(moc + (odchodzi ? -.25f : .4f), 0, 1);
        if (odchodzi && moc == 0) akcja = null;
    }
    private void probka(int kosc, float pt) {
        java.util.Arrays.fill(W, 0);
        float m = Mth.lerp(pt, mocP, moc);
        if (m < 1) {
            float suma = 0;
            for (int i = 0; i < 7; i++) suma += Mth.lerp(pt, przed[i], wagi[i]);
            for (int i = 0; i < 7; i++) {
                float w = Mth.lerp(pt, przed[i], wagi[i]);
                if (w == 0 || pozy[i] == null) continue;
                pozy[i].wart(kosc, Mth.lerp(pt, zegarP, zegar), C);
                for (int k = 0; k < W.length; k++) W[k] += C[k] * w / suma;
            }
        }
        if (akcja != null) { akcja.wart(kosc, Mth.lerp(pt, czasP, czas), C); for (int k = 0; k < W.length; k++) W[k] += (C[k] - W[k]) * m; }
        int bok = r.kosci[kosc].bok();
        if (zwisS[kosc] != 0) {
            float s = zwisS[kosc], sk = Mth.lerp(pt, sprP[0], spr[0]) * 1.5f, gr = Mth.lerp(pt, sprP[3], spr[3]) * -46, x = zwisX[kosc], z = zwisZ[kosc];
            float dx = sk * z - Mth.lerp(pt, sprP[1], spr[1]) * 60 + gr * x, dz = -sk * x - Mth.lerp(pt, sprP[2], spr[2]) * 60 + gr * z;
            W[2] -= Mth.clamp(dx * s, -48, 48); W[0] += Mth.clamp(dz * s, -48, 48);
        } else if (bok != 0) { W[1] += Mth.lerp(pt, kolysP, kolys); W[2] += Mth.lerp(pt, wznosP, wznos) * bok * (1 - m); }
    }
    /** Ustawia kości. Jednostka to piksel modelu, y w górę, przód w stronę +z. */
    void licz(float pt) {
        for (int i = 0; i < uklad.length; i++) {
            Rzecz.Kosc k = r.kosci[i];
            probka(i, pt);
            v.set(k.piwot()).add(W[3], W[4], W[5]);
            if (k.rodzic() >= 0) { v.sub(r.kosci[k.rodzic()].piwot()).mul(rozc[k.rodzic()]); uklad[i].set(uklad[k.rodzic()]); } else uklad[i].identity();
            uklad[i].translate(v).rotateY((k.obrot()[1] + W[1]) * RAD).rotateZ((k.obrot()[2] + W[2]) * RAD).rotateX((k.obrot()[0] + W[0]) * RAD);
            rozc[i].set(Math.max(.01f, 1 + W[6] / 100), Math.max(.01f, 1 + W[7] / 100), Math.max(.01f, 1 + W[8] / 100));
            cale[i].set(uklad[i]).scale(rozc[i]);
        }
    }
    /** Koniec skrzydła w układzie rzeczy; strona 0 lewa, 1 prawa. */
    boolean koniec(int strona, Vector3f o) {
        if (strona >= r.konce.length) return false;
        Rzecz.Koniec k = r.konce[strona];
        o.set(k.p()).sub(r.kosci[k.kosc()].piwot());
        cale[k.kosc()].transformPosition(o);
        return true;
    }
    void rysuj(Matrix4f miejsce, PoseStack.Pose p, VertexConsumer q, boolean swieci, int kolor, int nakladka, int swiatlo, int klatka) {
        for (int i = 0; i < cale.length; i++) {
            float[] s = swieci ? r.kosci[i].swieci() : r.kosci[i].zwykle();
            if (s.length == 0) continue;
            p.pose().mul(miejsce, X).mul(cale[i]);
            // liczone wprost: przy tysiącach rogów osobne wywołania byłyby najdroższą częścią
            float a = X.m00(), b = X.m10(), c = X.m20(), d = X.m30(), e = X.m01(), f = X.m11(), g = X.m21(), h = X.m31(), k = X.m02(), l = X.m12(), m = X.m22(), t = X.m32();
            float dl = 1 / (float) Math.sqrt(a * a + e * e + k * k);
            for (int o = 0; o < s.length; o += Rzecz.ROG) {
                float x = s[o], y = s[o + 1], z = s[o + 2], nx = s[o + 5] * dl, ny = s[o + 6] * dl, nz = s[o + 7] * dl;
                q.addVertex(a * x + b * y + c * z + d, e * x + f * y + g * z + h, k * x + l * y + m * z + t, kolor, s[o + 3], swieci ? (s[o + 4] + klatka) / 10 : s[o + 4], nakladka, swiatlo,
                    a * nx + b * ny + c * nz, e * nx + f * ny + g * nz, k * nx + l * ny + m * nz);
            }
        }
    }
}
