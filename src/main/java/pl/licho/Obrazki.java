package pl.licho;

import java.util.ArrayList;
import java.util.List;

/** Wszystkie obrazki Licha zapisane jako piksele i zamienione na poziome biegi (x, y, długość). */
public final class Obrazki {
    private Obrazki() { }

    public static final String[][] TWARZE = {
        {"..X..........X..", "..XX....X...X.X.", "X..X....X..XX.X.", "XX.XX..XX..X.XX.", ".XXXX..X..XXXX..", "...XXXXXXXXXX...", "..XXXXXXXXXXXX..", ".XXXWWWWWWWWXXX.", ".XXWWWWPPWWWWXX.", ".XXWWWWPPWWWWXX.", ".XXWWWWPPWWWWXX.", ".XXXWWWWWWWWXXX.", ".XXXXXXXXXXXXXX.", "..XXXXXXXXXXXX..", "..XXX.XXXX.XXX..", "...X...XX...X..."},
        {"................", "..X...X..X...X..", "..XX..X..X..XX..", "...X.XXXXXX.X...", "...XXXXXXXXXX...", ".XXXXWWWWWWXXXX.", "XXXWWWWWWWWWWXXX", "XXWWWWWPPWWWWWXX", "XXWWWWWPPWWWWWXX", "XXWWWWWPPWWWWWXX", "XXXWWWWPPWWWWXXX", ".XXXXWWWWWWXXXX.", "...XXXXXXXXXX...", ".....XXXXXX.....", "................", "................"},
        {".X............X.", ".XX..........XX.", ".XX..........XX.", "..XX........XX..", "..XXX.XXXX.XXX..", "...XXXXXXXXXX...", "..XXXXXXXXXXXX..", ".XXXXXXXXXXXXXX.", ".XWWXXXXXXXXWWX.", ".XWWWWXPPXWWWWX.", ".XXWWWWPPWWWWXX.", ".XXXXWWPPWWXXXX.", ".XXXXXXXXXXXXXX.", "..XXXXXXXXXXXX..", "..XX.XX..XX.XX..", "..X...X..X...X.."},
    };
    /** Powieka: zamknięta, przymknięta, otwarta. */
    public static final int[][] POWIEKA = {
        biegi("..............", "..............", "XX..........XX", "..XXXXXXXXXX..", "..............", "..............", ".............."),
        biegi("..............", "..............", "...XXXXXXXX...", ".XXXXXXXXXXXX.", "...XXXXXXXX...", "..............", ".............."),
        biegi("...XXXXXXXX...", ".XXXXXXXXXXXX.", "XXXXXXXXXXXXXX", "XXXXXXXXXXXXXX", "XXXXXXXXXXXXXX", ".XXXXXXXXXXXX.", "...XXXXXXXX..."),
    };
    /** Ta sama powieka w większym rysunku (20 na 9), do paska życia przy skali 3. */
    public static final int[][] POWIEKA_D = {
        biegi("....................", "....................", "....................", "XX................XX", ".XXX............XXX.", "...XXXXXXXXXXXXXX...", "......XXXXXXXX......", "....................", "...................."),
        biegi("....................", "....................", ".....XXXXXXXXXX.....", "..XXXXXXXXXXXXXXXX..", "XXXXXXXXXXXXXXXXXXXX", "..XXXXXXXXXXXXXXXX..", ".....XXXXXXXXXX.....", "....................", "...................."),
        biegi("......XXXXXXXX......", "...XXXXXXXXXXXXXX...", ".XXXXXXXXXXXXXXXXXX.", "XXXXXXXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXXXXXXX", ".XXXXXXXXXXXXXXXXXX.", "...XXXXXXXXXXXXXX...", "......XXXXXXXX......"),
    };
    public static final int[][] CIALO = new int[3][], BIALKO = new int[3][], ZRENICA = new int[3][];
    public static final int[] SLOWO, KLODKA = biegi(".XXX.", ".X.X.", "XXXXX", "XX.XX", "XXXXX"), STRZALKA = biegi("X..", "XX.", "XXX", "XX.", "X.."), STRZALKA_L = biegi("..X", ".XX", "XXX", ".XX", "..X"), KRZYZYK = biegi("X...X", ".X.X.", "..X..", ".X.X.", "X...X"),
        LUPA = biegi(".XXX..", "X...X.", "X...X.", "X...X.", ".XXXX.", ".....X"), POWROT = biegi("..X....", ".XX....", "XXXXXX.", ".XX...X", "..X...X", "......X", "..XXXX."), PIORO = biegi(".....XX", "....XXX", "...XXX.", "..XXX..", ".XXX...", "XXX....", "XX.....");
    /** Drugi wiersz znaku. */
    public static final int[] KLIENT = biegi("XXX..X....X..XXX..X..X..XXX", "X....X....X..X....XX.X...X.", "X....X....X..XX...X.XX...X.", "X....X....X..X....X..X...X.", "XXX..XXX..X..XXX..X..X...X.");
    static {
        for (int i = 0; i < 3; i++) { CIALO[i] = znak('X', TWARZE[i]); BIALKO[i] = znak('W', TWARZE[i]); ZRENICA[i] = znak('P', TWARZE[i]); }
        String[][] l = {
            {"XX...", "XX...", "XX...", "XX...", "XX...", "XX...", "XXXXX", "XXXXX"}, {"XX", "XX", "..", "XX", "XX", "XX", "XX", "XX"},
            {".XXXX.", "XXXXXX", "XX....", "XX....", "XX....", "XX....", "XXXXXX", ".XXXX."}, {"XX..XX", "XX..XX", "XX..XX", "XXXXXX", "XXXXXX", "XX..XX", "XX..XX", "XX..XX"},
            {".XXXXXXXX.", "XXXXXXXXXX", "XX......XX", "XX......XX", "XX......XX", "XX......XX", "XXXXXXXXXX", ".XXXXXXXX."}};
        String[] w = new String[8];
        for (int y = 0; y < 8; y++) { StringBuilder b = new StringBuilder(); for (String[] z : l) b.append(z[y]).append('.'); w[y] = b.toString(); }
        SLOWO = biegi(w);
    }
    public static final int SLOWO_SZER = 33;
    /** Znaki działów menu, w kolejności Modul.Dzial, potem ulubione, profile i skróty. */
    public static final int[][] DZIALY = {
        biegi("....XXX..", "...XXX...", "..XXX....", ".XXXXXX..", "....XXX..", "...XXX...", "..XXX....", "..XX.....", ".XX......"),
        biegi("XXXXXXXXX", "X.......X", "X.XXX...X", "X.......X", "X.......X", "X...XXX.X", "X.......X", "XXXXXXXXX"),
        biegi("....X....", "....X....", "..XXXXX..", "..X...X..", "XXX.X.XXX", "..X...X..", "..XXXXX..", "....X....", "....X...."),
        biegi(".......XX", "......XXX", ".....XXX.", "....XXX..", "X..XXX...", "XXXXX....", ".XXX.....", "XXXXX....", "XX..X...."),
        biegi(".XX...XX.", "XXXX.XXXX", "XXXXXXXXX", "XXXXXXXXX", "..XXXXX..", "..XXXXX..", "..XXXXX..", "..XXXXX.."),
        biegi(".XXXXXXX.", "XX.XXX.XX", "X...XXXXX", "XX.XXX.XX", "XXXXXXXXX", "XXX...XXX", "XX.....XX"),
        biegi(".......XX", ".......XX", "....XX.XX", "....XX.XX", "....XX.XX", ".XX.XX.XX", ".XX.XX.XX", ".XX.XX.XX"),
        biegi("...XXX...", ".XXXXXXX.", "XXX..XXXX", "XXX..XXXX", ".XXXXXXX.", "...XXX..."),
        biegi(".XX...XX.", "XXXX.XXXX", "XXXXXXXXX", "XXXXXXXXX", ".XXXXXXX.", "..XXXXX..", "...XXX...", "....X...."),
        biegi("...XXX...", "..XXXXX..", "..XXXXX..", "...XXX...", ".........", ".XXXXXXX.", "XXXXXXXXX", "XXXXXXXXX"),
        biegi("....X....", "...XXX...", "..XXXXX..", ".XXXXXXX.", "XXXXXXXXX", ".XXXXXXX.", ".XX...XX.", ".XX...XX.", ".XX...XX.")};
    public static final int[] SERCE = DZIALY[8];

    public static int[] biegi(String... w) { return znak('X', w); }
    public static int[] znak(char z, String... w) {
        List<Integer> o = new ArrayList<>();
        for (int y = 0; y < w.length; y++) for (int x = 0; x < w[y].length(); x++) if (w[y].charAt(x) == z) {
            int e = x;
            while (e < w[y].length() && w[y].charAt(e) == z) e++;
            o.add(x); o.add(y); o.add(e - x);
            x = e;
        }
        return o.stream().mapToInt(Integer::intValue).toArray();
    }
}
