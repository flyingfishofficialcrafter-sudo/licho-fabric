package pl.licho.powtorki;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Skąd patrzymy na powtórkę: z oczu gracza, zza niego, z wolnej kamery albo po ścieżce z ujęć. */
public final class Kamera {
    static final int OCZY = 0, ZA = 1, WOLNA = 2, SCIEZKA = 3;
    private static final Minecraft MC = Minecraft.getInstance();
    private final Powtorka p;
    int tryb, cel = -1;
    public double x, y, z; public float yaw, pitch; float fov = 70, szybkosc = 1, dal = 4.5f;
    private double vx, vy, vz;

    Kamera(Powtorka p) { this.p = p; }

    Entity cel() { Entity e = cel < 0 || MC.level == null ? null : MC.level.getEntity(cel); return e == null ? MC.player : e; }
    boolean wlasny() { return cel() == MC.player; }
    void zmien(int t) {
        if (t == WOLNA && tryb == OCZY && cel() != null) { Entity e = cel(); yaw = e.getYRot(); pitch = e.getXRot(); Vec3 v = e.getEyePosition().subtract(Vec3.directionFromRotation(pitch, yaw).scale(3)); x = v.x; y = v.y + .4; z = v.z; }
        if (t == ZA && tryb == OCZY && cel() != null) { yaw = cel().getYRot(); pitch = 14; }
        if (t == OCZY) fov = 70;
        tryb = t; vx = vy = vz = 0; odswiez();
    }
    private void odswiez() {
        MC.options.setCameraType(tryb == OCZY ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
        Entity e = tryb == OCZY ? cel() : MC.player; if (e != null && MC.getCameraEntity() != e) MC.setCameraEntity(e);
    }
    /** Kolejny gracz w pobliżu, a po ostatnim znowu Ty. */
    void nastepny() {
        if (MC.level == null) return; List<AbstractClientPlayer> l = MC.level.players(); int i = Math.max(0, l.indexOf(cel()));
        for (int k = 1; k <= l.size(); k++) { AbstractClientPlayer g = l.get((i + k) % l.size()); if (!g.isSpectator()) { cel = g == MC.player ? -1 : g.getId(); break; } }
        if (tryb > ZA) zmien(ZA); else odswiez();
    }
    void obrot(double dx, double dy) { if (tryb != ZA && tryb != WOLNA) return; float s = .22f * Math.min(1, fov / 70); yaw += (float) dx * s; pitch = Mth.clamp(pitch + (float) dy * s, -90, 90); }
    void kolko(double d) {
        if (tryb == ZA) dal = Mth.clamp(dal * (float) Math.pow(.88, d), 1, 40);
        else if (tryb == WOLNA) szybkosc = Mth.clamp(szybkosc * (float) Math.pow(1.25, d), .1f, 12);
    }
    private static boolean k(int k) { return InputConstants.isKeyDown(MC.getWindow(), k); }
    /** Ruch w prawdziwym czasie, także gdy powtórka stoi albo zwalnia. */
    void ruch(double dt) {
        if (tryb == OCZY) { odswiez(); return; }
        if (k(GLFW.GLFW_KEY_Z)) fov = Math.max(10, fov - (float) dt * 35); if (k(GLFW.GLFW_KEY_X)) fov = Math.min(110, fov + (float) dt * 35);
        if (tryb != WOLNA) return;
        double p = (k(GLFW.GLFW_KEY_W) ? 1 : 0) - (k(GLFW.GLFW_KEY_S) ? 1 : 0), b = (k(GLFW.GLFW_KEY_A) ? 1 : 0) - (k(GLFW.GLFW_KEY_D) ? 1 : 0), g = (k(GLFW.GLFW_KEY_E) ? 1 : 0) - (k(GLFW.GLFW_KEY_Q) ? 1 : 0), v = 9 * szybkosc * (k(GLFW.GLFW_KEY_LEFT_SHIFT) ? 3 : 1), a = 1 - Math.exp(-dt * 7);
        Vec3 w = Vec3.directionFromRotation(pitch, yaw).scale(p).add(Vec3.directionFromRotation(0, yaw - 90).scale(b)).add(0, g, 0); if (w.lengthSqr() > 1) w = w.normalize();
        vx += (w.x * v - vx) * a; vy += (w.y * v - vy) * a; vz += (w.z * v - vz) * a; x += vx * dt; y += vy * dt; z += vz * dt;
    }
    /** Ustawia miejsce kamery na tę klatkę. Zwraca false, gdy ma patrzeć gra, czyli z oczu. */
    boolean ustaw(float f) {
        if (tryb == OCZY || MC.player == null) return false;
        if (tryb == ZA) {
            Entity e = cel(); Vec3 s = e.getPosition(f).add(0, e.getEyeHeight() * .92, 0), v = s.subtract(Vec3.directionFromRotation(pitch, yaw).scale(dal)); x = v.x; y = v.y; z = v.z;
        } else if (tryb == SCIEZKA) sciezka(p.widac());
        return true;
    }

    // ------------------------------------------------------------------ ujęcia
    void dodaj() {
        Opis.Ujecie u = new Opis.Ujecie(); if (tryb == OCZY) { Vec3 v = cel().getEyePosition(); x = v.x; y = v.y; z = v.z; yaw = cel().getYRot(); pitch = cel().getXRot(); }
        u.t = (int) p.widac(); u.x = x; u.y = y; u.z = z; u.yaw = yaw; u.pitch = pitch; u.fov = fov; u.tempo = p.predkosc;
        p.opis.ujecia.removeIf(a -> Math.abs(a.t - u.t) < 40); p.opis.ujecia.add(u); p.opis.ujecia.sort((a, b) -> a.t - b.t); p.opis.zapisz();
    }
    private int przed(double t) { List<Opis.Ujecie> l = p.opis.ujecia; int i = 0; while (i < l.size() - 2 && l.get(i + 1).t <= t) i++; return i; }
    float tempo(double t) {
        List<Opis.Ujecie> l = p.opis.ujecia; if (l.isEmpty()) return 1; if (l.size() == 1) return l.get(0).tempo;
        int i = przed(t); float u = Mth.clamp((float) ((t - l.get(i).t) / Math.max(1, l.get(i + 1).t - l.get(i).t)), 0, 1); return Mth.lerp(u * u * (3 - 2 * u), l.get(i).tempo, l.get(i + 1).tempo);
    }
    private static double krzywa(double a, double b, double c, double d, double ta, double tb, double tc, double td, double t) {
        double h = tc - tb, u = Mth.clamp((t - tb) / h, 0, 1), m0 = (c - a) / Math.max(1, tc - ta) * h, m1 = (d - b) / Math.max(1, td - tb) * h, u2 = u * u, u3 = u2 * u;
        return (2 * u3 - 3 * u2 + 1) * b + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * c + (u3 - u2) * m1;
    }
    private void sciezka(double t) {
        List<Opis.Ujecie> l = p.opis.ujecia; if (l.isEmpty()) return;
        if (l.size() == 1) { Opis.Ujecie u = l.get(0); x = u.x; y = u.y; z = u.z; yaw = u.yaw; pitch = u.pitch; fov = u.fov; return; }
        int i = przed(t); Opis.Ujecie a = l.get(Math.max(0, i - 1)), b = l.get(i), c = l.get(i + 1), d = l.get(Math.min(l.size() - 1, i + 2));
        x = krzywa(a.x, b.x, c.x, d.x, a.t, b.t, c.t, d.t, t); y = krzywa(a.y, b.y, c.y, d.y, a.t, b.t, c.t, d.t, t); z = krzywa(a.z, b.z, c.z, d.z, a.t, b.t, c.t, d.t, t);
        double ya = b.yaw + Mth.wrapDegrees(a.yaw - b.yaw), yc = b.yaw + Mth.wrapDegrees(c.yaw - b.yaw), yd = yc + Mth.wrapDegrees(d.yaw - (float) yc);
        yaw = (float) krzywa(ya, b.yaw, yc, yd, a.t, b.t, c.t, d.t, t); pitch = Mth.clamp((float) krzywa(a.pitch, b.pitch, c.pitch, d.pitch, a.t, b.t, c.t, d.t, t), -90, 90); fov = (float) krzywa(a.fov, b.fov, c.fov, d.fov, a.t, b.t, c.t, d.t, t);
    }
}
