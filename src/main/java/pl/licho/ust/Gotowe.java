package pl.licho.ust;

import com.google.gson.JsonObject;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/** Gotowe ustawienia grafiki. Przed pierwszą zmianą zapamiętuje to, co było. */
public final class Gotowe {
    /** Ustawienia gry sprzed użycia gotowego zestawu, zapisywane razem z konfiguracją. */
    static JsonObject przed;
    static JsonObject przedLauncherem;
    public static boolean turbo, pvp;

    /** Profil przychodzi tylko z uruchomienia gry przez Licho. Osobna kopia chroni poprzedni zestaw Tune. */
    public static void zLaunchera() {
        String tryb = System.getProperty("licho.tempo", "");
        if (tryb.isEmpty()) return;
        // Ten sam profil co przy ostatnim starcie: zostaje to, co gracz potem ustawił w grze, także inny profil.
        if (tryb.equals(Konfig.tempoLaunchera) && !Konfig.tempoGry.isEmpty()) {
            System.setProperty("licho.tempo", Konfig.tempoGry);
            pvp = "pvp".equals(Konfig.tempoGry); turbo = pvp || "turbo".equals(Konfig.tempoGry);
            return;
        }
        Konfig.tempoLaunchera = tryb; wlacz(tryb);
    }
    private static void wlacz(String tryb) {
        pvp = "pvp".equals(tryb);
        boolean szybki = pvp || "turbo".equals(tryb) || "sprint".equals(tryb);
        if (!szybki && !"moje".equals(tryb)) return;
        turbo = pvp || "turbo".equals(tryb);
        Konfig.tempoGry = tryb; Konfig.zmieniono();
        if (!szybki && przedLauncherem == null) return;
        if (przedLauncherem == null) {
            przedLauncherem = zbierz(Minecraft.getInstance().options);
            if (przed != null) przedLauncherem.add("poprzedniZestaw", przed.deepCopy());
        }
        JsonObject kopia = przedLauncherem.deepCopy();
        kopia.remove("poprzedniZestaw");
        przed = kopia;
        if (szybki) {
            szybki(true, turbo);
            detaleSprint();
            if (turbo) Moduly.KLO_ODL.ustaw(8);
            if (pvp) Moduly.IST_MOBY.ustaw(8);
        } else {
            JsonObject starszy = przedLauncherem.getAsJsonObject("poprzedniZestaw");
            cofnij();
            przed = starszy;
            przedLauncherem = null;
        }
        Konfig.zmieniono();
        System.out.println("[Licho] " + tryb + " / " + Minecraft.getInstance().options.renderDistance().get() + " chunks");
    }
    public static String aktualny(){
        return switch(System.getProperty("licho.tempo","moje")){
            case "turbo" -> "Turbo";
            case "sprint" -> "Sprint";
            case "pvp" -> "PvP";
            default -> pl.licho.Jezyk.angielski()?"Custom":"Moje";
        };
    }
    public static void nastepny(){
        zmien(switch(System.getProperty("licho.tempo","moje")){
            case "turbo" -> "sprint"; case "sprint" -> "pvp"; case "pvp" -> "moje"; default -> "turbo";
        });
    }
    /** Zmiana kliknięta w launcherze, gdy gra już działa. */
    static void zmienZLaunchera(String t){ if(!java.util.Set.of("turbo","sprint","moje","pvp").contains(t))return; Konfig.tempoLaunchera=t; zmien(t); }
    public static void zmien(String t){
        if(!java.util.Set.of("turbo","sprint","moje","pvp").contains(t))return;
        System.setProperty("licho.tempo",t);
        wlacz(t);
        Minecraft.getInstance().options.broadcastOptions();
    }
    private Gotowe() { }

