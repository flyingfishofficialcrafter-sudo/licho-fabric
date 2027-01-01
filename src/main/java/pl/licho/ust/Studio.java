package pl.licho.ust;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.Arrays;
import java.util.concurrent.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.particles.ParticleTypes;
import pl.licho.Walka;
import pl.licho.hud.Hud;
import pl.licho.powtorki.Powtorka;
import static pl.licho.ust.Moduly.*;

/** Local studio preferences and anonymous, bounded session history. No player or server names. */
public final class Studio {
    private Studio() {}
    private static final Path ROOT = FabricLoader.getInstance().getGameDir().resolve("launcher");
    private static final Path INPUT = ROOT.resolve("studio.json");
    private static final ThreadPoolExecutor IO = new ThreadPoolExecutor(1,1,1,TimeUnit.MINUTES,
        new ArrayBlockingQueue<>(128),r->{Thread t=new Thread(r,"Licho Studio"); t.setDaemon(true);return t;},
        new ThreadPoolExecutor.DiscardOldestPolicy());
    private static JsonObject cfg = new JsonObject();
    private static boolean crowd, quiet, trails, evolve, stats, measuring, started;
    public static boolean dynamic, highlights;
    public static int target=240, sound, kills, motion;
    private static int check, seconds, lastTotems, lastPearls, lastApples, usedT,usedP,usedA;
    private static final Path LIVE=ROOT.resolve("profil-live.txt");
    private static String seen;
    private static long liveStamp;
    private static final java.util.Set<String> SWITCHES=java.util.Set.of("crowd","smart","stats","trails","low","evolve","dynamic");
    public static boolean enabled(String k){return SWITCHES.contains(k) && on(k);}
    public static void toggle(String key){
        if(!SWITCHES.contains(key))return;
        load();
        var copy=cfg.deepCopy();
        copy.addProperty(key,on(key)?0:1);
        try{
            Files.createDirectories(ROOT);
            Konfig.podmien(INPUT,copy.toString(),true);
            modified=-1;
            load();
        }catch(java.io.IOException e){
            org.slf4j.LoggerFactory.getLogger("Licho").warn("Studio",e);
        }
    }
    private static void poll(){
        try{
            if(!Files.isRegularFile(LIVE)||Files.size(LIVE)>128)return;
            long timestamp=Files.getLastModifiedTime(LIVE).toMillis();
            if(timestamp==liveStamp)return;
            liveStamp=timestamp;
            var msg=Files.readString(LIVE).strip();
            if(msg.equals(seen))return;
            seen=msg;
            var parts=msg.split(" ");
            if(parts.length==3 && parts[0].equals(Long.toString(ProcessHandle.current().pid())))Gotowe.zmienZLaunchera(parts[2]);
        }catch(java.io.IOException ignored){}
    }
    private static long modified=-1, begin, last, pending, prev, window;
    private static int frames, windowFrames, step, slower, faster;
    private static final int[] times=new int[131072];
    private static int i(String key, int fallback,int min,int max) {
        try {return Math.clamp(cfg.get(key).getAsInt(),min,max);}catch(RuntimeException e){return fallback;}
    }
    /** Czy gracz zmienił to w ostatnim zapisie w launcherze. Starszy launcher nie podaje listy, wtedy liczy się całość. */
    private static boolean nowe(String... k){
        if(!(cfg.get("nowe") instanceof com.google.gson.JsonArray a)){for(String x:k)if(cfg.has(x))return true;return false;}
        for(String x:k)if(a.contains(new com.google.gson.JsonPrimitive(x)))return true;
        return false;
    }
    private static boolean on(String key) {return i(key,0,0,1)==1;}
    private static void color(Opcja.Kolor k,int c){k.tryb=Opcja.Kolor.WLASNY;k.argb=c|0xff000000;}
    public static void load() {
        try {
            if (!Files.isRegularFile(INPUT) || Files.size(INPUT)>8192) return;
            long ts=Files.getLastModifiedTime(INPUT).toMillis();
            if(modified==ts)return;
            cfg=JsonParser.parseString(Files.readString(INPUT)).getAsJsonObject();
            modified=ts;
        }catch(Exception e){return;}
        crowd=on("crowd"); quiet=on("smart"); dynamic=on("dynamic"); target=i("goal",240,60,1200);
        trails=on("trails");stats=on("stats");highlights=on("highlights");evolve=on("evolve");
        sound=i("sound",0,0,3);motion=i("motion",0,0,2);
        if(!dynamic){step=slower=faster=windowFrames=0;window=0;}
        int request=i("bench",0,0,Integer.MAX_VALUE);
        if(request==0){pending=begin=0;started=measuring=false;}
        else if(request!=pending && request!=done()){
            pending=request; measuring=true; started=false; begin=0;
        }
        // Wygląd z launchera wchodzi raz na każdy zapis. Później liczy się to, co gracz zmieni w grze.
        String nr;
        try{nr=cfg.get("nr").getAsString();}catch(RuntimeException e){return;}
        if(nr.equals(Konfig.studioNr))return;
        Konfig.studioNr=nr;
        if(nowe("low")){
            if(on("low"))MYSZ.ustaw(true);
            MYSZ_JAK.v=on("low")?1:0;
        }
        int sky=i("sky",-1,-1,21);
        if(sky>=0&&nowe("sky")){NIEBO_KTORE.v=sky;NIEBO.ustaw(sky!=0);}
        int weapon=i("weapon",-1,-1,17);
        if(weapon>=0&&nowe("weapon")){BRON_KTORA.v=weapon; BRON.ustaw(true);pl.licho.bron.Zbrojownia.wybrano();}
        int wings=i("wings",-1,-1,7);
        if(wings>=0&&nowe("wings","span","speed","tint","ink")){
            if(wings>0){
                SKRZYDLA.ktory.v=wings-1;
                SKRZYDLA.rozm.ustaw(i("span",100,50,170)); SKRZYDLA.tempo.ustaw(i("speed",100,20,250));
                SKRZYDLA.barwaWl.v=on("tint"); color(SKRZYDLA.barwa,i("ink",15911726,0,16777215));
            }
            SKRZYDLA.m.ustaw(wings>0);
        }
        int cape=i("cape",-1,-1,Math.min(8,pl.licho.stroj.Peleryna.WLASNY-1));
        if(cape>=0&&nowe("cape","hue","sat","speed")){
            PEL_WZOR.v=cape; PEL_ODCIEN.ustaw(i("hue",0,-180,180)); PEL_NASYC.ustaw(i("sat",100,0,200));
            PEL_TEMPO.ustaw(i("speed",100,20,250)); PELERYNA.ustaw(true);
        }
        int fin=i("fin",-1,-1,FIN_STYL.nazwy.length-1);
        if(fin>=0&&nowe("fin","size","volume","tint","ink")){
            FIN_STYL.v=fin;FINISHER.ustaw(true);
            if(fin<11){
                FIN_ROZM[fin].ustaw(i("size",100,50,160)); FIN_GLOS[fin].ustaw(i("volume",60,0,100));
                if(on("tint")) color(FIN_KOL[fin],i("ink",15911726,0,16777215));
            }else{
                FIN_MC_ROZM.ustaw(i("size",100,50,160)); FIN_MC_GLOS.ustaw(i("volume",60,0,100));
            }
        }
        int hud=i("hud",0,0,4);
        if(hud>0&&nowe("hud")){
            Hud.COMBO.ustaw(hud==2||hud==3); Hud.CPS.ustaw(hud==2||hud==3); Hud.ZASIEG.ustaw(hud==2);
            Hud.ZAPASY.ustaw(hud!=2); Hud.ODNOW.ustaw(hud==1||hud==4); Hud.ZBROJA.ustaw(true);
            Hud.KOORD.ustaw(hud==4); Hud.CEL.ustaw(hud!=4); Hud.WYNIK.ustaw(hud!=4);
        }
        if(nowe("record")){
            POWT.ustaw(on("record"));
            if(!POWT.wl)pl.licho.powtorki.Nagrywanie.zatrzymaj();
        }
        Konfig.zmieniono();
    }
    private static int done(){
        try{return Integer.parseInt(Files.readString(ROOT.resolve("pomiar.txt")).strip());}catch(Exception e){return 0;}
    }
    public static boolean lod(double distance){
        return crowd && (distance>32*32 || (distance>16*16 && (Tune.tlum||Walka.trwa())));
    }
    public static boolean calm(){return quiet && Walka.trwa();}
    public static int finish(int chosen){return evolve && kills>=3 ? 24+((kills/3-1)%3) : chosen;}
    public static float pitch(){return sound==1?1.32f:sound==2?.76f:1;}
    public static void tick(Minecraft mc){
        if((check++%20)==0){poll();load();}
        if(mc.player==null||mc.level==null||Powtorka.trwa()){
            lastTotems=lastPearls=lastApples=-1;usedA=usedT=usedP=0;kills=0;seconds=0;return;
        }
        if(trails && (check&1)==0 && !calm()){
            int n=0;
            for(var e:mc.level.entitiesForRendering()){
                if(e instanceof Projectile p && p.getOwner()==mc.player && p.getDeltaMovement().lengthSqr()>.015 && p.distanceToSqr(mc.player)<48*48){
                    mc.level.addParticle(p instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow?ParticleTypes.END_ROD:ParticleTypes.WAX_ON,
                        p.getX(),p.getY(),p.getZ(),0,0,0);
                    if(++n==8) break;
                }
            }
        }
        if(!stats || ++seconds%5!=0) return;
        var bag=mc.player.getInventory();
        int a=bag.countItem(Items.GOLDEN_APPLE)+bag.countItem(Items.ENCHANTED_GOLDEN_APPLE);
        int p=bag.countItem(Items.ENDER_PEARL), t=bag.countItem(Items.TOTEM_OF_UNDYING);
        if(Walka.trwa()){usedA+=Math.max(0,lastApples-a);usedT+=Math.max(0,lastTotems-t);usedP+=Math.max(0,lastPearls-p);}
        else usedA=usedT=usedP=0;
        lastApples=a;lastPearls=p;lastTotems=t;
    }
    public static void fight(boolean win,int hits,int swings,int crit,int combo,int taken,long ms) {
        if(!stats || hits<1 || ms<=0 || Powtorka.trwa())return;
        var j=new JsonObject();j.addProperty("win",win);j.addProperty("hits",hits);j.addProperty("swings",swings);
        j.addProperty("crit",crit);j.addProperty("combo",combo);j.addProperty("taken",taken);j.addProperty("ms",ms);
        j.addProperty("apples",usedA);j.addProperty("pearls",usedP);j.addProperty("totems",usedT);
        usedA=usedT=usedP=0;store("walki",j,100,0);
    }
    private static void store(String name,JsonObject j,int max,int request){
        long stamp=System.currentTimeMillis();j.addProperty("date",stamp);
        IO.execute(()->{
            try {
                Path dir=Files.createDirectories(ROOT.resolve(name));
                Konfig.podmien(dir.resolve(stamp+".json"),j.toString(),true);
                if(request>0)Konfig.podmien(ROOT.resolve("pomiar.txt"),Integer.toString(request),true);
                try(var s=Files.list(dir)){
                    for(Path f:s.filter(p->p.getFileName().toString().matches("[0-9]{13}\\.json")).sorted(java.util.Comparator.reverseOrder()).skip(max).toList())
                        Files.deleteIfExists(f);
                }
            }catch(java.io.IOException e){System.err.println("Licho Studio: "+e.getMessage());}
        });
    }
    private static void note(Minecraft mc,String text){mc.gui.setOverlayMessage(Component.literal("Licho • "+text),false);}
    public static void frame(Minecraft mc){
        if(!measuring && !dynamic)return;
        long now=System.nanoTime();
        if(mc.level==null||mc.player==null||!mc.isWindowActive()||mc.screen!=null||mc.getOverlay()!=null||Powtorka.trwa()){
            begin=window=prev=0;started=false;step=slower=faster=0;return;
        }
        if(dynamic){
            if(window==0){window=now;windowFrames=0;}
            if(++windowFrames>0 && now-window>=1_000_000_000L){
                double fps=windowFrames*1e9/(now-window);
                if(fps<target*.85){faster=0;if(++slower>=2){step=Math.min(3,step+1);slower=0;}}
                else if(fps>target*1.1){slower=0;if(++faster>=4){step=Math.max(0,step-1);faster=0;}}
                else slower=faster=0;
                window=now;windowFrames=0;
            }
        }
        if(!measuring)return;
        if(begin==0){begin=now;return;}
        if(!started){
            if(now-begin<5_000_000_000L)return;
            started=true;frames=0;begin=last=now;note(mc,"Benchmark • 30 s");return;
        }
        if(frames<times.length)times[frames++]=(int)Math.min(2_000_000_000L,now-last);
        last=now;
        if(now-begin<30_000_000_000L && frames<times.length)return;
        measuring=false;
        var j=new JsonObject();int fps=(int)Math.round(frames*1e9/(now-begin));
        j.addProperty("fps",fps);j.addProperty("seconds",(now-begin)/1e9);
        j.addProperty("width",mc.getWindow().getWidth());j.addProperty("height",mc.getWindow().getHeight());
        j.addProperty("chunks",mc.options.renderDistance().get());j.addProperty("auto",dynamic);
        j.addProperty("profile",Konfig.tempoGry==null?System.getProperty("licho.tempo","moje"):Konfig.tempoGry);
        int[] sample=Arrays.copyOf(times,frames);int nr=(int)pending;
        IO.execute(()->{
            Arrays.sort(sample);int count=Math.max(1,sample.length/100);long sum=0;
            for(int k=0;k<count;k++)sum+=sample[sample.length-1-k];
            j.addProperty("low",Math.round(count*1e9/Math.max(1,sum)));
            int rare=Math.max(1,sample.length/1000);long tail=0;
            for(int k=0;k<rare;k++)tail+=sample[sample.length-1-k];
            j.addProperty("low01",Math.round(rare*1e9/Math.max(1,tail)));
            int middle=sample[sample.length/2],hitch=0;
            for(int v:sample)if(v>12_000_000&&v>middle*3L)hitch++;
            j.addProperty("hitches",hitch);j.addProperty("worst",Math.round(sample[sample.length-1]/1e5)/10.0);
            j.addProperty("median",Math.round(middle/1e4)/100.0);
            store("pomiary",j,24,nr);
        });
        note(mc,fps+" FPS • Studio");
    }
    public static int scale(){return dynamic ? 100-10*step:100;}
}
