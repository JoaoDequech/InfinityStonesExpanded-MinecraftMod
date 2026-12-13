package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The marionette: a huge control cross floats over the caster, tilting with where they look and swaying like a
 * puppeteer's hand; crimson threads fall from its five tips onto each puppet's head and both hands. They sag and
 * shiver, tug on every dance beat, and snap upward when the show ends.
 */
final class ThreadFx extends ActFx.Fx {
    private static final int HOOK = 20, SNAP = 12;
    private static final int RED = 0xFF2238, HOT = 0xFFC2C8, WOOD = 0x2B1712, GILD = 0xD9A441;

    private final int owner, life;
    private final int[] puppets;

    ThreadFx(ActNet.Msg m) {
        super(m.id());
        owner = m.owner();
        life = (int) m.f();
        puppets = m.data().length > 1 ? java.util.Arrays.copyOfRange(m.data(), 1, m.data().length) : new int[0];
        for (int id : puppets) BodyWarp.set(id, BodyWarp.DANGLE, life, Vec3.ZERO, 0.6F);
    }

    private float end() { return stopping ? stopAge : life; }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        if (age % 4 == 0 && age < end()) for (int id : puppets) {
            if (!(ActFx.entity(l, id) instanceof LivingEntity e) || l.random.nextFloat() > 0.4F * ActFx.density()) continue;
            Vec3 h = e.getEyePosition().add(0, 0.3 + l.random.nextDouble() * 3, 0);
            l.addParticle(new DustParticleOptions(new Vector3f(1F, 0.15F, 0.2F), 0.6F), h.x, h.y, h.z, 0, 0.02, 0);
        }
        return age < end() + SNAP;
    }

    /** Frame of the control cross: centre and its two bar directions. */
    private Vec3[] cross(Entity o, float pt, float time) {
        Vec3 look = o.getViewVector(pt);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        float pitch = o.getViewXRot(pt) * Mth.DEG_TO_RAD;
        float sway = Mth.sin(time * 1.7F) * 0.18F, rock = Mth.cos(time * 1.3F) * 0.12F;
        Vec3 main = flat.scale(Math.cos(pitch * 0.6 + sway)).add(0, -Math.sin(pitch * 0.6 + sway), 0);
        Vec3 bar = side.scale(Math.cos(rock)).add(0, Math.sin(rock), 0);
        Vec3 c = o.getPosition(pt).add(0, 17 + Mth.sin(time * 0.9F) * 0.6, 0).add(flat.scale(2));
        return new Vec3[]{c, main, bar};
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return;
        Entity o = ActFx.entity(l, owner);
        if (o == null) return;
        float t = age + pt;
        float in = ActFx.ease(t / 10F);
        float snap = Mth.clamp((t - end()) / SNAP, 0F, 1F);
        float fade = in * (1F - snap);
        if (fade <= 0.01F) return;
        Vec3[] f = cross(o, pt, time);
        Vec3 c = f[0], main = f[1], bar = f[2];
        Vec3[] tips = {c.add(main.scale(3.2)), c.subtract(main.scale(3.2)), c.add(bar.scale(2.2)), c.subtract(bar.scale(2.2)), c};
        Matrix4f m = ps.last().pose();

        // the wooden cross with gilded caps
        VertexConsumer d = buf.getBuffer(ActFx.dark());
        ActFx.beam(d, m, tips[0], tips[1], 0.45, WOOD, fade, fade, cam, false);
        ActFx.beam(d, m, tips[2], tips[3], 0.4, WOOD, fade, fade, cam, false);
        for (int i = 0; i < 4; i++) ActFx.disc(d, m, tips[i], 0.32, GILD, fade, fade, cam, 12, false);
        buf.endBatch(ActFx.dark());

        VertexConsumer g = buf.getBuffer(ActFx.glow());
        ActFx.beam(g, m, tips[0], tips[1], 1.4, RED, 0.25F * fade, 0.25F * fade, cam, true);
        ActFx.beam(g, m, tips[2], tips[3], 1.2, RED, 0.25F * fade, 0.25F * fade, cam, true);
        for (Vec3 tip : tips) ActFx.disc(g, m, tip, 0.8, RED, 0.6F * fade, 0F, cam, 14, true);

        float drop = ActFx.ease(t / HOOK);
        for (int n = 0; n < puppets.length; n++) {
            if (!(ActFx.entity(l, puppets[n]) instanceof LivingEntity e) || !e.isAlive()) continue;
            Vec3 tip = tips[n % 5];
            float yaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            Vec3 base = e.getPosition(pt);
            double h = e.getBbHeight();
            Vec3[] hooks = {base.add(0, h + 0.05, 0), base.add(0, h * 0.62, 0).add(right.scale(e.getBbWidth() * 0.75)), base.add(0, h * 0.62, 0).subtract(right.scale(e.getBbWidth() * 0.75))};
            float beat = ((age + n * 3) % 16) / 16F;
            float tug = beat < 0.15F ? (1F - beat / 0.15F) : 0F;
            for (int k = 0; k < hooks.length; k++) {
                Vec3 end = hooks[k];
                Vec3 from = tip.add(bar.scale((k - 1) * 0.25));
                if (snap > 0) end = end.lerp(from, ActFx.ease(snap));
                else end = from.lerp(end, drop);
                thread(g, m, from, end, n * 7 + k, time, tug, fade, cam);
            }
        }
        buf.endBatch(ActFx.glow());
    }

    /** A sagging, shivering thread as a few camera-facing segments: thin hot core inside a soft red glow. */
    private static void thread(VertexConsumer g, Matrix4f m, Vec3 a, Vec3 b, int seed, float time, float tug, float fade, Vec3 cam) {
        int seg = 7;
        double len = a.distanceTo(b);
        double sag = (0.06 * len) * (1 - tug * 0.9);
        Vec3 prev = a;
        for (int i = 1; i <= seg; i++) {
            double u = (double) i / seg;
            Vec3 p = a.lerp(b, u).add(0, -Math.sin(u * Math.PI) * sag, 0)
                    .add(Mth.sin(time * 9 + seed + i) * 0.04 * Math.sin(u * Math.PI), 0, Mth.cos(time * 7 + seed * 2 + i) * 0.04 * Math.sin(u * Math.PI));
            ActFx.beam(g, m, prev, p, 0.16, RED, 0.35F * fade, 0.35F * fade, cam, true);
            ActFx.beam(g, m, prev, p, 0.035 + tug * 0.03, HOT, (0.85F + tug * 0.15F) * fade, (0.85F + tug * 0.15F) * fade, cam, true);
            prev = p;
        }
    }
}
