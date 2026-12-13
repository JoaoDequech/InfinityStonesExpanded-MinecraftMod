package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

/**
 * Renders the crimson Aether fluid inside the tank block, rising with fill level.
 * Simplified version of SpaceStorageRenderers.Tank without link/motes/lens.
 */
public class AetherTankRenderer extends SafeBlockEntityRenderer<AetherTankBlockEntity> {
    private static final float PX = 1 / 16f;
    private static final int FULL = LightTexture.FULL_BRIGHT;

    public AetherTankRenderer(BlockEntityRendererProvider.Context c) {}

    @Override
    protected void renderSafe(AetherTankBlockEntity be, float pt, PoseStack ms, MultiBufferSource buf, int light, int overlay) {
        FluidStack fs = be.tank.getFluid();
        if (fs.isEmpty()) return;

        var ext = IClientFluidTypeExtensions.of(fs.getFluid());
        TextureAtlasSprite still = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ext.getStillTexture(fs));
        int tint = ext.getTintColor(fs);
        float fill = (float) be.tank.getFluidAmount() / be.tank.getCapacity();
        float t = AnimationTickHolder.getRenderTime(be.getLevel()) / 20f;

        // inner margins: 2px on all sides
        float margin = 2 * PX;
        float top = Math.max(margin + 0.05f, margin + (1f - 2 * margin) * fill + Mth.sin(t * 2.2f) * 0.03f);

        int fl = LightTexture.pack(
                Math.max(LightTexture.block(light), fs.getFluid().getFluidType().getLightLevel(fs)),
                LightTexture.sky(light));
        int argb = (0xCC << 24) | (tint & 0xFFFFFF);

        VertexConsumer vc = buf.getBuffer(RenderType.translucent());
        Matrix4f mat = ms.last().pose();

        // draw a box from margin to (1-margin) on X/Z, from margin to top on Y
        float x0 = margin, x1 = 1f - margin;
        float z0 = margin, z1 = 1f - margin;
        float y0 = margin, y1 = top;

        // each face with its own outward normal: translucent() needs one per vertex (Ponder's vanilla buffers crash without it)
        PoseStack.Pose pose = ms.last();
        face(vc, pose, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, still, argb, fl); // bottom
        face(vc, pose, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, still, argb, fl);  // top
        face(vc, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, still, argb, fl); // north
        face(vc, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, still, argb, fl);  // south
        face(vc, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, still, argb, fl); // west
        face(vc, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, still, argb, fl);  // east
    }

    private static void face(VertexConsumer vc, PoseStack.Pose pose,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, TextureAtlasSprite sprite, int argb, int light) {
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        vc.addVertex(pose, ax, ay, az).setColor(argb).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, bx, by, bz).setColor(argb).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, cx, cy, cz).setColor(argb).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, dx, dy, dz).setColor(argb).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen(AetherTankBlockEntity be) { return true; }
}