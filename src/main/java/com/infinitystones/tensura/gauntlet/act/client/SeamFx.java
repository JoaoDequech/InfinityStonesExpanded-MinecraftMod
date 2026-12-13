package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The zipper in the air: a closed seam of interlocking teeth that a glowing slider runs along; behind it the lips part
 * onto the End sky shader (the cosmos behind the world). The lips glitch in split colour, flakes of nothing fall off.
 */
final class SeamFx extends ActFx.Fx {
    private static final int OPEN = 16, CLOSE = 12, SEG = 48;
    private static final double H = 1.75;
    private static final int LIP = 0xFF3A4A, CYAN = 0x38E8FF, TEETH = 0x2A2A33, SHINE = 0xC9CBD6, HOT = 0xFFF1F4;

    private final Vec3 a, b, up = new Vec3(0, 1, 0), along, normal;
    private final int hold, total;
    private int glitchUntil;
    private float glitchShift;

    SeamFx(ActNet.Msg m) {
        super(m.id());
        a = new Vec3(m.x(), m.y(), m.z());
        b = new Vec3(m.dx(), m.dy(), m.dz());
        hold = (int) m.f();
        total = OPEN + hold + CLOSE;
        along = b.subtract(a).normalize();
        normal = along.cross(up).normalize();
    }

    /** 0..1: how far along the line the zipper is open. */
    private float open(float t) {
        if (t < OPEN) return ActFx.ease(t / OPEN);
        if (t < OPEN + hold) return 1F;
        return 1F - ActFx.ease((t - OPEN - hold) / CLOSE);
    }

    /** Half height of the gap at u (pinched right behind the slider). */
    private double gap(double u, float o, float t) {
        if (u >= o) return 0;
        double body = Math.pow(Math.sin(Math.PI * u), 0.65) * H;
        double pinch = Mth.clamp((o - u) / 0.14, 0, 1);
        double breathe = 1 + 0.06 * Math.sin(t * 0.25 + u * 9);
        return body * pinch * breathe;
    }

