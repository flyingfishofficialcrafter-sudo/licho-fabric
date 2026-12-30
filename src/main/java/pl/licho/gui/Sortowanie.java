package pl.licho.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.licho.Dzwieki;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Układa ekwipunek albo skrzynię zwykłymi kliknięciami, po kilka na tick, tak jak zrobiłby to gracz. Okien rysowanych przez serwer nie rusza. */
public final class Sortowanie {
    private static final Minecraft MC = Minecraft.getInstance();
    private static AbstractContainerMenu okno;
    private static List<Slot> pola = List.of();
    private static int zostalo;
    private Sortowanie() { }

    private static List<Slot> zakres(AbstractContainerMenu m, boolean gracza) {
        List<Slot> l = new ArrayList<>();
        for (Slot s : m.slots) {
            boolean moje = s.container instanceof Inventory;
            if (moje != gracza || moje && (s.getContainerSlot() < (Moduly.SORT_PASEK.v ? 0 : 9) || s.getContainerSlot() > 35)) continue;
            l.add(s);
        }
        l.sort(Comparator.comparingInt(s -> s.getContainerSlot()));
        return l;
    }
    /** Skrzynia z nazwą od serwera to zwykle menu z guzikami, więc układamy tylko prawdziwe skrzynie z gry. */
    public static boolean skrzynia(Screen e) {
        AbstractContainerMenu m = ((AbstractContainerScreen<?>) e).getMenu();
        return (m instanceof ChestMenu || m instanceof ShulkerBoxMenu || m instanceof HopperMenu || m instanceof DispenserMenu)
            && e.getTitle().getContents() instanceof TranslatableContents t && t.getKey().startsWith("container.");
    }
    public static boolean dziala(Screen e) { return Moduly.SORT.wl && e instanceof AbstractContainerScreen && !(e instanceof CreativeModeInventoryScreen) && MC.player != null && !MC.player.isSpectator(); }

    /** pod: pole pod myszką. Nad skrzynią układa skrzynię, w każdym innym miejscu ekwipunek. */
    public static boolean start(Screen e, Slot pod) { return start(e, pod == null ? !skrzynia(e) : pod.container instanceof Inventory); }
    public static boolean start(Screen e, boolean gracza) {
        if (!dziala(e) || !gracza && !skrzynia(e)) return false;
        AbstractContainerMenu m = ((AbstractContainerScreen<?>) e).getMenu();
        if (!m.getCarried().isEmpty()) return false;
        okno = m; pola = zakres(m, gracza); zostalo = 400;
        Dzwieki.klik();
        return true;
    }
    public static boolean pracuje() { return okno != null; }

    public static void tick() {
        if (okno == null) return;
        if (MC.player == null || MC.player.containerMenu != okno || !okno.getCarried().isEmpty()) { okno = null; return; }
        for (int i = 0; i < Moduly.SORT_TEMPO.v; i += 3) if (zostalo-- <= 0 || !krok()) { okno = null; return; }
    }
    private static void klik(Slot s) { MC.gameMode.handleInventoryMouseClick(okno.containerId, s.index, 0, ClickType.PICKUP, MC.player); }

    /** Jeden ruch: najpierw łączy niepełne stosy, potem stawia rzeczy po kolei. Zwraca false, gdy już nie ma co robić. */
    private static boolean krok() {
        for (int i = 0; i < pola.size(); i++) {
            ItemStack a = pola.get(i).getItem();
            if (a.isEmpty() || a.getCount() >= a.getMaxStackSize()) continue;
            for (int j = pola.size() - 1; j > i; j--) {
                ItemStack b = pola.get(j).getItem();
                if (b.isEmpty() || b.getCount() >= b.getMaxStackSize() || !ItemStack.isSameItemSameComponents(a, b)) continue;
                klik(pola.get(j)); klik(pola.get(i));
                if (!okno.getCarried().isEmpty()) klik(pola.get(j));
                return okno.getCarried().isEmpty();
            }
        }
        List<ItemStack> cel = new ArrayList<>();
        for (Slot s : pola) if (s.hasItem()) cel.add(s.getItem());
        cel.sort(KOLEJ);
        for (int i = 0; i < pola.size(); i++) {
            ItemStack jest = pola.get(i).getItem(), ma = i < cel.size() ? cel.get(i) : ItemStack.EMPTY;
            if (ma.isEmpty() || rowne(jest, ma)) continue;
            for (int j = i + 1; j < pola.size(); j++) if (rowne(pola.get(j).getItem(), ma)) {
                klik(pola.get(j)); klik(pola.get(i));
                if (!okno.getCarried().isEmpty()) klik(pola.get(j));
                return okno.getCarried().isEmpty();
            }
            return false;
        }
        return false;
    }
    private static boolean rowne(ItemStack a, ItemStack b) { return a.getCount() == b.getCount() && ItemStack.isSameItemSameComponents(a, b); }

