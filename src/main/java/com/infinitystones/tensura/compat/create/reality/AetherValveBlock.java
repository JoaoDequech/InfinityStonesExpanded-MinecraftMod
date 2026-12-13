package com.infinitystones.tensura.compat.create.reality;

import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Aether valve: extends Create's FluidValveBlock to control Aether fluid flow.
 * Uses our own BlockEntityType but reuses Create's FluidValveBlockEntity.
 */
public class AetherValveBlock extends FluidValveBlock {
    public static final MapCodec<AetherValveBlock> CODEC = simpleCodec(AetherValveBlock::new);

    @Override
    protected MapCodec<? extends FluidValveBlock> codec() { return CODEC; }

    public AetherValveBlock(Properties p) { super(p); }

    @Override
    public Class<FluidValveBlockEntity> getBlockEntityClass() {
        return FluidValveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FluidValveBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.AETHER_VALVE.get();
    }
}