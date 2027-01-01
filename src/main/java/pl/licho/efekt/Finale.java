package pl.licho.efekt;

import static pl.licho.efekt.Blask.*;
import static net.minecraft.util.Mth.*;
import pl.licho.ust.Moduly;

/** World-space paths in a local frame fixed at the impact. Render-thread only.
 * All geometry uses the existing light batch. No per-particle tasks or entities. */
final class Finale {
    private static final int[] MAIN={0xffad43,0xff6c1a,0xff591e,0xffdf8b,0xff6a20,0x52ffce,0x6ab8ff,0x60ffe1,0xffaf39,0xff3973,0x9951ff,0xfff0cc,0xffba57,0xff90c1,0x78edff,0xbf4aff,0x148bff,0x18cfef,0xf71f41,0x22eaae,0xff3d13};
    private static final int[] EDGE={0xff437e,0xffdf68,0xffbd36,0xa05aff,0xffcd6c,0x9752eb,0xd4f8ff,0x2369ff,0xf04425,0xffbdce,0x55eaff,0x96baff,0xd44b22,0xffedb5,0xff64b1,0xffceff,0xc0fbff,0xc9ffff,0xff9a78,0xffda49,0xffebb5};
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
    private static final int FIRE=0xff4a0b, GOLD=0xffbc38, WHITE=0xfff3d9, COAL=0x17141c;
    static int primary(int style){return MAIN[style-12];}
    static int secondary(int style){return EDGE[style-12];}
    private static float window(float start,float end,float t){
        float q=clamp((t-start)/(end-start),0,1);
        return ease(q*6)*(1-ease((q-.43f)*1.76f));
    }
    private static void sprite(int material,float h,float v,float d,float w,float ht,float angle,
                               int c,int e,float opacity,float phase){
        if(opacity<.006f||w<.003f||ht<.003f)return;
        // Smoke and fire fade where they touch the floor instead of being cut by it.
        int cut=material<3?Math.round(63*clamp((ht-v)/(2*ht),0,1)):0;
        farba(22,material|cut<<4,paint(c,opacity),e);
        obrazek(xx(h,d),y+r*v,zz(h,d),r*w,r*ht,material==0?0:angle,u,phase);
    }
    private static void glow(float h,float v,float d,float w,float ht,int c,float opacity){
        if(opacity<.005f)return;
        farba(21,0,paint(c,opacity),WHITE);
        obrazek(xx(h,d),y+r*v,zz(h,d),r*w,r*ht,0,u,0);
    }
    private static void ground(float rad,int c,float opacity){
        if(opacity<.01f)return;
        farba(21,0,paint(c,opacity),c);
        kartka(x,y+.028f*r,z,rad*r,0,0,0,0,rad*r,u,0);
    }
    private static void ember(float h,float v,float d,float size,float length,float angle,int c,float alpha){
        if(size<.002f||v<.005f||alpha<.004f)return;
        farba(23,0,paint(c,alpha),WHITE);
        obrazek(xx(h,d),y+r*v,zz(h,d),size*r,length*r,angle,u,0);
    }
    private static void smoke(float start,float end,float level,float radius,float height,float drift,int dark,int rim,int count){
        float life=(u-start)/(end-start);
        if(life<=0||life>=1)return;
        int n=Math.round(count*(.4f+.6f*detail));
        for(int i=0;i<n;i++){
            float t=(life-.31f*rnd(i+5))*1.36f;
            if(t<=0||t>=1)continue;
            float ph=i*2.39996f+rnd(732)*TWO_PI+.68f*t*sin(i),dx=cos(ph),dz=sin(ph);
            float rad=radius*(.21f+.79f*rnd(i+38))*(.22f+.78f*t*(2-t));
            float v=level+height*(.18f+.91f*rnd(i+79))*t+.15f*sin(i+t*6);
            float w=(.28f+.47f*rnd(i+61))*(.43f+1.05f*t);
            sprite(0,dx*rad+t*drift,v,dz*rad-.15f,w,w*1.16f,ph*.46f+t*.42f,dark,rim,.72f*window(0,1,t),rnd(i));
        }
    }
    // Light particles ride ballistic arcs. Streaks follow velocity including the fall.
    private static void sparks(float start,float level,float side,float power,float lift,float gravity,int c,int e,int count){
        int n=Math.round(count*detail);
        if(u<=start)return;
        for(int i=0;i<n;i++){
            float t=(u-start-rnd(i+99)*.12f)*(1.38f+.81f*rnd(i+9));
            if(t<=0||t>=1)continue;
            float ph=i*2.399963f+start*7+.53f*rnd(i+93),dx=cos(ph),dz=sin(ph);
            float w=(.013f+.035f*rnd(i+54))*(1-.55f*t);
            float vx=power*(.15f+.85f*rnd(i+24)),vy=lift*(.12f+.88f*rnd(i+68));
            float h=side+vx*dx*t*(2-t),v=level+vy*t-gravity*t*t;
            if(v<0)continue;
            float angle=(float)Math.atan2(-vx*dx*2*(1-t),vy-2*gravity*t);
            float len=w*(.94f+5*(1-t)*rnd(i+100))*(.48f+Math.min(1,Math.abs(vy-2*gravity*t)*.44f));
            ember(h,v,dz*vx*t,w,len,angle,i%3==0?c:e,(1-t*t));
        }
    }
    // Evolving flame fronts. Each parcel rises and curls as its fuel runs out.
    private static void plume(float start,float end,float height,float width,float twist,float lean,int outer,int inner,int count){
        float t=(u-start)/(end-start);
        if(t<=0||t>=1)return;
        float fire=window(0,1,t);
        ground(2.2f*width+1,outer,.93f*fire);
        glow(0,.35f,0,width*2.6f,.87f,outer,.54f*fire);
        int n=Math.round(count*(.45f+.55f*detail));
        for(int i=0;i<n;i++){
            float p=(t*1.87f+rnd(i+35))%1;
            float ph=i*2.399963f+p*twist+t*twist*.5f;
            float rad=width*(.36f+.71f*rnd(i+70))*(1-.46f*p);
            float h=rad*cos(ph)+lean*p,v=.09f+height*p*(.61f+.58f*rnd(i+2))*ease(t*5);
            float d=rad*sin(ph),q=sin(PI*p),w=(.26f+.18f*rnd(i))*(1-.48f*p);
            if(i%4==0)w*=1.43f;
            sprite(1,h,v,d,w,w*(1.4f+1.2f*rnd(i+26)),.27f*sin(ph)-lean*.45f,outer,inner,q*fire,rnd(i));
        }
    }
    private static void cinders(int count,float drift,float rise,int c,int e){
        for(int i=0;i<Math.round(count*detail);i++){
            float q=(u-.05f-.47f*rnd(i+67))*1.81f;
            if(q<0||q>1)continue;
            float ph=rnd(i)*TWO_PI+q*2.1f,d=.57f*sin(ph);
            float h=(.3f+q*.5f)*cos(ph)+drift*q*(.41f+.76f*rnd(i+40));
            float v=.08f+1.73f*rnd(i+31)+q*rise*(.42f+.66f*rnd(i+11));
            float sz=.032f+.056f*rnd(i+7);
            ember(h,v,d,sz*.42f,sz,ph-.6f,i%4==0?c:e,1-q*q);
            if(i%14==0)glow(h,v,d,.16f,.16f,c,.6f*(1-q));
        }
    }
    // Fractal main discharge and tapered branches. All contacts stay anchored in space.
    private static void bolt(float h,float v,float d,float dh,float dv,float dd,float width,int c,int e,float alpha,int id){
        if(alpha<.01f)return;
        int n=steps/2;
        for(int i=0;i<=n;i++){
            float s=i/(float)n,dx=(rnd(id+i)-.5f)*width*2.24f,dy=(rnd(id+60+i)-.5f)*width;
            float noise=sin(s*PI);
            dx+=.13f*sin(8*s+id%27)+.052f*sin(19*s+id%13);
            point(i,h+dh*s+noise*dx,v+dv*s+noise*dy,d+dd*s+.19f*noise*sin(i*2.4f),width*(1.06f-.65f*s)*(.68f+.63f*rnd(id+i+34)),s);
        }
        stroke(n,c,e,alpha);
    }
    private static void lightning(float start,float h,float top,int c,int e,float power){
        float t=u-start;
        if(t<0||t>.37f)return;
        float alpha=(1-ease(t*2.71f))*(.78f+.22f*cos(t*34))*power;
        int key=seed+Math.min(3,(int)(t*12))*133;
        bolt(h,top,-.1f,-h,.07f-top,.15f,.195f,c,e,alpha,key);
        // Sample actual main channel joints before generating each fork.
        int n=steps/2;
        for(int j=0;j<7;j++){
            int joint=clamp(Math.round(n*(.12f+.81f*rnd(j+1))),1,n-1);
            float s=joint/(float)n, envelope=sin(PI*s);
            float branch=h*(1-s)+envelope*((rnd(key+joint)-.5f)*.195f*2.24f+.13f*sin(8*s+key%27)+.052f*sin(19*s+key%13));
            float depth=-.1f+.15f*s+.19f*envelope*sin(joint*2.4f);
            float v=top+(.07f-top)*s+envelope*(rnd(key+60+joint)-.5f)*.195f,dx=(j%2==0?1:-1)*(.5f+1.1f*rnd(j+13));
            float dy=-Math.min(v-.04f,.46f+1.62f*rnd(j+81));
            bolt(branch,v,depth,dx,dy,.31f*sin(j*2.4f),.081f,c,e,alpha,key+j*11);
            if(steps>24){
                float fx=(X[n/2]-x)/r,fz=(Z[n/2]-z)/r;
                bolt(fx*sn-fz*cs,(Y[n/2]-y)/r,fx*cs+fz*sn,dx*.17f,-.64f,.03f,.043f,c,e,alpha*.67f,key+j*7);
            }
        }
        glow(0,1,0,.71f,2.4f,c,alpha*.39f);
        ground(2.8f,c,alpha);
    }
    // A leader hits the shoulders, then separate return arcs follow the ejected fragments.
    private static void discharge(){
        float t=u-.135f;
        if(t<0){
            float charge=ease(u/.135f);
            glow(0,1.64f,-.2f,.77f,.79f,a,.58f*charge);
            for(int i=0;i<4;i++){
                float ph=i*1.57f+u*5;
                bolt(.76f*cos(ph),1.71f,.64f*sin(ph),-.69f*cos(ph),-.48f,-.57f*sin(ph),.053f,a,b,.6f*charge,93+i*9);
            }
            return;
        }
        float flash=1-ease(t*4.85f);
        if(flash>0){
            int id=seed+(int)(t*21)*59;
            bolt(-.64f,5.6f,-.28f,.64f,-4.27f,.43f,.31f,a,WHITE,flash,id);
            glow(0,1.31f,.16f,1.52f,.98f,a,.74f*flash);
            ground(2.84f,b,flash);
        }
        int count=Math.round(6+6*detail);
        for(int i=0;i<count;i++){
            float s=(t-.07f*rnd(i+77))*(1.87f+.68f*rnd(i+52));
            if(s<=0||s>=1)continue;
            float ph=i*2.39996f,rad=(.63f+1.28f*rnd(i+40))*s*(2-s);
            float h=cos(ph)*rad,d=sin(ph)*rad;
            float v=Math.max(.05f,1.13f+(rnd(i+8)*3.42f-1.47f)*s-1.77f*s*s);
            float light=(1-s*s)*(.65f+.35f*sin(s*36+i));
            bolt(h*.35f,1.2f*(1-s)+s*v*.64f,d*.32f,h*.65f,(v-1.2f)*(1-s)+s*v*.36f,d*.68f,
                 .067f+.042f*rnd(i),a,b,light,37*i+(int)(s*9));
            glow(h,v,d,.31f,.33f,b,.67f*light);
            ember(h,v,d,.059f,.14f,-ph,b,light);
        }
    }

