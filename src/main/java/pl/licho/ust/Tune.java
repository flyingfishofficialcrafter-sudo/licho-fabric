package pl.licho.ust;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import pl.licho.Jezyk;
import pl.licho.szybko.Ekran;
import pl.licho.szybko.Straz;

/** Regresja liniowa online. Model i próbki są lokalne dla jednej sesji gry. */
public final class Tune {
    private Tune() {}
    public static boolean tlum;
    static boolean aktywny;
    private static int liczba, takt = -1, probki;
    private static double ms, zasieg2;
    private static final double[] w = new double[5], x = new double[5];
    private static final int[] KOLORY = {0, 0xFF61F3CA, 0xFFFFB149, 0xFFFF9FC2, 0xFF85BCFF};
    private static final String[] TAPETY = {"", "zorza", "zaulek", "wisnie", "podwodne"};
    private static final int[] NIEBA = {0, 8, 3, 4, 7};
    private static final int[] DOBICIA = {0, 26, 24, 25, 26};

    public static void klatka(Minecraft mc) {
        if (mc.level == null || (!Moduly.ARENA.wl && !aktywny)) { tlum = false; takt = -1; return; }
        int tick = mc.gui.getGuiTicks();
        if (tick == takt) return;
        takt = tick;
        liczba = mc.level.getEntityCount();
        tlum = Moduly.ARENA.wl && (!Moduly.ARENA_AUTO.v || liczba > (tlum ? 44 : 64));
        double r = Math.max(5, Moduly.ARENA_ODL.v - (aktywny ? Straz.stopien() : 0));
        if (Gotowe.turbo && Moduly.ARENA_SPRINT.v && r == 5) r = 4;
        zasieg2 = r*r;
    }

    /** Pomijamy wyłącznie dalekie elementy otoczenia. Nie zmieniamy logiki ani hitboxów. */
    public static boolean pomin(Entity e, double x, double y, double z) {
        if (!tlum || e instanceof net.minecraft.world.entity.player.Player || e.distanceToSqr(x,y,z) <= zasieg2 || e == Minecraft.getInstance().crosshairPickEntity) return false;
        if (!(e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb
                || e instanceof net.minecraft.world.entity.decoration.ItemFrame || e instanceof net.minecraft.world.entity.npc.villager.Villager
                || e instanceof net.minecraft.world.entity.animal.sheep.Sheep || e instanceof net.minecraft.world.entity.animal.cow.Cow
                || e instanceof net.minecraft.world.entity.animal.pig.Pig)) return false;
        return !e.isVehicle() && !e.isPassenger() && !e.hasCustomName() && !e.isCurrentlyGlowing();
    }

    // Znormalizowana metoda najmniejszych średnich kwadratów. Cel to czas klatki w ms.
    static double probka(double czas, double piksele, double obiekty, double chunki, double redukcja) {
        x[0] = 1; x[1] = Math.min(4, piksele/2073600); x[2] = Math.min(4,obiekty/100);
        x[3] = Math.min(4, chunki/10); x[4] = redukcja/4;
        double suma = 0, norma = .01;
        for (int i=0;i<w.length;i++) { suma += w[i]*x[i]; norma += x[i]*x[i]; }
        double blad = (czas - suma) / norma * (probki < 3 ? .85 : .22);
        for (int i=0;i<w.length;i++) w[i] += blad*x[i];
        probki++;
        return ms = Math.clamp(suma + blad*(norma-.01), .1, 100);
    }
    public static double ucz(Minecraft mc, double fps) {
        if (!aktywny || fps < 10 || !Double.isFinite(fps)) return fps;
        var okno = mc.getWindow();
        double prognoza = probka(1000/fps, (double)okno.getWidth()*okno.getHeight(), liczba, mc.options.renderDistance().get(), Straz.stopien());
        return probki < 4 ? fps : 1000 / (.7*1000/fps + .3*prognoza);
    }
    static void reset() { java.util.Arrays.fill(w,0); ms = probki = 0; informacje(); }
    private static void toast(String a, String b) {
        SystemToast.add(Minecraft.getInstance().getToastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal(a), Component.literal(b));
    }
    static void informacje() {
        var mc = Minecraft.getInstance();
        String gpu = com.mojang.blaze3d.systems.RenderSystem.getDevice().getRenderer().split("/")[0];
        toast(gpu + " · " + Ekran.hz(mc) + " Hz", Runtime.getRuntime().availableProcessors() + " CPU · " +
            (Runtime.getRuntime().maxMemory() >> 20) + " MiB JVM · " + (probki == 0 ? Jezyk.t("Brak próbek") : String.format(java.util.Locale.ROOT,"%.2f ms (%d)",ms,probki)));
    }
    public static String tapeta(int i) { return TAPETY[i]; }

