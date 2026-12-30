package pl.licho;

import com.mojang.blaze3d.pipeline.RenderPipeline;

/**
 * Własne shadery Licha. Gdy karta albo sterownik któregoś nie przyjmie, gra i tak ma się uruchomić:
 * wyłącza się tylko ta jedna rzecz, a w jej miejsce wchodzi to, co rysuje zwykła gra.
 */
public final class Potoki {
    public enum Grupa { BRON, SWIATLO, NIEBO, TAPETY, PASKI, PODGLAD, POGODA; public boolean zle; }
    public static final Grupa BRON = Grupa.BRON, SWIATLO = Grupa.SWIATLO, NIEBO = Grupa.NIEBO, TAPETY = Grupa.TAPETY, PASKI = Grupa.PASKI, PODGLAD = Grupa.PODGLAD, POGODA = Grupa.POGODA;
    private Potoki() { }

    private static Grupa grupa(String n) {
        if (n.startsWith("tapeta_") || n.startsWith("scena_")) return TAPETY;
        if (n.startsWith("niebo") || n.startsWith("zywe_") || n.startsWith("kafel_")) return NIEBO;
        if (n.startsWith("podglad")) return PODGLAD;
        return switch (n) { case "swiatlo", "dekal", "aura", "aura_ziemia", "cialo", "cialo_duch", "obrys_postaci", "obrys_dol1", "obrys_dol2" -> SWIATLO; case "paski" -> PASKI; case "pogoda" -> POGODA; case "bron", "bron_blask", "piksele", "reka", "reka_blask", "ciecie", "ciecie_blask", "blask_dol", "blask_ekran" -> BRON; default -> null; };
    }
    public static void odNowa() { for (Grupa g : Grupa.values()) g.zle = false; }
    /** Zwraca true, gdy gra ma uznać shader za dobry i wczytywać dalej. */
    public static boolean sprawdz(RenderPipeline p, boolean dobry) {
        var n = p.getLocation();
        if (dobry || !n.getNamespace().equals("licho")) return dobry;
        Grupa g = grupa(n.getPath().substring(n.getPath().indexOf('/') + 1));
        if (g == null) return false;
        g.zle = true;
        org.slf4j.LoggerFactory.getLogger("licho").warn("Karta nie przyjęła shadera {}, więc wyłączam: {}", n, g);
        return true;
    }
}
