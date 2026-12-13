package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Aim;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A giant marionette cross appears in the sky over you and red threads drop onto every creature within 32 blocks
 * (bosses are too heavy). For 10 s they are puppets: Left, they dance and fight each other; Right, they dance and march
 * in a line to where you pointed, off a cliff if that is where it is. Players caught only dance.
 */
final class Threads {
    static final int HOOK = 20, LIFE = 200, MAX = 40;
    static final double R = 32;

    static boolean press(ServerPlayer p, boolean march) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position();
        List<LivingEntity> all = new ArrayList<>(Acts.victims(p, c, R, false));
        if (all.isEmpty()) return com.infinitystones.tensura.skill.ability.extra.Fx.fail(p, "infinity.extra.no_target");
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        List<LivingEntity> puppets = all.subList(0, Math.min(MAX, all.size()));
        Vec3 goal = march ? Aim.point(p, 64) : null;
        int[] data = new int[puppets.size() + 1];
        data[0] = march ? 1 : 0;
        for (int i = 0; i < puppets.size(); i++) data[i + 1] = puppets.get(i).getId();
        int id = ActNet.newId();
        ActNet.near(l, c, 160, ActNet.msg(ActNet.THREAD, id, 0, p.getId(), LIFE, c, Vec3.ZERO, data));
        Acts.sound(l, c, ModSounds.THREAD_PULL, 1.6F, 1F);
        final List<LivingEntity> list = new ArrayList<>(puppets);
        Tasks.add(new Tasks.Task() {
            @Override public boolean tick(int age) {
                if (!p.isAlive() || p.isRemoved()) {
                    ActNet.near(l, c, 160, ActNet.msg(ActNet.THREAD, id, ActNet.STOP, p.getId(), 0, Vec3.ZERO, Vec3.ZERO));
                    return false;
                }
                for (int i = 0; i < list.size(); i++) {
                    LivingEntity e = list.get(i);
                    if (!e.isAlive() || e.level() != l) continue;
                    if (age < HOOK) {
                        if (age % 5 == 0) Acts.push(e, e.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, 0.22, 0));
                        continue;
                    }
                    int beat = (age + i * 3) % 16;
                    if (beat == 0) {
                        e.setYRot(e.getYRot() + (i % 2 == 0 ? 90 : -90));
                        e.setYHeadRot(e.getYRot());
                        e.yBodyRot = e.getYRot();
                        Acts.push(e, e.getDeltaMovement().multiply(0.5, 0, 0.5).add(0, 0.42, 0));
                        e.fallDistance = 0;
                    }
                    if (!(e instanceof Mob mob)) continue;
                    if (march) {
                        if ((age + i) % 10 == 0) mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.35);
                    } else if ((age + i) % 10 == 0) {
                        LivingEntity foe = nearest(list, e);
                        if (foe == null) continue;
                        mob.setTarget(foe);
                        mob.getNavigation().moveTo(foe, 1.3);
                        if (e.distanceToSqr(foe) < 9 && (age + i) % 20 == 0) {
                            mob.swing(InteractionHand.MAIN_HAND);
                            Acts.push(e, foe.position().subtract(e.position()).normalize().scale(0.45).add(0, 0.2, 0));
                            Rules.hit(p, foe, 5F, 0.05F, true, Rules.HIDDEN_BOSS_CAP);
                        }
                    }
                }
                return age < LIFE;
            }
            @Override public void end() {
                for (LivingEntity e : list) if (e instanceof Mob mob && mob.isAlive()) { mob.setTarget(null); mob.getNavigation().stop(); }
            }
        });
        return true;
    }

    private static LivingEntity nearest(List<LivingEntity> list, LivingEntity self) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity o : list) {
            if (o == self || !o.isAlive() || o.level() != self.level()) continue;
            double d = o.distanceToSqr(self);
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    private Threads() {}
}
