package com.infinitystones.tensura.compat.create;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Crafting materials for Create machines and the Infinity Forge. Always registered regardless
 * of whether Create is installed, so client/server registries stay in sync in all modpacks.
 */
public final class CreateItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(InfinityStones.MOD_ID);

    public static final DeferredItem<Item> COSMIC_CRYSTAL = ITEMS.register("cosmic_crystal",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE).fireResistant()));

    public static final DeferredItem<Item> COSMIC_GEAR = ITEMS.register("cosmic_gear",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE).fireResistant()));

    /** Space line: the dust its machines count in. */
    public static final DeferredItem<Item> VOID_DUST = ITEMS.register("void_dust",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    /** Right-click one Fold Ring controller, then another, to link the two rings. */
    public static final DeferredItem<Item> FOLD_CARD = ITEMS.register("fold_card",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // --- Reality line: the dust and the parts of its production chain ---
    public static final DeferredItem<Item> AETHER_DUST = ITEMS.register("aether_dust", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CRIMSON_ALLOY = ITEMS.register("crimson_alloy", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CRIMSON_SHEET = ITEMS.register("crimson_sheet", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> AETHER_PANE = ITEMS.register("aether_pane", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> REALITY_LENS = ITEMS.register("reality_lens", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> UNWEAVING_CORE = ITEMS.register("unweaving_core", () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> REALITY_MECHANISM = ITEMS.register("reality_mechanism", () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    /** Transitional item for the Aether Tank sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> AETHER_TANK_UNFINISHED = ITEMS.register("aether_tank_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Space line: Spatial Compressor chain ---
    /** Transitional part for the Spatial Compressor sequenced assembly. */
    public static final DeferredItem<Item> SPATIAL_PRESS_PLATE = ITEMS.register("spatial_press_plate",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Transitional item for the Spatial Compressor sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> SPATIAL_COMPRESSOR_UNFINISHED = ITEMS.register("spatial_compressor_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));
    /** 9 identical blocks compressed into one logistics item; decompresses back on exit. */
    public static final DeferredItem<Item> FOLDED_BLOCK = ITEMS.register("folded_block",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    // --- Space line: Fold Belt Gate chain ---
    /** Transitional item for the Fold Belt Gate sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> FOLD_BELT_GATE_UNFINISHED = ITEMS.register("fold_belt_gate_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Space line: Gravity Well chain ---
    /** Intermediate crafting component for the Gravity Well. */
    public static final DeferredItem<Item> GRAVITON_MIXTURE = ITEMS.register("graviton_mixture",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Intermediate crafting component for the Gravity Well. */
    public static final DeferredItem<Item> GRAVITON_LENS = ITEMS.register("graviton_lens",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Transitional item for the Gravity Well sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> GRAVITY_WELL_UNFINISHED = ITEMS.register("gravity_well_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));
    /** Transitional item for the Fold Elevator sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> FOLD_ELEVATOR_UNFINISHED = ITEMS.register("fold_elevator_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));
    /** Transitional item for the Fold Bulwark sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> FOLD_BULWARK_UNFINISHED = ITEMS.register("fold_bulwark_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Space line: Stellar Cartographer chain ---
    /** Pressing: Glass Pane + Void Dust → Star Chart Film. */
    public static final DeferredItem<Item> STAR_CHART_FILM = ITEMS.register("star_chart_film",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Deploying: Star Chart Film + Brass Casing → Cartographer Frame. */
    public static final DeferredItem<Item> CARTOGRAPHER_FRAME = ITEMS.register("cartographer_frame",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Filling: Cartographer Frame + 300 mB Void Dust fluid → Cartographer Lens Assembly. */
    public static final DeferredItem<Item> CARTOGRAPHER_LENS_ASSEMBLY = ITEMS.register("cartographer_lens_assembly",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    /** Transitional item for the Stellar Cartographer sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> CARTOGRAPHER_CORE = ITEMS.register("cartographer_core",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    /** Transitional item for the Stellar Cartographer sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> STELLAR_CARTOGRAPHER_UNFINISHED = ITEMS.register("stellar_cartographer_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));


    // --- Space line: additional sequenced assembly transitional items ---
    /** Transitional item for the Void Condenser Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> VOID_CONDENSER_UNFINISHED = ITEMS.register("void_condenser_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Space Tank Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> SPACE_TANK_UNFINISHED = ITEMS.register("space_tank_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Space Vault Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> SPACE_VAULT_UNFINISHED = ITEMS.register("space_vault_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Fold Controller Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> FOLD_CONTROLLER_UNFINISHED = ITEMS.register("fold_controller_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Fold Port Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> FOLD_PORT_UNFINISHED = ITEMS.register("fold_port_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Stone Socket Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> STONE_SOCKET_UNFINISHED = ITEMS.register("stone_socket_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Transitional item for the Cosmic Reactor Unfinished sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> COSMIC_REACTOR_UNFINISHED = ITEMS.register("cosmic_reactor_unfinished",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Time line: Chronal Grinder chain ---
    /** Time line: the sand its machines produce. */
    public static final DeferredItem<Item> CHRONAL_SAND = ITEMS.register("chronal_sand",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Rare byproduct of the Chronal Grinder (10% chance); ingredient for T3 Time machines. */
    public static final DeferredItem<Item> CHRONAL_SHARD = ITEMS.register("chronal_shard",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    /** Transitional item for the Chronal Grinder sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> CHRONAL_GRINDER_UNFINISHED = ITEMS.register("unfinished_chronal_grinder",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Time line: Temporal Chime chain ---
    /** Intermediate: bell + chronal sand via Deployer. */
    public static final DeferredItem<Item> TEMPORAL_BELL = ITEMS.register("temporal_bell",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    /** Intermediate: temporal bell + chronal dust fluid via Filling. */
    public static final DeferredItem<Item> TEMPORAL_CHIME_CORE = ITEMS.register("temporal_chime_core",
            () -> new Item(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    /** Transitional item for the Temporal Chime sequenced assembly; never craftable by hand. */
    public static final DeferredItem<Item> TEMPORAL_CHIME_UNFINISHED = ITEMS.register("unfinished_temporal_chime",
            () -> new Item(new Item.Properties().stacksTo(1)));

    private CreateItems() {}
}