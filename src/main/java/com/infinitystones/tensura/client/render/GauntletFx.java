package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.registry.ModItems;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

/**
 * Client hook that makes the Infinity Gauntlet react when a power is used.
 *
 * <p>Call {@link #pulse(int)} on the client (e.g. from the wheel right after a stone's ability is fired) with the
 * {@link Stone#ordinal()} of the stone that was used (MIND=0, POWER=1, SPACE=2, REALITY=3, SOUL=4, TIME=5). For the
 * next ~0.9 s that socket flares (forced lit, big halo + star flare), the gauntlet kicks slightly in first person, and,
 * if the local player holds the gauntlet, a small burst of sparks in the stone's colour leaves the hand.
 * Safe to call any time on the client thread (does nothing without a player; out-of-range ordinals are ignored).
 */
public final class GauntletFx {
    public static final long DURATION_MS = 900;
    private static final long[] PULSED_AT = new long[Stone.values().length];
    private static final RandomSource RNG = RandomSource.create();

    public static void pulse(int stoneOrdinal) {
        if (stoneOrdinal < 0 || stoneOrdinal >= PULSED_AT.length) return;
        PULSED_AT[stoneOrdinal] = Util.getMillis();
        burst(Stone.values()[stoneOrdinal]);
        CastFx.cast(Stone.values()[stoneOrdinal]);
    }

    /** All six sockets flash together (the Snap), without the per-stone sparks and screen glow. */
    public static void flareAll() {
        long now = Util.getMillis();
        java.util.Arrays.fill(PULSED_AT, now);
    }

    /** 1 right after a pulse, easing to 0 over {@link #DURATION_MS}. */
    public static float strength(int stoneOrdinal) { return shape(stoneOrdinal, PULSED_AT[stoneOrdinal]); }

    /** Same, for any player: the local one, or one whose cast the server relayed ({@link #remote}). */
    public static float strength(net.minecraft.world.entity.player.Player p, int stoneOrdinal) {
        if (p == Minecraft.getInstance().player) return strength(stoneOrdinal);
        long[] at = OTHERS.get(p.getId());
        return at == null ? 0 : shape(stoneOrdinal, at[stoneOrdinal]);
    }

    /** -1 or 0..1 progress of a player's latest cast (drives the third-person cast gesture for everyone). */
    public static float elapsed(net.minecraft.world.entity.player.Player p) {
        if (p == Minecraft.getInstance().player) return elapsed();
        long[] at = OTHERS.get(p.getId());
        return at == null ? -1 : progress(at);
    }

    /** Another player cast a power (server relay): their socket flashes and their arm makes the cast gesture. */
    public static void remote(int entity, int stoneOrdinal) {
        if (stoneOrdinal < 0 || stoneOrdinal >= PULSED_AT.length) return;
        if (OTHERS.size() > 64) OTHERS.clear(); // shortcut: crude cap, fine for a server's worth of players
        OTHERS.computeIfAbsent(entity, k -> new long[PULSED_AT.length])[stoneOrdinal] = Util.getMillis();
    }

    private static final java.util.Map<Integer, long[]> OTHERS = new java.util.HashMap<>();

    /**
     * Each stone flashes in its own rhythm so you can tell which one fired from across the room:
     * Mind twinkles, Power throbs hard, Space ripples, Reality glitches, Soul breathes in, Time ticks.
     */
    private static float shape(int stone, long at) {
        if (at == 0) return 0;
        float t = (Util.getMillis() - at) / (float) DURATION_MS;
        if (t >= 1 || t < 0) return 0;
        float k = (1 - t) * (1 - t);
        return switch (stone) {
            case 0 -> k * (0.55F + 0.45F * net.minecraft.util.Mth.sin(t * 70F));
            case 1 -> t < 0.12F ? 1F : k * (0.5F + 0.5F * Math.abs(net.minecraft.util.Mth.sin(t * 16F)));
            case 2 -> k * (0.75F + 0.25F * net.minecraft.util.Mth.sin(t * 24F));
            case 3 -> ((int) (t * 28F)) % 3 == 0 ? k * 0.2F : k;
            case 4 -> net.minecraft.util.Mth.sin((float) Math.PI * t) * (1 - t * 0.5F);
            case 5 -> ((int) (t * 8F)) % 2 == 0 ? k : k * 0.35F;
            default -> k;
        };
    }

    /** Strongest active pulse (drives the first-person kick). */
    public static float strongest() {
        float m = 0;
        for (int i = 0; i < PULSED_AT.length; i++) m = Math.max(m, strength(i));
        return m;
    }

    /** 0..1 progress of the most recent pulse, or -1 when none is running (drives the third-person cast gesture). */
    public static float elapsed() {
        return progress(PULSED_AT);
    }

    private static float progress(long[] pulses) {
        long last = 0;
        for (long at : pulses) last = Math.max(last, at);
        if (last == 0) return -1;
        float t = (Util.getMillis() - last) / (float) DURATION_MS;
        return t < 0 || t >= 1 ? -1 : t;
    }

    private static void burst(Stone stone) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        if (WornGauntlet.worn(p).isEmpty()) return; // real or Baby Gauntlet, in a hand or an accessory slot
        HumanoidArm arm = WornGauntlet.castArm(p);
        Vec3 look = p.getViewVector(1F);
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(arm == HumanoidArm.RIGHT ? 0.35 : -0.35);
        Vec3 c = p.getEyePosition().add(look.scale(0.7)).add(side).add(0, -0.35, 0);
        int color = stone.color();
        for (int i = 0; i < 14; i++) {
            Vec3 v = new Vec3(RNG.nextGaussian(), RNG.nextGaussian() + 0.6, RNG.nextGaussian()).normalize().scale(0.08 + RNG.nextDouble() * 0.08).add(look.scale(0.05));
            RelicParticles.Mote m = new RelicParticles.Mote(mc.level, c.x, c.y, c.z, i % 3 == 0 ? 0xFFFFFFFF : color,
                    RelicParticles.sprite(i % 2 == 0 ? "stone_spark" : "stone_mote"), false);
            m.rise = 0.004F;
            mc.particleEngine.add(m.push(v.x, v.y, v.z));
        }
    }

    private GauntletFx() {}
}
