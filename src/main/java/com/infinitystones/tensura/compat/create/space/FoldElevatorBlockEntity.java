package com.infinitystones.tensura.compat.create.space;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fold Elevator: teleports players vertically between linked floors sharing the same filter item.
 * Jump to go up, sneak to go down. Requires 48 RPM on both origin and destination.
 * Uses SpaceLinks elevator network for floor discovery. Same dimension by default.
 */
public class FoldElevatorBlockEntity extends com.simibubi.create.content.kinetics.base.KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 48;
    public static final float STRESS = 256f;
    private static final long COOLDOWN_TICKS = 20L;

    /** Shared cooldown across all elevator blocks to prevent chain-teleport on arrival. */
    private static final Map<UUID, Long> SHARED_COOLDOWNS = new ConcurrentHashMap<>();
    /** Players who were sneaking last tick; must release sneak before descending again. */
    private static final Set<UUID> WAS_SNEAKING = ConcurrentHashMap.newKeySet();

    public FilteringBehaviour link;
    public UUID owner;
    private String linkKey;
    private boolean allowCrossDimension = false;

    public FoldElevatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        link = new FilteringBehaviour(this, new SpaceLinkSlot()).withCallback(st -> relink());
        link.setLabel(Component.translatable("infinity.space_link.label"));
        behaviours.add(link);
    }

    @Override
    public void initialize() {
        super.initialize();
        relink();
    }

    public void relink() {
        if (level == null || level.isClientSide) return;
        String oldKey = linkKey;
        linkKey = link != null ? SpaceLinks.key(link.getFilter(), owner == null ? new UUID(0, 0) : owner, level.registryAccess()) : null;
        SpaceLinks d = SpaceLinks.get(level);
        if (d != null) {
            if (oldKey != null) d.unregisterElevator(oldKey, worldPosition, dimensionId());
            if (linkKey != null) d.registerElevator(linkKey, worldPosition, dimensionId());
        }
        setChanged();
        sendData();
    }

    private String dimensionId() {
        return level == null ? "minecraft:overworld" : level.dimension().location().toString();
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
        if (rpm < MIN_RPM) return;
        if (linkKey == null) return;

        AABB checkArea = new AABB(worldPosition.above());
        List<Player> players = level.getEntitiesOfClass(Player.class, checkArea, p -> p instanceof ServerPlayer && p.isAlive());
        if (players.isEmpty()) return;

        long now = level.getGameTime();

        // Clean stale shared cooldowns every 5 seconds
        if (now % 100 == 0) {
            SHARED_COOLDOWNS.entrySet().removeIf(e -> now - e.getValue() > COOLDOWN_TICKS * 5);
        }

        for (Player player : players) {
            if (!(player instanceof ServerPlayer sp)) continue;
            UUID uuid = sp.getUUID();

            // Shared cooldown check
            Long lastUse = SHARED_COOLDOWNS.get(uuid);
            if (lastUse != null && lastUse + COOLDOWN_TICKS > now) continue;

            boolean sneaking = sp.isShiftKeyDown();

            // Detect jump by position: feet above block top (>1.15 means player jumped)
            boolean goingUp = !sp.onGround() && sp.getY() > worldPosition.getY() + 1.15;
            boolean goingDown = sneaking;
            if (!goingUp && !goingDown) {
                if (!sneaking) WAS_SNEAKING.remove(uuid);
                continue;
            }

            // Anti-sneak-hold: must release sneak before descending again
            if (goingDown) {
                if (WAS_SNEAKING.contains(uuid)) continue;
                WAS_SNEAKING.add(uuid);
            } else {
                WAS_SNEAKING.remove(uuid);
            }

            SpaceLinks d = SpaceLinks.get(level);
            if (d == null) continue;
            List<SpaceLinks.ElevatorFloor> rawFloors = d.elevatorFloors(linkKey);
            if (rawFloors.size() < 2) continue;

            // Build sorted copy: by dimension then Y ascending
            List<SpaceLinks.ElevatorFloor> sorted = new ArrayList<>(rawFloors);
            sorted.sort((a, b) -> {
                int cmp = a.dimension().compareTo(b.dimension());
                return cmp != 0 ? cmp : Integer.compare(a.pos().getY(), b.pos().getY());
            });

            // Find current floor in sorted list
            String myDim = dimensionId();
            int myIndex = -1;
            for (int i = 0; i < sorted.size(); i++) {
                SpaceLinks.ElevatorFloor f = sorted.get(i);
                if (f.pos().equals(worldPosition) && f.dimension().equals(myDim)) {
                    myIndex = i;
                    break;
                }
            }
            if (myIndex < 0) continue;

            // Find next floor in the desired direction within same dimension first
            SpaceLinks.ElevatorFloor target = null;
            if (goingUp) {
                // Next floor above in same dimension
                for (int i = myIndex + 1; i < sorted.size(); i++) {
                    SpaceLinks.ElevatorFloor f = sorted.get(i);
                    if (f.dimension().equals(myDim) && f.pos().getY() > worldPosition.getY()) {
                        target = f;
                        break;
                    }
                }
                // Fallback: cross-dimension if enabled
                if (target == null && allowCrossDimension) {
                    for (int i = myIndex + 1; i < sorted.size(); i++) {
                        target = sorted.get(i);
                        break;
                    }
                }
            } else {
                // Next floor below in same dimension
                for (int i = myIndex - 1; i >= 0; i--) {
                    SpaceLinks.ElevatorFloor f = sorted.get(i);
                    if (f.dimension().equals(myDim) && f.pos().getY() < worldPosition.getY()) {
                        target = f;
                        break;
                    }
                }
                // Fallback: cross-dimension if enabled
                if (target == null && allowCrossDimension) {
                    for (int i = myIndex - 1; i >= 0; i--) {
                        target = sorted.get(i);
                        break;
                    }
                }
            }
            if (target == null) continue;

            // Cross-dimension check
            if (!allowCrossDimension && !target.dimension().equals(myDim)) {
                sp.displayClientMessage(Component.translatable("infinity.fold_elevator.cross_dim_disabled"), true);
                continue;
            }

            // Resolve target level
            ServerLevel targetLevel;
            if (target.dimension().equals(myDim)) {
                targetLevel = (ServerLevel) level;
            } else {
                var key = net.minecraft.resources.ResourceLocation.parse(target.dimension());
                targetLevel = sp.getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, key));
                if (targetLevel == null) continue;
            }

            // Destination safety
            BlockPos destPos = target.pos().above();
            if (!targetLevel.isLoaded(destPos)) continue;
            if (!isSafeDestination(targetLevel, destPos)) {
                sp.displayClientMessage(Component.translatable("infinity.fold_elevator.unsafe_destination"), true);
                continue;
            }

            // Check destination RPM
            if (!hasMinRpmAt(targetLevel, target.pos())) {
                sp.displayClientMessage(Component.translatable("infinity.fold_elevator.no_rotation_dest"), true);
                continue;
            }

            // Teleport
            double destX = destPos.getX() + 0.5;
            double destY = destPos.getY();
            double destZ = destPos.getZ() + 0.5;
            sp.teleportTo(targetLevel, destX, destY, destZ, sp.getYRot(), sp.getXRot());
            SHARED_COOLDOWNS.put(uuid, now);

            // Sound at origin and destination
            level.playSound(null, worldPosition.above(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.5f, 1.5f);
            targetLevel.playSound(null, destPos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.5f, 1.5f);

            setChanged();
        }
    }

    private boolean isSafeDestination(ServerLevel targetLevel, BlockPos destPos) {
        return targetLevel.getBlockState(destPos).isAir() && targetLevel.getBlockState(destPos.above()).isAir();
    }

    private boolean hasMinRpmAt(ServerLevel targetLevel, BlockPos pos) {
        if (targetLevel.getBlockEntity(pos) instanceof FoldElevatorBlockEntity be) {
            return Math.abs(be.getSpeed()) >= MIN_RPM;
        }
        return false;
    }

    // --- NBT persistence ---
    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("AllowCrossDim", allowCrossDimension);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        allowCrossDimension = tag.getBoolean("AllowCrossDim");
    }

    @Override
    public void remove() {
        super.remove();
        if (level != null && !level.isClientSide && linkKey != null) {
            SpaceLinks d = SpaceLinks.get(level);
            if (d != null) d.unregisterElevator(linkKey, worldPosition, dimensionId());
        }
    }

    // --- Goggles ---
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.infinity.fold_elevator")).withStyle(ChatFormatting.AQUA));
        float rpm = Math.abs(getSpeed());
        if (rpm < MIN_RPM) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_elevator.no_rotation")).withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.literal("    ").append(Component.literal("RPM: " + String.format("%.0f", rpm))).withStyle(ChatFormatting.GREEN));
        }
        if (linkKey != null && level != null) {
            SpaceLinks d = SpaceLinks.get(level);
            if (d != null) {
                List<SpaceLinks.ElevatorFloor> floors = d.elevatorFloors(linkKey);
                tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_elevator.floors", floors.size())).withStyle(ChatFormatting.GOLD));
                if (sneaking) {
                    for (SpaceLinks.ElevatorFloor f : floors) {
                        boolean isThis = f.pos().equals(worldPosition) && f.dimension().equals(dimensionId());
                        ChatFormatting color = isThis ? ChatFormatting.WHITE : ChatFormatting.GRAY;
                        tooltip.add(Component.literal("      Y=" + f.pos().getY() + " " + f.dimension()).withStyle(color));
                    }
                }
            }
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.fold_elevator.no_filter")).withStyle(ChatFormatting.DARK_GRAY));
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }
}