package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.gauntlet.GauntletPowers;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Entry points of the complete-gauntlet acts (wheel nodes "infinity:gauntlet_act_*") and what they share.
 * press: TRUE = cast (cooldown starts), FALSE = fizzled.
 */
public final class Acts {
    public static @Nullable Boolean press(ServerPlayer p, String type, boolean alt) {
        return switch (type) {
            case "infinity:gauntlet_act_clap" -> Clap.press(p);
            case "infinity:gauntlet_act_echo" -> Echoes.press(p);
            case "infinity:gauntlet_act_seam" -> Seam.press(p, alt);
            case "infinity:gauntlet_act_tilt" -> Tilt.press(p);
            case "infinity:gauntlet_act_folio" -> Folio.press(p);
            case "infinity:gauntlet_act_thread" -> Threads.press(p, alt);
            case "infinity:gauntlet_act_globe" -> Globe.press(p, alt);
            default -> null;
        };
    }

    static boolean ready(ServerPlayer p) { return GauntletPowers.ready(p, false); }

    /** Living things around c the caster may hurt (never the caster, allies or pets). */
    static List<LivingEntity> victims(ServerPlayer p, Vec3 c, double r, boolean bosses) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != p && Rules.isLiving(e) && Rules.canHarm(p, e) && (bosses || !Rules.isBoss(e))
                        && e.position().add(0, e.getBbHeight() * 0.5, 0).distanceToSqr(c) <= r * r);
    }

    static void sound(ServerLevel l, Vec3 at, Holder<SoundEvent> s, float vol, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s.value(), SoundSource.PLAYERS, vol, pitch);
    }

    /** A block an act may lift, move or erase: no block entity (contents), no unbreakable, no sand that would fall away. */
    static boolean movable(ServerPlayer p, ServerLevel l, BlockPos pos, BlockState s) {
        return !s.isAir() && !s.hasBlockEntity() && s.getDestroySpeed(l, pos) >= 0 && !(s.getBlock() instanceof FallingBlock)
                && s.getFluidState().isEmpty() && Rules.mayEdit(p, pos);
    }

    /** Pushes a body; players need the flag so their client takes the motion. */
    static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
        if (e instanceof Player) e.hasImpulse = true;
    }

    private Acts() {}
}
