package pl.licho.start;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.ust.Moduly;

/** Deszcz słychać tak długo, jak widać tapetę z deszczem. To te same nagrania, którymi pada w grze: co chwilę wchodzi następne, raz z lewej, raz z prawej. */
final class Szmer extends AbstractTickableSoundInstance {
    private static final SoundEvent DESZCZ = SoundEvent.createVariableRangeEvent(Styl.id("deszcz.0"));
    private static long widac = -99999, nastepny;
    private static float ile, wspolna;

    private Szmer() {
        super(DESZCZ, SoundSource.WEATHER, RandomSource.create());
        relative = true; attenuation = Attenuation.NONE; volume = Math.max(.001f, wspolna); pitch = .92f + random.nextFloat() * .16f;
        x = random.nextFloat() * 6 - 3; z = 2;
    }
    @Override public boolean canStartSilent() { return true; }
    @Override public void tick() {
        float cel = Zegar.ms() - widac < 700 ? ile * Moduly.START_GLOS.f() / 100 : 0;
        volume += (cel - volume) * .12f; wspolna = volume;
        if (cel == 0 && volume < .004f) stop();
    }
    /** Wołane przy każdym rysowaniu tapety. */
    static void deszcz(float moc) {
        long t = Zegar.ms(); if (t - widac > 1500) wspolna = 0;
        ile = moc; widac = t;
        if (moc <= 0 || Moduly.START_GLOS.v <= 0 || t < nastepny) return;
        nastepny = t + 450 + (long) (Math.random() * 350);
        Minecraft.getInstance().getSoundManager().play(new Szmer());
    }
    static void grzmot() { pl.licho.Dzwieki.pogoda("grzmot", .92f + (float) Math.random() * .16f, Moduly.START_GLOS.f() / 100); }
}
