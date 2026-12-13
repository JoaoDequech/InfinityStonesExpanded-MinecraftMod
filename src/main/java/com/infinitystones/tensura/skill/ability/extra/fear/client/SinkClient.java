package com.infinitystones.tensura.skill.ability.extra.fear.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.ability.extra.fx.FxRT;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Sinking into the shadow, the 3D half (user 11/12), seen by everyone near: the ground under the victim turns into a
 * pool of black oil with slow glossy ripples, shadow tendrils climb out of it and wind up the body, and the body is
 * dragged down through the floor (the ground itself hides what has gone under). The victim's own screen is FearHud.arrival.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class SinkClient {
    private record Sink(int start, int life, Vec3 at, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim) {}
    private static final Map<Integer, Sink> ACTIVE = new HashMap<>();
    private static int ticks;
    private static final int TENDRILS = 7, SEG = 14, RIM = 40;

    private static int preview;

    /** Lab only: plays both halves on the local player without leaving (no second player needed). */
    public static void preview(boolean world) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        start(mc.player.getId(), 96);
        if (!world) { FearState.victim = true; FearState.enter.set(96); preview = 96; }
    }

    /** Called from the effect packet: entity id, length in ticks. */
    public static void start(int entity, int life) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entity);
        if (e == null) return;
        ACTIVE.put(entity, new Sink(ticks, Math.max(20, life), e.position(), mc.level.dimension()));
        mc.level.playLocalSound(e.getX(), e.getY(), e.getZ(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1F, 0.5F, false);
    }

    /** 0..1 progress of the sink of this entity, or -1. */
    private static float progress(int id, float pt) {
        Sink s = ACTIVE.get(id);
        Minecraft mc = Minecraft.getInstance();
        // once gone (or already in the realm) the body is drawn normally again
        if (s == null || ticks - s.start > s.life || mc.level == null || mc.level.dimension() != s.dim) return -1F;
        return Mth.clamp((ticks - s.start + pt) / s.life, 0F, 1F);
    }

    /** How deep the body has gone: held still while the tendrils take hold, then pulled under, faster and faster. */
    private static float depth(float p) {
        float k = Mth.clamp((p - 0.28F) / 0.66F, 0, 1);
        return 2.4F * k * k * k;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        ticks++;
        if (preview > 0 && --preview == 0) { FearState.victim = false; FearState.enter.clear(); }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ACTIVE.isEmpty()) return;
        ACTIVE.entrySet().removeIf(en -> ticks - en.getValue().start > en.getValue().life + 30);
        for (Map.Entry<Integer, Sink> en : ACTIVE.entrySet()) {
            Sink s = en.getValue();
            int age = ticks - s.start;
            if (age > s.life || mc.level.dimension() != s.dim) continue;
            var r = mc.level.random;
            float rad = pool(age / (float) s.life);
            // thick bubbles bursting on the oil, a wet sound now and then
            if (age % 2 == 0) { // small dark bubbles, not big ink squares
                double a = r.nextDouble() * Mth.TWO_PI, d = r.nextDouble() * rad;
                mc.level.addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.05F, 0.02F, 0.08F), 0.6F),
                        s.at.x + Math.cos(a) * d, s.at.y + 0.08, s.at.z + Math.sin(a) * d, 0, 0.03, 0);
            }
            if (age % 9 == 0) mc.level.addParticle(ParticleTypes.SCULK_SOUL, s.at.x, s.at.y + 0.3, s.at.z, 0, 0.04, 0);
            if (age % 13 == 4) mc.level.playLocalSound(s.at.x, s.at.y, s.at.z, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.9F, 0.45F, false);
        }
    }

    private static float pool(float p) { return 1.9F * FearGfx.easeOutCubic(Mth.clamp(p / 0.25F, 0, 1)); }

    // ------------------------------------------------------------------ the body going under

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void bodyPre(RenderPlayerEvent.Pre e) {
        float p = progress(e.getEntity().getId(), e.getPartialTick());
        if (p < 0) return;
        e.getPoseStack().pushPose();
        e.getPoseStack().translate(0, -depth(p), 0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void bodyPost(RenderPlayerEvent.Post e) {
        if (progress(e.getEntity().getId(), e.getPartialTick()) >= 0) e.getPoseStack().popPose();
    }

    // ------------------------------------------------------------------ pool and tendrils

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(true);
        Camera cam = e.getCamera();
        Vec3 cp = cam.getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cp.x, -cp.y, -cp.z);
        Matrix4f m = ps.last().pose();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(FxRT.CORE);
        float t = ticks + pt;
        for (Map.Entry<Integer, Sink> en : ACTIVE.entrySet()) {
            Sink s = en.getValue();
            if (mc.level.dimension() != s.dim) continue;
            float p = Mth.clamp((ticks - s.start + pt) / s.life, 0F, 1.2F);
            float fade = p > 1F ? 1F - (p - 1F) / 0.2F : 1F; // the pool drains away after the body is gone
            Entity body = mc.level.getEntity(en.getKey());
            Vec3 c = s.at;
            float h = body == null ? 1.8F : body.getBbHeight();
            drawPool(vc, m, c, pool(Math.min(p, 1F)), t, fade);
            // the victim's own first-person camera sits inside the tendrils: they would cut across the screen as flat black bars
            if (body != cam.getEntity() || cam.isDetached()) drawTendrils(vc, m, cp, c, Math.min(p, 1F), h, t, fade);
        }
        buf.endBatch(FxRT.CORE);
        ps.popPose();
    }

    private static void drawPool(VertexConsumer vc, Matrix4f m, Vec3 c, float rad, float t, float fade) {
        if (rad <= 0.02F) return;
        float y = (float) c.y + 0.015F;
        // the body of the pool: almost opaque black, the rim breathing like something alive
        for (int i = 0; i < RIM; i++) {
            float a0 = i * Mth.TWO_PI / RIM, a1 = (i + 1) * Mth.TWO_PI / RIM;
            float r0 = rad * (1F + 0.09F * Mth.sin(a0 * 5 + t * 0.09F) + 0.05F * Mth.sin(a0 * 11 - t * 0.13F));
            float r1 = rad * (1F + 0.09F * Mth.sin(a1 * 5 + t * 0.09F) + 0.05F * Mth.sin(a1 * 11 - t * 0.13F));
            int core = argb(0.96F * fade, 0x030106), edge = argb(0.7F * fade, 0x07040C);
            quad(vc, m, (float) c.x, y, (float) c.z, core, (float) c.x, y, (float) c.z, core,
                    (float) c.x + Mth.cos(a1) * r1, y, (float) c.z + Mth.sin(a1) * r1, edge,
                    (float) c.x + Mth.cos(a0) * r0, y, (float) c.z + Mth.sin(a0) * r0, edge);
        }
        // glossy ripples: thin cold rings running outward, a violet sheen under them
        for (int k = 0; k < 3; k++) {
            float ph = ((t * 0.018F) + k / 3F) % 1F;
            float rr = rad * (0.15F + 0.8F * ph), w = 0.05F;
            float al = 0.35F * (1F - ph) * fade;
            ring(vc, m, c, y + 0.004F, rr, w, argb(al, 0x8C7FA8));
            ring(vc, m, c, y + 0.003F, rr + w, w * 2, argb(al * 0.6F, 0x2A1838));
        }
    }

    private static void drawTendrils(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, float p, float bodyH, float t, float fade) {
        float grow = FearGfx.easeOutCubic(Mth.clamp((p - 0.08F) / 0.3F, 0, 1)); // they climb, then hold on while it sinks
        if (grow <= 0F) return;
        float sink = depth(p);
        for (int i = 0; i < TENDRILS; i++) {
            float base = i * Mth.TWO_PI / TENDRILS + FearGfx.hash(i, 3) * 0.6F;
            float top = (0.55F + 0.55F * FearGfx.hash(i, 5)) * bodyH * grow; // some reach the chest, some the head
            float twist = (FearGfx.hash(i, 7) > 0.5F ? 1F : -1F) * (1.4F + FearGfx.hash(i, 8));
            Vec3 prev = null;
            float prevW = 0;
            for (int sIdx = 0; sIdx <= SEG; sIdx++) {
                float u = sIdx / (float) SEG;
                float hgt = top * u - sink * u; // the grip goes down with the body
                float a = base + twist * u * 1.6F + Mth.sin(t * 0.08F + i * 1.7F + u * 4F) * 0.25F;
                float r = Mth.lerp(u, 1.0F + 0.25F * FearGfx.hash(i, 9), 0.36F) * (1F - 0.15F * Mth.sin(t * 0.12F + i));
                Vec3 pt = new Vec3(c.x + Mth.cos(a) * r, c.y + Math.max(0, hgt) + 0.02, c.z + Mth.sin(a) * r);
                float w = 0.26F * (1F - u * 0.8F);
                if (prev != null) ribbon(vc, m, cam, prev, pt, prevW, w, argb(0.95F * fade, 0x040208), argb(0.8F * fade, 0x120A1C));
                prev = pt; prevW = w;
            }
        }
    }

    // ------------------------------------------------------------------ geometry

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, float wa, float wb, int ca, int cb) {
        Vec3 dir = b.subtract(a);
        Vec3 side = dir.cross(a.subtract(cam)).normalize();
        if (side.lengthSqr() < 1e-6) return;
        Vec3 sa = side.scale(wa * 0.5), sb = side.scale(wb * 0.5);
        quad(vc, m, (float) (a.x - sa.x), (float) (a.y - sa.y), (float) (a.z - sa.z), ca,
                (float) (a.x + sa.x), (float) (a.y + sa.y), (float) (a.z + sa.z), ca,
                (float) (b.x + sb.x), (float) (b.y + sb.y), (float) (b.z + sb.z), cb,
                (float) (b.x - sb.x), (float) (b.y - sb.y), (float) (b.z - sb.z), cb);
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Vec3 c, float y, float r, float w, int col) {
        for (int i = 0; i < RIM; i++) {
            float a0 = i * Mth.TWO_PI / RIM, a1 = (i + 1) * Mth.TWO_PI / RIM;
            quad(vc, m, (float) c.x + Mth.cos(a0) * r, y, (float) c.z + Mth.sin(a0) * r, col,
                    (float) c.x + Mth.cos(a1) * r, y, (float) c.z + Mth.sin(a1) * r, col,
                    (float) c.x + Mth.cos(a1) * (r + w), y, (float) c.z + Mth.sin(a1) * (r + w), col,
                    (float) c.x + Mth.cos(a0) * (r + w), y, (float) c.z + Mth.sin(a0) * (r + w), col);
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, int c0, float x1, float y1, float z1, int c1,
                             float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3) {
        vc.addVertex(m, x0, y0, z0).setColor(c0);
        vc.addVertex(m, x1, y1, z1).setColor(c1);
        vc.addVertex(m, x2, y2, z2).setColor(c2);
        vc.addVertex(m, x3, y3, z3).setColor(c3);
    }

    private static int argb(float a, int rgb) { return FearGfx.argb(a, rgb); }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { ACTIVE.clear(); }

    private SinkClient() {}
}
