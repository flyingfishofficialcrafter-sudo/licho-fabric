package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;
import static net.minecraft.util.Mth.*;
import pl.licho.ust.Moduly;

/** World-space paths in a local frame fixed at the impact. Render-thread only.
 * All geometry uses the existing light batch. No per-particle tasks or entities. */
final class Finale {
    private static final int[] MAIN={0xffad43,0xff6822,0xff591e,0xffdf8b,0xff6a20,0x52ffce,0x6ab8ff,0x60ffe1,0xffaf39,0xff3973,0x56eafb,0xfff0cc,0xffba57,0xff91bc,0x78edff};
    private static final int[] EDGE={0xff437e,0xffdf68,0xffbd36,0xa05aff,0xffcd6c,0x9752eb,0xd4f8ff,0x2369ff,0xf04425,0xffbdce,0x9a6bff,0x96baff,0xd44b22,0xffedb5,0xff64b1};
    private static float x,y,z,r,cs,sn,u,fade,detail;
    private static int a,b,seed,steps;
    private Finale(){}
    private static float ease(float v){v=clamp(v,0,1);return v*v*(3-2*v);}
    private static float rnd(int i){
        int h=(seed+0x9e3779b9*i)*0x45d9f3b;
        h=(h^(h>>>16))*0x45d9f3b;
        return ((h^(h>>>16))&65535)/65535f;
    }
    private static int paint(int c,float k){return (c&0xffffff)|(Math.round(255*clamp(k*fade,0,1))<<24);}
    private static float xx(float h,float d){return x+r*(sn*h+cs*d);}
    private static float zz(float h,float d){return z+r*(-cs*h+sn*d);}
    private static void point(int i,float h,float v,float d,float width,float t){
        X[i]=xx(h,d);Y[i]=y+r*v;Z[i]=zz(h,d);U[i]=t;S[i]=width*r;W[i]=t;
    }
    private static void stroke(int n,int color,int end,float k){
        if(k<=.01f||!miejsce(n))return;
        farba(20,0,paint(color,k),end);doKamery(n+1);wstega(n+1,0);
    }
    private static void gem(int kind,float h,float v,float d,float w,float height,float angle,int color,int edge,float alpha){
        if(w<=.001f||height<=.001f||alpha<=.005f)return;
        farba(kind,0,paint(color,alpha),edge);
        obrazek(xx(h,d),y+r*v,zz(h,d),w*r,height*r,angle,1,0);
    }
    private static void star(float h,float v,float d,float size,int c){
        gem(21,h,v,d,size,size,0,c,0xfff4de,.95f);
    }
    // A ribbon in a tilted plane; tapered at both ends for partial arcs.
    private static void arc(float h,float v,float d,float radius,float tilt,float roll,float start,float sweep,float width,int c,int e,float alpha){
        int n=Math.max(7,(int)(steps*Math.abs(sweep)/TWO_PI));
        float co=cos(roll),si=sin(roll),ct=cos(tilt),st=sin(tilt);
        for(int i=0;i<=n;i++){
            float s=i/(float)n,p=start+s*sweep,dx=radius*cos(p),dy=radius*sin(p);
            point(i,h+dx*co-dy*ct*si,v+dx*si+dy*ct*co,d+dy*st,width*(Math.abs(sweep)>6.27f?1:sin(PI*s)),s);
        }
        stroke(n,c,e,alpha);
    }
    private static void curve(float h0,float v0,float d0,float h1,float v1,float d1,float h2,float v2,float d2,float w,int c,int e,float alpha){
        int n=steps/3;
        for(int i=0;i<=n;i++){
            float s=i/(float)n,o=1-s,j=o*o,k=2*o*s,l=s*s;
            point(i,j*h0+k*h1+l*h2,j*v0+k*v1+l*v2,j*d0+k*d1+l*d2,w*sin(PI*s),s);
        }
        stroke(n,c,e,alpha);
    }
    private static void burst(float h,float v,float start,int count,float power,float gravity,int c,int e){
        float age=u-start;
        if(age<=0)return;
        int n=Math.max(6,Math.round(count*detail));
        for(int i=0;i<n;i++){
            float t=age*(1.15f+.45f*rnd(i+14));
            if(t>=1)continue;
            float ph=i*2.399963f+start*7,depth=rnd(i+150)*1.6f-.8f;
            float axis=sqrt(1-depth*depth),dx=axis*cos(ph),dy=axis*sin(ph),s=power*(.5f+.5f*rnd(i+80));
            float dist=s*t*(2-t),py=v+dy*dist-gravity*t*t,px=h+dx*dist;
            float len=(.09f+.23f*rnd(i+26))*(1-t);
            gem(22,px,py,dist*depth,.03f*(1-t),len,ph-HALF_PI,i%3==0?c:e,c,1-t*t);
            if(i%5==0)star(px,py,dist*depth,.115f*(1-t),c);
        }
    }
    private static void wing(boolean phoenix){
        float open=ease(4*u),lift=.65f+sin(PI*u)*.8f,flap=.52f*sin(8*u);
        for(int side=-1;side<=1;side+=2){
            for(int i=0;i<8;i++){
                float s=i/7f,reach=side*open*(1.68f-.8f*s),top=lift+1.05f-1.42f*s+flap;
                curve(0,lift-.24f,0,side*(.8f-.42f*s),lift+.93f-.85f*s,-.22f,reach,top,.26f*s,
                        .115f-.057f*s,i%3==0?b:a,b,1);
                if(!phoenix)gem(22,reach*.85f,top-.10f,.26f*s,.071f,.30f,-side*(.8f+s),a,b,.87f);
                else if(i%2==0)star(reach,top,.26f*s,.095f,b);
            }
            if(phoenix)curve(0,lift+.28f,0,-side*.54f,lift-.31f,.42f,side*.54f,lift-1.1f,0,.135f,b,a,1);
        }
        star(0,lift,.2f,.34f,b);
        if(phoenix)gem(22,0,lift+.18f,.15f,.118f,.42f,0,b,a,1);
        else arc(0,lift+.62f,0,.34f,1.31f,0,0,TWO_PI,.065f,a,b,1);
    }
    private static void orb(float h,float v,float d,float radius,int c,int e){
        gem(23,h,v,d,radius,radius,0,c,e,1);
    }
    private static void spiral(int count,float size,float top,boolean fire){
        for(int j=0;j<count;j++){
            float angle=j*TWO_PI/count;
            for(int i=0;i<=steps;i++){
                float s=i/(float)steps,ph=angle+u*10+s*7,rad=size*(1-s*.65f)*(.6f+.4f*sin(u*PI));
                point(i,cos(ph)*rad,.07f+top*s+u*.44f,rad*sin(ph),(.06f+(fire?.12f:.027f))*sin(s*PI),s);
            }
            stroke(steps,(j&1)==0?a:b,b,.95f);
        }
    }
    static void draw(int style,double wx,double wy,double wz,float factor,float yaw,float age,int hash,int first,int second){
        x=(float)(wx-kx);y=(float)(wy-ky);z=(float)(wz-kz);
        float dist=x*x+y*y+z*z;
        if(dist>6400||age<0||age>=1||!miejsce(8))return;
        r=factor;cs=cos(yaw);sn=sin(yaw);u=age;seed=hash;
        a=style<11?first:MAIN[style-12];b=style<11?second:EDGE[style-12];
        float density=(style<11?Moduly.EFEKTY_ILE:Moduly.FIN_MC_ILE).f()/100;
        detail=density*(dist>625?.32f:dist>196?.60f:1);
        steps=dist>625?16:dist>196?24:40;
        fade=ease(u*12)*(1-ease((u-.64f)/.36f));
        float rise=ease(u*3.4f),pulse=sin(PI*u),spin=u*TWO_PI;
        switch(style){
            case 0 -> { // jaws closing from opposite sides
                float gap=(1-ease((u-.22f)*3))*.94f;
                orb(0,1,0,.70f*pulse,0x241527,a);
                for(int sign=-1;sign<=1;sign+=2){
                    for(int i=-4;i<=4;i++){
                        float h=i*.2f;
                        gem(22,h,1+sign*(gap+h*h*.38f),.1f,.103f,(.32f-.17f*Math.abs(h))*rise,sign*h*.54f,a,b,1);
                    }
                    curve(-1,1+sign*gap,.08f,0,1+sign*(gap+.66f),.1f,1,1+sign*gap,.08f,.095f,b,a,1);
                }
                burst(0,1,.48f,26,1.35f,.48f,a,b);
            }
            case 1 -> { // an arc of spinning playing cards
                for(int i=0;i<7;i++){
                    float ph=(i-3)*.43f*rise+.25f*sin(spin),rad=rise*(1.28f-.55f*ease((u-.55f)*3));
                    float h=sin(ph)*rad,v=.73f+cos(ph)*rad,d=.35f*sin(3*ph+spin),w=.19f*(.25f+.75f*Math.abs(cos(spin*1.6f+i)));
                    farba(24,i%4,paint(a,1),b);obrazek(xx(h,d),y+r*v,zz(h,d),w*r,.3f*r,-ph,1,0);
                    star(h,v+.30f,d,.088f,b);
                }
                arc(0,.71f,0,1.46f*rise,.2f,0,.08f,3,.047f,a,b,.85f);
                burst(0,1,.39f,18,1.4f,.55f,b,a);
            }
            case 2 -> {
                float sweep=ease((u-.06f)*4);
                curve(-1.6f,.06f,0,-.6f+.66f*sweep,1.52f,.31f,-1.6f+3.26f*sweep,.06f+2.10f*sweep,-.22f,.17f*(1-u),b,a,1);
                for(int i=0;i<3;i++)arc(0,1,0,1.25f+i*.12f,1.24f,.63f,spin+i*.22f,3.8f,.08f-i*.013f,a,b,1);
                burst(0,1,.17f,29,1.6f,.2f,a,b);
            }
            case 3 -> {
                for(int i=0;i<6;i++){
                    float ph=i*PI/3,dx=cos(ph),dz=sin(ph),v=rise*(1.61f+.55f*rnd(i));
                    curve(dx*.89f,0,dz*.89f,-dx*.32f,v*.61f,-dz*.42f,dx*.79f,v,dz*.79f,.14f,b,a,1);
                    for(int j=0;j<3;j++)gem(43,dx*(.4f+.19f*j),v-j*.27f,dz*.83f,.14f,.22f,ph+u*3,a,b,.95f);
                }
            }
            case 4 -> {
                for(int j=0;j<4;j++){
                    int n=14;
                    for(int i=0;i<=n;i++){
                        float s=i/(float)n,dx=(rnd(i+j*90+(int)(u*9)*121)-.5f)*.49f;
                        point(i,dx*(1-s)+(j==0?0:(j-2)*1.36f*(1-s)),.1f+3.66f*(1-s),.15f*sin(i*3),j==0?.106f:.047f,s);
                    }
                    stroke(n,a,b,1-ease((u-.28f)*3));
                }
                arc(0,.14f,0,1.64f*rise,HALF_PI,0,0,TWO_PI,.12f,b,a,1);
                burst(0,.18f,.15f,41,1.45f,.96f,a,b);
            }
            case 5 -> {
                float scale=rise*(1-ease((u-.61f)*3));
                for(int i=0;i<4;i++)arc(0,1,0,scale*(1.08f+.13f*i),1.27f,-.27f,spin+i*1.56f,4.4f,.08f,i%2==0?a:b,b,1);
                orb(0,1,0,scale*.86f,0x11091d,b);
                arc(0,1,0,scale*.72f,.28f,.8f,-2*spin,4.6f,.068f,a,b,1);
                burst(0,1,.69f,16,.91f,0,b,a);
            }
            case 6,22 -> {
                boolean frost=style==6;
                for(int i=0;i<9;i++){
                    float ph=TWO_PI*i/9,rad=frost?.68f:1,fall=ease((u-.5f)*2.5f);
                    float w=.105f+rnd(i+3)*.10f,ht=(.45f+rnd(i)*.56f)*ease(u*5-i*.1f);
                    gem(22,cos(ph+spin*.22f)*rad*(1+fall),frost?ht-.23f*fall:1.04f+.47f*sin(ph*2+spin),
                        sin(ph+spin*.22f)*rad,w,ht*(frost?1:.64f),-cos(ph)*(frost?.26f:.65f)-fall,a,b,1);
                }
                if(frost)gem(46,0,1.49f,.65f,.34f,.34f,spin*.31f,b,a,1);
                else gem(22,0,1.29f,0,.38f,.94f,pulse*.38f,b,a,1);
                burst(0,1,.46f,23,1.25f,1.2f,b,a);
            }
            case 7 -> {
                for(int s=-1;s<=1;s+=2)for(int j=0;j<3;j++){
                    float h=s*(1.5f-.16f*j),v=2.32f-.20f*j;
                    curve(h,v,0,s*.14f,1.2f,.64f,-h*.6f,.06f,.23f,.096f-j*.014f,b,a,ease(u*8-j*.56f));
                }
                burst(0,1,.22f,22,1.2f,.46f,b,a);
            }
            case 8,16 -> {
                boolean ash=style==16;
                for(int i=0;i<(int)(64*detail);i++){
                    float s=(u*1.14f+rnd(i))%1,ph=rnd(i+26)*TWO_PI+u*2;
                    float h=(.12f+.64f*s)*cos(ph),v=.04f+s*2.73f,sz=sin(PI*s);
                    if(ash)gem(22,h,v,.46f*sin(ph),.053f*sz,.088f*sz,ph,a,b,sz);
                    else gem(21,h,v,.46f*sin(ph),.072f*sz,.32f*sz,0,a,b,sz);
                }
                if(!ash)arc(0,.06f+2.55f*u,0,.82f*pulse,HALF_PI,0,0,TWO_PI,.085f,a,b,1);
            }
            case 9 -> {
                for(int i=0;i<(int)(44*detail);i++){
                    float ph=rnd(i)*TWO_PI+u*4,rad=(.36f+rnd(i+41))*rise;
                    float v=.95f+sin(PI*u)*(.4f+1.44f*rnd(i+2))-u*(.65f+rnd(i+108));
                    gem(42,rad*cos(ph),v,rad*sin(ph),.079f,.154f,ph+spin*2,i%3==0?a:b,a,.98f);
                }
                spiral(2,.7f,2,false);
            }
            case 10,19 -> {
                int n=style==10?1:5;
                for(int j=0;j<n;j++){
                    for(int i=0;i<=steps;i++){
                        float s=i/(float)steps,q=u-s*.31f,ph=j*TWO_PI/n+q*7;
                        float rad=(n==1?.35f:.89f)*sin(PI*clamp(q,0,1));
                        point(i,rad*cos(ph),.24f+2.60f*q+.21f*sin(ph*2),rad*sin(ph),.11f*(1-s),s);
                    }
                    stroke(steps,a,b,1);
                    farba(21,0,paint(b,1),a);obrazek(X[0],Y[0],Z[0],.22f*r,0,1,0);
                }
                if(n==1)arc(0,2.4f,0,.57f,1.24f,0,0,TWO_PI,.06f,b,a,1);
            }
            case 12 -> {
                for(int j=0;j<3;j++){
                    float k=.13f+.13f*j,h=j==0?0:j==1?-.82f:.86f,v=j==0?2.36f:1.84f;
                    if(u<k)star(h*u/k,v*u/k,0,.23f,b);
                    burst(h,v,k,31,1.21f,1.04f,j==1?b:a,j==2?0x49efff:b);
                }
            }
            case 13,23 -> wing(style==13);
            case 14 -> {spiral(4,.98f,2.3f,true);burst(0,.66f,.2f,30,1.37f,.36f,a,b);}
            case 15 -> {
                for(int i=0;i<3;i++)arc(0,1.25f,0,1.36f*rise,1.2f,i*PI/3+u,0,TWO_PI,.081f,a,b,1);
                star(0,1.25f,0,.94f*pulse,a);burst(0,1.25f,.19f,53,1.8f,.38f,b,a);
            }
            case 17 -> {
                for(int i=0;i<31;i++){
                    float h=(i-15)*.102f,ph=h*3+spin,d=.43f*cos(ph),top=1.77f+.43f*sin(ph)+.27f*cos(h*6-u);
                    curve(h,.42f+d,d,h+.34f*sin(spin),1.42f,d-.25f,h+.16f,top+.38f,d,.061f,i%7<3?b:a,a,.71f);
                    if(i%4==0)star(h,top+.18f,d,.085f,b);
                }
            }
            case 18 -> {
                for(int j=0;j<4;j++){
                    float s=clamp((u-.085f*j)*1.38f,0,1);
                    if(s>0)arc(0,.13f+.27f*j,0,2*(2*s-s*s),HALF_PI-.1f*j,0,0,TWO_PI,.138f*(1-s),a,b,1-s*s);
                }
                burst(0,.34f,.15f,24,1.91f,.6f,b,a);
            }
            case 20 -> {
                burst(0,.97f,.04f,48,1.83f,1.55f,b,a);
                burst(.24f,1.35f,.19f,23,1.26f,1.24f,a,b);
                for(int j=0;j<6;j++)star(cos(j)*rise*.62f,.72f+sin(j)*.41f,0,.65f*(1-u),a);
            }
            case 21 -> {
                for(int j=0;j<2;j++){
                    float size=(.068f-.011f*j)*rise*(1+.082f*sin(u*18));
                    for(int i=0;i<=steps;i++){
                        float ph=TWO_PI*i/steps,si=sin(ph);
                        point(i,16*size*si*si*si,1.28f+size*(13*cos(ph)-5*cos(2*ph)-2*cos(3*ph)-cos(4*ph)),.16f*j,.087f,i/(float)steps);
                    }
                    stroke(steps,j==0?a:b,b,1);
                }
                burst(0,1,.36f,22,1.24f,.22f,b,a);
            }
            case 24 -> {
                orb(0,1.23f,0,1.05f*rise,0x130d22,a);
                for(int j=0;j<6;j++)arc(0,1.23f,0,(.82f+j*.042f)*rise,.08f,0,spin+j,2.16f,.056f,j%2==0?b:a,a,.85f);
                star(.84f*cos(spin)*rise,1.23f+.84f*sin(spin)*rise,.19f,.42f,a);
            }
            case 25 -> {
                for(int j=0;j<2;j++)for(int i=0;i<9;i++){
                    float ph=i*TWO_PI/9+j*.35f+u*.7f,len=(1.34f-.55f*j)*rise,dx=cos(ph)*len,dz=sin(ph)*len;
                    float tip=2.1f-rise*(1.11f-.70f*j)+.12f*sin(spin);
                    for(int s=-1;s<=1;s+=2)curve(0,.1f,0,dx*.75f+s*.43f*sin(ph),.23f,dz*.75f-s*.43f*cos(ph),dx,tip,dz,.085f,j==0?a:b,b,1);
                }
                star(0,1.13f,0,.54f*pulse,b);
            }
            case 26 -> {
                for(int side=-1;side<=1;side+=2){
                    for(int i=0;i<=steps;i++){
                        float s=i/(float)steps,t=(u-s*.31f)*8,rad=1.36f*(1-.66f*ease((u-.56f)*3));
                        point(i,side*cos(t)*rad,1.19f+side*sin(t)*.84f,.47f*sin(t*2),.143f*(1-s),s);
                    }
                    stroke(steps,side==1?a:b,side==1?b:a,1);
                    farba(21,0,paint(side==1?a:b,1),0xffffff);obrazek(X[0],Y[0],Z[0],.39f*r,0,1,0);
                }
                burst(0,1.1f,.61f,26,1.54f,.41f,a,b);
            }
        }
    }
}
