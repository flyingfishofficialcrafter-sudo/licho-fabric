package pl.licho.szybko;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import pl.licho.efekt.Shadery;
import pl.licho.ust.Moduly;

/**
 * Przedmiot w ręce albo na ziemi to kilkadziesiąt ścianek, z czego połowa jest odwrócona tyłem i karta i tak ją wyrzuca.
 * Tu odpadają, zanim procesor zacznie je liczyć. Obraz jest ten sam co do piksela.
 * Daleki miecz albo rzucona rzecz ma brzeg cieńszy niż piksel ekranu, więc zostaje sam przód i tył zamiast kilkudziesięciu ścianek.
 */
public final class Scianki {
    private static final class Model {
        BakedQuad ostatnia;
        int ile;
        /** Skrajne położenie ścianek z każdej strony: tylko gdy oko jest dalej, coś z tej strony widać. */
        final float[] prog = new float[6];
        final byte[] strona;
        @SuppressWarnings("unchecked") final List<BakedQuad>[] listy = new List[64];
        int sa;
        /** Ta sama lista rozpisana na zwykłe liczby, osobno dla każdej maski. Układa ją i czyta klasa Przedmioty. */
        final Object[] paczki = new Object[64];
        /** Płaski jak miecz albo jabłko: przód, tył i cienkie brzegi. */
        final boolean plaski;
        Model(List<BakedQuad> l) {
            ile = l.size(); ostatnia = l.get(ile - 1); strona = new byte[ile];
            for (int d = 0; d < 6; d++) prog[d] = Float.MAX_VALUE;
            for (int i = 0; i < ile; i++) {
                int d = strona(l.get(i));
                strona[i] = (byte) d;
                if (d == 6) continue;
                sa |= 1 << d;
                prog[d] = Math.min(prog[d], os(l.get(i).position0(), d) * znak(d));
            }
            plaski = (sa & 12) == 12 && Math.abs(prog[2] + prog[3]) < .08f && java.util.stream.IntStream.range(0, ile).noneMatch(i -> strona[i] == 6);
        }
        List<BakedQuad> lista(List<BakedQuad> l, int maska) {
            List<BakedQuad> w = listy[maska];
            if (w == null) {
                w = new ArrayList<>(ile);
                for (int i = 0; i < ile; i++) if (strona[i] == 6 || (maska >> strona[i] & 1) != 0) w.add(l.get(i));
                listy[maska] = w;
            }
            return w;
        }
    }
    private static final Reference2ObjectOpenHashMap<BakedQuad, Model> MODELE = new Reference2ObjectOpenHashMap<>();
    private static final Matrix4f M = new Matrix4f();
    private static final Vector3f OKO = new Vector3f(), A = new Vector3f(), B = new Vector3f();
    private static final Direction[] STRONY = Direction.values();
    private Scianki() { }

    private static float os(Vector3fc p, int d) { return switch (d >> 1) { case 0 -> p.y(); case 1 -> p.z(); default -> p.x(); }; }
    private static float znak(int d) { return (d & 1) == 0 ? -1 : 1; }
    /** Numer strony świata albo 6, gdy ścianka stoi krzywo. */
    private static int strona(BakedQuad q) {
        Vector3fc a = q.position0(), b = q.position1(), c = q.position2(), e = q.position3();
        b.sub(a, A); c.sub(a, B); A.cross(B);
        float dl = A.length();
        if (dl < 1e-9f) { e.sub(a, B); b.sub(a, A); A.cross(B); dl = A.length(); }
        if (dl < 1e-9f) return 6;
        A.div(dl);
        for (int d = 0; d < 6; d++) { Direction k = STRONY[d]; if (A.x * k.getStepX() + A.y * k.getStepY() + A.z * k.getStepZ() > .9999f) return d; }
        return 6;
    }

    /** Ostatnio oddana lista razem z tym, skąd się wzięła: rysowanie przychodzi po nią zaraz potem. */
    static List<BakedQuad> oddana;
    static Object[] oddanePaczki;
    static int oddanaMaska;

    public static List<BakedQuad> widoczne(List<BakedQuad> l, Matrix4f poza, RenderType typ, ItemDisplayContext gdzie) {
        oddana = null;
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_SCIANKI.v || l.size() < 6 || gdzie == ItemDisplayContext.GUI || !typ.pipeline().isCull() || Shadery.wl()) return l;
        BakedQuad k = l.get(0);
        Model m = MODELE.get(k);
        if (m == null || m.ile != l.size() || m.ostatnia != l.get(m.ile - 1)) {
            if (MODELE.size() > 2048) MODELE.clear();
            MODELE.put(k, m = new Model(l));
        }
        if (poza.determinantAffine() <= 0) return l;
        poza.invertAffine(M).getTranslation(OKO);
        // Kołysanie kamery przesuwa oko o kilka centymetrów, czego poza przedmiotu nie wie. W ręce wie.
        float zapas = gdzie.firstPerson() ? .01f : .16f * Math.max(1, M.getScale(A).get(M.getScale(A).maxComponent()));
        int maska = 0;
        for (int d = 0; d < 6; d++) if ((m.sa >> d & 1) != 0 && os(OKO, d) * znak(d) > m.prog[d] - zapas) maska |= 1 << d;
        if (m.plaski && Moduly.PRZ_DALEKO.v && !gdzie.firstPerson() && OKO.lengthSquared() > daleko) maska &= 12;
        List<BakedQuad> w = maska == m.sa ? l : m.lista(l, maska);
        oddana = w; oddanePaczki = m.paczki; oddanaMaska = maska;
        return w;
    }
    /** Kwadrat odległości, od której brzeg grubości jednej szesnastej przedmiotu ma mniej niż 1,2 piksela. Przy zbliżeniu rośnie. */
    private static float daleko = 1e9f;
    public static void klatka(net.minecraft.client.Minecraft mc) {
        double kat = Math.toRadians(Math.max(20, mc.options.fov().get()) / 2.0);
        float d = (float) (mc.getWindow().getHeight() / (2 * Math.tan(kat)) / 16 / 1.2) * (Moduly.ZOOM.wl ? pl.licho.Zoom.ostatni() : 1);
        daleko = d * d;
    }
    public static void zapomnij() { MODELE.clear(); }
}
