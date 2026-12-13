package com.infinitystones.tensura.wheel;

import com.google.gson.JsonObject;
import com.infinitystones.tensura.skill.StoneTree;

import java.util.Locale;

/**
 * What the caster's body does while a power runs, so arms follow the effect (a beam leaves a raised arm, a sky strike
 * raises both hands, a quake slams down...). A node may set "pose" (aim, sky, slam, self, push, conjure) and
 * "pose_ticks" in its tree JSON; otherwise the pose is guessed from the node (aim flag, channel, words in its id).
 */
public final class BodyPoses {
    public static final int NONE = 0, AIM = 1, SKY = 2, SLAM = 3, SELF = 4, PUSH = 5, CONJURE = 6, CALL = 7, RAISE = 8, GRASP = 9;
    /** ticks = -1: held until the channel stops. */
    public record Pose(int kind, int ticks) {}

    private static final String[] SKY_W = {"nuke", "annihilation", "meteor", "orbital", "storm", "sky", "judgement", "judgment", "rain",
            "heaven", "celestial", "eclipse", "star", "comet", "thunder", "lightning", "zeus", "army", "legion", "summon", "gate", "portal"};
    /** Called down from the sky: arm raised, gathers, then pulled down hard (meteors, the nuke). */
    private static final String[] CALL_W = {"meteor", "nuke", "annihilation", "comet", "orbital", "judgement", "judgment", "cataclysm_forge"};
    /** Pulled up out of the ground: palm up, a slow heavy lift. */
    private static final String[] RAISE_W = {"rise", "raise", "erupt", "pillar", "spike", "wall", "debris", "grove", "grow", "uplift",
            "geyser", "volcan", "column", "spire", "golem", "bloom", "root"};
    private static final String[] SLAM_W = {"slam", "quake", "tectonic", "seismic", "crater", "fist", "ground", "rend", "stomp", "smash",
            "earth", "fissure", "titanic", "impact", "crush"};
    private static final String[] PUSH_W = {"push", "wave", "repulse", "shock", "nova", "burst", "gust", "repel", "kinetic", "reflection"};
    private static final String[] CONJURE_W = {"create", "craft", "transmut", "forge", "sculpt", "genesis", "arsenal", "aether", "conjure",
            "construct", "shape", "mold", "build", "lattice", "matter"};

    public static Pose of(StoneTree.Node n) {
        // on/off switches (flight, passives) never gesture: a channel pose here stayed up for as long as the switch was on
        if (n.isPassiveToggle()) return new Pose(NONE, 0);
        JsonObject o = StoneTree.of(n.stone()).json(n.id());
        int ticks = o.has("pose_ticks") ? o.get("pose_ticks").getAsInt() : 0;
        int kind = o.has("pose") ? parse(o.get("pose").getAsString()) : guess(n);
        boolean channel = AbilityMeta.isChannel(n);
        if (ticks == 0) ticks = channel ? -1 : switch (kind) {
            case SKY -> 50;
            case CALL -> 34;
            case RAISE -> 40;
            case SLAM -> 22;
            case SELF -> 24;
            case CONJURE -> 36;
            default -> 18;
        };
        return new Pose(kind, ticks);
    }

    private static int parse(String s) {
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "aim" -> AIM; case "sky" -> SKY; case "slam" -> SLAM; case "self" -> SELF; case "push" -> PUSH; case "conjure" -> CONJURE; case "call" -> CALL; case "raise" -> RAISE;
            default -> NONE;
        };
    }

    /** Hand-picked where the words in the id mislead (the Snap has its own pose, see the client SnapCharge). */
    private static final java.util.Map<String, Integer> BY_ID = new java.util.HashMap<>();
    private static void by(int kind, String... ids) { for (String id : ids) BY_ID.put(id, kind); }
    static {
        // utility switches: no gesture at all
        by(NONE, "gauntlet_snap", "passive", "un-passive", "size_toggle", "save_block_on", "Save Block Off", "effects", "flight_toggle", "flight-dummy",
                "radiation_texture_toggle", "screen_toggle", "daylight_cycle_toggle", "teleport_gui", "black_hole_off", "reset_time_speed", "gauntlet_veil", "reality_hold");
        by(CALL, "meteor_gate", "meteor_storm", "celestial_annihilation_aim");
        by(RAISE, "debris_orbit");
        by(AIM, "portal_gun", "prism_barrage", "power_blast", "synaptic_cascade", "terror_projection", "soul_severance", "spatial_exchange",
                "spatial_banishment", "event_horizon", "reality_confiscation", "teleport", "puppet_strings", "gauntlet_dominion", "phantasm",
                "gauntlet_execution", "reaper", "scene_anchor", "wisp_guide");
        by(SKY, "creator_hand", "black_hole_on", "temporal_cataclysm", "time_freeze", "gauntlet_purge", "gauntlet_wish", "spiritual_gathering",
                "gauntlet_convergence", "alternate_timeline", "paint_world", "gauntlet_undo_death");
        by(SLAM, "gravity_hammer");
        by(PUSH, "reality_shatter", "projectile_stop", "gauntlet_stop");
        by(CONJURE, "creation_chest", "enchanter", "reincarnate_pet", "time_clones", "restoration", "gauntlet_return");
    }

    private static int guess(StoneTree.Node n) {
        Integer fixed = BY_ID.get(n.id());
        if (fixed != null) return fixed;
        String id = (n.id() + " " + n.originalType()).toLowerCase(Locale.ROOT);
        if (has(id, CALL_W)) return CALL;
        if (has(id, RAISE_W)) return RAISE;
        if (has(id, SKY_W)) return SKY;
        if (has(id, SLAM_W)) return SLAM;
        if (has(id, CONJURE_W)) return CONJURE;
        if (has(id, PUSH_W)) return PUSH;
        if (AbilityMeta.needsAim(n) || AbilityMeta.isChannel(n)) return AIM;
        return SELF;
    }

    private static boolean has(String s, String[] words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    private BodyPoses() {}
}
