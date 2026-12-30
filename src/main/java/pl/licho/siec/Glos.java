package pl.licho.siec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import pl.licho.ust.Moduly;

/**
 * Rozmowa w party. Mikrofon działa tylko wtedy, gdy jesteś w party i rozmowa jest włączona.
 * Dźwięk 24 kHz jest ściskany cztery razy (ADPCM), szyfrowany i wysyłany po 40 ms.
 */
public final class Glos {
    static final int HZ = 24000, RAMKA = 960;
    private static final AudioFormat MIK = new AudioFormat(48000, 16, 1, true, false), GLOSNIK = new AudioFormat(48000, 16, 2, true, false);
    private static volatile boolean trwa, wcisniety, wyciszony; private static volatile Thread mikrofon, glosnik;
    /** W teście nikt nie włącza cudzego mikrofonu. */
    static boolean bezMikrofonu;
    static volatile float poziom; static volatile long mowie; static volatile String problem = "";
    private static final class Mowca { final ConcurrentLinkedQueue<short[]> q = new ConcurrentLinkedQueue<>(); int ost = -1; boolean gra; volatile long kiedy; volatile float glosnosc = 1; short[] teraz; int gdzie; }
    private static final Map<Integer, Mowca> KTO = new ConcurrentHashMap<>();
    private Glos() { }

