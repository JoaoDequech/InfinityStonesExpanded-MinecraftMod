package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.compat.create.space.StellarCartographerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Matrix4f;

/**
 * Stellar Cartographer renderer: simple holographic ring + target dot above the block,
 * only visible while scanning. No server-side particles.
 */
public class StellarCartographerRenderer implements BlockEntityRenderer<StellarCartographerBlockEntity> {
    public StellarCartographerRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(StellarCartographerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (!be.isScanning()) return;

        float time = (be.getLevel().getGameTime() + partialTick) / 20f;
        float angle = time * 2f;

        pose.pushPose();
        pose.translate(0.5, 1.25, 0.5);
        pose.mulPose(new org.joml.Quaternionf().rotationY(angle));

        // Outer ring
        VertexConsumer vc = buffer.getBuffer(RenderType.lines());
        Matrix4f mat = pose.last().pose();
        float r = 0.35f;
        int segments = 16;
        for (int i = 0; i < segments; i++) {
            float a1 = (float)(i * Math.PI * 2 / segments);
            float a2 = (float)((i + 1) * Math.PI * 2 / segments);
            float x1 = (float)Math.cos(a1) * r, z1 = (float)Math.sin(a1) * r;
            float x2 = (float)Math.cos(a2) * r, z2 = (float)Math.sin(a2) * r;
            vc.addVertex(mat, x1, 0, z1).setColor(0x6E, 0xC6, 0xFF, 0xCC).setNormal(pose.last(), 0, 1, 0);
            vc.addVertex(mat, x2, 0, z2).setColor(0x6E, 0xC6, 0xFF, 0xCC).setNormal(pose.last(), 0, 1, 0);
        }

        // Center dot
        float d = 0.04f;
        vc.addVertex(mat, -d, 0.01f, -d).setColor(0xFF, 0xFF, 0xFF, 0xEE).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(mat, d, 0.01f, -d).setColor(0xFF, 0xFF, 0xFF, 0xEE).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(mat, d, 0.01f, d).setColor(0xFF, 0xFF, 0xFF, 0xEE).setNormal(pose.last(), 0, 1, 0);
        vc.addVertex(mat, -d, 0.01f, d).setColor(0xFF, 0xFF, 0xFF, 0xEE).setNormal(pose.last(), 0, 1, 0);

        pose.popPose();
    }
}