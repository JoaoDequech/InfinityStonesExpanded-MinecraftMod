package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import org.joml.Matrix4f;

/**
 * Six shadows of the caster, one per stone colour, standing in an arc behind them and walking a few ticks late, like an
 * echo. Each is the caster's own model drawn again in one flat dark tint with two glowing eyes. On a repeat hit the
 * clone lunges at the target and swings.
 */
final class EchoFx extends ActFx.Fx {
    private static final int CLONES = 6, HIST = 40, RISE = 16, LUNGE = 9;
    private static final double[] ANGLE = {-150, 150, -120, 120, -95, 95};

    private final int owner, life;
    private final double[] hx = new double[HIST], hy = new double[HIST], hz = new double[HIST];
    private final float[] hBody = new float[HIST], hHead = new float[HIST], hPitch = new float[HIST], hAttack = new float[HIST];
    private int recorded;
    private final int[] lungeAt = new int[CLONES], lungeTarget = new int[CLONES];
    private final Vec3[] lungeTo = new Vec3[CLONES];

    /** Set while a clone draws, so its name tag stays hidden. */
    private static boolean drawing;

    EchoFx(ActNet.Msg m) {
        super(m.id());
        owner = m.owner();
        life = (int) m.f();
        java.util.Arrays.fill(lungeAt, -100);
    }

