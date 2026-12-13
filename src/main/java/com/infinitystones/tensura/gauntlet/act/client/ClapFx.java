package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The singularity: born between the fingers, thrown, then a black pinpoint with a photon ring and a spinning accretion
 * disc; light streaks and torn-up ground spiral into it, creatures stretch toward it, then it bursts white.
 */
final class ClapFx extends ActFx.Fx {
    private static final int CHARGE = 30, TRAVEL = 8, PULL = 36, COLLAPSE = CHARGE + TRAVEL + PULL, END = COLLAPSE + 22;
    private static final int POWER = 0xB24DFF, SPACE = 0x2F6BFF, HOT = 0xFFE7C2, WHITE = 0xFFFFFF;

    private final int owner;
    private final Vec3 target;
    private final float r;
    private Vec3 from;

    private static final class Debris {
        BlockState state; Vec3 start; double a0, r0; int delay; float sx, sy, sz;
    }
    private final List<Debris> debris = new ArrayList<>();

    ClapFx(ActNet.Msg m) {
        super(m.id());
        owner = m.owner();
        target = new Vec3(m.x(), m.y(), m.z());
        r = m.f();
    }

    private Vec3 core(ClientLevel l, float t, float pt) {
        Entity o = ActFx.entity(l, owner);
        Vec3 hand = o != null ? ActFx.hand(o, pt, 0.95) : (from != null ? from : target);
        if (t < CHARGE) return hand;
        if (from == null) from = hand;
        if (t < CHARGE + TRAVEL) {
            float k = ActFx.ease((t - CHARGE) / TRAVEL);
            return from.lerp(target, k).add(0, Mth.sin(k * Mth.PI) * 1.5, 0);
        }
        return target;
    }

