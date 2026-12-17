package com.infinitystones.tensura.shard;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.CuriosCompat;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneTree;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * What the mini gems a player carries let him do. Server side only: a valid gem (live in the registry, bound to this
 * player or unbound and his own) lends its stone and exactly its powers to {@code Stone.isHeldBy},
 * {@code StoneProgress.isUnlocked} and {@code StoneTier.hidden}. Everything else about the powers is unchanged, so the
 * existing abilities run as they are. Per-power cooldowns for borrowed use live here too.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class ShardGrants {
    /** via = the Baby Gauntlet it sits in, or null for a loose gem. */
    /** combo: lent by the Baby Gauntlet itself (pair / full-gauntlet powers), not by one gem; deep: lends hidden levels. */
    public record Held(ShardRegistry.Shard shard, Stone stone, Set<String> powers, @org.jetbrains.annotations.Nullable ShardRegistry.Shard via,
                       boolean combo, boolean deep) {
        Held(ShardRegistry.Shard shard, Stone stone, Set<String> powers, ShardRegistry.Shard via) { this(shard, stone, powers, via, false, shard.deep); }
        /** Stable wheel page id (combo pages have no gem of their own). */
        public UUID pageId() { return combo ? UUID.nameUUIDFromBytes((shard.id + "/" + stone.key + "/" + deep).getBytes()) : shard.id; }
    }

    private record Cache(long tick, List<Held> held) {}

    private static final Map<UUID, Cache> CACHE = new HashMap<>();
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
    private static final ThreadLocal<int[]> BYPASS = ThreadLocal.withInitial(() -> new int[1]);

    // ---------------------------------------------------------------- bypass (ask "what does he really own?")

    public static <T> T without(Supplier<T> action) {
        int[] depth = BYPASS.get();
        depth[0]++;
        try {
            return action.get();
        } finally {
            depth[0]--;
        }
    }

    public static void without(Runnable action) { without(() -> { action.run(); return null; }); }

    // ---------------------------------------------------------------- carried gems

    /** Valid gems the player carries (hands, inventory, armour, accessory slots) that he is allowed to use. */
    public static List<Held> carried(Player p) {
        if (!ShardRegistry.everCreated || !(p instanceof ServerPlayer sp) || BYPASS.get()[0] > 0) return List.of();
        long tick = sp.serverLevel().getGameTime();
        Cache c = CACHE.get(sp.getUUID());
        if (c != null && c.tick == tick) return c.held;
        List<Held> out = new ArrayList<>();
        Inventory inv = sp.getInventory();
        for (ItemStack s : inv.items) add(out, sp, s);
        for (ItemStack s : inv.offhand) add(out, sp, s);
        for (ItemStack s : inv.armor) add(out, sp, s);
        CuriosCompat.forEach(sp, s -> add(out, sp, s));
        List<Held> res = out.isEmpty() ? List.of() : List.copyOf(out);
        CACHE.put(sp.getUUID(), new Cache(tick, res));
        return res;
    }

    private static void add(List<Held> out, ServerPlayer p, ItemStack s) { add(out, p, s, null); }

    private static void add(List<Held> out, ServerPlayer p, ItemStack s, ShardRegistry.Shard via) {
        if (!ShardSweep.isShard(s)) return;
        if (via == null && s.is(ShardRegistries.MINI_GAUNTLET.get())) {
            ShardData gd = s.get(ShardRegistries.SHARD.get());
            ShardRegistry.Shard g = gd == null ? null : ShardRegistry.live(gd.id());
            if (g == null || !usable(g, p.getUUID())) return;
            int first = out.size();
            for (ItemStack gem : MiniGauntletItem.gems(s)) add(out, p, gem, g);
            addCombos(out, out.subList(first, out.size()), g);
            return;
        }
        ShardData d = s.get(ShardRegistries.SHARD.get());
        if (d == null) return;
        ShardRegistry.Shard sh = ShardRegistry.live(d.id());
        if (sh == null || !usable(sh, p.getUUID())) return;
        for (Held h : out) if (h.shard == sh) return;
        if (sh.stone < 0 || sh.stone >= Stone.values().length) return;
        out.add(new Held(sh, Stone.values()[sh.stone], Set.copyOf(sh.powers), via));
    }

    /** Pair and full-gauntlet powers the gauntlet lends from the gems just added from it, grouped per stone and depth. */
    private static void addCombos(List<Held> out, List<Held> gems, ShardRegistry.Shard g) {
        int mask = 0;
        for (Held h : gems) mask |= 1 << h.stone.ordinal();
        int deep = g.deep ? mask : 0; // the Baby's own hidden switch (user 13/12): off = public powers only, even with six gems
        Map<String, Set<String>> groups = new java.util.LinkedHashMap<>();
        // the Veil (show / hide the worn gauntlet) comes with every Baby Gauntlet, gems or not, like on the real one
        groups.computeIfAbsent(String.valueOf(Stone.SOUL.ordinal()), k -> new java.util.LinkedHashSet<>()).add("gauntlet_veil");
        if (Integer.bitCount(mask) >= 2) for (StoneTree.Node n : ShardRules.comboNodes(mask, deep)) {
            boolean d = (ShardRules.comboMask(n) & deep) == ShardRules.comboMask(n);
            groups.computeIfAbsent(n.stone().ordinal() + (d ? "d" : ""), k -> new java.util.LinkedHashSet<>()).add(n.id());
        }
        for (var e : groups.entrySet()) {
            String k = e.getKey();
            boolean d = k.endsWith("d");
            Stone st = Stone.values()[Integer.parseInt(d ? k.substring(0, k.length() - 1) : k)];
            out.add(new Held(g, st, Set.copyOf(e.getValue()), g, true, d));
        }
    }

    // ---------------------------------------------------------------- six-stone powers through a Baby: weaker (user 13/12)

    private static final Map<UUID, Long> WEAK_UNTIL = new HashMap<>();
    public static final float WEAK_DAMAGE = 0.5F;

    /** A full-gauntlet power just went off through a Baby Gauntlet: its damage is halved for the next 8 s. */
    public static void weakCast(ServerPlayer p) { WEAK_UNTIL.put(p.getUUID(), p.serverLevel().getGameTime() + 160); }

    // shortcut: halves all damage the caster deals for 8 s (radius and duration stay), upgrade to a per-power strength hook if one lands
    @net.neoforged.bus.api.SubscribeEvent
    public static void weakDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        Long until = WEAK_UNTIL.get(p.getUUID());
        if (until == null) return;
        if (p.serverLevel().getGameTime() > until) { WEAK_UNTIL.remove(p.getUUID()); return; }
        e.setAmount(e.getAmount() * WEAK_DAMAGE);
    }

    /** Bound to this player, or unbound and his own (the creator may carry it unbound). */
    public static boolean usable(ShardRegistry.Shard s, UUID player) {
        return s.boundTo == null ? s.creator.equals(player) : s.boundTo.equals(player);
    }

    private static UUID casting;

    /** The gem lending the power being cast right now (null when the caster owns it): what it leaves behind dies with that gem. */
    public static UUID castingGem() { return casting; }

    public static void casting(UUID gem) { casting = gem; }

    public static UUID lender(Player p, Stone stone, String nodeId) {
        for (Held h : carried(p)) if (h.stone == stone && h.powers.contains(nodeId)) return h.shard.id;
        return null;
    }

    /** False once the gem is destroyed or spent. */
    public static boolean gemAlive(UUID gem) { return ShardRegistry.live(gem) != null; }

    public static boolean grants(Player p, Stone stone, String nodeId) {
        for (Held h : carried(p)) if (h.stone == stone && h.powers.contains(nodeId)) return true;
        return false;
    }

    /**
     * A gem made with its creator's hidden tier lends this power whole: its hidden version and its hidden levels.
     * Both sides (the client reads its gem pages, so the wheel shows the same bar the server allows).
     */
    public static boolean lendsHidden(Player p, Stone stone, String nodeId) {
        if (p.level().isClientSide()) {
            if (!p.isLocalPlayer()) return false; // no client class in common code
            for (ShardNet.Page pg : ShardClientState.pages())
                if (pg.deep() && pg.stone() == stone.ordinal()) for (ShardNet.Power w : pg.powers()) if (w.node().equals(nodeId)) return true;
            return false;
        }
        for (Held h : carried(p)) if (h.deep && h.stone == stone && h.powers.contains(nodeId)) return true;
        return false;
    }

    public static boolean holdsStone(Player p, Stone stone) {
        for (Held h : carried(p)) if (h.stone == stone && !h.combo) return true;
        return false;
    }

    /** True when the power is usable only because of a gem: the player does not own it the normal way. */
    public static boolean isBorrowed(ServerPlayer p, Stone stone, StoneTree.Node node) {
        if (!grants(p, stone, node.id())) return false;
        boolean legit = without(() -> stone.isHeldBy(p) && com.infinitystones.tensura.skill.StoneProgress.isUnlocked(p, stone, node.id())
                && !com.infinitystones.tensura.skill.StoneTier.hidden(p, node));
        return !legit;
    }

    public static void invalidate() { CACHE.clear(); }

    // ---------------------------------------------------------------- cooldowns of borrowed use

    public static int cooldownLeft(ServerPlayer p, String modeId) {
        Map<String, Long> m = COOLDOWNS.get(p.getUUID());
        Long until = m == null ? null : m.get(modeId);
        if (until == null) return 0;
        long left = until - p.serverLevel().getGameTime();
        if (left <= 0) { m.remove(modeId); return 0; }
        return (int) left;
    }

    public static void startCooldown(ServerPlayer p, String modeId) {
        long ticks = ShardRules.cooldownSeconds(modeId) * 20L;
        int linked = linked(p, modeId);
        if (linked > 1) ticks = ticks * Math.max(5, 11 - linked) / 10; // internal resonance: -10% per other gem in the same Baby Gauntlet
        if (resonates(p, modeId)) {
            ticks = ticks * 3 / 4; // resonance (user 11/12): another gem of the same stone nearby
            p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 8, 0.4, 0.5, 0.4, 0.02);
        }
        COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(modeId, p.serverLevel().getGameTime() + ticks);
        used(p, modeId);
    }

    /** History line + (unless muted) a chat alert to the gem's creator when someone else uses one of its powers. */
    private static void used(ServerPlayer p, String modeId) {
        Held from = lender(p, modeId);
        ShardRegistry reg = ShardRegistry.get();
        if (from == null || reg == null || p.getUUID().equals(from.shard.creator)) return;
        StoneTree.Node n = ShardRules.nodeOf(modeId);
        String power = n == null ? modeId : n.displayName().getString();
        reg.log(from.shard, "used", p.getGameProfile().getName() + " \u00b7 " + power);
        if (from.shard.muted) return;
        ServerPlayer owner = p.server.getPlayerList().getPlayer(from.shard.creator);
        if (owner != null) owner.sendSystemMessage(net.minecraft.network.chat.Component.translatable("infinity.shard.alert.used",
                "#" + ShardData.codeOf(from.shard.id), p.getGameProfile().getName(), power).withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
    }

    /** How many gems share the Baby Gauntlet holding the gem that lends this power (0 when it is loose). */
    static int linked(ServerPlayer p, String modeId) {
        Held from = lender(p, modeId);
        if (from == null || from.via == null) return 0;
        int n = 0;
        for (Held h : carried(p)) if (h.via == from.via && !h.combo) n++;
        return n;
    }

    static Held lender(ServerPlayer p, String modeId) {
        int dot = modeId.indexOf('.');
        if (dot <= 0) return null;
        String key = modeId.substring(0, dot), node = modeId.substring(dot + 1); // modeId = stone key + "." + node id
        for (Held h : carried(p)) if (h.stone.key.equals(key) && h.powers.contains(node)) return h;
        return null;
    }

    // ---------------------------------------------------------------- echo (Baby Gauntlet)

    private static final Map<UUID, long[]> LAST_USE = new HashMap<>(); // {game time, stone ordinal, gauntlet id hash}

    /** Echo: right after a power from one gem of a Baby Gauntlet, a power from a different gem of it costs no magicules. */
    public static boolean echoes(ServerPlayer p, String modeId) {
        Held h = lender(p, modeId);
        long[] last = LAST_USE.get(p.getUUID());
        return h != null && h.via != null && last != null && p.serverLevel().getGameTime() - last[0] <= 80
                && last[1] != h.stone.ordinal() && last[2] == h.via.id.hashCode();
    }

    public static void noteUse(ServerPlayer p, String modeId) {
        Held h = lender(p, modeId);
        if (h == null || h.via == null) { LAST_USE.remove(p.getUUID()); return; }
        LAST_USE.put(p.getUUID(), new long[]{p.serverLevel().getGameTime(), h.stone.ordinal(), h.via.id.hashCode()});
    }

    /** Another player within 16 blocks carries a usable gem of the same stone as this power. */
    static boolean resonates(ServerPlayer p, String modeId) {
        int dot = modeId.indexOf('.');
        if (dot <= 0) return false;
        String key = modeId.substring(0, dot);
        for (ServerPlayer o : p.serverLevel().players()) {
            if (o == p || o.isSpectator() || o.distanceToSqr(p) > 16 * 16) continue;
            for (Held h : carried(o)) if (h.stone.key.equals(key)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CACHE.remove(id);
        COOLDOWNS.remove(id);
        LAST_USE.remove(id);
        MiniGauntletItem.forget(id);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        CACHE.clear();
        COOLDOWNS.clear();
    }

    private ShardGrants() {}
}
