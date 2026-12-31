package pl.licho.ust;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import pl.licho.Jezyk;
import static pl.licho.ust.Moduly.*;

/** Lokalny dialog. Klasyfikator najbliższych przykładów dla priorytetu, jawne pola dla konkretnych ustawień. */
public final class Rozmowa {
    private static final String[] PRZYKLADY = {
        "wiecej fps|szybkosc|popraw fps|podbij fps|zoptymalizuj fps|duzo fps|zwieksz fps|lepsze klatki|maks fps|zwieksz wydajnosc|pvp|maksymalne fps|max klatek|niskie fps|wysokie fps|przyspiesz gre|gram pvp|na pvp|turniej|arena|w tlumie|duzo graczy|na spawnie|slaby komputer|wydajnosc|optymalizacja|optymalizuj|wiecej klatek|lepsze fps|more fps|max fps|higher fps|boost fps|low end pc|crowded lobby|crowds|performance|speed|competitive",
        "plynny obraz|plynnosc|plynniej|bez przyciec|scina mi|mam lagi|zacina sie|klatkuje|mniej lagow|stabilne fps|rowne klatki|balans|dopasuj ustawienia|automatycznie|smooth motion|stutter|smooth gameplay|less lag|balanced|auto tune|optimize for my hardware",
        "lepsza grafika|szczegoly|ladniejsza gra|wiecej detali|widok po horyzont|szczegoly swiata|dalej widziec|daleki zasieg|wysoka jakosc|ladniejszy swiat|ultra grafika|grafike na max|quality|world detail|better graphics|high detail|long render distance|pretty scenery|visual quality"
    };
    private record Wzorzec(int cel, Set<String> cechy) {}
    private static final List<Wzorzec> MODEL = new ArrayList<>();
    static {
        for (int i=0; i<PRZYKLADY.length; i++)
            for (String tekst : PRZYKLADY[i].split("\\|")) MODEL.add(new Wzorzec(i, cechy(tekst)));
    }
    private static Set<String> cechy(String fraza) {
        Set<String> s = new HashSet<>();
        for (String t : fraza.split(" ")) {
            String z = "^"+t+"$";
            for (int i=0; i+3<=z.length(); i++) s.add(z.substring(i,i+3));
        }
        return s;
    }
    static int cel(String tekst) {
        String[] slowa = tekst.split(" ");
        double[] wynik = new double[3];
        for (int i=0; i<slowa.length; i++) {
            String fragment = "";
            for (int j=i; j<Math.min(i+4,slowa.length); j++) {
                fragment += (j==i?"":" ")+slowa[j];
                if (fragment.length()<3 || fragment.equals("fps")) continue;
                Set<String> f = cechy(fragment);
                for (Wzorzec m:MODEL) {
                    int ile=0;
                    for (String z:m.cechy) if (f.contains(z)) ile++;
                    double podobienstwo=2.0*ile/(m.cechy.size()+f.size());
                    wynik[m.cel]=Math.max(wynik[m.cel],podobienstwo);
                }
            }
        }
        int k=0;
        for(int i=1;i<3;i++) if(wynik[i]>wynik[k]) k=i;
        if(wynik[k]<.72) return -1;
        for(int i=0;i<3;i++) if(i!=k && wynik[k]-wynik[i]<.045) return -2;
        return k;
    }
    private record Stan(JsonObject gra,JsonObject opcje,JsonObject oryginal) {}
    private final Deque<Stan> kopie=new ArrayDeque<>();
    private JsonObject ostatni;
    private static JsonObject wyglad() {
        JsonObject j=new JsonObject();
        for(Modul m:Tune.wyglad()) j.add(m.id,Konfig.zModulu(m));
        return j;
    }
    private void zapamietaj() {
        JsonObject gra=Gotowe.zbierz(Minecraft.getInstance().options);
        gra.add("stylTune",wyglad());
        if(kopie.size()>=8) kopie.removeLast();
        kopie.push(new Stan(gra,Konfig.zModulu(TUNE),Gotowe.przed==null?null:Gotowe.przed.deepCopy()));
        if(Gotowe.przed==null) Gotowe.przed=gra.deepCopy();
        if(!Gotowe.przed.has("stylTune")) Gotowe.przed.add("stylTune",wyglad());
        ostatni=Gotowe.przed;
    }
    private static String t(String pl,String en) { return Jezyk.angielski()?en:pl; }
    private static boolean ma(String s,String regex) { return Pattern.compile("\\b(?:"+regex+")\\b").matcher(s).find(); }
    private static final Pattern FPS=Pattern.compile("\\b(\\d{1,5}) *(?:fps|klatek|klatki)\\b|\\bfps *(\\d{1,5})\\b");
    private static String status() {
        var mc=Minecraft.getInstance();
        return mc.options.renderDistance().get()+t(" chunków"," chunks")+
            (PILNUJ.wl?t(", cel ",", target ")+(int)PILN_CEL.v+" FPS":"")+
            (ARENA.wl?t(", filtr tłumu włączony.",", crowd filter on."):".");
    }
    public String odpowiedz(String tekst) {
        String s=uprosc(tekst.substring(0,Math.min(180,tekst.length()))).replaceAll("[^a-z0-9]+"," ").strip();
        if (ostatni!=Gotowe.przed) kopie.clear();
        if (s.matches("ile mam fps|what is my fps|my fps|ile fps|pokaz fps"))
            return Minecraft.getInstance().getFps()+" FPS. "+status();
        if(s.matches("cofnij( ostatni[aey] zmian[eay])?|wroc|undo|go back|cofnij to")) {
            if(kopie.isEmpty()) return t("Nie ma zmiany z czatu do cofnięcia.","There is no chat change to undo.");
            Stan stan=kopie.pop();
            Gotowe.przed=stan.gra; Gotowe.cofnij();
            Konfig.doModulu(TUNE,stan.opcje);
            ostatni=Gotowe.przed=stan.oryginal;
            Konfig.zmieniono();
            return t("Cofnięto ostatnią zmianę. ","Last change undone. ")+status();
        }
        if(ma(s,"sprzet|hardware|procesor|cpu|gpu|karta|komputer") && (tekst.contains("?") || s.matches("sprzet|hardware|cpu|gpu|moj komputer"))) {
            var mc=Minecraft.getInstance();
            return com.mojang.blaze3d.systems.RenderSystem.getDevice().getRenderer().split("/")[0]+" · "+
                Runtime.getRuntime().availableProcessors()+t(" wątków"," threads")+" · "+(Runtime.getRuntime().maxMemory()>>20)+" MiB JVM · "+
                pl.licho.szybko.Ekran.hz(mc)+" Hz. "+status();
        }
        if(s.matches("status|ustawienia|co ustawiles|jakie mam ustawienia|settings|what changed")) return status();
        if(tekst.contains("?") || ma(s,"jak|dlaczego|czemu|what|how|why|pomoc|help|co potrafisz|czy|co daje|ile|poradz|suggest|recommend"))
            return t("Mogę ustawić FPS, płynność, detale i motyw. Napisz np. „Ustaw 240 FPS w tłumie” albo „Włącz zorzę”. „Cofnij” przywraca ostatni stan.",
                "I can set speed, smoothness, detail and themes. Try “Set 240 FPS for crowds” or “Apply aurora”. Type “undo” to go back.");
        boolean zachowaj=ma(s,"zostaw (moj |moje |mi )?(styl|kolory|wyglad|motyw)|bez zmiany (kolorow|stylu|wygladu)|nie zmieniaj (moich |mojego )?(kolorow|stylu|wygladu)|keep (my )?(style|colors|colours|look)");
        boolean tapeta=ma(s,"zostaw (moja )?tapete|zachowaj (moja )?tapete|nie zmieniaj tapety|keep (my )?wallpaper");
        boolean spokoj=ma(s,"bez animacji|spokojne menu|mniej ruchu|wylacz animacje|no animations|reduce motion|calm menu");
        boolean anim=ma(s,"wlacz animacje|przywroc animacje|enable animations");
        boolean tlum=ma(s,"tlum[a-z]*|duzo graczy|crowd[a-z]*|na spawnie");
        boolean bez=ma(s,"wylacz (gesty tlum|filtr tlumu)|bez filtra tlumu|disable crowd filter");
        String reszta=s.replaceAll("nie zmieniaj (moich |mojego )?(kolorow|stylu|wygladu|tapety)"," ");
        if(ma(reszta,"nie|nigdy|never|dont|don t|not|stop|anuluj|cancel|zamiast|oprocz|bez zorzy|bez wisni|niech nie") || spokoj&&anim)
            return t("Nie zmieniam ustawień. Napisz, jaki efekt mam włączyć.","No changes. Tell me what you want to enable.");
        int styl=0;
        String[] motywy={"zorz[a-z]*|aurora","zachod[a-z]*|sunset","wisni[a-z]*|cherry( blossom)?","noc polarn[a-z]*|polar night"};
        for(int i=0;i<motywy.length;i++) if(ma(s,motywy[i])) {
            if(styl!=0 || zachowaj) return t("Wybierz jeden motyw albo zostaw obecny styl.","Pick one theme or keep your current style.");
            styl=i+1;
        }
        var liczba=FPS.matcher(s);
        int fps=-1;
        if(liczba.find()) {
            fps=Integer.parseInt(liczba.group(1)!=null?liczba.group(1):liczba.group(2));
            if(fps<30 || fps>1200 || liczba.find()) return t("Podaj jeden cel od 30 do 1200 FPS.","Choose a single target between 30 and 1200 FPS.");
        }
        boolean zloto=ma(s,"oryginalne kolory|zloty kolor|zloty motyw|zolty kolor|klasyczne kolory|original colors|original colours|gold theme");
        boolean zakoncz=ma(s,"finisher|dobicie|efekt zabicia|kill effect");
        int efekt=-1;
        if(zakoncz) {
            for(int i=0;i<FIN_STYL.nazwy.length;i++) {
                String nazwa=FIN_STYL.nazwy[i];
                if(s.contains(uprosc(nazwa)) || s.contains(uprosc(Jezyk.poAngielsku(nazwa)))) { efekt=i; break; }
            }
            if(efekt<0) return t("Który finisher? Napisz np. „Finisher Kwiat lotosu”.","Which finisher? Try “Finisher Lotus bloom”.");
            if(efekt==17) styl=0;
        }
        if (zloto && (styl>0 || zachowaj)) return t("Wybierz jeden motyw.","Choose one theme.");
        boolean sprint = ma(s,"sprint|turbo|maksymalne fps|max fps|najwyzsze fps");
        if (sprint && ma(s,"wylacz|disable|bez sprintu")) return t("Wybierz profil Arena lub napisz „cofnij”.","Choose Arena or type undo.");
        int cel=bez?-1:sprint?0:cel(s);
        if(cel==-1 && !bez && ma(s,"pod moj komputer|pod moj sprzet|pod moje specyfikacje|zoptymalizuj gre|dopasuj do komputera|optimize my pc")) cel=1;
        if(cel==-2) return t("Co jest ważniejsze, szybkość, płynność czy szczegóły? Nic nie zmieniam.","Speed, smoothness or detail? I left your settings alone.");
        if(cel<0 && tlum && !bez) cel=0;
        if(cel<0 && fps>0 && !Tune.aktywny) cel=fps>=240?0:1;
        if(cel<0 && fps<0 && styl==0 && !spokoj && !anim && !bez && efekt<0 && !zloto)
            return t("Nie rozumiem. Spróbuj „Więcej FPS w tłumie”, „Lepsza grafika”, „Bez animacji” albo „Sprzęt”.",
                "Try “More FPS in crowds”, “Better graphics”, “Calm menu” or “Hardware”.");
        zapamietaj();
        StringBuilder odp=new StringBuilder();
        if(styl>0 && tapeta) TUNE_MAPA.v=true;
        if(spokoj || anim) TUNE_RUCH.v=spokoj;
        if(cel>=0) {
            TUNE_CEL.v=cel; TUNE_STYL.v=styl; Tune.zastosuj(false);
            odp.append(Jezyk.t(TUNE_CEL.nazwy[cel])).append(". ");
        } else if(styl>0 || spokoj) {
            TUNE_STYL.v=styl; Tune.sceneria(styl,TUNE_CEL.v,1);
        }
        if(styl>0) odp.append(Jezyk.t(TUNE_STYL.nazwy[styl])).append(TUNE_MAPA.v?t(" bez zmiany tapety. "," without changing wallpaper. "):". ");
        if(zloto) {
            AKCENT.domyslna(); WYGLAD.poZmianie.run(); TUNE_STYL.v=0;
            odp.append(t("Przywrócono złoty kolor Licha. ","Restored Licho gold. "));
        }
        if(efekt>=0) {
            FIN_STYL.v=efekt; FINISHER.ustaw(true);
            odp.append("Finisher · ").append(Jezyk.t(FIN_STYL.nazwy[efekt])).append(". ");
        }
        if(anim) { MENU_ANIM.v=true; START_RUCH.v=true; }
        if(anim || spokoj) odp.append(spokoj?t("Spokojne menu. ","Calm menu. "):t("Animacje włączone. ","Animations on. "));
        if(bez) { ARENA.ustaw(false); odp.append(t("Filtr tłumu wyłączony. ","Crowd filter off. ")); }
        if(tlum && !bez) { ARENA.ustaw(true); ARENA_AUTO.v=false; ARENA_ODL.ustaw(6); }
        if(sprint && !bez) {
            Gotowe.detaleSprint();
            odp.append(t("Sprint. Prostszy ekwipunek mobów, skrzynie do 12 m. ","Sprint. Simplified mob gear, chests up to 12 m. "));
        }
        if(fps>0) { PILNUJ.ustaw(true); PILN_CEL.ustaw(fps); }
        Konfig.zmieniono();
        return odp+status();
    }
}
