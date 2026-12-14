package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.gauntlet.GauntletSkin;
import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Each gauntlet skin's own hand, gems, idle life and gesture (user 13/12: "animações diferentes e visuais diferentes").
 * Shader packs: everything see-through goes through the item sheet's translucent pass and every glow through
 * {@link GlowFx#billboard} (eyes), the two passes Iris keeps in the first-person hand.
 */
final class GauntletSkinFx {
    private GauntletSkinFx() {}

    /** 0..1 how hard the hand is acting right now: a cast kick or the snap, rising fast and easing out. */
    static float action(@Nullable Player p) {
        if (p == null) return 0;
        float cast = GauntletFx.elapsed(p), snap = GauntletPose.sinceSnap(p);
        float a = cast < 0 ? 0 : cast < 0.15F ? cast / 0.15F : 1 - (cast - 0.15F) / 0.85F;
        float b = snap < 0 || snap > 1.1F ? 0 : snap < 0.12F ? snap / 0.12F : 1 - (snap - 0.12F) / 0.98F;
        return Mth.clamp(Math.max(a, b), 0, 1);
    }

    /** 0..1 how fast the wearer moves (the Cloud hand thins out while running, and comes back when still). */
    static float motion(@Nullable Player p) {
        if (p == null) return 0;
        var v = p.getDeltaMovement();
        return Mth.clamp((float) Math.sqrt(v.x * v.x + v.z * v.z) / 0.28F - 0.25F, 0, 1);
    }

    private static float hash(int i) { int h = i * 0x27d4eb2d; h ^= h >>> 15; h *= 0x85ebca6b; h ^= h >>> 13; return (h & 0xFFFF) / 65535F; }

    // ---------------------------------------------------------------- the hand

    /**
     * One piece of the hand in this skin. {@code skinPath}: the piece's model in the skin, {@code glowPath}: its glow layer.
     * Solid skins use {@code solid} (the caller's own consumer), see-through ones the translucent item sheet.
     */
    static void piece(GauntletSkin k, String skinPath, String glowPath, PoseStack pose, MultiBufferSource buf, VertexConsumer solid,
                      int light, int overlay, float t, float act, float move) {
        var m = GlowFx.baked(skinPath);
        switch (k) {
            case CLOUD -> { // a hand of living cloud: thins to vapour while running or when it acts, then gathers back
                float a = 0.82F * (1 - 0.8F * Math.max(act, move));
                if (a > 0.04F) seeThrough(m, pose, buf, light, overlay, 1F, 1F, 1F, a);
            }
            case CRYSTAL -> {
                seeThrough(m, pose, buf, light, overlay, 1F, 1F, 1F, 0.66F);
                glow(glowPath, pose, buf, overlay, 0.45F + 0.35F * GlowFx.pulse(1.7F, 0) + 0.6F * act);
            }
            case SPECTRAL -> { // a ghost's hand: flickers, and fades almost away for an instant when it acts
                float flick = 0.85F + 0.15F * Mth.sin(t * 13F) * Mth.sin(t * 3.1F);
                float a = (0.58F * flick) * (1 - 0.7F * act);
                seeThrough(m, pose, buf, light, overlay, 0.9F, 1F, 0.95F, Math.max(0.12F, a));
                glow(glowPath, pose, buf, overlay, 0.35F + 0.25F * flick + 0.5F * act);
            }
            default -> { // Cosmic, Forge, Living: solid, with a breathing glow layer
                GlowFx.renderModel(m, pose, solid, light, overlay, 1F, 1F, 1F, 1F);
                float g = switch (k) {
                    case FORGE -> 0.55F + 0.3F * GlowFx.pulse(0.9F, 0) + 0.5F * act;      // molten seams breathe like coals
                    case COSMIC -> 0.6F + 0.25F * GlowFx.pulse(0.5F, 1) + 0.4F * act;
                    default -> 0.25F + 0.15F * GlowFx.pulse(0.6F, 2) + 0.4F * act;          // living: the moss glows faintly
                };
                glow(glowPath, pose, buf, overlay, g);
            }
        }
    }

    private static final net.minecraft.resources.ResourceLocation WHITE = net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /** See-through hand: depth first (no colour), so only the outer surface shows, not the overlapping pieces inside (as the Baby). */
    private static void seeThrough(net.minecraft.client.resources.model.BakedModel m, PoseStack pose, MultiBufferSource buf, int light, int overlay,
                                   float r, float g, float b, float a) {
        GlowFx.renderModel(m, pose, buf.getBuffer(HoloTypes.depth(WHITE)), GlowFx.FULL, overlay, 1F, 1F, 1F, 1F);
        GlowFx.renderModel(m, pose, buf.getBuffer(Sheets.translucentItemSheet()), light, overlay, r, g, b, a);
    }

    private static void glow(String path, PoseStack pose, MultiBufferSource buf, int overlay, float a) {
        if (a <= 0.02F) return;
        GlowFx.renderModel(GlowFx.baked(path), pose, buf.getBuffer(Sheets.translucentItemSheet()), GlowFx.FULL, overlay, 1F, 1F, 1F, Mth.clamp(a, 0, 1));
    }

    // ---------------------------------------------------------------- the gems (only while set in the gauntlet)

    /** Draws the stone in its socket in this skin's form. False = the skin keeps the faceted gem. Pose: at the socket. */
    static boolean gem(GauntletSkin k, PoseStack pose, MultiBufferSource buf, Stone s, boolean world, float t, float boost, float size) {
        int c = s.color();
        float ph = s.ordinal() * 1.7F;
        switch (k) {
            case CLOUD -> { // a drop of liquid light with vapour swirling round it
                float wob = 1 + 0.12F * Mth.sin(t * 3.3F + ph);
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0, 0, 0.015F, size * 1.5F * wob, c, 1F, 0);
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0, 0, 0.02F, size * 0.7F, 0xFFFFFFFF, 0.8F, 0);
                for (int i = 0; i < 3; i++) {
                    float a = t * (1.6F + i * 0.4F) + ph + i * 2.1F;
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, Mth.cos(a) * size * 1.3F, Mth.sin(a) * size * 1.3F, 0.025F, size * 0.45F, c, 0.6F, 0);
                }
                return true;
            }
            case COSMIC -> { // a small star: a white core and a slow four-point flare in the stone's colour
                GlowFx.billboard(pose, buf, GlowFx.FLARE, world, 0, 0, 0.02F, size * (2.4F + 0.5F * GlowFx.pulse(2F, ph)), c, 0.9F + boost, t * 0.4F + ph);
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0, 0, 0.022F, size * 0.8F, 0xFFFFFFFF, 1F, 0);
                return true;
            }
            case SPECTRAL -> { // a ghost flame: three flickering tongues rising from the socket
                for (int i = 0; i < 3; i++) {
                    float f = 0.7F + 0.3F * Mth.sin(t * 9F + ph + i * 1.3F);
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.004F * Mth.sin(t * 5F + i), size * (0.2F + i * 0.75F), 0.02F, size * (1.3F - i * 0.35F) * f, c, 0.85F - i * 0.2F, 0);
                }
                return true;
            }
            default -> { return false; } // Crystal (prism), Forge (molten gem), Living (seed): the faceted gem, lit by extras()
        }
    }

    /** Light around a skin's faceted gem: Crystal's inner light, Forge's heat, Living's soft bloom. Pose: at the socket. */
    static void gemExtras(GauntletSkin k, PoseStack pose, MultiBufferSource buf, Stone s, boolean world, float t, float size) {
        int c = s.color();
        switch (k) {
            case CRYSTAL -> GlowFx.billboard(pose, buf, GlowFx.FLARE, world, 0, 0, 0.03F, size * 2.2F, 0xFFFFFFFF, 0.35F + 0.3F * GlowFx.pulse(2.5F, s.ordinal()), t * 0.3F);
            case FORGE -> GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0, 0, 0.025F, size * (2.2F + 0.4F * GlowFx.pulse(1.2F, s.ordinal())), 0xFFFF8A2A, 0.55F, 0);
            case LIVING -> GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0, 0, 0.025F, size * 2F, c, 0.4F + 0.2F * GlowFx.pulse(0.8F, s.ordinal()), 0);
            default -> { }
        }
    }

    // ---------------------------------------------------------------- idle life and the gesture (model space, 0..1)

    static void ambient(GauntletSkin k, PoseStack pose, MultiBufferSource buf, boolean world, float t, float act, float move, float gui) {
        switch (k) {
            case CLOUD -> { // puffs drifting round the hand; when it acts or runs they blow outward, then gather back
                float spread = 1 + 1.6F * Math.max(act, move);
                for (int i = 0; i < 12; i++) {
                    float a = t * (0.25F + 0.15F * hash(i)) + i * 0.52F;
                    float x = 0.5F + Mth.cos(a) * 0.28F * spread, y = 0.25F + 0.7F * hash(i + 40) + 0.04F * Mth.sin(t + i), z = 0.62F + Mth.sin(a) * 0.18F * spread;
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, x, y, z, (0.09F + 0.05F * hash(i + 7)) * (1 + 0.5F * act), 0xFFEFF4FF, (0.16F + 0.18F * act) * gui, 0);
                }
            }
            case COSMIC -> { // twinkling stars just off the surface, a faint nebula behind; the gesture throws a star burst
                for (int i = 0; i < 9; i++) {
                    float tw = Mth.clamp(Mth.sin(t * (1.1F + hash(i)) + i * 2.3F), 0, 1);
                    GlowFx.billboard(pose, buf, GlowFx.FLARE, world, 0.15F + 0.7F * hash(i), 0.15F + 0.85F * hash(i + 11), 0.76F + 0.05F * hash(i + 23),
                            0.04F + 0.03F * tw, i % 3 == 0 ? 0xFFB8A6FF : 0xFFFFFFFF, tw * 0.9F * gui, t * 0.2F + i);
                }
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F, 0.55F, 0.55F, 0.75F, 0xFF4A2A9A, 0.12F * gui, 0);
                if (act > 0.02F) GlowFx.billboard(pose, buf, GlowFx.SHOCK_RING, world, 0.5F, 0.6F, 0.75F, 0.3F + 0.9F * (1 - act), 0xFFB8A6FF, act * 0.8F * gui, t);
            }
            case CRYSTAL -> { // glints run over the facets; the gesture flashes a white ring
                for (int i = 0; i < 5; i++) {
                    float f = Mth.clamp(Mth.sin(t * 2.2F + i * 1.9F) * 3 - 2, 0, 1);
                    GlowFx.billboard(pose, buf, GlowFx.FLARE, world, 0.2F + 0.6F * hash(i + 3), 0.2F + 0.8F * hash(i + 17), 0.77F, 0.08F, 0xFFFFFFFF, f * gui, t);
                }
                if (act > 0.02F) GlowFx.billboard(pose, buf, GlowFx.SHOCK_RING, world, 0.5F, 0.6F, 0.75F, 0.25F + 0.8F * (1 - act), 0xFFE8F6FF, act * gui, 0);
            }
            case FORGE -> { // embers rising off the hand; the gesture throws a shower of sparks
                int n = 8 + (int) (14 * act);
                for (int i = 0; i < n; i++) {
                    float life = (t * (0.35F + 0.3F * hash(i)) + hash(i + 50)) % 1F;
                    float x = 0.25F + 0.5F * hash(i + 9) + 0.06F * Mth.sin(t * 3 + i), y = 0.3F + life * (0.9F + act), z = 0.55F + 0.3F * hash(i + 31);
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, x, y, z, 0.03F + 0.02F * act, life < 0.5F ? 0xFFFFC060 : 0xFFFF6A1A, (1 - life) * 0.9F * gui, 0);
                }
                GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F, 0.5F, 0.6F, 0.6F, 0xFFFF6A1A, (0.1F + 0.25F * act) * gui, 0);
            }
            case SPECTRAL -> { // wisps leaving the hand and fading upward
                for (int i = 0; i < 7; i++) {
                    float life = (t * 0.3F + hash(i + 70)) % 1F;
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.25F + 0.5F * hash(i) + 0.05F * Mth.sin(t * 2 + i), 0.4F + life * 0.9F, 0.6F + 0.2F * hash(i + 5),
                            0.06F + 0.05F * life, 0xFFCFFFE8, (1 - life) * (0.35F + 0.4F * act) * gui, 0);
                }
            }
            case LIVING -> { // fireflies and spores drifting round it; the gesture blooms
                for (int i = 0; i < 7; i++) {
                    float a = t * (0.4F + 0.2F * hash(i)) + i;
                    float on = Mth.clamp(Mth.sin(t * 1.5F + i * 2.7F) * 2, 0, 1);
                    GlowFx.billboard(pose, buf, GlowFx.HALO, world, 0.5F + Mth.cos(a) * 0.35F, 0.3F + 0.7F * hash(i + 4) + 0.05F * Mth.sin(t * 2 + i), 0.62F + Mth.sin(a) * 0.2F,
                            0.035F, 0xFFD8FF7A, on * 0.8F * gui, 0);
                }
                if (act > 0.02F) GlowFx.billboard(pose, buf, GlowFx.SHOCK_RING, world, 0.5F, 0.6F, 0.75F, 0.25F + 0.8F * (1 - act), 0xFF8CE05A, act * 0.8F * gui, 0);
            }
            default -> { }
        }
    }
}
