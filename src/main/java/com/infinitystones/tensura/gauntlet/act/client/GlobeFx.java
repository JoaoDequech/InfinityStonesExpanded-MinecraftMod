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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The snow globe: the scooped piece of world flies into the caster's hand, shrinking block by block, and sits inside a
 * glass sphere on a gilded base, turning slowly with snow drifting around it. Shaking rattles it; releasing throws the
 * blocks back out, growing, to where they will land.
 */
final class GlobeFx extends ActFx.Fx {
    private static final int N = 9, GRAB = 20, PLACE = 20, SHAKE = 15, FLAKES = 36;
    private static final double R = 0.3;
    private static final int GLASS = 0xDDEBFF, GOLD = 0xC99A3A, WOOD = 0x3A2418, SOUL = 0xFF4B5C;

    private final int owner, mobs;
    private final BlockState[] blocks = new BlockState[N * N * N];
    private final Vec3 from;
    private Vec3 dest;
    private int shakeAt = -100, releaseAt = -1;
    private Vec3 lastGlobe;

    GlobeFx(ActNet.Msg m) {
        super(m.id());
        owner = m.owner();
        mobs = (int) m.f();
        from = new Vec3(m.x(), m.y(), m.z());
        int[] d = m.data();
        for (int i = 0; i < blocks.length; i++) blocks[i] = Block.stateById(i < d.length ? d[i] : 0);
    }

