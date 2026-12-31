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
        if(choice<1||choice>3)return false;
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
        if(choice<1||choice>3)return;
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
    private static void build(ServerLevel w){
        for(int x=-16;x<=16;x++)for(int z=-16;z<=16;z++){
            int r=Math.max(Math.abs(x),Math.abs(z)),d=x*x+z*z;
            Block tile=(x+z&1)==0?Blocks.SMOOTH_SANDSTONE:Blocks.CUT_SANDSTONE;
            if(r>=13)tile=Blocks.POLISHED_BLACKSTONE_BRICKS;
            if(r==13 || d>=60&&d<74)tile=Blocks.YELLOW_TERRACOTTA;
            if(d<=32)tile=Blocks.BLACK_CONCRETE;
            if(d<15&&d>5)tile=Blocks.GOLD_BLOCK;
            if(r==15 && (x+z)%4==0)tile=Blocks.SHROOMLIGHT;
            block(w,x,0,z,tile);
            if(r!=16)continue;
            int k=Math.abs(x)==16?z:x;
            boolean post=k%8==0;
            int h=post?10:Math.abs(k)<6?8:6;
            for(int y=1;y<=h;y++){
                Block b=post?Blocks.POLISHED_BASALT:Blocks.DEEPSLATE_BRICKS;
                if(y==2)b=Blocks.YELLOW_CONCRETE;
                if(y==h)b=Blocks.POLISHED_BLACKSTONE;
                if(post && (y==5||y==9))b=Blocks.SHROOMLIGHT;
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
        w.setDayTime(3500);
    }
    private static void clear(ServerLevel w){
        for(var e:w.getEntities((Entity)null,new AABB(-20,Y-4,-20,21,Y+20,21),e->e.getTags().contains(TAG)
            || e instanceof net.minecraft.world.entity.projectile.Projectile || e instanceof net.minecraft.world.entity.item.ItemEntity))e.discard();
        team.clear();
    }
    private static void restart(ServerLevel w,ServerPlayer p){
        clear(w);points=0;wave=0;delay=55;tick=0;
        p.setGameMode(GameType.ADVENTURE);
        p.teleportTo(w,.5,Y+1,9.5,Set.of(),180,0,true);
        p.setHealth(p.getMaxHealth());p.removeAllEffects();p.getFoodData().setFoodLevel(20);
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        p.getInventory().setSelectedSlot(0);
        for(Item item:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.GOLDEN_APPLE,Items.ARROW,Items.SHIELD))
            p.addItem(new ItemStack(item,item==Items.ARROW?64:item==Items.GOLDEN_APPLE?4:1));
        System.out.println("[Licho] Arena mode="+mode);
    }
    private static void spawn(ServerLevel w,ServerPlayer p){
        wave++;
        int count=mode==1?3:mode==2?1:Math.min(5,wave+1);
        for(int i=0;i<count;i++){
            boolean ranged=mode==3&&wave>=2&&i==count-1;
            Mob m=ranged?EntityType.SKELETON.create(w,EntitySpawnReason.EVENT):EntityType.HUSK.create(w,EntitySpawnReason.EVENT);
            if(m==null)continue;
            double x=(i-(count-1)/2.0)*5;
            m.snapTo(.5+x,Y+1,mode==1?-2.5:mode==2?-.5:-4.5,0,0);
            var speed=m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if(speed!=null && !ranged)speed.setBaseValue(mode==2?.31:.265);
            if(mode==1){
                var resist=m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                if(resist!=null)resist.setBaseValue(1);
            }
            m.setPersistenceRequired();m.addTag(TAG);
            m.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.GOLDEN_HELMET));
            m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ranged?Items.BOW:Items.WOODEN_SWORD));
            m.setNoAi(mode==1);
            m.setCustomName(Component.literal(mode==1?t("Cel ","Target ")+(i+1):ranged?t("Łucznik","Archer"):t("Strażnik","Guard")));
            m.setCustomNameVisible(true);
            if(mode!=1)m.setTarget(p);
            if(w.addFreshEntity(m))team.add(m);
        }
        if(p.getInventory().countItem(Items.ARROW)<8)p.addItem(new ItemStack(Items.ARROW,32));
        p.setHealth(Math.min(20,p.getHealth()+4));
    }
    private static void tick(MinecraftServer s){
        String id=folder;
        if(id==null||!s.isSingleplayer()||s.isPublished()||s.getPlayerList().getPlayerCount()!=1)return;
        ServerLevel w=s.overworld();ServerPlayer p=s.getPlayerList().getPlayers().getFirst();
        if(p.level()!=w||!p.isAlive())return;
        if(s!=active){
            if(!s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().equals(ROOT.resolve("saves").resolve(id))
                ||!TITLE.equals(s.getWorldData().getLevelName()))return;
            build(w);restart(w,p);active=s;
        }
        if(p.getY()<Y-2||p.distanceToSqr(.5,Y+1,.5)>27*27){restart(w,p);return;}
        tick++;
        for(int i=team.size()-1;i>=0;i--){
            var mob=team.get(i);
            if(!mob.isAlive()){if(mob.isDeadOrDying())points++;team.remove(i);}
        }
        if(team.isEmpty()){
            if(delay==0)delay=40;
            if(--delay==0)spawn(w,p);
        }
        if(tick%10==0){
            String line=(delay>0?t("Start za ","Start in ")+(delay+19)/20:t("Runda ","Round ")+wave+"  •  "+
                t("Pozostało ","Remaining ")+team.size())+"  •  "+t("Pokonani ","Defeated ")+points+"  •  F8";
            p.displayClientMessage(Component.literal(line).withStyle(net.minecraft.ChatFormatting.GOLD),true);
        }
    }
}
