package com.infinitystones.tensura.compat.create.reality;

import com.infinitystones.tensura.compat.create.space.DustFluid;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;

/**
 * Aether tank block entity: stores up to 8 buckets of Aether Dust fluid.
 * Syncs contents to client for rendering, exposes comparator output, and saves fluid in dropped item.
 */
public class AetherTankBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    public static final int CAPACITY = 8000;

    public final FluidTank tank = new FluidTank(CAPACITY, fs ->
            fs.getFluid().isSame(DustFluid.AETHER_SOURCE.get())
                    || fs.getFluid().isSame(DustFluid.AETHER_FLOWING.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    };

    public AetherTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // --- sync: server -> client ---

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- persistence ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    // --- comparator ---

    /** Signal 0-15 proportional to fill level. */
    public int getComparatorSignal() {
        if (tank.isEmpty()) return 0;
        return Math.max(1, (int) (15f * tank.getFluidAmount() / tank.getCapacity()));
    }

    // --- drop with fluid ---

    /** Restores fluid from an item stack's CUSTOM_DATA when the block is placed. */
    public void loadFromItem(ItemStack stack, HolderLookup.Provider registries) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            CompoundTag beTag = cd.copyTag();
            if (beTag.contains("Tank")) {
                tank.readFromNBT(registries, beTag.getCompound("Tank"));
            }
        }
    }

    // --- implicit components (1.21.1 item/block entity data sync) ---

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        if (!tank.isEmpty() && level != null) {
            CompoundTag tag = new CompoundTag();
            tag.put("Tank", tank.writeToNBT(level.registryAccess(), new CompoundTag()));
            builder.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        CustomData cd = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = cd.copyTag();
        if (tag.contains("Tank") && level != null) {
            tank.readFromNBT(level.registryAccess(), tag.getCompound("Tank"));
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Tank");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal(" ").append(Component.translatable("block.infinity.aether_tank")).withStyle(ChatFormatting.RED));
        FluidStack fs = tank.getFluid();
        if (fs.isEmpty()) {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.aether_tank.goggles.empty")).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal(" ").append(fs.getHoverName().copy().append(" " + String.format("%,d", fs.getAmount()) + " / " + String.format("%,d", CAPACITY) + " mB")).withStyle(ChatFormatting.RED));
        }
        int pct = tank.isEmpty() ? 0 : (int)(100f * fs.getAmount() / CAPACITY);
        tooltip.add(Component.literal(" ").append(Component.translatable("infinity.aether_tank.goggles.fill", pct)).withStyle(pct > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_RED));
        return true;
    }
}