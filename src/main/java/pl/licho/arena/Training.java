package pl.licho.arena;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import static pl.licho.arena.Arena.t;

/** Ustawienia treningu, rekordy i historia. Wszystko zostaje na tym komputerze. */
public final class Training {
    private static final Path FILE=FabricLoader.getInstance().getGameDir().resolve("launcher/arena-wyniki.json");
    private static final int KEEP=60;
    static int level=1, kit, foes=1, map;
    private static JsonObject records=new JsonObject();
    private static JsonArray history=new JsonArray();
    private Training(){}
    static { load(); }

    static String levelName(){return new String[]{t("Łatwy","Easy"),t("Normalny","Normal"),t("Trudny","Hard")}[level];}
    static String kitName(){return new String[]{t("Wszystko","Everything"),t("Miecz","Sword"),t("Topór i tarcza","Axe and shield"),t("Łuk","Bow"),t("Buława","Mace")}[kit];}
    static String mapName(){return new String[]{t("Piaskowa","Sandstone"),t("Netherowa","Nether"),t("Lodowa","Ice")}[map];}
    static String modeName(int m){return new String[]{"",t("Cele","Targets"),t("Pojedynek","Duel"),t("Fale","Waves"),t("60 sekund","60 seconds")}[m];}
    static void next(int what){
        switch(what){case 0->level=(level+1)%3;case 1->kit=(kit+1)%5;case 2->foes=foes%4+1;default->map=(map+1)%3;}
        store();
    }
    /** Cele i pojedynek: im krócej, tym lepiej. Fale i 60 sekund: im więcej, tym lepiej. */
    private static boolean shorter(int m){return m<3;}
    static String show(int m,double v){return shorter(m)?String.format(Locale.ROOT,"%.1f s",v):m==3?t("rundy: ","rounds: ")+(int)v:t("pokonani: ","defeated: ")+(int)v;}
    // Nowe boty walczą inaczej, więc pojedynek, fale i 60 sekund mają osobne rekordy. Stare zostają w pliku.
    private static String key(int m){return (m==1?"":"bot-")+m+"-"+level+"-"+foes;}
    static String record(int m){var r=records.get(key(m));return r==null?"":shorter(m)?show(m,r.getAsDouble()):""+r.getAsInt();}
    static synchronized boolean save(int m,double v,int combo,int accuracy){
        if(v<=0)return false;
        var old=records.get(key(m));boolean rec=old==null||(shorter(m)?v<old.getAsDouble():v>old.getAsDouble());
        if(rec)records.addProperty(key(m),v);
        var o=new JsonObject();o.addProperty("tryb",m);o.addProperty("poziom",level);o.addProperty("ilu",foes);o.addProperty("wynik",v);
        o.addProperty("combo",combo);o.addProperty("celnosc",accuracy);o.addProperty("kiedy",System.currentTimeMillis());
        history.add(o);while(history.size()>KEEP)history.remove(0);
        store();return rec&&old!=null;
    }
    /** Ostatnie wyniki, od najnowszego: nazwa i opis. */
    static List<String[]> last(int n){
        var l=new ArrayList<String[]>();var f=new java.text.SimpleDateFormat("dd.MM HH:mm");
        for(int i=history.size()-1;i>=0&&l.size()<n;i--)try{
            var o=history.get(i).getAsJsonObject();int m=o.get("tryb").getAsInt();
            l.add(new String[]{f.format(new Date(o.get("kiedy").getAsLong()))+"   "+modeName(m),show(m,o.get("wynik").getAsDouble())+"   combo "+o.get("combo").getAsInt()+"   "+o.get("celnosc").getAsInt()+"%"});
        }catch(RuntimeException ignored){}
        return l;
    }
    static synchronized void clear(){records=new JsonObject();history=new JsonArray();store();}
    private static void load(){
        try{
            if(!Files.isRegularFile(FILE))return;
            var o=JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            level=Math.clamp(o.get("poziom").getAsInt(),0,2);kit=Math.clamp(o.get("zestaw").getAsInt(),0,4);
            foes=Math.clamp(o.get("ilu").getAsInt(),1,4);map=Math.clamp(o.get("mapa").getAsInt(),0,2);
            if(o.get("rekordy") instanceof JsonObject r)records=r;
            if(o.get("historia") instanceof JsonArray h)history=h;
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Licho").warn("Arena: {}",e.toString());}
    }
    private static synchronized void store(){
        try{
            var o=new JsonObject();o.addProperty("poziom",level);o.addProperty("zestaw",kit);o.addProperty("ilu",foes);o.addProperty("mapa",map);
            o.add("rekordy",records);o.add("historia",history);
            Files.createDirectories(FILE.getParent());var nowy=FILE.resolveSibling("arena-wyniki.json.nowy");
            Files.write(nowy,o.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(nowy,FILE,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Licho").warn("Arena: {}",e.toString());}
    }
}
