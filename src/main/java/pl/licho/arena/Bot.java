package pl.licho.arena;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static pl.licho.arena.Arena.t;

/**
 * Przeciwnik na arenie: postać gracza sterowana po stronie świata. Biega, skacze i bije według zasad gracza.
 * Cios trafia tylko wtedy, gdy bot sięga i naprawdę patrzy na gracza, więc da się go obejść.
 */
final class Bot extends Mannequin {
    static final int CEL=0, NOWICJUSZ=1, STRAZNIK=2, MISTRZ=3, LUCZNIK=4;
    private static final String[] SKORY={"cel","nowicjusz","straznik","mistrz","lucznik"};
    // poziomy: łatwy, normalny, trudny
    private static final int[] REAKCJA={7,4,2}, ZWLOKA={15,6,2}, NACIAG={38,28,22}, JABLKA={0,1,2};
    private static final float[] OBROT={9,17,30}, ODCHYLKA={11,6,2.5f}, CIOS={2,3.5f,5}, KRYTYK={0,.22f,.45f}, PREDKOSC={.082f,.097f,.1f}, ODSTEP={1.9f,2.35f,2.7f}, ZBROJA={3,7,11}, STRZALA={2,3,4.5f};

    final int kto, poziom;
    /** Arena wpuszcza do zwarcia tylko kilku naraz; reszta krąży obok. */
    boolean tura=true;
    private final int zestaw;
    private final ServerPlayer gracz;
    private final Vec3[] slad=new Vec3[8];
    private final ItemStack miecz, topor;
    private int wiek, cios=12, strona=1, doZmiany, stop, oslona, przerwaOslony=12, zlamana, jablka, wyskok=70, strzal=10, doBledu;
    private boolean kryt, skoczyl, je, zBliska, lot;
    private float bladX, bladY, celX, celY;

