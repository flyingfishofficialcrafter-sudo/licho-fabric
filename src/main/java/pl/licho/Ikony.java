package pl.licho;

import static pl.licho.Obrazki.biegi;

/** Znaki przy pozycjach menu, każdy na siatce 12 na 12 pikseli. */
public final class Ikony {
    private Ikony() { }
    public static final int[] GRACZ = biegi("....XXXX....", "...XXXXXX...", "...XXXXXX...", "...XXXXXX...", "...XXXXXX...", "....XXXX....", "............", "..XXXXXXXX..", ".XXXXXXXXXX.", ".XXXXXXXXXX.", ".XXXXXXXXXX.", ".XXXXXXXXXX."),
        SERWERY = biegi("..XXX...XX..", ".XXXXX.XXXX.", ".XXXXX.XXXX.", ".XXXXX.XXXX.", "..XXX...XX..", "............", ".XXXXXX.XXX.", "XXXXXXXX.XXX", "XXXXXXXX.XXX", "XXXXXXXX.XXX", "XXXXXXXX.XXX", "............"),
        WROC = biegi("....X.......", "...XX.......", "..XXXXXXXX..", ".XXXXXXXXXX.", "..XXXXXXXXX.", "...XX...XXX.", "....X....XX.", ".........XX.", "........XXX.", "..XXXXXXXX..", "..XXXXXXX...", "............"),
        LICHO = biegi(".X........X.", ".XX......XX.", "..XX....XX..", "..XXXXXXXX..", ".XXXXXXXXXX.", ".XX......XX.", ".X...XX...X.", ".X...XX...X.", ".XX......XX.", ".XXXXXXXXXX.", "..XXXXXXXX..", "............"),
        TRYB = biegi(".....XX.....", ".XX.XXXX.XX.", ".XXXXXXXXXX.", "..XXXXXXXX..", ".XXX....XXX.", "XXX......XXX", "XXX......XXX", ".XXX....XXX.", "..XXXXXXXX..", ".XXXXXXXXXX.", ".XX.XXXX.XX.", ".....XX....."),
        DRZWI = biegi("XXXXXXX.....", "XX....X.....", "XX....X..X..", "XX.......XX.", "XX..XXXXXXXX", "XX..XXXXXXXX", "XX.......XX.", "XX....X..X..", "XX....X.....", "XX....X.....", "XXXXXXX.....", "............"),
        GRAJ = biegi("..XX........", "..XXXX......", "..XXXXXX....", "..XXXXXXXX..", "..XXXXXXXXXX", "..XXXXXXXXXX", "..XXXXXXXX..", "..XXXXXX....", "..XXXX......", "..XX........", "............", "............"),
        PUCHAR = biegi("..XXXXXXXX..", "XXXXXXXXXXXX", "X.XXXXXXXX.X", "X.XXXXXXXX.X", "XXXXXXXXXXXX", "..XXXXXXXX..", "...XXXXXX...", ".....XX.....", ".....XX.....", "....XXXX....", "...XXXXXX...", "............"),
        SLUPKI = biegi(".........XX.", ".........XX.", ".........XX.", ".....XX..XX.", ".....XX..XX.", ".....XX..XX.", ".XX..XX..XX.", ".XX..XX..XX.", ".XX..XX..XX.", "............", "XXXXXXXXXXXX", "............"),
        SIEC = biegi("...XXXXXX...", ".XXXXXXXXXX.", "XXX......XXX", "X..XXXXXX..X", "..XXXXXXXX..", "..XX....XX..", ".....XX.....", "....XXXX....", "....XXXX....", ".....XX.....", "............", "............"),
        DYMEK = biegi(".XXXXXXXXXX.", "XXXXXXXXXXXX", "XX........XX", "XXXXXXXXXXXX", "XX......XXXX", "XXXXXXXXXXXX", "XXXXXXXXXXXX", ".XXXXXXXXXX.", "...XXX......", "...XX.......", "...X........", "............"),
        FLAGA = biegi(".XX.........", ".XXXXXXXXXX.", ".XXXXXXXXX..", ".XXXXXXXX...", ".XXXXXXXXX..", ".XXXXXXXXXX.", ".XX.........", ".XX.........", ".XX.........", ".XX.........", ".XX.........", "............"),
        ZWOJ = biegi("..XXXXXXXXXX", "..X........X", "..X.XXXXXX.X", "..X........X", "..X.XXXX...X", "..X........X", "..X.XXXXXX.X", "..X........X", "XXXXXXXXX..X", "XX......X..X", ".XXXXXXXXXXX", "............"),
        MIECZ = biegi(".........XXX", "........XXXX", ".......XXXX.", "......XXXX..", ".....XXXX...", "XX..XXXX....", "XXXXXXX.....", ".XXXXX......", "..XXX.......", ".XXXXX......", "XXX.XX......", "XX.........."),
        BLYSKAWICA = biegi("......XXXX..", ".....XXXX...", "....XXXX....", "...XXXX.....", "..XXXXXXXX..", ".XXXXXXXX...", "....XXXX....", "...XXXX.....", "...XXX......", "..XXX.......", "..XX........", "..X........."),
        PLECAK = biegi("....XXXX....", "...X....X...", "..XXXXXXXX..", ".XXXXXXXXXX.", ".XXXXXXXXXX.", ".XX......XX.", ".XXXXXXXXXX.", ".XX.XXXX.XX.", ".XX.X..X.XX.", ".XX.XXXX.XX.", ".XXXXXXXXXX.", "............");
}