    @Override void stage(ActNet.Msg m) {
        if (m.stage() == 1) shakeAt = age;
        if (m.stage() == 2) { releaseAt = age; dest = new Vec3(m.x(), m.y(), m.z()); }
    }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        if (age < GRAB && age % 2 == 0) {
            for (int i = 0; i < 6 * ActFx.density(); i++) {
                double x = from.x + l.random.nextDouble() * N, y = from.y + l.random.nextDouble() * N, z = from.z + l.random.nextDouble() * N;
                l.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0, 0.02, 0);
            }
        }
        if (releaseAt >= 0 && age > releaseAt + PLACE + 2) return false;
        if (stopping) return age - stopAge < 3;
        return age < 1200 + PLACE + 40;
    }

    private Vec3 globe(ClientLevel l, float pt) {
        Entity o = ActFx.entity(l, owner);
        if (o == null) return lastGlobe != null ? lastGlobe : from;
        Vec3 g = ActFx.hand(o, pt, 0.72).add(0, 0.1, 0);
        float st = age + pt - shakeAt;
        if (st >= 0 && st < SHAKE) {
            float k = 1 - st / SHAKE;
            g = g.add(Mth.sin(st * 2.6F) * 0.07 * k, Math.abs(Mth.sin(st * 1.9F)) * 0.05 * k, Mth.cos(st * 2.2F) * 0.05 * k);
        }
        lastGlobe = g;
        return g;
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return;
        float t = age + pt;
        Vec3 g = globe(l, pt);
        double cell = 2 * R * 0.78 / N;
        float spin = t * 1.2F;
        float st = t - shakeAt;
        float rattle = st >= 0 && st < SHAKE ? Mth.sin(st * 2.2F) * 18F * (1 - st / SHAKE) : 0F;
        float grab = ActFx.ease(t / GRAB);
        float out = releaseAt >= 0 ? ActFx.ease((t - releaseAt) / PLACE) : 0F;
        int light = LevelRenderer.getLightColor(l, BlockPos.containing(g));
        double cs = Math.cos(Math.toRadians(spin)), sn = Math.sin(Math.toRadians(spin));

        // the blocks: world -> globe on grab, globe -> landing spot on release
        int drawn = 0;
        for (int y = 0; y < N; y++) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            BlockState s = blocks[(y * N + z) * N + x];
            if (s.isAir() || drawn > 520) continue;
            drawn++;
            double lx = (x + 0.5 - N / 2.0) * cell, ly = (y + 0.5 - N / 2.0) * cell, lz = (z + 0.5 - N / 2.0) * cell;
            Vec3 inGlobe = g.add(lx * cs - lz * sn, ly - R * 0.12, lx * sn + lz * cs);
            Vec3 p; float sc; float rot = spin;
            float stagger = y / (float) N * 0.35F;
            if (releaseAt >= 0) {
                float k = Mth.clamp((out - stagger * (1 - out)), 0F, 1F);
                Vec3 world = dest.add(x + 0.5, y + 0.5, z + 0.5);
                p = inGlobe.lerp(world, k).add(0, Mth.sin(k * Mth.PI) * 2.5, 0);
                sc = (float) Mth.lerp(k, cell, 1.0);
                rot = spin * (1 - k);
            } else {
                float k = Mth.clamp((grab - stagger) / (1 - stagger), 0F, 1F);
                Vec3 world = from.add(x + 0.5, y + 0.5, z + 0.5);
                p = world.lerp(inGlobe, k).add(0, Mth.sin(k * Mth.PI) * 1.5, 0);
                sc = (float) Mth.lerp(k, 1.0, cell);
                rot = spin * k;
            }
            ActFx.block(ps, buf, s, p, sc, rattle * 0.5F, rot, rattle, light);
        }
        if (grab < 0.6F || out > 0.4F) return;
        float shell = ActFx.ease((grab - 0.6F) / 0.4F) * (1F - ActFx.ease(out / 0.4F));
        Matrix4f m = ps.last().pose();

        // snow and the creatures inside (little red sparks bouncing)
        VertexConsumer gl = buf.getBuffer(ActFx.glow());
        float stir = st >= 0 && st < SHAKE * 3 ? 3F * (1 - st / (SHAKE * 3)) : 0F;
        for (int i = 0; i < FLAKES; i++) {
            double a = i * 2.399 + t * (0.05 + stir * 0.2), rr = R * 0.75 * ((i * 37 % 100) / 100.0);
            double y = ((i * 53 % 100) / 100.0 * 2 - 1) * R * 0.75 - ((t * 0.004 * (1 + stir * 6) + i * 0.13) % 1.0) * 0.1;
            ActFx.disc(gl, m, g.add(Math.cos(a) * rr, y, Math.sin(a) * rr), 0.008, 0xFFFFFF, 0.9F * shell, 0.2F * shell, cam, 6, true);
        }
        for (int i = 0; i < mobs; i++) {
            double a = i * 1.7 + t * 0.07, hop = Math.abs(Mth.sin(t * 0.3F + i)) * 0.05 + stir * 0.02;
            ActFx.disc(gl, m, g.add(Math.cos(a) * R * 0.35, -R * 0.25 + hop, Math.sin(a) * R * 0.35), 0.012, SOUL, shell, 0F, cam, 6, true);
        }
        // glass: rim light and a highlight
        ActFx.ring(gl, m, g, cam.subtract(g), R * 0.86, R, 0, GLASS, 0F, 0.55F * shell, 32, true);
        Vec3 toCam = cam.subtract(g).normalize();
        Vec3 sideV = toCam.cross(new Vec3(0, 1, 0)).normalize();
        ActFx.disc(gl, m, g.add(sideV.scale(-R * 0.4)).add(0, R * 0.45, 0).add(toCam.scale(R * 0.8)), R * 0.14, 0xFFFFFF, 0.8F * shell, 0F, cam, 10, true);
        buf.endBatch(ActFx.glow());
        VertexConsumer d = buf.getBuffer(ActFx.dark());
        ActFx.disc(d, m, g, R, GLASS, 0.14F * shell, 0.3F * shell, cam, 32, false);
        // gilded base
        Vec3 base = g.add(0, -R * 0.92, 0);
        ActFx.ring(d, m, base, new Vec3(0, 1, 0), 0, R * 0.78, 0, WOOD, shell, shell, 24, false);
        ActFx.ring(d, m, base.add(0, -0.06, 0), new Vec3(0, 1, 0), 0, R * 0.9, 0, WOOD, shell, shell, 24, false);
        ActFx.ring(d, m, base.add(0, 0.004, 0), new Vec3(0, 1, 0), R * 0.66, R * 0.8, 0, GOLD, shell, shell, 24, false);
        for (int i = 0; i < 16; i++) {
            double a0 = Math.PI * 2 * i / 16, a1 = Math.PI * 2 * (i + 1) / 16;
            Vec3 p0 = base.add(Math.cos(a0) * R * 0.9, -0.06, Math.sin(a0) * R * 0.9), p1 = base.add(Math.cos(a1) * R * 0.9, -0.06, Math.sin(a1) * R * 0.9);
            ActFx.quad(d, m, p0, p1, p1.add(0, 0.066, 0).subtract(p1.subtract(base).scale(0.13)), p0.add(0, 0.066, 0).subtract(p0.subtract(base).scale(0.13)), i % 2 == 0 ? GOLD : WOOD, shell, shell, shell, shell, false);
        }
        buf.endBatch(ActFx.dark());
    }
}
