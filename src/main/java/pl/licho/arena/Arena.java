package pl.licho.arena;

import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import pl.licho.Jezyk;

/** A dedicated, locally owned practice world. Never place blocks or kits in a regular save. */
public final class Arena {
    private static final Path ROOT=FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
    private static final String TITLE="Licho • Arena", TAG="licho_arena_1";
    private static volatile String folder;
    private static volatile int mode;
    private static boolean launched;
    private static volatile MinecraftServer active;
    private static int wave, delay, points, tick;
    private static int rounds, hits, swings, combo, best, start, limit, pause;
    private static boolean dead;
    private static final List<Mob> team=new ArrayList<>();
    private static final int Y=64;
    static String t(String pl,String en){return Jezyk.angielski()?en:pl;}
    public static boolean running(){return active!=null;}
    public static void register(){
        ServerLifecycleEvents.SERVER_STARTED.register(s->{
            if(!s.isSingleplayer()||!TITLE.equals(s.getWorldData().getLevelName()))return;
            try{
                String id=Files.readString(ROOT.resolve("launcher/arena-id.txt")).strip();
                if(id.matches("Licho-Arena-[a-f0-9]{16}")&&!Files.isSymbolicLink(ROOT.resolve("saves").resolve(id))
                    &&s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().equals(ROOT.resolve("saves").resolve(id))){
                    if(!id.equals(folder))mode=1;
                    folder=id;
                }
            }catch(java.io.IOException ignored){}
        });
        ServerTickEvents.END_SERVER_TICK.register(Arena::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{
            if(active==server){active=null;team.clear();}
            folder=null;
        });
    }
    public static boolean auto(Minecraft mc){
        if(launched||mc.getOverlay()!=null||mc.level!=null)return false;
        launched=true;
        int choice=Integer.getInteger("licho.arena",0);
        if(choice<1||choice>4)return false;
        queued=choice;return true;
    }
    private static int queued;
    public static void flush(Minecraft mc){
        if(queued!=0){
            int choice=queued;queued=0;
            if(mc.screen instanceof pl.licho.start.Start)enter(mc,choice);
        }
    }
    public static void enter(Minecraft mc,int choice){
        if(choice<1||choice>4)return;
        if(mc.level!=null){
            var s=mc.getSingleplayerServer();
            if(s==null||s!=active||s.isPublished())return;
            s.execute(()->{
                if(s!=active)return;
                mode=choice;
                var p=s.getPlayerList().getPlayers();
                if(p.size()==1)restart(s.overworld(),p.getFirst());
            });
            mc.setScreen(null);return;
        }
        if(mc.getSingleplayerServer()!=null)return;
        mode=choice;
        try{
            Path saves=ROOT.resolve("saves"),key=ROOT.resolve("launcher/arena-id.txt");
            Files.createDirectories(key.getParent());
            String id=Files.isRegularFile(key)?Files.readString(key).strip():"";
            if(id.matches("Licho-Arena-[a-f0-9]{16}") && !Files.isSymbolicLink(saves.resolve(id)) &&
                Files.isRegularFile(saves.resolve(id).resolve("level.dat"))){
                folder=id;
                mc.createWorldOpenFlows().openWorld(id,()->{folder=null;mc.setScreen(new pl.licho.start.Start());});
                return;
            }
            id="Licho-Arena-"+UUID.randomUUID().toString().replace("-","").substring(0,16);
            if(Files.exists(saves.resolve(id)))throw new java.io.IOException("Arena folder exists");
            Files.writeString(key,id);
            folder=id;
            var config=WorldDataConfiguration.DEFAULT;
            var rules=new GameRules(config.enabledFeatures());
            for(var keyRule:List.of(GameRules.SPAWN_MOBS,GameRules.MOB_DROPS,GameRules.MOB_GRIEFING,
                    GameRules.SHOW_ADVANCEMENT_MESSAGES,GameRules.ADVANCE_TIME,GameRules.ADVANCE_WEATHER))rules.set(keyRule,false,null);
            rules.set(GameRules.IMMEDIATE_RESPAWN,true,null);
            rules.set(GameRules.KEEP_INVENTORY,true,null);
            var settings=new LevelSettings(TITLE,GameType.ADVENTURE,false,Difficulty.NORMAL,false,rules,config);
            mc.createWorldOpenFlows().createFreshLevel(id,settings,new WorldOptions(92137L,false,false),
                provider->provider.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen);
        }catch(Exception e){
            folder=null;
            org.slf4j.LoggerFactory.getLogger("Licho").error("Arena",e);
            mc.setScreen(new net.minecraft.client.gui.screens.AlertScreen(()->mc.setScreen(new pl.licho.start.Start()),
                Component.literal(TITLE),Component.literal(t("Nie można otworzyć areny. Sprawdź dziennik.","Could not open arena. Check the log."))));
        }
    }
    private static void block(ServerLevel w,int x,int y,int z,Block b){
        var pos=new BlockPos(x,Y+y,z);
        if(!w.getBlockState(pos).is(b))w.setBlock(pos,b.defaultBlockState(),2);
    }
    /** Podłoga A i B, rant, krąg, środek, obwódka, ściana, pas na ścianie, światło. */
    private static final Block[][] MAPS={
        {Blocks.SMOOTH_SANDSTONE,Blocks.CUT_SANDSTONE,Blocks.POLISHED_BLACKSTONE_BRICKS,Blocks.YELLOW_TERRACOTTA,Blocks.BLACK_CONCRETE,Blocks.GOLD_BLOCK,Blocks.DEEPSLATE_BRICKS,Blocks.YELLOW_CONCRETE,Blocks.SHROOMLIGHT},
        {Blocks.BLACKSTONE,Blocks.POLISHED_BLACKSTONE,Blocks.NETHER_BRICKS,Blocks.RED_NETHER_BRICKS,Blocks.CRYING_OBSIDIAN,Blocks.GILDED_BLACKSTONE,Blocks.NETHER_BRICKS,Blocks.RED_NETHER_BRICKS,Blocks.SHROOMLIGHT},
        {Blocks.SNOW_BLOCK,Blocks.PACKED_ICE,Blocks.STONE_BRICKS,Blocks.LIGHT_BLUE_TERRACOTTA,Blocks.BLUE_ICE,Blocks.QUARTZ_BLOCK,Blocks.STONE_BRICKS,Blocks.LIGHT_BLUE_CONCRETE,Blocks.SEA_LANTERN}};
    private static void build(ServerLevel w){
        Block[] k0=MAPS[Training.map];
        for(int x=-16;x<=16;x++)for(int z=-16;z<=16;z++){
            int r=Math.max(Math.abs(x),Math.abs(z)),d=x*x+z*z;
            Block tile=(x+z&1)==0?k0[0]:k0[1];
            if(r>=13)tile=k0[2];
            if(r==13 || d>=60&&d<74)tile=k0[3];
            if(d<=32)tile=k0[4];
            if(d<15&&d>5)tile=k0[5];
            if(r==15 && (x+z)%4==0)tile=k0[8];
            block(w,x,0,z,tile);
            if(r!=16)continue;
            int k=Math.abs(x)==16?z:x;
            boolean post=k%8==0;
            int h=post?10:Math.abs(k)<6?8:6;
            for(int y=1;y<=h;y++){
                Block b=post?Blocks.POLISHED_BASALT:k0[6];
                if(y==2)b=k0[7];
                if(y==h)b=Blocks.POLISHED_BLACKSTONE;
                if(post && (y==5||y==9))b=k0[8];
                block(w,x,y,z,b);
            }
            if(k%2==0)block(w,x,h+1,z,Blocks.DEEPSLATE_TILES);
        }
        String[] crest={"X.......X","XXXXXXXXX","XXXXXXXXX","XX.....XX","XX..XX.XX","XX.....XX","XXXXXXXXX"};
        for(int a:new int[]{-1,1})for(int y=0;y<crest.length;y++)for(int x=0;x<9;x++){
            boolean gold=crest[y].charAt(x)=='X';
            block(w,x-4,10-y,15*a,gold?Blocks.GOLD_BLOCK:Blocks.BLACK_CONCRETE);
            block(w,15*a,10-y,x-4,gold?Blocks.GOLD_BLOCK:Blocks.BLACK_CONCRETE);
        }
        for(int x:new int[]{-10,10})for(int z:new int[]{-8,8})for(int y=1;y<=4;y++)
            block(w,x,y,z,y==4?Blocks.SHROOMLIGHT:y==2?Blocks.GOLD_BLOCK:Blocks.POLISHED_BLACKSTONE_BRICKS);
        w.setDayTime(Training.map==1?18000:Training.map==2?23200:3500);
    }
    private static void clear(ServerLevel w){
        for(var e:w.getEntities((Entity)null,new AABB(-20,Y-4,-20,21,Y+20,21),e->e.getTags().contains(TAG)
            || e instanceof net.minecraft.world.entity.projectile.Projectile || e instanceof net.minecraft.world.entity.item.ItemEntity))e.discard();
        team.clear();
    }
    private static void restart(ServerLevel w,ServerPlayer p){
        clear(w);build(w);points=0;wave=0;delay=55;tick=0;rounds=hits=swings=combo=best=start=limit=pause=0;dead=false;
        p.setGameMode(GameType.ADVENTURE);
        p.teleportTo(w,.5,Y+1,9.5,Set.of(),180,0,true);
        p.setHealth(p.getMaxHealth());p.removeAllEffects();p.getFoodData().setFoodLevel(20);
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        p.getInventory().setSelectedSlot(0);
        for(Item item:switch(Training.kit){
            case 1 -> List.of(Items.IRON_SWORD,Items.GOLDEN_APPLE);
            case 2 -> List.of(Items.IRON_AXE,Items.IRON_SWORD,Items.GOLDEN_APPLE);
            case 3 -> List.of(Items.BOW,Items.IRON_SWORD,Items.ARROW);
            case 4 -> List.of(Items.MACE,Items.WIND_CHARGE,Items.IRON_SWORD,Items.GOLDEN_APPLE);
            default -> List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.GOLDEN_APPLE,Items.ARROW,Items.SHIELD);
        })p.addItem(new ItemStack(item,item==Items.ARROW||item==Items.WIND_CHARGE?64:item==Items.GOLDEN_APPLE?4:1));
        if(Training.kit==2)p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        System.out.println("[Licho] Arena mode="+mode);
    }
    private static void stat(Mob m,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a,double v){
        var x=m.getAttribute(a);if(x!=null)x.setBaseValue(v);
    }
    private static void gear(Mob m,int level,boolean ranged){
        m.setItemSlot(EquipmentSlot.HEAD,new ItemStack(level==2?Items.DIAMOND_HELMET:Items.GOLDEN_HELMET));
        if(level>0)m.setItemSlot(EquipmentSlot.CHEST,new ItemStack(level==2?Items.DIAMOND_CHESTPLATE:Items.CHAINMAIL_CHESTPLATE));
        m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ranged?Items.BOW:level==2?Items.IRON_SWORD:level==1?Items.STONE_SWORD:Items.WOODEN_SWORD));
        if(level==2&&!ranged)m.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        for(var slot:EquipmentSlot.values())m.setDropChance(slot,0);
    }
    private static void spawn(ServerLevel w,ServerPlayer p){
        wave++;
        int level=Training.level;
        int count=mode==1?3:mode==3?Math.min(5+Training.foes-1,wave+Training.foes):Training.foes;
        for(int i=0;i<count;i++){
            boolean ranged=mode==3&&wave>=2&&i==count-1;
            add(w,p,i,count,level,ranged);
        }
        if(mode!=4||wave==1)start=tick;
        if(mode==4&&wave==1)limit=tick+1200;
        if(p.getInventory().countItem(Items.ARROW)<8&&(Training.kit==0||Training.kit==3))p.addItem(new ItemStack(Items.ARROW,32));
        p.setHealth(Math.min(20,p.getHealth()+4));
    }
    private static void add(ServerLevel w,ServerPlayer p,int i,int count,int level,boolean ranged){
        Mob m=ranged?EntityType.SKELETON.create(w,EntitySpawnReason.EVENT):EntityType.HUSK.create(w,EntitySpawnReason.EVENT);
        if(m==null)return;
        double x=(i-(count-1)/2.0)*(count>4?3.4:5);
        m.snapTo(.5+x,Y+1,mode==1?-2.5:mode==2?-.5:-4.5,0,0);
        if(!ranged)stat(m,net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,(mode==2?.31:.265)+(level-1)*.025);
        if(!ranged)stat(m,net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,level==0?1.5:level==1?3:4);
        if(mode==1)stat(m,net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,1);
        m.setPersistenceRequired();m.addTag(TAG);
        gear(m,mode==1?0:level,ranged);
        m.setNoAi(mode==1);
        m.setCustomName(Component.literal(mode==1?t("Cel ","Target ")+(i+1):ranged?t("Łucznik","Archer"):t("Strażnik","Guard")));
        m.setCustomNameVisible(true);
        if(mode!=1)m.setTarget(p);
        if(w.addFreshEntity(m))team.add(m);
    }
    /** Przeciwnik krąży, doskakuje i odchodzi po trafieniu, a na trudnym podnosi tarczę. */
    private static void move(ServerPlayer p,Mob m,int i){
        if(mode==1){
            if(Training.level==0)return;
            double a=(tick+i*37)*(Training.level==1?.055:.11),x=(i-1)*5+.5+Math.sin(a)*(Training.level==1?1.3:1.9)*(Training.level==2&&Math.sin(a*.37)>0?-1:1);
            double y=Y+1+(Training.level==2?Math.max(0,Math.sin(a*1.7))*.9:0);
            m.setPos(x,y,-2.5);return;
        }
        if(!(m instanceof net.minecraft.world.entity.monster.zombie.Husk)||!m.onGround())return;
        double dx=p.getX()-m.getX(),dz=p.getZ()-m.getZ(),d=Math.sqrt(dx*dx+dz*dz);
        if(d<.4||d>7)return;
        int beat=tick+i*23,side=(beat/(Training.level==2?17:29)+m.getId())%2==0?1:-1;
        double k=Training.level==0?.012:Training.level==1?.045:.07,f=0;
        if(Training.level>0&&m.hurtTime>0)f=-.05;
        else if(Training.level==2&&d>2.6&&d<4.4&&beat%34==0){m.getJumpControl().jump();f=.16;}
        m.setDeltaMovement(m.getDeltaMovement().add((dx*f-dz*k*side)/d,0,(dz*f+dx*k*side)/d));
        if(Training.level==2){
            boolean up=beat%110<34&&d<5&&m.hurtTime==0;
            if(up&&!m.isUsingItem())m.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
            else if(!up&&m.isUsingItem())m.stopUsingItem();
        }
    }
    private static void result(ServerPlayer p,double v){
        boolean rec=Training.save(mode,v,best,swings==0?0:Math.min(100,hits*100/swings));
        String line=Training.show(mode,v)+"  •  "+t("najdłuższe combo ","best combo ")+best;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(4,38,12));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(line)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(rec?t("Nowy rekord!","New record!"):t("Koniec rundy","Round over")).withStyle(net.minecraft.ChatFormatting.GOLD)));
    }
    private static void tick(MinecraftServer s){
        String id=folder;
        if(id==null||!s.isSingleplayer()||s.isPublished()||s.getPlayerList().getPlayerCount()!=1)return;
        ServerLevel w=s.overworld();ServerPlayer p=s.getPlayerList().getPlayers().getFirst();
        if(!p.isAlive()){dead=s==active;return;}
        if(p.level()!=w)return;
        if(s!=active){
            if(!s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().equals(ROOT.resolve("saves").resolve(id))
                ||!TITLE.equals(s.getWorldData().getLevelName()))return;
            restart(w,p);active=s;
        }
        if(dead){if(mode==3)result(p,rounds);else if(mode==4&&limit>0)result(p,points);restart(w,p);return;}
        if(p.getY()<Y-2||p.distanceToSqr(.5,Y+1,.5)>27*27){restart(w,p);return;}
        tick++;
        if(pause>0){if(--pause==0)restart(w,p);return;}
        if(p.swinging&&p.swingTime==0)swings++;
        if(p.hurtTime>0&&p.hurtTime==p.hurtDuration)combo=0;
        for(int i=team.size()-1;i>=0;i--){
            var mob=team.get(i);
            if(mob.hurtTime>0&&mob.hurtTime==mob.hurtDuration&&mob.getLastHurtByMob()==p){
                combo++;best=Math.max(best,combo);
                var src=mob.getLastDamageSource();if(src!=null&&src.getDirectEntity()==p){hits++;swings=Math.max(swings,hits);}
            }
            if(!mob.isAlive()){if(mob.isDeadOrDying())points++;team.remove(i);}
            else move(p,mob,i);
        }
        if(mode==4&&limit>0){
            if(tick>=limit){result(p,points);clear(w);pause=100;return;}
            if(team.size()<Training.foes&&tick%12==0)add(w,p,(int)(tick/12%Training.foes),Training.foes,Training.level,false);
        }else if(team.isEmpty()){
            if(delay==0){
                delay=40;rounds++;
                if(mode!=3&&wave>0)result(p,(tick-start)/20.0);
            }
            if(--delay==0)spawn(w,p);
        }
        if(tick%5==0){
            String line=delay>0&&limit==0?t("Start za ","Start in ")+(delay+19)/20
                :mode==4?t("Czas ","Time ")+Math.max(0,(limit-tick+19)/20)+" s":t("Runda ","Round ")+wave+"  •  "+t("Zostało ","Left ")+team.size();
            line+="  •  "+t("Pokonani ","Defeated ")+points+"  •  Combo "+combo+(swings>0?"  •  "+t("Celność ","Accuracy ")+Math.min(100,hits*100/swings)+"%":"")+"  •  F8";
            p.displayClientMessage(Component.literal(line).withStyle(net.minecraft.ChatFormatting.GOLD),true);
        }
    }
}
