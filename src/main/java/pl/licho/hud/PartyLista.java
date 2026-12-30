package pl.licho.hud;

import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.siec.Party;
import pl.licho.ust.Modul;

/** Kto jest z Tobą w party i kto teraz mówi. */
final class PartyLista extends Element {
    private Party.Wiersz[] kto = new Party.Wiersz[0];
    PartyLista(Modul m) { super(m, 0, 1, 14, 60); }
    @Override protected boolean pokaz() { return Party.jest(); }
    @Override protected void odswiez() { kto = Party.jest() ? Party.wiersze() : new Party.Wiersz[]{new Party.Wiersz("Ty", true, false), new Party.Wiersz("Kolega", false, false)}; }
    @Override protected void rysuj(Rys r) {
        int s = 60; for (int i = 0; i < kto.length; i++) {
            var o = kto[i]; int y = i * 20, k = o.mowi() ? kolEtykiety.kolor() : o.cicho() ? Styl.SZARY : kolWartosci.kolor();
            for (int j = 0; j < 3; j++) { int h = o.mowi() ? 4 + (int) (5 + 5 * Math.sin(pl.licho.Zegar.ms() / 70. + j * 2 + i)) : 3; r.prost(j * 5, y + 13 - h, 3, h, k); }
            if (cien.v) r.maly(o.nick(), 22, y + 3, 0xB0000000); r.maly(o.nick(), 22, y + 2, k); s = Math.max(s, 24 + r.szer(o.nick(), Styl.MALA));
        }
        w = s; h = kto.length * 20;
    }
}
