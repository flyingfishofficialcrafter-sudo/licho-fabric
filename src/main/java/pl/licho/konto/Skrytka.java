package pl.licho.konto;

import com.sun.jna.platform.win32.Crypt32Util;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/** Szyfruje klucz logowania przez Windows. Odczyta go tylko to samo konto Windows na tym samym komputerze. */
final class Skrytka {
    private Skrytka() { }
    static boolean dziala() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win"); }
    static String zamknij(String s) {
        if (!dziala()) return "";
        try { return Base64.getEncoder().encodeToString(Crypt32Util.cryptProtectData(s.getBytes(StandardCharsets.UTF_8))); } catch (RuntimeException | LinkageError e) { return ""; }
    }
    static String otworz(String s) {
        if (!dziala() || s.isEmpty()) return "";
        try { return new String(Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(s)), StandardCharsets.UTF_8); } catch (RuntimeException | LinkageError e) { return ""; }
    }
}
