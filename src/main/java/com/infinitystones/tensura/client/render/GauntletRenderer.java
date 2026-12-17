package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import net.minecraft.util.Mth;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Infinity Gauntlet: gold articulated model (item/gauntlet/base) with six sockets. A socket lights up (full-bright
 * gem + glow) when the wearer carries that stone; otherwise it shows dark, unlit glass. With all six, a golden aura
 * breathes around the hand. Third person is drawn on the arm by {@link GauntletLayer}.
 */
public final class GauntletRenderer extends BlockEntityWithoutLevelRenderer {
    public GauntletRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return; // on the arm (GauntletLayer)
        boolean dormant = ctx == ItemDisplayContext.GROUND || ctx == ItemDisplayContext.FIXED || ctx == ItemDisplayContext.HEAD;
        pose.pushPose();
        if (ctx.firstPerson()) { // a small "kick" when a power fires (GauntletFx.pulse)
            float t = GauntletFx.elapsed();
            if (t >= 0) { // anticipation (pull back), thrust with overshoot, then settle
                float f = t < 0.1F ? -0.35F * (t / 0.1F)
                        : t < 0.28F ? Mth.lerp(easeOutBack((t - 0.1F) / 0.18F), -0.35F, 1F)
                        : (1F - (t - 0.28F) / 0.72F) * (1F - (t - 0.28F) / 0.72F);
                float k = GauntletFx.strongest();
                pose.translate(0.5F, 0.4F, 0.5F);
                pose.translate(0F, 0.04F * f, 0.16F * f);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-12F * f));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(3F * Mth.sin(t * 50F) * k));
                pose.scale(1 + 0.08F * k, 1 + 0.08F * k, 1 + 0.08F * k);
                pose.translate(-0.5F, -0.4F, -0.5F);
            }
        }
        stackMask = com.infinitystones.tensura.skill.GauntletStones.mask(stack); // this very item's sockets (GUI, ground, frame, hand)
        drawing = stack;
        try { render(pose, buf, light, overlay, dormant ? null : Minecraft.getInstance().player, ctx); } finally { stackMask = -1; drawing = ItemStack.EMPTY; }
        pose.popPose();
    }

    private static float easeOutBack(float x) { float c1 = 1.70158F, c3 = c1 + 1; return 1 + c3 * (float) Math.pow(x - 1, 3) + c1 * (float) Math.pow(x - 1, 2); }

    private static ItemStack drawing = ItemStack.EMPTY; // the stack renderByItem is drawing (GUI, ground, frame, hand)
    private static com.infinitystones.tensura.gauntlet.GauntletSkin skin = com.infinitystones.tensura.gauntlet.GauntletSkin.ORIGINAL;

    /** Draws the gauntlet in model space (0..1 block, fingers +Y, back of the hand +Z), in its skin (the Baby has none). */
    public static void render(PoseStack pose, MultiBufferSource buf, int light, int overlay, @Nullable Player holder, ItemDisplayContext ctx) {
        var prev = skin;
        ItemStack worn = !drawing.isEmpty() ? drawing : holder == null ? ItemStack.EMPTY : WornGauntlet.find(holder, true);
        skin = holo.isEmpty() ? com.infinitystones.tensura.gauntlet.GauntletSkin.of(worn) : com.infinitystones.tensura.gauntlet.GauntletSkin.ORIGINAL;
        boolean tech = skin == com.infinitystones.tensura.gauntlet.GauntletSkin.TECH && holoBuf == null; // the Baby's hologram hand, real gems
        if (tech) holoBuf = buf;
        var prevBuf = skinBuf;
        if (fx()) { skinBuf = buf; skinAct = GauntletSkinFx.action(holder); skinMove = GauntletSkinFx.motion(holder); }
        try { body(pose, buf, light, overlay, holder, ctx); } finally { if (tech) holoBuf = null; skin = prev; skinBuf = prevBuf; }
    }

    private static MultiBufferSource skinBuf; // set while drawing a skin with its own hand (GauntletSkinFx)
    private static float skinAct, skinMove;

    /** A skin past Tech draws its own hand, gems and life. */
    private static boolean fx() {
        return holo.isEmpty() && skin.ready && skin.ordinal() > com.infinitystones.tensura.gauntlet.GauntletSkin.TECH.ordinal();
    }

    private static void body(PoseStack pose, MultiBufferSource buf, int light, int overlay, @Nullable Player holder, ItemDisplayContext ctx) {
        if (holder != null && ctx != ItemDisplayContext.GUI && BodyPoseClient.veiled(holder.getId())) return;
        if (!holo.isEmpty() && snapOpen(holder)) { // the Baby's mini gems sit INSIDE the socket bezel, like implanted chips:
            // drawn and flushed before the hologram, so its see-through shell covers them instead of its depth hiding them
            int gm = com.infinitystones.tensura.shard.MiniGauntletItem.mask(holo);
            for (Stone s : Stone.values()) {
                float[] c = VisualLayout.GAUNTLET_SOCKETS.get(s.key);
                if (c != null && (gm & (1 << s.ordinal())) != 0) miniGem(pose, buf, s, c, SUNK, SET_DEPTH);
            }
            if (buf instanceof MultiBufferSource.BufferSource bs) bs.endBatch();
        }
        VertexConsumer vc = buf.getBuffer(Sheets.translucentItemSheet());
        float curl = holder == null ? 0F : GauntletPose.curl(holder);
        float[] snap = holder == null ? null : GauntletPose.snapFingers(holder);
        if (snap != null) fist(pose, vc, light, overlay, snap[0], snap[1], snap[2], snap[3], snap[4]);
        else if (curl < 0.01F) {
            model(pose, vc, light, overlay, "item/gauntlet/base");
            if (!holo.isEmpty()) wires(pose, buf); // the open hand only: the fist pieces move
        }
        else fist(pose, vc, light, overlay, curl);
        int mask = stackMask >= 0 ? stackMask : !holo.isEmpty() ? com.infinitystones.tensura.shard.MiniGauntletItem.mask(holo) : holder == null ? 0 : mask(holder);
        boolean world = GlowFx.inWorld(ctx);
        float time = GlowFx.seconds();
        float gui = ctx == ItemDisplayContext.GUI ? 0.7F : 1F;
        for (Stone s : Stone.values()) {
            float boost = holder == null ? 0F : Math.max(GauntletFx.strength(holder, s.ordinal()), 0.75F * BodyPoseClient.glow(holder.getId(), s.ordinal()));
            boolean set = (mask & (1 << s.ordinal())) != 0;
            if (!set) boost = 0F; // an empty socket stays dark even while that stone's power fires
            boolean lit = set;
            float[] c = VisualLayout.GAUNTLET_SOCKETS.get(s.key);
            if (c != null && set && !holo.isEmpty()) { if (!snapOpen(holder)) miniGem(pose, buf, s, c); } // the Baby holds mini gems (drawn above when the hand is open)
            else if (c != null && holo.isEmpty() && set) { // faceted stone in its socket, crown out; no gem = empty socket, no model (user 13/12)
                pose.pushPose();
                pose.translate(c[0], c[1], c[2] - 0.012F);
                float gs = s == Stone.MIND ? 0.07F : 0.05F;
                if (!fx() || !GauntletSkinFx.gem(skin, pose, buf, s, world, time, boost, gs)) { // the skin's own stone, else the faceted one
                    if (fx()) GauntletSkinFx.gemExtras(skin, pose, buf, s, world, time, gs);
                    pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90F));
                    if (s == Stone.MIND) pose.scale(1.25F, 0.8F, 1.25F); else pose.scale(1F, 0.75F, 1F);
                    GemMesh.draw(pose, buf, s, gs, lit ? 1F : 0F, boost);
                }
                pose.popPose();
            }
            if (lit && c != null) {
                float p = GlowFx.pulse(2.6F, s.ordinal() * 1.1F);
                float size = (s == Stone.MIND ? 0.13F : 0.085F) * (holo.isEmpty() ? 1F : 0.5F); // the Baby's glow hugs its gem
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, c[0], c[1], c[2] + (holo.isEmpty() ? 0.03F : 0.006F), size * (1.6F + 0.4F * p + 3.2F * boost), s.color(), (0.55F + 0.35F * p + 0.9F * boost) * gui * (holo.isEmpty() ? 1F : 0.6F), 0);
                float flare = Math.max(p > 0.6F ? (p - 0.6F) * 1.2F : 0F, boost * 1.3F);
                if (flare > 0) GlowFx.billboard(pose, buf, GlowFx.FLARE, world, c[0], c[1], c[2] + 0.04F, size * (1.8F + 4F * boost), s.color(), flare * gui, time * 0.5F + s.ordinal() + boost * 2F);
                if (boost > 0.05F) // expanding shock ring
                    GlowFx.billboard(pose, buf, GlowFx.SHOCK_RING, world, c[0], c[1], c[2] + 0.05F, size * (2F + 7F * (1 - boost)), s.color(), boost * 0.8F * gui, time);
            }
        }
        if (fx()) GauntletSkinFx.ambient(skin, pose, buf, world, time, skinAct, skinMove, gui);
        if (holder != null && ctx != ItemDisplayContext.GUI) GauntletAura.draw(pose, buf, holder, world);
        if (holder != null && ctx != ItemDisplayContext.GUI) snapBurst(pose, buf, holder, world, time);
        if (mask == 0b111111) {
            float p = GlowFx.pulse(1.4F, 0);
            GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F, 0.55F, 0.6F, 0.7F + 0.08F * p, holo.isEmpty() ? GlowFx.GOLD : 0xFFFFFFFF, (0.16F + 0.14F * p) * gui, 0);
        }
    }

    /**
     * The snap leaving the fingertips (where thumb and middle finger met): a white-hot core, a six-colour starburst,
     * staggered shock rings in the stones' colours. Drawn in the gauntlet's own space, so first and third person match.
     */
    /** Set by the first-person arm while it draws: the burst is scaled for a fist right in front of the eye. */
    public static boolean onScreen;

    private static void snapBurst(PoseStack pose, MultiBufferSource buf, Player holder, boolean world, float time) {
        float s = GauntletPose.sinceSnap(holder);
        if (s < 0 || s > 1.1F) return;
        float x = 0.56F, y = 0.98F, z = 0.62F;
        // on screen the fist sits half a block from the eye: full-size flares would white the whole view and hide the snap
        float k = onScreen ? com.infinitystones.tensura.client.LabTune.f("b.k", 0.32F) : 1F, ki = onScreen ? com.infinitystones.tensura.client.LabTune.f("b.ki", 0.7F) : 1F;
        float grow = 1 - (float) Math.pow(1 - Mth.clamp(s / 0.18F, 0, 1), 3);
        float fade = 1 - Mth.clamp(s / 1.1F, 0, 1);
        float core = Mth.clamp(1 - s / 0.3F, 0, 1);
        if (core > 0) {
            GlowFx.billboard(pose, buf, GlowFx.HALO, world, x, y, z, (0.3F + 1.1F * grow) * k, 0xFFFFFFFF, 1.3F * ki * core * core, 0);
            GlowFx.billboard(pose, buf, GlowFx.FLARE, world, x, y, z, (0.5F + 3F * grow) * k, 0xFFFFF4E0, 1.2F * ki * core, time * 2F);
        }
        Stone[] st = Stone.values();
        for (int i = 0; i < st.length; i++) {
            float spin = i * 1.047F + s * (i % 2 == 0 ? 2.2F : -2.2F);
            GlowFx.billboard(pose, buf, GlowFx.FLARE, world, x, y, z, (0.5F + 3.6F * grow) * (0.8F + 0.08F * i) * k, st[i].color(), 1.2F * ki * fade * fade, spin);
        }
        for (int j = 0; j < 3; j++) {
            float sj = s - j * 0.09F;
            if (sj <= 0) continue;
            float a = 1 - Mth.clamp(sj / 0.75F, 0, 1);
            if (a <= 0) continue;
            GlowFx.billboard(pose, buf, GlowFx.SHOCK_RING, world, x, y, z, (0.3F + 6.5F * (float) Math.pow(sj, 0.6)) * (onScreen ? 0.6F : 1F), j == 0 ? 0xFFFFFFFF : st[(j * 2 + 1) % 6].color(), 1.1F * a, time);
        }
    }

    private static final String[] FINGERS = {"soul", "reality", "space", "power"}; // little finger .. index (x 5, 7, 9, 11 px)

    /**
     * The gauntlet split into palm + finger segments (notes/tools/gauntlet_split.py), each segment turned about its
     * joint: fingers curl toward the palm (-Z) little finger first, the thumb folds across them. curl 0..1.
     */
    private static void fist(PoseStack pose, VertexConsumer vc, int light, int overlay, float curl) {
        float[] f = new float[4];
        for (int i = 0; i < 4; i++) f[i] = Mth.clamp((curl - 0.05F * i) / 0.85F, 0F, 1F);
        fist(pose, vc, light, overlay, f[0], f[1], f[2], f[3], Mth.clamp((curl - 0.25F) / 0.75F, 0F, 1F));
    }

    /** Each finger on its own (little, ring, middle, index) plus the thumb, all 0 open .. 1 closed. */
    private static void fist(PoseStack pose, VertexConsumer vc, int light, int overlay, float little, float ring, float middle, float index, float thumb) {
        float[] fc = {little, ring, middle, index};
        model(pose, vc, light, overlay, "item/gauntlet/palm");
        for (int i = 0; i < FINGERS.length; i++) {
            float c = fc[i];
            float x = (5 + 2 * i) / 16F;
            pose.pushPose();
            joint(pose, x, 11F / 16F, 8.25F / 16F, com.mojang.math.Axis.XP.rotationDegrees(-80F * c));
            segment(pose, vc, light, overlay, FINGERS[i] + "_1");
            joint(pose, x, 14F / 16F, 8.25F / 16F, com.mojang.math.Axis.XP.rotationDegrees(-95F * c));
            segment(pose, vc, light, overlay, FINGERS[i] + "_2");
            joint(pose, x, 15.85F / 16F, 7.48F / 16F, com.mojang.math.Axis.XP.rotationDegrees(-70F * c));
            segment(pose, vc, light, overlay, FINGERS[i] + "_3");
            pose.popPose();
        }
        float t = thumb; // the thumb closes last, over the fingers
        pose.pushPose();
        joint(pose, 12F / 16F, 4.5F / 16F, 8.25F / 16F, com.mojang.math.Axis.YP.rotationDegrees(75F * t));
        joint(pose, 12F / 16F, 4.5F / 16F, 8.25F / 16F, com.mojang.math.Axis.ZP.rotationDegrees(40F * t));
        segment(pose, vc, light, overlay, "thumb_1");
        joint(pose, 14.45F / 16F, 7.81F / 16F, 8.25F / 16F, com.mojang.math.Axis.ZP.rotationDegrees(40F * t));
        segment(pose, vc, light, overlay, "thumb_2");
        pose.popPose();
    }

    private static void joint(PoseStack pose, float x, float y, float z, org.joml.Quaternionf q) {
        pose.translate(x, y, z);
        pose.mulPose(q);
        pose.translate(-x, -y, -z);
    }

    private static void segment(PoseStack pose, VertexConsumer vc, int light, int overlay, String name) {
        model(pose, vc, light, overlay, "item/gauntlet/seg_" + name);
    }

    // --------------------------------------------------------------- Baby Gauntlet: same hand, drawn as a cyan hologram

    /** Set while a Baby Gauntlet is drawn through this renderer (worn on the arm, first or third person). */
    public static ItemStack holo = ItemStack.EMPTY;
    private static MultiBufferSource holoBuf;
    /** The Baby's gem in the open hand: a thicker chip centred on the socket bezel's top (11.5/16), its lower half set in the
     *  glass and its crown ~0.3 px out (user 12/12: "a parte de cima pra fora, como se fosse encaixada"). */
    private static final float SUNK = 0.010F, SET_DEPTH = 1.0F; // thicker chip, crown ~0.7 px out, base still in the bezel (user 13/12: relief showing, like the real gems)

    /** Open hand (no fist, no snap): the socket points match the base model there. */
    private static boolean snapOpen(@Nullable Player holder) {
        return holder == null || (GauntletPose.snapFingers(holder) == null && GauntletPose.curl(holder) < 0.01F);
    }
    private static final net.minecraft.resources.ResourceLocation WHITE = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /**
     * A mini gem set in a Baby Gauntlet socket: the mini gem's own animated sprite (its colour, its ring), lying flat on
     * the back of the hand, full-bright through a vanilla emissive type that shader packs understand.
     */
    public static void miniGem(PoseStack pose, MultiBufferSource buf, Stone s, float[] c) { miniGem(pose, buf, s, c, -0.002F, 0.22F); }

    /** dz: where the gem's centre sits against the socket point (negative = sunk into the socket's bezel). */
    public static void miniGem(PoseStack pose, MultiBufferSource buf, Stone s, float[] c, float dz, float depth) {
        // thick (the sprite's own pixel edges become its sides) and half sunk in the socket: a flat sheet read as a
        // card sticking out of the hand from the side (user 12/12)
        // the mini gem's own model (user 16/12: the faceted big-gem mesh made them look like normal stones). Its
        // thickness follows its size: stretched deep, the sprite's pixel edges read as striped bars (user 13/12).
        float k = s == Stone.MIND ? 0.1F : 0.075F; // the size of the real stone in that socket
        pose.pushPose();
        pose.translate(c[0], c[1], c[2] + dz); // sunk in the socket (user 12/12: "menos flutuando")
        pose.scale(k, k, Math.min(depth, k * 0.6F));
        pose.translate(-0.5F, -0.5F, -0.5F);
        // the item sheet's translucent pass: the one shader packs keep in the first-person hand
        GlowFx.renderModel(GlowFx.baked("item/mini_joia/" + s.key + "_0"), pose, buf.getBuffer(Sheets.translucentItemSheet()),
                GlowFx.FULL, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        pose.popPose();
    }

    /**
     * The Baby's circuit wires, traced over the real surface of the hand (BabyWires, generated), each with a light
     * pulse flowing into the centre socket. A flat ribbon laid on the surface; risers stand across each step.
     */
    private static void wires(PoseStack pose, MultiBufferSource buf) {
        VertexConsumer vc = buf.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(WHITE));
        PoseStack.Pose last = pose.last();
        float t = GlowFx.seconds();
        float hw = 0.011F;
        for (int w = 0; w < BabyWires.PATHS.length; w++) {
            float[] p = BabyWires.PATHS[w];
            int n = p.length / 3;
            float total = 0;
            for (int i = 0; i + 1 < n; i++) total += len(p, i);
            float spark = Mth.frac(t * 0.55F + w * 0.21F) * total, run = 0;
            float wx = 1, wy = 0; // width direction, kept from the last flat run across a riser
            for (int i = 0; i + 1 < n; i++) {
                float ax = p[i * 3], ay = p[i * 3 + 1], az = p[i * 3 + 2], bx = p[i * 3 + 3], by = p[i * 3 + 4], bz = p[i * 3 + 5];
                float dx = bx - ax, dy = by - ay, l = Mth.sqrt(dx * dx + dy * dy);
                if (l > 1e-5F) { wx = -dy / l; wy = dx / l; }
                ribbon(vc, last, ax, ay, az, bx, by, bz, wx * hw, wy * hw, 0.78F, 0.95F, 1F, 0.85F);
                float seg = len(p, i);
                if (spark >= run && spark <= run + seg && seg > 0) {
                    float f = (spark - run) / seg, sx = ax + (bx - ax) * f, sy = ay + (by - ay) * f, sz = Math.max(az, bz) + 0.0015F, d = 0.011F;
                    ribbon(vc, last, sx - d * wy, sy + d * wx, sz, sx + d * wy, sy - d * wx, sz, wx * d, wy * d, 1F, 1F, 1F, 1F);
                }
                run += seg;
            }
        }
    }

    private static float len(float[] p, int i) {
        float dx = p[i * 3 + 3] - p[i * 3], dy = p[i * 3 + 4] - p[i * 3 + 1], dz = p[i * 3 + 5] - p[i * 3 + 2];
        return Mth.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void ribbon(VertexConsumer vc, PoseStack.Pose last, float ax, float ay, float az, float bx, float by, float bz,
                               float ox, float oy, float r, float g, float b, float a) {
        int light = GlowFx.FULL, ov = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        vc.addVertex(last, ax - ox, ay - oy, az).setColor(r, g, b, a).setUv(0, 0).setOverlay(ov).setLight(light).setNormal(last, 0, 0, 1);
        vc.addVertex(last, bx - ox, by - oy, bz).setColor(r, g, b, a).setUv(1, 0).setOverlay(ov).setLight(light).setNormal(last, 0, 0, 1);
        vc.addVertex(last, bx + ox, by + oy, bz).setColor(r, g, b, a).setUv(1, 1).setOverlay(ov).setLight(light).setNormal(last, 0, 0, 1);
        vc.addVertex(last, ax + ox, ay + oy, az).setColor(r, g, b, a).setUv(0, 1).setOverlay(ov).setLight(light).setNormal(last, 0, 0, 1);
    }

    /** Draws the Baby Gauntlet on an arm with every animation of the real one (fist, snap, kick, sockets). */
    public static void renderHolo(ItemStack baby, PoseStack pose, MultiBufferSource buf, int light, int overlay, @Nullable Player holder, ItemDisplayContext ctx) {
        holo = baby; holoBuf = buf;
        try { render(pose, buf, light, overlay, holder, ctx); } finally { holo = ItemStack.EMPTY; holoBuf = null; }
    }

    /** One part of the hand: gold, or (Baby Gauntlet) a steady see-through cyan shell plus a faint pale detail pass. */
    private static void model(PoseStack pose, VertexConsumer vc, int light, int overlay, String path) {
        // the Baby: the real gauntlet's pieces with a hologram texture (notes/tools/baby_gauntlet.py), so it stays a gauntlet
        boolean baby = holoBuf != null;
        if (!baby && skinBuf != null) { // a skin's own hand (GauntletSkinFx): its pieces, a glow layer, its own see-through
            String tail = path.substring("item/gauntlet/".length());
            GauntletSkinFx.piece(skin, "item/gauntlet/" + skin.id + "_" + tail, "item/gauntlet/" + skin.id + "_glow_" + tail,
                    pose, skinBuf, vc, light, overlay, GlowFx.seconds(), skinAct, skinMove);
            return;
        }
        var m = GlowFx.baked(baby ? path.replace("item/gauntlet/", "item/gauntlet/baby_") : path);
        if (holoBuf == null) { GlowFx.renderModel(m, pose, vc, light, overlay, 1F, 1F, 1F, 1F); return; }
        // the see-through look stays fixed (the arm shows inside); a pulsing alpha read as two skins swapping (user 12/12).
        // The life is a slow, smooth shimmer instead: the tint drifts cyan -> pale and the detail pass glows up and down.
        // steady: no breathing tint or alpha (anything that pulses read as blinking, user 12/12)
        int rgb = com.infinitystones.tensura.shard.ShardRules.HOLO_RGB;
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        // depth first (no colour): only the outermost surface gets coloured, not the overlapping pieces' inner faces
        GlowFx.renderModel(m, pose, holoBuf.getBuffer(HoloTypes.depth(WHITE)), GlowFx.FULL, overlay, 1F, 1F, 1F, 1F);
        GlowFx.renderModel(m, pose, holoBuf.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(WHITE)), GlowFx.FULL, overlay, r, g, b, 0.14F);
        // the hologram texture: its faintest texels (40/255) times 0.95 stay well above the shader's 0.1 alpha cutoff
        GlowFx.renderModel(m, pose, holoBuf.getBuffer(Sheets.translucentItemSheet()), GlowFx.FULL, overlay, 0.85F, 0.97F, 1F, 0.95F);
    }

    // --------------------------------------------------------------- which stones the wearer carries (cached per tick)

    private static UUID cachedFor;
    private static long cachedTick = Long.MIN_VALUE;
    private static int cachedMask;
    private static int stackMask = -1; // set while drawing a specific gauntlet stack

    public static int mask(Player p) {
        long tick = p.level().getGameTime();
        if (p.getUUID().equals(cachedFor) && tick == cachedTick) return cachedMask;
        // the sockets show the gems set in the gauntlet being worn, not stones carried loose in the bag (user 11/12)
        int m = com.infinitystones.tensura.skill.GauntletStones.mask(p.getMainHandItem()) | com.infinitystones.tensura.skill.GauntletStones.mask(p.getOffhandItem());
        int[] worn = {m};
        com.infinitystones.tensura.skill.CuriosCompat.forEach(p, st -> worn[0] |= com.infinitystones.tensura.skill.GauntletStones.mask(st));
        m = worn[0];
        cachedFor = p.getUUID(); cachedTick = tick; cachedMask = m;
        return m;
    }
}
