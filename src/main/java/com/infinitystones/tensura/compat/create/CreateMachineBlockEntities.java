package com.infinitystones.tensura.compat.create;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Registers Create-conditional block entities. Only populated when Create is loaded;
 * the deferred register is attached to the mod bus by {@link CreateRegistrar}.
 */
public final class CreateMachineBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, InfinityStones.MOD_ID);

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<CosmicReactorBlockEntity>> COSMIC_REACTOR =
            BLOCK_ENTITY_TYPES.register("cosmic_reactor", () ->
                    BlockEntityType.Builder.<CosmicReactorBlockEntity>of(
                                    (pos, state) -> new CosmicReactorBlockEntity(CreateMachineBlockEntities.COSMIC_REACTOR.get(), pos, state),
                                    CreateBlocks.COSMIC_REACTOR_BLOCK.get())
                            .build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<StellarCrucibleBlockEntity>> STELLAR_CRUCIBLE =
            BLOCK_ENTITY_TYPES.register("stellar_crucible", () ->
                    BlockEntityType.Builder.<StellarCrucibleBlockEntity>of(
                                    (pos, state) -> new StellarCrucibleBlockEntity(CreateMachineBlockEntities.STELLAR_CRUCIBLE.get(), pos, state),
                                    CreateBlocks.STELLAR_CRUCIBLE_BLOCK.get())
                            .build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.VoidCondenserBlockEntity>> VOID_CONDENSER =
            BLOCK_ENTITY_TYPES.register("void_condenser", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.VoidCondenserBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.VoidCondenserBlockEntity(CreateMachineBlockEntities.VOID_CONDENSER.get(), pos, state),
                    CreateBlocks.VOID_CONDENSER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.AetherDistillerBlockEntity>> AETHER_DISTILLER =
            BLOCK_ENTITY_TYPES.register("aether_distiller", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.AetherDistillerBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.AetherDistillerBlockEntity(CreateMachineBlockEntities.AETHER_DISTILLER.get(), pos, state),
                    CreateBlocks.AETHER_DISTILLER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.GenesisGroveBlockEntity>> GENESIS_GROVE =
            BLOCK_ENTITY_TYPES.register("genesis_grove", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.GenesisGroveBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.GenesisGroveBlockEntity(CreateMachineBlockEntities.GENESIS_GROVE.get(), pos, state),
                    CreateBlocks.GENESIS_GROVE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlockEntity>> ILLUSION_PROJECTOR =
            BLOCK_ENTITY_TYPES.register("illusion_projector", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlockEntity(CreateMachineBlockEntities.ILLUSION_PROJECTOR.get(), pos, state),
                    CreateBlocks.ILLUSION_PROJECTOR.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.LawPylonBlockEntity>> LAW_PYLON =
            BLOCK_ENTITY_TYPES.register("law_pylon", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.LawPylonBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.LawPylonBlockEntity(CreateMachineBlockEntities.LAW_PYLON.get(), pos, state),
                    CreateBlocks.LAW_PYLON.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.BiomePainterBlockEntity>> BIOME_PAINTER =
            BLOCK_ENTITY_TYPES.register("biome_painter", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.BiomePainterBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.BiomePainterBlockEntity(CreateMachineBlockEntities.BIOME_PAINTER.get(), pos, state),
                    CreateBlocks.BIOME_PAINTER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.MatterPrinterBlockEntity>> MATTER_PRINTER =
            BLOCK_ENTITY_TYPES.register("matter_printer", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.MatterPrinterBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.MatterPrinterBlockEntity(CreateMachineBlockEntities.MATTER_PRINTER.get(), pos, state),
                    CreateBlocks.MATTER_PRINTER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.TransmuterBlockEntity>> TRANSMUTER =
            BLOCK_ENTITY_TYPES.register("transmuter", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.TransmuterBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.TransmuterBlockEntity(CreateMachineBlockEntities.TRANSMUTER.get(), pos, state),
                    CreateBlocks.TRANSMUTER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.PhaseChuteBlockEntity>> PHASE_CHUTE =
            BLOCK_ENTITY_TYPES.register("phase_chute", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.PhaseChuteBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.PhaseChuteBlockEntity(CreateMachineBlockEntities.PHASE_CHUTE.get(), pos, state),
                    CreateBlocks.PHASE_CHUTE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.FormLatheBlockEntity>> FORM_LATHE =
            BLOCK_ENTITY_TYPES.register("form_lathe", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.FormLatheBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.FormLatheBlockEntity(CreateMachineBlockEntities.FORM_LATHE.get(), pos, state),
                    CreateBlocks.FORM_LATHE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.ChromaMixerBlockEntity>> CHROMA_MIXER =
            BLOCK_ENTITY_TYPES.register("chroma_mixer", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.ChromaMixerBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.ChromaMixerBlockEntity(CreateMachineBlockEntities.CHROMA_MIXER.get(), pos, state),
                    CreateBlocks.CHROMA_MIXER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.RewritePressBlockEntity>> REWRITE_PRESS =
            BLOCK_ENTITY_TYPES.register("rewrite_press", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.RewritePressBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.RewritePressBlockEntity(CreateMachineBlockEntities.REWRITE_PRESS.get(), pos, state),
                    CreateBlocks.REWRITE_PRESS.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.UncrafterBlockEntity>> UNCRAFTER =
            BLOCK_ENTITY_TYPES.register("uncrafter", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.UncrafterBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.UncrafterBlockEntity(CreateMachineBlockEntities.UNCRAFTER.get(), pos, state),
                    CreateBlocks.UNCRAFTER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.RealityFanBlockEntity>> REALITY_FAN =
            BLOCK_ENTITY_TYPES.register("reality_fan", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.RealityFanBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.RealityFanBlockEntity(CreateMachineBlockEntities.REALITY_FAN.get(), pos, state),
                    CreateBlocks.REALITY_FAN.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.FoldControllerBlockEntity>> FOLD_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("fold_controller", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.FoldControllerBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.FoldControllerBlockEntity(CreateMachineBlockEntities.FOLD_CONTROLLER.get(), pos, state),
                    CreateBlocks.FOLD_CONTROLLER.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.StoneSocketBlockEntity>> STONE_SOCKET =
            BLOCK_ENTITY_TYPES.register("stone_socket", () -> BlockEntityType.Builder.of(
                    com.infinitystones.tensura.compat.create.space.StoneSocketBlockEntity::new, CreateBlocks.STONE_SOCKET.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.FoldPortBlockEntity>> FOLD_PORT =
            BLOCK_ENTITY_TYPES.register("fold_port", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.FoldPortBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.FoldPortBlockEntity(CreateMachineBlockEntities.FOLD_PORT.get(), pos, state),
                    CreateBlocks.FOLD_PORT.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.SpaceTankBlockEntity>> SPACE_TANK =
            BLOCK_ENTITY_TYPES.register("space_tank", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.SpaceTankBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.SpaceTankBlockEntity(CreateMachineBlockEntities.SPACE_TANK.get(), pos, state),
                    CreateBlocks.SPACE_TANK.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity>> SPACE_VAULT =
            BLOCK_ENTITY_TYPES.register("space_vault", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity(CreateMachineBlockEntities.SPACE_VAULT.get(), pos, state),
                    CreateBlocks.SPACE_VAULT.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.SpaceTankHorizontalBlockEntity>> SPACE_TANK_HORIZONTAL =
            BLOCK_ENTITY_TYPES.register("space_tank_horizontal", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.SpaceTankHorizontalBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.SpaceTankHorizontalBlockEntity(CreateMachineBlockEntities.SPACE_TANK_HORIZONTAL.get(), pos, state),
                    CreateBlocks.SPACE_TANK_HORIZONTAL.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity>> SPACE_VAULT_VERTICAL =
            BLOCK_ENTITY_TYPES.register("space_vault_vertical", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity(CreateMachineBlockEntities.SPACE_VAULT_VERTICAL.get(), pos, state),
                    CreateBlocks.SPACE_VAULT_VERTICAL.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity>> AETHER_TANK =
            BLOCK_ENTITY_TYPES.register("aether_tank", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity(CreateMachineBlockEntities.AETHER_TANK.get(), pos, state),
                    CreateBlocks.AETHER_TANK.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity>> AETHER_PIPE =
            BLOCK_ENTITY_TYPES.register("aether_pipe", () -> BlockEntityType.Builder.<com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity>of(
                    (pos, state) -> new com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity(CreateMachineBlockEntities.AETHER_PIPE.get(), pos, state),
                    CreateBlocks.AETHER_PIPE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity>> AETHER_PIPE_WINDOW =
            BLOCK_ENTITY_TYPES.register("aether_pipe_window", () -> BlockEntityType.Builder.<com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity>of(
                    (pos, state) -> new com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity(CreateMachineBlockEntities.AETHER_PIPE_WINDOW.get(), pos, state),
                    CreateBlocks.AETHER_PIPE_WINDOW.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity>> AETHER_VALVE =
            BLOCK_ENTITY_TYPES.register("aether_valve", () -> BlockEntityType.Builder.<com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity>of(
                    (pos, state) -> new com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity(CreateMachineBlockEntities.AETHER_VALVE.get(), pos, state),
                    CreateBlocks.AETHER_VALVE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.SpatialCompressorBlockEntity>> SPATIAL_COMPRESSOR =
            BLOCK_ENTITY_TYPES.register("spatial_compressor", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.SpatialCompressorBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.SpatialCompressorBlockEntity(CreateMachineBlockEntities.SPATIAL_COMPRESSOR.get(), pos, state),
                    CreateBlocks.SPATIAL_COMPRESSOR.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.FoldBeltGateBlockEntity>> FOLD_BELT_GATE =
            BLOCK_ENTITY_TYPES.register("fold_belt_gate", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.FoldBeltGateBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.FoldBeltGateBlockEntity(CreateMachineBlockEntities.FOLD_BELT_GATE.get(), pos, state),
                    CreateBlocks.FOLD_BELT_GATE.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.GravityWellBlockEntity>> GRAVITY_WELL =
            BLOCK_ENTITY_TYPES.register("gravity_well", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.GravityWellBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.GravityWellBlockEntity(CreateMachineBlockEntities.GRAVITY_WELL.get(), pos, state),
                    CreateBlocks.GRAVITY_WELL.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.FoldElevatorBlockEntity>> FOLD_ELEVATOR =
            BLOCK_ENTITY_TYPES.register("fold_elevator", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.FoldElevatorBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.FoldElevatorBlockEntity(CreateMachineBlockEntities.FOLD_ELEVATOR.get(), pos, state),
                    CreateBlocks.FOLD_ELEVATOR.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.FoldBulwarkBlockEntity>> FOLD_BULWARK =
            BLOCK_ENTITY_TYPES.register("fold_bulwark", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.FoldBulwarkBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.FoldBulwarkBlockEntity(CreateMachineBlockEntities.FOLD_BULWARK.get(), pos, state),
                    CreateBlocks.FOLD_BULWARK.get()).build(null));

    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.space.StellarCartographerBlockEntity>> STELLAR_CARTOGRAPHER =
            BLOCK_ENTITY_TYPES.register("stellar_cartographer", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.space.StellarCartographerBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.space.StellarCartographerBlockEntity(CreateMachineBlockEntities.STELLAR_CARTOGRAPHER.get(), pos, state),
                    CreateBlocks.STELLAR_CARTOGRAPHER.get()).build(null));

    // --- Time line ---
    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.time.ChronalGrinderBlockEntity>> CHRONAL_GRINDER =
            BLOCK_ENTITY_TYPES.register("chronal_grinder", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.time.ChronalGrinderBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.time.ChronalGrinderBlockEntity(CreateMachineBlockEntities.CHRONAL_GRINDER.get(), pos, state),
                    CreateBlocks.CHRONAL_GRINDER.get()).build(null));

    // --- Time line: Temporal Chime (redstone pulse clock) ---
    @SuppressWarnings("ConstantConditions")
    public static final Supplier<BlockEntityType<com.infinitystones.tensura.compat.create.time.TemporalChimeBlockEntity>> TEMPORAL_CHIME =
            BLOCK_ENTITY_TYPES.register("temporal_chime", () -> BlockEntityType.Builder.<com.infinitystones.tensura.compat.create.time.TemporalChimeBlockEntity>of(
                    (pos, state) -> new com.infinitystones.tensura.compat.create.time.TemporalChimeBlockEntity(CreateMachineBlockEntities.TEMPORAL_CHIME.get(), pos, state),
                    CreateBlocks.TEMPORAL_CHIME.get()).build(null));

    private CreateMachineBlockEntities() {}
}