package com.infinitystones.tensura.api;

import com.infinitystones.tensura.skill.ModGate;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneProgress;
import com.infinitystones.tensura.skill.StoneTree;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Public, stable entry point for other mods (compat add-ons, protection mods, quest mods...).
 * <p>
 * Stones are named by their key: {@code power, space, reality, soul, mind, time}. Powers are named by their id in the
 * stone's unlock tree. Only the powers every player can see in the tree are part of this API.
 * <p>
 * Server-side calls read the real data; client-side calls read what the server synced to the local player.
 * Also see {@link StonePowerEvent}, posted on the NeoForge event bus before a power runs (cancel it to refuse the cast).
 */
public final class InfinityStonesApi {
    /** Bumped whenever a method is added; existing methods never change meaning. */
    public static final int API_VERSION = 1;

    /** The six stone keys, in their usual order. */
    public static List<String> stones() {
        List<String> out = new ArrayList<>();
        for (Stone s : Stone.values()) out.add(s.key);
        return Collections.unmodifiableList(out);
    }

    /** Which stone this item is (a loose stone, a gem...), if any. */
    public static Optional<String> stoneOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        for (Stone s : Stone.values()) if (s.holds(stack)) return Optional.of(s.key);
        return Optional.empty();
    }

    /** True when the player carries the stone right now (inventory, gauntlet or worn slots). */
    public static boolean carries(Player player, String stone) { return find(stone).map(s -> s.isHeldBy(player)).orElse(false); }

    /** Stones this player has found at least once (their unlock tree is open). */
    public static Set<String> foundStones(Player player) {
        Set<String> out = new LinkedHashSet<>();
        for (Stone s : Stone.values()) if (StoneProgress.learned(player, s)) out.add(s.key);
        return Collections.unmodifiableSet(out);
    }

    /** Every power of a stone's tree that any player can see and unlock. */
    public static List<String> powers(String stone) {
        Optional<Stone> s = find(stone);
        if (s.isEmpty()) return List.of();
        List<String> out = new ArrayList<>();
        for (StoneTree.Node n : StoneTree.of(s.get()).nodes.values()) if (listed(n)) out.add(n.id());
        return Collections.unmodifiableList(out);
    }

    /** The powers of that stone this player has unlocked (from {@link #powers}). */
    public static Set<String> unlockedPowers(Player player, String stone) {
        Optional<Stone> s = find(stone);
        if (s.isEmpty()) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        StoneTree tree = StoneTree.of(s.get());
        for (String id : StoneProgress.bought(player, s.get())) {
            StoneTree.Node n = tree.nodes.get(id);
            if (n != null && listed(n)) out.add(id);
        }
        return Collections.unmodifiableSet(out);
    }

    /** Translation key of a power's name, for showing it in another mod's screen; empty if not a listed power. */
    public static Optional<String> powerNameKey(String stone, String power) {
        return find(stone).map(s -> StoneTree.of(s).nodes.get(power)).filter(InfinityStonesApi::listed).map(StoneTree.Node::title)
                .map(t -> t.startsWith("@") ? t.substring(1) : t);
    }

    /** Internal: whether a node belongs to the public list. */
    public static boolean listed(StoneTree.Node n) { return n != null && !n.upper() && !ModGate.missing(n); }

    static Optional<Stone> find(String key) {
        if (key == null) return Optional.empty();
        String k = key.toLowerCase(Locale.ROOT);
        for (Stone s : Stone.values()) if (s.key.equals(k)) return Optional.of(s);
        return Optional.empty();
    }

    private InfinityStonesApi() {}
}
