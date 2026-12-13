package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Third person: the gauntlet is worn on the arm (fingers down along the forearm, sockets facing out) instead of being
 * held like an item, matching the original addon where the in-hand item model was hidden.
 */
/* Worn or held, always drawn on the arm. */
public final class GauntletLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public GauntletLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || com.infinitystones.tensura.client.render.BodyPoseClient.veiled(player.getId())) return;
        // Held in a hand (the in-hand item model is hidden, see GauntletRenderer) or worn in an accessory slot.
        // the real gauntlet first; else a Baby Gauntlet, worn the very same way (hologram look)
        net.minecraft.world.item.ItemStack worn = WornGauntlet.worn(player);
        if (worn.isEmpty()) return;
        HumanoidArm arm = WornGauntlet.arm(player, worn);
        boolean left = arm == HumanoidArm.LEFT;
        pose.pushPose();
        getParentModel().translateToHand(arm, pose);
        // arm space (px/16): +Y runs down the arm, -Z is the front. The palm box (model y 4..10.75, 8 x 4.25 px) is
        // scaled to wrap the arm and its sleeve (4.5 x 4.5) down to the wrist, so the skin never pokes through.
        pose.translate((left ? 1F : -1F) / 16F, 13.8F / 16F, 0F);
        pose.mulPose(Axis.YP.rotationDegrees(left ? 90F : 180F));
        pose.scale(0.55F, 0.44F, 1.05F); // snug: wraps the 4 px arm, cuff ends mid-forearm
        pose.translate(-0.5F, -17.3F / 16F, -8.125F / 16F);
        ItemDisplayContext ctx = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (WornGauntlet.isBaby(worn)) GauntletRenderer.renderHolo(worn, pose, buf, light, OverlayTexture.NO_OVERLAY, player, ctx);
        else GauntletRenderer.render(pose, buf, light, OverlayTexture.NO_OVERLAY, player, ctx);
        pose.popPose();
    }
}
