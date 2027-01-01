package pl.licho.ust;

import pl.licho.hud.ChatHud;
import pl.licho.hud.Hud;
import java.util.Arrays;
import java.util.Locale;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import pl.licho.efekt.Finisher;
import pl.licho.efekt.WOknie;
import pl.licho.start.Start;

public final class Regresja implements FabricClientGameTest {
    private ClientGameTestContext c;
    private void zdj(String n) { c.takeScreenshot(TestScreenshotOptions.of(n).disableCounterPrefix().withTickDelta(1)); }

    private static void klatki(Minecraft mc, int n, String etykieta) {
        var cel = mc.getMainRenderTarget();
        long[] czasy = new long[n];
        org.lwjgl.opengl.GL11.glFinish();
        long poczatek = System.nanoTime(), ost = poczatek;
        for (int i = 0; i < n; i++) {
            RenderSystem.executePendingTasks();
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(cel.getColorTexture(), 0, cel.getDepthTexture(), 1);
            mc.gameRenderer.render(DeltaTracker.ONE, true);
            cel.blitToScreen();
            mc.getWindow().updateDisplay(null);
            if (i == n - 1) org.lwjgl.opengl.GL11.glFinish();
            long t = System.nanoTime();
            czasy[i] = t - ost; ost = t;
        }
        Arrays.sort(czasy);
        if (!etykieta.isEmpty()) System.out.printf(Locale.ROOT, "RENDER %s %dx%d frames=%d avg=%.1f FPS p99=%.3f ms%n",
            etykieta, cel.width, cel.height, n, n * 1e9 / (ost - poczatek), czasy[n * 99 / 100] / 1e6);
    }

