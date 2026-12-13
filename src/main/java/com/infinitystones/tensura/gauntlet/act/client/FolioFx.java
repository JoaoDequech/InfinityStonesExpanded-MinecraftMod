package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground as pages of a round book: sixteen wedges peel up one after the other, turning on their edge, and land face
 * down on the next one, so the whole circle becomes blank ruled paper; then they turn back. The front of each page is
 * the real ground under it (its own top textures and tints), the back is paper.
 */
final class FolioFx extends ActFx.Fx {
    private static final int PAGES = 16, STAGGER = 2, FLIP = 12, SLAP = 4 + PAGES * STAGGER + FLIP, BACK = 78, END = BACK + PAGES * STAGGER + FLIP + 8;
    private static final int PAPER = 0xF3EFE3, LINE = 0x8FB7E6, MARGIN = 0xD9454B;
    private static final double EPS = 0.012;

    private final Vec3 c;
    private final double r;

    private static final class Tile {
        double r0, r1, a0, a1; TextureAtlasSprite sprite; int rgb, light; int ring;
    }
    private final List<List<Tile>> pages = new ArrayList<>();
    private final double[] height = new double[PAGES];

    FolioFx(ActNet.Msg m) {
        super(m.id());
        c = new Vec3(m.x(), m.y(), m.z());
        r = m.f();
    }

    private void seed(ClientLevel l) {
        Minecraft mc = Minecraft.getInstance();
        RandomSource rnd = RandomSource.create(42);
        TextureAtlasSprite missing = mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/dirt"));
        double step = Math.PI * 2 / PAGES;
        for (int i = 0; i < PAGES; i++) {
            List<Tile> tiles = new ArrayList<>();
            double sum = 0; int n = 0;
            int ring = 0;
            for (double r0 = 1.0; r0 < r; r0 += 1.0, ring++) {
                double r1 = Math.min(r, r0 + 1.0);
                int k = Math.max(1, (int) Math.ceil(r1 * step));
                for (int j = 0; j < k; j++) {
                    Tile t = new Tile();
                    t.r0 = r0; t.r1 = r1; t.ring = ring;
                    t.a0 = i * step + step * j / k; t.a1 = i * step + step * (j + 1) / k;
                    double am = (t.a0 + t.a1) / 2, rm = (r0 + r1) / 2;
                    int x = Mth.floor(c.x + Math.cos(am) * rm), z = Mth.floor(c.z + Math.sin(am) * rm);
                    if (!l.hasChunk(x >> 4, z >> 4)) continue;
                    int y = com.infinitystones.tensura.client.ClientGround.top(l, x, z, c.y, 6);
                    if (y == com.infinitystones.tensura.client.ClientGround.NONE) continue;
                    BlockPos q = new BlockPos(x, y, z);
                    BlockState s = l.getBlockState(q);
                    t.sprite = missing; t.rgb = 0xFFFFFF;
                    List<BakedQuad> quads = mc.getBlockRenderer().getBlockModel(s).getQuads(s, Direction.UP, rnd);
                    if (!quads.isEmpty()) {
                        BakedQuad bq = quads.get(0);
                        t.sprite = bq.getSprite();
                        if (bq.isTinted()) t.rgb = mc.getBlockColors().getColor(s, l, q, bq.getTintIndex()) & 0xFFFFFF;
                    }
                    t.light = LevelRenderer.getLightColor(l, q.above());
                    sum += y + 1; n++;
                    tiles.add(t);
                }
            }
            height[i] = n > 0 ? sum / n : c.y;
            pages.add(tiles);
        }
    }

    /** Turn of page i at time t: 0 lying as ground, PI face down on the next wedge. */
    private float turn(int i, float t) {
        float s = 4 + i * STAGGER;
        if (t < BACK) {
            float k = Mth.clamp((t - s) / FLIP, 0F, 1F);
            float e = 1F - (1F - k) * (1F - k) * (1F - k);
            float bounce = k > 0.85F ? Mth.sin((k - 0.85F) / 0.15F * Mth.PI) * 0.06F : 0F;
            return Mth.PI * Math.min(1F, e) - bounce;
        }
        float b = BACK + (PAGES - 1 - i) * STAGGER;
        float k = Mth.clamp((t - b) / FLIP, 0F, 1F);
        return Mth.PI * (1F - ActFx.ease(k));
    }

    @Override boolean tick(Minecraft mc, ClientLevel l) {
        if (age == 0) seed(l);
        if (age == SLAP - 2 || age == BACK + 4) {
            RandomSource rnd = l.random;
            for (int i = 0; i < 50 * ActFx.density(); i++) {
                double a = rnd.nextDouble() * Math.PI * 2, rr = rnd.nextDouble() * r;
                l.addParticle(new DustParticleOptions(new Vector3f(0.96F, 0.95F, 0.9F), 1.4F), c.x + Math.cos(a) * rr, c.y + 0.4 + rnd.nextDouble(), c.z + Math.sin(a) * rr, 0, 0.05, 0);
            }
        }
        return age < END && !(stopping && age - stopAge > 4);
    }

    @Override float fov(float pt) {
        float t = age + pt - SLAP;
        Entity cam = Minecraft.getInstance().getCameraEntity();
        if (t < 0 || t > 12 || cam == null || cam.getPosition(pt).distanceTo(c) > r + 6) return 1F;
        return 1F - 0.09F * Mth.sin(t / 12F * Mth.PI);
    }

