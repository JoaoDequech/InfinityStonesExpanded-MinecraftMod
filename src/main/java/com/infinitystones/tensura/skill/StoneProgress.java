package com.infinitystones.tensura.skill;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Tree unlock state. Bought nodes are stored in the stone skill instance tag ("infinity_bought"), so they live in
 * ManasCore storage (saved, synced, copied on respawn). Unlock rules mirror the original Palladium conditions:
 * a node is unlocked when it is bought (or free), all parent nodes are unlocked and all required stones are carried.
 */
public final class StoneProgress {
    /** True once the player has learned this stone (first time carrying it). */
    public static boolean learned(Player player, Stone stone) { return StoneData.learned(player, stone); }

    public static Set<String> bought(Player player, Stone stone) { return StoneData.bought(player, stone); }

    public static boolean isUnlocked(Player player, Stone stone, String nodeId) {
        return isUnlocked(player, stone, nodeId, heldStones(player), 0);
    }

    public static boolean isUnlocked(Player player, Stone stone, String nodeId, Set<Stone> held) {
        return isUnlocked(player, stone, nodeId, held, 0);
    }

    /** Parent check for a child node: a veiled node counts as satisfied when its own requirements are. */
    public static boolean parentOk(Player player, Stone stone, String parentId, Set<Stone> held) {
        return isUnlocked(player, stone, parentId, held, 1);
    }

    public static Set<Stone> heldStones(Player player) {
        Set<Stone> held = java.util.EnumSet.noneOf(Stone.class);
        int mask = Stone.heldMask(player);
        if (mask == 0) return held;
        for (Stone s : Stone.values()) if ((mask >> s.ordinal() & 1) != 0) held.add(s);
        return held;
    }

    private static boolean isUnlocked(Player player, Stone stone, String nodeId, Set<Stone> held, int depth) {
        if (depth > 32) return false;
        StoneTree.Node node = StoneTree.of(stone).nodes.get(nodeId);
        if (node == null) return false;
        if (depth == 0 && com.infinitystones.tensura.shard.ShardGrants.grants(player, stone, nodeId)) return true; // lent by a mini gem
        boolean veiled = StoneTier.hidden(player, node);
        if (veiled && depth == 0) return false;
        if (!StoneData.learned(player, stone)) return false;
        if (!veiled && node.cost() != null && !StoneData.bought(player, stone).contains(nodeId)) return false;
        for (String parent : node.parents()) if (!isUnlocked(player, stone, parent, held, depth + 1)) return false;
        for (String power : node.requiresPowers()) {
            Stone other = Stone.byOriginalPower(power);
            if (other != null && !held.contains(other)) return false;
        }
        // powers of the complete gauntlet need the gauntlet itself, not just six loose stones
        return depth > 0 || !GauntletStones.isGauntletPower(node) || GauntletStones.wearsComplete(player);
    }

    public enum BuyResult { OK, UNKNOWN_NODE, NOT_BUYABLE, ALREADY_OWNED, NEED_STONE, LOCKED_PARENT, NEED_OTHER_STONES, NOT_ENOUGH }

    /** Validates and pays for a node. Server side only. */
    public static BuyResult buy(ServerPlayer player, Stone stone, String nodeId) {
        StoneTree.Node node = StoneTree.of(stone).nodes.get(nodeId);
        if (node == null || StoneTier.hidden(player, node)) return BuyResult.UNKNOWN_NODE;
        if (node.cost() == null) return BuyResult.NOT_BUYABLE;
        if (!stone.ownedBy(player)) return BuyResult.NEED_STONE;
        StoneData.learn(player, stone);
        if (StoneData.bought(player, stone).contains(nodeId)) return BuyResult.ALREADY_OWNED;
        Set<Stone> held = heldStones(player);
        for (String parent : node.parents()) if (!parentOk(player, stone, parent, held)) return BuyResult.LOCKED_PARENT;
        for (String power : node.requiresPowers()) {
            Stone other = Stone.byOriginalPower(power);
            if (other != null && !other.ownedBy(player)) return BuyResult.NEED_OTHER_STONES;
        }
        if (!pay(player, node.cost())) return BuyResult.NOT_ENOUGH;
        StoneData.addBought(player, stone, nodeId);
        NodeEffects.onBought(player, stone, node);
        return BuyResult.OK;
    }

