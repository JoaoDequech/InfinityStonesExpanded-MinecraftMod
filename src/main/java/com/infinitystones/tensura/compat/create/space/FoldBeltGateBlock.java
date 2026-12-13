package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Fold Belt Gate: sits at the end of a Create belt and teleports items to its paired gate.
 * Directional kinetic block; shaft enters from the back (opposite to facing).
 * Paired with another Fold Belt Gate using the Fold Card (same mechanic as Fold Ring).
 */
public class FoldBeltGateBlock extends KineticBlock implements IBE<FoldBeltGateBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public FoldBeltGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        // Shaft enters from the back (opposite to facing direction)
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(CreateItems.FOLD_CARD.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        CompoundTag card = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String here = level.dimension().location().toString();
        if (!card.contains("Dim")) {
            card.putString("Dim", here);
            card.putLong("Pos", pos.asLong());
            held.set(DataComponents.CUSTOM_DATA, CustomData.of(card));
            player.displayClientMessage(Component.translatable("infinity.fold.card.saved", pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, pos, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.BLOCKS, 0.7F, 1.4F);
            return ItemInteractionResult.SUCCESS;
        }
        BlockPos other = BlockPos.of(card.getLong("Pos"));
        ResourceLocation od = ResourceLocation.tryParse(card.getString("Dim"));
        held.remove(DataComponents.CUSTOM_DATA);
        if (od == null || (other.equals(pos) && od.toString().equals(here))) return ItemInteractionResult.SUCCESS;
        ResourceKey<Level> otherDim = ResourceKey.create(Registries.DIMENSION, od);
        ServerLevel ol = ((ServerLevel) level).getServer().getLevel(otherDim);
        if (ol == null || !(ol.getBlockEntity(other) instanceof FoldBeltGateBlockEntity far)) {
            player.displayClientMessage(Component.translatable("infinity.fold.card.lost").withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.SUCCESS;
        }
        withBlockEntityDo(level, pos, be -> be.link(otherDim, other));
        far.link(level.dimension(), pos);
        player.displayClientMessage(Component.translatable("infinity.fold.card.linked", other.getX(), other.getY(), other.getZ()).withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 1.2F);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public Class<FoldBeltGateBlockEntity> getBlockEntityClass() {
        return FoldBeltGateBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FoldBeltGateBlockEntity> getBlockEntityType() {
        return CreateMachineBlockEntities.FOLD_BELT_GATE.get();
    }
}