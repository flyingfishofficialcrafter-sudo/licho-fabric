package pl.licho.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.licho.gui.Najazd;
import pl.licho.ust.Moduly;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void licho$menu(GuiGraphics g, DeltaTracker d, CallbackInfo ci) { if (pl.licho.gui.Menu.bezHudu()) ci.cancel(); }

    @WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
    private void licho$tablica(GuiGraphics g, int x0, int y0, int x1, int y1, int k, Operation<Void> gra) { pl.licho.hud.Hud.tablica(g, x0, y0, x1, y1); gra.call(g, x0, y0, x1, y1, k); }

    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void licho$bezDyni(GuiGraphics g, Identifier id, float f, CallbackInfo ci) { if (Moduly.WIDOK.wl && Moduly.WID_DYNIA.v && id.getPath().contains("pumpkinblur")) ci.cancel(); }

    @Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true)
    private void licho$bezWiniety(GuiGraphics g, Entity e, CallbackInfo ci) {
        if (!Moduly.WIDOK.wl || !Moduly.WID_WINIETA.v || e == null) return;
        var b = Minecraft.getInstance().level.getWorldBorder();
        if (b.getDistanceToBorder(e) > b.getWarningBlocks() + 5) ci.cancel();
    }

    @WrapOperation(method = "renderHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBarRenderer;renderExperienceLevel(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;I)V"))
    private void licho$poziom(GuiGraphics g, net.minecraft.client.gui.Font f, int ile, Operation<Void> gra) { if (!pl.licho.hud.Paski.poziom(g, ile)) gra.call(g, f, ile); }

    /** Ramka wybranego przedmiotu przesuwa się zamiast przeskakiwać. */
    @WrapOperation(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1))
    private void licho$pasek(GuiGraphics g, RenderPipeline p, Identifier id, int x, int y, int w, int h, Operation<Void> gra) {
        if (!Moduly.NAJAZD.wl || !Moduly.NAJ_PASEK.v) { gra.call(g, p, id, x, y, w, h); return; }
        int slot = (x - (g.guiWidth() / 2 - 92)) / 20;
        g.pose().pushMatrix(); g.pose().translate((Najazd.pasek(slot) - slot) * 20, 0);
        gra.call(g, p, id, x, y, w, h);
        g.pose().popMatrix();
    }
    @WrapOperation(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderSlot(Lnet/minecraft/client/gui/GuiGraphics;IILnet/minecraft/client/DeltaTracker;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V", ordinal = 0))
    private void licho$wybrany(Gui gui, GuiGraphics g, int x, int y, DeltaTracker d, Player gr, ItemStack s, int nr, Operation<Void> gra) {
        float v = Moduly.NAJAZD.wl && Moduly.NAJ_PASEK.v ? Najazd.wybrany(nr - 1) : 0;
        if (v <= .01f || s.isEmpty()) { gra.call(gui, g, x, y, d, gr, s, nr); return; }
        g.pose().pushMatrix(); g.pose().translate(x + 8, y + 8 - v * 1.5f); g.pose().scale(1 + v * .16f, 1 + v * .16f); g.pose().translate(-x - 8, -y - 8);
        gra.call(gui, g, x, y, d, gr, s, nr);
        g.pose().popMatrix();
    }
}
