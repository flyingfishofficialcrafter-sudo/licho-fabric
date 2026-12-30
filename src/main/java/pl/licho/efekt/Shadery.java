package pl.licho.efekt;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Współpraca z Iris: mówi shaderom, jak mają traktować nasze efekty. Bez Iris nic nie robi. */
public final class Shadery {
    private static Object api;
    private static Method wlaczone;
    private Shadery() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void start() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return;
        try {
            Class<?> a = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<Enum> p = (Class<Enum>) Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            api = a.getMethod("getInstance").invoke(null);
            wlaczone = a.getMethod("isShaderPackInUse");
            Method przypisz = a.getMethod("assignPipeline", RenderPipeline.class, p);
            for (RenderPipeline r : new RenderPipeline[] {Pedzel.PRZEZROCZYSTE, Pedzel.PELNE}) przypisz.invoke(api, r, Enum.valueOf(p, "BASIC"));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LoggerFactory.getLogger("Licho").warn("Efekty mogą nie być widoczne przy shaderach", e);
            api = null;
        }
    }
    private static boolean teraz;
    /** Raz na klatkę, żeby reszta klienta pytała za darmo. */
    public static void klatka() {
        if (api == null) return;
        try { teraz = (boolean) wlaczone.invoke(api); } catch (ReflectiveOperationException e) { teraz = false; }
    }
    public static boolean wl() { return teraz; }

    /** Iris osobno opakowuje skrzynie, tabliczki i pochodnie, żeby shadery wiedziały, co jest co. Bez shaderów nikt tego nie czyta. */
    private static final class Bloki {
        static final java.lang.invoke.MethodHandle USTAW = znajdz();
        private static java.lang.invoke.MethodHandle znajdz() {
            try { return java.lang.invoke.MethodHandles.publicLookup().findStaticSetter(Class.forName("net.irisshaders.iris.vertices.ImmediateState"), "isRenderingBEs", boolean.class); }
            catch (ReflectiveOperationException | LinkageError e) { return null; }
        }
    }
    public static int pominiete;
    public static void bezOpakowania() {
        if (api == null || teraz || !pl.licho.ust.Moduly.PRZYSP.wl || !pl.licho.ust.Moduly.PRZ_IRIS.v || Bloki.USTAW == null) return;
        try { Bloki.USTAW.invokeExact(false); pominiete++; } catch (Throwable e) { throw new IllegalStateException(e); }
    }
}
