package pl.licho.konto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.licho.Styl;
import pl.licho.Zegar;
import pl.licho.mixin.SkinTextureDownloaderAccessor;

/** Skin wybrany w launcherze Licho. W grze widać go od razu, a na kupione konto wgrywa się raz, gdy gracz założył go właśnie na nim. */
public final class Skorka {
    private static final Path PLIK = FabricLoader.getInstance().getGameDir().resolve("launcher").resolve("skin.json");
    private static final Path WGRANY = FabricLoader.getInstance().getConfigDir().resolve("licho-skin.json");
    private static final ClientAsset.Texture CIALO = new ClientAsset.ResourceTexture(Styl.id("skin_z_launchera"), Styl.id("skin_z_launchera"));
    static String adres = "https://api.minecraftservices.com/minecraft/profile/skins";
    /** Czy podmieniać skina na własnej postaci. Sprawdzane co klatkę, więc policzone raz na takt. */
    public static boolean widac;
    private static boolean jest, naKoncie, zajete;
    private static PlayerModelType rece = PlayerModelType.WIDE;
    private static String numer = "", konto = "", probowany = "";
    private static byte[] png;
    private static long zmiana = -1, nast;
    private static PlayerSkin wynik;
    private Skorka() { }

    public static PlayerSkin zaloz(PlayerSkin s) {
        if (!widac) return s;
        if (wynik == null || wynik.cape() != s.cape() || wynik.elytra() != s.elytra()) wynik = new PlayerSkin(CIALO, s.cape(), s.elytra(), rece, s.secure());
        return wynik;
    }

    /** Co dwie sekundy patrzy, czy w launcherze nie zmienił się skin. Czyta plik poza wątkiem gry. */
    public static void takt() {
        Minecraft mc = Minecraft.getInstance();
        boolean moj = konto.equals(mc.getUser().getProfileId().toString());
        widac = jest && (Konta.samNick() || moj && !naKoncie);
        if (jest && moj && !naKoncie && !numer.equals(probowany) && !Konta.samNick() && Konta.kupione()) { probowany = numer; wgraj(mc.getUser().getAccessToken(), png, rece == PlayerModelType.SLIM, numer); }
        if (zajete || Zegar.ms() < nast) return;
        nast = Zegar.ms() + 2000; zajete = true;
        Util.ioPool().execute(() -> {
            try {
                long z = Files.exists(PLIK) ? Files.getLastModifiedTime(PLIK).toMillis() : 0;
                if (z == zmiana) return;
                if (z == 0) { mc.execute(() -> { zmiana = 0; jest = false; }); return; }
                JsonObject o = JsonParser.parseString(Files.readString(PLIK)).getAsJsonObject();
                byte[] b = Files.readAllBytes(PLIK.resolveSibling("skin.png"));
                if (b.length > 100000) throw new IOException("za duży");
                String n = o.get("numer").getAsString(), k = o.has("konto") ? o.get("konto").getAsString() : "";
                boolean byl = Files.exists(WGRANY) && JsonParser.parseString(Files.readString(WGRANY)).getAsJsonObject().get("numer").getAsString().equals(n), cienki = o.has("cienki") && o.get("cienki").getAsBoolean();
                mc.execute(() -> { zmiana = z; nalej(b, cienki, n, k, byl); });
            } catch (IOException | RuntimeException e) { zmiana = -1; org.slf4j.LoggerFactory.getLogger("Licho").warn("Nie da się wczytać skina z launchera"); nast = Zegar.ms() + 30000; }
            finally { zajete = false; }
        });
    }
    private static void nalej(byte[] b, boolean cienki, String n, String k, boolean byl) {
        try {
            NativeImage i = NativeImage.read(new ByteArrayInputStream(b));
            if (i.getWidth() != 64 || i.getHeight() != 64 && i.getHeight() != 32) { i.close(); jest = false; return; }
            i = SkinTextureDownloaderAccessor.licho$popraw(i, "skin z launchera");
            Minecraft.getInstance().getTextureManager().register(CIALO.texturePath(), new DynamicTexture(() -> "licho skin", i));
            png = b; rece = cienki ? PlayerModelType.SLIM : PlayerModelType.WIDE; numer = n; konto = k; naKoncie = byl; wynik = null; jest = true;
        } catch (IOException | RuntimeException e) { jest = false; }
    }

    /** Ta sama prośba, którą wysyła strona minecraft.net. Klucz idzie tylko do Mojang i nigdzie się nie zapisuje. */
    private static void wgraj(String klucz, byte[] obraz, boolean cienki, String n) {
        Thread.ofVirtual().name("licho-skin").start(() -> {
            int kod = 0;
            try (HttpClient siec = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()) {
                String g = "licho" + java.util.UUID.randomUUID().toString().replace("-", ""); ByteArrayOutputStream c = new ByteArrayOutputStream();
                c.write(("--" + g + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + (cienki ? "slim" : "classic") + "\r\n--" + g + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                c.write(obraz); c.write(("\r\n--" + g + "--\r\n").getBytes(StandardCharsets.US_ASCII));
                kod = siec.send(HttpRequest.newBuilder(URI.create(adres)).timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + klucz).header("Content-Type", "multipart/form-data; boundary=" + g).POST(HttpRequest.BodyPublishers.ofByteArray(c.toByteArray())).build(), HttpResponse.BodyHandlers.discarding()).statusCode();
                if (kod == 200) { JsonObject o = new JsonObject(); o.addProperty("numer", n); Files.writeString(WGRANY, o.toString()); }
            } catch (IOException e) { kod = 0; } catch (InterruptedException e) { return; }
            boolean ok = kod == 200; if (!ok) org.slf4j.LoggerFactory.getLogger("Licho").warn("Skin nie wgrał się na konto (kod {})", kod);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> SystemToast.add(mc.getToastManager(), new SystemToast.SystemToastId(), Component.literal(pl.licho.Jezyk.t(ok ? "Skin wgrany" : "Skin nie wgrał się na konto")), Component.literal(pl.licho.Jezyk.t(ok ? "Inni zobaczą go za chwilę." : "Spróbuję przy następnym starcie."))));
        });
    }
}