    private static final List<Item> WALKA = List.of(Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.END_CRYSTAL, Items.RESPAWN_ANCHOR, Items.EXPERIENCE_BOTTLE, Items.WIND_CHARGE);
    /** Broń, zbroja, rzeczy do walki, mikstury, narzędzia, jedzenie, reszta, a klocki na końcu. */
    private static int dzial(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (id.endsWith("_sword") || id.endsWith("_spear") || id.equals("mace") || id.equals("trident") || id.equals("bow") || id.equals("crossbow") || id.equals("shield")) return 0;
        if (s.has(DataComponents.EQUIPPABLE) && s.isDamageableItem()) return 1;
        int w = WALKA.indexOf(s.getItem());
        if (w >= 0) return 2 + w;
        if (s.has(DataComponents.POTION_CONTENTS)) return id.endsWith("arrow") ? 21 : 20;
        if (id.endsWith("arrow")) return 21;
        if (s.isDamageableItem()) return 22;
        if (s.has(DataComponents.FOOD)) return 23;
        return s.getItem() instanceof BlockItem ? 25 : 24;
    }
    private static final Comparator<ItemStack> KOLEJ = Comparator.<ItemStack>comparingInt(Sortowanie::dzial).thenComparingInt(s -> Moduly.SORT_JAK.v == 1 ? -s.getCount() : 0)
        .thenComparing(s -> Moduly.SORT_JAK.v == 2 ? s.getHoverName().getString() : "").thenComparingInt(s -> -BuiltInRegistries.ITEM.getId(s.getItem())).thenComparingInt(ItemStack::getDamageValue).thenComparingInt(s -> s.getComponents().hashCode()).thenComparingInt(s -> -s.getCount());

    /** Mały guzik przy oknie. Miejsce liczy co klatkę, bo okno przesuwa się razem z książką przepisów. */
    public static final class Guzik extends AbstractWidget {
        private final AbstractContainerScreen<?> ekran;
        private final boolean gracza;
        private final java.util.function.IntSupplier lewo, gora;
        public Guzik(AbstractContainerScreen<?> e, boolean gracza, java.util.function.IntSupplier lewo, java.util.function.IntSupplier gora) {
            super(0, 0, 13, 11, Component.literal(pl.licho.Jezyk.t("Ułóż rzeczy"))); ekran = e; this.gracza = gracza; this.lewo = lewo; this.gora = gora;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(getMessage())); miejsce();
        }
        private void miejsce() { setX(lewo.getAsInt()); setY(gora.getAsInt()); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float d) {
            miejsce();
            int x = getX(), y = getY(), k = isHovered() ? Styl.CZERN : Styl.akcent;
            g.fill(x, y, x + 13, y + 11, 0xFF14110A); g.fill(x + 1, y + 1, x + 12, y + 10, isHovered() ? Styl.akcent : 0xFF3A301A);
            g.fill(x + 3, y + 3, x + 10, y + 4, k); g.fill(x + 3, y + 5, x + 8, y + 6, k); g.fill(x + 3, y + 7, x + 6, y + 8, k);
        }
        @Override public void onClick(MouseButtonEvent e, boolean dwa) { start(ekran, gracza); }
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager m) { }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }
}
