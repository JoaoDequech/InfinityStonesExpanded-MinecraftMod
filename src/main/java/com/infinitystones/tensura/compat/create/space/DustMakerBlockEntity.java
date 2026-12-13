package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.skill.Stone;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * Tier-1 dust maker of a stone line (Void Condenser, Aether Distiller...): turns a farmable item into the line's dust with
 * rotation from below; the stone's residue gives a big batch. Free (no rotation, no stress) next to a seated stone of the
 * line. Slot 0 takes the input, slot 1 gives the dust; pumps draw the dust off as a stream.
 */
public abstract class DustMakerBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    public static final int MIN_RPM = 16, WORK = 200, OUT_MAX = 64;
    /** Override in subclasses to change the minimum RPM requirement. */
    protected int minRpm() { return MIN_RPM; }
    protected ItemStack input = ItemStack.EMPTY;
    protected int output, progress;
    private boolean socket, running;

    protected DustMakerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    protected abstract Stone stone();
    public abstract boolean accepts(ItemStack st);
    protected abstract int dustYield(ItemStack st);
    protected abstract Item dust();
    protected abstract Fluid fluid();
    protected abstract DustParticleOptions colour();
    protected abstract String nameKey();
    protected abstract ChatFormatting nameColour();
    /** Small and big yield, for the goggles line. */
    protected abstract int[] yields();
    /** Translation key for the goggle yield line (each subclass has its own inputs). */
    protected abstract String yieldKey();
    /** One batch of dust done (sound). */
    protected abstract void onBatch(ServerLevel sl);

    public boolean socketPowered() { return socket; }
    /** Working right now (synced, drives the loop sound and the stirring). */
    public boolean running() { return running; }
    /** Dust waiting inside, 0..1 (the glowing level in the glass). */
    public float fill() { return Math.min(1F, output / (float) OUT_MAX); }

    @Override
    public float calculateStressApplied() {
        float impact = socket ? 0 : 4;
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 20 == 0) {
            boolean s = SocketIndex.powered(level, worldPosition, stone());
            if (s != socket) { socket = s; if (hasNetwork()) getOrCreateNetwork().updateStressFor(this, calculateStressApplied()); sendData(); }
        }
        float rpm = socket ? 128 : Math.abs(getSpeed());
        boolean work = !input.isEmpty() && rpm >= minRpm() && output + dustYield(input) <= OUT_MAX;
        if (work != running) { running = work; sendData(); }
        if (!work) { progress = 0; return; }
        progress += Math.max(1, (int) (rpm / 8));
        if (level instanceof ServerLevel sl && level.getGameTime() % 4 == 0)
            sl.sendParticles(colour(), worldPosition.getX() + 0.5, worldPosition.getY() + 1.05, worldPosition.getZ() + 0.5, 3, 0.25, 0.05, 0.25, 0.02);
        if (progress < WORK) return;
        progress = 0;
        output += dustYield(input);
        input.shrink(1);
        if (level instanceof ServerLevel sl) {
            onBatch(sl);
            sl.sendParticles(colour(), worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 18, 0.3, 0.3, 0.3, 0.02);
        }
        setChanged(); sendData();
    }

    /** Hand use: an accepted item goes in. */
    ItemStack insert(ItemStack st) {
        if (!accepts(st)) return st;
        if (input.isEmpty()) { input = st.split(Math.min(st.getCount(), 64)); }
        else if (ItemStack.isSameItemSameComponents(input, st)) { int n = Math.min(st.getCount(), 64 - input.getCount()); input.grow(n); st.shrink(n); }
        setChanged(); sendData();
        return st;
    }

    ItemStack takeOutput() {
        if (output == 0) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(dust(), output);
        output = 0; setChanged(); sendData();
        return out;
    }

    ItemStack takeInput() {
        ItemStack s = input; input = ItemStack.EMPTY; setChanged(); sendData();
        return s;
    }

    /** The same dust, drawn off as a stream by a pump (1 dust = 100 mB). */
    public final DustTank tank = new DustTank(() -> output, v -> { output = Math.max(0, v); setChanged(); sendData(); }, OUT_MAX, false, true, this::fluid);

    public final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return 2; }
        @Override public ItemStack getStackInSlot(int slot) { return slot == 0 ? input : output == 0 ? ItemStack.EMPTY : new ItemStack(dust(), output); }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack st) { return slot == 0 && accepts(st); }
        @Override public ItemStack insertItem(int slot, ItemStack st, boolean sim) {
            if (slot != 0 || !accepts(st) || !input.isEmpty() && !ItemStack.isSameItemSameComponents(input, st)) return st;
            int n = Math.min(st.getCount(), 64 - input.getCount());
            if (n <= 0) return st;
            if (!sim) { if (input.isEmpty()) input = st.copyWithCount(n); else input.grow(n); setChanged(); sendData(); }
            return st.copyWithCount(st.getCount() - n);
        }
        @Override public ItemStack extractItem(int slot, int n, boolean sim) {
            if (slot != 1 || output == 0) return ItemStack.EMPTY;
            int k = Math.min(n, output);
            if (!sim) { output -= k; setChanged(); sendData(); }
            return new ItemStack(dust(), k);
        }
    };

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable(nameKey())).withStyle(nameColour()));
        tooltip.add(Component.literal("    ").append(Component.translatable("infinity.machine.input", input.isEmpty() ? Component.literal("-") : input.getHoverName(), input.getCount())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("    ").append(Component.translatable("infinity.machine.dust", output, OUT_MAX)).withStyle(nameColour()));
        tooltip.add(Component.literal("    ").append(Component.translatable(yieldKey(), yields()[0], yields()[1])).withStyle(ChatFormatting.DARK_GRAY));
        if (socket) tooltip.add(Component.literal("    ").append(Component.translatable("infinity.machine.socket")).withStyle(ChatFormatting.LIGHT_PURPLE));
        else {
            float rpm = Math.abs(getSpeed());
            tooltip.add(Component.literal("    ").append(Component.translatable(rpm >= minRpm() ? "infinity.machine.running" : "infinity.machine.min_rpm", minRpm(), (int) rpm))
                    .withStyle(rpm >= minRpm() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        super.addToGoggleTooltip(tooltip, sneaking);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.write(tag, reg, client);
        if (!input.isEmpty()) tag.put("Input", input.save(reg));
        tag.putInt("Output", output);
        tag.putInt("Progress", progress);
        tag.putBoolean("Socket", socket);
        tag.putBoolean("Running", running);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider reg, boolean client) {
        super.read(tag, reg, client);
        input = tag.contains("Input") ? ItemStack.parseOptional(reg, tag.getCompound("Input")) : ItemStack.EMPTY;
        output = tag.getInt("Output");
        progress = tag.getInt("Progress");
        socket = tag.getBoolean("Socket");
        running = tag.getBoolean("Running");
    }
}
