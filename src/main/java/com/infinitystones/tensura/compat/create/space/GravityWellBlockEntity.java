package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.shard.ShardRegistries;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

/**
 * Gravity Well: pulls ItemEntity and ExperienceOrb entities within a radius that scales with RPM.
 * Items are stored in a 9-slot buffer accessible via IItemHandler on all faces except the front.
 * XP orbs are converted to Experience Bottles. Blacklisted items (mini_joia) are never pulled.
 */
public class GravityWellBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 32;
    public static final int MAX_RADIUS = 12;
    public static final int BASE_RADIUS = 4;
    public static final float STRESS = 512f;
    private static final int BUFFER_SLOTS = 9;
    private static final int SCAN_INTERVAL = 10;
    private static final int MAX_ENTITIES_PER_SCAN = 32;

    private final ItemStackHandler buffer = new ItemStackHandler(BUFFER_SLOTS);
    private int xpStored = 0;

    public GravityWellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = STRESS;
        return STRESS;
    }

    /** Current pull radius based on RPM: base 4 at 32 RPM, +1 per additional 32 RPM, max 12. */
    public int getCurrentRadius() {
        float rpm = Math.abs(getSpeed());
        if (rpm < MIN_RPM) return 0;
        int extra = (int) ((rpm - MIN_RPM) / 32);
        return Math.min(BASE_RADIUS + extra, MAX_RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % SCAN_INTERVAL != 0) return;
        float rpm = Math.abs(getSpeed());
        if (rpm < MIN_RPM) return;

        int radius = getCurrentRadius();
        if (radius <= 0) return;

        AABB aabb = new AABB(worldPosition).inflate(radius);
        List<Entity> entities = level.getEntities((Entity) null, aabb, e ->
                (e instanceof ItemEntity || e instanceof ExperienceOrb) && e.isAlive());

        int processed = 0;
        for (Entity entity : entities) {
            if (processed >= MAX_ENTITIES_PER_SCAN) break;

            if (entity instanceof ItemEntity itemEntity) {
                if (itemEntity.hasPickUpDelay()) continue;
                if (isBlacklisted(itemEntity.getItem())) continue;
                if (tryInsertItem(itemEntity.getItem())) {
                    itemEntity.discard();
                    processed++;
                }
            } else if (entity instanceof ExperienceOrb orb) {
                xpStored += orb.value;
                orb.discard();
                processed++;
                // Convert accumulated XP to bottles (7 XP per bottle, matching vanilla smelting)
                while (xpStored >= 7) {
                    ItemStack bottle = new ItemStack(Items.EXPERIENCE_BOTTLE);
                    if (!tryInsertItem(bottle)) break;
                    xpStored -= 7;
                }
            }
        }

        if (processed > 0) {
            setChanged();
            sendData();
        }
    }

    private boolean isBlacklisted(ItemStack stack) {
        return stack.is(ShardRegistries.MINI_JOIA.get()) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("mini_gauntlet"); // bound, timed items: never vacuumed
    }

    private boolean tryInsertItem(ItemStack stack) {
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            ItemStack existing = buffer.getStackInSlot(i);
            if (existing.isEmpty()) {
                buffer.setStackInSlot(i, stack.copy());
                return true;
            }
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int space = existing.getMaxStackSize() - existing.getCount();
                if (space >= stack.getCount()) {
                    existing.grow(stack.getCount());
                    return true;
                } else if (space > 0) {
                    existing.grow(space);
                    stack.shrink(space);
                }
            }
        }
        return false;
    }

    // --- Item handler capability: output on all faces except front ---

    public final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return BUFFER_SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return buffer.getStackInSlot(slot); }
        @Override public int getSlotLimit(int slot) { return buffer.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; } // input is entity-only
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; } // no external insert
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return buffer.extractItem(slot, amount, simulate);
        }
    };

    // --- NBT persistence ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        tag.put("Buffer", buffer.serializeNBT(reg));
        tag.putInt("XpStored", xpStored);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        if (tag.contains("Buffer")) buffer.deserializeNBT(reg, tag.getCompound("Buffer"));
        xpStored = tag.getInt("XpStored");
    }

    // --- Implicit components for item pickup (anti-dupe) ---

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        boolean hasItems = false;
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            if (!buffer.getStackInSlot(i).isEmpty()) { hasItems = true; break; }
        }
        if ((hasItems || xpStored > 0) && level != null) {
            CompoundTag data = new CompoundTag();
            data.put("Buffer", buffer.serializeNBT(level.registryAccess()));
            data.putInt("XpStored", xpStored);
            builder.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        }
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        var cd = input.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY);
        CompoundTag data = cd.copyTag();
        if (level != null && data.contains("Buffer")) {
            buffer.deserializeNBT(level.registryAccess(), data.getCompound("Buffer"));
        }
        xpStored = data.getInt("XpStored");
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Buffer");
        tag.remove("XpStored");
    }

    // --- Goggles ---

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.infinity.gravity_well")).withStyle(ChatFormatting.AQUA));
        float rpm = Math.abs(getSpeed());
        int radius = getCurrentRadius();
        if (rpm < MIN_RPM) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.gravity_well.no_rotation")).withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.literal("    ").append(Component.literal("Radius: " + radius + " blocks")).withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.literal("    ").append(Component.literal("RPM: " + String.format("%.0f", rpm))).withStyle(ChatFormatting.GRAY));
        }
        int itemCount = 0;
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            if (!buffer.getStackInSlot(i).isEmpty()) itemCount += buffer.getStackInSlot(i).getCount();
        }
        tooltip.add(Component.literal("    ").append(Component.literal("Buffer: " + itemCount + " items")).withStyle(ChatFormatting.GOLD));
        if (xpStored > 0) {
            tooltip.add(Component.literal("    ").append(Component.literal("XP stored: " + xpStored)).withStyle(ChatFormatting.YELLOW));
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }
}