    private static void burn(){
        smoke(.073f,1,.43f,.76f,2.27f,1.06f,0x15151c,0x89341f,19);
        ground(1.62f,FIRE,.81f*window(.01f,.75f,u));
        // Fire crawls along the outline. Keep the face visible until the front reaches it.
        for(int i=0;i<Math.round(11+11*detail);i++){
            float t=(u*2.42f+rnd(i))%1;
            float ph=i*2.39996f+t*.96f;
            float zone=clamp((u-.04f-.14f*rnd(i+22))*1.81f,0,1);
            float radius=.28f+.17f*rnd(i+5),height=zone*1.75f;
            float h=radius*cos(ph)+t*t*(.24f+.61f*u);
            float d=radius*sin(ph);
            float v=.08f+height+.82f*(t-.39f)+.29f*sin(ph);
            if(v<.035f)continue;
            float heat=sin(PI*t)*window(.012f,.886f,u);
            float size=(.18f+.16f*rnd(i+6))*(1-.35f*t);
            sprite(1,h,v,d,size,size*(1.6f+.93f*rnd(i+17)),-.25f-.46f*t,
                   0xc92204,i%3==0?0xffde59:0xff9f18,.83f*heat,rnd(i));
            if(i%4==0)glow(h,v,d,.73f,.48f,FIRE,.33f*heat);
        }
        plume(.015f,.58f,.78f,.48f,1.4f,.19f,0xca2008,0xff8821,9);
        cinders(127,1.39f,1.26f,0xffd953,FIRE);
        sparks(.51f,1.44f,.13f,.87f,2.5f,1.52f,GOLD,FIRE,43);
    }

