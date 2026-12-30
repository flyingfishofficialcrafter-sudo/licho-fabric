package pl.licho.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import pl.licho.Rys;
import pl.licho.Styl;
import pl.licho.ust.Modul;

/** Za ile znowu użyjesz perły, tarczy albo kuli wiatru. Tylko własne przedmioty. */
public final class Odnowienia extends Element {
    private static final class Jedno { Identifier id; int ile; ItemStack co; float zostalo; long koniec; }
    private static final List<Jedno> LISTA = new ArrayList<>();
    Odnowienia(Modul m) { super(m, 1, 1, 0, 118); }

    public static void dodaj(Identifier id, int ticki) {
        Minecraft mc = Minecraft.getInstance();
        if (ticki < 10) return;
        Jedno j = null;
        for (Jedno x : LISTA) if (x.id.equals(id)) j = x;
        if (j == null) { j = new Jedno(); j.id = id; LISTA.add(j); }
        j.ile = ticki; j.zostalo = 1; j.koniec = 0; j.co = null;
        for (int i = 0; i < mc.player.getInventory().getContainerSize() && j.co == null; i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (!s.isEmpty() && mc.player.getCooldowns().getCooldownGroup(s).equals(id)) j.co = s.copyWithCount(1);
        }
        if (j.co == null) j.co = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }
    public static void wyczysc() { LISTA.clear(); }

    @Override protected int coIleMs() { return 0; }
    @Override protected void odswiez() {
        Minecraft mc = Minecraft.getInstance();
        if (LISTA.isEmpty() || mc.player == null) return;
        long t = pl.licho.Zegar.ms();
        float d = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Jedno j : LISTA) {
            j.zostalo = mc.player.getCooldowns().getCooldownPercent(j.co, d);
            if (j.zostalo <= 0 && j.koniec == 0) j.koniec = t;
        }
        LISTA.removeIf(j -> j.koniec != 0 && t - j.koniec > 350);
    }
    @Override protected boolean pokaz() { return !LISTA.isEmpty(); }
    @Override protected void rysuj(Rys r) {
        w = 48; h = 66;
        if (LISTA.isEmpty()) { r.prost(0, 0, 48, 48, 0xC814110A); r.srodek("1,5", Styl.DUZA, 24, 17, kolWartosci.kolor()); r.prost(0, 48, 24, 4, kolEtykiety.kolor()); return; }
        int x = 0, k = kolEtykiety.kolor();
        for (Jedno j : LISTA) {
            boolean gotowe = j.koniec != 0;
            r.prost(x, 0, 48, 48, gotowe ? k : 0xC814110A);
            Hud.przedmiot(r, j.co, x + 8, 8);
            if (!gotowe) {
                r.prost(x, 0, 48, Math.round(48 * j.zostalo), 0x9014110A);
                r.prost(x, 48, Math.round(48 * (1 - j.zostalo)), 4, k);
                float s = j.zostalo * j.ile / 20;
                String n = s >= 10 ? Integer.toString(Mth.ceil(s)) : String.format(java.util.Locale.ROOT, "%.1f", s).replace('.', ',');
                r.cien(Styl.napis(n, Styl.DUZA, r.skala), Styl.DUZA, x + 24 - r.szer(n, Styl.DUZA) / 2, 58, kolWartosci.kolor(), cien.v);
            }
            x += 56;
        }
        w = x - 8; h = 74;
    }
}
