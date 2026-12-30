package pl.licho;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Rysowanie w jednostkach klienta, zawsze na równych pikselach ekranu. */
public final class Rys {
    /** Znak LICHO, w którym oko patrzy na kursor. p to wielkość piksela. */
    public void znak(int x, int y, int p, float mx, boolean klient) {
        if (klient) { obraz(Obrazki.KLIENT, x, y + 10 * p + p / 2, p, 0xFF3A2C10); obraz(Obrazki.KLIENT, x, y + 10 * p, p, Styl.BIEL); }
        obraz(Obrazki.SLOWO, x, y + p / 2, p, Styl.miks(Styl.akcent, 0xFF3A1E00, .55f));
        obraz(Obrazki.SLOWO, x, y, p, Styl.akcent);
        // Ostatnia litera to oko Licha: ma swoje rogi.
        for (int i = 0; i < 2; i++) { prost(x + (i == 0 ? 23 : 32) * p, y - 2 * p, p, 3 * p, Styl.akcent); prost(x + (i == 0 ? 24 : 31) * p, y - p, p, p, Styl.akcent); }
        int zr = net.minecraft.util.Mth.clamp(Math.round((mx - x - 27 * p) / (9f * p)), -1, 1) * p / 2;
        if (Rys.mrug(0) == 2) prost(x + 27 * p + zr, y + 3 * p, 2 * p, 2 * p, Styl.akcent);
        else prost(x + 25 * p, y + 4 * p, 6 * p, p, Styl.akcent);
    }

    public GuiGraphics g;
    public int skala;
    private float mnoznik;

    /** Zaczyna rysowanie: punkt (0,0) ląduje w podanym pikselu okna. */
    public void start(GuiGraphics g, int skala, float px, float py) {
        this.g = g; this.skala = skala;
        float gs = Minecraft.getInstance().getWindow().getGuiScale();
        mnoznik = Styl.SKALE[skala] / gs;
        g.pose().pushMatrix();
        g.pose().translate(Math.round(px) / gs, Math.round(py) / gs);
        g.pose().scale(mnoznik, mnoznik);
    }
    public void koniec() { g.pose().popMatrix(); }

