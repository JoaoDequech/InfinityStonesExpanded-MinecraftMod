package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.config.ServerRules;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/**
 * Fold Bulwark: kinetic area shield with 3 tiers selected via scroll value.
 * T1: blocks explosions + stops incoming projectiles.
 * T2: T1 + damage reduction (50-90% by RPM). Never full immunity.
 * T3: T2 + prevents all block breaking inside the dome.
 * Radius scales linearly from 8 at 32 RPM to maxRadius at 256 RPM.
 */
public class FoldBulwarkBlockEntity extends com.simibubi.create.content.kinetics.base.KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 32;
    public static final int MAX_RPM_FOR_RADIUS = 256;
    public static final float STRESS = 512f;
    public static final int MIN_RADIUS = 8;

    public ScrollValueBehaviour tier;
    public UUID owner;

    private int activeRadius = 0;
    private boolean active = false;
    private boolean registered = false;

    public FoldBulwarkBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        tier = new ScrollValueBehaviour(Component.translatable("infinity.fold_bulwark.tier"), this, new CenteredSideValueBoxTransform((s, d) -> d.getAxis().isHorizontal()))
                .between(1, 3)
                .withCallback(v -> setChanged());
        tier.setValue(1);
        behaviours.add(tier);
    }

    @Override
    public void initialize() {
        super.initialize();
        updateActiveState();
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = STRESS * getTier();
        return STRESS * getTier();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        updateActiveState();
        // Register/unregister in the event handler index
        if (active && !registered) {
            FoldBulwarkEventHandler.register(this);
            registered = true;
        } else if (!active && registered) {
            FoldBulwarkEventHandler.unregister(this);
            registered = false;
        }
    }

    private void updateActiveState() {
        float rpm = Math.abs(getSpeed());
        boolean wasActive = active;
        active = ServerRules.bulwarkEnabled() && rpm >= MIN_RPM;
        if (active) {
            int maxR = ServerRules.bulwarkMaxRadius();
            float t = Math.min(1f, (rpm - MIN_RPM) / (float)(MAX_RPM_FOR_RADIUS - MIN_RPM));
            activeRadius = (int)(MIN_RADIUS + t * (maxR - MIN_RADIUS));
        } else {
            activeRadius = 0;
        }
        if (wasActive != active) {
            setChanged();
            sendData();
        }
    }

    public int getTier() {
        return tier == null ? 1 : tier.getValue();
    }

    public int getActiveRadius() {
        return activeRadius;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isInsideDome(BlockPos target) {
        if (!active) return false;
        double dx = target.getX() - worldPosition.getX();
        double dy = target.getY() - worldPosition.getY();
        double dz = target.getZ() - worldPosition.getZ();
        return dx * dx + dy * dy + dz * dz <= (double) activeRadius * activeRadius;
    }

    public boolean isInsideDome(net.minecraft.world.entity.Entity entity) {
        if (!active) return false;
        double dx = entity.getX() - (worldPosition.getX() + 0.5);
        double dy = entity.getY() - (worldPosition.getY() + 0.5);
        double dz = entity.getZ() - (worldPosition.getZ() + 0.5);
        return dx * dx + dy * dy + dz * dz <= (double) activeRadius * activeRadius;
    }

    /** Damage reduction factor for T2: 0.5 at 32 RPM, 0.9 at 256 RPM. Returns 0 if not T2+. */
    public float getDamageReduction() {
        if (!active || getTier() < 2) return 0f;
        float rpm = Math.abs(getSpeed());
        float t = Math.min(1f, (rpm - MIN_RPM) / (float)(MAX_RPM_FOR_RADIUS - MIN_RPM));
        return 0.5f + t * 0.4f;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Tier", getTier());
        tag.putBoolean("Active", active);
        tag.putInt("ActiveRadius", activeRadius);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        if (tier != null && tag.contains("Tier")) tier.setValue(tag.getInt("Tier"));
        active = tag.getBoolean("Active");
        activeRadius = tag.getInt("ActiveRadius");
    }

    @Override
    public void onChunkUnloaded() {
        if (registered) {
            FoldBulwarkEventHandler.unregister(this);
            registered = false;
        }
        super.onChunkUnloaded();
    }

    @Override
    public void remove() {
        super.remove();
        if (registered) {
            FoldBulwarkEventHandler.unregister(this);
            registered = false;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal(" ").append(Component.translatable("block.infinity.fold_bulwark")).withStyle(ChatFormatting.AQUA));
        float rpm = Math.abs(getSpeed());
        tooltip.add(Component.literal(" ").append(Component.translatable("infinity.fold_bulwark.tier_label", getTier())).withStyle(ChatFormatting.GOLD));
        if (!active) {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.fold_bulwark.inactive")).withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.literal(" ").append(Component.literal("RPM: " + String.format("%.0f", rpm))).withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.fold_bulwark.radius", activeRadius)).withStyle(ChatFormatting.BLUE));
            if (getTier() >= 2) {
                int pct = (int)(getDamageReduction() * 100);
                tooltip.add(Component.literal(" ").append(Component.translatable("infinity.fold_bulwark.damage_reduction", pct)).withStyle(ChatFormatting.YELLOW));
            }
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }
}