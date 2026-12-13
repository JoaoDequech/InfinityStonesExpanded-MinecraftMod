package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Real faceted stones drawn as triangles: every stone has its own cut (Power oval brilliant, Space chamfered cube,
 * Reality oval brilliant, Soul round brilliant, Mind marquise, Time round brilliant: rounded cuts, so the six sit together). A translucent shell is shaded per
 * facet against a slowly orbiting light (so facets flash as it turns), each facet twinkles on its own beat, and an
 * additive core glows through. Unit size: the stone spans about -1..1 on every axis around the origin.
 */
public final class GemMesh {
    private static final ResourceLocation FACET = InfinityStones.id("textures/render/gem_facet.png");
    private static final ResourceLocation CORE = GlowFx.HALO;

    /** Per stone: sides, x/z scale, ring rotation (in steps), rings as {y, radius, twist(0/1 half-step)}. */
    private static final float[][][] RINGS = {
            {{0.42F, 0.50F, 0}, {0.18F, 0.88F, 1}, {0.04F, 1F, 0}, {-0.04F, 1F, 0}, {-0.35F, 0.62F, 1}, {-0.86F, 0, 0}}, // power
            {{0.80F, 0.56F, 0}, {0.62F, 0.96F, 0}, {0F, 0.84F, 1}, {-0.62F, 0.96F, 0}, {-0.80F, 0.56F, 0}},            // space
            {{0.38F, 0.50F, 0}, {0.17F, 0.87F, 1}, {0.05F, 1F, 0}, {-0.03F, 1F, 0}, {-0.37F, 0.56F, 1}, {-0.82F, 0, 0}},   // reality (round brilliant, same family as the others)
            {{0.36F, 0.52F, 0}, {0.16F, 0.86F, 1}, {0.05F, 1F, 0}, {-0.03F, 1F, 0}, {-0.38F, 0.55F, 1}, {-0.80F, 0, 0}},   // soul
            {{0.40F, 0.46F, 0}, {0.18F, 0.86F, 1}, {0.05F, 1F, 0}, {-0.03F, 1F, 0}, {-0.36F, 0.55F, 1}, {-0.78F, 0, 0}},   // mind
            {{0.40F, 0.48F, 0}, {0.18F, 0.86F, 1}, {0.05F, 1F, 0}, {-0.03F, 1F, 0}, {-0.36F, 0.56F, 1}, {-0.80F, 0, 0}},   // time (round brilliant)
    };
    private static final float[][] SHAPE = { // sides, sx, sz, rot
            {8, 1F, 0.82F, 0}, {4, 1F, 1F, 0.5F}, {10, 1F, 0.86F, 0}, {12, 1F, 1F, 0}, {8, 0.55F, 1F, 0}, {10, 0.92F, 1F, 0}};
    private static final float[][] MESHES = new float[6][];

    static {
        for (int s = 0; s < 6; s++) MESHES[s] = build(s);
    }