    public void prost(int x, int y, int w, int h, int kolor) { if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, kolor); }
    public void ramka(int x, int y, int w, int h, int gr, int k) { prost(x, y, w, gr, k); prost(x, y + h - gr, w, gr, k); prost(x, y + gr, gr, h - 2 * gr, k); prost(x + w - gr, y + gr, gr, h - 2 * gr, k); }
    public void pion(int x, int y, int w, int h, int gora, int dol) { g.fillGradient(x, y, x + w, y + h, gora, dol); }
    /** Cień gasnący w prawo, bez schodków: moc od lewej do prawej to 0..255. */
    public void cienWPrawo(int x, int y, int w, int h, float lewa, float prawa, int kolor) {
        if (w <= 0 || h <= 0 || lewa < 1 && prawa < 1) return;
        g.pose().pushMatrix(); g.pose().translate(x, y + h); g.pose().rotate(-(float) Math.PI / 2);
        for (int i = 0; i < 8; i++) {
            int a = w * i / 8, b = w * (i + 1) / 8;
            g.fillGradient(0, a, h, b, moc(lewa, prawa, i / 8f) << 24 | kolor, moc(lewa, prawa, (i + 1) / 8f) << 24 | kolor);
        }
        g.pose().popMatrix();
    }
    private static int moc(float l, float p, float u) { return net.minecraft.util.Mth.clamp(Math.round(l + (p - l) * u * u * (3 - 2 * u)), 0, 255); }

    public int szer(String s, int rodzaj) { return Styl.napis(s, rodzaj, skala).szer(); }
    /** y to górna krawędź wielkich liter (15 px w dużej czcionce, 10 px w małej). */
    public void tekst(String s, int rodzaj, int x, int y, int kolor) { tekst(Styl.napis(s, rodzaj, skala), rodzaj, x, y, kolor); }
    public void tekst(Styl.Napis n, int rodzaj, int x, int y, int kolor) { g.drawString(Minecraft.getInstance().font, n.tekst(), x, y + (rodzaj == Styl.DUZA ? 8 : 3), kolor, false); }
    public void duzy(String s, int x, int y, int k) { tekst(s, Styl.DUZA, x, y, k); }
    public void maly(String s, int x, int y, int k) { tekst(s, Styl.MALA, x, y, k); }
    public void prawy(String s, int rodzaj, int x, int y, int k) { tekst(s, rodzaj, x - szer(s, rodzaj), y, k); }
    public void srodek(String s, int rodzaj, int x, int y, int k) { tekst(s, rodzaj, x - szer(s, rodzaj) / 2, y, k); }
    /** Napis na żywej grze: z cieniem, żeby był czytelny na niebie i na śniegu. */
    public void cien(Styl.Napis n, int rodzaj, int x, int y, int kolor, boolean cien) {
        if (cien) tekst(n, rodzaj, x + 2, y + 2, 0xA0000000 & (kolor | 0xFFFFFF));
        tekst(n, rodzaj, x, y, kolor);
    }

    /** Tabliczka z pikseli: ścięte rogi, jaśniejszy brzeg u góry, ciemniejszy na dole i cień pod spodem. p to wielkość piksela. */
    public void tabliczka(int x, int y, int w, int h, int p, int tlo, int jasny, int ciemny) {
        int cien = (tlo >>> 24) * 2 / 5 << 24;
        prost(x + p, y + h, w - 2 * p, p, cien); prost(x, y + h - p, p, p, cien); prost(x + w - p, y + h - p, p, p, cien);
        prost(x + p, y, w - 2 * p, p, jasny); prost(x + p, y + h - p, w - 2 * p, p, ciemny);
        prost(x, y + p, p, h - 2 * p, tlo); prost(x + w - p, y + p, p, h - 2 * p, tlo); prost(x + p, y + p, w - 2 * p, h - 2 * p, tlo);
    }
    /** Żółta tabliczka: jest nią zawsze to, co wybrane, i najważniejszy przycisk. */
    public void zolta(int x, int y, int w, int h, int p, float moc) {
        int a = Styl.akcent;
        tabliczka(x, y, w, h, p, Styl.alfa(a, moc), Styl.alfa(Styl.miks(a, 0xFFFFFFFF, .45f), moc), Styl.alfa(Styl.miks(a, 0xFF3A1E00, .42f), moc));
    }
    public void ciemna(int x, int y, int w, int h, int p) { tabliczka(x, y, w, h, p, 0xFF2A2418, 0xFF49402B, 0xFF1A160D); }
    /** Czarne okno z cienką ramką i ściętymi rogami. */
    public void okno(int x, int y, int w, int h, int p) {
        int t = 0xF614110A, k = Styl.KRAWEDZ;
        prost(x + p, y + h, w - 2 * p, 2 * p, 0x60000000);
        prost(x + 2 * p, y + p, w - 4 * p, p, t); prost(x + p, y + 2 * p, w - 2 * p, h - 4 * p, t); prost(x + 2 * p, y + h - 2 * p, w - 4 * p, p, t);
        prost(x + 2 * p, y, w - 4 * p, p, k); prost(x + 2 * p, y + h - p, w - 4 * p, p, k); prost(x, y + 2 * p, p, h - 4 * p, k); prost(x + w - p, y + 2 * p, p, h - 4 * p, k);
        prost(x + p, y + p, p, p, k); prost(x + w - 2 * p, y + p, p, p, k); prost(x + p, y + h - 2 * p, p, p, k); prost(x + w - 2 * p, y + h - 2 * p, p, p, k);
    }
    /** Oko Licha, wszędzie takie samo: 14 na 7 pikseli, pionowa źrenica, która może patrzeć w bok (-1 do 1). stan: 0 zamknięte, 1 przymknięte, 2 otwarte. */
    public void oko(int x, int y, int p, int stan, float bok, int kolor, int zrenica) {
        obraz(Obrazki.POWIEKA[stan], x, y, p, kolor);
        if (stan > 0) prost(x + (6 + Math.round(net.minecraft.util.Mth.clamp(bok, -1, 1) * 3)) * p, y + (stan == 2 ? 1 : 2) * p, 2 * p, (stan == 2 ? 5 : 3) * p, zrenica);
    }
    /** Mruga raz na kilka sekund. */
    public static int mrug(long od) { long t = pl.licho.Zegar.ms() - od; if (t < 90) return t < 45 ? 0 : 1; t %= 4700; return t > 4560 ? t > 4600 && t < 4660 ? 0 : 1 : 2; }

    /** Obrazek z liter: każdy ciąg pikseli to jeden prostokąt. */
    public void obraz(int[] biegi, int x, int y, int p, int kolor) {
        for (int i = 0; i < biegi.length; i += 3) g.fill(x + biegi[i] * p, y + biegi[i + 1] * p, x + (biegi[i] + biegi[i + 2]) * p, y + (biegi[i + 1] + 1) * p, kolor);
    }
    public void wytnij(int x, int y, int w, int h) { g.enableScissor(x, y, x + w, y + h); }
    public void koniecWycinania() { g.disableScissor(); }
}
