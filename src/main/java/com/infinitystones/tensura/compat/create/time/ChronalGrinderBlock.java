package com.infinitystones.tensura.compat.create.time;

import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.infinitystones.tensura.compat.create.space.DustMakerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Chronal Grinder block: shaft from below, sand or Time Residue in by hand/funnel; empty hand takes the Chronal Sand. */
public class ChronalGrinderBlock extends DustMakerBlock {
    public ChronalGrinderBlock(Properties p) { super(p); }

    @Override public BlockEntityType<? extends ChronalGrinderBlockEntity> getBlockEntityType() { return CreateMachineBlockEntities.CHRONAL_GRINDER.get(); }
}