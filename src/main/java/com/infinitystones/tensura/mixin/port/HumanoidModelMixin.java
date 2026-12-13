package com.infinitystones.tensura.mixin.port;

import com.infinitystones.tensura.client.port.PortVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Power Stone T-pose (original KubeJS animation "tposeactivation", driven by the 0..8 t-pose timer that runs while an
 * explosion ability is on): arms out and forward, legs apart, eased with easeOutBack. Third person only.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void infinity$tpose(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        infinity$castGesture((HumanoidModel<?>) (Object) this, (Player) entity, yaw, pitch);
        infinity$bodyPose((HumanoidModel<?>) (Object) this, (Player) entity, yaw, pitch);
        infinity$snapPose((HumanoidModel<?>) (Object) this, (Player) entity);
        com.infinitystones.tensura.client.wheel.FlightPoseClient.limbs((HumanoidModel<?>) (Object) this, (Player) entity);
        com.infinitystones.tensura.client.render.ResetFx.pose((HumanoidModel<?>) (Object) this, (Player) entity);
        float t = PortVisuals.tpose(entity, mc.getTimer().getGameTimeDeltaPartialTick(false));
        if (t <= 0F) return;
        float c1 = 1.70158F, c3 = c1 + 1F, x = t - 1F;
        float a = 1F + c3 * x * x * x + c1 * x * x;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        pose(m.rightArm, a, -45F, 0F, 50F, -4F, 3F, 1F);
        pose(m.leftArm, a, -45F, 0F, -50F, 4F, 3F, 1F);
        pose(m.leftLeg, a, -10F, -45F, 0F, m.leftLeg.x, m.leftLeg.y, m.leftLeg.z);
        pose(m.rightLeg, a, -10F, 45F, 0F, m.rightLeg.x, m.rightLeg.y, m.rightLeg.z);
    }

    /**
     * Cast gesture while a power pulse runs (GauntletFx): the gauntlet arm draws back, thrusts toward the aim with a
     * small overshoot, holds, then eases home; the other arm braces. Every player in third person (others via the server relay).
     */
    private static void infinity$castGesture(HumanoidModel<?> m, Player p, float yaw, float pitch) {
        float t = com.infinitystones.tensura.client.render.GauntletFx.elapsed(p);
        if (t < 0) return;
        boolean right = com.infinitystones.tensura.client.render.WornGauntlet.castArm(p) == net.minecraft.world.entity.HumanoidArm.RIGHT;
        ModelPart arm = right ? m.rightArm : m.leftArm, other = right ? m.leftArm : m.rightArm;
        float aimX = -90F + pitch, aimY = (right ? -6F : 6F) + yaw * 0.6F;
        float x, w;
        if (t < 0.12F) { float k = t / 0.12F; x = Mth.lerp(k * k, 0F, 25F); w = k; }                  // wind-up
        else if (t < 0.30F) { float k = (t - 0.12F) / 0.18F; float c = 2.7F, e = 1 + c * (float) Math.pow(k - 1, 3) + 1.7F * (float) Math.pow(k - 1, 2);
            x = Mth.lerp(e, 25F, aimX); w = 1F; }                                                       // thrust (overshoot)
        else if (t < 0.70F) { x = aimX + 2F * Mth.sin((t - 0.3F) * 40F) * (0.7F - t); w = 1F; }        // hold, a little recoil
        else { float k = (t - 0.7F) / 0.3F; x = aimX; w = 1F - k * k * (3 - 2 * k); }                  // ease home
        arm.xRot = Mth.lerp(w, arm.xRot, x * Mth.DEG_TO_RAD);
        arm.yRot = Mth.lerp(w, arm.yRot, aimY * Mth.DEG_TO_RAD);
        arm.zRot = Mth.lerp(w, arm.zRot, 0F);
        other.xRot = Mth.lerp(w * 0.6F, other.xRot, -0.35F);
        other.zRot = Mth.lerp(w * 0.6F, other.zRot, (right ? -1 : 1) * 0.25F);
    }

    /**
     * The Snap: the gauntlet arm rises straight up, fist high beside the head, the other arm low and braced; at the
     * snap a small flick of the wrist, then the arm stays up for a beat and eases down.
     */
    private static void infinity$snapPose(HumanoidModel<?> m, Player p) {
        float w = com.infinitystones.tensura.client.render.GauntletPose.raise(p);
        if (w <= 0) return;
        boolean right = com.infinitystones.tensura.client.render.WornGauntlet.castArm(p) == net.minecraft.world.entity.HumanoidArm.RIGHT;
        ModelPart arm = right ? m.rightArm : m.leftArm, other = right ? m.leftArm : m.rightArm;
        float side = right ? 1 : -1;
        float s = com.infinitystones.tensura.client.render.GauntletPose.sinceSnap(p);
        float flick = s >= 0 && s < 0.25F ? Mth.sin(s / 0.25F * Mth.PI) * 9F : 0F;           // the snap kicks the fist
        float tremble = com.infinitystones.tensura.client.render.GauntletPose.charge(p) >= 1F ? Mth.sin(p.tickCount * 2.1F) * 1.2F : 0F;
        arm.xRot = Mth.lerp(w, arm.xRot, (-172F + flick + tremble) * Mth.DEG_TO_RAD);
        arm.yRot = Mth.lerp(w, arm.yRot, -side * 8F * Mth.DEG_TO_RAD);
        arm.zRot = Mth.lerp(w, arm.zRot, side * 10F * Mth.DEG_TO_RAD);
        other.xRot = Mth.lerp(w * 0.7F, other.xRot, 0.15F);
        other.zRot = Mth.lerp(w * 0.7F, other.zRot, -side * 0.12F);
    }

    /**
     * The body follows the power being used (BodyPoses): AIM = casting arm points along the gaze and trembles a little
     * while a channel runs, the other arm braces; SKY = both arms up, palms open, swaying; SLAM = arm rises then smashes
     * down; SELF = hands drawn in to the chest; PUSH = both palms thrust forward; CONJURE = cupped hands in front, bobbing.
     */
    private static void infinity$bodyPose(HumanoidModel<?> m, Player p, float yaw, float pitch) {
        int id = p.getId();
        int kind = com.infinitystones.tensura.client.render.BodyPoseClient.kind(id);
        if (kind == 0) return;
        float w = com.infinitystones.tensura.client.render.BodyPoseClient.weight(id);
        if (w <= 0) return;
        float t = com.infinitystones.tensura.client.render.BodyPoseClient.age(id);
        // the gauntlet arm casts (same arm the gauntlet is drawn on); without a gauntlet, the main arm
        boolean right = com.infinitystones.tensura.client.render.WornGauntlet.castArm(p) == net.minecraft.world.entity.HumanoidArm.RIGHT;
        ModelPart arm = right ? m.rightArm : m.leftArm, other = right ? m.leftArm : m.rightArm;
        float side = right ? 1 : -1, D = Mth.DEG_TO_RAD;
        float aimX = (-90F + pitch) * D, aimY = (yaw * 0.6F - side * 4F) * D;
        switch (kind) {
            case 1 -> { // AIM
                float tr = com.infinitystones.tensura.client.render.BodyPoseClient.length(id) < 0 ? Mth.sin(t * 40F) * 0.9F * D : 0;
                set(arm, w, aimX + tr, aimY, 0);
                set(other, w * 0.8F, -0.45F, side * 0.35F, -side * 0.1F);
            }
            case 2 -> { // SKY
                float sway = Mth.sin(t * 2.2F) * 4F * D;
                set(arm, w, -168F * D + sway, -side * 6F * D, side * 22F * D);
                set(other, w, -168F * D - sway, side * 6F * D, -side * 22F * D);
            }
            case 3 -> { // SLAM: wind-up over the top, then down hard
                float len = Math.max(0.5F, com.infinitystones.tensura.client.render.BodyPoseClient.length(id));
                float k = t / len;
                float x = k < 0.35F ? Mth.lerp(k / 0.35F, -60F, -175F) : k < 0.5F ? Mth.lerp((k - 0.35F) / 0.15F, -175F, -35F) : -35F;
                set(arm, w, x * D, -side * 5F * D, side * 8F * D);
                set(other, w * 0.7F, -0.3F, 0, -side * 0.25F);
            }
            case 4 -> { // SELF
                float b = Mth.sin(t * 3F) * 3F * D;
                set(arm, w, -55F * D + b, -side * 38F * D, 0);
                set(other, w, -55F * D - b, side * 38F * D, 0);
            }
            case 5 -> { // PUSH
                float k = Mth.clamp(t / 0.22F, 0, 1);
                float thrust = (1 - (1 - k) * (1 - k)) * 1F;
                set(arm, w, aimX * thrust + -0.3F * (1 - thrust), -side * 10F * D, 0);
                set(other, w, aimX * thrust + -0.3F * (1 - thrust), side * 10F * D, 0);
            }
            case 6 -> { // CONJURE
                float b = Mth.sin(t * 2.6F) * 5F * D;
                set(arm, w, -62F * D + b, -side * 24F * D, 0);
                set(other, w, -62F * D + b, side * 24F * D, 0);
            }
            case 7 -> { // CALL: arm up to the sky, gathering (shaking harder), then torn down toward the ground ahead
                float len = Math.max(0.8F, com.infinitystones.tensura.client.render.BodyPoseClient.length(id)), k = t / len;
                float shake = k < 0.45F ? Mth.sin(t * 55F) * 3F * (k / 0.45F) : 0;
                float x = k < 0.3F ? Mth.lerp(ease(k / 0.3F), -40F, -178F) : k < 0.45F ? -178F : k < 0.55F ? Mth.lerp(ease((k - 0.45F) / 0.1F), -178F, -28F) : -28F;
                set(arm, w, (x + shake) * D, -side * 4F * D, side * (k < 0.45F ? 14F : 4F) * D);
                set(other, w * 0.8F, (k < 0.45F ? -30F : -55F) * D, side * 20F * D, -side * 18F * D);
            }
            case 9 -> { // GRASP: arm locked out at the captive (hung in front, above the eyes), trembling with the grip
                float gp = Math.abs(com.infinitystones.tensura.skill.ability.extra.v2a.client.HoldClient.gripOf(id));
                float tr = Mth.sin(t * 47F) * (0.6F + 3.2F * gp * gp) * D;
                set(arm, w, aimX - 14F * D + tr, aimY, side * 4F * D);
                set(other, w * 0.85F, -0.35F, side * 0.4F, -side * 0.15F);
            }
            case 8 -> { // RAISE: palms turned up low in front, a slow heavy lift as if pulling something out of the ground
                float len = Math.max(0.8F, com.infinitystones.tensura.client.render.BodyPoseClient.length(id)), k = Mth.clamp(t / (len * 0.7F), 0, 1);
                float strain = Mth.sin(t * 38F) * 1.6F * (1 - k);
                float x = Mth.lerp(ease(k), -18F, -105F) + strain;
                set(arm, w, x * D, -side * 18F * D, -side * 35F * D);
                set(other, w, x * D, side * 18F * D, side * 35F * D);
            }
            default -> { }
        }
    }

    private static float ease(float k) { return k * k * (3 - 2 * k); }

    private static void set(ModelPart p, float w, float x, float y, float z) {
        p.xRot = Mth.lerp(w, p.xRot, x);
        p.yRot = Mth.lerp(w, p.yRot, y);
        p.zRot = Mth.lerp(w, p.zRot, z);
    }

    private static void pose(ModelPart p, float a, float xDeg, float yDeg, float zDeg, float px, float py, float pz) {
        p.xRot = Mth.lerp(a, p.xRot, xDeg * Mth.DEG_TO_RAD);
        p.yRot = Mth.lerp(a, p.yRot, yDeg * Mth.DEG_TO_RAD);
        p.zRot = Mth.lerp(a, p.zRot, zDeg * Mth.DEG_TO_RAD);
        p.x = Mth.lerp(a, p.x, px);
        p.y = Mth.lerp(a, p.y, py);
        p.z = Mth.lerp(a, p.z, pz);
    }
}
