package com.infinitystones.tensura.mixin.port;

import com.infinitystones.tensura.client.render.BodyPoseClient;
import com.infinitystones.tensura.client.render.GauntletPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First person: the hand on screen follows the power's body pose (BodyPoses) and the Snap raise, inside the hand's own
 * push/pop so nothing leaks into the other hand. Only the casting arm moves (the gauntlet arm, else the main arm).
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandMixin {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.renderer.entity.EntityRenderDispatcher entityRenderDispatcher;

    private static InteractionHand infinity$casting(AbstractClientPlayer p) {
        // the hand of the worn gauntlet (real or Baby); without one, the main hand
        return com.infinitystones.tensura.client.render.WornGauntlet.castArm(p) == p.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    /**
     * The gauntlet arm in first person: vanilla only draws a bare arm for an empty MAIN hand, so a gauntlet worn on the off
     * hand (or in an accessory slot) never showed. When that hand is empty or holds the gauntlet, draw the arm ourselves
     * with the gauntlet on it (same fitting as the third-person layer), posed by the power being cast.
     */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void infinity$gauntletArm(AbstractClientPlayer p, float pt, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip,
                                      PoseStack ps, MultiBufferSource buf, int light, CallbackInfo ci) {
        if (p.isScoping() || p.isInvisible()) return;
        ItemStack wornStack = com.infinitystones.tensura.client.render.WornGauntlet.worn(p);
        // veiled: still our arm, bare (letting vanilla draw would show the held item's own model in the hand, user 12/12)
        boolean veiled = BodyPoseClient.veiled(p.getId());
        // a Baby Gauntlet held in this hand is always worn on it, whichever arm casts: else vanilla drew its small item
        // model on some frames and our worn one on others, and the hand "grew" back and forth (user 12/12)
        boolean babyHere = com.infinitystones.tensura.client.render.WornGauntlet.isBaby(stack);
        if (babyHere) wornStack = stack;
        else if (wornStack.isEmpty() || hand != infinity$casting(p)
                || !(stack.isEmpty() || com.infinitystones.tensura.client.render.WornGauntlet.isAny(stack))) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        boolean right = arm == HumanoidArm.RIGHT;
        float f = right ? 1F : -1F;
        ps.pushPose();
        infinity$applyPose(p, arm, ps);
        // vanilla ItemInHandRenderer#renderPlayerArm
        float f1 = Mth.sqrt(swing), f2 = -0.3F * Mth.sin(f1 * Mth.PI), f3 = 0.4F * Mth.sin(f1 * Mth.TWO_PI), f4 = -0.4F * Mth.sin(swing * Mth.PI);
        ps.translate(f * (f2 + 0.64000005F), f3 - 0.6F + equip * -0.6F, f4 - 0.71999997F);
        ps.mulPose(Axis.YP.rotationDegrees(f * 45F));
        float f5 = Mth.sin(swing * swing * Mth.PI), f6 = Mth.sin(f1 * Mth.PI);
        ps.mulPose(Axis.YP.rotationDegrees(f * f6 * 70F));
        ps.mulPose(Axis.ZP.rotationDegrees(f * f5 * -20F));
        ps.translate(f * -1F, 3.6F, 3.5F);
        ps.mulPose(Axis.ZP.rotationDegrees(f * 120F));
        ps.mulPose(Axis.XP.rotationDegrees(200F));
        ps.mulPose(Axis.YP.rotationDegrees(f * -135F));
        ps.translate(f * 5.6F, 0F, 0F);
        if (entityRenderDispatcher.getRenderer(p) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r) {
            float rs = GauntletPose.raise(p);
            if (rs > 0) { // the Snap: arm and fist turn together about the fist's centre, so the fingers stand up and the snap reads
                PoseStack fr = new PoseStack(); // the gauntlet frame (same fitting as below, without the scale) at the fist's centre
                r.getModel().translateToHand(arm, fr);
                fr.translate((right ? -1F : 1F) / 16F, 13.5F / 16F, 0F);
                fr.mulPose(Axis.YP.rotationDegrees(right ? 180F : 90F));
                fr.translate(0F, 0.95F * (com.infinitystones.tensura.client.LabTune.f("g.py", 0.5F) - 17.3F / 16F), 1.45F * (0.5F - 8.125F / 16F));
                org.joml.Matrix4f l = new org.joml.Matrix4f(fr.last().pose());
                org.joml.Matrix4f c = new org.joml.Matrix4f(l)
                        .rotate(new org.joml.Quaternionf().rotationXYZ(com.infinitystones.tensura.client.LabTune.f("g.rx", 60F) * rs * Mth.DEG_TO_RAD, com.infinitystones.tensura.client.LabTune.f("g.ry", 0F) * rs * Mth.DEG_TO_RAD, com.infinitystones.tensura.client.LabTune.f("g.rz", -20F) * rs * Mth.DEG_TO_RAD))
                        .mul(new org.joml.Matrix4f(l).invert());
                ps.mulPose(c);
            }
            if (right) r.renderRightHand(ps, buf, light, p); else r.renderLeftHand(ps, buf, light, p);
            // Baby Gauntlet: draw the arm now, before the see-through shell. Otherwise the order changed from frame to frame,
            // and when the shell went first its depth hid the arm, so the hand swapped between two looks (user 12/12)
            if (com.infinitystones.tensura.client.render.WornGauntlet.isBaby(wornStack) && buf instanceof MultiBufferSource.BufferSource bs) bs.endBatch();
            // the gauntlet on that arm, fitted like GauntletLayer
            if (!veiled) {
            ps.pushPose();
            r.getModel().translateToHand(arm, ps);
            // bigger than the third-person fit: on screen the cuff must swallow the forearm, not sit on the fingertips
            ps.translate((right ? -1F : 1F) / 16F, 13.5F / 16F, 0F);
            ps.mulPose(Axis.YP.rotationDegrees(right ? 180F : 90F));
            ps.scale(0.8F, 0.95F, 1.45F);
            ps.translate(-0.5F, -17.3F / 16F, -8.125F / 16F);
            com.infinitystones.tensura.client.render.GauntletRenderer.onScreen = true;
            try {
                var ctx = right ? net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                if (com.infinitystones.tensura.client.render.WornGauntlet.isBaby(wornStack))
                    com.infinitystones.tensura.client.render.GauntletRenderer.renderHolo(wornStack, ps, buf, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, p, ctx);
                else com.infinitystones.tensura.client.render.GauntletRenderer.render(ps, buf, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, p, ctx);
            } finally { com.infinitystones.tensura.client.render.GauntletRenderer.onScreen = false; }
            ps.popPose();
            }
        }
        ps.popPose();
        ci.cancel();
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void infinity$pose(AbstractClientPlayer p, float pt, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip,
                               PoseStack ps, MultiBufferSource buf, int light, CallbackInfo ci) {
        if (hand != infinity$casting(p)) return;
        infinity$applyPose(p, hand == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite(), ps);
    }

    /** The power's body pose and the Snap raise, for the casting hand on screen. */
    private static float sm(float k) { return k * k * (3 - 2 * k); }

    private static void infinity$applyPose(AbstractClientPlayer p, HumanoidArm arm, PoseStack ps) {
        float s = arm == HumanoidArm.RIGHT ? 1 : -1;
        float raise = GauntletPose.raise(p);
        if (raise > 0) { // the Snap: fist lifted high in front of the face
            ps.translate(-s * com.infinitystones.tensura.client.LabTune.f("r.x", 0.25F) * raise, com.infinitystones.tensura.client.LabTune.f("r.y", 0.25F) * raise, com.infinitystones.tensura.client.LabTune.f("r.z", -0.35F) * raise);
            ps.mulPose(Axis.ZP.rotationDegrees(s * com.infinitystones.tensura.client.LabTune.f("r.rz", 12F) * raise));
            ps.mulPose(Axis.XP.rotationDegrees(com.infinitystones.tensura.client.LabTune.f("r.rx", 15F) * raise));
            ps.mulPose(Axis.YP.rotationDegrees(s * com.infinitystones.tensura.client.LabTune.f("r.ry", 0F) * raise));
            { // turn the fist about its own wrist so the fingers stand up and the snap reads
                float px = -s * com.infinitystones.tensura.client.LabTune.f("r.px", 0F), py = com.infinitystones.tensura.client.LabTune.f("r.py", 0F), pz = com.infinitystones.tensura.client.LabTune.f("r.pz", 0F);
                ps.translate(px, py, pz);
                ps.mulPose(Axis.XP.rotationDegrees(com.infinitystones.tensura.client.LabTune.f("r.prx", 0F) * raise));
                ps.mulPose(Axis.YP.rotationDegrees(s * com.infinitystones.tensura.client.LabTune.f("r.pry", 0F) * raise));
                ps.mulPose(Axis.ZP.rotationDegrees(s * com.infinitystones.tensura.client.LabTune.f("r.prz", 0F) * raise));
                ps.translate(-px, -py, -pz);
            }
            float sn = GauntletPose.sinceSnap(p);
            if (sn >= 0 && sn < 0.3F) { // the snap kicks the fist back toward the eye
                float kk = (1 - sn / 0.3F) * (1 - sn / 0.3F);
                ps.translate(0F, 0.03F * kk, 0.09F * kk);
                ps.mulPose(Axis.XP.rotationDegrees(-14F * kk));
            }
            return;
        }
        int id = p.getId();
        int kind = BodyPoseClient.kind(id);
        float w = BodyPoseClient.weight(id);
        if (kind == 0 || w <= 0) return;
        float t = BodyPoseClient.age(id);
        switch (kind) {
            case 1 -> { // AIM: hand up to the crosshair, trembling while channelling
                float tr = BodyPoseClient.length(id) < 0 ? Mth.sin(t * 40F) * 0.006F : 0;
                ps.translate(-s * 0.12F * w + tr, 0.16F * w + tr, -0.2F * w);
                ps.mulPose(Axis.XP.rotationDegrees(14F * w));
            }
            case 2 -> { // SKY: arm thrown up, out of the bottom of the screen
                ps.translate(-s * 0.05F * w, 0.55F * w, 0.05F * w);
                ps.mulPose(Axis.XP.rotationDegrees(40F * w));
            }
            case 3 -> { // SLAM: up over the head, then down hard
                float len = Math.max(0.5F, BodyPoseClient.length(id)), k = t / len;
                float y = k < 0.35F ? 0.55F * (k / 0.35F) : k < 0.5F ? Mth.lerp((k - 0.35F) / 0.15F, 0.55F, -0.3F) : -0.3F;
                ps.translate(0, y * w, -0.1F * w);
            }
            case 4 -> ps.translate(-s * 0.26F * w, 0.04F * w, 0.06F * w); // SELF: hand drawn in to the chest
            case 5 -> { // PUSH
                float k = Mth.clamp(t / 0.22F, 0, 1), thrust = 1 - (1 - k) * (1 - k);
                ps.translate(-s * 0.1F * w, 0.08F * w, -0.38F * thrust * w);
            }
            case 6 -> ps.translate(-s * 0.2F * w, (0.1F + Mth.sin(t * 2.6F) * 0.02F) * w, -0.12F * w); // CONJURE
            case 7 -> { // CALL: up out of the top of the screen, trembling, then yanked down and forward
                float len = Math.max(0.8F, BodyPoseClient.length(id)), k = t / len;
                float e1 = k < 0.3F ? sm(k / 0.3F) : 1, e2 = k < 0.45F ? 0 : k < 0.55F ? sm((k - 0.45F) / 0.1F) : 1;
                float shake = k < 0.45F ? Mth.sin(t * 55F) * 0.012F * e1 : 0;
                float y = 0.62F * e1 - 0.9F * e2;
                ps.translate((-s * 0.08F * e1 + shake) * w, (y + shake) * w, (-0.05F - 0.25F * e2) * w);
                ps.mulPose(Axis.XP.rotationDegrees((45F * e1 - 75F * e2) * w));
            }
            case 9 -> { // GRASP: hand out toward the captive, palm to it, shaking harder the harder it squeezes
                float g = Math.abs(com.infinitystones.tensura.skill.ability.extra.v2a.client.HoldClient.gripOf(id));
                float tr = Mth.sin(t * 47F) * (0.002F + 0.012F * g * g);
                ps.translate((-s * 0.16F + tr) * w, (0.24F + tr) * w, -0.34F * w);
                ps.mulPose(Axis.XP.rotationDegrees(24F * w));
                ps.mulPose(Axis.YP.rotationDegrees(-s * 8F * w));
            }
            case 8 -> { // RAISE: palm rolled up, starting low, slowly lifting with strain
                float len = Math.max(0.8F, BodyPoseClient.length(id)), k = Mth.clamp(t / (len * 0.7F), 0, 1), e = sm(k);
                float strain = Mth.sin(t * 38F) * 0.006F * (1 - k);
                ps.translate((-s * 0.14F) * w, (-0.32F + 0.5F * e + strain) * w, -0.16F * w);
                ps.mulPose(Axis.ZP.rotationDegrees(-s * 75F * w));
                ps.mulPose(Axis.XP.rotationDegrees((-15F + 35F * e) * w));
            }
            default -> { }
        }
    }
}
