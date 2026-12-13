package com.infinitystones.tensura.world;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Vormir temple (home of the Soul Stone) at 0 63 0 of Vormir. The old datapack placed it once at world load, when
 * the chunk was often not loaded yet: the placement failed silently and was never retried. This retries until it is there.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class VormirTemple {
    private static final ResourceKey<Level> VORMIR = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "vormir"));
    private static final ResourceLocation TEMPLATE = ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "vormir/vormir");
    private static final BlockPos ORIGIN = new BlockPos(0, 63, 0);
    /** Gilded blackstone of the template near its centre (template offsets 133 39 96, 135 3 97, 138 29 94): never part of Vormir terrain. */
    private static final BlockPos[] MARKS = {ORIGIN.offset(133, 39, 96), ORIGIN.offset(135, 3, 97), ORIGIN.offset(138, 29, 94)};
    private static boolean done;

    @SubscribeEvent
    public static void started(ServerStartedEvent e) { done = false; }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (done || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != VORMIR || level.getGameTime() % 40 != 0) return;
        BlockPos mark = MARKS[0];
        if (!level.hasChunkAt(mark)) { level.setChunkForced(mark.getX() >> 4, mark.getZ() >> 4, true); return; } // loads on a later tick
        done = true;
        // shortcut: "already placed" = any marker block present; a player who mined all three would get the temple re-placed once
        for (BlockPos m : MARKS) if (level.getBlockState(m).is(Blocks.GILDED_BLACKSTONE)) return;
        var template = level.getStructureManager().get(TEMPLATE).orElse(null);
        if (template == null) { InfinityStones.LOGGER.error("Vormir temple template {} missing", TEMPLATE); return; }
        InfinityStones.LOGGER.info("Placing the Vormir temple at {} (one time, takes a moment)", ORIGIN);
        StructurePlaceSettings settings = new StructurePlaceSettings().setKnownShape(true).setIgnoreEntities(false);
        if (!template.placeInWorld(level, ORIGIN, ORIGIN, settings, level.getRandom(), 2))
            InfinityStones.LOGGER.error("Vormir temple placement failed at {}", ORIGIN);
    }

    private VormirTemple() {}
}