    private void tarcze() {
        try (var world = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(u -> {
            u.setSeed("licho5"); u.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE); u.setAllowCommands(true);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("time set 6000");
            server.runCommand("weather clear");
            server.runCommand("tp @p 0.5 120 0.5 0 7");
            c.waitTicks(35);
            server.runCommand("fill -10 119 -10 10 119 10 stone_bricks");
            server.runCommand("tp @p 0.5 120 0.5 0 7");
            server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            server.runCommand("item replace entity @p weapon.offhand with shield");
            c.waitTicks(30);
            c.runOnClient(mc -> {
                mc.gui.getChat().clearMessages(true); mc.getToastManager().clear();
                Moduly.TARCZA.wl = true; Moduly.TARCZA_WZOR.v = 1; Moduly.TARCZA.poZmianie.run();
                if (Moduly.TARCZA_ROZM.i()!=40 || Moduly.TARCZA_WYS.i()!=75) throw new AssertionError("Shield defaults");
            });
            for (var arm : net.minecraft.world.entity.HumanoidArm.values()) {
                c.runOnClient(mc -> mc.options.mainHand().set(arm));
                c.waitTicks(15);
                zdj("shield-"+arm.name());
                c.runOnClient(mc -> {
                    mc.options.keyUse.setDown(true);
                    mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.OFF_HAND);
                });
                c.waitTicks(12);
                c.runOnClient(mc -> {
                    if (!mc.player.isUsingItem() || !mc.player.getUseItem().is(net.minecraft.world.item.Items.SHIELD))
                        throw new AssertionError("Not blocking");
                });
                zdj("block-"+arm.name());
                c.runOnClient(mc -> mc.options.keyUse.setDown(false));
                c.waitTicks(10);
            }
            System.out.println("SHIELD OK");
            c.runOnClient(mc -> {
                Moduly.KOLORKI.wl = true;
                Moduly.KOL_WZOR[3].v = 8;
                Moduly.KOL_WZOR[4].v = 9;
                Moduly.KOL[0].v = 12;
                Moduly.FIZYKA.wl = true;
                pl.licho.bron.Kolorki.odswiez();
                for (var item : java.util.List.of(net.minecraft.world.item.Items.GOLDEN_APPLE,
                        net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE, net.minecraft.world.item.Items.SHIELD,
                        net.minecraft.world.item.Items.DIAMOND_SWORD)) {
                    var stack = item.getDefaultInstance();
                    var base = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
                    var gui = pl.licho.bron.Kolorki.wyglad(base,stack,net.minecraft.world.item.ItemDisplayContext.GUI,null);
                    var ground = pl.licho.bron.Kolorki.wyglad(base,stack,net.minecraft.world.item.ItemDisplayContext.GROUND,null);
                    var frame = pl.licho.bron.Kolorki.wyglad(base,stack,net.minecraft.world.item.ItemDisplayContext.FIXED,null);
                    if (base.equals(gui) || !gui.equals(ground) || !base.equals(frame))
                        throw new AssertionError("Wrong dropped item model: "+item+" "+gui+" "+ground);
                    if (Moduly.BRON_SERWER.v) {
                        var custom = net.minecraft.resources.Identifier.withDefaultNamespace("server_model");
                        stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,custom);
                        if (!custom.equals(pl.licho.bron.Kolorki.wyglad(custom,stack,net.minecraft.world.item.ItemDisplayContext.GROUND,null)))
                            throw new AssertionError("Server model replaced");
                    }
                    System.out.println("DROP OK "+item+" "+ground);
                }
            });
            server.runCommand("tp @p 0.5 120 0.5 0 34");
            server.runCommand("item replace entity @p weapon.mainhand with golden_apple");
            server.runCommand("summon item 0.5 120.3 2.8 {PickupDelay:32767s,Item:{id:\"minecraft:golden_apple\",count:1}}");
            server.runCommand("summon item 1.5 120.3 2.8 {PickupDelay:32767s,Item:{id:\"minecraft:diamond_sword\",count:1}}");
            server.runCommand("summon item -0.5 120.3 2.8 {PickupDelay:32767s,Item:{id:\"minecraft:shield\",count:1}}");
            c.waitTicks(32);
            c.runOnClient(mc -> mc.gui.getChat().clearMessages(true));
            zdj("dropped");
        }
    }

    private static void pisz(Minecraft mc,Modul m,Opcja.Liczba l,String tekst,boolean enter){
        var menu=(pl.licho.gui.Menu)mc.screen;
        try{var f=menu.getClass().getDeclaredMethod("edytuj",Modul.class,Opcja.Liczba.class);f.setAccessible(true);f.invoke(menu,m,l);}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
        for(char z:tekst.toCharArray())menu.charTyped(new net.minecraft.client.input.CharacterEvent(z,0));
        if(enter)menu.keyPressed(new net.minecraft.client.input.KeyEvent(257,0,0));
    }
    private static Object pole(Class<?> k,String n,Integer v){
        try{var f=k.getDeclaredField(n);f.setAccessible(true);if(v!=null)f.setInt(null,v);return f.get(null);}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static Object arena(String n,Integer v){return pole(pl.licho.arena.Arena.class,n,v);}
    private static void trening(String n,int v){pole(pl.licho.arena.Training.class,n,v);}
    private void arena(){
        if(Integer.getInteger("licho.arena",0)==0)c.runOnClient(mc->{mc.setScreen(new Start());pl.licho.arena.Arena.enter(mc,1);});
        var ready=new java.util.concurrent.atomic.AtomicBoolean();
        for(int i=0;i<150&&!ready.get();i++){
            c.waitTicks(4);
            c.runOnClient(mc->ready.set(pl.licho.arena.Arena.running() && mc.player!=null && mc.screen==null));
        }
        if(!ready.get())throw new AssertionError("Arena did not open");
        c.waitTicks(110);zdj("cele");
        c.runOnClient(mc->{
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                for(String cmd:new String[]{"scoreboard objectives add trainer dummy Licho","scoreboard objectives setdisplay sidebar trainer","scoreboard players set Arena trainer 10"})
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),cmd);
            });
            mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("",false));
        });
        c.waitTicks(10);
        c.runOnClient(mc->{
            var s=mc.screen;
            if(ChatHud.press(s,10,s.height-6,0))throw new AssertionError("Chat stolen");
            if(!ChatHud.resize(s,s.width/2,31,-1)||Hud.GR_SKALA.i()!=95)throw new AssertionError("TAB zoom");
            if(!ChatHud.press(s,s.width/2,31,0))throw new AssertionError("TAB drag");
            ChatHud.move(s,s.width*.7,50);
            if(Hud.GR_X.i()<17)throw new AssertionError("TAB position");
            boolean board=false;
            for(int y=30;y<s.height-20;y++)
                if(ChatHud.resize(s,s.width-9,y,-1)&&Hud.TAB_SKALA.i()==95){board=true;break;}
            if(!board)throw new AssertionError("Scoreboard zoom");
            System.out.println("[Licho] HUD drag and resize OK");
        });
        c.waitTicks(5);zdj("chat-hud");
        c.runOnClient(mc->{
            mc.setScreen(null);
            var server=mc.getSingleplayerServer();
            server.execute(()->server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"scoreboard objectives remove trainer"));
        });
        c.runOnClient(mc->mc.options.hideGui=true);
        c.waitTicks(20);zdj("widok");
        c.runOnClient(mc->mc.options.hideGui=false);
        c.runOnClient(mc->{
            if(mc.player.getMainHandItem().isEmpty())throw new AssertionError("Kit");
            if(!pl.licho.Licho.klawisz(mc,org.lwjgl.glfw.GLFW.GLFW_KEY_F8))throw new AssertionError("F8");
        });
        c.waitTicks(5);zdj("panel");
        c.runOnClient(mc->pl.licho.arena.Arena.enter(mc,2));
        c.waitTicks(86);zdj("pojedynek");
        c.waitTicks(86);
        c.runOnClient(mc->{
            if(mc.player.getHealth()>=20)throw new AssertionError("Guard did not attack");
            System.out.println("ARENA ATTACK OK hp="+mc.player.getHealth());
            pl.licho.arena.Arena.enter(mc,3);
        });
        c.waitTicks(85);zdj("fale");
        for(int m=1;m<3;m++){
            final int mapa=m;
            c.runOnClient(mc->{
                trening("level",2);trening("kit",mapa==1?2:4);trening("foes",mapa==1?3:2);trening("map",mapa);
                pl.licho.arena.Arena.enter(mc,4);
            });
            c.waitTicks(150);zdj("proba-"+mapa);
            c.runOnClient(mc->{
                var server=mc.getSingleplayerServer();
                server.execute(()->{
                    var w=server.overworld();var p=server.getPlayerList().getPlayers().getFirst();int n=0;
                    for(var e:w.getEntities((net.minecraft.world.entity.Entity)null,p.getBoundingBox().inflate(30),e->e.getTags().contains("licho_arena_1")))
                        if(n++<2)e.hurtServer(w,w.damageSources().playerAttack(p),500);
                    p.heal(20);
                });
            });
            c.waitTicks(40);
            c.runOnClient(mc->arena("limit",(Integer)arena("tick",null)+10));
            c.waitTicks(28);zdj("koniec-"+mapa);
            c.runOnClient(mc->{
                if((Integer)arena("points",null)<2)throw new AssertionError("Challenge points");
                if((Integer)arena("pause",null)<=0)throw new AssertionError("Challenge end");
            });
            c.waitTicks(110);
        }
        for(int n=0;n<3;n++){
            final int strona=n;
            c.runOnClient(mc->{
                var panel=new pl.licho.arena.Panel(null);mc.setScreen(panel);
                try{var m=panel.getClass().getDeclaredMethod("page",int.class);m.setAccessible(true);m.invoke(panel,strona);}
                catch(ReflectiveOperationException e){throw new AssertionError(e);}
            });
            c.waitTicks(6);zdj("panel-"+strona);
        }
        c.runOnClient(mc->{
            mc.setScreen(null);
            try{if(!java.nio.file.Files.readString(mc.gameDirectory.toPath().resolve("launcher/arena-wyniki.json")).contains("\"tryb\":4"))throw new AssertionError("Results file");}
            catch(java.io.IOException e){throw new AssertionError(e);}
            System.out.println("ARENA CHALLENGE OK");
        });
        c.runOnClient(mc->{
            try{java.nio.file.Files.writeString(mc.gameDirectory.toPath().resolve("launcher/profil-live.txt"), ProcessHandle.current().pid()+" 1 sprint");}
            catch(java.io.IOException e){throw new AssertionError(e);}
        });
        c.waitTicks(25);
        c.runOnClient(mc->{
            if(!"sprint".equals(System.getProperty("licho.tempo"))||mc.options.renderDistance().get()!=4)throw new AssertionError("live profile");
            boolean before=Studio.enabled("crowd");
            Studio.toggle("crowd");
            if(before==Studio.enabled("crowd"))throw new AssertionError("Studio switch");
            Studio.toggle("crowd");
            System.out.println("ARENA LIVE OK");
            mc.level.disconnect(net.minecraft.network.chat.Component.literal(""));
            mc.disconnect(new Start(),false);
        });
        c.waitTicks(45);
        c.runOnClient(mc->{
            if(mc.getSingleplayerServer()!=null||pl.licho.arena.Arena.running())throw new AssertionError("Arena exit");
            mc.setScreen(new Start());
            pl.licho.start.TestListy.sprawdz(mc);
            pl.licho.arena.Arena.enter(mc,1);
        });
        c.waitTicks(140);
        c.runOnClient(mc->{
            if(mc.player==null||!pl.licho.arena.Arena.running())throw new AssertionError("Arena rejoin");
            System.out.println("ARENA REJOIN OK");
            mc.level.disconnect(net.minecraft.network.chat.Component.literal(""));
            mc.disconnect(new Start(),false);
        });
        c.waitTicks(30);
    }
    @Override public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        if (Boolean.getBoolean("licho.testShield")) {
            tarcze();
            return;
        }
        if(Boolean.getBoolean("licho.testArena")){
            arena();
            return;
        }
        var in = c.getInput();
        c.runOnClient(mc -> {
            // A launcher preset may already own the graphics snapshot. Check and close it
            // before creating the eight-chunk baseline for the in-game undo test.
            String poczatek = System.getProperty("licho.tempo");
            try {
                // The game test harness supplies its own video settings after CLIENT_STARTED.
                if ("turbo".equals(poczatek) && (!Gotowe.turbo || Gotowe.przedLauncherem == null))
                    throw new AssertionError("Turbo przy starcie");
                System.setProperty("licho.tempo", "moje");
                Gotowe.zLaunchera();
                var przed = Gotowe.zbierz(mc.options);
                for (String profil : new String[]{"pvp", "sprint", "turbo", "moje"}) {
                    System.setProperty("licho.tempo", profil);
                    Gotowe.zLaunchera();
                    int cel = switch(profil) {
                        case "pvp" -> 2;
                        case "sprint" -> 4;
                        case "turbo" -> 3;
                        default -> przed.get("zasieg").getAsInt();
                    };
                    if (mc.options.renderDistance().get() != cel) throw new AssertionError("Start " + profil);
                    if (Moduly.IST_MOBY.v != ("pvp".equals(profil) ? 8 : przed.get("moby").getAsDouble()))
                        throw new AssertionError("Mob range " + profil);
                }
                if (!przed.equals(Gotowe.zbierz(mc.options)) || Gotowe.przedLauncherem != null)
                    throw new AssertionError("Powrót do ustawień launchera");
                System.out.println("LAUNCHER OK");
            } finally {
                if (poczatek == null) System.clearProperty("licho.tempo");
                else System.setProperty("licho.tempo", poczatek);
            }
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            for (Modul m : Moduly.WSZYSTKIE) { m.domyslne(); m.ustaw(m.domyslnieWl); }
            Moduly.TLO_FPS.ustaw(false);
            Konfig.ostatniIp = "example.invalid"; Konfig.ostatniNazwa = "Test";
            Moduly.START_OSTATNI.v = true;
            mc.options.renderDistance().set(8);
            mc.options.guiScale().set(3);
            mc.options.hideGui = false;
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.setScreen(new Start());
        });
        for (int[] wh : new int[][]{{854,480},{1280,720},{1920,1080}}) {
            in.resizeWindow(wh[0], wh[1]);
            c.waitTicks(16);
            c.runOnClient(mc -> pl.licho.start.TestListy.sprawdz(mc));
            c.waitTicks(12); zdj("menu_" + wh[0]);
        }
        c.setScreen(() -> {
            var m = pl.licho.gui.Menu.naStart(null); pl.licho.gui.Menu.pokaz(Moduly.TUNE); return m;
        }); c.waitTicks(22); zdj("tune");
        in.resizeWindow(854,480); c.waitTicks(14); zdj("tune_854");
        in.resizeWindow(1920,1080); c.waitTicks(14);
        c.runOnClient(mc -> {
            String nazwa="LichoTest123456789012345";
            if (nazwa.length()!=24 || !Profile.utworz(nazwa)) throw new AssertionError("Nazwa");
            String kod=Profile.kod(nazwa);
            if(!Profile.zKodu(kod,nazwa)||Profile.obecny.equals(nazwa)||Profile.obecny.length()>24) throw new AssertionError("Import");
            if(Profile.zKodu("licho1:x","wadliwy")||Profile.utworz("NUL")) throw new AssertionError("Walidacja");
            Profile.usun(Profile.obecny); Profile.usun(nazwa);
            double res=0; for(int i=0;i<36;i++) res=Tune.probka(2,2073600,120,5,0);
            if(Math.abs(res-2)>.01 || Tune.poziom(2,16,6144,120,2,"RTX 5070")<=Tune.poziom(2,4,2048,60,2,"Intel")) throw new AssertionError("Model");
            int akcent=Moduly.AKCENT.argb;
            String tapeta=Moduly.START_TAPETA.v;
            Moduly.TUNE_STYL.v=1; Moduly.TUNE_RUCH.v=true; Tune.zastosuj(false);
            if(!Tune.aktywny || !Moduly.ARENA.wl || Moduly.MENU_ANIM.v || Moduly.AKCENT.argb==akcent || mc.options.renderDistance().get()!=4) throw new AssertionError("Dopasowanie");
            Gotowe.cofnij();
            if(Tune.aktywny || Moduly.ARENA.wl || !Moduly.MENU_ANIM.v || Moduly.AKCENT.argb!=akcent || !Moduly.START_TAPETA.v.equals(tapeta)) throw new AssertionError("Cofanie Tune");
            Moduly.TUNE.domyslne();
            var dialog = new Rozmowa();
            int start=mc.options.renderDistance().get();
            dialog.odpowiedz("Jak ustawić 240 FPS?");
            dialog.odpowiedz("Nie zmieniaj ustawień");
            dialog.odpowiedz("Ustaw 9000 fps");
            dialog.odpowiedz("koty i psy");
            if (Tune.aktywny || Gotowe.przed != null) throw new AssertionError("Unrecognised chat");
            dialog.odpowiedz("Gram PvP, daj więcej FPS w tłumie i zostaw moje kolory");
            if(!Tune.aktywny || !Moduly.ARENA.wl || Moduly.ARENA_AUTO.v || Moduly.AKCENT.argb!=akcent) throw new AssertionError("PvP chat");
            dialog.odpowiedz("Set 240 FPS");
            if (Moduly.PILN_CEL.v!=240) throw new AssertionError("Target");
            dialog.odpowiedz("Włącz zorzę, zachowaj moją tapetę");
            if (Moduly.AKCENT.argb==akcent || !Moduly.START_TAPETA.v.equals(tapeta)) throw new AssertionError("Theme");
            dialog.odpowiedz("undo");
            if (Moduly.AKCENT.argb!=akcent || Moduly.PILN_CEL.v!=240) throw new AssertionError("Undo theme");
            dialog.odpowiedz("cofnij");
            dialog.odpowiedz("cofnij");
            if (Tune.aktywny || mc.options.renderDistance().get()!=start || Gotowe.przed!=null) throw new AssertionError("Undo chat");
            if (Rozmowa.cel("smooth gameplay")!=1 || Rozmowa.cel("lepsza grafika")!=2) throw new AssertionError("Intent");
            int fin = Moduly.FIN_STYL.v;
            dialog.odpowiedz("Finisher Kwiat lotosu");
            if(!Moduly.FINISHER.wl || Moduly.FIN_STYL.v!=25) throw new AssertionError("Finisher chat");
            dialog.odpowiedz("cofnij");
            if(Moduly.FIN_STYL.v!=fin) throw new AssertionError("Undo finisher");
            dialog.odpowiedz("Włącz zorzę");
            dialog.odpowiedz("Przywróć oryginalne kolory");
            if(Moduly.AKCENT.argb!=akcent) throw new AssertionError("Original palette");
            dialog.odpowiedz("cofnij");
            dialog.odpowiedz("cofnij");
            double skrzynie = Moduly.KLO_ODL.v;
            dialog.odpowiedz("Sprint");
            if (!Moduly.ARENA_SPRINT.v || Moduly.ARENA_AUTO.v || Moduly.KLO_ODL.v!=12) throw new AssertionError("Sprint");
            dialog.odpowiedz("cofnij");
            if (Moduly.ARENA_SPRINT.v || Moduly.KLO_ODL.v!=skrzynie) throw new AssertionError("Undo sprint");
            System.out.println("TUNE OK");
            var menu=(pl.licho.gui.Menu)mc.screen;
            "Więcej FPS w tłumie, zostaw mój styl".codePoints().forEach(cp -> menu.charTyped(new net.minecraft.client.input.CharacterEvent(cp,0)));
            menu.keyPressed(new net.minecraft.client.input.KeyEvent(257,0,0));
            if(!Tune.aktywny || !Moduly.ARENA.wl) throw new AssertionError("Enter");
        });
        c.waitTicks(16); zdj("czat");
        c.runOnClient(mc -> {
            Gotowe.cofnij(); Moduly.TUNE.domyslne();
            System.out.println("CZAT OK");
        });
        c.setScreen(() -> pl.licho.gui.Menu.naStart(null)); c.waitTicks(16); zdj("skroty");
        c.runOnClient(mc->{
            var menu=(pl.licho.gui.Menu)mc.screen;
            for(int k:new int[]{268,262,264}) menu.keyPressed(new net.minecraft.client.input.KeyEvent(k,0,0));
        });
        c.waitTicks(4); zdj("gridFocus");
        c.setScreen(()->{
            var menu=pl.licho.gui.Menu.naStart(null);
            Moduly.FIN_KLASYCZNE.v=true;
            Moduly.FIN_STYL.v=32;
            pl.licho.gui.Menu.pokaz(Moduly.FINISHER);
            return menu;
        });
        c.waitTicks(22);
        c.runOnClient(mc->{
            var menu=(pl.licho.gui.Menu)mc.screen;
            for(int key:new int[]{262,263,263,263})menu.keyPressed(new net.minecraft.client.input.KeyEvent(key,0,0));
            if(Moduly.FIN_STYL.v!=30)throw new AssertionError("Finisher navigation");
        });
        c.waitTicks(20);zdj("anime");
        c.runOnClient(mc->Moduly.FIN_KLASYCZNE.v=false);
        // Dokładna wartość z klawiatury i cofanie zmian.
        c.setScreen(()->{Moduly.REKA.domyslne();var menu=pl.licho.gui.Menu.naStart(null);pl.licho.gui.Menu.pokaz(Moduly.REKA);return menu;});
        c.waitTicks(14);
        c.runOnClient(mc->{
            pisz(mc,Moduly.REKA,Moduly.REKA_SKALA,"140",false);
        });
        c.waitTicks(4);zdj("wpisywanie");
        c.runOnClient(mc->{
            var menu=(pl.licho.gui.Menu)mc.screen;
            menu.keyPressed(new net.minecraft.client.input.KeyEvent(257,0,0));
            if(Moduly.REKA_SKALA.i()!=140)throw new AssertionError("Typed value "+Moduly.REKA_SKALA.v);
            pisz(mc,Moduly.REKA,Moduly.REKA_X,"-0,5",true);
            if(Math.abs(Moduly.REKA_X.v+.5)>1e-6)throw new AssertionError("Typed fraction "+Moduly.REKA_X.v);
        });
        c.waitTicks(6);zdj("cofanie");
        c.runOnClient(mc->{
            var menu=(pl.licho.gui.Menu)mc.screen;var z=new net.minecraft.client.input.KeyEvent(90,0,2);
            menu.keyPressed(z);
            if(Moduly.REKA_X.v!=Moduly.REKA_X.dom||Moduly.REKA_SKALA.i()!=140)throw new AssertionError("Undo 1");
            menu.keyPressed(z);
            if(Moduly.REKA_SKALA.v!=Moduly.REKA_SKALA.dom)throw new AssertionError("Undo 2");
            System.out.println("MENU EDIT OK");
        });
        c.setScreen(() -> null);
        try (var w = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(u -> {
            u.setSeed("licho5"); u.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE); u.setAllowCommands(true);
        }).create()) {
            var s = w.getServer();
            s.runCommand("gamerule advance_time false"); s.runCommand("gamerule spawn_mobs false");
            s.runCommand("time set 6000"); s.runCommand("weather clear");
            s.runCommand("tp @p 0.5 120 0.5 0 7");
            c.waitTicks(45);
            s.runCommand("fill -10 119 -10 10 119 10 grass_block");
            s.runCommand("tp @p 0.5 120 0.5 0 7");
            s.runCommand("setblock 3 120 6 chest");
            s.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            c.waitTicks(35);
            c.runOnClient(mc -> {mc.gui.getChat().clearMessages(true); mc.getToastManager().clear();});
            boolean capture=Boolean.getBoolean("licho.captureOnly");
            if(!capture){
            c.runOnClient(mc -> Gotowe.zestaw(0)); c.waitTicks(60);
            for (int j = 0; j < 5; j++) { c.runOnClient(mc -> klatki(mc, 600, "")); c.waitTicks(3); }
            for (int i : new int[]{0,1,1,0}) {
                c.runOnClient(mc -> { if (i == 0) Gotowe.zestaw(0); else Gotowe.turniej(); });
                c.waitTicks(60);
                c.runOnClient(mc -> klatki(mc, 400, ""));
                c.waitTicks(4);
                c.runOnClient(mc -> klatki(mc, 1200, i == 0 ? "FPS8" : "TURNIEJ5"));
                zdj("pomiar_" + i);
            }
            in.resizeWindow(1280,720);
            for (int i : new int[]{0,1}) {
                c.runOnClient(mc -> { if (i == 0) Gotowe.zestaw(0); else Gotowe.turniej(); });
                c.waitTicks(60);
                c.runOnClient(mc -> klatki(mc, 400, ""));
                c.runOnClient(mc -> klatki(mc, 1200, i == 0 ? "FPS8" : "TURNIEJ5"));
            }
            in.resizeWindow(1920,1080);
            }
            c.runOnClient(mc -> {
                if(!capture)Gotowe.cofnij();
                if (!capture && (mc.options.renderDistance().get() != 8 || !Moduly.NIEBO.wl)) throw new AssertionError("Cofanie grafiki");
                mc.options.hideGui = true; mc.options.fov().set(60);
                Moduly.FINISHER.ustaw(true);
            });
            s.runCommand("item replace entity @p weapon.mainhand with air"); s.runCommand("time set 13200");
            boolean showcase=Boolean.getBoolean("licho.testAllFinishers");
            if(showcase){
                c.runOnClient(mc -> Moduly.POWIETRZE.ustaw(false));
                in.resizeWindow(1280,720);
                s.runCommand("time set 13750");
                s.runCommand("setblock 3 120 6 air");
                s.runCommand("fill -15 119 -10 15 119 22 deepslate_tiles");
                s.runCommand("fill -5 119 -1 5 119 9 polished_andesite");
                s.runCommand("fill -4 119 0 4 119 8 polished_deepslate");
                s.runCommand("fill -3 119 1 3 119 7 smooth_stone");
                s.runCommand("fill -2 119 2 2 119 6 stone_bricks");
                s.runCommand("fill -15 120 14 15 122 15 deepslate_bricks");
                for(int x=-12;x<=12;x+=4){
                    int h=(x==0?123:126);
                    s.runCommand("fill "+x+" 120 13 "+x+" "+h+" 13 polished_blackstone_bricks");
                    s.runCommand("setblock "+x+" "+(h+1)+" 13 lantern");
                }
                for(int x:new int[]{-5,5}) for(int z:new int[]{3,8}){
                    s.runCommand("fill "+x+" 120 "+z+" "+x+" 121 "+z+" polished_deepslate");
                    s.runCommand("setblock "+x+" 122 "+z+" lantern");
                }
                s.runCommand("fill -2 118 2 2 118 6 sea_lantern");
                for(int x:new int[]{-2,2})for(int z:new int[]{2,6}) s.runCommand("setblock "+x+" 119 "+z+" ochre_froglight");
                c.runOnClient(mc->mc.options.fov().set(56));
                s.runCommand("tp @p 0.5 120 0.5 0 6");
            }
            c.waitTicks(55);
            for (int i = Boolean.getBoolean("licho.testAllFinishers")?0:24; i < Moduly.FIN_STYL.nazwy.length; i++) {
                if(i==11 || (i<27 && Boolean.getBoolean("licho.animeOnly"))) continue;
                if(Boolean.getBoolean("licho.sample") && !java.util.Set.of(0,4,6,13,16,20,26).contains(i))continue;
                int nr = i;
                s.runCommand("summon mannequin 0.5 120 4.5 {Rotation:[180f,0f]}"); c.waitTicks(7);
                c.runOnClient(mc -> {
                    Moduly.FIN_STYL.v = nr;
                    for (var e : mc.level.entitiesForRendering()) if (e.getType() == net.minecraft.world.entity.EntityType.MANNEQUIN && e instanceof net.minecraft.world.entity.LivingEntity l && !l.isDeadOrDying()) {
                        pl.licho.Zegar.film = System.nanoTime(); Finisher.start(l); return;
                    }
                    throw new AssertionError("Brak celu");
                });
                s.runCommand("kill @e[type=mannequin]");
                for (int k = 1; k < 44; k++) { c.runOnClient(mc -> pl.licho.Zegar.film += 50_000_000L); c.waitTick(); if (k % (showcase?2:5) == 0 || (showcase && (i==4 || i==16 || i==13 || i==25 || i==17 || i==9))) zdj("efekt_" + i + "_" + k); }
                c.runOnClient(mc -> { WOknie.wyczysc(); pl.licho.Zegar.film = 0; });
            }
            if(showcase && !Boolean.getBoolean("licho.animeOnly")){
                for(int style:new int[]{4,6,13,16,25}){
                    s.runCommand("tp @p 0.5 120 0.5 0 6");
                    s.runCommand("summon mannequin 0.5 120 4.5 {Rotation:[180f,0f]}"); c.waitTicks(7);
                    c.runOnClient(mc->{
                        Moduly.FIN_STYL.v=style;
                        for(var e:mc.level.entitiesForRendering()) if(e.getType()==net.minecraft.world.entity.EntityType.MANNEQUIN && e instanceof net.minecraft.world.entity.LivingEntity l && !l.isDeadOrDying()){
                            pl.licho.Zegar.film=System.nanoTime(); Finisher.start(l); return;
                        }
                        throw new AssertionError("Missing second target");
                    });
                    s.runCommand("kill @e[type=mannequin]");
                    s.runCommand("tp @p 3.5 120 1.5 45 7");
                    for(int k=0;k<19;k++){c.runOnClient(mc->pl.licho.Zegar.film+=50_000_000L);c.waitTick();}
                    zdj("side_"+style);
                    c.runOnClient(mc->{WOknie.wyczysc();pl.licho.Zegar.film=0;});
                }
                in.resizeWindow(1920,1080);
            }
            c.runOnClient(mc -> Gotowe.arena());
            s.runCommand("summon sheep 1 120 12");
            c.waitTicks(12);
            c.runOnClient(mc -> {
                if (!Tune.tlum || !Moduly.ARENA.wl) throw new AssertionError("Arena");
                Gotowe.cofnij();
            });
            s.runCommand("gamemode spectator @p");
            for (int i = 0; i < 16; i++) {
                s.runCommand("tp @p " + (i % 2 == 0 ? 245 : 0) + " 120 0 " + (i*37%360) + " 20");
                c.waitTicks(8);
            }
            c.waitTicks(30);
            c.runOnClient(mc->{
                // Smuga i bronie wybrane przez gracza przechodza przez zapis, skupienie, areny i gotowe ustawienia bez zmian.
                Moduly.SLAD.domyslne();Moduly.SLAD.wl=true;Moduly.SLAD_KSZT.v=5;Moduly.SLAD_CZAS.ustaw(2.1);
                var kolor=Moduly.SLAD_KOL.zapisz();
                var plik=Konfig.doJson().deepCopy();
                Runnable tak=()->{if(!Moduly.SLAD.wl||Moduly.SLAD_KSZT.v!=5||Math.abs(Moduly.SLAD_CZAS.v-2.1)>1e-6||!Moduly.SLAD_KOL.zapisz().equals(kolor))throw new AssertionError("Trail changed: "+Moduly.SLAD_KSZT.v);};
                Moduly.SLAD_KSZT.v=2;Konfig.zJson(plik);tak.run();
                Moduly.SKUPIENIE.ustaw(true);Moduly.SKUPIENIE.ustaw(false);tak.run();
                Gotowe.zestaw(0);Gotowe.cofnij();tak.run();
                Gotowe.turniej();Gotowe.cofnij();tak.run();
                // Ustawienia ze starszej wersji: nieznane pola nie szkodza, znane zostaja.
                var stare=com.google.gson.JsonParser.parseString("{\"wersja\":3,\"funkcje\":{\"slad\":{\"wl\":true,\"styl\":3,\"czas\":1.5},\"energia\":{\"wl\":true,\"smuga\":true},\"finisher\":{\"wl\":true,\"styl\":11},\"nieznane\":{\"wl\":true}},\"hud\":{}}").getAsJsonObject();
                Konfig.zJson(stare);
                if(Moduly.SLAD_KSZT.v!=3||Math.abs(Moduly.SLAD_CZAS.v-1.5)>1e-6||Moduly.ENE_SMUGA.v||Moduly.FIN_STYL.v!=11)throw new AssertionError("Old config");
                Konfig.zJson(plik);tak.run();
                System.out.println("SETTINGS OK");
            });
            System.out.println("REGRESJA OK");
        }
    }
}
