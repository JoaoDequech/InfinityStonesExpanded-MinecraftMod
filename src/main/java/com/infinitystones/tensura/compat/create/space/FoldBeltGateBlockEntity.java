package com.infinitystones.tensura.compat.create.space;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fold Belt Gate: kinetic block that sits at the end of a Create belt and teleports items
 * to its paired gate in any dimension. Input from back face, output from front face of the pair.
 * Paired via Fold Card (same mechanic as Fold Ring Controller).
 */
public class FoldBeltGateBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 16;
    private static final float STRESS = 128.0F;

    @Nullable private ResourceKey<Level> linkDim;
    @Nullable private BlockPos linkPos;
    private ItemStack buffer = ItemStack.EMPTY;

    public FoldBeltGateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // --- Pairing ---

    void link(ResourceKey<Level> dim, BlockPos pos) {
        linkDim = dim;
        linkPos = pos.immutable();
        setChanged();
        sendData();
    }

    public boolean isLinked() {
        return linkDim != null && linkPos != null;
    }

    // --- Stress ---

    @Override
    public float calculateStressApplied() {
        lastStressApplied = STRESS;
        return STRESS;
    }

    // --- Tick: transfer buffer to paired gate's output ---

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (Math.abs(getSpeed()) < MIN_RPM) return;
        if (!isLinked()) return;
        if (buffer.isEmpty()) return;

        ServerLevel serverLevel = (ServerLevel) level;
        ServerLevel targetLevel = serverLevel.getServer().getLevel(linkDim);
        if (targetLevel == null) return;
        if (!targetLevel.isLoaded(linkPos)) return;

        if (!(targetLevel.getBlockEntity(linkPos) instanceof FoldBeltGateBlockEntity partner)) return;
        if (Math.abs(partner.getSpeed()) < MIN_RPM) return;

        // Try to insert into whatever is in front of the partner
        Direction partnerFacing = partner.getBlockState().getValue(FoldBeltGateBlock.FACING);
        BlockPos outputPos = partner.worldPosition.relative(partnerFacing);

        ItemStack toSend = buffer.copy();
        IItemHandler targetHandler = targetLevel.getCapability(Capabilities.ItemHandler.BLOCK, outputPos, partnerFacing.getOpposite());
        if (targetHandler != null) {
            ItemStack remainder = toSend;
            for (int slot = 0; slot < targetHandler.getSlots(); slot++) {
                remainder = targetHandler.insertItem(slot, remainder, false);
                if (remainder.isEmpty()) break;
            }
            if (remainder.isEmpty()) {
                buffer = ItemStack.EMPTY;
                setChanged();
                sendData();
            } else if (remainder.getCount() < toSend.getCount()) {
                buffer = remainder;
                setChanged();
                sendData();
            }
        } else {
            // Eject as entity (like Create funnel)
            net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
                    targetLevel,
                    outputPos.getX() + 0.5 + partnerFacing.getStepX() * 0.3,
                    outputPos.getY() + 0.4,
                    outputPos.getZ() + 0.5 + partnerFacing.getStepZ() * 0.3,
                    toSend.copy());
            entity.setDeltaMovement(partnerFacing.getStepX() * 0.15, 0.1, partnerFacing.getStepZ() * 0.15);
            targetLevel.addFreshEntity(entity);
            buffer = ItemStack.EMPTY;
            setChanged();
            sendData();
        }
    }

    // --- Item handler capability ---

    public final IItemHandler handler = new IItemHandler() {
        @Override
        public int getSlots() { return 1; }

        @Override
        public ItemStack getStackInSlot(int slot) { return buffer; }

        @Override
        public int getSlotLimit(int slot) { return 64; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isLinked()) return stack;
            if (Math.abs(getSpeed()) < MIN_RPM) return stack;

            // Check if partner has space
            if (!canPartnerAccept(stack)) return stack;

            if (buffer.isEmpty()) {
                if (!simulate) {
                    buffer = stack.copy();
                    setChanged();
                    sendData();
                }
                return ItemStack.EMPTY;
            }
            if (ItemStack.isSameItemSameComponents(buffer, stack)) {
                int space = buffer.getMaxStackSize() - buffer.getCount();
                int insert = Math.min(stack.getCount(), space);
                if (insert <= 0) return stack;
                if (!simulate) {
                    buffer.grow(insert);
                    setChanged();
                    sendData();
                }
                return stack.copyWithCount(stack.getCount() - insert);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY; // no extraction, items only flow through teleport
        }
    };

    /**
     * Check if the paired gate can accept this item (partner's buffer has space or output is clear).
     * Returns false if chunk is unloaded or partner doesn't exist.
     */
    private boolean canPartnerAccept(ItemStack stack) {
        if (level == null || !(level instanceof ServerLevel serverLevel)) return false;
        if (linkDim == null || linkPos == null) return false;
        ServerLevel targetLevel = serverLevel.getServer().getLevel(linkDim);
        if (targetLevel == null || !targetLevel.isLoaded(linkPos)) return false;
        if (!(targetLevel.getBlockEntity(linkPos) instanceof FoldBeltGateBlockEntity partner)) return false;
        if (Math.abs(partner.getSpeed()) < MIN_RPM) return false;

        // Partner's buffer must have space
        if (partner.buffer.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(partner.buffer, stack)
                && partner.buffer.getCount() + stack.getCount() <= partner.buffer.getMaxStackSize();
    }

    // --- NBT persistence ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        if (linkDim != null) {
            tag.putString("LinkDim", linkDim.location().toString());
        }
        if (linkPos != null) {
            tag.putLong("LinkPos", linkPos.asLong());
        }
        if (!buffer.isEmpty()) {
            tag.put("Buffer", buffer.save(reg));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        if (tag.contains("LinkDim")) {
            ResourceLocation rl = ResourceLocation.tryParse(tag.getString("LinkDim"));
            linkDim = rl != null ? ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, rl) : null;
        } else {
            linkDim = null;
        }
        linkPos = tag.contains("LinkPos") ? BlockPos.of(tag.getLong("LinkPos")) : null;
        buffer = tag.contains("Buffer") ? ItemStack.parse(reg, tag.getCompound("Buffer")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }

    // --- Implicit components for loot table (anti-dupe) ---

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        if (!buffer.isEmpty() && level != null) {
            CompoundTag data = new CompoundTag();
            data.put("Buffer", buffer.save(level.registryAccess()));
            if (linkDim != null) data.putString("LinkDim", linkDim.location().toString());
            if (linkPos != null) data.putLong("LinkPos", linkPos.asLong());
            builder.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        var cd = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag data = cd.copyTag();
        if (data.contains("Buffer") && level != null) {
            buffer = ItemStack.parse(level.registryAccess(), data.getCompound("Buffer")).orElse(ItemStack.EMPTY);
        }
        if (data.contains("LinkDim")) {
            ResourceLocation rl = ResourceLocation.tryParse(data.getString("LinkDim"));
            linkDim = rl != null ? ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, rl) : null;
        }
        if (data.contains("LinkPos")) {
            linkPos = BlockPos.of(data.getLong("LinkPos"));
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Buffer");
        tag.remove("LinkDim");
        tag.remove("LinkPos");
    }

    // --- Goggles ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.infinity.fold_belt_gate")).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("    ").append(Component.literal("RPM: " + String.format("%.0f", Math.abs(getSpeed())))).withStyle(ChatFormatting.GRAY));
        if (Math.abs(getSpeed()) < MIN_RPM) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_belt_gate.no_rotation")).withStyle(ChatFormatting.DARK_RED));
        }
        if (isLinked()) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_belt_gate.linked",
                    linkPos.getX(), linkPos.getY(), linkPos.getZ())).withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.literal("    ").append(Component.literal("Dim: " + linkDim.location())).withStyle(ChatFormatting.DARK_AQUA));
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_belt_gate.unlinked")).withStyle(ChatFormatting.YELLOW));
        }
        if (!buffer.isEmpty()) {
            tooltip.add(Component.literal("    ").append(Component.literal("Buffer: " + buffer.getCount() + "x " + buffer.getHoverName().getString())).withStyle(ChatFormatting.WHITE));
        }
        return true;
    }
}