    /** Flat list of triangles: 9 floats per triangle (3 vertices). */
    private static float[] build(int s) {
        int n = (int) SHAPE[s][0];
        float sx = SHAPE[s][1], sz = SHAPE[s][2], rot = SHAPE[s][3];
        float[][] rings = RINGS[s];
        float[][][] pts = new float[rings.length][][];
        for (int r = 0; r < rings.length; r++) {
            if (rings[r][1] == 0) { pts[r] = new float[][]{{0, rings[r][0], 0}}; continue; }
            pts[r] = new float[n][];
            for (int i = 0; i < n; i++) {
                double a = (i + 0.5 * rings[r][2] + rot) * Math.PI * 2 / n;
                float rad = rings[r][1];
                pts[r][i] = new float[]{(float) Math.cos(a) * rad * sx, rings[r][0], (float) Math.sin(a) * rad * sz};
            }
        }
        java.util.List<float[]> tris = new java.util.ArrayList<>();
        if (pts[0].length > 1) for (int i = 0; i < n; i++) tris.add(tri(new float[]{0, rings[0][0], 0}, pts[0][(i + 1) % n], pts[0][i]));
        for (int r = 0; r + 1 < rings.length; r++) {
            float[][] a = pts[r], b = pts[r + 1];
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                if (a.length == 1) tris.add(tri(a[0], b[j], b[i]));
                else if (b.length == 1) tris.add(tri(a[i], a[j], b[0]));
                else if (rings[r][2] == rings[r + 1][2]) { tris.add(tri(a[i], a[j], b[j])); tris.add(tri(a[i], b[j], b[i])); }
                else if (rings[r + 1][2] > rings[r][2]) { tris.add(tri(a[i], a[j], b[i])); tris.add(tri(b[i], a[j], b[j])); }
                else { tris.add(tri(a[i], b[j], b[i])); tris.add(tri(a[i], a[j], b[j])); }
            }
        }
        int l = rings.length - 1;
        if (pts[l].length > 1) for (int i = 0; i < n; i++) tris.add(tri(new float[]{0, rings[l][0], 0}, pts[l][i], pts[l][(i + 1) % n]));
        float[] out = new float[tris.size() * 9];
        for (int t = 0; t < tris.size(); t++) System.arraycopy(tris.get(t), 0, out, t * 9, 9);
        return out;
    }

    private static float[] tri(float[] a, float[] b, float[] c) {
        return new float[]{a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2]};
    }

    /**
     * Draws stone {@code s} centred on the current pose origin, {@code size} units in radius.
     * @param lit   1 = awake (full colour, glowing core); 0 = dormant dark glass
     * @param boost extra flash 0..1 (a power just fired)
     */
    public static void draw(PoseStack pose, MultiBufferSource buf, Stone s, float size, float lit, float boost) {
        float[] m = MESHES[cut(s)];
        int col = s.color();
        float cr = ((col >> 16) & 255) / 255F, cg = ((col >> 8) & 255) / 255F, cb = (col & 255) / 255F;
        float t = GlowFx.seconds();
        float phase = s.ordinal() * 1.7F;
        // light orbits the stone, so facets catch it one after another
        Vector3f light = new Vector3f((float) Math.cos(t * 0.9F + phase) * 0.62F, 0.72F, (float) Math.sin(t * 0.9F + phase) * 0.62F + 0.3F).normalize();

        pose.pushPose();
        pose.scale(size, size, size);
        Matrix4f pm = pose.last().pose();
        Matrix3f nm = pose.last().normal();

        if (lit > 0.01F) { // core: additive, seen through the shell
            VertexConsumer core = buf.getBuffer(RenderType.eyes(CORE));
            float k = (0.55F + 0.25F * GlowFx.pulse(2.4F, phase) + 0.6F * boost) * lit;
            emit(core, pm, nm, m, 0.48F, light, cr, cg, cb, k, t, phase, true);
        }
        // Iris draws the first-person hand in a solid pass and skips translucent types unless the held item is translucent:
        // the socket gems vanished unless a loose stone was in hand (user 13/12). Cutout survives that pass.
        boolean irisHand = GauntletRenderer.onScreen && com.infinitystones.tensura.shard.client.ShardShaders.active();
        VertexConsumer shell = buf.getBuffer(irisHand ? RenderType.entityCutoutNoCull(FACET) : RenderType.entityTranslucentEmissive(FACET));
        emit(shell, pm, nm, m, 1F, light, cr, cg, cb, lit, t, phase, false);
        pose.popPose();
    }

    private static void emit(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float[] m, float scale, Vector3f light,
                             float cr, float cg, float cb, float lit, float t, float phase, boolean core) {
        Vector3f e1 = new Vector3f(), e2 = new Vector3f(), n = new Vector3f();
        for (int i = 0, f = 0; i < m.length; i += 9, f++) {
            e1.set(m[i + 3] - m[i], m[i + 4] - m[i + 1], m[i + 5] - m[i + 2]);
            e2.set(m[i + 6] - m[i], m[i + 7] - m[i + 1], m[i + 8] - m[i + 2]);
            e1.cross(e2, n).normalize();
            float r, g, b, a;
            if (core) {
                r = (cr * 0.6F + 0.4F) * lit; g = (cg * 0.6F + 0.4F) * lit; b = (cb * 0.6F + 0.4F) * lit; a = 1F;
            } else {
                Vector3f wn = nm.transform(new Vector3f(n)).normalize();
                float d = Math.max(0F, wn.dot(light));
                float spark = (float) Math.pow(Math.max(0F, Math.sin(t * 2.6F + f * 2.39F + phase)), 28);
                float rim = 1F - Math.abs(wn.z);
                float k = 0.42F + 0.78F * d + 0.25F * rim;
                float hi = (float) Math.pow(d, 8) * 0.55F + spark * 0.85F;
                if (lit > 0.01F) {
                    r = cr * k + hi; g = cg * k + hi; b = cb * k + hi; a = 0.80F;
                } else { // dormant: smoky dark glass with faint colour
                    r = cr * 0.16F + 0.06F + d * 0.12F; g = cg * 0.16F + 0.06F + d * 0.12F; b = cb * 0.16F + 0.08F + d * 0.14F; a = 0.92F;
                }
            }
            int ri = c(r), gi = c(g), bi = c(b), ai = c(a);
            v(vc, pm, nm, m[i] * scale, m[i + 1] * scale, m[i + 2] * scale, 0F, 0F, ri, gi, bi, ai, n);
            v(vc, pm, nm, m[i + 3] * scale, m[i + 4] * scale, m[i + 5] * scale, 1F, 0F, ri, gi, bi, ai, n);
            v(vc, pm, nm, m[i + 6] * scale, m[i + 7] * scale, m[i + 8] * scale, 0.5F, 1F, ri, gi, bi, ai, n);
            v(vc, pm, nm, m[i + 6] * scale, m[i + 7] * scale, m[i + 8] * scale, 0.5F, 1F, ri, gi, bi, ai, n);
        }
    }

    private static void v(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float x, float y, float z, float u, float w,
                          int r, int g, int b, int a, Vector3f n) {
        vc.addVertex(pm, x, y, z).setColor(r, g, b, a).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(GlowFx.FULL).setNormal(n.x, n.y, n.z);
    }

    /** Index into RINGS/SHAPE (ordered power, space, reality, soul, mind, time). */
    private static int cut(Stone s) {
        return switch (s) { case POWER -> 0; case SPACE -> 1; case REALITY -> 2; case SOUL -> 3; case MIND -> 4; case TIME -> 5; };
    }

    private static int c(float v) { return Math.max(0, Math.min(255, (int) (v * 255))); }

    private GemMesh() {}
}
