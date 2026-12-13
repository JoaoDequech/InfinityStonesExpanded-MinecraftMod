package com.infinitystones.tensura.compat.create.reality;

import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Aether pipe with a glass window: extends Create's GlassFluidPipeBlock so fluid is visible
 * inside. Uses our own BlockEntityType but reuses Create's StraightPipeBlockEntity.
 */
public class AetherPipeWindowBlock extends GlassFluidPipeBlock {
    public static final MapCodec<AetherPipeWindowBlock> CODEC = simpleCodec(AetherPipeWindowBlock::new);

    @Override
    public MapCodec<? extends GlassFluidPipeBlock> codec() { return CODEC; }

    public AetherPipeWindowBlock(Properties p) { super(p); }

    @Override
    public Class<StraightPipeBlockEntity> getBlockEntityClass() {
        return StraightPipeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.AETHER_PIPE_WINDOW.get();
    }
}