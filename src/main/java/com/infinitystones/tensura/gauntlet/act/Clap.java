package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Aim;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Hands come together and a pinpoint of collapsed space is born between them, flies to the aim and drinks everything in
 * before it bursts. Shift: the burst leaves a real crater (claims respected, containers and unbreakables kept).
 * Timeline in ticks (the client {@code ClapFx} uses the same numbers).
 */
final class Clap {
    static final int CHARGE = 30, TRAVEL = 8, PULL = 36, COLLAPSE = CHARGE + TRAVEL + PULL, END = COLLAPSE + 12;
    static final float R = 22F;
    private static final int CRATER = 6, CRATER_PER_TICK = 400;

    static boolean press(ServerPlayer p) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Vec3 aim = Aim.point(p, 48);
        Vec3 target = aim.add(p.getLookAngle().scale(-1.5)).add(0, 1.0, 0);
        boolean carve = p.isShiftKeyDown();
        int id = ActNet.newId();
        ActNet.near(l, target, 192, ActNet.msg(ActNet.CLAP, id, 0, p.getId(), R, target, Vec3.ZERO, carve ? 1 : 0));
        Acts.sound(l, p.position(), ModSounds.WARP_CHARGE, 1.3F, 1F);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CHARGE, 3, false, false, false));
        Tasks.add(new Tasks.Task() {
            final List<BlockPos> crater = new ArrayList<>();
            int carved;

            @Override public boolean tick(int age) {
                if (age >= CHARGE + TRAVEL && age < COLLAPSE) pull(p, l, target, age - CHARGE - TRAVEL);
                if (age == COLLAPSE) {
                    collapse(p, l, target);
                    if (carve) plan(p, l, target, crater);
                }
                if (age > COLLAPSE && carved < crater.size()) {
                    int to = Math.min(crater.size(), carved + CRATER_PER_TICK);
                    for (; carved < to; carved++) l.setBlock(crater.get(carved), Blocks.AIR.defaultBlockState(), 2);
                }
                return age < END || carved < crater.size();
            }
        });
        return true;
    }

    /** Everything loose within R falls toward the point, faster the closer it is. */
    private static void pull(ServerPlayer p, ServerLevel l, Vec3 c, int t) {
        float grow = Math.min(1F, (t + 1) / 12F);
        for (Entity e : l.getEntities(p, new AABB(c, c).inflate(R), e -> e instanceof ItemEntity || e instanceof LivingEntity)) {
            if (e instanceof LivingEntity le && (!Rules.canHarm(p, le) || Rules.isBoss(le) || !Rules.isLiving(le))) continue;
            Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 d = c.subtract(mid);
            double dist = d.length();
            if (dist > R || dist < 1e-3) continue;
            Vec3 dir = d.scale(1 / dist);
            double s = (0.06 + 0.32 * (1 - dist / R)) * grow;
            Vec3 v = dist < 1.4 ? d.scale(0.5) : e.getDeltaMovement().scale(0.8).add(dir.scale(s));
            if (v.length() > 1.8) v = v.normalize().scale(1.8);
            e.fallDistance = 0;
            if (e instanceof LivingEntity le) {
                Acts.push(le, v);
                if (dist < 3 && t % 8 == 0) Rules.hit(p, le, 4F, 0.02F, true, Rules.HIDDEN_BOSS_CAP);
            } else {
                e.setDeltaMovement(v);
                e.hurtMarked = true;
            }
        }
        if (t % 3 == 0) l.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 30, 3, 3, 3, 0.4);
    }

    private static void collapse(ServerPlayer p, ServerLevel l, Vec3 c) {
        for (LivingEntity e : Acts.victims(p, c, R, true)) {
            double dist = e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(c);
            if (dist < 5) Rules.hit(p, e, 60F, 0.4F, true, Rules.HIDDEN_BOSS_CAP);
            else Rules.hit(p, e, 20F, 0.12F, true, Rules.HIDDEN_BOSS_CAP);
            Vec3 out = e.position().subtract(c).normalize();
            Acts.push(e, out.scale(1.6 * (1 - dist / (R + 4))).add(0, 0.55, 0));
        }
        l.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 3, 0.2, 0.2, 0.2, 0);
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 220, 0.3, 0.3, 0.3, 0.9);
        Acts.sound(l, c, ModSounds.WARP_COLLAPSE, 3.5F, 1F);
    }

    /** The crater, outside in so it opens like something bit the ground. */
    private static void plan(ServerPlayer p, ServerLevel l, Vec3 c, List<BlockPos> out) {
        BlockPos o = BlockPos.containing(c);
        for (int dx = -CRATER; dx <= CRATER; dx++) for (int dy = -CRATER; dy <= CRATER; dy++) for (int dz = -CRATER; dz <= CRATER; dz++) {
            if (dx * dx + dy * dy + dz * dz > CRATER * CRATER) continue;
            BlockPos q = o.offset(dx, dy, dz);
            if (!l.isLoaded(q)) continue;
            BlockState s = l.getBlockState(q);
            if (s.isAir() || s.hasBlockEntity() || s.getDestroySpeed(l, q) < 0 || !Rules.mayEdit(p, q)) continue;
            out.add(q);
        }
        out.sort((a, b) -> Double.compare(b.distSqr(o), a.distSqr(o)));
    }

    private Clap() {}
}
