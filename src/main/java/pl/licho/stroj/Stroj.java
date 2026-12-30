package pl.licho.stroj;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.licho.Styl;
import pl.licho.ust.Moduly;

/** Skrzydła, plecaki, czapki i aury na postaci gracza. Widzi je tylko właściciel klienta. */
public final class Stroj extends RenderLayer<AvatarRenderState, PlayerModel> {
    public interface Kolejka { void daj(PoseStack p, RenderType t, SubmitNodeCollector.CustomGeometryRenderer r); }
    public static final Identifier IKONY = Styl.id("textures/stroj/ikony.png");
    private static final Minecraft MC = Minecraft.getInstance();
    private final PlayerModel model;

    public Stroj(RenderLayerParent<AvatarRenderState, PlayerModel> r) { super(r); model = r.getModel(); }

    @Override public void submit(PoseStack ps, SubmitNodeCollector c, int swiatlo, AvatarRenderState s, float a, float b) {
        if (pl.licho.efekt.Cialo.lapie || !jest() || MC.player == null || s.id != MC.player.getId() || s.isInvisible) return;
        naModelu(ps, model, c::submitCustomGeometry, swiatlo, LivingEntityRenderer.getOverlayCoords(s, 0));
    }
    public static boolean jest() { for (Ubior u : Ubior.WSZYSTKIE) if (u.ma()) return true; return false; }
    /** Czy na sobie jest prawdziwa elytra. */
    public static boolean maElytre() { return MC.player != null && MC.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.ELYTRA); }
    /** Czy na danym miejscu coś jest, w rzeczywistości albo na próbę. */
    public static boolean ma(Ubior u) { return u.ma(); }

    // ------------------------------------------------------------------ rysowanie
    public static void naModelu(PoseStack ps, PlayerModel m, Kolejka c, int swiatlo, int nakladka) {
        for (Ubior u : Ubior.WSZYSTKIE) {
            Stan st = u.stan();
            if (st == null) continue;
            ps.pushPose();
            m.root().translateAndRotate(ps);
            if (u.gdzie == Ubior.Gdzie.PLECY) m.body.translateAndRotate(ps); else if (u.gdzie == Ubior.Gdzie.GLOWA) m.getHead().translateAndRotate(ps);
            st.licz(pt());
            Matrix4f miejsce = miejsce(u, st, new Matrix4f());
            rysuj(ps, u, st, miejsce, c, swiatlo, nakladka);
            ps.popPose();
        }
    }
    private static float pt() { return MC.getDeltaTracker().getGameTimeDeltaPartialTick(false); }
    /** Układ rzeczy (piksele, y w górę) w układzie modelu gry (kratki, y w dół, szyja w zerze). */
    private static Matrix4f miejsce(Ubior u, Stan st, Matrix4f o) {
        float k = st.r.skala / .9375f * u.rozm.f() / 100 / 16, z = u.odl.f() / 16;
        Vector3f mt = st.r.mocowanie;
        switch (u.gdzie) {
            case PLECY -> o.translate(mt.x / 16, (24 - mt.y - u.wys.f()) / 16, -mt.z / 16 + z);
            case GLOWA -> o.translate(0, -(4 + u.wys.f()) / 16, -z);
            case AURA -> { }
        }
        o.rotateX(Mth.PI).rotateX(u.obrot.f() * Mth.DEG_TO_RAD).scale(k);
        if (u.gdzie == Ubior.Gdzie.GLOWA) o.translate(0, -4, 0);
        return o;
    }
    private static void rysuj(PoseStack ps, Ubior u, Stan st, Matrix4f miejsce, Kolejka c, int swiatlo, int nakladka) {
        String id = st.r.id;
        int bar = u.barwaWl.v ? u.barwa.kolor() | 0xFF000000 : -1;
        c.daj(ps, RenderTypes.entityCutout(obraz(id, false, u.barwaWl.v)), (p, q) -> st.rysuj(miejsce, p, q, false, bar, nakladka, swiatlo, 0));
        if (!st.r.swieci) return;
        int klatka = (int) (pl.licho.Zegar.ms() / 100 % 10);
        boolean wlasny = u.blaskWl.v || u.barwaWl.v;
        int kol = ARGB.scaleRGB(wlasny ? (u.blaskWl.v ? u.blask : u.barwa).kolor() | 0xFF000000 : -1, u.jasn.f() / 100);
        c.daj(ps, RenderTypes.entityTranslucentEmissive(obraz(id, true, wlasny)), (p, q) -> st.rysuj(miejsce, p, q, true, kol, nakladka, LightTexture.FULL_BRIGHT, klatka));
    }

    /** Obrazek rzeczy; w wersji szarej kolor dodaje się dopiero przy rysowaniu. */
    private static final Map<String, Identifier> OBRAZY = new HashMap<>();
    private static Identifier obraz(String id, boolean blask, boolean szary) {
        String n = id + (blask ? "_glow" : "");
        return OBRAZY.computeIfAbsent(szary ? n + "#" : n, k -> {
            Identifier zwykly = Styl.id("textures/stroj/" + n + ".png");
            if (!szary) return zwykly;
            try (InputStream s = Stroj.class.getResourceAsStream("/assets/licho/textures/stroj/" + n + ".png")) {
                NativeImage i = NativeImage.read(s);
                int max = 1;
                for (int y = 0; y < i.getHeight(); y++) for (int x = 0; x < i.getWidth(); x++) { int p = i.getPixel(x, y); if (p >>> 24 > 0) max = Math.max(max, jasnosc(p)); }
                for (int y = 0; y < i.getHeight(); y++) for (int x = 0; x < i.getWidth(); x++) { int p = i.getPixel(x, y), j = Math.min(255, jasnosc(p) * 255 / max); i.setPixel(x, y, p & 0xFF000000 | j * 0x10101); }
                Identifier o = Styl.id("szare/" + n);
                MC.getTextureManager().register(o, new DynamicTexture(() -> "Licho: " + n, i));
                return o;
            } catch (java.io.IOException e) { return zwykly; }
        });
    }
    private static int jasnosc(int p) { return ((p >> 16 & 255) * 3 + (p >> 8 & 255) * 6 + (p & 255)) / 10; }

    // ------------------------------------------------------------------ ruch
    private static float obrotP, glowaP;
    private static int powietrze;
    public static void tick() {
        if (!jest()) return;
        LocalPlayer p = MC.player;
        int poza = Stan.STOI;
        float skret = 0, gora = 0, glowa = 0, vx = 0, vz = 0, vy = 0;
        if (p != null) {
            float dy = (float) (p.getY() - p.yo), v = (float) Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
            powietrze = p.onGround() || p.isInWater() || p.onClimbable() || p.isPassenger() ? 0 : powietrze + 1;
            poza = p.isFallFlying() ? dy > .05f || p.getXRot() < -15 ? Stan.LECI : Stan.SZYBUJE : p.getAbilities().flying ? dy < -.12f ? Stan.SZYBUJE : Stan.LECI
                : p.isCrouching() || p.isSwimming() ? Stan.KUCA : powietrze > 3 ? dy < -.55f ? Stan.SZYBUJE : Stan.SKACZE : v < .03f || p.isPassenger() ? Stan.STOI : p.isSprinting() ? Stan.BIEGNIE : Stan.IDZIE;
            skret = Mth.wrapDegrees(p.yBodyRot - obrotP) * 2.4f; obrotP = p.yBodyRot;
            glowa = Mth.wrapDegrees(p.getYHeadRot() - glowaP); glowaP = p.getYHeadRot(); vx = (float) (p.getX() - p.xo); vz = (float) (p.getZ() - p.zo); vy = dy;
            gora = powietrze > 2 && !p.getAbilities().flying ? dy * -26 : 0;
        }
        for (Ubior u : Ubior.WSZYSTKIE) {
            Stan s = u.stan();
            if (s == null) continue;
            // w układzie rzeczy przód to +z, a lewa strona to +x
            float k = p == null ? 0 : (u.gdzie == Ubior.Gdzie.GLOWA ? p.getYHeadRot() : p.yBodyRot) * Mth.DEG_TO_RAD, si = Mth.sin(k), co = Mth.cos(k);
            s.ruch(u.gdzie == Ubior.Gdzie.GLOWA ? glowa : skret / 2.4f, vx * co + vz * si, vz * co - vx * si, vy < -.08f || vy > .08f ? vy : 0);
            s.tick(poza, u.gdzie == Ubior.Gdzie.PLECY ? skret : 0, u.gdzie == Ubior.Gdzie.PLECY ? gora : 0, u.tempo == null ? 1 : u.tempo.f() / 100);
        }
    }
    /** Popis: skrzydła rozkładają się na chwilę. */
    public static boolean popis() { boolean b = false; for (Ubior u : Ubior.WSZYSTKIE) { Stan s = u.stan(); if (s != null) b |= s.zagraj("show", false) || u.gdzie != Ubior.Gdzie.AURA && s.zagraj("open", true); } return b; }

    /** Zdejmuje z postaci to, co zasłaniałoby strój: hełm pod czapką, elytrę i pelerynę pod skrzydłami. Tylko na własnym ekranie. */
    public static void ukryj(AvatarRenderState s) {
        if (MC.player == null || s.id != MC.player.getId()) return;
        if (ma(Moduly.SKRZYDLA) || ma(Moduly.ELYTRA)) {
            s.showCape = false;
            if ((ma(Moduly.ELYTRA) || Moduly.SKRZYDLA_ELYTRA.v) && s.chestEquipment.is(Items.ELYTRA)) s.chestEquipment = ItemStack.EMPTY;
        }
        if (ma(Moduly.CZAPKA) && Moduly.CZAPKA_HELM.v) {
            s.headEquipment = ItemStack.EMPTY;
            s.headItem.clear(); s.wornHeadType = null;
        }
    }
}