    Bot(ServerLevel w, ServerPlayer gracz, int kto, int poziom, int zestaw){
        super(w);
        this.gracz=gracz;this.kto=kto;this.poziom=poziom;this.zestaw=zestaw;
        var skora=new CompoundTag();skora.putString("texture","licho:entity/bot_"+SKORY[kto]);skora.putString("model","wide");
        var dane=new CompoundTag();dane.put("profile",skora);dane.putBoolean("hide_description",true);dane.putBoolean("immovable",kto==CEL);
        readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),dane));
        ustaw(Attributes.ARMOR,kto==CEL?0:ZBROJA[poziom]);
        if(kto==CEL)ustaw(Attributes.KNOCKBACK_RESISTANCE,1);
        miecz=new ItemStack(poziom==2?Items.DIAMOND_SWORD:poziom==1?Items.IRON_SWORD:Items.STONE_SWORD);
        topor=new ItemStack(poziom==2?Items.DIAMOND_AXE:poziom==1?Items.IRON_AXE:Items.STONE_AXE);
        jablka=JABLKA[poziom];strona=random.nextBoolean()?1:-1;
        if(kto!=CEL){
            wez(strzela()?new ItemStack(Items.BOW):zestaw==2?topor:miecz);
            if(kto!=LUCZNIK&&(zestaw==0&&poziom==2||zestaw==2&&poziom>0))setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        }
        setCustomName(Component.literal(nazwa()));setCustomNameVisible(true);
    }
    private String nazwa(){return switch(kto){case CEL->t("Cel","Target");case NOWICJUSZ->t("Nowicjusz","Novice");case STRAZNIK->t("Strażnik","Guard");case MISTRZ->t("Mistrz","Champion");default->t("Łucznik","Archer");};}
    private void ustaw(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a,double v){var x=getAttribute(a);if(x!=null)x.setBaseValue(v);}
    private void wez(ItemStack s){if(getMainHandItem()!=s)setItemSlot(EquipmentSlot.MAINHAND,s);}
    private boolean strzela(){return kto==LUCZNIK||zestaw==3;}
    private boolean los(double szansa){return random.nextDouble()<szansa;}
    private boolean tarcza(){return getOffhandItem().is(Items.SHIELD);}
    private void glos(SoundEvent s,float g,float w){level().playSound(null,getX(),getY(),getZ(),s,SoundSource.PLAYERS,g,w);}

    // Bot żyje tylko przez jedną rundę. Nie trafia do zapisu świata, nie rani innych botów i nie spada na śmierć.
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean hurtServer(ServerLevel w,DamageSource z,float ile){
        if(z.getEntity() instanceof Bot||z.is(DamageTypeTags.IS_FALL))return false;
        boolean trafiony=super.hurtServer(w,z,ile);
        if(trafiony&&z.getEntity()==gracz)Arena.hit(z.getDirectEntity()==gracz);
        if(trafiony&&poziom>0&&los(poziom==2?.6:.3)){strona=-strona;doZmiany=14+random.nextInt(14);}
        return trafiony;
    }
    @Override protected SoundEvent getHurtSound(DamageSource z){return SoundEvents.PLAYER_HURT;}
    @Override protected SoundEvent getDeathSound(){return SoundEvents.PLAYER_DEATH;}
    /** Topór gracza wyłącza tarczę bota tak samo jak tarczę innego gracza. */
    @Override protected void blockUsingItem(ServerLevel w,LivingEntity napastnik){
        super.blockUsingItem(w,napastnik);
        ItemStack s=getItemBlockingWith();var b=s==null?null:s.get(DataComponents.BLOCKS_ATTACKS);
        float ile=napastnik.getSecondsToDisableBlocking();
        if(b!=null&&ile>0){b.disable(w,this,ile,s);zlamana=Math.round(ile*20);oslona=0;}
    }

    @Override protected void serverAiStep(){
        super.serverAiStep();
        xxa=zza=0;setJumping(false);
        if(!(level() instanceof ServerLevel w)||!gracz.isAlive()||gracz.level()!=w){stopUsingItem();setSprinting(false);return;}
        slad[wiek++&7]=gracz.position();
        if(cios>0)cios--;if(stop>0)stop--;if(zlamana>0)zlamana--;if(przerwaOslony>0)przerwaOslony--;if(wyskok>0)wyskok--;if(strzal>0)strzal--;
        Vec3 widziany=slad[Math.max(0,wiek-1-REAKCJA[poziom])&7];
        boolean widzi=hasLineOfSight(gracz);
        double dx=widziany.x-getX(),dz=widziany.z-getZ(),d=Math.max(.01,Math.sqrt(dx*dx+dz*dz));
        boolean luk=lukiem(d);
        if(luk)celujLukiem(widziany,d);else patrz(dx,widziany.y+gracz.getEyeHeight()*.75-getEyeY(),dz,d,1);
        if(--doZmiany<=0){strona=poziom==0&&los(.45)?0:los(.5)?1:-1;doZmiany=poziom==2?11+random.nextInt(20):poziom==1?20+random.nextInt(28):36+random.nextInt(40);}

        if(lot){leci(w,dx,dz,d);return;}
        if(jedzenie(d)){idz(-dx/d-dz/d*.5*strona,-dz/d+dx/d*.5*strona,.45f,false);return;}
        if(luk){
            strzelaj(w,widzi,d);
            double f=d>13?.9:d<8?-.9:0;
            idz(dx/d*f-dz/d*strona*.8,dz/d*f+dx/d*strona*.8,isUsingItem()?.45f:1,false);
            return;
        }
        if(wyskakuje(w,dx,dz,d,widzi))return;
        wrecz(w,widzi,dx,dz,d);
    }

    // ------------------------------------------------------------------ patrzenie
    private void patrz(double dx,double dy,double dz,double d,float drzenie){
        if(--doBledu<=0){doBledu=6+random.nextInt(9);celX=(float)random.nextGaussian()*ODCHYLKA[poziom];celY=(float)random.nextGaussian()*ODCHYLKA[poziom]*.5f;}
        bladX+=(celX-bladX)*.25f;bladY+=(celY-bladY)*.25f;
        obroc((float)(Mth.atan2(dz,dx)*Mth.RAD_TO_DEG)-90+bladX*drzenie,(float)-(Mth.atan2(dy,d)*Mth.RAD_TO_DEG)+bladY*drzenie);
    }
    private void obroc(float y,float x){
        float o=OBROT[poziom];
        setYRot(getYRot()+Mth.clamp(Mth.wrapDegrees(y-getYRot())*.6f,-o,o));
        setXRot(Mth.clamp(getXRot()+Mth.clamp((x-getXRot())*.6f,-o,o),-80,80));
        setYHeadRot(getYRot());
    }

    // ------------------------------------------------------------------ chodzenie
    private void idz(double x,double z,float tempo,boolean bieg){
        for(var b:level().getEntitiesOfClass(Bot.class,getBoundingBox().inflate(1.4),b->b!=this)){
            double ox=getX()-b.getX(),oz=getZ()-b.getZ(),o=Math.max(.2,Math.sqrt(ox*ox+oz*oz));
            x+=ox/o*.7/o;z+=oz/o*.7/o;
        }
        double ile=Math.sqrt(x*x+z*z);
        if(ile<.05){setSprinting(false);return;}
        x/=ile;z/=ile;
        // omijanie ścian i filarów: pierwszy wolny kierunek najbliższy temu, w którym bot chce iść
        for(int kat:new int[]{0,40,-40,80,-80,125,-125,180}){
            double a=Math.toRadians(kat*(strona<0?-1:1)),nx=x*Math.cos(a)-z*Math.sin(a),nz=x*Math.sin(a)+z*Math.cos(a);
            if(kat==180||level().noBlockCollision(this,getBoundingBox().move(nx*.9,.1,nz*.9))){x=nx;z=nz;if(Math.abs(kat)>=80&&doZmiany>8)doZmiany=8;break;}
        }
        float y=getYRot()*Mth.DEG_TO_RAD;
        double przod=-x*Mth.sin(y)+z*Mth.cos(y),bok=x*Mth.cos(y)+z*Mth.sin(y);
        bieg&=przod>.6&&stop==0&&poziom>0;
        setSprinting(bieg);
        setSpeed(PREDKOSC[poziom]*(bieg?1.3f:1));
        double sila=Math.min(1,ile)*tempo;
        zza=(float)(przod*sila);xxa=(float)(bok*sila);
    }

    // ------------------------------------------------------------------ walka wręcz
    private void wrecz(ServerLevel w,boolean widzi,double dx,double dz,double d){
        boolean gBlok=gracz.isBlocking();
        if(zestaw==0&&poziom==2)wez(gBlok||cios>0&&getMainHandItem()==topor?topor:miecz);else wez(zestaw==2?topor:miecz);
        oslaniaj(w,d);
        double blisko=ODSTEP[poziom],x=dx/d,z=dz/d,f,s=strona;
        if(!tura){f=d>6.5?1:d<4.5?-.8:0;s*=.8;}
        else if(d>3.6){f=1;s*=poziom==0?.1:.3;}
        else{
            f=Mth.clamp((d-blisko)*1.6,-.75,1);
            // gotowy cios: doskok; po ciosie: krok w tył, żeby następny znów odepchnął
            if(cios<=3&&d>blisko-.5)f=1;
            if(stop>0)f=-.35;
            if(hurtTime>5&&poziom==2)f=-.6;
            s*=poziom==0?.45:.85;
        }
        boolean osl=isUsingItem();
        idz(x*f-z*s,z*f+x*s,osl?.3f:1,f>0&&!osl);
        // krytyk planowany raz na cios: wyskok i uderzenie w opadaniu
        double oko=Math.sqrt(gracz.getBoundingBox().distanceToSqr(getEyePosition()));
        if(kryt&&!skoczyl&&cios<=5&&onGround()&&oko<3.2&&widzi&&!osl){setJumping(true);skoczyl=true;}
        else if(poziom>0&&d>7&&tura&&isSprinting()&&onGround()&&los(.12))setJumping(true);
        if(kryt&&skoczyl&&!onGround())setSprinting(false);
        if(cios>0||osl||!widzi||isDeadOrDying())return;
        if(kryt&&skoczyl&&!onGround()&&getDeltaMovement().y>-.08)return;
        if(oko<=3)uderz(w,patrzyNaGracza());
        else if(oko<3.35&&poziom<2&&los(.05))uderz(w,false);
    }
    private boolean patrzyNaGracza(){
        Vec3 o=getEyePosition();
        return gracz.getBoundingBox().inflate(.1).clip(o,o.add(getLookAngle().scale(3.1))).isPresent()||gracz.getBoundingBox().contains(o);
    }
    private void uderz(ServerLevel w,boolean trafil){
        boolean siekiera=getMainHandItem()==topor;
        swing(InteractionHand.MAIN_HAND);
        cios=(siekiera?22:13)+random.nextInt(ZWLOKA[poziom]+1);
        if(!trafil){cios=Math.max(6,cios-5);glos(SoundEvents.PLAYER_ATTACK_NODAMAGE,.7f,1);nastepny();return;}
        boolean krytyk=fallDistance>0&&!onGround()&&!isSprinting(),pchniecie=isSprinting();
        float ile=CIOS[poziom]*(siekiera?1.35f:1)*(krytyk?1.5f:1);
        Vec3 ruch=gracz.getDeltaMovement();
        boolean ok=gracz.hurtServer(w,damageSources().mobAttack(this),ile);
        if(ok){
            if(pchniecie)causeExtraKnockback(gracz,poziom==2?.5f:.35f,ruch);
            if(krytyk)w.getChunkSource().sendToTrackingPlayersAndSelf(this,new ClientboundAnimatePacket(gracz,ClientboundAnimatePacket.CRITICAL_HIT));
        }
        glos(!ok?SoundEvents.PLAYER_ATTACK_NODAMAGE:krytyk?SoundEvents.PLAYER_ATTACK_CRIT:pchniecie?SoundEvents.PLAYER_ATTACK_KNOCKBACK:SoundEvents.PLAYER_ATTACK_STRONG,1,1);
        if(poziom>0){stop=poziom==2?3:4;setSprinting(false);}
        nastepny();
    }
    private void nastepny(){kryt=los(KRYTYK[poziom]);skoczyl=false;}

    /** Tarcza w górę, gdy gracz może zaraz uderzyć albo leci strzała. */
    private void oslaniaj(ServerLevel w,double d){
        if(!tarcza())return;
        boolean grozi=d<4.4&&cios>5&&gracz.getAttackStrengthScale(0)>.4f&&gracz.getLookAngle().dot(getEyePosition().subtract(gracz.getEyePosition()).normalize())>.8;
        if(!grozi&&poziom==2&&d>5)grozi=!w.getEntitiesOfClass(Projectile.class,getBoundingBox().inflate(9),p->p.getOwner()==gracz&&p.getDeltaMovement().dot(position().subtract(p.position()))>.4).isEmpty();
        if(oslona==0&&zlamana==0&&przerwaOslony==0&&grozi){
            przerwaOslony=5;
            if(los(poziom==2?.8:.45)){oslona=12+random.nextInt(14);przerwaOslony=oslona+12+random.nextInt(24);}
        }
        if(oslona>0&&--oslona>0&&zlamana==0){if(!isUsingItem())startUsingItem(InteractionHand.OFF_HAND);}
        else if(isUsingItem()&&getUsedItemHand()==InteractionHand.OFF_HAND)stopUsingItem();
    }

    /** Złote jabłko przy niskim zdrowiu, tylko gdy gracz odpuści na chwilę. */
    private boolean jedzenie(double d){
        if(je){
            if(isUsingItem())return true;
            je=false;cios=Math.max(cios,6);return false;
        }
        if(jablka<1||getHealth()>(poziom==2?8:6)||d<3.4||!onGround()||!los(.12))return false;
        jablka--;je=true;stopUsingItem();oslona=0;
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.GOLDEN_APPLE));
        startUsingItem(InteractionHand.MAIN_HAND);
        return true;
    }

    // ------------------------------------------------------------------ łuk
    private boolean lukiem(double d){
        if(!strzela())return false;
        if(zBliska?d>6.5:d<4){zBliska=!zBliska;stopUsingItem();strzal=8;cios=Math.max(cios,8);}
        return !zBliska;
    }
    private Vec3 predkoscGracza(){int n=Math.min(4,wiek-1);return n<1?Vec3.ZERO:gracz.position().subtract(slad[wiek-1-n&7]).scale(1.0/n);}
    private void celujLukiem(Vec3 g,double d){
        double czas=d/2.5,wyprzedz=poziom==2?.95:poziom==1?.55:0;
        Vec3 v=predkoscGracza();
        double x=g.x+v.x*(czas+REAKCJA[poziom])*wyprzedz-getX(),z=g.z+v.z*(czas+REAKCJA[poziom])*wyprzedz-getZ();
        patrz(x,g.y+1.05+.027*czas*czas-getEyeY()+.1,z,Math.max(.01,Math.sqrt(x*x+z*z)),.3f);
    }
    private void strzelaj(ServerLevel w,boolean widzi,double d){
        if(!getMainHandItem().is(Items.BOW)){stopUsingItem();wez(new ItemStack(Items.BOW));}
        if(!widzi){if(getTicksUsingItem()>60)stopUsingItem();return;}
        if(!isUsingItem()){if(strzal==0)startUsingItem(InteractionHand.MAIN_HAND);return;}
        if(getTicksUsingItem()<NACIAG[poziom])return;
        ItemStack luk=getMainHandItem();
        var s=ProjectileUtil.getMobArrow(this,new ItemStack(Items.ARROW),1,luk);
        s.setBaseDamage(STRZALA[poziom]/2.5);
        Vec3 k=getLookAngle();
        Projectile.spawnProjectileUsingShoot(s,w,new ItemStack(Items.ARROW),k.x,k.y,k.z,2.5f,poziom==2?.5f:poziom==1?1.5f:3);
        glos(SoundEvents.ARROW_SHOOT,1,1/(random.nextFloat()*.4f+1.2f)+.5f);
        stopUsingItem();strzal=10+random.nextInt(poziom==2?10:22);
    }

    // ------------------------------------------------------------------ buława
    private boolean wyskakuje(ServerLevel w,double dx,double dz,double d,boolean widzi){
        if(zestaw!=4||poziom==0||kto==LUCZNIK||!tura||wyskok>0||!widzi||!onGround()||d<2.5||d>8)return false;
        wyskok=(poziom==2?110:190)+random.nextInt(90);lot=true;stopUsingItem();
        wez(new ItemStack(Items.MACE));
        setDeltaMovement(dx/d*Math.min(.42,d*.055),1,dz/d*Math.min(.42,d*.055));needsSync=true;setOnGround(false);
        w.sendParticles(ParticleTypes.GUST_EMITTER_SMALL,getX(),getY()+.2,getZ(),1,0,0,0,0);
        level().playSound(null,getX(),getY(),getZ(),SoundEvents.WIND_CHARGE_BURST.value(),SoundSource.PLAYERS,1,1);
        return true;
    }
    private void leci(ServerLevel w,double dx,double dz,double d){
        Vec3 v=getDeltaMovement();
        setSprinting(false);
        if(v.y<.2&&d>.4)setDeltaMovement(Mth.clamp(v.x+dx/d*.025,-.4,.4),v.y,Mth.clamp(v.z+dz/d*.025,-.4,.4));
        boolean blisko=gracz.getBoundingBox().distanceToSqr(getEyePosition())<=9;
        if(v.y<-.3&&fallDistance>1.5&&blisko&&patrzyNaGracza()){
            swing(InteractionHand.MAIN_HAND);
            float ile=(float)Math.min(13,6+fallDistance*1.5)*(poziom==2?1:.7f);
            if(gracz.hurtServer(w,damageSources().mobAttack(this),ile)){
                w.levelEvent(2013,gracz.getOnPos(),750);
                glos(gracz.onGround()?SoundEvents.MACE_SMASH_GROUND:SoundEvents.MACE_SMASH_AIR,1,1);
            }
            setDeltaMovement(v.x*.3,.35,v.z*.3);needsSync=true;resetFallDistance();cios=24;lot=false;wez(miecz);nastepny();
        }else if(onGround()&&v.y<=0){lot=false;cios=Math.max(cios,12);wez(miecz);}
    }
}
