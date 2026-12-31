package pl.licho.start;

import net.minecraft.client.Minecraft;
import pl.licho.Ikony;

public final class TestListy {
    public static void sprawdz(Minecraft mc) {
        try {
            var f = Start.class.getDeclaredField("lista");
            f.setAccessible(true);
            Lista l = (Lista)f.get(mc.screen);
            if (l.duze.size() < 9 && l.duze.stream().noneMatch(o -> o.napis.get().equals("Party"))) {
                l.duze.add(4, new Lista.Pozycja(Ikony.DYMEK, () -> "Party", "zagraj ze znajomymi", () -> {}));
            }
            for (int w : new int[]{320,640,854,1024,1280,1920,2560,3840})
                for (int h = 240; h <= 2160; h += 5)
                    for (int i = 0; i < 3; i++) {
                        Lista q = new Lista();
                        for (int j = 0; j < (i==1?12:10); j++) { if (j == 1 || j == 6 || j == 8) q.przerwa(); q.dodaj(null, "test", () -> {}); }
                        q.dopasuj(w,h,pl.licho.Styl.skala(Math.min(h,w*3/4),1),i==1,i==2);
                        if (q.gora < 2*q.piksel || q.y + q.wysokosc() > q.dolY - (i==2 ? 51 : 21)) throw new AssertionError(w+"x"+h);
                    }
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
