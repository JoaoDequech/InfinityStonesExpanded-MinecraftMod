package com.infinitystones.tensura.shard;

import java.util.List;

/** Latest mini-gem data received from the server (plain data: safe to load on a dedicated server). */
public final class ShardClientState {
    private static volatile List<ShardNet.Page> pages = List.of();
    private static volatile ShardNet.ListMsg list = new ShardNet.ListMsg(0L, List.of());
    private static volatile long listAt;

    private static final java.util.Map<Integer, List<ShardNet.BeltEntry>> BELTS = new java.util.concurrent.ConcurrentHashMap<>();

    static void belt(ShardNet.BeltMsg m) {
        if (m.gems().isEmpty()) BELTS.remove(m.entity()); else BELTS.put(m.entity(), m.gems());
    }

    /** Hologram entries of the player with this entity id (empty when he carries none). */
    public static List<ShardNet.BeltEntry> belt(int entity) { return BELTS.getOrDefault(entity, List.of()); }

    public static java.util.Map<Integer, List<ShardNet.BeltEntry>> belts() { return BELTS; }

    public static void clear() {
        BELTS.clear();
        pages = List.of();
        list = new ShardNet.ListMsg(0L, List.of());
    }

    static void pages(ShardNet.WheelMsg m) { pages = m.pages(); }

    private static long enterAt;

    static void list(ShardNet.ListMsg m) {
        boolean sameGems = list.gems().stream().map(ShardNet.Info::id).toList().equals(m.gems().stream().map(ShardNet.Info::id).toList());
        list = m;
        listAt = System.currentTimeMillis();
        if (!sameGems) enterAt = listAt; // a refresh of the same gems (live tracking) must not replay the rows sliding in
    }

    /** Milliseconds since the set of gems last changed (row entry animation). */
    public static long enterAge() { return System.currentTimeMillis() - enterAt; }

    /** Wheel pages of the gems the player carries. */
    public static List<ShardNet.Page> pages() { return pages; }

    public static ShardNet.ListMsg list() { return list; }

    /** Milliseconds since the list arrived (the menu animates new rows with it). */
    public static long listAge() { return System.currentTimeMillis() - listAt; }

    private ShardClientState() {}
}