    private static void groundCracks(int count,float rad,int c,int hot,float alpha){
        for(int i=0;i<count;i++){
            float ph=i*2.4f,dx=cos(ph),dz=sin(ph);
            float length=rad*(.51f+.49f*rnd(i+31))*ease(u*5.4f);
            for(int j=0;j<=9;j++){
                float s=j/9f,w=(rnd(23*i+j)-.5f)*.33f*s;
                point(j,dx*length*s+w*dz,.033f,dz*length*s-dx*w,.118f*(1-.86f*s),s);
                BX[j]=sn*dz-cs*dx;BY[j]=0;BZ[j]=-cs*dz-sn*dx;
            }
            if(alpha<.01f||!miejsce(9))return;
            farba(20,4,paint(c,alpha),hot);wstega(10,rnd(i+5));
        }
    }
    private static void shock(float start,int c,float rad,float height){
        float t=(u-start)*1.77f;
        if(t<=0||t>=1)return;
        float size=rad*t*(2-t);
        for(int i=0;i<Math.round(22*(.4f+.6f*detail));i++){
            float ph=i*2.4f+.32f*rnd(i),spread=.73f+.42f*rnd(i+18);
            float h=cos(ph)*spread,d=sin(ph)*spread,w=(.33f+.46f*t)*(.72f+.47f*rnd(i+39));
            float v=.05f+height*(.31f+.7f*rnd(i+8))*sin(PI*t);
            sprite(0,h*size,v,d*size,w,w*.69f,-h*.54f,0x443938,c,(1-t*t)*.73f,rnd(i));
            if(i%3==0)glow(h*size,v,d*size,.44f,.13f,c,(1-t)*.57f);
        }
    }
    private static void wind(int count,float speed,float width,float tall,int c,int e,boolean inward){
        for(int i=0;i<Math.round(count*detail);i++){
            float t=(u*1.3f+rnd(i+23))%1,ph=i*2.39f+t*speed;
            float rad=width*(.56f+.44f*rnd(i+91))*(inward?1-t:.54f+t*.52f);
            float h=rad*cos(ph),d=rad*sin(ph),v=inward?1+(1-t)*(rnd(i+19)*2-1):.05f+t*tall;
            float w=.074f+.23f*rnd(i+41);
            sprite(2,h,v,d,w*2.6f,w*.62f,-sin(ph),c,e,.36f*sin(PI*t),rnd(i));
            if(i%2==0)ember(h,v,d,.022f,.134f,-sin(ph)*1.21f,c,sin(PI*t));
        }
    }
    // Short, independently advected wakes. The leading edge follows the gust,
    // the older samples keep their earlier phase as the vortex tightens.
    private static void wakes(int count,float speed,float span,float lift,boolean inward,int c,int e){
        int n=steps/2;
        float life=window(.025f,.87f,u);
        if(life<.01f)return;
        for(int j=0;j<Math.round(count*(.4f+.6f*detail));j++){
            if(!miejsce(n))return;
            float age=(1.68f*u+rnd(j+18))%1;
            float start=rnd(j+77)*TWO_PI,base=.6f+.48f*rnd(j);
            for(int i=0;i<=n;i++){
                float s=i/(float)n,t=Math.max(0,age-.31f*(1-s));
                float phase=start+speed*t,rad=span*base*(inward?1-t:.24f+t*.71f);
                float v=inward?1+(rnd(j+15)-.5f)*lift*(1-t):.21f+lift*t;
                point(i,cos(phase)*rad,v+.13f*sin(phase*2),sin(phase)*rad,(.08f+.12f*rnd(j+9))*sin(s*PI),s);
            }
            farba(20,1,paint(c,.81f*life*sin(age*PI)),e);
            doKamery(n+1);wstega(n+1,rnd(j));
        }
    }

    // Debris uses a drag term and a delayed wind gust after the initial impact.
    private static void scatter(int material,int count,float lift,float breeze,int c,int e){
        for(int i=0;i<Math.round(count*detail);i++){
            float t=(u-.06f-.26f*rnd(i+11))*1.36f;
            if(t<=0||t>=1)continue;
            float ph=i*2.4f+t*(1.4f+2.6f*rnd(i+37)),rad=.24f+(.53f+.86f*rnd(i+43))*t*(2-t);
            float h=rad*cos(ph)+breeze*t*t,v=.31f+1.2f*rnd(i)+lift*t-2.27f*t*t;
            if(v<.035f)continue;
            float d=rad*sin(ph),sz=(.046f+.088f*rnd(i+63))*sin(PI*t);
            float tilt=ph+t*(i%2==0?3:-4),ww=sz*(.26f+.74f*Math.abs(sin(tilt)));
            if(material==42||material==3){
                boolean feather=material==3;
                sprite(feather?3:4,h+.13f*sin(tilt*2),v+.12f*cos(tilt),d,ww*1.38f,sz*(feather?2.36f:1.55f),
                       tilt,c,e,.93f,rnd(i));
                continue;
            }
            farba(material,i%4,paint(i%3==0?c:e,1),c);
            obrazek(xx(h,d),y+r*v,zz(h,d),ww*r,sz*(material==24?1.58f:1.32f)*r,tilt,1,0);
        }
    }
    private static void streak(float h0,float v0,float h1,float v1,float start,float width,int c,int hot){
        float t=clamp((u-start)*4.2f,0,1);
        if(t<=0||t>=1)return;
        float cut=1-(1-t)*(1-t)*(1-t);
        for(int i=0;i<=14;i++){
            float s=i/14f,p=clamp(cut-(1-s)*.95f,0,1);
            point(i,h0+(h1-h0)*p,v0+(v1-v0)*p+.11f*sin(PI*p),.27f+.25f*sin(p*PI),sin(PI*s)*width,s);
        }
        stroke(14,c,hot,1-t*t);
        glow(h0+(h1-h0)*cut,v0+(v1-v0)*cut,.34f,.45f,.34f,c,1-t);
    }
    private static void meteor(int side){
        float t=clamp((u-.04f)*2.8f,0,1);
        if(t<=0||t>=1)return;
        for(int i=14;i>=0;i--){
            float q=t-i*.026f;
            if(q<0)continue;
            float dx=side*2.18f*(1-q),v=.64f+2.88f*(1-q),d=-1.42f*(1-q);
            int c=side==1?a:b;
            float size=.36f*(1-i*.05f);
            sprite(0,dx,v,d,size*1.52f,size*1.66f,-side*.54f,COAL,c,.6f,rnd(i));
            sprite(1,dx,v,d,size,size*1.62f,-side*.61f,c,WHITE,.94f,rnd(i+3));
            if(i==0)glow(dx,v,d,1,1,c,1);
        }
    }
    private static void detonate(float start,float size,int outer,int inner){
        float time=u-start;
        if(time<0)return;
        float expand=1-(1-clamp(time*4,0,1))*(1-clamp(time*4,0,1));
        float hot=1-ease(time*2.38f);
        ground(size*2.32f,outer,hot);
        glow(0,.71f,0,2.4f*size,.44f,inner,.65f*(1-ease(time*8)));
        for(int i=0;i<17;i++){
            float ph=i*2.399f,rad=size*expand*(.24f+.66f*rnd(i+1));
            float v=.23f+size*(.35f+rnd(i+40))*expand+time*.88f;
            float w=size*(.35f+.34f*rnd(i+24))*(.36f+expand);
            float h=cos(ph)*rad,d=sin(ph)*rad;
            sprite(0,h,v,d,w,w*1.06f,ph*.25f,COAL,0xb35434,window(.01f,.75f,time),rnd(i+51));
            sprite(1,h,v,d,w*.92f,w*1.1f,ph,outer,inner,hot*(i%3==0?.33f:1),rnd(i));
        }
        sparks(start,.36f,0,2.11f*size,4.14f,4.5f,inner,outer,93);
        shock(start,0xcca27d,2.2f*size,.41f);
    }
    // Two wind-swept curtains with a continuous vertical gradient along the folds.
    private static void aurora(int layer){
        int n=steps;
        if(!miejsce(n))return;
        float phase=layer*.61f;
        farba(22,5,paint(layer==0?0x43f5c2:0x588aff,window(.01f,.98f,u)*(layer==0?.93f:.62f)),layer==0?0x3672de:0xdf8eff);
        for(int i=0;i<n;i++)for(int k=0;k<4;k++){
            float s=(i+((k==1||k==2)?1:0))/(float)n;
            float wave=s*7.7f-u*3.2f+phase, h=(s-.5f)*3.95f;
            float v=.21f+.36f*layer+.41f*sin(wave)+.08f*cos(wave*2.8f)+.52f*u;
            float d=-.28f+.47f*cos(wave)-.53f*layer;
            float top=k<2?0:1;
            w(xx(h+top*.31f,d),y+r*(v+top*2.27f),zz(h+top*.31f,d),s,top*2-1,u,phase);
        }
    }