    /** Test tools only: learns all six stones and marks every node as bought (was: only stones already learned, so a test tag gave one stone). */
    public static int devGrantAll(ServerPlayer player) {
        int n = 0;
        for (Stone stone : Stone.values()) {
            StoneData.learn(player, stone);
            // never the attuned tier: hidden powers are reached only through the name-tag path, no command grants them
            StoneData.setBought(player, stone, StoneTree.of(stone).nodes.values().stream().filter(nd -> !nd.upper()).map(StoneTree.Node::id).collect(java.util.stream.Collectors.toSet()));
            n++;
        }
        return n;
    }

    /** Buys every node still missing on the stones this player holds; true if anything changed. */
    public static boolean grantMissing(ServerPlayer player) {
        boolean changed = false;
        for (Stone stone : Stone.values()) {
            if (!StoneData.learned(player, stone)) continue;
            if (StoneData.bought(player, stone).containsAll(StoneTree.of(stone).nodes.keySet())) continue;
            StoneData.setBought(player, stone, StoneTree.of(stone).nodes.keySet());
            changed = true;
        }
        return changed;
    }

    private static boolean pay(ServerPlayer player, StoneTree.Cost cost) {
        if (player.getAbilities().instabuild) return true;
        if ("xp_levels".equals(cost.type())) {
            if (player.experienceLevel < cost.amount()) return false;
            player.giveExperienceLevels(-cost.amount());
            StoneData.addPaid(player, "xp", cost.amount());
            return true;
        }
        if (!cost.isItem() || cost.item() == null) return false;
        Item item = BuiltInRegistries.ITEM.get(cost.item());
        int have = 0;
        for (ItemStack s : player.getInventory().items) if (s.is(item)) have += s.getCount();
        if (have < cost.amount()) return false;
        int left = cost.amount();
        for (ItemStack s : player.getInventory().items) {
            if (left <= 0) break;
            if (!s.is(item)) continue;
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            left -= take;
        }
        player.getInventory().setChanged();
        StoneData.addPaid(player, cost.item().toString(), cost.amount());
        return true;
    }

    /** Share of what was paid that the Reset gives back (user 11/12: 60%, to discourage swapping builds). */
    public static final int REFUND_PERCENT = 60;

    /**
     * The Reset: every bought node of the six stones is forgotten, switches go off, the hidden tier is dropped, and 60% of
     * what was really paid (items and XP levels) comes back. Free grants (test tags, Tensura skills) refund nothing.
     * Returns {items refunded, XP levels refunded}.
     */
    public static int[] resetAll(ServerPlayer player) {
        for (Stone stone : Stone.values()) if (StoneData.learned(player, stone)) StoneData.setBought(player, stone, java.util.Set.of());
        StoneTier.clear(player);
        NodeEffects.resetSwitches(player);
        net.minecraft.nbt.CompoundTag paid = StoneData.takePaid(player);
        int items = 0, xp = 0;
        for (String key : paid.getAllKeys()) {
            int back = paid.getInt(key) * REFUND_PERCENT / 100;
            if (back <= 0) continue;
            if ("xp".equals(key)) { xp = back; player.giveExperienceLevels(back); continue; }
            Item item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(key));
            items += back;
            while (back > 0) {
                ItemStack s = new ItemStack(item, Math.min(back, item.getDefaultMaxStackSize()));
                back -= s.getCount();
                if (!player.getInventory().add(s)) player.drop(s, false);
            }
        }
        StoneData.sync(player);
        return new int[]{items, xp};
    }

    public static Component describe(BuyResult r) {
        return Component.translatable("infinity.tree.result." + r.name().toLowerCase());
    }

    private StoneProgress() {}
}
