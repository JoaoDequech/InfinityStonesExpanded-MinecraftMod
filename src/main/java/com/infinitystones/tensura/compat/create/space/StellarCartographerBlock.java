package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stellar Cartographer: kinetic machine that scans for vanilla structures.
 * Takes rotation from below (shaft axis Y). Horizontal facing determines front for scroll UI.
 */
public class StellarCartographerBlock extends HorizontalKineticBlock implements IBE<StellarCartographerBlockEntity> {
    public StellarCartographerBlock(Properties p) { super(p); }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) { return Direction.Axis.Y; }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public Class<StellarCartographerBlockEntity> getBlockEntityClass() { return StellarCartographerBlockEntity.class; }

    @Override
    public BlockEntityType<? extends StellarCartographerBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.STELLAR_CARTOGRAPHER.get();
    }
}