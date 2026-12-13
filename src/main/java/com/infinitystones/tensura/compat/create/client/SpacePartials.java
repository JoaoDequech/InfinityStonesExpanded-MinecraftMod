package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.InfinityStones;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/** Moving parts of the Space-line machines; created at mod construction so Flywheel bakes them with the other models. */
public final class SpacePartials {
    public static final PartialModel[] VAULT_LOCK = new PartialModel[3], VAULT_DIAL = new PartialModel[3];
    public static PartialModel EMITTER, ROTOR, DUST, NEEDLE, IRIS, CLAW, RING;
    /** Reality line (same baking path). */
    public static PartialModel DISTILLER_ROTOR, DISTILLER_HAZE, DISTILLER_NEEDLE, FAN_PROPELLER, UNCRAFTER_RING, UNCRAFTER_ARMS, PRESS_HEAD, CHROMA_WHISK, CHROMA_LIQUID, LATHE_TABLE, LATHE_ARM, LATHE_BLADE, TRANSMUTER_RING_A, TRANSMUTER_RING_B, GROVE_BLOOM, LAW_CRYSTAL, PAINTER_GLOBE, PRINTER_HEAD, AETHER_VALVE_POINTER;

    public static void init() {
        EMITTER = PartialModel.of(InfinityStones.id("block/space/ring_emitter"));
        ROTOR = PartialModel.of(InfinityStones.id("block/space/condenser_rotor"));
        DUST = PartialModel.of(InfinityStones.id("block/space/condenser_dust"));
        NEEDLE = PartialModel.of(InfinityStones.id("block/space/condenser_needle"));
        IRIS = PartialModel.of(InfinityStones.id("block/space/controller_iris"));
        CLAW = PartialModel.of(InfinityStones.id("block/space/socket_claw"));
        RING = PartialModel.of(InfinityStones.id("block/space/socket_ring"));
        DISTILLER_ROTOR = PartialModel.of(InfinityStones.id("block/reality/distiller_rotor"));
        DISTILLER_HAZE = PartialModel.of(InfinityStones.id("block/reality/distiller_haze"));
        DISTILLER_NEEDLE = PartialModel.of(InfinityStones.id("block/reality/distiller_needle"));
        FAN_PROPELLER = PartialModel.of(InfinityStones.id("block/reality/fan_propeller"));
        UNCRAFTER_RING = PartialModel.of(InfinityStones.id("block/reality/uncrafter_ring"));
        UNCRAFTER_ARMS = PartialModel.of(InfinityStones.id("block/reality/uncrafter_arms"));
        PRESS_HEAD = PartialModel.of(InfinityStones.id("block/reality/press_head"));
        CHROMA_WHISK = PartialModel.of(InfinityStones.id("block/reality/chroma_whisk"));
        CHROMA_LIQUID = PartialModel.of(InfinityStones.id("block/reality/chroma_liquid"));
        LATHE_TABLE = PartialModel.of(InfinityStones.id("block/reality/lathe_table"));
        PAINTER_GLOBE = PartialModel.of(InfinityStones.id("block/reality/painter_globe"));
        PRINTER_HEAD = PartialModel.of(InfinityStones.id("block/reality/printer_head"));
        LAW_CRYSTAL = PartialModel.of(InfinityStones.id("block/reality/law_crystal"));
        GROVE_BLOOM = PartialModel.of(InfinityStones.id("block/reality/grove_bloom"));
        TRANSMUTER_RING_A = PartialModel.of(InfinityStones.id("block/reality/transmuter_ring_a"));
        TRANSMUTER_RING_B = PartialModel.of(InfinityStones.id("block/reality/transmuter_ring_b"));
        LATHE_ARM = PartialModel.of(InfinityStones.id("block/reality/lathe_arm"));
        LATHE_BLADE = PartialModel.of(InfinityStones.id("block/reality/lathe_blade"));
        AETHER_VALVE_POINTER = PartialModel.of(InfinityStones.id("block/reality/aether_valve_pointer"));
        for (int w = 1; w <= 3; w++) {
            VAULT_LOCK[w - 1] = PartialModel.of(InfinityStones.id("block/space_vault/lock_" + w));
            VAULT_DIAL[w - 1] = PartialModel.of(InfinityStones.id("block/space_vault/dial_" + w));
        }
    }

    private SpacePartials() {}
}