    private float size(float t) {
        if (t < CHARGE) return 0.04F + 0.24F * ActFx.ease(t / CHARGE);
        if (t < CHARGE + TRAVEL) return 0.28F;
        if (t < COLLAPSE) return 0.28F + 1.25F * ActFx.ease((t - CHARGE - TRAVEL) / PULL);
        return Math.max(0F, 1.53F * (1F - (t - COLLAPSE) / 3F));
    }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        int t = age;
        RandomSource rnd = l.random;
        if (t == CHARGE + TRAVEL) seedDebris(l, rnd);
        if (t >= CHARGE + TRAVEL && t < COLLAPSE) {
            float dens = ActFx.density();
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(r))) {
                if (e.getId() == owner) continue;
                double d = e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(target);
                if (d < r) BodyWarp.set(e.getId(), BodyWarp.STRETCH, 4, target, (float) Math.min(1, 1.25 * (1 - d / r)));
            }
            for (int i = 0; i < 10 * dens; i++) {
                Vec3 dir = new Vec3(rnd.nextGaussian(), rnd.nextGaussian() * 0.6, rnd.nextGaussian()).normalize();
                Vec3 p = target.add(dir.scale(4 + rnd.nextDouble() * (r - 4)));
                Vec3 v = target.subtract(p).scale(0.09);
                l.addAlwaysVisibleParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.PORTAL, p.x, p.y, p.z, v.x, v.y, v.z);
            }
        }
        if (t < CHARGE && t % 2 == 0) {
            Entity o = ActFx.entity(l, owner);
            if (o != null) {
                Vec3 h = ActFx.hand(o, 1F, 0.95);
                for (int i = 0; i < 3; i++) {
                    Vec3 p = h.add(rnd.nextGaussian() * 0.5, rnd.nextGaussian() * 0.5, rnd.nextGaussian() * 0.5);
                    Vec3 v = h.subtract(p).scale(0.18);
                    l.addParticle(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, v.x, v.y, v.z);
                }
            }
        }
        if (t == COLLAPSE) {
            for (int i = 0; i < 60 * ActFx.density(); i++) {
                Vec3 v = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize().scale(0.6 + rnd.nextDouble() * 1.2);
                l.addAlwaysVisibleParticle(ParticleTypes.FIREWORK, target.x, target.y, target.z, v.x, v.y, v.z);
            }
        }
        return t < END && !(stopping && age - stopAge > 10);
    }

    private void seedDebris(ClientLevel l, RandomSource rnd) {
        int n = (int) (110 * ActFx.density());
        for (int i = 0; i < n * 3 && debris.size() < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, rr = 3 + Math.sqrt(rnd.nextDouble()) * (r - 3);
            int x = Mth.floor(target.x + Math.cos(a) * rr), z = Mth.floor(target.z + Math.sin(a) * rr);
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            int y = com.infinitystones.tensura.client.ClientGround.top(l, x, z, target.y, (int) r);
            if (y == com.infinitystones.tensura.client.ClientGround.NONE) continue;
            BlockState s = l.getBlockState(new BlockPos(x, y, z));
            if (s.isAir()) continue;
            Debris d = new Debris();
            d.state = s; d.start = new Vec3(x + 0.5, y + 0.6, z + 0.5); d.a0 = a; d.r0 = rr;
            d.delay = (int) ((1 - rr / r) * 4 + rnd.nextInt(14));
            d.sx = rnd.nextFloat() * 30 - 15; d.sy = rnd.nextFloat() * 30 - 15; d.sz = rnd.nextFloat() * 30 - 15;
            debris.add(d);
        }
    }

    @Override float fov(float pt) {
        float t = age + pt;
        if (!near(pt, r * 1.6)) return 1F;
        if (t >= CHARGE + TRAVEL && t < COLLAPSE) return 1F - 0.07F * ActFx.ease((t - CHARGE - TRAVEL) / PULL);
        if (t >= COLLAPSE && t < COLLAPSE + 14) return 1F + 0.16F * (1F - (t - COLLAPSE) / 14F);
        return 1F;
    }

    @Override float shake(float pt) {
        float t = age + pt;
        if (!near(pt, 48)) return 0F;
        if (t >= CHARGE + TRAVEL && t < COLLAPSE) return 0.25F * ActFx.ease((t - CHARGE - TRAVEL) / PULL);
        if (t >= COLLAPSE && t < COLLAPSE + 16) return 2.2F * (1F - (t - COLLAPSE) / 16F);
        return 0F;
    }

    private boolean near(float pt, double range) {
        Entity cam = Minecraft.getInstance().getCameraEntity();
        return cam != null && cam.getPosition(pt).distanceToSqr(target) < range * range;
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return;
        float t = age + pt;
        float fade = stopping ? Math.max(0F, 1F - (age - stopAge + pt) / 10F) : 1F;
        Vec3 c = core(l, t, pt);
        float s = size(t) * fade;
        Matrix4f m = ps.last().pose();

        // torn ground spiralling in
        if (!debris.isEmpty() && t < COLLAPSE + 1) {
            float pull = t - CHARGE - TRAVEL;
            for (Debris d : debris) {
                float k = ActFx.ease((pull - d.delay) / (PULL - d.delay));
                if (k >= 0.98F) continue;
                double rr = d.r0 * (1 - k), a = d.a0 + k * k * 7;
                Vec3 p = new Vec3(target.x + Math.cos(a) * rr, Mth.lerp(k, d.start.y, target.y) + Mth.sin(k * Mth.PI) * 3, target.z + Math.sin(a) * rr);
                float sc = 0.55F * (1 - k) + 0.06F;
                int light = LevelRenderer.getLightColor(l, BlockPos.containing(p));
                ActFx.block(ps, buf, d.state, p, sc, d.sx * t, d.sy * t, d.sz * t, light);
            }
        }

        if (t < COLLAPSE + 3 && s > 0.005F) {
            VertexConsumer g = buf.getBuffer(ActFx.glow());
            // light streaks spiralling into the core (the lensing read)
            int streaks = t < CHARGE + TRAVEL ? 8 : 26;
            for (int i = 0; i < streaks; i++) {
                double a = i * 2.399 + time * (1.4 + (i % 5) * 0.2);
                double ph = (time * 0.9 + i * 0.137) % 1.0;
                double r0 = s * (7 - 5.5 * ph), r1 = Math.max(s * 1.05, r0 - s * 1.6);
                Vec3 axis = new Vec3(Math.cos(i * 1.7), Math.sin(i * 0.9) * 0.6, Math.sin(i * 1.7)).normalize();
                Vec3 side = axis.cross(new Vec3(0, 1, 0.2)).normalize();
                Vec3 p0 = c.add(axis.scale(Math.cos(a) * r0)).add(side.scale(Math.sin(a) * r0));
                Vec3 p1 = c.add(axis.scale(Math.cos(a + 0.5) * r1)).add(side.scale(Math.sin(a + 0.5) * r1));
                ActFx.beam(g, m, p0, p1, 0.035 + s * 0.03, i % 2 == 0 ? HOT : POWER, 0F, (float) (0.9 * ph) * fade, cam, true);
            }
            // accretion disc, tilted and spinning: hot inside, Space blue at the rim
            Vec3 tilt = new Vec3(0.28, 1, 0.16);
            ActFx.ring(g, m, c, tilt, s * 1.35, s * 2.3, time * 2.2F, HOT, 0.95F * fade, 0.55F * fade, 48, true);
            ActFx.ring(g, m, c, tilt, s * 2.3, s * 3.6, time * 1.5F, POWER, 0.55F * fade, 0F, 48, true);
            ActFx.ring(g, m, c, tilt, s * 3.0, s * 4.8, -time * 0.8F, SPACE, 0.35F * fade, 0F, 40, true);
            // photon ring facing the viewer
            ActFx.ring(g, m, c, cam.subtract(c), s * 1.02, s * 1.22, time, WHITE, 1F * fade, 0.1F * fade, 40, true);
            ActFx.disc(g, m, c, s * 2.4, POWER, 0.35F * fade, 0F, cam, 28, true);
            buf.endBatch(ActFx.glow());
            // the black itself, on top of its own glow
            VertexConsumer d = buf.getBuffer(ActFx.dark());
            ActFx.disc(d, m, c, s, 0x000000, 1F * fade, 1F * fade, cam, 32, false);
            ActFx.disc(d, m, c, s * 1.12, 0x000000, 0.6F * fade, 0F, cam, 32, false);
            buf.endBatch(ActFx.dark());
        }

        // the burst: white sphere and a shock ring racing out
        if (t >= COLLAPSE && t < END) {
            float k = (t - COLLAPSE) / (END - COLLAPSE);
            VertexConsumer g = buf.getBuffer(ActFx.glow());
            float flash = (1F - k) * (1F - k);
            ActFx.disc(g, m, target, 1 + r * 0.9 * ActFx.ease(k * 2.2F), WHITE, 1F * flash * fade, 0F, cam, 40, true);
            ActFx.disc(g, m, target, 2 + 3 * k, HOT, 1F * flash * fade, 0.2F * flash, cam, 28, true);
            double ringR = r * 1.3 * ActFx.ease(k * 1.4F);
            ActFx.ring(g, m, target.add(0, -0.6, 0), new Vec3(0, 1, 0), ringR * 0.86, ringR, 0, POWER, 0F, 0.9F * (1 - k) * fade, 64, true);
            ActFx.ring(g, m, target.add(0, -0.6, 0), new Vec3(0, 1, 0), ringR, ringR * 1.05, 0, WHITE, 0.9F * (1 - k) * fade, 0F, 64, true);
            buf.endBatch(ActFx.glow());
        }
    }
}
