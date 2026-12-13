package com.infinitystones.tensura.compat.create.time;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.space.DustFluid;
import com.infinitystones.tensura.compat.create.space.DustTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.joml.Vector3f;

import java.util.List;

/**
 * Temporal Chime (Time line T2): emits redstone pulses at RPM-dependent intervals.
 * Consumes Chronal Sand (hand-insert or chronal_dust fluid via pipe). Stone Socket negates cost.
 * Scroll divider multiplies the pulse interval (1x/2x/4x/8x).
 */
public class TemporalChimeBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 16;
    public static final int MAX_DUST = 64;
    public static final int PULSE_DURATION = 2; // ticks the redstone signal stays on
    private static final DustParticleOptions GREEN_NOTE = new DustParticleOptions(new Vector3f(0.18F, 0.80F, 0.44F), 1.0F);

    private int chronalDust;
    private int tickCounter;
    private int pulseTimer; // counts down from PULSE_DURATION when pulsing
    private boolean socket;
    private ScrollOptionBehaviour<ChimeDivider> divider;

    public TemporalChimeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour> behaviours) {
        divider = new ScrollOptionBehaviour<>(ChimeDivider.class,
                Component.translatable("infinity.chime.divider"), this, new com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform((s, d) -> d.getAxis().isHorizontal()));
        behaviours.add(divider);
    }

    /** Current pulse interval in ticks, accounting for RPM and divider. */
    public int getInterval() {
        float rpm = socket ? 128 : Math.abs(getSpeed());
        if (rpm < MIN_RPM) return Integer.MAX_VALUE;
        int base = (int) (200.0 / (rpm / 32.0));
        return base * divider.get().multiplier;
    }

    public boolean isPulsing() { return pulseTimer > 0; }

    @Override
    public float calculateStressApplied() {
        float impact = socket ? 0 : 64;
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        // Check socket every second
        if (level.getGameTime() % 20 == 0) {
            boolean s = com.infinitystones.tensura.compat.create.space.SocketIndex.powered(level, worldPosition, com.infinitystones.tensura.skill.Stone.TIME);
            if (s != socket) {
                socket = s;
                if (hasNetwork()) getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
                sendData();
            }
        }

        // Pulse countdown
        if (pulseTimer > 0) {
            pulseTimer--;
            if (pulseTimer == 0) {
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
                sendData();
            }
            return;
        }

        float rpm = socket ? 128 : Math.abs(getSpeed());
        boolean canWork = rpm >= MIN_RPM && (chronalDust > 0 || socket);
        if (!canWork) { tickCounter = 0; return; }

        tickCounter++;
        int interval = getInterval();
        if (tickCounter >= interval) {
            tickCounter = 0;
            if (!socket && chronalDust > 0) chronalDust--;
            pulseTimer = PULSE_DURATION;
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            if (level instanceof ServerLevel sl) {
                sl.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.5F, 1.8F);
                sl.sendParticles(GREEN_NOTE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.05);
            }
            setChanged();
            sendData();
        }
    }

    /** Hand-insert Chronal Sand. Returns remainder. */
    ItemStack insertSand(ItemStack st) {
        if (!st.is(CreateItems.CHRONAL_SAND.get())) return st;
        int space = MAX_DUST - chronalDust;
        if (space <= 0) return st;
        int take = Math.min(st.getCount(), space);
        chronalDust += take;
        setChanged();
        sendData();
        return st.copyWithCount(st.getCount() - take);
    }

    public final DustTank tank = new DustTank(
            () -> chronalDust,
            v -> { chronalDust = Math.max(0, Math.min(MAX_DUST, v)); setChanged(); sendData(); },
            MAX_DUST, false, true,
            () -> DustFluid.CHRONAL_SOURCE.get()
    );

    public final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack st) { return st.is(CreateItems.CHRONAL_SAND.get()); }
        @Override public ItemStack insertItem(int slot, ItemStack st, boolean sim) {
            if (!isItemValid(slot, st)) return st;
            int space = MAX_DUST - chronalDust;
            if (space <= 0) return st;
            int take = Math.min(st.getCount(), space);
            if (!sim) { chronalDust += take; setChanged(); sendData(); }
            return st.copyWithCount(st.getCount() - take);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean sim) { return ItemStack.EMPTY; }
    };

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.infinity.temporal_chime")).withStyle(ChatFormatting.GREEN));
        int interval = getInterval();
        if (interval < Integer.MAX_VALUE) {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.chime.goggles.frequency", interval)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.chime.goggles.next", Math.max(0, interval - tickCounter))).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable("infinity.machine.min_rpm", MIN_RPM, (int) Math.abs(getSpeed())))
                    .withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.literal("    ").append(Component.translatable("infinity.chime.goggles.dust", chronalDust, MAX_DUST)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("    ").append(Component.translatable(divider.get().getTranslationKey())).withStyle(ChatFormatting.YELLOW));
        if (socket) tooltip.add(Component.literal("    ").append(Component.translatable("infinity.machine.socket")).withStyle(ChatFormatting.LIGHT_PURPLE));
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        tag.putInt("ChronalDust", chronalDust);
        tag.putInt("TickCounter", tickCounter);
        tag.putInt("PulseTimer", pulseTimer);
        tag.putBoolean("Socket", socket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        chronalDust = tag.getInt("ChronalDust");
        tickCounter = tag.getInt("TickCounter");
        pulseTimer = tag.getInt("PulseTimer");
        socket = tag.getBoolean("Socket");
    }
}