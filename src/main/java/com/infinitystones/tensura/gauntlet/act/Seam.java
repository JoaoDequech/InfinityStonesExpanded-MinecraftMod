package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Aim;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * A zipper drawn across the air in front of you: it unzips left to right onto the cosmos behind the world, drinks in
 * what stands near it and holds it inside the crack; when it zips shut whatever is still inside is hurt hard and spat out.
 * Left: 5 s open. Right: 10 s. Timeline shared with SeamFx.
 */
final class Seam {
    static final int OPEN = 16, HOLD = 100, HOLD_LONG = 200, CLOSE = 12;
    static final double HALF = 9, REACH = 6;

    static boolean press(ServerPlayer p, boolean longer) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 c = Aim.point(p, 18).subtract(look.scale(1.2));
        c = new Vec3(c.x, Math.max(c.y, p.getY() + 1.6), c.z);
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        Vec3 a = c.subtract(right.scale(HALF)), b = c.add(right.scale(HALF));
        int hold = longer ? HOLD_LONG : HOLD, total = OPEN + hold + CLOSE;
        int id = ActNet.newId();
        ActNet.near(l, c, 160, ActNet.msg(ActNet.SEAM, id, 0, p.getId(), hold, a, b));
        Acts.sound(l, a, ModSounds.SEAM_OPEN, 1.5F, 1F);
        Tasks.add(new Tasks.Task() {
            final Set<Integer> caught = new HashSet<>();
            @Override public boolean tick(int age) {
                if (p.isRemoved()) return false;
                double open;
                if (age < OPEN) open = (age + 1.0) / OPEN;
                else if (age < OPEN + hold) open = 1;
                else open = 1 - (age - OPEN - hold + 1.0) / CLOSE;
                if (age >= OPEN / 2 && age < OPEN + hold) drink(p, l, a, b, open, age, caught);
                if (age == OPEN + hold) Acts.sound(l, b, ModSounds.SEAM_CLOSE, 1.6F, 1F);
                if (age == total - 1) shut(p, l, a, b, caught);
                return age < total;
            }
        });
        return true;
    }

    private static Vec3 nearest(Vec3 a, Vec3 b, Vec3 x, double open) {
        Vec3 ab = b.subtract(a);
        double t = Math.max(0, Math.min(open, x.subtract(a).dot(ab) / ab.lengthSqr()));
        return a.add(ab.scale(t));
    }

    private static void drink(ServerPlayer p, ServerLevel l, Vec3 a, Vec3 b, double open, int age, Set<Integer> caught) {
        AABB box = new AABB(a, b).inflate(REACH);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && Rules.isLiving(e) && Rules.canHarm(p, e))) {
            Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 q = nearest(a, b, mid, open);
            Vec3 d = q.subtract(mid);
            double dist = d.length();
            if (dist > REACH) continue;
            boolean boss = Rules.isBoss(e);
            if (dist < 1.1 && !boss) {
                caught.add(e.getId());
                Acts.push(e, d.scale(0.6));
                e.fallDistance = 0;
                if (e instanceof Player) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                if (age % 20 == 0) Rules.hit(p, e, 3F, 0.02F, false, Rules.PUBLIC_BOSS_CAP);
            } else {
                double s = (boss ? 0.03 : 0.09) + 0.16 * (1 - dist / REACH);
                Acts.push(e, e.getDeltaMovement().scale(0.85).add(d.normalize().scale(s)));
                e.fallDistance = 0;
            }
        }
    }

    private static void shut(ServerPlayer p, ServerLevel l, Vec3 a, Vec3 b, Set<Integer> caught) {
        Vec3 normal = b.subtract(a).cross(new Vec3(0, 1, 0)).normalize();
        for (int id : caught) {
            if (!(l.getEntity(id) instanceof LivingEntity e) || !e.isAlive()) continue;
            Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
            if (nearest(a, b, mid, 1).distanceTo(mid) > 2.5) continue;
            Rules.hit(p, e, 30F, 0.2F, false, Rules.PUBLIC_BOSS_CAP);
            Acts.push(e, normal.scale(e.getRandom().nextBoolean() ? 1.1 : -1.1).add(0, 0.7, 0));
        }
    }

    private Seam() {}
}
