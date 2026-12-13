package com.infinitystones.tensura.skill.ability.extra.v2a;

import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.ability.extra.Ability;
import com.infinitystones.tensura.skill.ability.extra.Aim;
import com.infinitystones.tensura.skill.ability.extra.Executions;
import com.infinitystones.tensura.skill.ability.extra.Fx;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import com.infinitystones.tensura.wheel.BodyPoses;
import com.infinitystones.tensura.wheel.WheelPayloads;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reality Hold (complete gauntlet, hidden). Whatever living being you look at is torn to you and hangs in the air a few
 * blocks in front of you, a little above your eyes, inside a thin red bubble; your gauntlet arm points at it and the
 * hand closes and opens as you work it.
 * <ul>
 *   <li>Scroll up: the bubble presses in (the body is crushed smaller and smaller); scroll down: it pulls out on every
 *       side (the body is stretched). Pressure hurts in proportion; it never kills by itself.</li>
 *   <li>Held at the full end of either side for a second: fully closed, the body implodes to a speck and pops; fully
 *       open, it bursts apart in every direction. Both are bloody.</li>
 *   <li>Right click: lets go (slow falling). Anything that breaks the hold (caster dies, leaves, loses the gauntlet,
 *       target too far) lets go the same way.</li>
 * </ul>
 * Captives are held by position only; a held player can do nothing (see {@link HandLock}).
 */
public final class RealityHold implements Ability {
    public static final RealityHold INSTANCE = new RealityHold();
    private static final Map<UUID, Session> ACTIVE = new HashMap<>();
    private static final Map<UUID, Session> HELD = new HashMap<>();
    private static final int AIM_RANGE = 64, CAP = 2400, FINISH_HOLD = 20, FINISH_ANIM = 14;
    /** One scroll notch moves the grip this much (-1 = torn open, +1 = crushed shut). */
    private static final float STEP = 0.1F;

    @Override public Stone stone() { return Stone.REALITY; }

    @Override
    public boolean press(ServerPlayer p, boolean alt) {
        Session s = ACTIVE.get(p.getUUID());
        if (s != null) { s.release(); return true; }
        if (alt) return Fx.fail(p, "infinity.v2a.creator.none");
        LivingEntity t = Aim.living(p, AIM_RANGE, e -> Rules.canHarm(p, e) && !HELD.containsKey(e.getUUID()) && !CreatorHand.isHeld(e));
        if (t == null) return Fx.fail(p, "infinity.v2a.creator.nobody");
        s = new Session(p, t);
        ACTIVE.put(p.getUUID(), s);
        HELD.put(t.getUUID(), s);
        Tasks.add(s);
        return true;
    }

    /** Caster input: 10 = press in (scroll up), 11 = pull out (scroll down), 2 = let go. */
    static boolean input(ServerPlayer p, int action) {
        Session s = ACTIVE.get(p.getUUID());
        if (s == null) return false;
        if (action == 10) s.nudge(STEP);
        else if (action == 11) s.nudge(-STEP);
        else if (action == 2) s.release();
        return true;
    }

    static boolean isHeld(Entity e) { return HELD.containsKey(e.getUUID()); }

    static boolean active(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }

    private static boolean holdsAll(ServerPlayer p) {
        for (Stone s : Stone.values()) if (!s.isHeldBy(p)) return false;
        return true;
    }

    /** Phases sent to clients: 1 holding, 2 burst (torn open), 3 implode (crushed shut), 0 gone. */
    private static final class Session implements Tasks.Task {
        final ServerPlayer p; final LivingEntity e; final ServerLevel l;
        float grip, shown = Float.NaN;
        int atEnd, phase = 1, phaseAge;
        boolean done;

        Session(ServerPlayer p, LivingEntity e) {
            this.p = p; this.e = e; this.l = p.serverLevel();
            Bits.farSound(l, e.position(), SoundEvents.BEACON_POWER_SELECT, 0.6F, 0.5F, 80);
            Bits.farSound(l, e.position(), SoundEvents.WARDEN_SONIC_CHARGE, 0.4F, 1.6F, 80);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new WheelPayloads.BodyPose(p.getId(), BodyPoses.GRASP, -1, Stone.REALITY.ordinal(), "reality_hold"));
        }

