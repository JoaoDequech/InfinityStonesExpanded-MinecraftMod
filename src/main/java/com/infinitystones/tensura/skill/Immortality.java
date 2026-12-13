package com.infinitystones.tensura.skill;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Soul Stone's "immortal" switch (wheel toggle, OFF by default). While ON and the Soul Stone is carried, death is
 * cancelled and the holder is left at 1 health. Works with or without Tensura.
 */
public final class Immortality {
    /** The Soul tree node this switch belongs to (its wheel toggle is the single source of truth). */
    public static StoneTree.Node node() { return StoneTree.of(Stone.SOUL).nodes.get("immortal"); }

    /** Server-side switch (wheel, Tensura skill menu). */
    public static void toggle(net.minecraft.server.level.ServerPlayer player) {
        StoneTree.Node n = node();
        if (n != null && !StoneTier.hidden(player, n)) NodeEffects.setToggle(player, n, !NodeEffects.isToggled(player, n));
    }

    /** ON (wheel switch), unlocked and the Soul Stone carried. */
    public static boolean isActive(LivingEntity entity) {
        if (!(entity instanceof Player p) || !Stone.SOUL.isHeldBy(p) || p.getTags().contains("burn")) return false;
        StoneTree.Node n = node();
        return n != null && NodeEffects.isToggled(p, n) && StoneProgress.isUnlocked(p, Stone.SOUL, n.id());
    }

    @EventBusSubscriber(modid = InfinityStones.MOD_ID)
    public static final class Guard {
        /** Safety net independent of skill-hook ordering or other mods' vetoes. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onDeath(LivingDeathEvent event) {
            if (isActive(event.getEntity())) {
                event.setCanceled(true);
                event.getEntity().setHealth(1F);
            }
        }
    }

    private Immortality() {}
}
