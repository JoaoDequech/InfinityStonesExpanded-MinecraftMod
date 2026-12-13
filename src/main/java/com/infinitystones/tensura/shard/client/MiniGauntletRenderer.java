package com.infinitystones.tensura.shard.client;

import com.infinitystones.tensura.client.render.GlowFx;
import com.infinitystones.tensura.client.render.VisualLayout;
import com.infinitystones.tensura.shard.MiniGauntletItem;
import com.infinitystones.tensura.shard.ShardRules;
import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Baby Gauntlet: the Infinity Gauntlet's own model redrawn as a small cyan hologram (same tech look as the mini gems):
 * translucent full-bright shell that breathes and flickers, a scan band rolling up it, and the socketed mini gems
 * solid in their colours. Empty sockets show nothing. Fades in its last 10 seconds like a gem.
 */
public final class MiniGauntletRenderer extends BlockEntityWithoutLevelRenderer {
    public MiniGauntletRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static final net.minecraft.resources.ResourceLocation WHITE = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        // held: worn on the arm like the real gauntlet (GauntletLayer third person, ItemInHandMixin first person)
        if (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
        // first person: ItemInHandMixin always wears it on the arm (or shows the bare arm under the Veil), never this model
        if (ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) return;
        float time = GlowFx.seconds();
        long gt = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
        float dying = com.infinitystones.tensura.shard.ShardItem.finalFrac(stack, gt);
        boolean world = GlowFx.inWorld(ctx);
        float gui = ctx == ItemDisplayContext.GUI ? 0.7F : 1F;
        int rgb = ShardRules.HOLO_RGB;
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        // steady like the arm (a blinking hotbar icon read as a bug, user 12/12); only a dying gauntlet drops out
        float flick = 1F;
        float glitch = Mth.frac(Mth.sin(Mth.floor(time * 14F) * 12.9898F) * 43758.547F);
        if (dying > 0 && glitch < 0.35F * dying) flick = 0.35F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(0.82F, 0.82F, 0.82F); // a smaller hand than the real one
        pose.translate(-0.5F, -0.5F, -0.5F);
        float alpha = flick * (1 - 0.6F * dying);
        // pure cyan body: the gold texture times cyan reads green, so the colour pass samples a white texture
        VertexConsumer body = buf.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(WHITE));
        GlowFx.renderModel(GlowFx.baked("item/gauntlet/base"), pose, body, GlowFx.FULL, overlay, r, g, b, 0.5F * alpha);
        // faint pale detail pass on top, so the plates and knuckles still read
        VertexConsumer vc = buf.getBuffer(Sheets.translucentItemSheet());
        GlowFx.renderModel(GlowFx.baked("item/gauntlet/base"), pose, vc, GlowFx.FULL, overlay, 0.75F, 0.95F, 1F, 0.15F * alpha); // above the shader's 0.1 alpha cutoff while healthy
        // scan band rolling from wrist to fingertips
        float scanY = Mth.frac(time * 0.45F) * 1.1F;
        GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F, scanY, 0.56F, 0.55F, 0xFF000000 | rgb, 0.22F * flick * gui, 0);
        int mask = MiniGauntletItem.mask(stack);
        for (Stone s : Stone.values()) {
            float[] c = VisualLayout.GAUNTLET_SOCKETS.get(s.key);
            if (c == null) continue;
            boolean set = (mask & (1 << s.ordinal())) != 0;
            if (!set) continue; // an empty socket shows nothing: the gems appear as they are set (user 12/12)
            com.infinitystones.tensura.client.render.GauntletRenderer.miniGem(pose, buf, s, c); // the mini gem's own skin
            if (set) {
                float p = GlowFx.pulse(2.2F, s.ordinal() * 0.9F);
                float size = s == Stone.MIND ? 0.09F : 0.06F;
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, c[0], c[1], c[2] + 0.03F, size * (1.5F + 0.5F * p), s.color(), (0.35F + 0.2F * p) * gui * flick, 0);
            }
        }
        if (mask == 0b111111) { // all six: the hologram hums brighter, a white halo breathes around the hand
            float p = GlowFx.pulse(1.6F, 0);
            GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F, 0.55F, 0.6F, 0.65F + 0.08F * p, 0xFFFFFFFF, (0.12F + 0.1F * p) * gui, 0);
        }
        pose.popPose();
    }
}
