package com.infinitystones.tensura.compat.create.reality;

import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Aether fluid pipe: extends Create's FluidPipeBlock so it participates in the native
 * fluid transport network. Uses our own BlockEntityType but reuses Create's BE class.
 */
public class AetherPipeBlock extends FluidPipeBlock {
    public static final MapCodec<AetherPipeBlock> CODEC = simpleCodec(AetherPipeBlock::new);

    @Override
    protected MapCodec<? extends FluidPipeBlock> codec() { return CODEC; }

    public AetherPipeBlock(Properties p) { super(p); }

    @Override
    public Class<FluidPipeBlockEntity> getBlockEntityClass() {
        return FluidPipeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.AETHER_PIPE.get();
    }
}