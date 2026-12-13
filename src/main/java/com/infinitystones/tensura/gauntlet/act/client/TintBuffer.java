package com.infinitystones.tensura.gauntlet.act.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Draws whatever passes through it in one flat colour (the shadow clones): every vertex colour is replaced. */
final class TintBuffer implements MultiBufferSource {
    private final MultiBufferSource inner;
    private final int r, g, b, a;

    TintBuffer(MultiBufferSource inner, int rgb, float alpha) {
        this.inner = inner;
        this.r = (rgb >> 16) & 255; this.g = (rgb >> 8) & 255; this.b = rgb & 255;
        this.a = Math.max(40, Math.min(255, (int) (alpha * 255)));
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) { return new Tint(inner.getBuffer(type)); }

    private final class Tint implements VertexConsumer {
        private final VertexConsumer d;
        Tint(VertexConsumer d) { this.d = d; }
        @Override public VertexConsumer addVertex(float x, float y, float z) { d.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int rr, int gg, int bb, int aa) { d.setColor(r, g, b, Math.min(a, aa)); return this; }
        @Override public VertexConsumer setUv(float u, float v) { d.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { d.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { d.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { d.setNormal(x, y, z); return this; }
    }
}