    // Primary feathers fan out from a raised shoulder. Tips lag the downstroke.
    private static void phoenix(){
        float beat=ease((u-.09f)*3.64f),sweep=ease((u-.35f)*3.3f);
        float life=window(.09f,.89f,u);
        if(life<.01f)return;
        for(int side=-1;side<=1;side+=2)for(int j=0;j<2;j++)for(int i=0;i<12;i++){
            float q=(11-i)/11f,noise=rnd(113+j*12+i);
            float open=ease((u-.072f-.093f*q)*3.58f);
            float flap=sin(7.6f*u-.4f-.9f*q);
            float shoulder=1.11f+.58f*beat+.54f*sin(2.84f*q)+.48f*q*flap+.44f*sweep;
            float root=.16f+beat*q*1.13f;
            float len=(.55f+q*.53f+.19f*noise)*(j==0?1:.64f)*open;
            float pitch=.36f+q*1.24f+(.14f+.74f*q)*flap+.19f*noise-.19f*j;
            float dh=side*len*sin(pitch),dv=-len*cos(pitch);
            float h=side*root+.5f*dh,v=shoulder+.5f*dv-.09f*j,d=-.25f-.42f*q+.16f*j+.21f*q*sweep;
            float width=(.19f-.065f*q)*open;
            farba(22,3,paint(j==0?0x871327:0xd32308,life),j==0?0xff730c:0xffe682);
            kartka(xx(h,d),y+r*v,zz(h,d),sn*width*cos(pitch)*r,side*width*sin(pitch)*r,-cs*width*cos(pitch)*r,
                   .5f*r*sn*dh,.5f*r*dv,-.5f*r*cs*dh,u,noise);
            if(j==1 && i%2==0){
                sprite(1,h,v+.12f,d,.24f,.46f,-side*.61f,FIRE,GOLD,.67f*life,noise);
                glow(h,v,d,.54f,.56f,0xff6216,.41f*life);
            }
        }
    }

    private static void lotus(){
        // Petals grow from a common stem. The outer whorl opens first.
        for(int layer=0;layer<3;layer++)for(int i=0;i<9;i++){
            float ph=i*TWO_PI/9+.31f*layer+.28f*u,dx=cos(ph),dz=sin(ph);
            float q=rnd(i+layer*9),open=ease((u-.05f-.061f*layer-.055f*q)*3.2f);
            float len=(1.34f-.19f*layer+.18f*q)*open,tilt=(1.23f-.42f*layer+.13f*q)*open;
            if(len<.013f)continue;
            float rad=len*sin(tilt),up=len*cos(tilt),width=(.53f-.11f*layer)*open;
            float h=dx*rad*.55f,d=dz*rad*.55f;
            farba(22,4,paint(layer==0?0x820c46:0xd83276,window(.05f,.91f,u)),layer==2?WHITE:0xffb6cc);
            kartka(xx(h,d),y+r*(.094f+up*.5f),zz(h,d),r*width*(cs*dx-sn*dz),0,r*width*(sn*dx+cs*dz),
                   r*.5f*rad*(sn*dx+cs*dz),r*.5f*up,r*.5f*rad*(sn*dz-cs*dx),u,q);
        }
        glow(0,.71f,.15f,1.22f,1.08f,0xffb457,window(.15f,.84f,u));
    }

    // ---- energy, blades and blast waves
    /** One lit sphere with a swirling surface. dark=1 gives a black core with glowing veins. */
    private static void orb(float h,float v,float d,float rad,int c,int e,float alpha,float dark){
        if(alpha<.01f||rad<.01f)return;
        glow(h,v,d,2.5f*rad,2.5f*rad,c,.42f*alpha);
        farba(22,6,paint(c,alpha),e);
        obrazek(xx(h,d),y+r*v,zz(h,d),rad*r/.6f,rad*r/.6f,0,u,dark);
    }
    private static void spiral(float h,float v,float d,float rad,int c,int e,float alpha){
        if(alpha<.01f)return;
        farba(22,10,paint(c,alpha),e);
        obrazek(xx(h,d),y+r*v,zz(h,d),rad*r,rad*r,0,u,rnd(4));
    }
    private static float progress(float start,float length){float t=(u-start)/length;return t<=0||t>=1?-1:t;}
    private static void shell(float start,float length,float h,float v,float d,float rad,int c,int e,float power){
        float t=progress(start,length);
        if(t<0)return;
        float w=rad*(1-(1-t)*(1-t)*(1-t)),k=(1-t)*(1-t)*power;
        farba(22,7|Math.round(63*clamp((w-v)/(2*w),0,1))<<4,paint(c,k),e);
        obrazek(xx(h,d),y+r*v,zz(h,d),w*r,w*r,0,u,rnd(Math.round(start*90)));
    }
    /** Blast ring on the floor. */
    private static void floorRing(float start,float length,float rad,int c,int e,float power){
        float t=progress(start,length);
        if(t<0)return;
        float w=rad*(1-(1-t)*(1-t)*(1-t))*r;
        farba(22,8,paint(c,(1-t)*(1-t)*power),e);
        kartka(x,y+.04f*r,z,w,0,0,0,0,w,u,rnd(31));
    }
    /** The same ring standing across the direction of the blow. */
    private static void boom(float start,float length,float v,float d,float rad,int c,int e,float power){
        float t=progress(start,length);
        if(t<0)return;
        float w=rad*(1-(1-t)*(1-t)*(1-t))*r,dd=d-.55f*t;
        farba(22,8,paint(c,(1-t)*(1-t)*power),e);
        kartka(xx(0,dd),y+r*v,zz(0,dd),sn*w,0,-cs*w,0,w,0,u,rnd(Math.round(start*70)));
    }
    private static void rock(int i,float h,float v,float d,float size,float angle,int c,int hot,float alpha){
        farba(22,9|(i*7+seed&63)<<4,paint(c,alpha),hot);
        obrazek(xx(h,d),y+r*v,zz(h,d),size*r,size*r,angle,u,0);
    }
    /** Broken ground. Pieces fly on arcs, land and stay for a moment. */
    private static void debris(float start,int count,float power,float lift,float push,int hot){
        if(u<=start)return;
        for(int i=0;i<Math.round(count*(.35f+.65f*detail));i++){
            float t=(u-start)*(1.5f+.5f*rnd(i+71)),vy=lift*(.35f+.65f*rnd(i+12)),g=4.6f;
            float land=vy/g,tt=Math.min(t,land),size=(.038f+.092f*rnd(i+3)*rnd(i+4));
            float alpha=1-ease((t-.62f)*4);
            if(alpha<=0)continue;
            float ph=i*2.39996f+rnd(i+90),rad=.18f+power*(.3f+.7f*rnd(i+50))*tt;
            float v=Math.max(size*.55f,.05f+vy*tt-g*tt*tt);
            int stone=i%3==0?0x6f675c:i%3==1?0x544d46:0x3c3835;
            rock(i,cos(ph)*rad,v,sin(ph)*rad-push*tt,size,ph+tt*(i%2==0?9:-11)*(1+rnd(i)),stone,hot,alpha);
        }
    }
    /** Stones torn from the floor that circle a point and get pulled in. */
    private static void lifted(float start,float end,float v,float span,int count,int hot){
        float t=(u-start)/(end-start);
        if(t<=0||t>=1)return;
        for(int i=0;i<Math.round(count*(.35f+.65f*detail));i++){
            float q=clamp(t*1.25f-.25f*rnd(i+8),0,1);
            if(q<=0)continue;
            float pull=1-ease((q-.5f)*2),ph=i*2.39996f+q*(3+3*rnd(i+2)),rad=span*(.6f+.4f*rnd(i+17))*pull;
            rock(i,cos(ph)*rad,.05f+(v-.05f+(.9f*rnd(i+33)-.45f)*pull)*ease(q*1.7f),sin(ph)*rad,(.04f+.08f*rnd(i+5))*(.25f+.75f*pull),ph*2,0x5b5363,hot,ease(q*9)*(1-ease((q-.9f)*10)));
        }
    }
    private static void blade(float at,float shift,float width,float alpha,float phase){
        if(alpha<.01f||!miejsce(steps))return;
        for(int i=0;i<=steps;i++){
            float f=i/(float)steps,ph=(f-.5f)*2.5f,arc=sin(ph)*1.95f,bow=(cos(ph)-.35f)*.92f;
            // The arc leans, so it never lies flat across the screen. Width points along the flight.
            float h=arc*.80f-.55f*bow,v=.82f+arc*.60f+.72f*bow,d=at-shift-.55f*bow;
            X[i]=xx(h,d);Y[i]=y+r*v;Z[i]=zz(h,d);U[i]=f;S[i]=width*r;W[i]=f;
            float up=.62f,side=-.50f,fwd=-.60f;
            BX[i]=sn*side+cs*fwd;BY[i]=up;BZ[i]=-cs*side+sn*fwd;
        }
        farba(20,3,paint(a,alpha),0x12030a);wstega(steps+1,phase);
    }

