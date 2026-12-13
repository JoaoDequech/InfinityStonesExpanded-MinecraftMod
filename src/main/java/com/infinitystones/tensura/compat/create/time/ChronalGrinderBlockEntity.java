package com.infinitystones.tensura.compat.create.time;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.space.DustFluid;
import com.infinitystones.tensura.compat.create.space.DustMakerBlockEntity;
import com.infinitystones.tensura.residue.Residues;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/**
 * Chronal Grinder (Time line, tier 1): sand and Time Residue are ground between brass gears into
 * Chronal Sand; the residue gives a big batch. Emerald-green dust streams off as a pipeable fluid.
 * 10% chance per batch to produce a Chronal Shard subproduct (dropped in-world).
 */
public class ChronalGrinderBlockEntity extends DustMakerBlockEntity {
    public static final int SAND_YIELD = 2, RESIDUE_YIELD = 32;
    public static final int CHRONAL_MIN_RPM = 32;
    public static final float CHRONAL_STRESS = 128F;
    private static final DustParticleOptions EMERALD = new DustParticleOptions(new org.joml.Vector3f(0.18F, 0.80F, 0.44F), 0.8F);
    private static final float SHARD_CHANCE = 0.10F;

    public ChronalGrinderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    @Override protected int minRpm() { return CHRONAL_MIN_RPM; }

    @Override public float calculateStressApplied() {
        float impact = socketPowered() ? 0 : CHRONAL_STRESS;
        lastStressApplied = impact;
        return impact;
    }

    @Override protected Stone stone() { return Stone.TIME; }
    @Override public boolean accepts(ItemStack st) { return st.is(Items.SAND) || st.is(Residues.ITEM.get(Stone.TIME).get()); }
    @Override protected int dustYield(ItemStack st) { return st.is(Items.SAND) ? SAND_YIELD : RESIDUE_YIELD; }
    @Override protected Item dust() { return CreateItems.CHRONAL_SAND.get(); }
    @Override protected Fluid fluid() { return DustFluid.CHRONAL_SOURCE.get(); }
    @Override protected DustParticleOptions colour() { return EMERALD; }
    @Override protected String nameKey() { return "block.infinity.chronal_grinder"; }
    @Override protected ChatFormatting nameColour() { return ChatFormatting.GREEN; }
    @Override protected int[] yields() { return new int[]{SAND_YIELD, RESIDUE_YIELD}; }
    @Override protected String yieldKey() { return "infinity.machine.yield.chronal_grinder"; }

    @Override
    protected void onBatch(ServerLevel sl) {
        // Emerald dust particles instead of HAPPY_VILLAGER
        sl.sendParticles(EMERALD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.05);
        sl.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 0.9F + sl.random.nextFloat() * 0.2F);

        // 10% chance for Chronal Shard subproduct — dropped in-world above the block
        if (sl.random.nextFloat() < SHARD_CHANCE) {
            double x = worldPosition.getX() + 0.5;
            double y = worldPosition.getY() + 1.2;
            double z = worldPosition.getZ() + 0.5;
            ItemEntity ie = new ItemEntity(sl, x, y, z, new ItemStack(CreateItems.CHRONAL_SHARD.get(), 1));
            ie.setDefaultPickUpDelay();
            sl.addFreshEntity(ie);
        }
    }
}