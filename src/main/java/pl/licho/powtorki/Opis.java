package pl.licho.powtorki;

import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;

/** To, co wiadomo o jednym nagraniu: mały plik obok niego. */
public final class Opis {
    public static final class Znacznik { public int t; public String co = "moment"; }
    public static final class Ujecie { public int t; public double x, y, z; public float yaw, pitch, fov = 70, tempo = 1; }
    private static final Gson GSON = new Gson();

    public String nazwa = "", nick = "", gra = "1.21.11";
    public UUID uuid;
    public long data;
    public int dlugosc, poczatek;
    public boolean zachowaj;
    public List<Znacznik> znaczniki = new ArrayList<>();
    public List<Ujecie> ujecia = new ArrayList<>();
    public transient File plik;

    static File folder() { File f = new File(Minecraft.getInstance().gameDirectory, "powtorki"); f.mkdirs(); return f; }
    File obok(String kon) { return new File(plik.getParentFile(), plik.getName().substring(0, plik.getName().length() - 6) + kon); }

    synchronized void zapisz() {
        try {
            Path p = obok(".json").toPath(), n = obok(".json.nowy").toPath();
            Files.writeString(n, GSON.toJson(this)); Files.move(n, p, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { Nagrywanie.LOG.warn("Nie zapisał się opis powtórki", e); }
    }
    static Opis czytaj(File plik) {
        Opis o = null; File j = new File(plik.getParentFile(), plik.getName().substring(0, plik.getName().length() - 6) + ".json");
        try { if (j.exists()) o = GSON.fromJson(Files.readString(j.toPath()), Opis.class); } catch (IOException | RuntimeException e) { Nagrywanie.LOG.warn("Zepsuty opis powtórki {}", plik.getName()); }
        if (o == null) { o = new Opis(); o.nazwa = plik.getName(); o.data = plik.lastModified(); }
        if (o.znaczniki == null) o.znaczniki = new ArrayList<>(); if (o.ujecia == null) o.ujecia = new ArrayList<>();
        o.plik = plik; return o;
    }
    static List<Opis> wszystkie() {
        List<Opis> l = new ArrayList<>(); File[] f = folder().listFiles((d, n) -> n.endsWith(".licho"));
        if (f != null) for (File x : f) if (!Nagrywanie.pisze(x)) l.add(czytaj(x));
        l.sort((a, b) -> Long.compare(b.data, a.data)); return l;
    }
    void usun() { for (String k : new String[]{".licho", ".json", ".jpg", ".png"}) obok(k).delete(); }
    int ile(String co) { int n = 0; for (Znacznik z : znaczniki) if (z.co.equals(co)) n++; return n; }
}
