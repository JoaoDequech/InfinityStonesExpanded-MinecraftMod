package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.residue.Residues;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** Void Condenser (Space line, tier 1): grinds Eyes of Ender into Void Dust; a Space Residue gives a big batch. */
public class VoidCondenserBlockEntity extends DustMakerBlockEntity {
    public static final int EYE_YIELD = 4, RESIDUE_YIELD = 32;
    /** The Space line's blue (same as Void Dust and the stone). */
    private static final DustParticleOptions BLUE_DUST = new DustParticleOptions(new org.joml.Vector3f(0.30F, 0.62F, 1.0F), 0.8F);

    public VoidCondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    @Override protected Stone stone() { return Stone.SPACE; }
    @Override public boolean accepts(ItemStack st) { return st.is(Items.ENDER_EYE) || st.is(Residues.ITEM.get(Stone.SPACE).get()); }
    @Override protected int dustYield(ItemStack st) { return st.is(Items.ENDER_EYE) ? EYE_YIELD : RESIDUE_YIELD; }
    @Override protected Item dust() { return CreateItems.VOID_DUST.get(); }
    @Override protected Fluid fluid() { return DustFluid.SOURCE.get(); }
    @Override protected DustParticleOptions colour() { return BLUE_DUST; }
    @Override protected String nameKey() { return "block.infinity.void_condenser"; }
    @Override protected ChatFormatting nameColour() { return ChatFormatting.AQUA; }
    @Override protected int[] yields() { return new int[]{EYE_YIELD, RESIDUE_YIELD}; }
    @Override protected String yieldKey() { return "infinity.machine.yield"; }
    @Override protected void onBatch(ServerLevel sl) {
        sl.playSound(null, worldPosition, SoundEvents.ENDER_EYE_DEATH, SoundSource.BLOCKS, 0.6F, 0.8F + sl.random.nextFloat() * 0.3F);
    }
}
