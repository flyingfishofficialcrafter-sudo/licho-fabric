package pl.licho.mixin;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Zmiana konta wymienia dane w tym samym obiekcie, bo gra trzyma go w kilku miejscach. */
@Mixin(User.class)
public interface UserAccessor {
    @Mutable @Final @Accessor("name") void licho$nick(String n);
    @Mutable @Final @Accessor("uuid") void licho$uuid(UUID u);
    @Mutable @Final @Accessor("accessToken") void licho$klucz(String k);
    @Mutable @Final @Accessor("xuid") void licho$xuid(Optional<String> x);
    @Mutable @Final @Accessor("clientId") void licho$program(Optional<String> x);
}
