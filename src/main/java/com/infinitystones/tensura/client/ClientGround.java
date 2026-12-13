package com.infinitystones.tensura.client;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground near a height, for client effects. MOTION_BLOCKING_NO_LEAVES is a server-only heightmap: on the client it
 * reads as the bottom of the world (pages and debris were drawn underground). The top of the column is also wrong under
 * floating islands, trees and roofs, so this looks down from just above the given height instead.
 */
public final class ClientGround {
    public static final int NONE = Integer.MIN_VALUE;

    /** Y of the first solid or liquid block found going down from {@code nearY + 3} to {@code nearY - range}, or {@link #NONE}. */
    public static int top(Level l, int x, int z, double nearY, int range) {
        int from = Mth.floor(nearY) + 3, to = Math.max(l.getMinBuildHeight(), Mth.floor(nearY) - range);
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(x, from, z);
        for (int y = from; y >= to; y--) {
            q.setY(y);
            BlockState s = l.getBlockState(q);
            if (!s.getFluidState().isEmpty() || !s.getCollisionShape(l, q).isEmpty()) return y;
        }
        return NONE;
    }

    private ClientGround() {}
}
