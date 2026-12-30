package pl.licho.mixin;

import com.mojang.realmsclient.client.RealmsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Realms pamięta pierwsze konto, więc po zmianie musi zacząć od nowa. */
@Mixin(RealmsClient.class)
public interface RealmsClientAccessor {
    @Accessor("realmsClientInstance") static void licho$klient(RealmsClient k) { throw new AssertionError(); }
}
