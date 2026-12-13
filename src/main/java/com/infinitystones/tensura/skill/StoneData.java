package com.infinitystones.tensura.skill;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * The player's stone progress, owned by this mod (no Tensura needed): which stones were learned and which tree nodes
 * were bought. Kept in the persisted player data (survives death) and mirrored to the owning client for the tree screen.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class StoneData {
    private static final String KEY = "infinity_stones", BOUGHT = "bought";
    /** Client mirror of the local player's data. */
    private static CompoundTag client = new CompoundTag();

    private static CompoundTag root(Player p) {
        if (p.level().isClientSide) return client;
        CompoundTag d = Rules.data(p);
        if (!d.contains(KEY, Tag.TAG_COMPOUND)) d.put(KEY, new CompoundTag());
        return d.getCompound(KEY);
    }

    public static boolean learned(Player p, Stone s) { return root(p).contains(s.key, Tag.TAG_COMPOUND); }

    public static Set<String> bought(Player p, Stone s) {
        Set<String> out = new HashSet<>();
        ListTag list = root(p).getCompound(s.key).getList(BOUGHT, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    /** Marks the stone learned (no-op if already). Returns true if it changed. */
    public static boolean learn(ServerPlayer p, Stone s) {
        if (learned(p, s)) return false;
        root(p).put(s.key, new CompoundTag());
        sync(p);
        return true;
    }

    public static void setBought(ServerPlayer p, Stone s, Collection<String> ids) {
        ListTag list = new ListTag();
        for (String id : new java.util.TreeSet<>(ids)) list.add(StringTag.valueOf(id));
        CompoundTag st = root(p).getCompound(s.key);
        st.put(BOUGHT, list);
        root(p).put(s.key, st);
        sync(p);
    }

    public static void addBought(ServerPlayer p, Stone s, String id) {
        Set<String> b = bought(p, s);
        if (b.add(id)) setBought(p, s, b);
    }

    // ---- what the player really paid (item id or "xp" -> amount): the Reset refunds a share of this, never of free grants
    private static final String PAID = "_paid";

    public static void addPaid(ServerPlayer p, String what, int amount) {
        CompoundTag paid = root(p).getCompound(PAID);
        paid.putInt(what, paid.getInt(what) + amount);
        root(p).put(PAID, paid);
    }

    /** Hands over the paid ledger and empties it. */
    public static CompoundTag takePaid(ServerPlayer p) {
        CompoundTag paid = root(p).getCompound(PAID).copy();
        root(p).remove(PAID);
        return paid;
    }

    public static void sync(ServerPlayer p) {
        CompoundTag out = root(p).copy();
        out.putLong("_burn", com.infinitystones.tensura.gauntlet.GauntletPowers.burnLeft(p)); // Snap cooldown left (ticks)
        PacketDistributor.sendToPlayer(p, new Sync(out));
    }

    /** Stone guardians: entity id path -> stone it guards (Hollow Warden guards all six: null). */
    public static final java.util.List<String> GUARDIANS = java.util.List.of("hollow_warden", "titan", "clockmaker", "rift_warden", "crimson_weaver", "whispering_oracle");
    private static final String CODEX = "_codex";

    public static boolean defeated(Player p, String boss) { return root(p).getCompound(CODEX).getBoolean(boss); }

    /** Everyone who fought a guardian (within 64 blocks when it falls) gets it in their bestiary. */
    @SubscribeEvent public static void guardianDown(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType());
        if (!InfinityStones.MOD_ID.equals(id.getNamespace()) || !GUARDIANS.contains(id.getPath())) return;
        for (Player pl : e.getEntity().level().players())
            if (pl instanceof ServerPlayer sp && sp.distanceToSqr(e.getEntity()) < 64 * 64) {
                CompoundTag c = root(sp).getCompound(CODEX);
                c.putBoolean(id.getPath(), true);
                root(sp).put(CODEX, c);
                sync(sp);
            }
    }

    /** Client -> server: the codex was opened, send fresh data. */
    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(InfinityStones.id("codex_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.unit(new Request());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client side: ticks of Snap cooldown left, counted from when the data arrived. */
    public static long burnLeftClient(long gameTime) { return Math.max(0, client.getLong("_burn") - (gameTime - receivedAt)); }
    private static long receivedAt;

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (com.infinitystones.tensura.compat.TensuraCompat.isLoaded())
            com.infinitystones.tensura.compat.tensura.TensuraBridge.migrate(p); // one-time copy of pre-1.3 progress
        sync(p);
    }
    /** First time a player carries a stone, they learn it (free). Checked once per second. */
    @SubscribeEvent public static void grant(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        for (Stone s : Stone.values()) if (!learned(p, s) && s.ownedBy(p)) learn(p, s);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }
    @SubscribeEvent public static void dim(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }

    public record Sync(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(InfinityStones.id("stone_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::tag).cast();
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client handler. */
    public static void receive(Sync msg, long gameTime) { client = msg.tag(); receivedAt = gameTime; }

    private StoneData() {}
}