    static JsonObject zbierz(Options o) {
        JsonObject j = new JsonObject();
        j.addProperty("zasieg", o.renderDistance().get()); j.addProperty("symulacja", o.simulationDistance().get());
        j.addProperty("czastki", o.particles().get().ordinal()); j.addProperty("chmury", o.cloudStatus().get().ordinal());
        j.addProperty("cienie", o.entityShadows().get()); j.addProperty("istoty", o.entityDistanceScaling().get());
        j.addProperty("biomy", o.biomeBlendRadius().get()); j.addProperty("pogoda", o.weatherRadius().get());
        j.addProperty("winieta", o.vignette().get()); j.addProperty("swiatlo", o.ambientOcclusion().get());
        j.addProperty("vsync", o.enableVsync().get()); j.addProperty("limit", o.framerateLimit().get());
        JsonObject m = new JsonObject();
        for (Modul x : sterowane()) m.addProperty(x.id, x.wl);
        j.add("moduly", m);
        j.addProperty("arenaOdleglosc", Moduly.ARENA_ODL.v);
        j.addProperty("arenaAuto", Moduly.ARENA_AUTO.v);
        j.addProperty("sprint", Moduly.ARENA_SPRINT.v);
        j.addProperty("pamiecMobow", Moduly.ARENA_CACHE.v);
        j.addProperty("moby", Moduly.IST_MOBY.v);
        j.addProperty("skrzynie", Moduly.KLO_ODL.v);
        j.addProperty("celStrazy", Moduly.PILN_CEL.v);
        j.addProperty("model", Tune.aktywny);
        j.addProperty("hzHud", Moduly.PRZ_HUD_ILE.v);
        j.addProperty("pamiecHud", Moduly.PRZ_HUD.v);
        j.addProperty("ekran", Moduly.TLO_EKRAN.v);
        return j;
    }
    private static Modul[] sterowane() {
        return new Modul[]{Moduly.ARENA, Moduly.ISTOTY, Moduly.KLOCKI, Moduly.NICKI, Moduly.PYLY, Moduly.PRZYSP,
            Moduly.PILNUJ, Moduly.NIEBO, Moduly.POWIETRZE, Moduly.WPOG, Moduly.POSW, Moduly.SLAD, Moduly.BRON, Moduly.SLEPIA};
    }
    private static void przywrocDodatki() {
        if (przed.get("moduly") instanceof JsonObject stan) {
            for (Modul m : sterowane()) if (stan.has(m.id)) m.ustaw(stan.get(m.id).getAsBoolean());
        }
        if (przed.has("arenaOdleglosc")) Moduly.ARENA_ODL.ustaw(przed.get("arenaOdleglosc").getAsDouble());
        if (przed.has("sprint")) Moduly.ARENA_SPRINT.v = przed.get("sprint").getAsBoolean();
        if (przed.has("pamiecMobow")) Moduly.ARENA_CACHE.v = przed.get("pamiecMobow").getAsBoolean();
        if (przed.has("moby")) Moduly.IST_MOBY.ustaw(przed.get("moby").getAsDouble());
        if (przed.has("skrzynie")) Moduly.KLO_ODL.ustaw(przed.get("skrzynie").getAsDouble());
        if (przed.has("arenaAuto")) Moduly.ARENA_AUTO.v = przed.get("arenaAuto").getAsBoolean();
        if (przed.has("celStrazy")) Moduly.PILN_CEL.ustaw(przed.get("celStrazy").getAsDouble());
        Tune.aktywny = przed.has("model") && przed.get("model").getAsBoolean();
        if (przed.has("hzHud")) Moduly.PRZ_HUD_ILE.ustaw(przed.get("hzHud").getAsDouble());
        if (przed.has("pamiecHud")) Moduly.PRZ_HUD.v = przed.get("pamiecHud").getAsBoolean();
        if (przed.has("ekran")) Moduly.TLO_EKRAN.v = przed.get("ekran").getAsBoolean();
        pl.licho.szybko.PamiecHud.zapomnij();
    }
    private static void ustaw(JsonObject j) {
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        o.renderDistance().set(j.get("zasieg").getAsInt()); o.simulationDistance().set(j.get("symulacja").getAsInt());
        o.particles().set(ParticleStatus.values()[Math.clamp(j.get("czastki").getAsInt(), 0, 2)]); o.cloudStatus().set(CloudStatus.values()[Math.clamp(j.get("chmury").getAsInt(), 0, 2)]);
        o.entityShadows().set(j.get("cienie").getAsBoolean()); o.entityDistanceScaling().set(j.get("istoty").getAsDouble());
        o.biomeBlendRadius().set(j.get("biomy").getAsInt()); o.weatherRadius().set(j.get("pogoda").getAsInt());
        o.vignette().set(j.get("winieta").getAsBoolean()); o.ambientOcclusion().set(j.get("swiatlo").getAsBoolean());
        o.enableVsync().set(j.get("vsync").getAsBoolean()); o.framerateLimit().set(j.get("limit").getAsInt());
        o.save();
        if (mc.level != null) mc.levelRenderer.allChanged();
        Konfig.zmieniono();
    }

