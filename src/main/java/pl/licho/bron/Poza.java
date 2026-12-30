package pl.licho.bron;

import org.joml.Matrix4f;

/** Przeliczanie klatki ruchu na położenie dłoni i części broni. Bez zależności od gry, więc da się to oglądać poza nią. */
final class Poza {
    private static final float RAD = (float) (Math.PI / 180);
    private Poza() { }
    /** Dłoń przed okiem gracza: miejsce, pochylenie czubka w przód, przechył w lewo, obrót wokół własnej osi. */
    static void dlon(float[] v, Matrix4f m) { m.translation(v[0], v[1], v[2]).rotateZ(v[4] * RAD).rotateX(-v[3] * RAD).rotateY(v[5] * RAD); }
    /** Część broni względem dłoni, w centymetrach. bx, by, bz: zawias trzymanej rączki motylka, ox, oy, oz: zawias tej części. */
    static void czesc(String id, boolean jedna, float bx, float by, float bz, float ox, float oy, float oz, float[] v, Matrix4f m) {
        m.translation(v[6], v[7], v[8]).rotateX(v[9] * RAD).rotateY(v[10] * RAD).rotateZ(v[11] * RAD);
        if (jedna || id.equals("b")) return;
        m.translate(bx, by, bz).rotateZ(v[Ruch.F] * RAD).translate(-bx, -by, -bz);
        if (id.equals("a")) m.translate(ox, oy, oz).rotateZ(v[Ruch.A] * RAD).translate(-ox, -oy, -oz);
    }
}
