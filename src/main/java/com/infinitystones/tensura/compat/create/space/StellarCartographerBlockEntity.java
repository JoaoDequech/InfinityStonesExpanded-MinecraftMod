package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stellar Cartographer: kinetic machine that scans for the nearest vanilla structure
 * of a chosen type and writes its location onto an empty Fold Card.
 * Min 96 RPM, 384 su. One search at a time per machine, global 20-tick cooldown.
 */
public class StellarCartographerBlockEntity extends com.simibubi.create.content.kinetics.base.KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 96;
    public static final float STRESS = 384f;
    private static final long MACHINE_COOLDOWN_TICKS = 100L;
    private static final long GLOBAL_COOLDOWN_TICKS = 20L;
    private static final long CACHE_TTL_TICKS = 20 * 60 * 10; // 10 minutes

    /** Global cooldown shared across all cartographer blocks. */
    private static final Map<String, Long> GLOBAL_COOLDOWNS = new ConcurrentHashMap<>();
    /** Cache: key = "dim|structureKey|chunkX|chunkZ", value = game time when cached. */
    private static final Map<String, CachedResult> RESULT_CACHE = new ConcurrentHashMap<>();

    public ScrollOptionBehaviour<CartographerTarget> target;
    public final ItemStackHandler handler = new ItemStackHandler(2) {
        @Override protected void onContentsChanged(int slot) { setChanged(); sendData(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 0) return stack.is(CreateItems.FOLD_CARD.get());
            if (slot == 1) return stack.is(CreateItems.VOID_DUST.get());
            return false;
        }
    };

    private UUID owner;
    private long lastSearchTick = -MACHINE_COOLDOWN_TICKS;
    private boolean scanning = false;
    private String lastResult = null;
    private int lastDistance = -1;

    public StellarCartographerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        target = new ScrollOptionBehaviour<>(CartographerTarget.class,
                Component.translatable("infinity.cartographer.target"), this,
                new CenteredSideValueBoxTransform((s, d) -> d.getAxis().isHorizontal()));
        behaviours.add(target);
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = STRESS;
        return STRESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        float rpm = Math.abs(getSpeed());
        if (rpm < MIN_RPM) {
            if (scanning) { scanning = false; setChanged(); sendData(); }
            return;
        }

        // Clean stale cache entries every 5 seconds
        long now = level.getGameTime();
        if (now % 100 == 0) {
            RESULT_CACHE.entrySet().removeIf(e -> now - e.getValue().timestamp > CACHE_TTL_TICKS);
            GLOBAL_COOLDOWNS.entrySet().removeIf(e -> now - e.getValue() > GLOBAL_COOLDOWN_TICKS * 5);
        }

        // Machine cooldown
        if (now - lastSearchTick < MACHINE_COOLDOWN_TICKS) return;

        // Check inputs: slot 0 = fold card, slot 1 = void dust
        ItemStack card = handler.getStackInSlot(0);
        ItemStack dust = handler.getStackInSlot(1);
        if (card.isEmpty() || !card.is(CreateItems.FOLD_CARD.get())) return;
        if (dust.isEmpty() || !dust.is(CreateItems.VOID_DUST.get())) return;

        // Card must be empty (no Dim tag)
        CompoundTag cardTag = card.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (cardTag.contains("Dim")) return;

        // Global cooldown
        String globalKey = target.get().name();
        Long lastGlobal = GLOBAL_COOLDOWNS.get(globalKey);
        if (lastGlobal != null && now - lastGlobal < GLOBAL_COOLDOWN_TICKS) return;

        // Perform search
        scanning = true;
        lastSearchTick = now;
        GLOBAL_COOLDOWNS.put(globalKey, now);
        setChanged();
        sendData();

        CartographerTarget chosen = target.get();
        TagKey<Structure> structTag = chosen.structureTag();
        int radiusChunks = rpm >= 256 ? 32 : 16;

        // Check cache
        int cx = worldPosition.getX() >> 4, cz = worldPosition.getZ() >> 4;
        String dimId = level.dimension().location().toString();
        String cacheKey = dimId + "|" + structTag.location() + "|" + cx + "|" + cz;
        CachedResult cached = RESULT_CACHE.get(cacheKey);
        if (cached != null && now - cached.timestamp < CACHE_TTL_TICKS) {
            applyResult(card, cached.pos, cached.dim, radiusChunks);
            scanning = false;
            setChanged();
            sendData();
            return;
        }

        // Actual search
        ServerLevel sl = (ServerLevel) level;
        BlockPos foundPos = sl.findNearestMapStructure(structTag, worldPosition, radiusChunks, false);
        if (foundPos != null) {
            String foundDim = sl.dimension().location().toString();
            RESULT_CACHE.put(cacheKey, new CachedResult(foundPos, foundDim, now));
            applyResult(card, foundPos, foundDim, radiusChunks);
        } else {
            lastResult = "nothing";
            lastDistance = -1;
        }

        scanning = false;
        setChanged();
        sendData();
    }

    private void applyResult(ItemStack card, BlockPos foundPos, String foundDim, int radiusChunks) {
        CompoundTag tag = card.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("Dim", foundDim);
        tag.putLong("Pos", foundPos.asLong());
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        handler.getStackInSlot(1).shrink(1); // consume void dust
        lastResult = "found";
        lastDistance = (int) Math.sqrt(worldPosition.distSqr(foundPos));
    }

    public boolean isScanning() { return scanning; }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("Scanning", scanning);
        if (lastResult != null) tag.putString("LastResult", lastResult);
        tag.putInt("LastDistance", lastDistance);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        scanning = tag.getBoolean("Scanning");
        lastResult = tag.contains("LastResult") ? tag.getString("LastResult") : null;
        lastDistance = tag.getInt("LastDistance");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal(" ").append(Component.translatable("block.infinity.stellar_cartographer")).withStyle(ChatFormatting.AQUA));
        float rpm = Math.abs(getSpeed());
        if (rpm < MIN_RPM) {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.no_rotation")).withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.literal(" ").append(Component.literal("RPM: " + String.format("%.0f", rpm))).withStyle(ChatFormatting.GREEN));
            int radius = rpm >= 256 ? 32 : 16;
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.radius", radius)).withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.target_label", Component.translatable(target.get().getTranslationKey()))).withStyle(ChatFormatting.GOLD));
            if (scanning) {
                tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.scanning")).withStyle(ChatFormatting.YELLOW));
            } else if ("nothing".equals(lastResult)) {
                tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.nothing_found")).withStyle(ChatFormatting.DARK_GRAY));
            } else if ("found".equals(lastResult) && lastDistance >= 0) {
                tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cartographer.found_distance", lastDistance)).withStyle(ChatFormatting.GREEN));
            }
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }

    private record CachedResult(BlockPos pos, String dim, long timestamp) {}
}