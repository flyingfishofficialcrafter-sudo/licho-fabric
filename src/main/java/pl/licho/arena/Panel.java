package pl.licho.arena;

import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.licho.ust.*;
import static pl.licho.arena.Arena.t;

/** Compact, keyboard accessible training and session controls. */
public final class Panel extends Screen {
    private final Screen parent;
    private boolean more;
    private record Row(String name, String note, Runnable click){}
    private final ArrayList<Row> rows=new ArrayList<>();
    private int chosen, left, top, size, row;
    private double lastX=-1,lastY=-1;
    public Panel(Screen parent){super(Component.literal("Licho Studio"));this.parent=parent;}
    @Override protected void init(){
        rows.clear();
        if(more){
            toggle("crowd",t("Gęsty tłum","Crowd boost"));
            toggle("smart",t("Walka bez ozdób","Combat focus"));
            toggle("low",t("Niskie opóźnienie","Low latency"));
            toggle("stats",t("Historia walk","Fight history"));
            toggle("trails",t("Smugi pocisków","Projectile trails"));
            toggle("evolve",t("Efekty serii","Streak effects"));
            toggle("dynamic",t("Skala świata • test","World scale • test"));
        }else if(minecraft.level==null||Arena.running()){
            add(t("Cele treningowe","Practice targets"),t("Trzy nieruchome cele","Three stationary targets"),()->Arena.enter(minecraft,1));
            add(t("Pojedynek","Duel"),t("Strażnik z mieczem","One sword guard"),()->Arena.enter(minecraft,2));
            add(t("Fale","Waves"),t("Strażnicy i łucznicy","Guards and archers"),()->Arena.enter(minecraft,3));
        }
        if(!more && minecraft.level!=null){
            add(t("Profil FPS","FPS preset"),Gotowe.aktualny()+"   ›",()->{Gotowe.nastepny();init();});
            add(t("Opcje Studio","Studio options"),t("Płynność, walka","Performance, combat"),()->{more=true;chosen=0;init();});
            add(t("Ustawienia Licha","Licho settings"),t("HUD, efekty, grafika","HUD, effects, graphics"),()->minecraft.setScreen(pl.licho.gui.Menu.naStart(this)));
        }
        add(t("Wróć","Back"),"Esc",this::onClose);
        size=Math.min(300,width-20);left=(width-size)/2;
        row=Math.clamp((height-48)/rows.size(),19,31);top=(height-row*rows.size()+28)/2;
    }
    private void add(String name,String note,Runnable click){rows.add(new Row(name,note,click));}
    private void toggle(String k,String label){
        add(label,Studio.enabled(k)?t("Wł.","On"):t("Wył.","Off"),()->{Studio.toggle(k);init();});
    }
    @Override public void onClose(){
        if(more){more=false;chosen=0;init();}else minecraft.setScreen(parent);
    }
    private int hover(double x,double y){
        if(x<left||x>=left+size||y<top||y>=top+row*rows.size())return -1;
        return (int)(y-top)/row;
    }
    @Override public void render(GuiGraphics g,int x,int y,float dt){
        if(minecraft.level==null)pl.licho.start.Tlo.rysuj(g,true);
        g.fill(0,0,width,height,0x990c0905);
        g.fill(left-7,top-32,left+size+7,top+row*rows.size()+5,0xf5151009);
        g.fill(left-7,top-32,left+size+7,top-30,0xfff5cc28);
        g.drawString(font,!more&&(Arena.running()||minecraft.level==null)?"LICHO  /  ARENA":"LICHO  /  STUDIO",left+5,top-20,0xfff5cc28,false);
        if(!more&&Arena.running())g.drawString(font,t("Tryb = nowa runda","Mode = new round"),left+size-110,top-20,0xffd5c9ab,false);
        int hit=hover(x,y);if((lastX!=x||lastY!=y)&&hit>=0)chosen=hit;lastX=x;lastY=y;
        for(int i=0;i<rows.size();i++){
            int b=top+i*row;boolean on=chosen==i;
            var option=rows.get(i);
            g.fill(left,b,left+size,b+row-3,on?0xfff2cb2e:0xff30281a);
            g.fill(left,b+row-5,left+size,b+row-3,on?0xffb68012:0xff090702);
            g.drawString(font,option.name,left+8,b+row/2-6,on?0xff171006:0xfffff2dc,false);
            g.drawString(font,option.note,left+size-font.width(option.note)-8,b+row/2-6,on?0xff482e09:0xffc9bf9f,false);
        }
    }
    private void pick(int n){pl.licho.Dzwieki.klik();rows.get(n).click.run();}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        int n=hover(e.x(),e.y());if(e.button()!=0||n<0)return false;pick(n);return true;
    }
    @Override public boolean keyPressed(KeyEvent e){
        switch(e.key()){
            case GLFW.GLFW_KEY_UP -> chosen=Math.floorMod(chosen-1,rows.size());
            case GLFW.GLFW_KEY_DOWN -> chosen=(chosen+1)%rows.size();
            case GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_SPACE -> pick(chosen);
            case GLFW.GLFW_KEY_F8 -> onClose();
            default -> {return super.keyPressed(e);}
        }
        return true;
    }
}
