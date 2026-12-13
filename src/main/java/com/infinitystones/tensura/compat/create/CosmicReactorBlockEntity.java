package com.infinitystones.tensura.compat.create;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Block entity for the Cosmic Reactor. Consumes Create rotation (stress) and
 * converts it into an internal Cosmic Energy counter. Operates within a safe
 * RPM band (32-256); outside it, energy production stops and overload/decay
 * flags are set for visual feedback.
 *
 * <p>Visual states mirror the Stellar Crucible pattern so the renderer can
 * drive distinct effects per state without polling multiple booleans.</p>
 */
public class CosmicReactorBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {

    public static final int MIN_RPM = 32;
    public static final int MAX_RPM = 256;
    public static final float BASE_STRESS = 4.0f;
    public static final float ENERGY_PER_TICK_AT_MIN = 1.0f;
    public static final float ENERGY_PER_TICK_AT_MAX = 8.0f;

    /** Visual machine states for the renderer. */
    public enum MachineState {
        IDLE, STARTING, WORKING, COMPLETED, OVERLOADED
    }

    private long cosmicEnergyStored;
    private boolean overloaded;
    private boolean decaying;
    private MachineState machineState = MachineState.IDLE;
    private int ticksInState;
    private long completionEnergyThreshold = 10_000L;

    public CosmicReactorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.cosmicEnergyStored = 0;
        this.overloaded = false;
        this.decaying = false;
    }

    @Override
    public float calculateStressApplied() {
        float rpm = Math.abs(getSpeed());
        if (rpm < 0.1f) {
            lastStressApplied = 0;
            return 0;
        }
        float ratio = Math.min(1.0f, Math.max(0.0f, (rpm - MIN_RPM) / (float) (MAX_RPM - MIN_RPM)));
        float stress = BASE_STRESS * (1.0f + 3.0f * ratio);
        lastStressApplied = stress;
        return stress;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        float rpm = Math.abs(getSpeed());
        ticksInState++;

        // State machine
        if (rpm > MAX_RPM) {
            transitionTo(MachineState.OVERLOADED);
            overloaded = true;
            decaying = false;
            return;
        }
        if (rpm < MIN_RPM) {
            if (machineState != MachineState.IDLE) {
                transitionTo(MachineState.IDLE);
            }
            decaying = true;
            overloaded = false;
            return;
        }

        overloaded = false;
        decaying = false;

        float ratio = (rpm - MIN_RPM) / (float) (MAX_RPM - MIN_RPM);
        float gain = ENERGY_PER_TICK_AT_MIN + (ENERGY_PER_TICK_AT_MAX - ENERGY_PER_TICK_AT_MIN) * ratio;
        cosmicEnergyStored += (long) Math.max(1, gain);

        // State transitions based on energy accumulation
        if (cosmicEnergyStored >= completionEnergyThreshold && machineState == MachineState.WORKING) {
            transitionTo(MachineState.COMPLETED);
        } else if (machineState == MachineState.COMPLETED && ticksInState > 40) {
            // After completion flash, reset to working or idle
            cosmicEnergyStored = 0;
            completionEnergyThreshold = 10_000L + level.random.nextInt(5000);
            transitionTo(MachineState.WORKING);
        } else if (machineState == MachineState.IDLE || machineState == MachineState.STARTING) {
            if (ticksInState > 60 && machineState == MachineState.STARTING) {
                transitionTo(MachineState.WORKING);
            } else if (machineState == MachineState.IDLE) {
                transitionTo(MachineState.STARTING);
            }
        }
    }

    private void transitionTo(MachineState newState) {
        if (machineState != newState) {
            machineState = newState;
            ticksInState = 0;
            setChanged();
        }
    }

    public long getCosmicEnergyStored() {
        return cosmicEnergyStored;
    }

    public boolean isOverloaded() {
        return overloaded;
    }

    public boolean isDecaying() {
        return decaying;
    }

    public boolean isRunning() {
        return Math.abs(getSpeed()) > 0.1f;
    }

    public MachineState getMachineState() {
        return machineState;
    }

    public int getTicksInState() {
        return ticksInState;
    }

    /** Progress toward next completion (0.0 to 1.0). */
    public float getProgress() {
        return Math.min(1.0f, cosmicEnergyStored / (float) completionEnergyThreshold);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putLong("CosmicEnergy", cosmicEnergyStored);
        tag.putBoolean("Overloaded", overloaded);
        tag.putBoolean("Decaying", decaying);
        tag.putString("MachineState", machineState.name());
        tag.putInt("TicksInState", ticksInState);
        tag.putLong("CompletionThreshold", completionEnergyThreshold);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        cosmicEnergyStored = tag.getLong("CosmicEnergy");
        overloaded = tag.getBoolean("Overloaded");
        decaying = tag.getBoolean("Decaying");
        if (tag.contains("MachineState")) {
            try {
                machineState = MachineState.valueOf(tag.getString("MachineState"));
            } catch (IllegalArgumentException e) {
                machineState = MachineState.IDLE;
            }
        }
        ticksInState = tag.getInt("TicksInState");
        if (tag.contains("CompletionThreshold")) {
            completionEnergyThreshold = tag.getLong("CompletionThreshold");
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal(" ").append(Component.translatable("block.infinity.cosmic_reactor")).withStyle(ChatFormatting.LIGHT_PURPLE));
        float rpm = Math.abs(getSpeed());
        tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cosmic_reactor.tooltip.rpm", MIN_RPM, MAX_RPM)).withStyle(ChatFormatting.GRAY));
        if (overloaded) {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cosmic_reactor.status.overload")).withStyle(ChatFormatting.DARK_RED));
        } else if (machineState == MachineState.IDLE || rpm < MIN_RPM) {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cosmic_reactor.status.idle")).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cosmic_reactor.status.active")).withStyle(ChatFormatting.GREEN));
            int pct = (int)(getProgress() * 100);
            tooltip.add(Component.literal(" ").append(Component.translatable("infinity.cosmic_reactor.goggles.energy", String.format("%,d", cosmicEnergyStored), String.format("%,d", completionEnergyThreshold), pct + "%")).withStyle(ChatFormatting.AQUA));
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }
}