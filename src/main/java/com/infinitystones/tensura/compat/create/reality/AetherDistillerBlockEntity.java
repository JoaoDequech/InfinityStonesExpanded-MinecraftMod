package com.infinitystones.tensura.compat.create.reality;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.space.DustFluid;
import com.infinitystones.tensura.compat.create.space.DustMakerBlockEntity;
import com.infinitystones.tensura.residue.Residues;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/**
 * Aether Distiller (Reality line, tier 1): redstone melts in the glass still and rises as crimson ribbons that settle into
 * Aether Dust; a Reality Residue gives a big batch. A redstone block counts as nine redstone.
 */
public class AetherDistillerBlockEntity extends DustMakerBlockEntity {
    public static final int REDSTONE_YIELD = 2, BLOCK_YIELD = 18, RESIDUE_YIELD = 32;
    public static final DustParticleOptions CRIMSON = new DustParticleOptions(new org.joml.Vector3f(0.89F, 0.17F, 0.23F), 0.8F);

    public AetherDistillerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    @Override protected Stone stone() { return Stone.REALITY; }
    @Override public boolean accepts(ItemStack st) { return st.is(Items.REDSTONE) || st.is(Items.REDSTONE_BLOCK) || st.is(Residues.ITEM.get(Stone.REALITY).get()); }
    @Override protected int dustYield(ItemStack st) { return st.is(Items.REDSTONE) ? REDSTONE_YIELD : st.is(Items.REDSTONE_BLOCK) ? BLOCK_YIELD : RESIDUE_YIELD; }
    @Override protected Item dust() { return CreateItems.AETHER_DUST.get(); }
    @Override protected Fluid fluid() { return DustFluid.AETHER_SOURCE.get(); }
    @Override protected DustParticleOptions colour() { return CRIMSON; }
    @Override protected String nameKey() { return "block.infinity.aether_distiller"; }
    @Override protected ChatFormatting nameColour() { return ChatFormatting.RED; }
    @Override protected int[] yields() { return new int[]{REDSTONE_YIELD, RESIDUE_YIELD}; }
    @Override protected String yieldKey() { return "infinity.machine.yield.aether_distiller"; }
    @Override protected void onBatch(ServerLevel sl) {
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 10, 0.2, 0.05, 0.2, 0.15);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRIPPING_LAVA, worldPosition.getX() + 0.5, worldPosition.getY() + 0.95, worldPosition.getZ() + 0.5, 4, 0.2, 0, 0.2, 0);
        sl.playSound(null, worldPosition, RealitySounds.DISTILLER_BATCH.get(), SoundSource.BLOCKS, 0.7F, 0.92F + sl.random.nextFloat() * 0.16F);
    }
}