    static int poziom(int cel,int watki,long mb,int hz,double mp,String karta) {
        String gpu = karta.toLowerCase(java.util.Locale.ROOT);
        int moc = watki >= 12 && mb >= 4096 ? 2 : watki >= 6 && mb >= 3000 ? 1 : 0;
        if (gpu.contains("intel") && !gpu.contains("arc") || gpu.contains("llvmpipe") || gpu.contains("vega")) moc=0;
        if (mp>3.5 || hz>=240 && cel!=2) moc=Math.max(0,moc-1);
        return cel==0 ? 0 : Math.min(3, moc+cel-1);
    }
    static void zastosuj() { zastosuj(true); }
    static void zastosuj(boolean powiadom) {
        Minecraft mc = Minecraft.getInstance();
        int cel=Moduly.TUNE_CEL.v, styl=Moduly.TUNE_STYL.v;
        int hz=Ekran.hz(mc), watki=Runtime.getRuntime().availableProcessors();
        double mp=mc.getWindow().getWidth()*(double)mc.getWindow().getHeight()/1e6;
        int p=poziom(cel,watki,Runtime.getRuntime().maxMemory() >> 20,hz,mp,
            com.mojang.blaze3d.systems.RenderSystem.getDevice().getRenderer());
        JsonObject przed = new JsonObject();
        for (Modul m : wyglad()) przed.add(m.id,Konfig.zModulu(m));
        boolean bron=Moduly.BRON.wl;
        if (cel==0) Gotowe.arena(); else if(p==0) Gotowe.turniej(); else Gotowe.zestaw(p-1);
        if (cel == 0) {
            Moduly.PRZ_HUD_ILE.ustaw(watki < 6 || mp > 3.5 ? 60 : hz >= 144 && watki >= 12 ? 120 : 90);
        }
        if (!Gotowe.przed.has("stylTune")) Gotowe.przed.add("stylTune",przed);
        if (Moduly.TUNE_WALKA.v) Moduly.BRON.ustaw(bron);
        if (Gotowe.przed.get("stylTune") instanceof JsonObject stan) {
            for (Modul m : new Modul[]{Moduly.START,Moduly.MENU}) if (stan.get(m.id) instanceof JsonObject o) {
                if (m == Moduly.START && !Moduly.TUNE_RUCH.v) { Moduly.START_RUCH.v=!o.has("ruch")||o.get("ruch").getAsBoolean(); Moduly.START_BURZA.v=!o.has("burza")||o.get("burza").getAsBoolean(); }
                if (m == Moduly.MENU && !Moduly.TUNE_RUCH.v) Moduly.MENU_ANIM.v=!o.has("anim")||o.get("anim").getAsBoolean();
            }
        }
        sceneria(styl, cel, p);
        Moduly.PILN_CEL.ustaw(cel==0 ? 1000 : Math.clamp(hz,60,360));
        Moduly.PILNUJ.ustaw(true); Moduly.ARENA.ustaw(cel!=2);
        Moduly.ARENA_AUTO.v=true; Moduly.ARENA_ODL.ustaw(cel==0 ? 7 : 12);
        aktywny=true; takt=-1; Konfig.zmieniono();
        if (powiadom) toast("Licho Tune · "+(int)Moduly.PILN_CEL.v+" FPS "+Jezyk.t("(cel)"),mc.options.renderDistance().get()+" chunks · "+hz+" Hz · "+watki+" CPU");
    }
    static void sceneria(int styl, int cel, int p) {
        if (styl>0) {
            Moduly.AKCENT.tryb=Opcja.Kolor.WLASNY; Moduly.AKCENT.argb=KOLORY[styl]; Moduly.WYGLAD.poZmianie.run();
            if (!Moduly.TUNE_MAPA.v) Moduly.START_TAPETA.v=TAPETY[styl];
            if (Moduly.PEL_WZOR.v < 9) Moduly.PEL_WZOR.v=new int[]{0,4,7,2,3}[styl];
            Moduly.SLEPIA.ustaw(false); Moduly.OKO.ustaw(false);
            Moduly.START_DESZCZ.v=2; Moduly.START_PLATKI.v=new int[]{0,5,3,2,4}[styl];
            Moduly.NIEBO_KTORE.v=NIEBA[styl]; Moduly.NIEBO.ustaw(cel!=0 && p>0);
            if (!Moduly.TUNE_WALKA.v) { Moduly.FIN_STYL.v=DOBICIA[styl]; Moduly.FINISHER.ustaw(true); }
        }
        if (Moduly.TUNE_RUCH.v) { Moduly.START_PLATKI.v=1; Moduly.START_DESZCZ.v=2; Moduly.START_RUCH.v=false; Moduly.START_BURZA.v=false; Moduly.MENU_ANIM.v=false; }
    }
    static Modul[] wyglad() { return new Modul[]{Moduly.WYGLAD,Moduly.START,Moduly.MENU,Moduly.NIEBO,Moduly.FINISHER,Moduly.PELERYNA,Moduly.OKO,Moduly.SLEPIA}; }
    static void przywroc(JsonObject j) {
        if (!(j.get("stylTune") instanceof JsonObject stan)) return;
        for (Modul m : wyglad()) if (stan.get(m.id) instanceof JsonObject o) { Konfig.doModulu(m,o); m.poZmianie.run(); }
    }
}
