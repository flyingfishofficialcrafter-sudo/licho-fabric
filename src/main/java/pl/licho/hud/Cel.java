package pl.licho.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.Walka;
import pl.licho.ust.Modul;
import pl.licho.ust.Opcja;

/** Kogo właśnie bijesz. Pokazuje tylko to, co i tak widać: skórę, nick, zbroję i rzeczy w rękach. */
final class Cel extends Element {
    private static final EquipmentSlot[] POLA = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private final Opcja.Tak moby, zbroja, totemy;
    private final ItemStack[] rzeczy = new ItemStack[6];
    private int ile;
    private boolean czytane;
    private String nazwa = "";
    private LivingEntity kto;
    private long od;

    Cel(Modul m) {
        super(m, 1, 1, 260, 60);
        moby = m.tak("moby", "Także zwierzęta i potwory", false); zbroja = m.tak("zbroja", "Zbroja i rzeczy w rękach", true); totemy = m.tak("totemy", "Ile totemów mu pękło", true);
    }
    @Override protected int coIleMs() { return 50; }
    @Override protected void odswiez() {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity c = Walka.cel instanceof LivingEntity l && mc.player != null && (l instanceof Player || moby.v) && !l.isInvisibleTo(mc.player) ? l : null;
        if (c != kto) { kto = c; od = pl.licho.Zegar.ms(); ile = 0; czytane = false; }
        if (c == null || czytane && !mc.player.hasLineOfSight(c)) return;
        czytane = true; nazwa = c.getName().getString(); ile = 0;
        for (EquipmentSlot p : POLA) { ItemStack s = c.getItemBySlot(p); if (!s.isEmpty()) rzeczy[ile++] = s; }
    }
    @Override protected boolean pokaz() { return kto != null; }
    @Override protected void rysuj(Rys r) {
        String n = kto == null ? "Przeciwnik" : nazwa;
        int ce = kto == null ? 0 : Walka.combo, t = kto == null || !totemy.v ? 0 : Walka.totemy(kto);
        boolean glowa = kto instanceof AbstractClientPlayer;
        int x = glowa ? 76 : 16, dl = r.szer(n, Styl.DUZA), rz = zbroja.v ? ile * 28 : 0;
        String c = ce > 1 ? "combo " + ce : "", to = t > 0 ? "totemy " + t : "";
        int dol = r.szer(c, Styl.MALA) + (to.isEmpty() ? 0 : r.szer(to, Styl.MALA) + 14);
        w = Math.max(190, x + Math.max(dl, Math.max(rz, dol)) + 16); h = zbroja.v ? 82 : 60;
        float u = Math.min(1, (pl.licho.Zegar.ms() - od) / 140f);
        int sz = kto == null ? w : Math.round(w * (float) Math.ceil(u * 6) / 6);
        r.prost(0, 0, sz, h, 0xD814110A);
        r.prost(0, h, sz, 3, kolEtykiety.kolor());
        if (u < 1 && kto != null) return;
        if (glowa) PlayerFaceRenderer.draw(r.g, ((AbstractClientPlayer) kto).getSkin(), 12, h / 2 - 26, 52);
        r.duzy(n, x, 12, kolWartosci.kolor());
        if (zbroja.v) for (int i = 0; i < ile; i++) { r.g.pose().pushMatrix(); r.g.pose().translate(x + i * 28, 32); r.g.pose().scale(1.5f, 1.5f); r.g.renderItem(rzeczy[i], 0, 0); r.g.pose().popMatrix(); }
        int y = h - 20;
        r.maly(c, x, y, kolEtykiety.kolor());
        if (!to.isEmpty()) r.maly(to, x + (c.isEmpty() ? 0 : r.szer(c, Styl.MALA) + 14), y, Styl.CZERWONY);
        if (c.isEmpty() && to.isEmpty()) r.maly("pierwszy cios", x, y, Styl.SZARY);
    }
}
