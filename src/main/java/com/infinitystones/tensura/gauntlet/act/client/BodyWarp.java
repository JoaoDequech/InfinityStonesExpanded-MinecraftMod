package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Bends how a creature is drawn (never its hitbox): flattened to paper, stretched toward a singularity, dangling on a
 * string. Pushed in RenderLivingEvent.Pre (lowest priority, only when nobody cancelled) and popped in Post.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class BodyWarp {
    public static final int FLAT = 1, STRETCH = 2, DANGLE = 3;

    private static final class W {
        int mode; long until, start; double px, py, pz; float k;
    }

    private static final Map<Integer, W> MAP = new HashMap<>();
    private static final Set<Integer> PUSHED = new HashSet<>();

    /** Server list: stage = mode, f = ticks, data = entity ids. */
    static void accept(ActNet.Msg m) {
        for (int id : m.data()) set(id, m.stage(), (int) m.f(), new Vec3(m.x(), m.y(), m.z()), 1F);
    }

    static void set(int entity, int mode, int ticks, Vec3 p, float k) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        W w = MAP.get(entity);
        if (w == null || w.mode != mode) { w = new W(); w.start = now; MAP.put(entity, w); }
        w.mode = mode; w.until = now + ticks; w.px = p.x; w.py = p.y; w.pz = p.z; w.k = k;
    }

    static void clear() { MAP.clear(); PUSHED.clear(); }

    static void tick(ClientLevel l) {
        if (MAP.isEmpty()) return;
        long now = l.getGameTime();
        MAP.values().removeIf(w -> now > w.until + 8);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pre(RenderLivingEvent.Pre<?, ?> e) {
        if (MAP.isEmpty()) return;
        LivingEntity ent = e.getEntity();
        W w = MAP.get(ent.getId());
        if (w == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick();
        float now = mc.level.getGameTime() + pt;
        float in = Mth.clamp((now - w.start) / 6F, 0F, 1F);
        float out = Mth.clamp((w.until + 8 - now) / 8F, 0F, 1F);
        float k = w.k * ActFx.ease(Math.min(in, out));
        if (k <= 0.001F) return;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        PUSHED.add(ent.getId());
        float h = ent.getBbHeight();
        switch (w.mode) {
            case FLAT -> {
                float yaw = 180F - Mth.rotLerp(pt, ent.yBodyRotO, ent.yBodyRot);
                ps.mulPose(Axis.YP.rotationDegrees(yaw));
                ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(now * 0.35F + ent.getId()) * 6F * k));
                ps.scale(1F + 0.15F * k, 1F, Mth.lerp(k, 1F, 0.07F));
                ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            }
            case STRETCH -> {
                Vec3 c = ent.getPosition(pt).add(0, h * 0.5, 0);
                Vec3 d = new Vec3(w.px, w.py, w.pz).subtract(c);
                if (d.lengthSqr() < 1e-4) break;
                d = d.normalize();
                Quaternionf q = new Quaternionf().rotationTo(0F, 1F, 0F, (float) d.x, (float) d.y, (float) d.z);
                ps.translate(0, h * 0.5, 0);
                ps.mulPose(q);
                ps.scale(1F - 0.55F * k, 1F + 2.2F * k, 1F - 0.55F * k);
                ps.mulPose(new Quaternionf(q).conjugate());
                ps.translate(0, -h * 0.5, 0);
            }
            case DANGLE -> {
                ps.translate(0, 0.35F * k, 0);
                ps.translate(0, h, 0);
                ps.mulPose(Axis.XP.rotationDegrees(Mth.sin(now * 0.31F + ent.getId()) * 14F * k));
                ps.mulPose(Axis.ZP.rotationDegrees(Mth.cos(now * 0.23F + ent.getId() * 2) * 11F * k));
                ps.translate(0, -h, 0);
            }
            default -> {}
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void post(RenderLivingEvent.Post<?, ?> e) {
        if (PUSHED.remove(e.getEntity().getId())) e.getPoseStack().popPose();
    }

    private BodyWarp() {}
}