        void nudge(float d) {
            if (phase != 1) return;
            float before = grip;
            grip = Mth.clamp(grip + d, -1F, 1F);
            if (grip != before) {
                float k = Math.abs(grip);
                Fx.sound(l, e.position(), grip > 0 ? SoundEvents.BONE_BLOCK_STEP : SoundEvents.SLIME_SQUISH, 0.4F + 0.5F * k, (grip > 0 ? 0.9F : 0.6F) - 0.3F * k);
            }
        }

        /** Where the captive hangs: in front of the caster, a little above the eyes, further for bigger bodies. */
        Vec3 anchor() {
            Vec3 look = p.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            double size = Math.max(e.getBbWidth(), e.getBbHeight());
            double dist = Mth.clamp(2.6 + size * 1.1, 3.0, 12.0);
            return p.getEyePosition().add(flat.scale(dist)).add(0, 0.5 + size * 0.15 - e.getBbHeight() * 0.5, 0);
        }

        @Override
        public boolean tick(int age) {
            if (done) return false;
            boolean broken = !p.isAlive() || p.hasDisconnected() || p.level() != l || !holdsAll(p)
                    || !e.isAlive() || e.isRemoved() || e.level() != l || e.distanceToSqr(p) > 48 * 48 || age > CAP;
            if (broken && phase == 1) { release(); return false; }
            if (phase != 1) return finishing();
            Bits.place(e, anchor());
            if (e instanceof ServerPlayer sp) HandLock.enforce(sp);
            if (!(e instanceof ServerPlayer)) e.setYRot(e.getYRot() + (float) Math.sin(age * 0.07) * 0.4F); // a slow helpless turn (players keep their camera)
            float k = Math.abs(grip);
            // pressure: hurts in proportion, never kills by itself
            if (k >= 0.3F && age % 10 == 0) {
                float dmg = e.getMaxHealth() * 0.03F * k * k;
                if (e.getHealth() - dmg > 1F) Executions.silently(l.getServer(), () -> { e.invulnerableTime = 0; e.hurt(e.damageSources().magic(), dmg); });
                if (k > 0.6F) Fx.sound(l, e.position(), SoundEvents.WARDEN_HEARTBEAT, 0.3F + 0.4F * k, 0.8F + 0.6F * k);
            }
            AABB bb = e.getBoundingBox();
            Vec3 c = bb.getCenter();
            if (age % 3 == 0) { // red film shimmering on the bubble
                double r = Math.max(bb.getXsize(), bb.getYsize()) * 0.75 * (1 - 0.3 * Math.max(grip, 0)) + 0.2;
                l.sendParticles(Fx.dust(0xE0182A, 0.8F), c.x, c.y, c.z, 3, r * 0.6, r * 0.6, r * 0.6, 0);
            }
            if (k > 0.5F && age % 4 == 0) // blood starts to seep
                l.sendParticles(Fx.dust(0x6A0606, 1.2F), c.x, c.y, c.z, (int) (2 + 6 * k), bb.getXsize() * 0.3, bb.getYsize() * 0.3, bb.getXsize() * 0.3, 0);
            // full end held: finish
            if (k >= 0.999F) {
                atEnd++;
                if (atEnd == 1) Bits.farSound(l, c, SoundEvents.WARDEN_SONIC_CHARGE, 0.7F, grip > 0 ? 1.4F : 0.7F, 90);
                if (atEnd >= FINISH_HOLD) { phase = grip > 0 ? 3 : 2; phaseAge = 0; }
            } else atEnd = 0;
            sync();
            return true;
        }