    private Vec3 at(double u) { return a.add(b.subtract(a).scale(u)); }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        RandomSource r = l.random;
        float o = open(age);
        if (r.nextInt(14) == 0) { glitchUntil = age + 2 + r.nextInt(3); glitchShift = (r.nextFloat() - 0.5F) * 0.3F; }
        float dens = ActFx.density();
        for (int i = 0; i < 4 * dens; i++) {
            double u = r.nextDouble() * o;
            double h = gap(u, o, age);
            if (h < 0.2) continue;
            Vec3 p = at(u).add(up.scale((r.nextBoolean() ? 1 : -1) * h));
            l.addParticle(r.nextBoolean() ? new DustParticleOptions(new Vector3f(0.02F, 0.02F, 0.03F), 1.1F)
                    : new DustParticleOptions(new Vector3f(1F, 0.95F, 0.97F), 0.7F), p.x, p.y, p.z, 0, -0.03, 0);
            if (i == 0 && r.nextInt(3) == 0) {
                Vec3 q = at(u).add(normal.scale((r.nextDouble() - 0.5) * 6)).add(0, (r.nextDouble() - 0.5) * 3, 0);
                Vec3 v = at(u).subtract(q).scale(0.12);
                l.addParticle(ParticleTypes.REVERSE_PORTAL, q.x, q.y, q.z, v.x, v.y, v.z);
            }
        }
        return age < total + 4 && !(stopping && age - stopAge > 6);
    }

    @Override float fov(float pt) {
        Entity cam = Minecraft.getInstance().getCameraEntity();
        if (cam == null) return 1F;
        double d = cam.getPosition(pt).distanceTo(at(0.5));
        return d < 12 ? 1F - 0.03F * open(age + pt) * (float) (1 - d / 12) : 1F;
    }

    @Override float shake(float pt) {
        float t = age + pt - OPEN - hold - CLOSE;
        if (t < -2 || t > 8) return 0F;
        Entity cam = Minecraft.getInstance().getCameraEntity();
        return cam != null && cam.getPosition(pt).distanceTo(at(0.5)) < 24 ? 1.2F * (1 - Math.max(0, t) / 8F) : 0F;
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        float t = age + pt;
        float o = open(t);
        float fade = Mth.clamp((total + 4 - t) / 4F, 0F, 1F) * Mth.clamp(t / 3F, 0F, 1F);
        if (fade <= 0.01F) return;
        Matrix4f m = ps.last().pose();

        // 1) the cosmos inside the gap
        if (o > 0.01F) {
            VertexConsumer v = buf.getBuffer(RenderType.endPortal());
            for (int i = 0; i < SEG; i++) {
                double u0 = (double) i / SEG, u1 = (double) (i + 1) / SEG;
                if (u0 >= o) break;
                double h0 = gap(u0, o, t), h1 = gap(Math.min(u1, o), o, t);
                if (h0 < 0.01 && h1 < 0.01) continue;
                Vec3 p0 = at(u0), p1 = at(Math.min(u1, o));
                Vec3 q0 = p0.subtract(0, h0, 0), q1 = p1.subtract(0, h1, 0), r1 = p1.add(0, h1, 0), r0 = p0.add(0, h0, 0);
                portal(v, m, q0, q1, r1, r0);
                portal(v, m, r0, r1, q1, q0);
            }
            buf.endBatch(RenderType.endPortal());
        }

        // 2) lips: split colour when glitching, white hot core
        boolean glitch = age < glitchUntil;
        VertexConsumer g = buf.getBuffer(ActFx.glow());
        for (int i = 0; i < SEG; i++) {
            double u0 = (double) i / SEG, u1 = (double) (i + 1) / SEG;
            if (u0 >= o) break;
            u1 = Math.min(u1, o);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 p0 = at(u0).add(0, side * gap(u0, o, t), 0), p1 = at(u1).add(0, side * gap(u1, o, t), 0);
                if (glitch) {
                    Vec3 s = along.scale(glitchShift);
                    ActFx.beam(g, m, p0.add(s), p1.add(s), 0.09, LIP, fade, fade, cam, true);
                    ActFx.beam(g, m, p0.subtract(s), p1.subtract(s), 0.09, CYAN, fade, fade, cam, true);
                } else ActFx.beam(g, m, p0, p1, 0.28, LIP, 0.45F * fade, 0.45F * fade, cam, true);
                ActFx.beam(g, m, p0, p1, 0.06, HOT, fade, fade, cam, true);
            }
        }
        // slider flare
        Vec3 slider = at(o);
        if (o > 0.02F && o < 0.995F) {
            ActFx.disc(g, m, slider, 0.55 + 0.1 * Mth.sin(time * 18), HOT, 0.9F * fade, 0F, cam, 18, true);
            ActFx.disc(g, m, slider, 1.5, LIP, 0.35F * fade, 0F, cam, 18, true);
        }
        buf.endBatch(ActFx.glow());

        // 3) metal teeth: interlocked on the closed part, lining each lip on the open part
        VertexConsumer d = buf.getBuffer(ActFx.dark());
        int n = (int) (b.distanceTo(a) / 0.22);
        for (int i = 0; i <= n; i++) {
            double u = (double) i / n;
            double h = gap(u, o, t);
            boolean top = (i & 1) == 0;
            Vec3 base = at(u).add(0, (top ? 1 : -1) * h, 0);
            double ty = h > 0.02 ? (top ? 0.16 : -0.16) : (top ? 0.09 : -0.09);
            Vec3 tip = base.add(0, -ty, 0);
            tooth(d, m, base.add(0, ty, 0), tip, 0.085, TEETH, 0.95F * fade);
            tooth(d, m, base.add(0, ty * 0.4, 0), tip, 0.03, SHINE, 0.8F * fade);
        }
        // the pull tab hanging off the slider
        if (o > 0.02F && o < 0.995F) {
            float swing = Mth.sin(time * 6) * 0.25F;
            Vec3 tab = slider.add(normal.scale(0.06)).add(0, -0.15, 0);
            Vec3 tabEnd = tab.add(along.scale(-swing * 0.5)).add(0, -0.6, 0);
            tooth(d, m, tab, tabEnd, 0.22, TEETH, fade);
            tooth(d, m, tab.add(0, -0.08, 0), tabEnd.add(0, 0.08, 0), 0.08, SHINE, 0.9F * fade);
        }
        buf.endBatch(ActFx.dark());
    }

    /** Position-only vertices (the End portal shader paints the sky). */
    private static void portal(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        v.addVertex(m, (float) a.x, (float) a.y, (float) a.z);
        v.addVertex(m, (float) b.x, (float) b.y, (float) b.z);
        v.addVertex(m, (float) c.x, (float) c.y, (float) c.z);
        v.addVertex(m, (float) d.x, (float) d.y, (float) d.z);
    }

    /** A small flat bar in the seam's plane, seen from both sides. */
    private void tooth(VertexConsumer vc, Matrix4f m, Vec3 from, Vec3 to, double w, int rgb, float k) {
        Vec3 s = along.scale(w * 0.5);
        Vec3 off = normal.scale(0.01);
        ActFx.quad(vc, m, from.subtract(s).add(off), from.add(s).add(off), to.add(s).add(off), to.subtract(s).add(off), rgb, k, k, k, k, false);
        ActFx.quad(vc, m, from.subtract(s).subtract(off), from.add(s).subtract(off), to.add(s).subtract(off), to.subtract(s).subtract(off), rgb, k, k, k, k, false);
    }
}
