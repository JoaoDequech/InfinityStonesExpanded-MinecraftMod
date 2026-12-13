package com.infinitystones.tensura.compat.create;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Decorative blocks for Create Aeronautics trains and ships. Only registered when Create is
 * present; calling {@link #register} without Create installed is a no-op guarded by
 * {@link CreateCompat#isLoaded()}. Block items are registered on the same deferred register
 * so they share the registry lifecycle.
 */
public final class CreateBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(InfinityStones.MOD_ID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(InfinityStones.MOD_ID);

    public static final DeferredBlock<Block> COSMIC_PANEL = BLOCKS.registerSimpleBlock("cosmic_panel",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).sound(SoundType.METAL)
                    .strength(2.0F, 6.0F).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> STARLIGHT_WINDOW = BLOCKS.registerSimpleBlock("starlight_window",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.GLASS)
                    .strength(0.5F, 3.0F).noOcclusion());

    public static final DeferredBlock<Block> VOID_PLATING = BLOCKS.registerSimpleBlock("void_plating",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHERITE_BLOCK)
                    .strength(3.0F, 8.0F).requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> COSMIC_PANEL_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(
            "cosmic_panel", COSMIC_PANEL);
    public static final DeferredItem<BlockItem> STARLIGHT_WINDOW_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(
            "starlight_window", STARLIGHT_WINDOW);
    public static final DeferredItem<BlockItem> VOID_PLATING_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(
            "void_plating", VOID_PLATING);

    public static final DeferredBlock<CosmicReactorBlock> COSMIC_REACTOR_BLOCK = BLOCKS.register("cosmic_reactor",
            () -> new CosmicReactorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .sound(SoundType.METAL).strength(4.0F, 10.0F).requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> COSMIC_REACTOR_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(
            "cosmic_reactor", COSMIC_REACTOR_BLOCK);

    // --- Kinetic machines ---
    public static final DeferredBlock<StellarCrucibleBlock> STELLAR_CRUCIBLE_BLOCK = BLOCKS.register("stellar_crucible",
            () -> new StellarCrucibleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .sound(SoundType.METAL).strength(5.0F, 10.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> {
                        if (state.getValue(StellarCrucibleBlock.OVERLOADED)) return 15;
                        if (state.getValue(StellarCrucibleBlock.ACTIVE)) return 8;
                        return 0;
                    })));

    public static final DeferredItem<BlockItem> STELLAR_CRUCIBLE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem(
            "stellar_crucible", STELLAR_CRUCIBLE_BLOCK);

    // --- Space line ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.VoidCondenserBlock> VOID_CONDENSER = BLOCKS.register("void_condenser",
            () -> new com.infinitystones.tensura.compat.create.space.VoidCondenserBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> VOID_CONDENSER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("void_condenser", VOID_CONDENSER);

    // --- Reality line ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.AetherDistillerBlock> AETHER_DISTILLER = BLOCKS.register("aether_distiller",
            () -> new com.infinitystones.tensura.compat.create.reality.AetherDistillerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> AETHER_DISTILLER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("aether_distiller", AETHER_DISTILLER);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.RealityFanBlock> REALITY_FAN = BLOCKS.register("reality_fan",
            () -> new com.infinitystones.tensura.compat.create.reality.RealityFanBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(2.5F, 6.0F).noOcclusion().lightLevel(s -> 4)));
    public static final DeferredItem<BlockItem> REALITY_FAN_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("reality_fan", REALITY_FAN);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.UncrafterBlock> UNCRAFTER = BLOCKS.register("uncrafter",
            () -> new com.infinitystones.tensura.compat.create.reality.UncrafterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 6)));
    public static final DeferredItem<BlockItem> UNCRAFTER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("uncrafter", UNCRAFTER);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.RewritePressBlock> REWRITE_PRESS = BLOCKS.register("rewrite_press",
            () -> new com.infinitystones.tensura.compat.create.reality.RewritePressBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 3)));
    public static final DeferredItem<BlockItem> REWRITE_PRESS_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("rewrite_press", REWRITE_PRESS);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.ChromaMixerBlock> CHROMA_MIXER = BLOCKS.register("chroma_mixer",
            () -> new com.infinitystones.tensura.compat.create.reality.ChromaMixerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> CHROMA_MIXER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("chroma_mixer", CHROMA_MIXER);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.FormLatheBlock> FORM_LATHE = BLOCKS.register("form_lathe",
            () -> new com.infinitystones.tensura.compat.create.reality.FormLatheBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 3)));
    public static final DeferredItem<BlockItem> FORM_LATHE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("form_lathe", FORM_LATHE);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.PhaseChuteBlock> PHASE_CHUTE = BLOCKS.register("phase_chute",
            () -> new com.infinitystones.tensura.compat.create.reality.PhaseChuteBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 6)));
    public static final DeferredItem<BlockItem> PHASE_CHUTE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("phase_chute", PHASE_CHUTE);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.TransmuterBlock> TRANSMUTER = BLOCKS.register("transmuter",
            () -> new com.infinitystones.tensura.compat.create.reality.TransmuterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(4.0F, 8.0F).noOcclusion().lightLevel(s -> 8)));
    public static final DeferredItem<BlockItem> TRANSMUTER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("transmuter", TRANSMUTER);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.GenesisGroveBlock> GENESIS_GROVE = BLOCKS.register("genesis_grove",
            () -> new com.infinitystones.tensura.compat.create.reality.GenesisGroveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 9)));
    public static final DeferredItem<BlockItem> GENESIS_GROVE_ITEM = BLOCK_ITEMS.register("genesis_grove",
            () -> new com.infinitystones.tensura.compat.create.reality.GenesisGroveItem(GENESIS_GROVE.get(), new net.minecraft.world.item.Item.Properties()));
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlock> ILLUSION_PROJECTOR = BLOCKS.register("illusion_projector",
            () -> new com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> ILLUSION_PROJECTOR_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("illusion_projector", ILLUSION_PROJECTOR);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.LawPylonBlock> LAW_PYLON = BLOCKS.register("law_pylon",
            () -> new com.infinitystones.tensura.compat.create.reality.LawPylonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.AMETHYST).strength(4.0F, 9.0F).noOcclusion().lightLevel(s -> 11)));
    public static final DeferredItem<BlockItem> LAW_PYLON_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("law_pylon", LAW_PYLON);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.BiomePainterBlock> BIOME_PAINTER = BLOCKS.register("biome_painter",
            () -> new com.infinitystones.tensura.compat.create.reality.BiomePainterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 9)));
    public static final DeferredItem<BlockItem> BIOME_PAINTER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("biome_painter", BIOME_PAINTER);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.MatterPrinterBlock> MATTER_PRINTER = BLOCKS.register("matter_printer",
            () -> new com.infinitystones.tensura.compat.create.reality.MatterPrinterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 6.0F).noOcclusion().lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> MATTER_PRINTER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("matter_printer", MATTER_PRINTER);
    public static final DeferredBlock<Block> CRIMSON_CASING = BLOCKS.registerSimpleBlock("crimson_casing",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(SoundType.NETHERITE_BLOCK).strength(2.0F, 6.0F));
    public static final DeferredItem<BlockItem> CRIMSON_CASING_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("crimson_casing", CRIMSON_CASING);

    // --- Aether infrastructure (pipe, window, valve, tank) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.AetherPipeBlock> AETHER_PIPE = BLOCKS.register("aether_pipe",
            () -> new com.infinitystones.tensura.compat.create.reality.AetherPipeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> AETHER_PIPE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("aether_pipe", AETHER_PIPE);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.AetherPipeWindowBlock> AETHER_PIPE_WINDOW = BLOCKS.register("aether_pipe_window",
            () -> new com.infinitystones.tensura.compat.create.reality.AetherPipeWindowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> AETHER_PIPE_WINDOW_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("aether_pipe_window", AETHER_PIPE_WINDOW);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.AetherValveBlock> AETHER_VALVE = BLOCKS.register("aether_valve",
            () -> new com.infinitystones.tensura.compat.create.reality.AetherValveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> AETHER_VALVE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("aether_valve", AETHER_VALVE);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.reality.AetherTankBlock> AETHER_TANK = BLOCKS.register("aether_tank",
            () -> new com.infinitystones.tensura.compat.create.reality.AetherTankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> AETHER_TANK_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("aether_tank", AETHER_TANK);
    /** Half-built Reality Mechanism on the sequenced assembly belt. */
    public static final DeferredItem<Item> INCOMPLETE_UNWEAVING_CORE = BLOCK_ITEMS.register("incomplete_unweaving_core",
            () -> new com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem(new Item.Properties()));
    public static final DeferredItem<Item> INCOMPLETE_REALITY_MECHANISM = BLOCK_ITEMS.register("incomplete_reality_mechanism",
            () -> new com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem(new Item.Properties()));

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldCasingBlock> FOLD_CASING = BLOCKS.register("fold_casing", () -> new com.infinitystones.tensura.compat.create.space.FoldCasingBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).sound(SoundType.NETHERITE_BLOCK)
                    .strength(3.0F, 8.0F).requiresCorrectToolForDrops().lightLevel(s -> 4).noOcclusion()));
    public static final DeferredItem<BlockItem> FOLD_CASING_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_casing", FOLD_CASING);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.SpaceTankBlock> SPACE_TANK = BLOCKS.register("space_tank",
            () -> new com.infinitystones.tensura.compat.create.space.SpaceTankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .sound(SoundType.NETHERITE_BLOCK).strength(4.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion()
                    .isRedstoneConductor((s, l, p) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> SPACE_TANK_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("space_tank", SPACE_TANK);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.SpaceVaultBlock> SPACE_VAULT = BLOCKS.register("space_vault",
            () -> new com.infinitystones.tensura.compat.create.space.SpaceVaultBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .sound(SoundType.NETHERITE_BLOCK).strength(4.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> SPACE_VAULT_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("space_vault", SPACE_VAULT);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.SpaceTankHorizontalBlock> SPACE_TANK_HORIZONTAL = BLOCKS.register("space_tank_horizontal",
            () -> new com.infinitystones.tensura.compat.create.space.SpaceTankHorizontalBlock(BlockBehaviour.Properties.ofFullCopy(SPACE_TANK.get())));
    public static final DeferredItem<BlockItem> SPACE_TANK_HORIZONTAL_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("space_tank_horizontal", SPACE_TANK_HORIZONTAL);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.SpaceVaultVerticalBlock> SPACE_VAULT_VERTICAL = BLOCKS.register("space_vault_vertical",
            () -> new com.infinitystones.tensura.compat.create.space.SpaceVaultVerticalBlock(BlockBehaviour.Properties.ofFullCopy(SPACE_VAULT.get())));
    public static final DeferredItem<BlockItem> SPACE_VAULT_VERTICAL_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("space_vault_vertical", SPACE_VAULT_VERTICAL);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldControllerBlock> FOLD_CONTROLLER = BLOCKS.register("fold_controller",
            () -> new com.infinitystones.tensura.compat.create.space.FoldControllerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.NETHERITE_BLOCK).strength(4.0F, 10.0F).requiresCorrectToolForDrops().lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> FOLD_CONTROLLER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_controller", FOLD_CONTROLLER);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.StoneSocketBlock> STONE_SOCKET = BLOCKS.register("stone_socket",
            () -> new com.infinitystones.tensura.compat.create.space.StoneSocketBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .sound(SoundType.NETHERITE_BLOCK).strength(8.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 10)));
    public static final DeferredItem<BlockItem> STONE_SOCKET_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("stone_socket", STONE_SOCKET);

    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldPortBlock> FOLD_PORT = BLOCKS.register("fold_port",
            () -> new com.infinitystones.tensura.compat.create.space.FoldPortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.NETHERITE_BLOCK).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> FOLD_PORT_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_port", FOLD_PORT);

    /** Invisible filler of a formed Fold Ring's opening: Create's trains see it as a portal (no item, no drops). */
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldVeilBlock> FOLD_VEIL = BLOCKS.register("fold_veil",
            () -> new com.infinitystones.tensura.compat.create.space.FoldVeilBlock(BlockBehaviour.Properties.of().noCollission().noLootTable()
                    .replaceable().noOcclusion().instabreak().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .isValidSpawn((st, l, p, e) -> false).isRedstoneConductor((st, l, p) -> false).isSuffocating((st, l, p) -> false)));

    // --- Space line: Spatial Compressor (9 blocks → 1 Folded Block, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.SpatialCompressorBlock> SPATIAL_COMPRESSOR = BLOCKS.register("spatial_compressor",
            () -> new com.infinitystones.tensura.compat.create.space.SpatialCompressorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(4.0F, 10.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> SPATIAL_COMPRESSOR_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("spatial_compressor", SPATIAL_COMPRESSOR);

    // --- Space line: Fold Belt Gate (item teleporter between paired gates, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldBeltGateBlock> FOLD_BELT_GATE = BLOCKS.register("fold_belt_gate",
            () -> new com.infinitystones.tensura.compat.create.space.FoldBeltGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> FOLD_BELT_GATE_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_belt_gate", FOLD_BELT_GATE);

    // --- Space line: Gravity Well (entity item collector, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.GravityWellBlock> GRAVITY_WELL = BLOCKS.register("gravity_well",
            () -> new com.infinitystones.tensura.compat.create.space.GravityWellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(4.0F, 10.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> GRAVITY_WELL_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("gravity_well", GRAVITY_WELL);
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldElevatorBlock> FOLD_ELEVATOR = BLOCKS.register("fold_elevator",
            () -> new com.infinitystones.tensura.compat.create.space.FoldElevatorBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_BLOCK)));
    public static final DeferredItem<BlockItem> FOLD_ELEVATOR_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_elevator", FOLD_ELEVATOR);

    // --- Space line: Fold Bulwark (area shield, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.FoldBulwarkBlock> FOLD_BULWARK = BLOCKS.register("fold_bulwark",
            () -> new com.infinitystones.tensura.compat.create.space.FoldBulwarkBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(5.0F, 12.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> FOLD_BULWARK_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("fold_bulwark", FOLD_BULWARK);

    // --- Space line: Stellar Cartographer (structure scanner, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.space.StellarCartographerBlock> STELLAR_CARTOGRAPHER = BLOCKS.register("stellar_cartographer",
            () -> new com.infinitystones.tensura.compat.create.space.StellarCartographerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .sound(SoundType.METAL).strength(5.0F, 12.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> STELLAR_CARTOGRAPHER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("stellar_cartographer", STELLAR_CARTOGRAPHER);

    // --- Time line ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.time.ChronalGrinderBlock> CHRONAL_GRINDER = BLOCKS.register("chronal_grinder",
            () -> new com.infinitystones.tensura.compat.create.time.ChronalGrinderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5)));
    public static final DeferredItem<BlockItem> CHRONAL_GRINDER_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("chronal_grinder", CHRONAL_GRINDER);

    // --- Time line: Temporal Chime (redstone pulse clock, kinetic) ---
    public static final DeferredBlock<com.infinitystones.tensura.compat.create.time.TemporalChimeBlock> TEMPORAL_CHIME = BLOCKS.register("temporal_chime",
            () -> new com.infinitystones.tensura.compat.create.time.TemporalChimeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .sound(SoundType.METAL).strength(3.0F, 8.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> TEMPORAL_CHIME_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("temporal_chime", TEMPORAL_CHIME);

    private CreateBlocks() {}
}