        private boolean finishing() {
            phaseAge++;
            if (e.isAlive() && !e.isRemoved()) Bits.place(e, anchor());
            sync();
            if (phaseAge == 1) { // wind-up: implode sucks in rising, burst groans as it is pulled taut
                Vec3 c0 = e.getBoundingBox().getCenter();
                if (phase == 3) { Bits.farSound(l, c0, SoundEvents.WARDEN_SONIC_CHARGE, 1F, 1.6F, 100); Bits.farSound(l, c0, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.5F, 80); }
                else { Bits.farSound(l, c0, SoundEvents.ANVIL_LAND, 0.5F, 0.5F, 80); Bits.farSound(l, c0, SoundEvents.WARDEN_HEARTBEAT, 1F, 1.4F, 80); }
            }
            if (phaseAge == FINISH_ANIM) {
                AABB bb = e.getBoundingBox();
                Vec3 c = bb.getCenter();
                double w = Math.max(0.6, bb.getXsize()), h = Math.max(0.8, bb.getYsize());
                // implode: the crushed speck pops in a tight spray; burst: torn open in a wide one
                float spread = phase == 3 ? 0.35F : 1F;
                V2aNet.Gore g = new V2aNet.Gore(e.getId(), c.x, c.y, c.z, (float) (bb.getXsize() * (phase == 3 ? 0.5 : 1.4)), (float) (bb.getYsize() * (phase == 3 ? 0.5 : 1.4)));
                for (ServerPlayer sp : l.players()) if (sp.position().distanceToSqr(c) < 160 * 160) PacketDistributor.sendToPlayer(sp, g);
                l.sendParticles(Fx.dust(0x9A0A0A, 2.4F), c.x, c.y, c.z, (int) (60 + 60 * spread), w * spread, h * 0.6 * spread, w * spread, phase == 3 ? 0.35 : 0.15);
                l.sendParticles(Fx.dust(0x420202, 1.8F), c.x, c.y, c.z, 50, w * 1.6 * spread, h * spread, w * 1.6 * spread, 0.05);
                l.sendParticles(ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 12, w * 0.5, h * 0.4, w * 0.5, 0.2);
                var red = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
                var rnd = l.random;
                if (phase == 3) { // one tight jet straight up that rains back down
                    for (int i = 0; i < 70; i++)
                        l.sendParticles(red, c.x, c.y, c.z, 0, (rnd.nextFloat() - 0.5) * 0.25, 0.9 + rnd.nextFloat() * 0.8, (rnd.nextFloat() - 0.5) * 0.25, 1);
                } else { // a flat ring of gore thrown far on every side
                    for (int i = 0; i < 90; i++) {
                        double a = rnd.nextDouble() * Math.PI * 2, v = 0.6 + rnd.nextDouble() * 0.9;
                        l.sendParticles(red, c.x, c.y, c.z, 0, Math.cos(a) * v, 0.15 + rnd.nextDouble() * 0.35, Math.sin(a) * v, 1);
                    }
                }
                if (phase == 3) {
                    l.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                    Bits.farSound(l, c, SoundEvents.SLIME_BLOCK_BREAK, 1F, 0.5F, 120);
                    Bits.farSound(l, c, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.6F, 120);
                } else {
                    l.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, w * 0.3, h * 0.3, w * 0.3, 0);
                    Bits.farSound(l, c, SoundEvents.GENERIC_EXPLODE.value(), 0.9F, 0.7F, 140);
                    Bits.farSound(l, c, SoundEvents.SLIME_BLOCK_BREAK, 1F, 0.4F, 120);
                    Bits.farSound(l, c, SoundEvents.WARDEN_ATTACK_IMPACT, 0.7F, 0.5F, 120);
                }
                Executions.kill(e);
            }
            if (phaseAge >= FINISH_ANIM + 4) { end(); return false; }
            return true;
        }

        private void sync() {
            if (grip == shown && l.getGameTime() % 10 != 0 && phase == 1) return;
            shown = grip;
            V2aNet.Hold m = new V2aNet.Hold(p.getId(), e.getId(), grip, phase, phaseAge);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, m);
            if (e instanceof ServerPlayer sp && sp.distanceToSqr(p) > 64 * 64) PacketDistributor.sendToPlayer(sp, m);
        }

        void release() {
            if (done) return;
            if (e.isAlive()) {
                e.fallDistance = 0;
                e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false, false));
                Fx.sound(l, e.position(), SoundEvents.BEACON_DEACTIVATE, 0.5F, 1.3F);
            }
            end();
        }

        @Override
        public void end() {
            if (done) return;
            done = true;
            ACTIVE.remove(p.getUUID(), this);
            HELD.remove(e.getUUID(), this);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new V2aNet.Hold(p.getId(), e.getId(), 0, 0, 0));
            if (!p.hasDisconnected())
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new WheelPayloads.BodyPose(p.getId(), BodyPoses.NONE, 0, -1, ""));
        }
    }

    private RealityHold() {}
}