    @Override void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        if (pages.isEmpty() || (stopping && age - stopAge > 4)) return;
        float t = age + pt;
        Matrix4f m = ps.last().pose();
        double step = Math.PI * 2 / PAGES;
        RenderType front = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
        RenderType paper = RenderType.entityCutoutNoCull(ActFx.WHITE);

        // blank paper left where a page lifted off
        VertexConsumer pv = buf.getBuffer(paper);
        for (int i = 0; i < PAGES; i++) {
            if (turn(i, t) <= 0.001F) continue;
            for (Tile tl : pages.get(i)) {
                double y = height[i] + 0.005;
                flat(pv, m, tl.r0, tl.r1, tl.a0, tl.a1, y, PAPER, tl.light);
                if (tl.ring % 2 == 0) flat(pv, m, tl.r0, tl.r0 + 0.07, tl.a0, tl.a1, y + 0.002, LINE, tl.light);
                if (i == 0 && tl.a0 == i * step) flat(pv, m, tl.r0, tl.r1, tl.a0, tl.a0 + 0.06 / Math.max(1, tl.r0), y + 0.003, MARGIN, tl.light);
            }
        }
        // turning pages: paper side
        for (int i = 0; i < PAGES; i++) {
            float th = turn(i, t);
            if (th <= 0.001F) continue;
            for (Tile tl : pages.get(i)) {
                page(pv, m, i, tl, th, -EPS, null, PAPER, tl.light);
                if (tl.ring % 2 == 0) pageStrip(pv, m, i, tl, th, -EPS * 1.6, LINE, tl.light);
            }
        }
        buf.endBatch(paper);
        // turning pages: the ground side
        VertexConsumer fv = buf.getBuffer(front);
        for (int i = 0; i < PAGES; i++) {
            float th = turn(i, t);
            if (th <= 0.001F || th >= Mth.PI - 0.001F) continue;
            for (Tile tl : pages.get(i)) page(fv, m, i, tl, th, EPS, tl.sprite, tl.rgb, tl.light);
        }
        buf.endBatch(front);
    }

    private Vec3 polar(double rho, double a, double y) { return new Vec3(c.x + Math.cos(a) * rho, y, c.z + Math.sin(a) * rho); }

    /** A point of page i's tile, turned by th around the page's leading edge. off: along the page normal. */
    private Vec3 turned(int i, double rho, double a, double th, double off) {
        double a1 = (i + 1) * Math.PI * 2 / PAGES;
        Vec3 d = new Vec3(Math.cos(a1), 0, Math.sin(a1)), n = new Vec3(-Math.sin(a1), 0, Math.cos(a1)), up = new Vec3(0, 1, 0);
        double s = rho * Math.cos(a - a1), w = rho * Math.sin(a - a1);
        Vec3 normal = up.scale(Math.cos(th)).add(n.scale(Math.sin(th)));
        return new Vec3(c.x, height[i] + 0.01, c.z).add(d.scale(s)).add(n.scale(w * Math.cos(th))).add(up.scale(-w * Math.sin(th))).add(normal.scale(off));
    }

    private void page(VertexConsumer vc, Matrix4f m, int i, Tile tl, double th, double off, TextureAtlasSprite sp, int rgb, int light) {
        Vec3 p0 = turned(i, tl.r0, tl.a0, th, off), p1 = turned(i, tl.r1, tl.a0, th, off), p2 = turned(i, tl.r1, tl.a1, th, off), p3 = turned(i, tl.r0, tl.a1, th, off);
        float u0 = sp == null ? 0 : sp.getU0(), u1 = sp == null ? 1 : sp.getU1(), v0 = sp == null ? 0 : sp.getV0(), v1 = sp == null ? 1 : sp.getV1();
        tex(vc, m, p0, u0, v0, rgb, light); tex(vc, m, p1, u1, v0, rgb, light); tex(vc, m, p2, u1, v1, rgb, light); tex(vc, m, p3, u0, v1, rgb, light);
    }

    private void pageStrip(VertexConsumer vc, Matrix4f m, int i, Tile tl, double th, double off, int rgb, int light) {
        Vec3 p0 = turned(i, tl.r0, tl.a0, th, off), p1 = turned(i, tl.r0 + 0.07, tl.a0, th, off), p2 = turned(i, tl.r0 + 0.07, tl.a1, th, off), p3 = turned(i, tl.r0, tl.a1, th, off);
        tex(vc, m, p0, 0, 0, rgb, light); tex(vc, m, p1, 1, 0, rgb, light); tex(vc, m, p2, 1, 1, rgb, light); tex(vc, m, p3, 0, 1, rgb, light);
    }

    private void flat(VertexConsumer vc, Matrix4f m, double r0, double r1, double a0, double a1, double y, int rgb, int light) {
        tex(vc, m, polar(r0, a0, y), 0, 0, rgb, light); tex(vc, m, polar(r1, a0, y), 1, 0, rgb, light);
        tex(vc, m, polar(r1, a1, y), 1, 1, rgb, light); tex(vc, m, polar(r0, a1, y), 0, 1, rgb, light);
    }

    private static void tex(VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, int rgb, int light) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
    }
}
