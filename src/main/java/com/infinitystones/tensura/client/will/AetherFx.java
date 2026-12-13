package com.infinitystones.tensura.client.will;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Matter Manipulation look (user 10/12: no runes, cinematic and its own): the Reality Stone as in the films, flowing
 * crimson streamers that wrap what is held, plus a soft camera-facing glow. Procedural, position+colour quads for the
 * additive GLOW render type (a triangle is a quad with two equal corners). World coordinates, like the rest of WillClient.
 */
public final class AetherFx {
    private static final float R = 1F, G = 0.16F, B = 0.24F;

    private static Vec3 cam() { return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); }

    /** Soft round glow facing the camera: bright centre fading to nothing at the rim. */
    public static void flare(VertexConsumer vc, Matrix4f m, Vec3 c, double radius, float alpha) {
        if (alpha <= 0.01F || radius <= 0) return;
        Vec3 view = c.subtract(cam());
        if (view.lengthSqr() < 1e-6) return;
        Vec3 f = view.normalize();
        Vec3 s = f.cross(new Vec3(0, 1, 0));
        if (s.lengthSqr() < 1e-4) s = f.cross(new Vec3(1, 0, 0));
        s = s.normalize();
        Vec3 u = s.cross(f).normalize();
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3 e0 = c.add(s.scale(Math.cos(a0) * radius)).add(u.scale(Math.sin(a0) * radius));
            Vec3 e1 = c.add(s.scale(Math.cos(a1) * radius)).add(u.scale(Math.sin(a1) * radius));
            v(vc, m, c, alpha); v(vc, m, c, alpha); v(vc, m, e1, 0F); v(vc, m, e0, 0F);
        }
    }

    /**
     * Streamers spiralling around {@code c}: {@code count} ribbons, each a helix that is born thin, swells and tapers,
     * drifting along its own tilted axis so the bundle never looks like a ring. {@code spread} scales the radius
     * (1 = wrap the body, below 1 = pulled in).
     */
    public static void streamers(VertexConsumer vc, Matrix4f m, Vec3 c, double size, float time, int count, float speed, double spread, float alpha) {
        if (alpha <= 0.01F) return;
        Vec3 cam = cam();
        int segs = 18;
        for (int k = 0; k < count; k++) {
            double phase = k * Math.PI * 2 / count;
            // each streamer leans a little differently, and the lean slowly wanders
            double tilt = 0.45 * Math.sin(phase * 1.7 + time * 0.31);
            Vec3 axis = new Vec3(Math.sin(tilt) * Math.cos(phase), Math.cos(tilt), Math.sin(tilt) * Math.sin(phase)).normalize();
            Vec3 s = axis.cross(new Vec3(0.3, 0, 1)).normalize();
            Vec3 u = axis.cross(s).normalize();
            double h = size * 1.15, r = size * 0.62 * spread;
            Vec3 prev = null;
            for (int i = 0; i <= segs; i++) {
                double t = (double) i / segs;
                double ang = time * speed + phase + t * Math.PI * 2.6;
                double rr = r * (0.75 + 0.25 * Math.sin(t * Math.PI * 3 + time * 1.3 + phase));
                Vec3 p = c.add(axis.scale((t - 0.5) * h)).add(s.scale(Math.cos(ang) * rr)).add(u.scale(Math.sin(ang) * rr));
                if (prev != null) {
                    double env = Math.sin(Math.PI * (t - 0.5 / segs));
                    float w = (float) (size * 0.045 * (0.25 + env));
                    ribbon(vc, m, prev, p, cam, w * 2.4F, alpha * 0.18F * (float) env);   // soft glow
                    ribbon(vc, m, prev, p, cam, w, alpha * 0.75F * (float) env);          // body
                    ribbon(vc, m, prev, p, cam, w * 0.3F, alpha * (float) env);           // hot core
                }
                prev = p;
            }
        }
    }

    /** Tiny glints drifting outward around a point (deterministic, no particles needed). */
    public static void motes(VertexConsumer vc, Matrix4f m, Vec3 c, double size, float time, int count, float alpha) {
        for (int i = 0; i < count; i++) {
            double seed = i * 12.9898;
            double life = ((time * 0.6 + Math.abs(Math.sin(seed)) * 7) % 1.0);
            double th = seed * 3.1, ph = seed * 1.7 + time * 0.2;
            Vec3 dir = new Vec3(Math.cos(th) * Math.sin(ph), Math.cos(ph), Math.sin(th) * Math.sin(ph));
            Vec3 p = c.add(dir.scale(size * (0.3 + 0.7 * life)));
            flare(vc, m, p, size * 0.035, alpha * (float) Math.sin(Math.PI * life));
        }
    }

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, Vec3 cam, float halfWidth, float alpha) {
        if (alpha <= 0.005F) return;
        Vec3 seg = p1.subtract(p0);
        Vec3 n = seg.cross(cam.subtract(p0.add(seg.scale(0.5))));
        if (n.lengthSqr() < 1e-10) return;
        n = n.normalize().scale(halfWidth);
        v(vc, m, p0.add(n), alpha); v(vc, m, p1.add(n), alpha); v(vc, m, p1.subtract(n), alpha); v(vc, m, p0.subtract(n), alpha);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3 p, float a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(R, G, B, Mth.clamp(a, 0F, 1F));
    }

    private AetherFx() {}
}
