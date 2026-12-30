package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pl.licho.szybko.Takt;
import pl.licho.ust.Moduly;

/** Sprawdzanie, w co uderzył pyłek, to najdroższa część wybuchu. Dalej niż dwadzieścia kratek nikt nie zobaczy różnicy. */
@Mixin(Particle.class)
abstract class ParticleMixin {
    @Shadow protected double x, y, z;
    @Unique private int licho$sw, licho$swTakt;
    /** Cząstka przesuwa się tylko z taktem gry, więc i światło wystarczy sprawdzić raz na takt. */
    @WrapMethod(method = "getLightColor")
    private int licho$swiatlo(float f, Operation<Integer> o) {
        if (!Moduly.PRZYSP.wl || !Moduly.PRZ_SWIATLO.v) return o.call(f);
        if (licho$swTakt != Takt.nr) { licho$swTakt = Takt.nr; licho$sw = o.call(f); }
        return licho$sw;
    }
    @ModifyExpressionValue(method = "move(DDD)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/particle/Particle;hasPhysics:Z", opcode = Opcodes.GETFIELD))
    private boolean licho$zderzenia(boolean v) {
        if (!v || !Moduly.PYLY.wl || !Moduly.PYL_LEKKO.v) return v;
        Vec3 k = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        double a = x - k.x, b = y - k.y, c = z - k.z;
        return a * a + b * b + c * c < 400;
    }
}
