package com.infinitystones.tensura.skill;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Soul Stone "Effect Immunity": nothing harmful sticks, from any mod. Every effect whose category is HARMFUL is refused
 * when applied and cleared if one slips through; damage that comes from an effect or a condition (wither, poison and
 * other ownerless magic, plus the damage types in the tag {@code infinity:soul_ward}, e.g. other mods' radiation) is
 * cancelled; and nothing may stop the bearer from healing.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class SoulWard {
    /** Extra damage types the ward cancels (datapack-extendable; other mods' entries are optional). */
    public static final TagKey<DamageType> BLOCKED = TagKey.create(Registries.DAMAGE_TYPE, InfinityStones.id("soul_ward"));

    private static StoneTree.Node node() { return StoneTree.of(Stone.SOUL).nodes.get("effect_immune"); }

    public static boolean isActive(LivingEntity e) {
        if (!(e instanceof Player p) || !Stone.SOUL.isHeldBy(p)) return false;
        StoneTree.Node n = node();
        // same rule NodeEffects uses for passives: carried, unlocked, and switched on only if it is a switchable passive
        return n != null && StoneProgress.learned(p, Stone.SOUL) && !(n.upper() && StoneTier.hidden(p, n))
                && StoneProgress.isUnlocked(p, Stone.SOUL, n.id()) && (!n.isPassiveToggle() || NodeEffects.isToggled(p, n));
    }

    private static boolean harmful(MobEffectInstance i) { return i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void applicable(MobEffectEvent.Applicable e) {
        if (harmful(e.getEffectInstance()) && isActive(e.getEntity())) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Anything applied around the event (commands, direct map edits by other mods) is cleared within a quarter second. */
    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || p.tickCount % 5 != 0 || !isActive(p)) return;
        for (MobEffectInstance i : List.copyOf(p.getActiveEffects())) if (harmful(i)) p.removeEffect(i.getEffect());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void damage(LivingIncomingDamageEvent e) {
        DamageSource s = e.getSource();
        boolean ownerless = s.getEntity() == null && s.getDirectEntity() == null;
        boolean fromEffect = s.is(DamageTypes.WITHER) || s.is(BLOCKED) || (ownerless && s.is(DamageTypes.MAGIC));
        if (fromEffect && !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && isActive(e.getEntity())) e.setCanceled(true);
    }

    /** Last word on healing: another mod's anti-heal veto does not reach the bearer. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void heal(LivingHealEvent e) {
        if (e.isCanceled() && isActive(e.getEntity())) e.setCanceled(false);
    }

    private SoulWard() {}
}