    private static void fusion(){
        float meet=ease(u/.29f),hold=1-ease((u-.27f)*16);
        for(int side=-1;side<=1;side+=2){
            float ph=side*PI/2+meet*2.6f,far=1.55f*(1-meet);
            orb(far*sin(ph),1.1f+far*.34f*side*cos(ph*.5f),far*cos(ph)*.7f,.17f+.11f*meet,side==1?0xff1f3d:0x1f5bff,side==1?0xffb09a:0xa9d4ff,hold,0);
        }
        float burst=window(.25f,.43f,u);
        glow(0,1.08f,.1f,2.3f,.15f,WHITE,.55f*burst);
        glow(0,1.08f,.1f,1.35f,1.35f,a,.8f*burst);
        float grow=ease((u-.27f)*4.4f),fall=1-ease((u-.60f)*9),live=u>.27f?1:0;
        ground(2.5f*grow,a,.75f*grow*fall);
        lifted(.27f,.66f,1.08f,1.75f,26,a);
        wind(16,5.4f,1.9f,2,a,b,true);wakes(11,7.2f,1.75f,1.9f,true,a,b);
        orb(0,1.08f,0,(.16f+.80f*grow)*fall*(1+.025f*sin(u*90)),a,b,live,1);
        if(grow>.3f&&fall>.25f)for(int i=0;i<4;i++){
            int id=seed+i*41+(int)(u*26)*17;float ph=rnd(id)*TWO_PI,up=rnd(id+1)*1.7f-.85f;
            bolt(.78f*cos(ph),1.08f+up*.8f,.78f*sin(ph),.75f*cos(ph+.7f),up*.7f-.2f,.75f*sin(ph+.7f),.045f,a,b,.75f*fall,id);
        }
        shell(.66f,.30f,0,1.05f,0,3.1f,a,b,1.25f);
        floorRing(.66f,.32f,3.5f,a,b,1.3f);
        smoke(.62f,1.1f,.1f,1.5f,.9f,-.2f,0x1a1420,a,15);
        sparks(.66f,1.05f,0,2.4f,2.1f,3.6f,a,b,60);
    }
    private static void beam(){
        float gather=ease(u*5.2f),on=window(.19f,.90f,u),run=ease((u-.19f)*8);
        float h0=-1.62f,v0=1.2f,d0=1.15f,h1=h0+4.5f*run,v1=v0-.34f*run,d1=d0-3.2f*run;
        float shake=1+.05f*sin(u*120);
        orb(h0,v0,d0,(.13f+.24f*gather)*shake*(1-ease((u-.62f)*5)),a,b,1,0);
        if(u<.24f)for(int i=0;i<18;i++){
            float q=(u*5+rnd(i))%1,ph=i*2.39996f,rad=.95f*(1-q);
            ember(h0+rad*cos(ph),v0+rad*sin(ph),d0,.02f,.16f*(1-q)+.03f,ph+PI/2,i%2==0?a:b,q*(1-ease((u-.16f)*12)));
        }
        if(on>.01f&&miejsce(steps*2)){
            float wide=.52f*on*shake;
            for(int layer=0;layer<2;layer++){
                for(int i=0;i<=steps;i++){
                    float f=i/(float)steps,wave=.045f*sin(f*17-u*70+layer*2);
                    point(i,h0+(h1-h0)*f,v0+(v1-v0)*f+wave,d0+(d1-d0)*f,wide*(layer==0?1.55f:1)*(.55f+.45f*ease(f*7)),f);
                }
                farba(20,2,paint(a,layer==0?.38f*on:on),b);doKamery(steps+1);wstega(steps+1,.3f+.5f*layer);
            }
            // Light and a scorched groove under the stream.
            for(int i=0;i<=9;i++){
                float f=i/9f;
                point(i,h0+(h1-h0)*f,.035f,d0+(d1-d0)*f,.19f*sin(PI*clamp(f,.06f,.94f)),f);
                BX[i]=.58f*sn+.82f*cs;BY[i]=0;BZ[i]=-.58f*cs+.82f*sn;
            }
            if(miejsce(9)){farba(20,4,paint(a,.9f*on),b);wstega(10,.7f);}
            glow(.1f,1.02f,-.05f,1.25f,1.15f,a,.72f*on);
            ground(2.1f,a,.8f*on);
        }
        shell(.26f,.26f,0,1.05f,0,1.9f,a,b,1.1f);
        shell(.40f,.28f,.1f,1,0,2.3f,a,b,.8f);
        floorRing(.27f,.34f,2.7f,a,b,1.1f);
        debris(.25f,26,1.9f,2.5f,.9f,a);
        sparks(.25f,1.04f,0,2.1f,2.2f,3.6f,b,a,70);
        smoke(.34f,1.05f,.1f,1.45f,.8f,.3f,0x39404a,b,14);
    }
    private static void vortex(){
        float fly=ease(u*4.2f),grow=ease((u-.18f)*3.1f),life=1-ease((u-.55f)*9);
        float h=-1.15f*(1-fly),v=.72f+.36f*fly,d=.95f*(1-fly)+.34f,rad=(.15f+.06f*fly+.34f*grow)*life;
        orb(h,v,d,rad,a,b,1,0);
        spiral(h,v,d+.03f,rad*2.5f,a,b,life);
        spiral(h,v,d-.1f,rad*3.9f,a,b,.45f*grow*life);
        ground(1.9f,a,.8f*life*fly);
        wind(14,7.5f,1.5f,2,a,b,true);wakes(10,8.4f,1.5f,1.8f,true,a,b);
        debris(.24f,12,1.5f,1.7f,0,a);
        glow(0,1.05f,.2f,2.2f,2.0f,b,.75f*window(.53f,.72f,u));
        shell(.56f,.30f,0,1.05f,0,2.8f,a,b,1.3f);
        shell(.61f,.30f,0,1.05f,0,1.9f,b,WHITE,.8f);
        floorRing(.57f,.32f,3.1f,a,b,1.2f);
        debris(.56f,22,2.4f,2.7f,.6f,a);
        sparks(.56f,1.05f,0,2.5f,2.4f,3.9f,a,b,80);
        smoke(.55f,1.15f,.1f,1.3f,.9f,.2f,0x2b3644,b,13);
    }
    private static void crescent(){
        float go=ease((u-.13f)*2.6f),k=ease((u-.10f)*14)*(1-ease((u-.46f)*4.6f));
        if(u<.16f)for(int i=0;i<16;i++){
            float q=(u*7+rnd(i))%1;
            ember(1.5f*(rnd(i+5)-.5f)*(1-q),1.1f+1.5f*(rnd(i+9)-.5f)*(1-q),1.7f,.022f,.17f,i,a,1-q);
        }
        blade(1.35f,3.7f*go,.50f,k,.6f);
        float cut=window(.25f,.60f,u);
        glow(0,1.1f,.1f,2.0f,.07f,a,.9f*cut);
        // The cut continues in the floor.
        if(u>.2f&&miejsce(9)){
            float len=1.9f*ease((u-.2f)*6);
            for(int i=0;i<=9;i++){
                float f=i/9f-.5f;
                point(i,f*len*1.5f,.035f,-.1f+(rnd(i+3)-.5f)*.13f-f*len*.5f,.15f*sin(PI*i/9f)+.004f,i/9f);
                BX[i]=.32f*sn+.95f*cs;BY[i]=0;BZ[i]=-.32f*cs+.95f*sn;
            }
            farba(20,4,paint(a,1),b);wstega(10,.4f);
        }
        boom(.25f,.30f,1.05f,-.1f,2.2f,a,b,.8f);
        debris(.24f,20,1.6f,2.1f,1.1f,a);
        sparks(.25f,1.0f,0,2.1f,2.0f,3.7f,a,b,54);
        smoke(.29f,1.05f,.12f,1.1f,1.0f,-.35f,0x140a10,a,15);
    }
    private static void uppercut(){
        float charge=ease(u*5)*(1-ease((u-.20f)*16));
        if(charge>.01f){
            orb(.1f,.28f,.55f,.10f+.13f*ease(u*5),a,b,charge,0);
            for(int i=0;i<3;i++)bolt(.1f,.28f,.55f,.7f*cos(i*2.1f+u*9),-.24f,.7f*sin(i*2.1f+u*9),.034f,a,b,.8f*charge,seed+i*31+(int)(u*30)*7);
        }
        groundCracks(11,2.2f,a,b,window(.18f,1.05f,u));
        float up=window(.20f,.66f,u),lift=ease((u-.20f)*4.4f);
        if(up>.01f&&miejsce(steps)){
            for(int i=0;i<=steps;i++){
                float f=i/(float)steps;
                point(i,.10f*sin(f*7-u*40)*f,.05f+f*4.3f*lift,.10f*cos(f*7-u*40)*f,(.30f+.34f*f)*up,f);
            }
            farba(20,2,paint(a,.92f*up),b);doKamery(steps+1);wstega(steps+1,.2f);
            glow(0,.5f,0,1.7f,1.0f,a,.7f*up);
        }
        wakes(9,6.2f,1.15f,3.1f,false,b,a);
        lightning(.21f,.55f,4.9f,a,b,1);
        lightning(.37f,-.75f,4.4f,a,b,.8f);
        floorRing(.20f,.40f,3.6f,a,b,1.4f);
        shell(.20f,.28f,0,.6f,0,2.2f,a,b,1);
        debris(.20f,38,1.5f,4.3f,0,a);
        sparks(.21f,.1f,0,1.6f,4.6f,4.4f,b,a,60);
        smoke(.20f,1.05f,.08f,1.9f,.55f,.2f,0x3d372f,b,20);
    }
    private static void punch(){
        float q=ease(u/.37f);
        if(q<1)for(int j=0;j<30;j++){
            float s=(u*3.4f+rnd(j))%1,ph=j*2.39996f,rr=(1-s)*(1.1f+rnd(j+3));
            ember(rr*cos(ph),1.05f+rr*sin(ph),.35f,.018f,.26f*(1-s)+.02f,ph+PI/2,j%3==0?b:a,s*q);
        }
        orb(.05f,1.12f,1.05f,.04f+.17f*q,a,b,q*(1-ease((u-.37f)*20)),0);glow(.05f,1.12f,1,1.5f*q,1.5f*q,a,.55f*q*(1-ease((u-.37f)*20)));
        groundCracks(13,2.7f,a,b,window(.36f,1.25f,u));
        float hit=window(.365f,.50f,u);
        glow(0,1.05f,.1f,3.1f,.10f,WHITE,.8f*hit);
        glow(0,1.05f,.1f,1.3f,1.5f,a,hit);
        boom(.37f,.26f,1.05f,.2f,1.5f,WHITE,b,1.25f);
        boom(.40f,.30f,1.05f,-.45f,2.3f,a,b,1.25f);
        boom(.44f,.34f,1.08f,-1.15f,3.2f,a,b,1);
        shell(.37f,.32f,0,1.05f,0,3.4f,a,b,.8f);
        floorRing(.37f,.36f,3.9f,a,b,1.2f);
        // A furrow torn in the direction of the blow.
        if(u>.37f&&miejsce(18)){
            float len=3.1f*ease((u-.37f)*6);
            for(int side=-1;side<=1;side+=2){
                for(int i=0;i<=9;i++){
                    float f=i/9f;
                    point(i,side*(.16f+.62f*f)+(rnd(i+side*9+20)-.5f)*.24f,.035f,.4f-len*f,.27f*(1-.9f*f),f);
                    BX[i]=sn;BY[i]=0;BZ[i]=-cs;
                }
                farba(20,4,paint(a,1),b);wstega(10,.5f+.2f*side);
            }
        }
        debris(.37f,40,1.7f,2.9f,2.6f,a);
        sparks(.37f,1.05f,0,2.7f,2.3f,3.9f,a,b,90);
        smoke(.37f,1.08f,.1f,1.9f,.9f,-.3f,0x38312b,a,24);
    }
    static void draw(int style,double wx,double wy,double wz,float factor,float yaw,float age,int hash,int first,int second){
        x=(float)(wx-kx);y=(float)(wy-ky);z=(float)(wz-kz);
        float dist=x*x+y*y+z*z;
        if(dist>6400||age<0||age>=1||!miejsce(8))return;
        r=factor;cs=cos(yaw);sn=sin(yaw);u=age;seed=hash;
        a=first;b=second;
        float density=(style<11?Moduly.EFEKTY_ILE:Moduly.FIN_MC_ILE).f()/100;
        detail=density*(dist>625?.26f:dist>196?.56f:1);
        steps=dist>625?16:dist>196?24:40;
        fade=ease(u*21)*(1-ease((u-.68f)/.32f));
        float blast=window(.12f,.62f,u),spin=TWO_PI*u;
        switch(style){
            case 27 -> fusion();
            case 28 -> beam();
            case 29 -> vortex();
            case 30 -> crescent();
            case 31 -> uppercut();
            case 32 -> punch();
            case 0 -> { // The floor opens as the captured silhouette sinks into the smoke.
                groundCracks(12,2.08f,b,a,window(.02f,.77f,u));
                smoke(.04f,1,.08f,1.31f,.85f,.37f,0x0d0a11,0x842b1a,23);
                plume(.1f,.86f,1.27f,.78f,.51f,0,0xd6310b,a,19);
                wind(41,2.6f,1.43f,1.1f,b,a,true);
                sparks(.33f,.08f,0,1.31f,4.84f,4.91f,a,FIRE,74);
                debris(.05f,16,.9f,1.5f,0,FIRE);
                glow(0,.09f,.38f,1.31f,.14f,a,blast);
            }
            case 1 -> {
                smoke(.04f,.93f,.34f,1.15f,1.24f,-.45f,0x211321,0x822b29,14);
                plume(.12f,.71f,1.1f,.31f,-.7f,-.6f,a,b,11);
                scatter(24,18,2.03f,-.53f,a,b);
                cinders(51,-1.4f,1.2f,b,FIRE);
                streak(-.87f,1.67f,.98f,.54f,.11f,.21f,a,b);
            }
            case 2 -> {
                smoke(.06f,.8f,.42f,1.09f,.99f,1.12f,0x433743,0xe89c41,10);
                streak(-1.83f,.05f,1.79f,2.18f,.05f,.24f,a,b);
                sparks(.135f,.93f,0,1.77f,2.2f,3.35f,a,b,86);
                glow(0,1,.17f,1.93f,.091f,b,window(.09f,.34f,u));
                shock(.25f,0xba9060,1.45f,.13f);
            }
            case 3 -> {
                groundCracks(8,1.7f,b,a,blast);
                smoke(.01f,1,.11f,1.09f,1.93f,.24f,0x152119,0x788c2b,19);
                wind(47,4.38f,.94f,2.41f,b,a,false);
                scatter(43,39,2.51f,.57f,0x7d9923,a);
                lightning(.22f,.77f,2.46f,b,a,.62f);
                cinders(64,.6f,1.68f,a,b);
            }
            case 4 -> {
                smoke(.185f,1,.08f,1.32f,1.18f,.41f,0x222339,0x5774ba,17);
                discharge();
                lightning(.135f,-.64f,5.6f,a,b,.85f);
                sparks(.174f,1.13f,0,1.98f,2.25f,3.8f,a,WHITE,81);
                sparks(.32f,.11f,0,1.64f,2.11f,4.2f,a,b,56);
                shock(.213f,0x92b7ed,2.21f,.36f);
            }
            case 5 -> {
                float t=1-ease((u-.54f)*5);
                smoke(.02f,.82f,.42f,.72f,.96f,.32f,0x0f0b1c,0x3c2c75,16);
                wind(53,4.8f,1.99f,2,b,a,true);
                wakes(13,5.1f,2.1f,1.51f,true,b,a);
                spiral(0,1,.02f,1.75f*t,b,a,.8f*blast);
                glow(0,.98f,0,1.91f,.08f,a,window(.45f,.73f,u));
                orb(0,1,0,.52f*t*ease(u*6),b,a,ease(u*9),1);
                lifted(.05f,.62f,1,1.5f,16,b);
                shell(.63f,.28f,0,1,0,2.3f,b,a,1);
                sparks(.61f,1,0,1.35f,1.14f,1.6f,b,a,47);
            }
            case 6 -> {
                ground(2.15f,a,.76f*window(0,.86f,u));
                smoke(.09f,.87f,.11f,1.25f,.59f,.41f,0x506782,0xceedff,17);
                groundCracks(9,1.62f,a,b,window(.26f,.79f,u));
                shock(.34f,0xc3eeff,1.73f,.23f);
                sparks(.35f,.83f,0,1.31f,3.8f,5.44f,a,b,92);
                cinders(41,.23f,-.63f,a,b);
            }
            case 7 -> {
                smoke(.06f,1,.59f,1.48f,1.06f,-.37f,0x120f1c,0x5c312c,22);
                for(int i=0;i<3;i++){
                    streak(1.11f-i*.39f,2.36f,-.41f-i*.44f,.13f,.043f+i*.052f,.21f,b,a);
                    sparks(.13f+.07f*i,.82f,.4f-.39f*i,1.16f,2.4f,3.7f,b,a,27);
                }
                wind(33,-2.36f,1.2f,2.1f,0x432133,b,false);
            }
            case 8 -> {
                smoke(.03f,1,.36f,.73f,1.37f,.87f,0x6d8891,0xffd790,13);
                for(int i=0;i<7;i++){
                    float ph=i*2.4f+u;
                    sprite(2,.6f*cos(ph),1.25f,.58f*sin(ph),.29f,1.73f,.18f*sin(ph),a,b,.21f*blast,rnd(i));
                }
                cinders(164,1.45f,1.58f,a,b);
                glow(0,1,0,1.41f,1.36f,b,blast*.32f);
            }
            case 9 -> {
                smoke(.05f,.96f,.25f,1.19f,1.12f,.91f,0x4f1228,0xf95172,16);
                scatter(42,72,2.39f,1.16f,a,b);
                wind(22,-4,1.1f,2,a,b,false);
                wakes(7,-3.4f,1.32f,2.35f,false,a,b);
                cinders(51,1.3f,1.29f,b,a);
            }
            case 10 -> {
                smoke(.09f,1,.09f,.69f,1.55f,.49f,0x354c67,0x71bacd,12);
                plume(.06f,.82f,1.39f,.39f,.92f,.22f,0x18477b,0x47d7ff,8);
                wind(35,1.52f,.62f,2.72f,0x7cd8ff,b,false);
                cinders(88,.38f,2.07f,a,b);
                glow(0,1+1.24f*u,-.24f,.94f,1.21f,a,.42f);
            }
            case 12 -> {
                smoke(.08f,.96f,.47f,1.06f,1.43f,-.58f,0x393746,0x9c6c6d,13);
                for(int i=0;i<3;i++){
                    float t=.15f+.11f*i,h=(i-1)*.86f,v=i==1?2.36f:1.75f;
                    int c=i==0?0xff5843:i==1?0xffcd61:0x55caff;
                    streak(0,0,h,v,t-.13f,.19f,c,WHITE);
                    glow(h,v,.13f,1.19f,1.19f,c,window(t,t+.27f,u));
                    sparks(t,v,h,1.35f,2.47f,4.41f,c,WHITE,68);
                }
            }
            case 13 -> {
                smoke(.02f,.98f,.25f,.98f,1.92f,0,COAL,0x9e4724,14);
                plume(.03f,.83f,1.73f,.46f,1.77f,0,FIRE,0xffe668,18);
                phoenix();
                scatter(3,19,3.32f,.58f,0xcf2809,GOLD);
                cinders(84,.6f,1.64f,a,GOLD);
            }
            case 14 -> {
                smoke(.02f,1,.32f,1.12f,1.97f,.38f,COAL,0xae4a22,21);
                plume(.01f,.91f,2.59f,.73f,8.35f,.12f,FIRE,GOLD,29);
                wind(44,7.63f,1.15f,2.76f,GOLD,FIRE,false);
                wakes(11,7.65f,1.26f,2.64f,false,FIRE,GOLD);
                cinders(94,-.74f,1.91f,GOLD,FIRE);
            }
            case 15 -> {
                wind(59,-4.06f,1.47f,2.16f,a,b,true);
                smoke(.12f,.95f,.56f,1.16f,1.53f,-.14f,0x382a4c,0xff9563,13);
                glow(0,1,.25f,2.38f,.23f,a,window(.09f,.57f,u));
                glow(0,1,.25f,1.42f,1.43f,b,.61f*window(.11f,.48f,u));
                lightning(.16f,.34f,3.56f,b,a,.73f);
                sparks(.23f,1,0,2.44f,2.31f,3.12f,b,a,162);
                shell(.23f,.30f,0,1,0,2.9f,a,b,1.1f);floorRing(.24f,.34f,3.2f,a,b,1);
            }
            case 16 -> burn();
            case 17 -> {
                smoke(.04f,1,.1f,1.18f,.87f,-.56f,0x184653,0x37a697,13);
                aurora(1);
                aurora(0);
                cinders(80,-1.35f,1.86f,a,b);
            }
            case 18 -> {
                groundCracks(14,2.29f,a,b,blast);
                shock(.13f,0xe1e7fc,2.59f,.23f);
                shock(.19f,0x948979,1.98f,.73f);
                floorRing(.13f,.38f,3.7f,a,b,1.2f);debris(.13f,42,2.1f,3.1f,0,a);
                sparks(.15f,.08f,0,2.46f,2.53f,3.4f,a,b,93);
                glow(0,.16f,0,2.1f,.16f,b,.7f*window(.12f,.34f,u));
            }
            case 19 -> {
                smoke(.04f,.98f,.38f,1.14f,1.39f,.17f,0x1b253b,0x265ebe,19);
                for(int i=0;i<6;i++){
                    float ph=i*2.4f+u*(4+rnd(i)*3),radius=(.23f+1.31f*u);
                    float v=.24f+u*(1.42f+1.3f*rnd(i))+.23f*sin(ph*2);
                    float h=cos(ph)*radius,d=sin(ph)*radius;
                    for(int j=1;j<=6;j++){
                        float trail=ph-j*.135f;
                        sprite(2,cos(trail)*radius,v-.07f*j,sin(trail)*radius,.14f,.22f,cos(trail),b,a,.61f-.09f*j,rnd(i+j));
                    }
                    sprite(1,h,v,d,.16f,.31f,cos(ph)*.62f,b,a,.91f,rnd(i));
                    glow(h,v,d,.54f,.6f,a,.58f);
                }
                wind(36,5.3f,.94f,2.61f,b,a,false);
            }
            case 20 -> {
                smoke(.14f,1,.5f,1.38f,2.14f,.38f,COAL,0x764a32,22);
                detonate(.15f,1.14f,FIRE,0xffd151);
                floorRing(.15f,.34f,3.6f,FIRE,GOLD,1.2f);shell(.15f,.24f,0,.8f,0,2.9f,FIRE,GOLD,.9f);
                debris(.15f,34,2.2f,3.4f,0,FIRE);
            }
            case 21 -> {
                smoke(.04f,.95f,.44f,1.24f,.92f,-.26f,0x361126,0xee2a61,19);
                for(int i=0;i<2;i++){
                    float t=.1f+.23f*i;
                    glow(0,1.25f,.32f,1.19f,1.03f,a,window(t,t+.26f,u));
                    sparks(t,1.25f,0,1.41f,2.26f,3.82f,b,a,68);
                    shock(t,a,1.71f,.24f);
                }
                streak(-1.43f,.74f,.79f,1.62f,.09f,.16f,a,b);
                streak(1.43f,.92f,-.78f,1.34f,.32f,.21f,b,a);
                cinders(105,-1.12f,1.32f,a,b);
            }
            case 22 -> {
                groundCracks(13,1.81f,a,b,blast);
                smoke(.05f,.91f,.23f,.84f,1.63f,-.34f,0x351e5b,0xaa58e6,18);
                lightning(.31f,-1.05f,3.48f,a,b,.85f);
                sparks(.34f,.72f,0,1.88f,3.76f,4.86f,a,b,92);
                floorRing(.35f,.34f,2.9f,a,b,1);debris(.34f,16,1.6f,2.5f,0,a);
            }
            case 23 -> {
                smoke(.06f,.99f,.27f,.91f,1.51f,-.59f,0x89817a,0xfffcd3,16);
                for(int i=-2;i<=2;i++)
                    sprite(2,.19f*i,1.58f,-.24f,.39f,2.16f,.084f*i,a,b,.28f*window(0,.93f,u),.3f+i*.13f);
                scatter(3,38,2.84f,-1.1f,0xc17b35,WHITE);
                cinders(76,-.81f,2.31f,a,b);
            }
            case 24 -> {
                ground(1.61f,b,blast*.61f);
                smoke(0,.99f,.44f,.91f,1.66f,.31f,0x080711,0x422337,27);
                lightning(.12f,.04f,4.67f,0xfb8241,a,.88f);
                wind(39,-3.44f,1.15f,2.05f,0x451730,b,true);
                wakes(10,-4.4f,1.67f,2.13f,true,0xe75024,a);
                sparks(.28f,.23f,0,1.41f,3.84f,4.68f,b,a,77);
            }
            case 25 -> {
                smoke(0,1,.18f,1.18f,1.1f,-.14f,0x482039,0xde7ca7,16);
                lotus();
                scatter(42,49,2.62f,.34f,a,b);
                sparks(.24f,.13f,0,1.01f,4.29f,4.15f,b,a,61);
            }
            case 26 -> {
                meteor(-1);meteor(1);
                smoke(.29f,.95f,.16f,1.16f,1.57f,.44f,0x282331,0xc5659f,16);
                detonate(.38f,.83f,0x8e32c6,a);
                floorRing(.38f,.34f,3.1f,a,b,1.1f);debris(.38f,26,1.9f,2.8f,0,a);
                lightning(.39f,-1.34f,2.77f,b,a,.79f);
            }
        }
    }
}
