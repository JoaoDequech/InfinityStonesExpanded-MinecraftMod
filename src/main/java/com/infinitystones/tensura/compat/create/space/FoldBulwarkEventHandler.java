package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.ClaimsCompat;
import com.infinitystones.tensura.config.ServerRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Event-driven handler for Fold Bulwark protection.
 * Maintains a static index of active bulwarks per level for O(1) lookup.
 * Listens to explosion, damage, projectile, block break and mob griefing events.
 */
// registered by CreateRegistrar only when Create is present: its methods name a Create block entity, and the
// automatic subscriber scan would load it (and crash) on an install without Create
public final class FoldBulwarkEventHandler {

    /** Active bulwarks indexed by level, then by position. Updated by FoldBulwarkBlockEntity on tick/remove. */
    static final Map<Level, Set<FoldBulwarkBlockEntity>> ACTIVE_BULWARKS = new ConcurrentHashMap<>();

    private FoldBulwarkEventHandler() {}

    /** Returns true if the bulwark should protect the given position. Uses the shield OWNER's claim permission, never the attacker's. */
    private static boolean protect(FoldBulwarkBlockEntity fb, Level level, BlockPos pos) {
        if (fb.owner == null) return true;
        if (!ServerRules.bulwarkRespectClaims() || !ClaimsCompat.opacLoaded()) return true;
        if (!(level instanceof ServerLevel sl)) return true;
        return ClaimsCompat.canModify(fb.owner, sl, pos);
    }

    static void register(FoldBulwarkBlockEntity be) {
        if (be.getLevel() == null || be.getLevel().isClientSide) return;
        ACTIVE_BULWARKS.computeIfAbsent(be.getLevel(), k -> ConcurrentHashMap.newKeySet()).add(be);
    }

    static void unregister(FoldBulwarkBlockEntity be) {
        if (be.getLevel() == null) return;
        var set = ACTIVE_BULWARKS.get(be.getLevel());
        if (set != null) set.remove(be);
    }

