package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.registry.ModComponents;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * Spatial Compressor: compresses 9 identical blocks into 1 Folded Block (with DataComponent storing the original),
 * or decompresses a Folded Block back into 9 blocks. Mode is set via scroll value (0 = compress, 1 = decompress).
 * Requires >= 64 RPM. Input from top/sides, output from bottom.
 */
public class SpatialCompressorBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 64;
    public static final int PROCESS_TIME = 40; // ticks per operation
    private static final int INPUT_SLOTS = 9;
    private static final int OUTPUT_SLOT = 9;
    private static final int TOTAL_SLOTS = 10;

    /** 0 = compress mode, 1 = decompress mode */
    public ScrollValueBehaviour mode;

    private final ItemStack[] inventory = new ItemStack[TOTAL_SLOTS];
    private int progress = 0;

    public SpatialCompressorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int i = 0; i < TOTAL_SLOTS; i++) inventory[i] = ItemStack.EMPTY;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        mode = new ScrollValueBehaviour(Component.translatable("infinity.spatial_compressor.mode"), this,
                new CenteredSideValueBoxTransform((s, d) -> d.getAxis() == Direction.Axis.X))
                .between(0, 1).withCallback(v -> { progress = 0; setChanged(); });
        mode.value = 0;
        behaviours.add(mode);
    }

    @Override
    public float calculateStressApplied() {
        float impact = 8.0F; // similar to Mechanical Press
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (Math.abs(getSpeed()) < MIN_RPM) { progress = 0; return; }

        boolean isCompress = mode.getValue() == 0;
        if (isCompress) tickCompress();
        else tickDecompress();
    }

    private void tickCompress() {
        // Find 9 identical valid items in input slots
        ItemStack candidate = ItemStack.EMPTY;
        int count = 0;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack s = inventory[i];
            if (s.isEmpty()) continue;
            if (!isValidForCompression(s)) continue;
            if (candidate.isEmpty()) {
                candidate = s;
                count = s.getCount();
            } else if (ItemStack.isSameItemSameComponents(candidate, s)) {
                count += s.getCount();
            }
        }

        if (count < 9 || candidate.isEmpty()) { progress = 0; return; }

        // Check output slot can accept
        ItemStack folded = createFoldedBlock(candidate);
        if (!canInsertOutput(folded)) { progress = 0; return; }

        progress++;
        if (progress >= PROCESS_TIME) {
            // Consume 9 items
            consumeItems(candidate, 9);
            insertOutput(folded);
            progress = 0;
            setChanged();
            sendData();
        }
    }

    private void tickDecompress() {
        // Find a Folded Block in input slots
        int foldedSlot = -1;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (inventory[i].is(CreateItems.FOLDED_BLOCK.get()) && inventory[i].has(ModComponents.FOLDED_BLOCK_CONTENTS.get())) {
                foldedSlot = i;
                break;
            }
        }
        if (foldedSlot < 0) { progress = 0; return; }

        ItemStack original = inventory[foldedSlot].get(ModComponents.FOLDED_BLOCK_CONTENTS.get());
        if (original == null || original.isEmpty()) { progress = 0; return; }

        // Need to output 9 copies; check space
        ItemStack nineStack = original.copyWithCount(9);
        if (!canInsertOutput(nineStack)) { progress = 0; return; }

        progress++;
        if (progress >= PROCESS_TIME) {
            inventory[foldedSlot].shrink(1);
            if (inventory[foldedSlot].isEmpty()) inventory[foldedSlot] = ItemStack.EMPTY;
            insertOutput(original.copyWithCount(9));
            progress = 0;
            setChanged();
            sendData();
        }
    }

    private boolean isValidForCompression(ItemStack stack) {
        if (stack.getMaxStackSize() <= 1) return false;
        if (stack.is(CreateItems.FOLDED_BLOCK.get())) return false;
        if (stack.has(DataComponents.CONTAINER)) return false;
        if (stack.has(DataComponents.BUNDLE_CONTENTS)) return false;
        return true;
    }

    private ItemStack createFoldedBlock(ItemStack source) {
        ItemStack folded = new ItemStack(CreateItems.FOLDED_BLOCK.get());
        folded.set(ModComponents.FOLDED_BLOCK_CONTENTS.get(), source.copyWithCount(1));
        return folded;
    }

    private boolean canInsertOutput(ItemStack stack) {
        ItemStack out = inventory[OUTPUT_SLOT];
        if (out.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(out, stack) && out.getCount() + stack.getCount() <= out.getMaxStackSize();
    }

    private void insertOutput(ItemStack stack) {
        ItemStack out = inventory[OUTPUT_SLOT];
        if (out.isEmpty()) {
            inventory[OUTPUT_SLOT] = stack.copy();
        } else {
            out.grow(stack.getCount());
        }
    }

    private void consumeItems(ItemStack template, int amount) {
        int remaining = amount;
        for (int i = 0; i < INPUT_SLOTS && remaining > 0; i++) {
            if (ItemStack.isSameItemSameComponents(inventory[i], template)) {
                int take = Math.min(inventory[i].getCount(), remaining);
                inventory[i].shrink(take);
                if (inventory[i].isEmpty()) inventory[i] = ItemStack.EMPTY;
                remaining -= take;
            }
        }
    }

    // --- Item handler capability ---

    public final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return TOTAL_SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return inventory[slot]; }
        @Override public int getSlotLimit(int slot) { return slot == OUTPUT_SLOT ? 64 : 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == OUTPUT_SLOT) return false; // output-only
            return true;
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == OUTPUT_SLOT || slot >= INPUT_SLOTS) return stack;
            ItemStack existing = inventory[slot];
            if (existing.isEmpty()) {
                if (!simulate) { inventory[slot] = stack.copy(); setChanged(); }
                return ItemStack.EMPTY;
            }
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int insert = Math.min(stack.getCount(), space);
                if (insert <= 0) return stack;
                if (!simulate) { existing.grow(insert); setChanged(); }
                return stack.copyWithCount(stack.getCount() - insert);
            }
            return stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != OUTPUT_SLOT) return ItemStack.EMPTY;
            ItemStack out = inventory[OUTPUT_SLOT];
            if (out.isEmpty()) return ItemStack.EMPTY;
            int take = Math.min(amount, out.getCount());
            if (simulate) return out.copyWithCount(take);
            ItemStack result = out.copyWithCount(take);
            out.shrink(take);
            if (out.isEmpty()) inventory[OUTPUT_SLOT] = ItemStack.EMPTY;
            setChanged();
            return result;
        }
    };

    // --- NBT persistence ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        tag.putInt("Progress", progress);
        CompoundTag inv = new CompoundTag();
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (!inventory[i].isEmpty()) {
                inv.put("Slot" + i, inventory[i].save(reg));
            }
        }
        tag.put("Inventory", inv);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        progress = tag.getInt("Progress");
        CompoundTag inv = tag.getCompound("Inventory");
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            String key = "Slot" + i;
            if (inv.contains(key)) {
                inventory[i] = ItemStack.parse(reg, inv.getCompound(key)).orElse(ItemStack.EMPTY);
            } else {
                inventory[i] = ItemStack.EMPTY;
            }
        }
    }

    // --- Implicit components for item pickup ---

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        CompoundTag inv = new CompoundTag();
        boolean hasItems = false;
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (!inventory[i].isEmpty()) {
                hasItems = true;
                break;
            }
        }
        if (hasItems && level != null) {
            for (int i = 0; i < TOTAL_SLOTS; i++) {
                if (!inventory[i].isEmpty()) {
                    inv.put("Slot" + i, inventory[i].save(level.registryAccess()));
                }
            }
            builder.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(inv));
        }
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        var cd = input.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY);
        CompoundTag inv = cd.copyTag();
        if (level != null) {
            for (int i = 0; i < TOTAL_SLOTS; i++) {
                String key = "Slot" + i;
                if (inv.contains(key)) {
                    inventory[i] = ItemStack.parse(level.registryAccess(), inv.getCompound(key)).orElse(ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Inventory");
    }

    // --- Goggles ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.infinity.spatial_compressor")).withStyle(ChatFormatting.AQUA));
        String modeName = mode.getValue() == 0 ? "Compress" : "Decompress";
        tooltip.add(Component.literal("    ").append(Component.literal("Mode: " + modeName)).withStyle(ChatFormatting.GOLD));
        if (Math.abs(getSpeed()) < MIN_RPM) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.spatial_compressor.no_rotation")).withStyle(ChatFormatting.DARK_RED));
        } else if (progress > 0) {
            tooltip.add(Component.literal("    ").append(Component.literal("Processing... " + (progress * 100 / PROCESS_TIME) + "%")).withStyle(ChatFormatting.GREEN));
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }
}