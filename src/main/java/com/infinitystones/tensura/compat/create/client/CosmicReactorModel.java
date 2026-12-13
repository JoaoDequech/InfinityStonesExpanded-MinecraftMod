package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Blockbench-style model for the Cosmic Reactor — CelesTech quality target.
 * Hierarchy: base (static) → containment_ring_x (X rotation) → containment_ring_z (Z rotation).
 * Coils and chamber are children of base. Core is procedural in the renderer.
 *
 * Cube budget: base 34 + ring_x 16 + ring_z 16 + coils 24 + chamber 4 = 94 cubes.
 * Texture atlas: 128x128 pixel art in assets/infinity/textures/block/cosmic_reactor_*.png
 */
public final class CosmicReactorModel {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            InfinityStones.id("cosmic_reactor"), "main");

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ================================================================
        // BASE — 34 cubes
        // ================================================================
        CubeListBuilder b = CubeListBuilder.create();

        // Platform slab
        b.texOffs(0, 0).addBox(-15F, -2F, -15F, 30F, 4F, 30F);       // 1
        b.texOffs(121, 0).addBox(-13F, -2.5F, -13F, 26F, 3F, 26F);    // 2
        b.texOffs(89, 35).addBox(-9F, -1F, -9F, 18F, 2F, 18F);         // 3
        b.texOffs(0, 35).addBox(-11F, -1.5F, -11F, 22F, 1F, 22F);   // 4

        // 6 pillar bases (each 2 cubes = 12)
        float[] px = {13F, 6.5F, -6.5F, -13F, -6.5F, 6.5F};
        float[] pz = {0F, 11.26F, 11.26F, 0F, -11.26F, -11.26F};
        for (int i = 0; i < 6; i++) {
            b.texOffs(40, 59).addBox(px[i] - 2F, -1.5F, pz[i] - 2F, 4F, 1.5F, 4F);
            b.texOffs(98, 59).addBox(px[i] - 1F, -0.5F, pz[i] - 1F, 2F, 3F, 2F);
        }

        // 4 shaft housings
        b.texOffs(107, 59).addBox(-3F, -1.5F, -15F, 6F, 3F, 2F);       // 17
        b.texOffs(107, 59).addBox(-3F, -1.5F, 13F, 6F, 3F, 2F);        // 18
        b.texOffs(107, 59).addBox(13F, -1.5F, -3F, 2F, 3F, 6F);        // 19
        b.texOffs(107, 59).addBox(-15F, -1.5F, -3F, 2F, 3F, 6F);       // 20

        // Gear housing + 4 teeth
        b.texOffs(196, 35).addBox(-4F, -0.5F, -4F, 8F, 1F, 8F);       // 21
        b.texOffs(166, 59).addBox(-5F, -0.25F, -1F, 1F, 0.5F, 2F);    // 22
        b.texOffs(166, 59).addBox(4F, -0.25F, -1F, 1F, 0.5F, 2F);     // 23
        b.texOffs(166, 59).addBox(-1F, -0.25F, -5F, 2F, 0.5F, 1F);    // 24
        b.texOffs(166, 59).addBox(-1F, -0.25F, 4F, 2F, 0.5F, 1F);     // 25

        // 4 energy conduits
        b.texOffs(173, 59).addBox(-10F, -0.75F, -10F, 6F, 0.5F, 1F);   // 26
        b.texOffs(173, 59).addBox(4F, -0.75F, -10F, 6F, 0.5F, 1F);     // 27
        b.texOffs(173, 59).addBox(-10F, -0.75F, 9F, 6F, 0.5F, 1F);     // 28
        b.texOffs(173, 59).addBox(4F, -0.75F, 9F, 6F, 0.5F, 1F);       // 29

        // 4 corner rivets
        b.texOffs(188, 59).addBox(-8F, -0.5F, -14.5F, 1F, 0.5F, 1F);   // 30
        b.texOffs(188, 59).addBox(7F, -0.5F, -14.5F, 1F, 0.5F, 1F);    // 31
        b.texOffs(188, 59).addBox(-8F, -0.5F, 13.5F, 1F, 0.5F, 1F);    // 32
        b.texOffs(188, 59).addBox(7F, -0.5F, 13.5F, 1F, 0.5F, 1F);     // 33

        // Central pedestal cap
        b.texOffs(0, 59).addBox(-3F, -0.25F, -3F, 6F, 0.5F, 6F);    // 34

        PartDefinition base = root.addOrReplaceChild("base", b,
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));

        // ================================================================
        // CONTAINMENT RING X — 16 cubes (8 segments + 8 rune caps)
        // ================================================================
        CubeListBuilder rx = CubeListBuilder.create();
        for (int i = 0; i < 8; i++) {
            float a = (float) Math.toRadians(i * 45);
            float cy = (float) Math.cos(a) * 10F;
            float cz = (float) Math.sin(a) * 10F;
            rx.texOffs(146, 59).addBox(-1.5F, cy - 1F, cz - 1F, 3F, 2F, 2F);
            rx.texOffs(57, 59).addBox(-0.75F, cy - 1.5F, cz - 1.5F, 1.5F, 3F, 3F);
        }
        base.addOrReplaceChild("containment_ring_x", rx,
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));

        // ================================================================
        // CONTAINMENT RING Z — 16 cubes (8 segments + 8 rune caps)
        // ================================================================
        CubeListBuilder rz = CubeListBuilder.create();
        for (int i = 0; i < 8; i++) {
            float a = (float) Math.toRadians(i * 45);
            float cx = (float) Math.cos(a) * 10F;
            float cy = (float) Math.sin(a) * 10F;
            rz.texOffs(124, 59).addBox(cx - 1F, cy - 1F, -1.5F, 2F, 2F, 3F);
            rz.texOffs(135, 59).addBox(cx - 1.5F, cy - 1.5F, -0.75F, 3F, 3F, 1.5F);
        }
        base.addOrReplaceChild("containment_ring_z", rz,
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));

        // ================================================================
        // COILS — 24 cubes (6 per coil × 4 coils)
        // ================================================================
        float[][] coilOffsets = {
                {0F, -10F, 8F},   // north
                {0F, -10F, -8F},  // south
                {8F, -10F, 0F},   // east
                {-8F, -10F, 0F}   // west
        };
        String[] coilNames = {"coil_north", "coil_south", "coil_east", "coil_west"};

        for (int c = 0; c < 4; c++) {
            CubeListBuilder cb = CubeListBuilder.create();
            cb.texOffs(162, 35).addBox(-1.5F, 4F, -1.5F, 3F, 10F, 3F);     // body
            cb.texOffs(68, 59).addBox(-2F, 13F, -2F, 4F, 1.5F, 4F);       // top cap
            cb.texOffs(68, 59).addBox(-2F, 3F, -2F, 4F, 1.5F, 4F);        // bottom cap
            cb.texOffs(193, 59).addBox(-2.5F, 7F, -0.5F, 5F, 1F, 1F);      // winding 1
            cb.texOffs(193, 59).addBox(-2.5F, 9F, -0.5F, 5F, 1F, 1F);      // winding 2
            cb.texOffs(193, 59).addBox(-2.5F, 11F, -0.5F, 5F, 1F, 1F);     // winding 3
            base.addOrReplaceChild(coilNames[c], cb,
                    PartPose.offsetAndRotation(coilOffsets[c][0], coilOffsets[c][1], coilOffsets[c][2], 0F, 0F, 0F));
        }

        // ================================================================
        // CHAMBER — 4 cubes (glass sphere approximation)
        // ================================================================
        CubeListBuilder ch = CubeListBuilder.create();
        ch.texOffs(25, 59).addBox(-3F, -3F, -0.25F, 6F, 6F, 0.5F);
        ch.texOffs(25, 59).addBox(-0.25F, -3F, -3F, 0.5F, 6F, 6F);
        ch.texOffs(175, 35).addBox(-2.5F, -2.5F, -2.5F, 5F, 5F, 5F);
        ch.texOffs(229, 35).addBox(-2F, -2F, -2F, 4F, 4F, 4F);
        base.addOrReplaceChild("chamber", ch,
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));

        // ================================================================
        // CORE — inner energy sphere (rendered with emissive pass)
        // ================================================================
        CubeListBuilder co = CubeListBuilder.create();
        co.texOffs(85, 59).addBox(-1.5F, -1.5F, -1.5F, 3F, 3F, 3F);
        co.texOffs(157, 59).addBox(-1F, -1F, -1F, 2F, 2F, 2F);
        base.addOrReplaceChild("core", co,
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));

        return LayerDefinition.create(mesh, 256, 256); // own region per piece (the old 128 map overlapped)
    }

    private CosmicReactorModel() {}
}