    /** Krótszy zasięg, mniej pracy GPU. Nie zmieniamy rozdzielczości ani celownika. */
    static void turniej() { szybki(false); }
    static void arena() { szybki(true); }
    static void sprint() {
        szybki(true);
        detaleSprint();
    }
    static void detaleSprint() {
        Moduly.ARENA.ustaw(true);
        Moduly.ARENA_AUTO.v = false;
        Moduly.ARENA_SPRINT.v = Moduly.ARENA_CACHE.v = true;
        Moduly.ARENA_ODL.ustaw(5);
        Moduly.KLOCKI.ustaw(true);
        Moduly.KLO_ODL.ustaw(12);
        Konfig.zmieniono();
    }
    private static void szybki(boolean arena) { szybki(arena, false); }
    private static void szybki(boolean arena, boolean maksimum) {
        Options o = Minecraft.getInstance().options;
        if (przed == null) przed = zbierz(o);
        JsonObject j = zbierz(o);
        przywrocDodatki();
        Moduly.ARENA_SPRINT.v = false;
        if (arena) {
            Moduly.ARENA.ustaw(true);
            Moduly.ARENA_AUTO.v = false;
            Moduly.ARENA_ODL.ustaw(6);
        }
        j.addProperty("zasieg", maksimum ? (pvp ? 2 : 3) : arena ? 4 : 5); j.addProperty("symulacja", 5);
        j.addProperty("czastki", ParticleStatus.MINIMAL.ordinal());
        j.addProperty("chmury", CloudStatus.OFF.ordinal());
        j.addProperty("cienie", false); j.addProperty("istoty", maksimum ? .5 : .75);
        j.addProperty("biomy", 0); j.addProperty("pogoda", 3);
        j.addProperty("winieta", false); j.addProperty("swiatlo", false);
        j.addProperty("vsync", false); j.addProperty("limit", 260);
        for (Modul m : new Modul[]{Moduly.PRZYSP, Moduly.ISTOTY, Moduly.KLOCKI, Moduly.NICKI, Moduly.PYLY}) m.ustaw(true);
        // Broń i smuga zostają: to wybór gracza, a kosztują ułamek procenta klatki.
        for (Modul m : new Modul[]{Moduly.NIEBO, Moduly.POWIETRZE, Moduly.WPOG, Moduly.POSW, Moduly.SLEPIA}) m.ustaw(false);
        Moduly.PRZ_HUD.v = true;
        Moduly.PRZ_HUD_ILE.ustaw(90);
        Moduly.TLO_EKRAN.v = false;
        pl.licho.szybko.PamiecHud.zapomnij();
        ustaw(j);
    }

