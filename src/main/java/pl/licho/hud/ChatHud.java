package pl.licho.hud;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import pl.licho.ust.Konfig;
import static pl.licho.hud.Hud.*;

/** Chat remains a normal chat everywhere outside a visible, draggable widget. */
public final class ChatHud {
    private static final Minecraft mc=Minecraft.getInstance();
    private static final Object SCORE=new Object(),LIST=new Object();
    private static Object drag;
    private static double u,v;
    private ChatHud(){}
    static void register(){
        ScreenEvents.AFTER_INIT.register((client,screen,width,height)->{
            if(!(screen instanceof ChatScreen))return;
            ScreenMouseEvents.allowMouseClick(screen).register((s,e)->!press(s,e.x(),e.y(),e.button()));
            ScreenMouseEvents.allowMouseDrag(screen).register((s,e,x,y)->{
                if(drag==null||e.button()!=0)return true;
                move(s,e.x(),e.y());return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s,e)->{
                if(drag==null||e.button()!=0)return true;
                move(s,e.x(),e.y());end();return false;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s,x,y,dx,dy)->!resize(s,x,y,dy));
            ScreenEvents.afterRender(screen).register((s,g,x,y,dt)->draw(s,g,x,y));
            ScreenEvents.remove(screen).register(s->end());
        });
    }
    private static void end(){if(drag!=null)Konfig.zmieniono();drag=null;}
    private static int gs(){return mc.getWindow().getGuiScale();}
    private static int listX(int w){return Math.clamp(Math.round(w*(.5f+GR_X.f()/100)),19,w-19);}
    private static int listY(int h){return Math.clamp(Math.round(h*GR_Y.f()/100)+26,3,h-36);}
    private static boolean editing(){return CZAT_HUD.wl&&mc.player!=null&&!mc.options.hideGui&&!mc.getDebugOverlay().showDebugScreen();}
    private static boolean score(){return TABLICA.wl&&!TAB_UKRYJ.v&&System.nanoTime()-tabKiedy<300_000_000L;}
    private static boolean list(){return GRACZE.wl&&!GR_UKRYJ.v;}
    private static Object hit(Screen s,double x,double y){
        if(!editing()||y>=s.height-18)return null;
        int k=gs();
        for(int i=ELEMENTY.size()-1;i>=0;i--){
            var e=ELEMENTY.get(i);
            if(e.modul.wl&&e.visible&&e.pw>0&&e.ph>0&&x*k>=e.px-2&&x*k<=e.px+e.pw+2&&y*k>=e.py-2&&y*k<=e.py+e.ph+2)return e;
        }
        if(list()&&Math.abs(listX(s.width)-x)<=18&&y>=listY(s.height)&&y<listY(s.height)+13)return LIST;
        if(score()&&x*k>=tabX0&&x*k<=tabX1&&y*k>=tabY0&&y*k<=tabY1)return SCORE;
        return null;
    }
    static void reset(boolean board){
        if(board){TAB_X.ustaw(0);TAB_Y.ustaw(0);TAB_PION.ustaw(0);TAB_SKALA.ustaw(100);}
        else{GR_X.ustaw(0);GR_Y.ustaw(0);GR_SKALA.ustaw(100);}
        Konfig.zmieniono();
    }
    public static boolean press(Screen s,double x,double y,int button){
        Object o=hit(s,x,y);if(o==null||button!=0&&button!=1)return false;
        if(button==1){
            if(o instanceof Element e){e.rozmiar.v=e.rozmiar.dom;e.naMiejsce();}
            else reset(o==SCORE);
            return true;
        }
        drag=o;
        if(o instanceof Element e){u=x*gs()-e.px;v=y*gs()-e.py;}
        else{u=x-s.width*(o==SCORE?-TAB_X.v:GR_X.v)/100;v=y-s.height*(o==SCORE?TAB_PION.v:GR_Y.v)/100;}
        return true;
    }
    public static void move(Screen s,double x,double y){
        if(drag instanceof Element e){
            int w=mc.getWindow().getWidth(),h=mc.getWindow().getHeight();
            float nx=(float)(x*gs()-u),ny=(float)(y*gs()-v);
            if(Math.abs(nx+e.pw/2-w/2f)<4*gs())nx=(w-e.pw)/2;
            if(Math.abs(ny+e.ph/2-h/2f)<4*gs())ny=(h-e.ph)/2;
            e.postaw(Math.clamp(nx,0,Math.max(0,w-e.pw)),Math.clamp(ny,0,Math.max(0,h-e.ph)),Hud.baza(),w,h);
        }else if(drag==SCORE){
            TAB_X.ustaw(Math.min((u-x)*100/s.width,Math.max(0,99-(tabX1-tabX0)*100/gs()/s.width)));
            double limit=Math.max(0,49-(tabY1-tabY0)*50/gs()/s.height),base=TAB_Y.v*50/s.height;
            TAB_PION.ustaw(Math.clamp((y-v)*100/s.height,base-limit,base+limit));
        }else if(drag==LIST){
            GR_X.ustaw((x-u)*100/s.width);GR_Y.ustaw((y-v)*100/s.height);
        }
    }
    public static boolean resize(Screen s,double x,double y,double delta){
        if(delta==0)return false;
        Object obj=hit(s,x,y);if(obj==null)return false;
        int dir=delta>0?1:-1;
        if(obj instanceof Element e)e.rozmiar.v=Math.clamp(e.rozmiar.v+dir,0,e.rozmiar.nazwy.length-1);
        else{var scale=obj==SCORE?TAB_SKALA:GR_SKALA;scale.ustaw(scale.v+dir*5);}
        Konfig.zmieniono();return true;
    }
    static void transformed(GuiGraphics g,boolean board,Runnable render){
        float w=g.guiWidth(),h=g.guiHeight(),x=board?w:w/2,y=board?h/2:0;
        float scale=(board?TAB_SKALA:GR_SKALA).f()/100;
        float dx=(board?-TAB_X.f():GR_X.f())*w/100,dy=board?h*TAB_PION.f()/100-TAB_Y.f()/2:h*GR_Y.f()/100;
        if(scale==1&&dx==0&&dy==0){render.run();return;}
        g.pose().pushMatrix();
        try{g.pose().translate(x+dx,y+dy);g.pose().scale(scale,scale);g.pose().translate(-x,-y);render.run();}
        finally{g.pose().popMatrix();}
    }
    private static void draw(Screen s,GuiGraphics g,int mx,int my){
        if(!editing())return;
        Object o=drag!=null?drag:hit(s,mx,my);
        if(list()){
            int x=listX(s.width),y=listY(s.height);
            g.fill(x-18,y,x+18,y+13,0xcc17140c);
            g.drawCenteredString(mc.font,"TAB",x,y+3,o==LIST?0xffffd332:0xffe6dec6);
        }
        if(o==null)return;
        int k=gs();String name;
        if(o instanceof Element e){
            int x=(int)(e.px/k)-2,y=(int)(e.py/k)-2;
            g.renderOutline(x,y,(int)(e.pw/k)+4,(int)(e.ph/k)+4,0xffffd332);
            name=pl.licho.Jezyk.t(e.modul.nazwa);
        }else name=(o==SCORE?"Scoreboard  "+TAB_SKALA.i():"TAB  "+GR_SKALA.i())+"%";
        String note=name+(pl.licho.Jezyk.angielski()?"  •  Drag / wheel / RMB reset":"  •  Przeciągnij / kółko / PPM reset");
        int x=Math.clamp(mx+6,3,Math.max(3,s.width-mc.font.width(note)-4)),y=my>25?my-18:my+15;
        g.fill(x-2,y-2,x+mc.font.width(note)+2,y+11,0xe0120e08);g.drawString(mc.font,note,x,y,0xffffd332,false);
    }
}
