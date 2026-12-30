package pl.licho.konto;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Odbiera gracza ze strony Microsoftu. Przeglądarka odsyła jednorazowy kod pod adres, który widać tylko na tym komputerze. */
final class Powrot implements AutoCloseable {
    private static final Pattern PROSBA = Pattern.compile("^GET /\\?([^ #]+) HTTP/1\\.[01]\r\n");
    final String adres, znak = losowe(24), sekret = losowe(48);
    private final List<ServerSocket> drzwi = new ArrayList<>();
    private final AtomicInteger naraz = new AtomicInteger();
    private String kod, blad;

    Powrot() throws IOException {
        ServerSocket a = new ServerSocket(0, 16, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}));
        drzwi.add(a); adres = "http://localhost:" + a.getLocalPort();
        // „localhost” bywa też adresem nowego typu, a przeglądarka może zacząć od niego
        byte[] szosty = new byte[16]; szosty[15] = 1;
        try { drzwi.add(new ServerSocket(a.getLocalPort(), 16, InetAddress.getByAddress(szosty))); } catch (IOException ignored) { }
        for (ServerSocket s : drzwi) Thread.ofVirtual().name("licho-powrot").start(() -> sluchaj(s));
    }
    private static String losowe(int n) { byte[] b = new byte[n]; new SecureRandom().nextBytes(b); return tekst(b); }
    private static String tekst(byte[] b) { return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
    /** Skrót sekretu. Kod podsłuchany bez samego sekretu jest bezużyteczny. */
    String skrot() { try { return tekst(MessageDigest.getInstance("SHA-256").digest(sekret.getBytes(StandardCharsets.US_ASCII))); } catch (GeneralSecurityException e) { throw new IllegalStateException(e); } }

    /** Kod ze strony albo null, gdy jeszcze go nie ma. */
    synchronized String sprawdz() throws Microsoft.Blad { if (blad != null) throw new Microsoft.Blad(blad); return kod; }
    private synchronized void koniec(String k, String b) { if (kod == null && blad == null) { kod = k; blad = b; } }

    private void sluchaj(ServerSocket s) {
        while (!s.isClosed()) try {
            Socket c = s.accept();
            if (naraz.get() > 30) { c.close(); continue; }
            naraz.incrementAndGet();
            Thread.ofVirtual().name("licho-powrot").start(() -> { try (c) { obsluz(c); } catch (IOException | RuntimeException ignored) { } finally { naraz.decrementAndGet(); } });
        } catch (IOException e) { return; }
    }
    private void obsluz(Socket c) throws IOException {
        c.setSoTimeout(4000); InputStream i = c.getInputStream(); byte[] b = new byte[16384]; int n = 0, k; String t = "";
        while (n < b.length && (k = i.read(b, n, b.length - n)) > 0) { n += k; t = new String(b, 0, n, StandardCharsets.US_ASCII); if (t.contains("\r\n\r\n")) break; }
        Matcher m = PROSBA.matcher(t); Map<String, String> q = new HashMap<>();
        if (m.find()) for (String x : m.group(1).split("&")) { int r = x.indexOf('='); if (r > 0) q.put(x.substring(0, r), URLDecoder.decode(x.substring(r + 1), StandardCharsets.UTF_8)); }
        OutputStream o = c.getOutputStream();
        if (!znak.equals(q.get("state"))) odpowiedz(o, "404 Not Found", "");
        else if (q.containsKey("error")) { odpowiedz(o, "200 OK", strona("Nie zalogowano", "Wróć do Licho i spróbuj jeszcze raz.")); koniec(null, q.get("error").equals("access_denied") ? "Logowanie odrzucone na stronie Microsoftu." : "Microsoft nie przyjął logowania."); }
        else if (!q.getOrDefault("code", "").isEmpty()) { odpowiedz(o, "200 OK", strona("Wróć do Licho", "Możesz zamknąć tę kartę.")); koniec(q.get("code"), null); }
        else odpowiedz(o, "404 Not Found", "");
    }
    private static void odpowiedz(OutputStream o, String stan, String t) throws IOException {
        byte[] c = t.getBytes(StandardCharsets.UTF_8);
        o.write(("HTTP/1.1 " + stan + "\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + c.length + "\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Content-Type-Options: nosniff\r\nContent-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        o.write(c); o.flush();
    }
    private static String strona(String t, String p) {
        return "<!doctype html><html lang=pl><meta charset=utf-8><title>Licho Client</title><style>body{margin:0;height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;background:#14110a;color:#f4efdc;font:20px/1.5 system-ui,sans-serif}svg{width:192px;margin-bottom:28px}h1{margin:0;font-size:36px;color:#f2cb2e}p{margin:6px 0 0}</style>"
            + "<svg viewBox='0 0 12 7' shape-rendering=crispEdges><path fill=#f2cb2e d='M3 0h6v1h2v1h1v3h-1v1H9v1H3V6H1V5H0V2h1V1h2z'/><path fill=#14110a d='M5 1h2v5H5z'/></svg><h1>" + t + "</h1><p>" + p + "</p><script>history.replaceState(null,'','/')</script></html>";
    }
    @Override public void close() { for (ServerSocket s : drzwi) try { s.close(); } catch (IOException ignored) { } }
}
