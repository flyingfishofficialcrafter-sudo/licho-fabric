package pl.licho.powtorki;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;
import pl.licho.mixin.WindowAccessor;

/** Zapisuje powtórkę jako film: klatka po klatce, więc wychodzi równo nawet na słabym komputerze. */
final class Film {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ByteBuffer KONIEC = ByteBuffer.allocate(0);
    static String ffmpeg; private static boolean szukany, karta;

    final int w, h, fps, probki; final double od, doo; final File plik;
    private final Powtorka p; private final int oknoW, oknoH;
    private final ArrayBlockingQueue<ByteBuffer> pelne = new ArrayBlockingQueue<>(4), puste = new ArrayBlockingQueue<>(6);
    private final long start = System.nanoTime(); private final Thread watek;
    private volatile String blad; private int klatki, wszystkich, bufory; private boolean gra, skonczony; private volatile boolean przerwany; private int fbo = -1;

    Film(Powtorka p, int w, int h, int fps, boolean rozmycie, double od, double doo) {
        this.p = p; this.w = w; this.h = h; this.fps = fps; this.od = od; this.doo = doo; probki = rozmycie && ffmpeg() ? 4 : 1;
        File f = new File(MC.gameDirectory, "filmy"); f.mkdirs();
        plik = new File(f, "Licho " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss")) + (ffmpeg() ? ".mp4" : ".avi"));
        oknoW = MC.getWindow().getWidth(); oknoH = MC.getWindow().getHeight();
        p.skocz(od); p.stoi = false; rozmiar(w, h);
        watek = new Thread(this::pisz, "Licho film"); watek.setPriority(Thread.NORM_PRIORITY - 1); watek.start();
    }
    private static void rozmiar(int w, int h) { WindowAccessor o = (WindowAccessor) (Object) MC.getWindow(); o.licho$szer(w); o.licho$wys(h); MC.resizeDisplay(); }

    /** Program ffmpeg robi mały plik mp4. Bez niego powstaje zwykłe avi, które też da się wrzucić i zmontować. */
    static synchronized boolean ffmpeg() {
        if (szukany) return ffmpeg != null; szukany = true;
        String nazwa = System.getProperty("os.name", "").startsWith("Windows") ? "ffmpeg.exe" : "ffmpeg";
        List<File> gdzie = new ArrayList<>(List.of(new File(MC.gameDirectory, nazwa)));
        for (String s : System.getenv().getOrDefault("PATH", "").split(File.pathSeparator)) if (!s.isBlank()) gdzie.add(new File(s, nazwa));
        for (File f : gdzie) if (f.isFile()) { ffmpeg = f.getAbsolutePath(); break; }
        if (ffmpeg != null) try {
            Process t = new ProcessBuilder(ffmpeg, "-v", "quiet", "-f", "lavfi", "-i", "color=s=320x240:d=0.1", "-c:v", "h264_nvenc", "-f", "null", "-").redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            if (t.waitFor(4, TimeUnit.SECONDS)) karta = t.exitValue() == 0; else t.destroy();
        } catch (IOException e) { ffmpeg = null; } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return ffmpeg != null;
    }

    /** O ile przesunąć powtórkę przed następną klatką. Na początku świat stoi i spokojnie się wczytuje. */
    double krok() {
        if (!gra) { if (System.nanoTime() - start < 2_500_000_000L) return 0; gra = true; return 0; }
        return 1000. / fps / probki * p.tempo();
    }
    float postep() { return (float) Math.min(1, Math.max(0, (p.widac() - od) / Math.max(1, doo - od))); }

    void klatka() {
        RenderTarget c = MC.getMainRenderTarget();
        if (gra && blad == null && !przerwany && c.width == w && c.height == h) {
            pobierz(c.getColorTexture()); klatki++;
            if (p.t >= p.opis.dlugosc || p.widac() >= doo) { koniec(); return; }
        }
        podglad(c.getColorTexture()); if (c.width != w || c.height != h) rozmiar(w, h);
        if (blad != null || przerwany) koniec();
    }
    private void pobierz(GpuTexture t) {
        ByteBuffer cel = puste.poll();
        if (cel == null) { if (bufory < 5) { bufory++; cel = MemoryUtil.memAlloc(w * h * 4); } else try { while (cel == null && blad == null) cel = puste.poll(100, TimeUnit.MILLISECONDS); } catch (InterruptedException e) { return; } }
        if (cel == null) return; ByteBuffer b = cel; b.clear();
        GpuBuffer g = RenderSystem.getDevice().createBuffer(() -> "Licho film", 9, (long) w * h * 4); CommandEncoder e = RenderSystem.getDevice().createCommandEncoder(); boolean[] ok = {false};
        e.copyTextureToBuffer(t, g, 0L, () -> { try (GpuBuffer.MappedView m = e.mapBuffer(g, true, false)) { b.put(m.data().slice(0, w * h * 4)); } g.close(); ok[0] = true; }, 0);
        GL11.glFinish(); for (int i = 0; i < 500 && !ok[0]; i++) RenderSystem.executePendingTasks();
        b.flip(); if (!ok[0]) { puste.add(b); return; }
        try { while (blad == null && !pelne.offer(b, 100, TimeUnit.MILLISECONDS)) ; } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
    }
    /** W oknie widać robioną klatkę zmniejszoną do okna i żółty pasek postępu. */
    private void podglad(GpuTexture t) {
        if (fbo < 0) fbo = GL30.glGenFramebuffers();
        float s = Math.min(oknoW / (float) w, (oknoH - 12) / (float) h); int sw = Math.round(w * s), sh = Math.round(h * s), x = (oknoW - sw) / 2, y = 12 + (oknoH - 12 - sh) / 2;
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo); GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, ((GlTexture) t).glId(), 0);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0); GlStateManager._colorMask(true, true, true, true); GlStateManager._disableScissorTest();
        GL11.glClearColor(.078f, .067f, .039f, 1); GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, x, y, x + sw, y + sh, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        GlStateManager._enableScissorTest(); GlStateManager._scissorBox(0, 0, Math.max(1, Math.round(oknoW * postep())), 12); GL11.glClearColor(.949f, .796f, .18f, 1); GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GlStateManager._disableScissorTest(); GL11.glClearColor(0, 0, 0, 0); GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
    }
    void przerwij() { przerwany = true; koniec(); }
    private void koniec() {
        if (skonczony) return; skonczony = true; p.film = null; p.stoi = true;
        if (fbo >= 0) { GL30.glDeleteFramebuffers(fbo); fbo = -1; }
        int[] a = {oknoW}, b = {oknoH}; org.lwjgl.glfw.GLFW.glfwGetFramebufferSize(MC.getWindow().handle(), a, b); rozmiar(Math.max(1, a[0]), Math.max(1, b[0])); boolean zle = przerwany;
        net.minecraft.util.Util.ioPool().execute(() -> {
            try { while (blad == null && !pelne.offer(KONIEC, 100, TimeUnit.MILLISECONDS)) ; watek.join(60_000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            for (ByteBuffer x; (x = puste.poll()) != null; ) MemoryUtil.memFree(x); for (ByteBuffer x; (x = pelne.poll()) != null; ) if (x != KONIEC) MemoryUtil.memFree(x);
            if (zle) plik.delete();
            MC.execute(() -> p.ekran.poFilmie(zle ? "Przerwane. Film się nie zapisał." : blad != null ? "Film się nie zapisał: " + blad : "", zle || blad != null ? null : plik));
        });
    }

    // ------------------------------------------------------------------ plik
    private void pisz() {
        try { if (ffmpeg()) mp4(); else avi(); } catch (IOException | RuntimeException e) { Nagrywanie.LOG.error("Film się nie zapisał", e); blad = "brakuje miejsca na dysku albo ffmpeg nie działa"; } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
    private void mp4() throws IOException, InterruptedException {
        List<String> a = new ArrayList<>(List.of(ffmpeg, "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-r", "" + fps * probki, "-i", "-", "-vf", "vflip," + (probki > 1 ? "tmix=frames=" + probki + ",fps=" + fps + "," : "") + "format=yuv420p"));
        if (karta) a.addAll(List.of("-c:v", "h264_nvenc", "-preset", "p5", "-rc", "vbr", "-cq", "20", "-b:v", "0")); else a.addAll(List.of("-c:v", "libx264", "-preset", "veryfast", "-crf", "19"));
        a.addAll(List.of("-movflags", "+faststart", plik.getAbsolutePath()));
        Process f = new ProcessBuilder(a).redirectErrorStream(true).redirectOutput(new File(plik.getParentFile(), "ffmpeg.log")).start();
        try (WritableByteChannel o = Channels.newChannel(f.getOutputStream())) { for (ByteBuffer b; (b = pelne.take()) != KONIEC; ) { while (b.hasRemaining()) o.write(b); puste.add(b); } } catch (IOException e) { f.destroy(); throw e; }
        if (f.waitFor() != 0) throw new IOException("ffmpeg zwrócił " + f.exitValue()); new File(plik.getParentFile(), "ffmpeg.log").delete();
    }
    private static void s(ByteBuffer b, String s) { b.put(s.getBytes(StandardCharsets.US_ASCII)); }
    /** AVI ze zdjęciami JPG w środku. Czyta je każdy program do montażu. */
    private void avi() throws IOException, InterruptedException {
        List<int[]> spis = new ArrayList<>(); byte[] wiersz = new byte[w * 4], wiersz2 = new byte[w * 4]; ByteBuffer[] jpg = {MemoryUtil.memAlloc(w * h * 2)}; int najw = 0;
        try (RandomAccessFile f = new RandomAccessFile(plik, "rw"); STBIWriteCallback zapis = STBIWriteCallback.create((c, dane, ile) -> {
            if (jpg[0].remaining() < ile) { ByteBuffer n = MemoryUtil.memAlloc(jpg[0].capacity() * 2 + ile); jpg[0].flip(); n.put(jpg[0]); MemoryUtil.memFree(jpg[0]); jpg[0] = n; } jpg[0].put(MemoryUtil.memByteBuffer(dane, ile)); })) {
            f.setLength(0); f.write(new byte[224]); long od = 220; int n = 0;
            for (ByteBuffer b; (b = pelne.take()) != KONIEC; ) {
                for (int y = 0; y < h / 2; y++) { int g = y * w * 4, d = (h - 1 - y) * w * 4; b.get(g, wiersz); b.get(d, wiersz2); b.put(g, wiersz2); b.put(d, wiersz); }
                jpg[0].clear(); STBImageWrite.stbi_write_jpg_to_func(zapis, 0, w, h, 4, b, 92); jpg[0].flip(); puste.add(b);
                int dl = jpg[0].remaining(); long gdzie = f.getFilePointer(); if (gdzie > 3_900_000_000L) { blad = "bez ffmpeg film może mieć najwyżej 4 GB"; break; }
                ByteBuffer g = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN); s(g, "00dc"); g.putInt(dl); f.write(g.array()); f.getChannel().write(jpg[0]); if ((dl & 1) == 1) f.write(0);
                spis.add(new int[]{(int) (gdzie - od), dl}); najw = Math.max(najw, dl); n++;
            }
            long kon = f.getFilePointer(); ByteBuffer x = ByteBuffer.allocate(8 + n * 16).order(ByteOrder.LITTLE_ENDIAN); s(x, "idx1"); x.putInt(n * 16); for (int[] i : spis) { s(x, "00dc"); x.putInt(16).putInt(i[0]).putInt(i[1]); } f.write(x.array()); long all = f.getFilePointer();
            ByteBuffer g = ByteBuffer.allocate(224).order(ByteOrder.LITTLE_ENDIAN);
            s(g, "RIFF"); g.putInt((int) (all - 8)); s(g, "AVI LIST"); g.putInt(192); s(g, "hdrlavih"); g.putInt(56).putInt(1_000_000 / fps).putInt(najw * fps).putInt(0).putInt(0x10).putInt(n).putInt(0).putInt(1).putInt(najw).putInt(w).putInt(h).putLong(0).putLong(0);
            s(g, "LIST"); g.putInt(116); s(g, "strlstrh"); g.putInt(56); s(g, "vidsMJPG"); g.putInt(0).putInt(0).putInt(0).putInt(1).putInt(fps).putInt(0).putInt(n).putInt(najw).putInt(-1).putInt(0).putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
            s(g, "strf"); g.putInt(40).putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 24); s(g, "MJPG"); g.putInt(w * h * 3).putInt(0).putInt(0).putInt(0).putInt(0);
            s(g, "LIST"); g.putInt((int) (kon - 220)); s(g, "movi"); f.seek(0); f.write(g.array());
        } finally { MemoryUtil.memFree(jpg[0]); }
    }
}
