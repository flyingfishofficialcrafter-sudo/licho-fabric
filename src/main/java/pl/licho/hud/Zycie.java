package pl.licho.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import pl.licho.Styl;

/** Pasek życia z oczu: otwarte, przymknięte, zamknięte. Układ rzędów taki jak w grze. */
final class Zycie {
    static final Identifier HUD = Styl.id("textures/hud.png");
    private static float poprz = 20;
    private static long blysk;
    private Zycie() { }

    static void rysuj(GuiGraphics g, int kolor, boolean ruch) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player p)) return;
        long teraz = pl.licho.Zegar.ms();
        float hp = p.getHealth();
        if (hp < poprz) blysk = teraz;
        poprz = hp;
        int pol = Mth.ceil(hp), max = Mth.ceil((float) p.getAttributeValue(Attributes.MAX_HEALTH)), abs = Mth.ceil(p.getAbsorptionAmount());
        int serc = Mth.ceil(max / 2f), dod = Mth.ceil(abs / 2f), rzedy = Mth.ceil((serc + dod) / 10f), wysR = Math.max(10 - (rzedy - 2), 3);
        float gs = mc.getWindow().getGuiScale();
        int px = Math.max(1, (int) (8.1f * gs / 16));
        boolean duze = gs >= 2.7f * px;
        int dol = duze ? 8 : 6, ow = duze ? 22 : 16, oh = duze ? 11 : 9, v = duze ? 41 : 32;
        int lx = Math.round((g.guiWidth() / 2 - 91) * gs) + px, y0 = Math.round((g.guiHeight() - 39) * gs + (9 * gs - (dol + 1) * px) / 2);
        // co kilka sekund oczy mrugają po kolei, a przy leczeniu powieki idą falą bez przerwy
        long mrug = ruch ? (p.hasEffect(MobEffects.REGENERATION) ? teraz % 1100 : teraz % 7000) : 99999;
        boolean miga = teraz - blysk < 300 && (teraz - blysk) / 75 % 2 == 0;
        g.pose().pushMatrix();
        g.pose().scale(1 / gs, 1 / gs);
        for (int i = serc + dod - 1; i >= 0; i--) {
            int x = lx + Math.round(i % 10 * 8.1f * gs), y = y0 - Math.round(i / 10 * wysR * gs);
            int w = i < serc ? pol - i * 2 : abs - (i - serc) * 2, k = w >= 2 ? 2 : w == 1 ? 1 : 0;
            if (k == 2 && mrug >= i % 10 * 55L && mrug < i % 10 * 55L + 90) k = 1;
            int c = k == 0 ? Styl.CIEMNY : i >= serc ? 0xFFFFF3C4 : miga ? 0xFFFFFFFF : kolor;
            g.blit(RenderPipelines.GUI_TEXTURED, HUD, x - px, y - px, 0, v, ow * px, oh * px, ow, oh, 96, 64, 0xE014110A);
            g.blit(RenderPipelines.GUI_TEXTURED, HUD, x - px, y - px, ow * (k + 1), v, ow * px, oh * px, ow, oh, 96, 64, c);
        }
        g.pose().popMatrix();
    }
}
