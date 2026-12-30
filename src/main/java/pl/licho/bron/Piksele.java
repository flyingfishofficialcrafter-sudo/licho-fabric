package pl.licho.bron;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Bronie jak z Minecrafta: ikona 16x16 w pasku i ta sama broń jako model 3D z klocków w ręce. Ikony: bronie/miecze.py, modele: bronie/modele3d.py, zapis: bronie/eksport.py. */
public final class Piksele {
    /** Rzędy palety: siedem materiałów gry, pięć barw Licha i kolor gracza. */
    static final int LICHO = 7, WLASNY = 12, RZEDY = 13, IKONA = 16;
    public static final int ILE;
    static final Identifier PALETA = Styl.id("bron_paleta"), IKONY = Styl.id("bron_ikony");

    /** Część modelu 3D: gotowe ścianki w centymetrach, każda w jednym kolorze z palety. */
    static final class Czesc {
        final String id; final float ox, oy; private final float[] sciany;
        private Czesc(DataInputStream d) throws IOException {
            id = d.readUTF(); ox = d.readFloat(); oy = d.readFloat();
            int n = d.readInt();
            sciany = new float[n * 32];
            float[] m = new float[12];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < 12; j++) m[j] = d.readShort() / 300f;
                float kod = d.readUnsignedByte(), f = d.readUnsignedByte(), nx = d.readByte() / 127f, ny = d.readByte() / 127f, nz = d.readByte() / 127f;
                for (int j = 0, o = i * 32; j < 4; j++) { for (int k = 0; k < 3; k++) sciany[o++] = m[j * 3 + k]; sciany[o++] = kod; sciany[o++] = f == 255 ? -1 : f / 250; sciany[o++] = nx; sciany[o++] = ny; sciany[o++] = nz; }
            }
        }
        /** Ściany jako czworokąty, po osiem liczb na róg: miejsce, kod koloru, położenie na ostrzu, normalna. */
        float[] sciany() { return sciany; }
    }
    static final class Rzecz {
        /** Początek i czubek ostrza; postac: ile kratek na postaci ma jeden centymetr. */
        final int nr; final float px, py, kx, ky, postac; final Czesc[] czesci; private final byte[] ikona;
        private Rzecz(int nr, DataInputStream d) throws IOException {
            this.nr = nr; px = d.readFloat(); py = d.readFloat(); kx = d.readFloat(); ky = d.readFloat(); postac = d.readFloat(); d.readFloat();
            ikona = d.readNBytes(IKONA * IKONA);
            czesci = new Czesc[d.readInt()];
            for (int i = 0; i < czesci.length; i++) czesci[i] = new Czesc(d);
        }
        private int kod(int x, int y) { return ikona[y * IKONA + x]; }
    }
    private static final Map<String, Rzecz> RZECZY = new HashMap<>();
    static {
        try (DataInputStream d = new DataInputStream(new BufferedInputStream(Piksele.class.getResourceAsStream("/assets/licho/bron/piksele.bin"), 1 << 16))) {
            for (int i = 0, n = d.readInt(); i < n; i++) { String id = d.readUTF(); RZECZY.put(id, new Rzecz(i, d)); }
        } catch (IOException e) { throw new IllegalStateException("Nie da się wczytać broni z pikseli", e); }
        ILE = RZECZY.size();
    }
    private Piksele() { }
    static boolean wl() { return Moduly.BRON_WYGLAD.v == 0; }
    /** Ikona w kolorze żelaza (miecz Licha w swoim), na przykład na pasku z nowościami. */
    public static void ikona(net.minecraft.client.gui.GuiGraphics g, int bron, int x, int y, int rozm) {
        odswiez();
        Rzecz z = rzecz(Bron.WSZYSTKIE[bron].id);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, IKONY, x, y, z.nr * IKONA, (z.nr == 2 ? LICHO : 3 + bron % 4) * IKONA, rozm, rozm, IKONA, IKONA, ILE * IKONA, RZEDY * IKONA, -1);
    }
    static Rzecz rzecz(String id) { return RZECZY.get(id); }

    private static NativeImage wzor;
    private static DynamicTexture paleta, ikony;
    private static int zrobione;
    /** Paleta i ikony na karcie. Ostatni rząd liczy się od nowa, gdy gracz zmieni swój kolor. */
    static void odswiez() {
        int k = Moduly.BRON_WLASNY.kolor() | 0xFF000000;
        if (paleta != null && k == zrobione) return;
        zrobione = k;
        if (paleta == null) {
            try (InputStream s = Piksele.class.getResourceAsStream("/assets/licho/textures/bron/paleta.png")) { wzor = NativeImage.read(s); } catch (IOException e) { throw new IllegalStateException("Nie ma palety broni", e); }
            paleta = new DynamicTexture(() -> "Licho: paleta broni", wzor);
            ikony = new DynamicTexture(() -> "Licho: ikony broni", new NativeImage(RZECZY.size() * IKONA, RZEDY * IKONA, true));
            var t = Minecraft.getInstance().getTextureManager();
            t.register(PALETA, paleta); t.register(IKONY, ikony);
        }
        for (int i = 0; i < 6; i++) wzor.setPixel(i, WLASNY, odcien(k, i));
        NativeImage o = ikony.getPixels();
        for (Rzecz r : RZECZY.values()) for (int j = 0; j < RZEDY; j++) for (int i = 0; i < IKONA * IKONA; i++) {
            int c = r.kod(i % IKONA, i / IKONA);
            o.setPixel(r.nr * IKONA + i % IKONA, j * IKONA + i / IKONA, c == 0 ? 0 : wzor.getPixel(c - 1, j));
        }
        paleta.upload(); ikony.upload();
    }
    private static int odcien(int k, int i) {
        float m = new float[] {.16f, .34f, .56f, .80f, 1, 1}[i], b = i == 5 ? .58f : 0;
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) { float v = (k >> s & 255) * m; o = o << 8 | Math.round(v + (255 - v) * b); }
        return o;
    }
    /** Kolor ostrza jako 0xRRGGBB, od najciemniejszego (0) do najjaśniejszego (5). */
    static int kolor(int rzad, int ton) { odswiez(); return wzor.getPixel(ton, rzad) & 0xFFFFFF; }
}
