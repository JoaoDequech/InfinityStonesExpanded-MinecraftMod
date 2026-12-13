package com.infinitystones.tensura.compat.create.time;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Temporal Chime (Time line T2): kinetic block that emits redstone pulses at RPM-dependent intervals.
 * Shaft from below; consumes Chronal Sand (hand-insert or fluid pipe) to operate.
 */
public class TemporalChimeBlock extends KineticBlock {
    public TemporalChimeBlock(Properties p) { super(p); }

    public BlockEntityType<? extends TemporalChimeBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.TEMPORAL_CHIME.get();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) { return Direction.Axis.Y; }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (level.getBlockEntity(pos) instanceof TemporalChimeBlockEntity be && be.isPulsing()) return 15;
        return 0;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == Direction.UP ? getSignal(state, level, pos, direction) : 0;
    }

    @Override
    public boolean isSignalSource(BlockState state) { return true; }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof TemporalChimeBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.is(CreateItems.CHRONAL_SAND.get())) {
            ItemStack remainder = be.insertSand(stack);
            if (!ItemStack.matches(remainder, stack)) {
                player.setItemInHand(hand, remainder);
                return ItemInteractionResult.CONSUME;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (level instanceof ServerLevel sl) sl.updateNeighborsAt(pos, this);
    }
}