    static void start() { stop(); if (!Moduly.PARTY_GLOS.v) return; trwa = true; problem = ""; KTO.clear(); mikrofon = watek("Licho mikrofon", Glos::sluchaj); glosnik = watek("Licho rozmowa", Glos::graj); }
    static void stop() { trwa = false; poziom = 0; for (Thread w : new Thread[]{mikrofon, glosnik}) if (w != null) w.interrupt(); mikrofon = glosnik = null; KTO.clear(); }
    private static Thread watek(String n, Runnable r) { Thread w = new Thread(r, n); w.setDaemon(true); w.start(); return w; }
    static void tick() {
        Minecraft mc = Minecraft.getInstance(); int k = Moduly.PARTY_MOW.v;
        wcisniety = k != GLFW.GLFW_KEY_UNKNOWN && mc.isWindowActive() && (mc.screen == null || mc.screen instanceof EkranParty e && !e.pisze()) && (k < 8 ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), k) == 1 : com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), k));
        if (Party.jest() && Moduly.PARTY_GLOS.v != trwa) if (trwa) stop(); else start();
        for (Party.Osoba o : Party.OSOBY.values()) { Mowca m = KTO.get(o.nr); if (m != null) m.glosnosc = o.glosnosc; }
    }
    public static boolean wycisz() { wyciszony = !wyciszony; return !wyciszony; }
    static boolean wyciszony() { return wyciszony; }
    static boolean mowi(int nr) { Mowca m = KTO.get(nr); return m != null && System.currentTimeMillis() - m.kiedy < 250; }
    static boolean jaMowie() { return System.currentTimeMillis() - mowie < 250; }

    static List<String> mikrofony() { List<String> l = new ArrayList<>(); for (Mixer.Info i : AudioSystem.getMixerInfo()) if (AudioSystem.getMixer(i).isLineSupported(new DataLine.Info(TargetDataLine.class, MIK))) l.add(i.getName()); return l; }
    private static TargetDataLine otworz() throws LineUnavailableException {
        String n = Moduly.PARTY_MIK.v; if (!n.isEmpty()) for (Mixer.Info i : AudioSystem.getMixerInfo()) if (i.getName().equals(n)) try { return AudioSystem.getTargetDataLine(MIK, i); } catch (LineUnavailableException | IllegalArgumentException ignored) { }
        return AudioSystem.getTargetDataLine(MIK);
    }
    private static void sluchaj() {
        if (bezMikrofonu) return;
        Adpcm a = new Adpcm(); byte[] b = new byte[RAMKA * 4]; short[] s = new short[RAMKA]; long cicho = 0; int nr = 0; float przed = 0, wzm = 1; String ktory = Moduly.PARTY_MIK.v;
        while (trwa && Thread.currentThread() == mikrofon) {
            try (TargetDataLine l = otworz()) {
                l.open(MIK, b.length * 4); l.start(); problem = "";
                while (trwa && Thread.currentThread() == mikrofon && ktory.equals(Moduly.PARTY_MIK.v)) {
                    if (l.read(b, 0, b.length) < b.length) break; double suma = 0; float g = Moduly.PARTY_CZUL.f() / 100;
                    for (int i = 0; i < RAMKA; i++) { float v = (short) (b[i * 4] & 255 | b[i * 4 + 1] << 8) * .5f + (short) (b[i * 4 + 2] & 255 | b[i * 4 + 3] << 8) * .5f; przed += (v - przed) * .012f; v = (v - przed) * g; suma += v * v; s[i] = (short) Math.max(-32000, Math.min(32000, v)); }
                    float gl = (float) Math.sqrt(suma / RAMKA) / 32768; poziom = Math.max(gl, poziom * .8f); long t = System.currentTimeMillis();
                    boolean mowi = Moduly.PARTY_TRYB.v == 0 ? wcisniety : gl > Moduly.PARTY_PROG.f() / 1000; if (mowi) cicho = t + (Moduly.PARTY_TRYB.v == 0 ? 120 : 350); if (wyciszony || t > cicho) continue;
                    wzm += ((gl > .002f ? Math.min(4, .09f / gl) : 1) - wzm) * .06f; for (int i = 0; i < RAMKA; i++) s[i] = (short) Math.max(-32000, Math.min(32000, s[i] * wzm));
                    byte[] w = Party.zaszyfruj(a.scisnij(s, nr = nr + 1 & 0xFFFF)); if (w != null) { Lobby.wyslij(w); mowie = t; }
                }
                ktory = Moduly.PARTY_MIK.v;
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) { problem = "Nie widzę mikrofonu. Podłącz go albo pozwól grze z niego korzystać."; try { Thread.sleep(3000); } catch (InterruptedException x) { return; } }
        }
    }
    static void odbierz(byte[] b) {
        if (!trwa || b.length < 40) return; byte[] d = Party.odszyfruj(b, 1); if (d == null || d.length != 5 + RAMKA / 2) return; int nr = (d[3] & 255) << 8 | d[4] & 255; Mowca m = KTO.computeIfAbsent((int) b[0], x -> new Mowca());
        int r = nr - m.ost & 0xFFFF; if (m.ost >= 0 && r > 0xFF00) return; m.ost = nr; m.kiedy = System.currentTimeMillis(); m.q.add(Adpcm.rozpakuj(d)); while (m.q.size() > 8) m.q.poll();
    }
    private static void graj() {
        byte[] w = new byte[480 * 4]; float[] mix = new float[240];
        try (SourceDataLine l = AudioSystem.getSourceDataLine(GLOSNIK)) {
            l.open(GLOSNIK, w.length * 5); l.start(); float ost = 0;
            while (trwa && Thread.currentThread() == glosnik) {
                java.util.Arrays.fill(mix, 0); boolean cos = false;
                for (Mowca m : KTO.values()) {
                    // Trzy ramki zapasu na start, żeby głos nie rwał się przy zwykłych wahaniach sieci.
                    if (!m.gra) { if (m.q.size() < 3 && !(m.q.size() > 0 && System.currentTimeMillis() - m.kiedy > 100)) continue; m.gra = true; }
                    for (int i = 0; i < mix.length; i++) { if (m.teraz == null || m.gdzie == RAMKA) { m.teraz = m.q.poll(); m.gdzie = 0; if (m.teraz == null) { m.gra = false; break; } } mix[i] += m.teraz[m.gdzie++] * m.glosnosc; cos = true; }
                }
                float g = Moduly.PARTY_GLOSNOSC.f() / 100;
                for (int i = 0; i < mix.length; i++) { float v = mix[i] * g / 32768, n = (float) Math.tanh(v) * 32000; for (int j = 0; j < 2; j++) { int x = (int) (j == 0 ? (ost + n) / 2 : n), o = (i * 2 + j) * 4; w[o] = w[o + 2] = (byte) x; w[o + 1] = w[o + 3] = (byte) (x >> 8); } ost = n; }
                if (!cos && KTO.isEmpty()) { Thread.sleep(20); continue; } l.write(w, 0, w.length);
            }
        } catch (LineUnavailableException | IllegalArgumentException e) { problem = "Nie da się odtworzyć rozmowy na tych głośnikach."; } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** IMA ADPCM: cztery bity na próbkę. Każda ramka ma swój początek, więc zgubiona nie psuje następnych. */
    static final class Adpcm {
        private static final int[] KROK = new int[89], IND = {-1, -1, -1, -1, 2, 4, 6, 8};
        static { double k = 7; for (int i = 0; i < 89; i++) { KROK[i] = (int) k; k = Math.max(k + 1, k * 1.1); } KROK[88] = 32767; }
        private int p, i;
        byte[] scisnij(short[] s, int nr) {
            byte[] w = new byte[5 + s.length / 2]; w[0] = (byte) (p >> 8); w[1] = (byte) p; w[2] = (byte) i; w[3] = (byte) (nr >> 8); w[4] = (byte) nr;
            for (int n = 0; n < s.length; n++) { int d = s[n] - p, k = 0, st = KROK[i]; if (d < 0) { k = 8; d = -d; } if (d >= st) { k |= 4; d -= st; } if (d >= st >> 1) { k |= 2; d -= st >> 1; } if (d >= st >> 2) k |= 1; krok(k); w[5 + n / 2] |= (byte) ((n & 1) == 0 ? k : k << 4); }
            return w;
        }
        private void krok(int k) { int st = KROK[i], d = st >> 3; if ((k & 1) != 0) d += st >> 2; if ((k & 2) != 0) d += st >> 1; if ((k & 4) != 0) d += st; p = Math.max(-32768, Math.min(32767, (k & 8) != 0 ? p - d : p + d)); i = Math.max(0, Math.min(88, i + IND[k & 7])); }
        static short[] rozpakuj(byte[] w) { Adpcm a = new Adpcm(); a.p = (short) ((w[0] & 255) << 8 | w[1] & 255); a.i = Math.min(88, w[2] & 127); short[] s = new short[(w.length - 5) * 2]; for (int n = 0; n < s.length; n++) { a.krok((n & 1) == 0 ? w[5 + n / 2] & 15 : w[5 + n / 2] >> 4 & 15); s[n] = (short) a.p; } return s; }
    }
}
