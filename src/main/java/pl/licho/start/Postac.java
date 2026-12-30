package pl.licho.start;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.licho.Gra;
import pl.licho.stroj.Stroj;
import pl.licho.ust.Moduly;

/** Postać gracza na ekranach: skórka, peleryna, strój i broń. Działa też bez świata. */
public final class Postac {
    /** Jedna postać na ekranie. Każda ma własny model, bo wszystkie rysują się dopiero na końcu klatki. */
    public static final class Kto { PlayerModel szeroki, waski; boolean bron; Supplier<net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo> skora; public pl.licho.stroj.Przebranie stroj; public long od;
        public void skora(java.util.UUID u) { skora = Minecraft.getInstance().playerSkinRenderCache().createLookup(net.minecraft.world.item.component.ResolvableProfile.createUnresolved(u)); } }
    private static final Kto JA = new Kto();
    private static final java.util.Map<PlayerModel, Kto> CZYJ = new java.util.WeakHashMap<>();
    private static Supplier<PlayerSkin> skin;
    private static java.util.UUID czyja;
    private static float kolys;
    private Postac() { }

    public static boolean moja(PlayerModel m) { return m != null && CZYJ.containsKey(m); }
    public static boolean zBronia(PlayerModel m) { Kto k = CZYJ.get(m); return k != null && k.bron; }

    /** Skórka konta, na którym gracz teraz gra. */
    public static PlayerSkin skin() {
        Minecraft mc = Minecraft.getInstance();
        if (skin == null || !mc.getUser().getProfileId().equals(czyja)) { czyja = mc.getUser().getProfileId(); skin = mc.getSkinManager().createLookup(czyja.equals(mc.getGameProfile().id()) ? mc.getGameProfile() : new com.mojang.authlib.GameProfile(czyja, mc.getUser().getName()), false); }
        return pl.licho.konto.Skorka.zaloz(skin.get());
    }

    /** x, dol: punkt między stopami; wys: wzrost postaci w jednostkach ekranu gry. obrot 0 to twarz, 180 to plecy. */
    public static void rysuj(GuiGraphics g, float x, float dol, float wys, float obrot, float pochyl, float glowaY, float glowaX, boolean bron) { rysuj(g, JA, x, dol, wys, obrot, pochyl, glowaY, glowaX, bron, 1.25f); }
    /** szer: pół szerokości okna postaci w jej wzrostach. */
    public static void rysuj(GuiGraphics g, Kto kto, float x, float dol, float wys, float obrot, float pochyl, float glowaY, float glowaX, boolean bron, float szer) {
        Minecraft mc = Minecraft.getInstance(); if (kto == null) kto = JA;
        if (kto.szeroki == null) {
            kto.szeroki = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            kto.waski = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true); CZYJ.put(kto.szeroki, kto); CZYJ.put(kto.waski, kto);
        }
        PlayerSkin sn = kto.skora == null ? skin() : kto.skora.get().playerSkin();
        PlayerModel m = sn.model() == PlayerModelType.SLIM ? kto.waski : kto.szeroki;
        float t = pl.licho.Zegar.ms() % 1000000 / 1000f;
        kto.bron = bron; t += kto.od % 7919 / 1000f;
        m.head.yRot = glowaY; m.head.xRot = glowaX;
        m.rightArm.zRot = .05f + Mth.sin(t * 1.5f) * .03f; m.leftArm.zRot = -m.rightArm.zRot;
        m.rightArm.xRot = bron ? -.95f + Mth.sin(t * 1.5f + .6f) * .03f : 0;
        m.rightArm.yRot = bron ? .75f : 0;
        if (bron) m.rightArm.zRot += .25f;
        float w = kto.od == 0 ? 9 : (pl.licho.Zegar.ms() - kto.od) / 1000f; m.leftArm.xRot = 0;
        if (w > .35f && w < 2.4f) { float k = Mth.clamp(Math.min(w - .35f, 2.4f - w) / .3f, 0, 1); m.leftArm.zRot = Mth.lerp(k, m.leftArm.zRot, -2.6f + Mth.sin(w * 11) * .32f); }
        kolys = Mth.sin(t * 1.1f) * 1.6f;
        // Okno jest dużo większe od postaci, żeby zmieściły się skrzydła i poroże.
        float sk = wys / 2, polW = wys * szer;
        int gora = Math.round(dol - wys * 1.8f), dolem = Math.round(dol + .1f * sk);
        // Stopy wypadają 0,1 kratki nad dolnym brzegiem okna, a postać pochyla się wokół pasa.
        g.submitSkinRenderState(m, sn.body().texturePath(), sk, pochyl, obrot, 1.1f - (dolem - gora) / sk, Math.round(x - polW), gora, Math.round(x + polW), dolem);
    }

    /** Peleryna i strój, dorysowywane zaraz po skórce. */
    public static void dodatki(PoseStack p, PlayerModel m, MultiBufferSource b) { Kto k = CZYJ.get(m); if (k == null || k == JA || k.skora == null) ubierz(p, m, b, false); else if (k.stroj != null) k.stroj.na(() -> ubierz(p, m, b, true)); }
    private static void ubierz(PoseStack p, PlayerModel m, MultiBufferSource b, boolean cudze) {
        if (Moduly.PELERYNA.wl && !Stroj.ma(Moduly.SKRZYDLA) && !Stroj.ma(Moduly.ELYTRA)) {
            p.pushPose();
            m.root().translateAndRotate(p); m.body.translateAndRotate(p);
            p.translate(0, 0, .125f);
            if (!cudze) pl.licho.stroj.Peleryna.klatka();
            pl.licho.stroj.Peleryna.wMenu((float) (pl.licho.Zegar.nano() / 1e9 % 3600), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).render(p.last(), b.getBuffer(RenderTypes.entityCutoutNoCull((cudze ? pl.licho.stroj.Peleryna.obca() : pl.licho.stroj.Peleryna.teraz()).texturePath())));
            p.popPose();
        }
        pl.licho.efekt.NaGlowie.wOknie(p, m, b);
        Stroj.naModelu(p, m, (ps, t, r) -> r.render(ps.last(), b.getBuffer(t)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
