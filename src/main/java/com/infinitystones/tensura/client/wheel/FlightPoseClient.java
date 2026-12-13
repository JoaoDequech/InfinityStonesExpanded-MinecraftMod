package com.infinitystones.tensura.client.wheel;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.wheel.WheelPayloads;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Super-hero flight pose for Mind flyers (server flag WheelPayloads.FlyPose, same for every viewer). Two blends drive it:
 * {@code on} (in flight at all, ~0.3 s) and {@code thrust} (how fast they move, ~0.6 s). Hovering: upright, leaning up to
 * 30° into the direction of travel, arms loose and slightly out. Flying fast: the body lies along the look direction
 * (pitch + 80°), arms swept back along the sides, legs together and stretched back. Pure client math, no runes.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class FlightPoseClient {
    private record State(float on, float thrust, float speed, long last) {}
    private static final Map<Integer, State> STATE = new HashMap<>();
    private static float savedXRot, savedXRotO, savedWalk, savedWalkO;
    private static boolean pushed;

    /** 0..1 in flight (smoothed), for the limb pose. */
    public static float on(Player p) { State s = STATE.get(p.getId()); return s == null ? 0F : ease(s.on); }
    /** 0..1 how fast they fly (smoothed), for the limb pose. */
    public static float thrust(Player p) { State s = STATE.get(p.getId()); return s == null ? 0F : ease(s.thrust); }

    private static float ease(float b) { return b * b * (3 - 2 * b); }

    @SubscribeEvent
    public static void pre(RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        int id = p.getId();
        boolean flying = WheelPayloads.paladinFlyers.contains(id);
        State st = STATE.get(id);
        if (!flying && st == null) return;
        long now = System.currentTimeMillis();
        float dt = st == null ? 0.016F : Math.min(0.1F, (now - st.last) / 1000F);
        // blocks per tick, from the movement every client already has for every player
        double dx = p.getX() - p.xo, dy = p.getY() - p.yo, dz = p.getZ() - p.zo;
        float raw = (float) Math.sqrt(dx * dx + dy * dy * 0.5 + dz * dz);
        float speed = st == null ? raw : Mth.lerp(Math.min(1F, dt * 6F), st.speed, raw);
        float on = Mth.clamp((st == null ? 0F : st.on) + (flying ? dt : -dt) * 3.5F, 0F, 1F);
        // lying down only from flight speed 4 up (server flag); slower flyers just lean (user 10/12, Palladium style)
        float targetThrust = flying && WheelPayloads.lyingFlyers.contains(id) ? Mth.clamp((speed - 0.25F) / 0.55F, 0F, 1F) : 0F;
        float thrust = st == null ? 0F : st.thrust + Mth.clamp(targetThrust - st.thrust, -dt * 1.8F, dt * 1.8F);
        if (on <= 0F && thrust <= 0F) { STATE.remove(id); return; }
        STATE.put(id, new State(on, thrust, speed, now));

        float pt = e.getPartialTick();
        float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        float pitch = Mth.lerp(pt, p.xRotO, p.getXRot());
        float kOn = ease(on), kT = ease(thrust);
        // hovering lean: how much of the motion goes along the body's facing
        double fx = -Mth.sin(yaw * Mth.DEG_TO_RAD), fz = Mth.cos(yaw * Mth.DEG_TO_RAD);
        float forward = (float) Mth.clamp((dx * fx + dz * fz) / 0.25, -1, 1);
        float hover = 30F * forward;
        float lying = Mth.clamp(80F + pitch, 20F, 160F);
        float angle = Mth.lerp(kT, hover, lying) * kOn;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        pushed = true;
        ps.translate(0, 0.9, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(angle));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(0, -0.9, 0);
        // lying down, the head looks ahead instead of at the ground
        savedXRot = p.getXRot(); savedXRotO = p.xRotO;
        float head = Mth.lerp(kT * kOn, pitch, -60F);
        p.setXRot(head); p.xRotO = head;
        // no walk swing in the air: at flying speed it swung the arms a quarter turn off the lying body
        var walk = (com.infinitystones.tensura.mixin.port.WalkAnimationAccess) p.walkAnimation;
        savedWalk = walk.infinity$speed(); savedWalkO = walk.infinity$speedOld();
        float still = 1F - kOn;
        walk.infinity$setSpeed(savedWalk * still); walk.infinity$setSpeedOld(savedWalkO * still);
    }

    @SubscribeEvent
    public static void post(RenderPlayerEvent.Post e) {
        if (!pushed) return;
        pushed = false;
        e.getPoseStack().popPose();
        e.getEntity().setXRot(savedXRot);
        e.getEntity().xRotO = savedXRotO;
        var walk = (com.infinitystones.tensura.mixin.port.WalkAnimationAccess) e.getEntity().walkAnimation;
        walk.infinity$setSpeed(savedWalk); walk.infinity$setSpeedOld(savedWalkO);
    }

    /** Limbs, called at the end of HumanoidModel.setupAnim (third person). */
    public static boolean limbs(HumanoidModel<?> m, Player p) {
        float kOn = on(p);
        if (kOn <= 0F) return false;
        float kT = thrust(p);
        float t = p.tickCount + net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float flutter = Mth.sin(t * 0.12F) * 3F;
        // arms: hovering = loose and a little out; thrust = swept back along the sides
        float armX = Mth.lerp(kT, 8F, 22F), armZ = Mth.lerp(kT, 12F + flutter, 9F);
        m.rightArm.xRot = Mth.lerp(kOn, m.rightArm.xRot, armX * Mth.DEG_TO_RAD);
        m.leftArm.xRot = Mth.lerp(kOn, m.leftArm.xRot, armX * Mth.DEG_TO_RAD);
        m.rightArm.yRot = Mth.lerp(kOn, m.rightArm.yRot, 0F);
        m.leftArm.yRot = Mth.lerp(kOn, m.leftArm.yRot, 0F);
        m.rightArm.zRot = Mth.lerp(kOn, m.rightArm.zRot, armZ * Mth.DEG_TO_RAD);
        m.leftArm.zRot = Mth.lerp(kOn, m.leftArm.zRot, -armZ * Mth.DEG_TO_RAD);
        // legs: hovering = a slow sway; thrust = together, pointed back
        float sway = Mth.sin(t * 0.1F) * 6F * (1F - kT);
        float legX = Mth.lerp(kT, 4F, 12F);
        m.rightLeg.xRot = Mth.lerp(kOn, m.rightLeg.xRot, (legX + sway) * Mth.DEG_TO_RAD);
        m.leftLeg.xRot = Mth.lerp(kOn, m.leftLeg.xRot, (legX - sway + 6F * (1F - kT)) * Mth.DEG_TO_RAD);
        m.rightLeg.zRot = Mth.lerp(kOn, m.rightLeg.zRot, Mth.lerp(kT, 3F, 1F) * Mth.DEG_TO_RAD);
        m.leftLeg.zRot = Mth.lerp(kOn, m.leftLeg.zRot, -Mth.lerp(kT, 3F, 1F) * Mth.DEG_TO_RAD);
        return true;
    }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut e) { WheelPayloads.paladinFlyers.clear(); WheelPayloads.lyingFlyers.clear(); STATE.clear(); }

    @SubscribeEvent
    public static void respawn(ClientPlayerNetworkEvent.Clone e) { WheelPayloads.paladinFlyers.clear(); WheelPayloads.lyingFlyers.clear(); }

    private FlightPoseClient() {}
}