    @Override void stage(ActNet.Msg m) {
        if (m.stage() != 1 || m.data().length < 2) return;
        int c = Mth.clamp(m.data()[0], 0, CLONES - 1);
        lungeAt[c] = age;
        lungeTarget[c] = m.data()[1];
        lungeTo[c] = new Vec3(m.x(), m.y(), m.z());
    }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        Entity o = ActFx.entity(l, owner);
        if (!(o instanceof LivingEntity le)) return age < 5;
        int i = recorded % HIST;
        hx[i] = le.getX(); hy[i] = le.getY(); hz[i] = le.getZ();
        hBody[i] = le.yBodyRot; hHead[i] = le.yHeadRot; hPitch[i] = le.getXRot(); hAttack[i] = le.attackAnim;
        recorded++;
        float dens = ActFx.density();
        if (age % 3 == 0) for (int c = 0; c < CLONES; c++) {
            if (l.random.nextFloat() > 0.5F * dens) continue;
            Vec3 p = slot(c, 1F);
            if (p != null) l.addParticle(ParticleTypes.SMOKE, p.x + l.random.nextGaussian() * 0.25, p.y + 0.1, p.z + l.random.nextGaussian() * 0.25, 0, 0.02, 0);
        }
        if (stopping) return age - stopAge < 20;
        return age < life + 20;
    }

    private int snap(int c) {
        int back = (c + 1) * 3;
        int idx = recorded - 1 - Math.min(back, recorded - 1);
        return Math.floorMod(idx, HIST);
    }

    /** Where clone c stands (null before the first sample). */
    private Vec3 slot(int c, float pt) {
        if (recorded == 0) return null;
        int s = snap(c);
        double yaw = Math.toRadians(hBody[s] + ANGLE[c]);
        double rad = 2.0 + (c / 2) * 0.55;
        return new Vec3(hx[s] - Math.sin(yaw) * rad, hy[s], hz[s] + Math.cos(yaw) * rad);
    }

    private float fade(float t) {
        float in = Mth.clamp(t / RISE, 0F, 1F);
        float end = stopping ? stopAge + 20 : life + 20;
        float out = Mth.clamp((end - t) / 20F, 0F, 1F);
        return Math.min(in, out);
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || recorded == 0) return;
        if (!(ActFx.entity(l, owner) instanceof LivingEntity o)) return;
        float t = age + pt;
        float fade = fade(t);
        if (fade <= 0.02F) return;
        EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
        float body = o.yBodyRot, bodyO = o.yBodyRotO, head = o.yHeadRot, headO = o.yHeadRotO, pitch = o.getXRot(), pitchO = o.xRotO;
        float att = o.attackAnim, attO = o.oAttackAnim;
        try {
            drawing = true;
            for (int c = 0; c < CLONES; c++) {
                Vec3 p = slot(c, pt);
                if (p == null) continue;
                int s = snap(c);
                float yaw = hBody[s], hyaw = hHead[s], swing = hAttack[s];
                float lt = t - lungeAt[c];
                if (lt >= 0 && lt < LUNGE && lungeTo[c] != null) {
                    Entity tg = ActFx.entity(l, lungeTarget[c]);
                    Vec3 to = tg != null ? tg.getPosition(pt) : lungeTo[c];
                    Vec3 dir = to.subtract(p);
                    Vec3 stop = dir.lengthSqr() > 1 ? to.subtract(dir.normalize().scale(0.9)) : p;
                    float k = Mth.sin(lt / LUNGE * Mth.PI);
                    p = p.lerp(stop, k);
                    yaw = hyaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F;
                    swing = Mth.clamp(lt / (LUNGE * 0.6F), 0F, 1F);
                }
                float rise = ActFx.ease(Mth.clamp((t - c * 2) / RISE, 0F, 1F));
                p = p.add(0, -1.9 * (1 - rise), 0);
                o.yBodyRot = o.yBodyRotO = yaw;
                o.yHeadRot = o.yHeadRotO = hyaw;
                o.setXRot(hPitch[s]); o.xRotO = hPitch[s];
                o.attackAnim = o.oAttackAnim = swing;
                int rgb = Stone.values()[c].color();
                int dark = ((((rgb >> 16) & 255) * 45 / 100) << 16) | ((((rgb >> 8) & 255) * 45 / 100) << 8) | ((rgb & 255) * 45 / 100);
                d.render(o, p.x, p.y, p.z, yaw, 1F, ps, new TintBuffer(buf, dark, 0.7F * fade), LightTexture.FULL_BRIGHT);
            }
        } catch (Exception ex) {
            InfinityStones.LOGGER.error("[act] shadow clone draw failed", ex);
            stop();
        } finally {
            drawing = false;
            o.yBodyRot = body; o.yBodyRotO = bodyO; o.yHeadRot = head; o.yHeadRotO = headO;
            o.setXRot(pitch); o.xRotO = pitchO; o.attackAnim = att; o.oAttackAnim = attO;
        }
        // glowing eyes and a stone-coloured pool under each shadow
        VertexConsumer g = buf.getBuffer(ActFx.glow());
        Matrix4f m = ps.last().pose();
        for (int c = 0; c < CLONES; c++) {
            Vec3 p = slot(c, pt);
            if (p == null) continue;
            int s = snap(c);
            int rgb = Stone.values()[c].color();
            float rise = ActFx.ease(Mth.clamp((t - c * 2) / RISE, 0F, 1F));
            ActFx.ring(g, m, p.add(0, 0.05, 0), new Vec3(0, 1, 0), 0, 0.85 + 0.15 * Mth.sin(time * 4 + c), 0, rgb, 0.5F * fade, 0F, 20, true);
            if (rise < 0.95F || lungeActive(c, t)) continue;
            double yaw = Math.toRadians(hHead[s]);
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
            Vec3 eye = p.add(0, 1.53, 0).add(fwd.scale(0.27));
            float blink = (Mth.sin(time * 0.9F + c * 1.3F) > 0.97F) ? 0.1F : 1F;
            ActFx.disc(g, m, eye.add(side.scale(0.11)), 0.055, 0xFFFFFF, fade * blink, 0F, cam, 10, true);
            ActFx.disc(g, m, eye.subtract(side.scale(0.11)), 0.055, 0xFFFFFF, fade * blink, 0F, cam, 10, true);
            ActFx.disc(g, m, eye, 0.22, rgb, 0.35F * fade * blink, 0F, cam, 14, true);
        }
        buf.endBatch(ActFx.glow());
    }

    private boolean lungeActive(int c, float t) { float lt = t - lungeAt[c]; return lt >= 0 && lt < LUNGE; }

    @EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
    static final class Tags {
        @SubscribeEvent
        public static void tag(RenderNameTagEvent e) { if (drawing) e.setCanRender(TriState.FALSE); }
    }
}
