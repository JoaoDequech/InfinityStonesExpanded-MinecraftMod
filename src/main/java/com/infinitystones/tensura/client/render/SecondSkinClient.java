package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.ability.ported.SecondSkin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * The faint violet "second skin": the player's own model drawn once more, a hair larger, in translucent violet with a
 * slow breathing alpha. It reuses the pose the renderer just set up, so it follows every animation.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class SecondSkinClient {
    private static final ResourceLocation WHITE = InfinityStones.id("textures/entity/second_skin.png");

    @SubscribeEvent
    public static void post(RenderPlayerEvent.Post e) {
        AbstractClientPlayer p = (AbstractClientPlayer) e.getEntity();
        if (!SecondSkin.CLIENT.contains(p.getId()) || p.isInvisible()) return;
        PlayerModel<AbstractClientPlayer> model = e.getRenderer().getModel();
        float pt = e.getPartialTick();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        // same transform LivingEntityRenderer applies before drawing the model
        float bodyYaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        ps.mulPose(Axis.YP.rotationDegrees(180F - bodyYaw));
        ps.scale(-1F, -1F, 1F);
        ps.scale(0.9375F, 0.9375F, 0.9375F);
        ps.translate(0F, -1.501F, 0F);
        // a hair larger than the body, grown from the hips
        ps.translate(0F, 0.75F, 0F);
        ps.scale(1.045F, 1.03F, 1.045F);
        ps.translate(0F, -0.75F, 0F);
        float breathe = 0.5F + 0.5F * Mth.sin((p.tickCount + pt) * 0.08F);
        int alpha = (int) (90 + 38 * breathe); // user 11/12: clearly visible, still translucent: 35% to 50%
        int color = FastColor.ARGB32.color(alpha, 168, 92, 255);
        model.renderToBuffer(ps, e.getMultiBufferSource().getBuffer(RenderType.entityTranslucentEmissive(WHITE)),
                e.getPackedLight(), OverlayTexture.NO_OVERLAY, color);
        ps.popPose();
    }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut e) { SecondSkin.CLIENT.clear(); }

    private SecondSkinClient() {}
}