    /** Clean up when a level unloads to prevent memory leaks. */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        ACTIVE_BULWARKS.remove(event.getLevel());
    }

    /** T1: Cancel explosion block damage and entity damage inside any active Bulwark dome. Respects claims. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!ServerRules.bulwarkEnabled()) return;
        Level level = event.getLevel();
        if (level.isClientSide) return;

        // Filter affected blocks: only remove if the shield OWNER can modify that position
        Iterator<BlockPos> blockIt = event.getAffectedBlocks().iterator();
        while (blockIt.hasNext()) {
            BlockPos pos = blockIt.next();
            FoldBulwarkBlockEntity fb = getBestBulwark(level, pos, 1);
            if (fb == null) continue;
            if (!protect(fb, level, pos)) continue;
            blockIt.remove();
        }

        // Filter affected entities: only protect if the shield owner can modify the entity's position
        event.getAffectedEntities().removeIf(entity -> {
            FoldBulwarkBlockEntity fb = getBestBulwark(level, entity.blockPosition(), 1);
            return fb != null && protect(fb, level, entity.blockPosition());
        });
    }

    /** T2: Reduce incoming damage for entities inside a T2+ Bulwark. Never full immunity. Bosses bypass. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDamage(LivingIncomingDamageEvent event) {
        if (!ServerRules.bulwarkEnabled()) return;
        Level level = event.getEntity().level();
        if (level.isClientSide) return;

        Entity target = event.getEntity();
        BlockPos targetPos = target.blockPosition();
        FoldBulwarkBlockEntity fb = getBestBulwark(level, targetPos, 2);
        if (fb == null) return;

        // Only reduce damage if the shield OWNER can modify the target's position
        if (!protect(fb, level, targetPos)) return;

        float reduction = fb.getDamageReduction();
        if (reduction <= 0f) return;

        var source = event.getSource();
        // Bypasses invulnerability always pass
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        // Bosses ignore damage reduction
        Entity srcEntity = source.getEntity();
        if (srcEntity != null && srcEntity.getType().is(Tags.EntityTypes.BOSSES)) return;

        float original = event.getAmount();
        float reduced = original * (1f - reduction);
        if (reduced < 0.5f && original >= 0.5f) reduced = 0.5f;
        event.setAmount(reduced);
    }

    /** T1+: Stop projectiles entering the dome from outside. Owner's projectiles pass freely. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!ServerRules.bulwarkEnabled()) return;
        Projectile proj = event.getProjectile();
        Level level = proj.level();
        if (level.isClientSide) return;

        Vec3 hitPos = event.getRayTraceResult().getLocation();
        BlockPos hitBlock = BlockPos.containing(hitPos);

        FoldBulwarkBlockEntity fb = getBestBulwark(level, hitBlock, 1);
        if (fb == null) return;

        // Owner's projectiles pass freely
        UUID ownerUuid = proj.getOwner() instanceof net.minecraft.world.entity.player.Player p ? p.getUUID() : null;
        if (ownerUuid != null && fb.owner != null && fb.owner.equals(ownerUuid)) return;

        // Check direction: only block projectiles coming FROM outside TO inside
        boolean hitInside = fb.isInsideDome(hitBlock);
        boolean originInside = fb.isInsideDome(BlockPos.containing(proj.position()));

        if (hitInside && !originInside) {
            // Entering the dome from outside — cancel
            event.setCanceled(true);
            proj.discard();
        }
        // Inside-to-outside or outside-to-outside: let pass
    }

    /** T3: Prevent block breaking inside a T3 Bulwark, unless the breaker is the owner. Respects claims. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!ServerRules.bulwarkEnabled()) return;
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (serverLevel.isClientSide) return;

        BlockPos pos = event.getPos();
        FoldBulwarkBlockEntity best = getBestBulwark(serverLevel, pos, 3);
        if (best == null) return;

        var player = event.getPlayer();
        // Owner can always break
        if (player != null && best.owner != null && best.owner.equals(player.getUUID())) return;

        // Respect claims: only protect if the shield OWNER can modify this position
        if (!protect(best, serverLevel, pos)) return;

        event.setCanceled(true);
    }

    /** T1+: Prevent mob griefing inside any Bulwark. Respects claims. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMobGrief(EntityMobGriefingEvent event) {
        if (!ServerRules.bulwarkEnabled()) return;
        Level level = event.getEntity().level();
        if (level.isClientSide) return;

        Entity entity = event.getEntity();
        BlockPos mobPos = entity.blockPosition();
        FoldBulwarkBlockEntity fb = getBestBulwark(level, mobPos, 1);
        if (fb == null || !fb.isActive()) return;

        // Only block griefing if the shield OWNER can modify this position
        if (!protect(fb, level, mobPos)) return;

        event.setCanGrief(false);
    }

    // --- Helpers using the static index ---

    private static boolean isEntityProtectedByBulwark(Level level, Entity entity, int minTier) {
        var set = ACTIVE_BULWARKS.get(level);
        if (set == null) return false;
        for (FoldBulwarkBlockEntity fb : set) {
            if (fb.isActive() && fb.getTier() >= minTier && fb.isInsideDome(entity)) return true;
        }
        return false;
    }

    private static float getBestDamageReduction(Level level, Entity entity) {
        var set = ACTIVE_BULWARKS.get(level);
        if (set == null) return 0f;
        float best = 0f;
        for (FoldBulwarkBlockEntity fb : set) {
            if (fb.isActive() && fb.getTier() >= 2 && fb.isInsideDome(entity)) {
                float r = fb.getDamageReduction();
                if (r > best) best = r;
            }
        }
        return best;
    }

    private static FoldBulwarkBlockEntity getBestBulwark(Level level, BlockPos pos, int minTier) {
        var set = ACTIVE_BULWARKS.get(level);
        if (set == null) return null;
        FoldBulwarkBlockEntity best = null;
        for (FoldBulwarkBlockEntity fb : set) {
            if (fb.isActive() && fb.getTier() >= minTier && fb.isInsideDome(pos)) {
                if (best == null || fb.getTier() > best.getTier()) best = fb;
            }
        }
        return best;
    }
}