package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Blockbench-style model for the Stellar Crucible — CelesTech quality target.
 * Hierarchy: base (static) → ring_outer (Y slow) → ring_middle (Y medium inverse)
 *          → ring_inner (Y fast) → gem (pulse) → star_core (billboard, WORKING only).
 *
 * Total cube count: 86 (base 30 + outer 24 + middle 16 + inner 12 + gem 4 + star 0 billboard-only).
 * Texture atlas: 128x128 pixel art in assets/infinity/textures/block/stellar_crucible_*.png
 * Animation is driven entirely by the renderer via RPM, not setupAnim().
 */
public final class StellarCrucibleModel {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            InfinityStones.id("stellar_crucible"), "main");

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ================================================================
        // BASE (static octagonal platform with shaft inputs, gears, trim)
        // 30 cubes
        // ================================================================
        CubeListBuilder baseBuilder = CubeListBuilder.create();

        // Main platform slab 32x4x32
        baseBuilder.texOffs(0, 0).addBox(-16F, -2F, -16F, 32F, 4F, 32F);
        // Inner raised ring 28x5x28
        baseBuilder.texOffs(129, 0).addBox(-14F, -2.5F, -14F, 28F, 5F, 28F);
        // Core platform 22x2x22
        baseBuilder.texOffs(97, 37).addBox(-11F, -1F, -11F, 22F, 2F, 22F);
        // Decorative trim ring 24x1x24
        baseBuilder.texOffs(0, 37).addBox(-12F, -1.5F, -12F, 24F, 1F, 24F);

        // Corner bolts (4 corners)
        baseBuilder.texOffs(50, 63).addBox(-15F, -1F, -15F, 4F, 1F, 4F);
        baseBuilder.texOffs(50, 63).addBox(11F, -1F, -15F, 4F, 1F, 4F);
        baseBuilder.texOffs(50, 63).addBox(-15F, -1F, 11F, 4F, 1F, 4F);
        baseBuilder.texOffs(50, 63).addBox(11F, -1F, 11F, 4F, 1F, 4F);

        // Shaft input housings (4 cardinal directions)
        baseBuilder.texOffs(67, 63).addBox(-3F, -1.5F, -16F, 6F, 3F, 2F);
        baseBuilder.texOffs(67, 63).addBox(-3F, -1.5F, 14F, 6F, 3F, 2F);
        baseBuilder.texOffs(67, 63).addBox(14F, -1.5F, -3F, 2F, 3F, 6F);
        baseBuilder.texOffs(67, 63).addBox(-16F, -1.5F, -3F, 2F, 3F, 6F);

        // Shaft caps (4)
        baseBuilder.texOffs(117, 63).addBox(-2F, -1F, -14F, 4F, 2F, 1F);
        baseBuilder.texOffs(117, 63).addBox(-2F, -1F, 13F, 4F, 2F, 1F);
        baseBuilder.texOffs(117, 63).addBox(13F, -1F, -2F, 1F, 2F, 4F);
        baseBuilder.texOffs(117, 63).addBox(-14F, -1F, -2F, 1F, 2F, 4F);

        // Corner accent plates (4)
        baseBuilder.texOffs(50, 63).addBox(10F, -0.5F, -11F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(50, 63).addBox(-11F, -0.5F, -11F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(50, 63).addBox(10F, -0.5F, 10F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(50, 63).addBox(-11F, -0.5F, 10F, 1F, 0.5F, 1F);

        // Edge rivets (8 positions along perimeter)
        baseBuilder.texOffs(144, 63).addBox(-8F, -0.5F, -15.5F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(7F, -0.5F, -15.5F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(-8F, -0.5F, 14.5F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(7F, -0.5F, 14.5F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(14.5F, -0.5F, -8F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(14.5F, -0.5F, 7F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(-15.5F, -0.5F, -8F, 1F, 0.5F, 1F);
        baseBuilder.texOffs(144, 63).addBox(-15.5F, -0.5F, 7F, 1F, 0.5F, 1F);

        // Central gear housing (visible through gaps)
        baseBuilder.texOffs(186, 37).addBox(-4F, -0.5F, -4F, 8F, 1F, 8F);
        // Gear teeth stubs (4)
        baseBuilder.texOffs(128, 63).addBox(-5F, -0.25F, -1F, 1F, 0.5F, 2F);
        baseBuilder.texOffs(128, 63).addBox(4F, -0.25F, -1F, 1F, 0.5F, 2F);
        baseBuilder.texOffs(128, 63).addBox(-1F, -0.25F, -5F, 2F, 0.5F, 1F);
        baseBuilder.texOffs(128, 63).addBox(-1F, -0.25F, 4F, 2F, 0.5F, 1F);

        PartDefinition base = root.addOrReplaceChild("base", baseBuilder,
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));

        // ================================================================
        // RING OUTER (8 segments + 8 arcs + 8 rune pillars = 24 cubes)
        // Y slow rotation (0.5x RPM)
        // ================================================================
        CubeListBuilder outerBuilder = CubeListBuilder.create();

        // 8 main segments at radius ~12
        for (int i = 0; i < 8; i++) {
            float angle = (float) Math.toRadians(i * 45);
            float cx = (float) Math.cos(angle) * 12F;
            float cz = (float) Math.sin(angle) * 12F;
            // Segment block
            outerBuilder.texOffs(0, 63).addBox(cx - 3F, 6F, cz - 1.5F, 6F, 3F, 3F);
            // Rune pillar on top of segment
            outerBuilder.texOffs(19, 63).addBox(cx - 0.75F, 5.5F, cz - 0.75F, 1.5F, 4F, 1.5F);
        }

        // 8 connector arcs between segments
        for (int i = 0; i < 8; i++) {
            float angle = (float) Math.toRadians(i * 45 + 22.5);
            float cx = (float) Math.cos(angle) * 12F;
            float cz = (float) Math.sin(angle) * 12F;
            outerBuilder.texOffs(97, 63).addBox(cx - 1.5F, 6.5F, cz - 1F, 3F, 2F, 2F);
        }

        base.addOrReplaceChild("ring_outer", outerBuilder,
                PartPose.offsetAndRotation(0F, -8F, 0F, 0F, 0F, 0F));

        // ================================================================
        // RING MIDDLE (4 arms + 4 rune caps top + 4 rune caps bottom + 4 cross braces = 16 cubes)
        // Y medium inverse rotation (0.75x RPM)
        // ================================================================
        CubeListBuilder midBuilder = CubeListBuilder.create();

        for (int i = 0; i < 4; i++) {
            float angle = (float) Math.toRadians(i * 90 + 45);
            float cx = (float) Math.cos(angle) * 8F;
            float cz = (float) Math.sin(angle) * 8F;
            // Main arm vertical
            midBuilder.texOffs(219, 37).addBox(cx - 1F, 5F, cz - 1F, 2F, 6F, 2F);
            // Rune cap top
            midBuilder.texOffs(84, 63).addBox(cx - 1.5F, 10F, cz - 1.5F, 3F, 1.5F, 3F);
            // Rune cap bottom
            midBuilder.texOffs(84, 63).addBox(cx - 1.5F, 5F, cz - 1.5F, 3F, 1.5F, 3F);
            // Cross brace connecting to next arm
            float nextAngle = (float) Math.toRadians(((i + 1) % 4) * 90 + 45);
            float ncx = (float) Math.cos(nextAngle) * 8F;
            float ncz = (float) Math.sin(nextAngle) * 8F;
            float midX = (cx + ncx) * 0.5F;
            float midZ = (cz + ncz) * 0.5F;
            midBuilder.texOffs(149, 63).addBox(midX - 1F, 7.5F, midZ - 0.5F, 2F, 1F, 1F);
        }

        base.addOrReplaceChild("ring_middle", midBuilder,
                PartPose.offsetAndRotation(0F, -8F, 0F, 0F, 0F, 0F));

        // ================================================================
        // RING INNER (4 claws + 4 tips + 4 rune details = 12 cubes)
        // Y fast rotation (1.0x RPM)
        // ================================================================
        CubeListBuilder innerBuilder = CubeListBuilder.create();

        for (int i = 0; i < 4; i++) {
            float angle = (float) Math.toRadians(i * 90);
            float cx = (float) Math.cos(angle) * 4F;
            float cz = (float) Math.sin(angle) * 4F;
            // Claw vertical bar
            innerBuilder.texOffs(28, 63).addBox(cx - 0.75F, 6F, cz - 0.75F, 1.5F, 4F, 1.5F);
            // Claw tip (angled inward toward gem)
            float tipCx = cx * 0.7F;
            float tipCz = cz * 0.7F;
            innerBuilder.texOffs(108, 63).addBox(tipCx - 1F, 9F, tipCz - 1F, 2F, 1.5F, 2F);
            // Rune detail on claw
            innerBuilder.texOffs(156, 63).addBox(cx - 0.5F, 7.5F, cz - 0.5F, 1F, 1F, 1F);
        }

        PartDefinition ringInner = base.addOrReplaceChild("ring_inner", innerBuilder,
                PartPose.offsetAndRotation(0F, -8F, 0F, 0F, 0F, 0F));

        // ================================================================
        // GEM (floating crystal, child of ring_inner, pulses)
        // 4 cubes
        // ================================================================
        ringInner.addOrReplaceChild("gem", CubeListBuilder.create()
                // Outer crystal shell 4x4x4
                .texOffs(228, 37).addBox(-2F, 6F, -2F, 4F, 4F, 4F)
                // Inner crystal core 3x3x3
                .texOffs(37, 63).addBox(-1.5F, 6.5F, -1.5F, 3F, 3F, 3F)
                // Top facet
                .texOffs(135, 63).addBox(-1F, 9.5F, -1F, 2F, 1F, 2F)
                // Bottom facet
                .texOffs(135, 63).addBox(-1F, 5.5F, -1F, 2F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));

        // ================================================================
        // STAR CORE (mini-sol billboard, child of gem, visible only when WORKING)
        // Rendered as crossed planes in the renderer, not as cubes in the model.
        // The renderer draws a procedural billboard quad, so no cubes here.
        // ================================================================
        // No cubes added — star is rendered procedurally in StellarCrucibleRenderer.

        return LayerDefinition.create(mesh, 256, 256); // own region per piece (the old 128 map overlapped)
    }

    private StellarCrucibleModel() {}
}