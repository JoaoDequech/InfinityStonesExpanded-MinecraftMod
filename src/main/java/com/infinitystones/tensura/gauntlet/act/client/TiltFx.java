package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The upside-down sky: the view of everyone inside rolls over, chunks of the ground tear off and fall upward, turning,
 * then everything is slammed back down with a ring of dust. Lifted creatures sway as if hanging.
 */
final class TiltFx extends ActFx.Fx {
    private static final int RISE = 24, HOVER = 36, SLAM = RISE + HOVER, END = SLAM + 24;
    private static final double LIFT = 14;
    private static final int SPACE = 0x3D7BFF, POWER = 0xB24DFF, WHITE = 0xEAF1FF;

    private final Vec3 c;
    private final double r;
    private final int[] bodies;

    private static final class Chunk { BlockState s; Vec3 at; float sx, sy, sz, lift; int delay; }
    private final List<Chunk> chunks = new ArrayList<>();

    TiltFx(ActNet.Msg m) {
        super(m.id());
        c = new Vec3(m.x(), m.y(), m.z());
        r = m.f();
        bodies = m.data().length > 1 ? java.util.Arrays.copyOfRange(m.data(), 1, m.data().length) : new int[0];
    }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        RandomSource rnd = l.random;
        if (age == 0) {
            seed(l, rnd);
            for (int id : bodies) BodyWarp.set(id, BodyWarp.DANGLE, SLAM, c, 1F);
        }
        float dens = ActFx.density();
        if (age < RISE && age % 2 == 0) for (Chunk k : chunks) {
            if (k.delay != age || rnd.nextFloat() > dens) continue;
            l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, k.s), k.at.x, k.at.y + 0.5, k.at.z, 0, 0.3, 0);
        }
        if (age == SLAM + 4) {
            for (int i = 0; i < 90 * dens; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, rr = rnd.nextDouble() * r;
                double x = c.x + Math.cos(a) * rr, z = c.z + Math.sin(a) * rr;
                int y = com.infinitystones.tensura.client.ClientGround.top(l, Mth.floor(x), Mth.floor(z), c.y, 8) + 1;
                if (y == com.infinitystones.tensura.client.ClientGround.NONE + 1) continue;
                l.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.2, z, Math.cos(a) * 0.08, 0.02, Math.sin(a) * 0.08);
            }
        }
        return age < END && !(stopping && age - stopAge > 10);
    }

    private void seed(ClientLevel l, RandomSource rnd) {
        int n = (int) (140 * ActFx.density());
        for (int i = 0; i < n * 3 && chunks.size() < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, rr = Math.sqrt(rnd.nextDouble()) * r;
            int x = Mth.floor(c.x + Math.cos(a) * rr), z = Mth.floor(c.z + Math.sin(a) * rr);
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            int y = com.infinitystones.tensura.client.ClientGround.top(l, x, z, c.y, 8);
            if (y == com.infinitystones.tensura.client.ClientGround.NONE) continue;
            BlockState s = l.getBlockState(new BlockPos(x, y, z));
            if (s.isAir()) continue;
            Chunk k = new Chunk();
            k.s = s; k.at = new Vec3(x + 0.5, y + 0.5, z + 0.5);
            k.sx = rnd.nextFloat() * 8 - 4; k.sy = rnd.nextFloat() * 8 - 4; k.sz = rnd.nextFloat() * 8 - 4;
            k.lift = (float) (LIFT * (0.45 + rnd.nextDouble() * 0.6));
            k.delay = (int) (rr / r * 10) + rnd.nextInt(6);
            chunks.add(k);
        }
    }

    private boolean inside(float pt) {
        Entity cam = Minecraft.getInstance().getCameraEntity();
        if (cam == null) return false;
        Vec3 p = cam.getPosition(pt);
        double dx = p.x - c.x, dz = p.z - c.z;
        return dx * dx + dz * dz < (r + 4) * (r + 4);
    }

    @Override float roll(float pt) {
        if (!inside(pt)) return 0F;
        float t = age + pt;
        float k;
        if (t < RISE) k = ActFx.ease(t / RISE);
        else if (t < SLAM) k = 1F;
        else k = 1F - ActFx.ease((t - SLAM) / 9F);
        if (stopping) k *= Math.max(0F, 1F - (age - stopAge + pt) / 8F);
        return 180F * k;
    }

    @Override float shake(float pt) {
        float t = age + pt - SLAM;
        return t >= 0 && t < 14 && inside(pt) ? 1.8F * (1 - t / 14F) : 0F;
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return;
        float t = age + pt;
        // torn ground falling up, turning, then dropped
        for (Chunk k : chunks) {
            float up;
            float lt = t - k.delay;
            if (lt < 0) continue;
            if (t < SLAM) up = k.lift * ActFx.ease(lt / (RISE + 6)) + (t > RISE ? Mth.sin(t * 0.18F + k.sx) * 0.35F : 0);
            else up = k.lift * (1 - Math.min(1F, (t - SLAM) / 7F) * Math.min(1F, (t - SLAM) / 7F));
            if (t > SLAM + 7) continue;
            Vec3 p = k.at.add(0, up, 0);
            float spin = Math.min(lt, SLAM) * 6;
            ActFx.block(ps, buf, k.s, p, 0.92F, k.sx * spin, k.sy * spin + 180 * Math.min(1F, lt / RISE), k.sz * spin, LevelRenderer.getLightColor(l, BlockPos.containing(p)));
        }
        Matrix4f m = ps.last().pose();
        VertexConsumer g = buf.getBuffer(ActFx.glow());
        // the inverted sky: a soft ring hanging overhead that mirrors the ground ring
        float rise = ActFx.ease(t / RISE) * (t < SLAM ? 1F : Math.max(0F, 1F - (t - SLAM) / 6F));
        if (rise > 0.01F) {
            ActFx.ring(g, m, c.add(0, 0.15, 0), new Vec3(0, 1, 0), r * 0.97, r, time * 0.5F, SPACE, 0F, 0.8F * rise, 72, true);
            ActFx.ring(g, m, c.add(0, LIFT + 6, 0), new Vec3(0, 1, 0), r * 0.6, r * 1.05, -time * 0.4F, POWER, 0.0F, 0.35F * rise, 72, true);
            ActFx.ring(g, m, c.add(0, LIFT + 6, 0), new Vec3(0, 1, 0), r * 0.98, r * 1.02, -time * 0.4F, WHITE, 0.6F * rise, 0.6F * rise, 72, true);
        }
        // the slam shock ring
        float st = t - SLAM;
        if (st >= 0 && st < 18) {
            float k = st / 18F;
            double rr = 2 + r * 1.2 * ActFx.ease(k * 1.3F);
            ActFx.ring(g, m, c.add(0, 0.2, 0), new Vec3(0, 1, 0), rr * 0.8, rr, 0, SPACE, 0F, 0.9F * (1 - k), 72, true);
            ActFx.ring(g, m, c.add(0, 0.2, 0), new Vec3(0, 1, 0), rr, rr * 1.04, 0, WHITE, 0.9F * (1 - k), 0F, 72, true);
        }
        buf.endBatch(ActFx.glow());
    }
}
