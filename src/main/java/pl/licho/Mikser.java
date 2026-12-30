package pl.licho;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import pl.licho.ust.Moduly;
import pl.licho.ust.Opcja;

/** Ścisza wybrane grupy dźwięków. Nigdy nie robi ich głośniejszych, niż przewidziała gra. */
public final class Mikser {
    private static final String[][] GRUPY = {
        {"entity.generic.explode", "entity.tnt.", "entity.creeper.primed", "entity.dragon_fireball.explode", "entity.wither.break_block"}, {"block.respawn_anchor."}, {"item.totem."}, {"item.elytra."}, {"entity.firework_rocket."},
        {"item.mace.", "entity.wind_charge.", "entity.breeze.wind_burst"}, {"entity.player.attack."}, {"weather.", "entity.lightning_bolt.", "item.trident.thunder"}, {"block.portal.", "block.end_portal.", "block.end_gateway."},
        {"block.piston.", "block.dispenser.", "block.crafter.", "entity.minecart."}, {"entity.villager.", "entity.wandering_trader."},
        {"entity.cow.", "entity.pig.", "entity.sheep.", "entity.chicken.", "entity.goat.", "entity.horse.", "entity.donkey.", "entity.cat.", "entity.wolf.", "entity.bee.", "entity.frog.", "entity.parrot.", "entity.camel.", "entity.llama."}};
    private static final Map<Identifier, Opcja.Liczba> KTORY = new HashMap<>();
    private static final Opcja.Liczba ZWYKLY = new Opcja.Liczba("", "", 0, 100, 1, 100, "");
    private Mikser() { }

    public static float ile(Identifier d) { return KTORY.computeIfAbsent(d, Mikser::grupa).f() / 100; }
    private static Opcja.Liczba grupa(Identifier d) {
        if (d.getNamespace().equals("minecraft")) for (int i = 0; i < GRUPY.length; i++) for (String p : GRUPY[i]) if (d.getPath().startsWith(p)) return Moduly.GL[i];
        return ZWYKLY;
    }
}
