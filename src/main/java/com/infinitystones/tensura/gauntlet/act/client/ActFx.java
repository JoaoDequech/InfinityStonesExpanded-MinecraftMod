package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.client.render.GlowFx;
import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client side of the complete-gauntlet acts: one start message per cast, the animation runs here. Shared drawing helpers
 * (additive glow strips and discs, dark translucent shapes, fake blocks) live here too. Everything draws with vanilla
 * entity/eyes render types so shader packs keep working; alphas stay well away from the 0.1 cutout.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class ActFx {
    static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Additive light: black draws nothing. */
    static RenderType glow() { return RenderType.eyes(WHITE); }
    /** Real translucency: can draw darkness. */
    static RenderType dark() { return RenderType.entityTranslucent(WHITE); }

    /** One running act on this client. */
    abstract static class Fx {
        final int id;
        int age;
        Object level;
        boolean stopping;
        int stopAge;
        Fx(int id) { this.id = id; }
        void stage(ActNet.Msg m) {}
        /** Server asked to end it: fade out instead of popping. */
        void stop() { if (!stopping) { stopping = true; stopAge = age; } }
        /** @return false when finished */
        abstract boolean tick(Minecraft mc, ClientLevel l);
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {}
        float roll(float pt) { return 0F; }
        float fov(float pt) { return 1F; }
        float shake(float pt) { return 0F; }
    }

    private static final Map<Integer, Fx> FX = new LinkedHashMap<>();

    public static void accept(ActNet.Msg m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (m.kind() == ActNet.WARP) { BodyWarp.accept(m); return; }
        Fx f = FX.get(m.id());
        if (m.stage() == ActNet.STOP) { if (f != null) f.stop(); return; }
        if (f != null) { f.stage(m); return; }
        if (m.stage() != 0) return;
        f = switch (m.kind()) {
            case ActNet.CLAP -> new ClapFx(m);
            case ActNet.ECHO -> new EchoFx(m);
            case ActNet.SEAM -> new SeamFx(m);
            case ActNet.TILT -> new TiltFx(m);
            case ActNet.FOLIO -> new FolioFx(m);
            case ActNet.THREAD -> new ThreadFx(m);
            case ActNet.GLOBE -> new GlobeFx(m);
            case ActNet.ASTRAL -> new AstralFx(m);
            default -> null;
        };
        if (f == null) return;
        f.level = mc.level;
        FX.put(m.id(), f);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { FX.clear(); BodyWarp.clear(); AstralFx.BY_OWNER.clear(); com.infinitystones.tensura.skill.ability.extra.soul.AstralState.CLIENT.clear(); }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) return;
        BodyWarp.tick(mc.level);
        if (FX.isEmpty()) return;
        ClientLevel l = mc.level;
        Iterator<Fx> it = FX.values().iterator();
        while (it.hasNext()) {
            Fx f = it.next();
            boolean keep;
            try { keep = f.level == l && f.tick(mc, l); }
            catch (Exception ex) { InfinityStones.LOGGER.error("[act] client effect failed", ex); keep = false; }
            f.age++;
            if (!keep) it.remove();
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || FX.isEmpty()) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float time = (mc.level.getGameTime() % 100000L + pt) / 20F;
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        for (Fx f : FX.values()) {
            if (f.level != mc.level) continue;
            try { f.render(ps, buf, pt, cam, time); }
            catch (Exception ex) { InfinityStones.LOGGER.error("[act] client render failed", ex); f.stop(); }
        }
        buf.endBatch();
        ps.popPose();
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (FX.isEmpty()) return;
        float pt = (float) e.getPartialTick(), roll = 0F, shake = 0F;
        for (Fx f : FX.values()) { roll += f.roll(pt); shake = Math.max(shake, f.shake(pt)); }
        if (roll != 0F) e.setRoll(e.getRoll() + roll);
        if (shake > 0.01F) {
            float t = (Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime()) + pt;
            e.setYaw(e.getYaw() + Mth.sin(t * 2.7F) * shake * 1.4F);
            e.setPitch(e.getPitch() + Mth.cos(t * 3.3F) * shake);
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (FX.isEmpty()) return;
        float pt = (float) e.getPartialTick(), k = 1F;
        for (Fx f : FX.values()) k *= f.fov(pt);
        if (k != 1F) e.setFOV(e.getFOV() * Mth.clamp(k, 0.6F, 1.5F));
    }

    // ------------------------------------------------------------------ shared helpers

    static float density() {
        ParticleStatus s = Minecraft.getInstance().options.particles().get();
        return s == ParticleStatus.MINIMAL ? 0.3F : s == ParticleStatus.DECREASED ? 0.6F : 1F;
    }

    static @Nullable Entity entity(ClientLevel l, int id) { return id < 0 ? null : l.getEntity(id); }

    /** Where the caster's gauntlet hand is (right side of the chest, a little forward), for any viewer. */
    static Vec3 hand(Entity owner, float pt, double forward) {
        Vec3 eye = owner.getEyePosition(pt);
        Vec3 look = owner.getViewVector(pt);
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        return eye.add(look.scale(forward)).add(right.scale(0.28)).add(0, -0.42, 0);
    }

    static void vert(VertexConsumer vc, Matrix4f m, double x, double y, double z, int rgb, float a) {
        vc.addVertex(m, (float) x, (float) y, (float) z).setColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Mth.clamp((int) (a * 255), 0, 255))
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(GlowFx.FULL).setNormal(0, 1, 0);
    }

    /** Additive vertex: brightness instead of alpha. */
    static void glowVert(VertexConsumer vc, Matrix4f m, double x, double y, double z, int rgb, float k) {
        k = Mth.clamp(k, 0F, 1F);
        vc.addVertex(m, (float) x, (float) y, (float) z).setColor((int) (((rgb >> 16) & 255) * k), (int) (((rgb >> 8) & 255) * k), (int) ((rgb & 255) * k), 255)
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(GlowFx.FULL).setNormal(0, 1, 0);
    }

    /** Quad drawn from both sides. */
    static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float ka, float kb, float kc, float kd, boolean additive) {
        Vec3[] p = {a, b, c, d}; float[] k = {ka, kb, kc, kd};
        for (int i = 0; i < 4; i++) put(vc, m, p[i], rgb, k[i], additive);
        for (int i = 3; i >= 0; i--) put(vc, m, p[i], rgb, k[i], additive);
    }

    private static void put(VertexConsumer vc, Matrix4f m, Vec3 p, int rgb, float k, boolean additive) {
        if (additive) glowVert(vc, m, p.x, p.y, p.z, rgb, k); else vert(vc, m, p.x, p.y, p.z, rgb, k);
    }

    /** A strip from a to b that always faces the camera. ka/kb: strength at each end. */
    static void beam(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, double width, int rgb, float ka, float kb, Vec3 cam, boolean additive) {
        Vec3 dir = b.subtract(a);
        Vec3 mid = a.add(b).scale(0.5);
        Vec3 side = dir.cross(cam.subtract(mid));
        double len = side.length();
        if (len < 1e-6) return;
        side = side.scale(width * 0.5 / len);
        quad(vc, m, a.subtract(side), a.add(side), b.add(side), b.subtract(side), rgb, ka, ka, kb, kb, additive);
    }

    /** A disc that faces the camera (centre bright, rim soft when additive). */
    static void disc(VertexConsumer vc, Matrix4f m, Vec3 c, double r, int rgb, float k, float rimK, Vec3 cam, int segs, boolean additive) {
        Vec3 n = cam.subtract(c).normalize();
        Vec3 u = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 s = u.cross(n).normalize(), t = n.cross(s);
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs;
            Vec3 p0 = c.add(s.scale(Math.cos(a0) * r)).add(t.scale(Math.sin(a0) * r));
            Vec3 p1 = c.add(s.scale(Math.cos(a1) * r)).add(t.scale(Math.sin(a1) * r));
            quad(vc, m, c, c, p1, p0, rgb, k, k, rimK, rimK, additive);
        }
    }

    /** A flat ring in the plane through c with normal n. */
    static void ring(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 n, double r0, double r1, float spin, int rgb, float k0, float k1, int segs, boolean additive) {
        n = n.normalize();
        Vec3 u = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 s = u.cross(n).normalize(), t = n.cross(s);
        for (int i = 0; i < segs; i++) {
            double a0 = spin + Math.PI * 2 * i / segs, a1 = spin + Math.PI * 2 * (i + 1) / segs;
            Vec3 d0 = s.scale(Math.cos(a0)).add(t.scale(Math.sin(a0))), d1 = s.scale(Math.cos(a1)).add(t.scale(Math.sin(a1)));
            float wob = 0.75F + 0.25F * Mth.sin((float) (a0 * 3 + spin * 2));
            quad(vc, m, c.add(d0.scale(r0)), c.add(d1.scale(r0)), c.add(d1.scale(r1)), c.add(d0.scale(r1)), rgb, k0 * wob, k0 * wob, k1, k1, additive);
        }
    }

    /** A real block model drawn anywhere (fake debris, miniatures). */
    static void block(PoseStack ps, MultiBufferSource buf, BlockState state, Vec3 at, float scale, float rx, float ry, float rz, int light) {
        if (state.isAir() || state.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) return;
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(ry));
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(rx));
        ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(rz));
        ps.scale(scale, scale, scale);
        ps.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, ps, buf, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    static float ease(float x) { x = Mth.clamp(x, 0F, 1F); return x * x * (3 - 2 * x); }

    private ActFx() {}
}
