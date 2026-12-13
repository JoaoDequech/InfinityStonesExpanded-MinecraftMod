package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.skill.Stone;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * How closed the gauntlet's fist is (0 open .. 1 fist) for any player, plus the tiny six-colour motes that orbit the
 * hand while the Snap charges. The local player's charge comes from {@link SnapCharge}; other players' from the
 * server relay ({@link #remoteCharge}).
 */
public final class GauntletPose {
    /** Time to close the fist while charging the Snap. */
    public static final long CHARGE_MS = 1200;
    private static final Map<Integer, Long> REMOTE = new HashMap<>();
    private static final RandomSource RNG = RandomSource.create();

    private static final Map<Integer, Long> SNAPPED = new HashMap<>();
    /** How long the arm stays up after the snap before it eases down. */
    private static final float HOLD_S = 0.9F, DOWN_S = 0.45F;

    public static void remoteCharge(int entity, boolean on) {
        if (on) { if (REMOTE.size() > 64) REMOTE.clear(); REMOTE.put(entity, Util.getMillis()); return; }
        Long at = REMOTE.remove(entity);
        if (at != null && Util.getMillis() - at >= CHARGE_MS) snapped(entity); // released fully charged: it snapped
    }

    /** The player just snapped: the arm stays up a moment. */
    public static void snapped(int entity) {
        if (SNAPPED.size() > 64) SNAPPED.clear();
        SNAPPED.put(entity, Util.getMillis());
    }

    /** A snap fired without the charge (the Baby Gauntlet's Mini Snap): arm up, fingers snap; mine also flares and bursts. */
    public static void remoteSnap(int entity) {
        snapped(entity);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.getId() != entity) return;
        GauntletFx.pulse(Stone.SOUL.ordinal());
        GauntletFx.flareAll();
        burst(mc.player, mc.options.getCameraType().isFirstPerson());
    }

    /** Seconds since this player snapped, or -1. */
    public static float sinceSnap(Player p) {
        Long at = SNAPPED.get(p.getId());
        if (at == null) return -1;
        float s = (Util.getMillis() - at) / 1000F;
        return s > HOLD_S + DOWN_S ? -1 : s;
    }

    /** 0..1 how far the arm is raised into the Snap pose (raises over the first part of the charge, holds after the snap). */
    public static float raise(Player p) {
        if (com.infinitystones.tensura.client.LabTune.f("hold", 0F) > 0) return 1F;
        float c = charge(p);
        if (c > 0) return ease(Mth.clamp(c * 2.2F, 0, 1));
        float s = sinceSnap(p);
        if (s < 0) return 0;
        return s < HOLD_S ? 1 : 1 - ease((s - HOLD_S) / DOWN_S);
    }

    /** 0..1 Snap charge of this player (0 when not charging). */
    public static float charge(Player p) {
        if (p == Minecraft.getInstance().player) return SnapCharge.progress();
        Long at = REMOTE.get(p.getId());
        return at == null ? 0 : Mth.clamp((Util.getMillis() - at) / (float) CHARGE_MS, 0, 1);
    }

    /** Fist closure: the Snap charge, else a short half-clench on every cast. */
    public static float curl(Player p) {
        float h = com.infinitystones.tensura.skill.ability.extra.v2a.client.HoldClient.curl(p);
        if (h >= 0) return h;
        float c = charge(p);
        if (c > 0) return ease(c);
        float t = GauntletFx.elapsed(p);
        return t >= 0 && t < 0.5F ? 0.45F * Mth.sin(t / 0.5F * Mth.PI) : 0;
    }

    /**
     * The finger snap, per finger {little, ring, middle, index, thumb} (0 open .. 1 curled), or null when not snapping.
     * Charging: little and ring fold, index half, the thumb rises to press the middle finger. The snap: in 70 ms the
     * middle finger slams into the palm while the thumb flicks off it; the hand holds, then opens as the arm comes down.
     */
    public static float @org.jetbrains.annotations.Nullable [] snapFingers(Player p) {
        float c = charge(p);
        if (c > 0) {
            float k = ease(c);
            return new float[]{k, k, 0.25F * k, 0.35F * k, 0.95F * k}; // middle finger up against the thumb: its fall reads from behind
        }
        float s = sinceSnap(p);
        if (s < 0) return null;
        float q = ease(Mth.clamp(s / 0.07F, 0, 1));
        float open = s < HOLD_S ? 1 : 1 - ease(Mth.clamp((s - HOLD_S) / DOWN_S, 0, 1));
        return new float[]{open, open, Mth.lerp(q, 0.25F, 1F) * open, 0.35F * open, Mth.lerp(q, 0.95F, 0F) * open};
    }

    private static float ease(float x) { return x < 0.5F ? 2 * x * x : 1 - (float) Math.pow(-2 * x + 2, 2) / 2; }

    /** Called every client tick: motes around every charging gauntlet in view (few, small: never clutter the screen). */
    static void tickMotes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        for (Player p : mc.level.players()) {
            float c = charge(p);
            if (c <= 0 || p.isInvisible()) continue;
            if (RNG.nextFloat() > 0.35F + 0.65F * c) continue;
            Vec3 h = hand(p, p == mc.player && mc.options.getCameraType().isFirstPerson());
            Stone s = Stone.values()[RNG.nextInt(Stone.values().length)];
            RelicParticles.Mote m = new RelicParticles.Mote(mc.level, h.x, h.y - 0.05, h.z, s.color(), RelicParticles.sprite("stone_mote"), true);
            m.rise = 0.004F + 0.006F * c;
            mc.particleEngine.add(m);
            if (c >= 1F) { // fully charged: the fist crackles with all six colours, a tight spark ring
                Stone k = Stone.values()[(int) (mc.level.getGameTime() % 6)];
                double a = mc.level.getGameTime() * 0.7;
                RelicParticles.Mote sp = new RelicParticles.Mote(mc.level, h.x + Math.cos(a) * 0.18, h.y, h.z + Math.sin(a) * 0.18,
                        k.color(), RelicParticles.sprite("stone_spark"), false);
                mc.particleEngine.add(sp.push(Math.cos(a) * 0.02, 0.01, Math.sin(a) * 0.02));
            }
        }
    }

    /** The snap: a burst of six-colour sparks out of the fist, then white light. */
    static void burst(Player p, boolean firstPerson) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 h = hand(p, firstPerson);
        for (int i = 0; i < 90; i++) {
            Stone k = Stone.values()[i % 6];
            double th = RNG.nextDouble() * Mth.TWO_PI, ph = (RNG.nextDouble() - 0.3) * Mth.PI * 0.5, v = firstPerson ? 0.08 + RNG.nextDouble() * 0.22 : 0.18 + RNG.nextDouble() * 0.42;
            RelicParticles.Mote sp = new RelicParticles.Mote(mc.level, h.x, h.y, h.z, k.color(), RelicParticles.sprite(i % 3 == 0 ? "stone_mote" : "stone_spark"), false);
            mc.particleEngine.add(sp.push(Math.cos(th) * Math.cos(ph) * v, Math.sin(ph) * v + 0.04, Math.sin(th) * Math.cos(ph) * v));
        }
    }

    /** Where the gauntlet hand is in the world (first person: in front of the camera, low on the gauntlet side). */
    static Vec3 hand(Player p, boolean firstPerson) {
        HumanoidArm arm = WornGauntlet.castArm(p);
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        if (firstPerson) {
            Vec3 look = p.getViewVector(pt);
            // the raised fist (upright, left of centre); a little further than the model so the sparks stay fine, not chunky
            Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(arm == HumanoidArm.RIGHT ? 0.3 : -0.3);
            return p.getEyePosition(pt).add(look.scale(1.3)).add(side).add(0, 0.05, 0);
        }
        float yaw = Mth.lerp(pt, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
        double sx = (arm == HumanoidArm.RIGHT ? -0.38 : 0.38);
        Vec3 base = p.getPosition(pt);
        return new Vec3(base.x + Math.cos(yaw) * sx, base.y + 0.75, base.z + Math.sin(yaw) * sx);
    }

    private GauntletPose() {}
}