    /** ile: 0 najwięcej FPS, 1 równowaga, 2 najładniej. */
    static void zestaw(int ile) {
        Options o = Minecraft.getInstance().options;
        if (przed == null) przed = zbierz(o);
        JsonObject j = zbierz(o);
        przywrocDodatki();
        j.addProperty("zasieg", new int[] {8, 12, 20}[ile]); j.addProperty("symulacja", new int[] {5, 8, 10}[ile]);
        j.addProperty("czastki", (ile == 0 ? ParticleStatus.DECREASED : ParticleStatus.ALL).ordinal());
        j.addProperty("chmury", (ile == 0 ? CloudStatus.OFF : ile == 1 ? CloudStatus.FAST : CloudStatus.FANCY).ordinal());
        j.addProperty("cienie", ile > 0); j.addProperty("istoty", new double[] {.75, 1, 1.5}[ile]);
        j.addProperty("biomy", new int[] {0, 2, 5}[ile]); j.addProperty("pogoda", new int[] {3, 5, 10}[ile]);
        j.addProperty("winieta", ile == 2); j.addProperty("swiatlo", true);
        j.addProperty("vsync", false); j.addProperty("limit", 260);
        ustaw(j);
        Moduly.ISTOTY.ustaw(ile == 0); Moduly.KLOCKI.ustaw(ile == 0); Moduly.NICKI.ustaw(ile == 0); Moduly.PYLY.ustaw(ile < 2);
    }
    /** Patrzy na kartę, procesor, pamięć i klatki z tej chwili i wybiera ustawienia, które ten komputer uciągnie. */
    static void dobierz() {
        Minecraft mc = Minecraft.getInstance();
        String k = com.mojang.blaze3d.systems.RenderSystem.getDevice().getRenderer(), m = k.toLowerCase(java.util.Locale.ROOT);
        int rdzenie = Runtime.getRuntime().availableProcessors(), hz = pl.licho.szybko.Ekran.hz(mc), fps = mc.level == null ? 0 : mc.getFps();
        long gb = Runtime.getRuntime().maxMemory() >> 30;
        boolean wbudowana = m.contains("intel") && !m.contains("arc") || m.contains("radeon(tm) graphics") || m.contains("vega") || m.contains("llvmpipe");
        boolean mocna = java.util.regex.Pattern.compile("rtx [345]0[6-9]0|rtx 20[78]0|rx (6[7-9]|7[6-9]|9[0-9])[05]0").matcher(m).find();
        int moc = wbudowana || rdzenie <= 4 ? 0 : mocna && rdzenie >= 10 ? 2 : 1;
        if (moc > 0 && fps > 0 && fps < hz) moc--;
        zestaw(moc == 2 ? 1 : 0);
        Options o = mc.options;
        o.renderDistance().set(Math.min(gb <= 3 ? 10 : 32, new int[] {6, 10, 14}[moc])); o.simulationDistance().set(new int[] {5, 6, 8}[moc]);
        if (moc == 0) o.ambientOcclusion().set(false);
        o.save(); Moduly.PRZYSP.ustaw(true); Moduly.PILNUJ.ustaw(moc < 2);
        if (mc.level != null) mc.levelRenderer.allChanged();
        Konfig.zmieniono();
        net.minecraft.client.gui.components.toasts.SystemToast.add(mc.getToastManager(), net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION, net.minecraft.network.chat.Component.literal(pl.licho.Jezyk.t(new String[] {"Ustawione pod słabszy komputer", "Ustawione pod średni komputer", "Ustawione pod mocny komputer"}[moc])), net.minecraft.network.chat.Component.literal(pl.licho.Jezyk.t(k.split("/")[0] + ", wątki: " + rdzenie + ", zasięg: " + o.renderDistance().get())));
    }
    static void cofnij() {
        if (przed == null) return;
        Tune.przywroc(przed);
        ustaw(przed);
        przywrocDodatki();
        turbo = pvp = false;
        przed = null;
        Konfig.zmieniono();
    }
}
