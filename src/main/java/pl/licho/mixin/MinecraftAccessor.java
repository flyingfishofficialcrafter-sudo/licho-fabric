package pl.licho.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.net.Proxy;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("proxy") Proxy licho$proxy();
    @Accessor("userApiService") UserApiService licho$uslugi();
    @Accessor("userPropertiesFuture") CompletableFuture<UserApiService.UserProperties> licho$prawa();
    @Accessor("profileFuture") CompletableFuture<ProfileResult> licho$profil();
    @Mutable @Final @Accessor("userApiService") void licho$uslugi(UserApiService u);
    @Mutable @Final @Accessor("userPropertiesFuture") void licho$prawa(CompletableFuture<UserApiService.UserProperties> p);
    @Mutable @Final @Accessor("profileFuture") void licho$profil(CompletableFuture<ProfileResult> p);
    @Mutable @Final @Accessor("playerSocialManager") void licho$znajomi(PlayerSocialManager p);
    @Mutable @Final @Accessor("telemetryManager") void licho$telemetria(ClientTelemetryManager t);
    @Mutable @Final @Accessor("profileKeyPairManager") void licho$klucze(ProfileKeyPairManager k);
    @Accessor("reportingContext") void licho$zgloszenia(ReportingContext r);
}
