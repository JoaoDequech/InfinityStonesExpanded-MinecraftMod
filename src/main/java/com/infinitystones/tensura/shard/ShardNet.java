package com.infinitystones.tensura.shard;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Network of the mini gems: menu requests, the list of my gems, the wheel pages of carried gems and the creation effect. */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class ShardNet {

    // ---------------------------------------------------------------- client -> server

    /** Create a gem: stone ordinal, power ids, duration in seconds (ignored when infinite). */
    public record Create(int stone, List<String> powers, int seconds, boolean infinite, boolean deep) implements CustomPacketPayload {
        public static final Type<Create> TYPE = new Type<>(InfinityStones.id("shard_create"));
        public static final StreamCodec<FriendlyByteBuf, Create> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.stone); b.writeVarInt(m.powers.size());
            for (String p : m.powers) b.writeUtf(p, 64);
            b.writeVarInt(m.seconds); b.writeBoolean(m.infinite); b.writeBoolean(m.deep);
        }, b -> {
            int stone = b.readVarInt(), n = Math.min(b.readVarInt(), 64);
            List<String> powers = new ArrayList<>(n);
            for (int i = 0; i < n; i++) powers.add(b.readUtf(64));
            return new Create(stone, powers, b.readVarInt(), b.readBoolean(), b.readBoolean());
        });
        @Override public Type<Create> type() { return TYPE; }
    }

    /** Baby Gauntlet panel: action (MiniGauntletItem.SOCKET/UNSOCKET/ALL_IN/ALL_OUT) on stone socket. */
    public record BabySocket(int action, int stone) implements CustomPacketPayload {
        public static final Type<BabySocket> TYPE = new Type<>(InfinityStones.id("baby_socket"));
        public static final StreamCodec<FriendlyByteBuf, BabySocket> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.action); b.writeVarInt(m.stone); },
                b -> new BabySocket(b.readVarInt(), b.readVarInt()));
        @Override public Type<BabySocket> type() { return TYPE; }
    }

    /** Delete one of my gems. */
    /** withGems: a Baby Gauntlet is destroyed together with the mini gems set in it (else they go back to its holder). */
    public record Delete(UUID id, boolean withGems) implements CustomPacketPayload {
        public static final Type<Delete> TYPE = new Type<>(InfinityStones.id("shard_delete"));
        public static final StreamCodec<FriendlyByteBuf, Delete> CODEC = StreamCodec.of((b, m) -> { b.writeUUID(m.id); b.writeBoolean(m.withGems); }, b -> new Delete(b.readUUID(), b.readBoolean()));
        @Override public Type<Delete> type() { return TYPE; }
    }

    /** Ask for the list of my gems. */
    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(InfinityStones.id("shard_request"));
        public static final StreamCodec<FriendlyByteBuf, Request> CODEC = StreamCodec.of((b, m) -> { }, b -> new Request());
        @Override public Type<Request> type() { return TYPE; }
    }

    // ---------------------------------------------------------------- server -> client

    public record Info(UUID id, int stone, List<String> powers, long expiry, boolean infinite, boolean bound, String boundName, boolean deep, Track track) {}

    /** The creator replaces the powers of one of his gems. */
    public record EditPowers(UUID id, List<String> powers) implements CustomPacketPayload {
        public static final Type<EditPowers> TYPE = new Type<>(InfinityStones.id("shard_edit"));
        public static final StreamCodec<FriendlyByteBuf, EditPowers> CODEC = StreamCodec.of((b, m) -> {
            b.writeUUID(m.id); b.writeVarInt(m.powers.size()); for (String s : m.powers) b.writeUtf(s, 128);
        }, b -> {
            UUID id = b.readUUID(); int n = Math.min(b.readVarInt(), 32); List<String> l = new ArrayList<>(n);
            for (int i = 0; i < n; i++) l.add(b.readUtf(128));
            return new EditPowers(id, l);
        });
        @Override public Type<EditPowers> type() { return TYPE; }
    }

    /**
     * Where the gem is, for its creator: last holder, whether he is online, his dimension, the distance (-1 in another
     * dimension or never seen), game time last seen (-1 never), muted alerts, newest history lines ("time|event|arg").
     */
    public record Track(String holder, boolean online, String dim, int dist, long seen, boolean muted, List<String> log) {
        static final Track NONE = new Track("", false, "", -1, -1, false, List.of());
        void write(FriendlyByteBuf b) {
            b.writeUtf(holder, 64); b.writeBoolean(online); b.writeUtf(dim, 128); b.writeVarInt(dist); b.writeLong(seen); b.writeBoolean(muted);
            b.writeVarInt(log.size()); for (String l : log) b.writeUtf(l, 256);
        }
        static Track read(FriendlyByteBuf b) {
            String h = b.readUtf(64); boolean on = b.readBoolean(); String d = b.readUtf(128); int dist = b.readVarInt(); long seen = b.readLong(); boolean m = b.readBoolean();
            int n = Math.min(b.readVarInt(), 64); List<String> log = new ArrayList<>(n);
            for (int i = 0; i < n; i++) log.add(b.readUtf(256));
            return new Track(h, on, d, dist, seen, m, log);
        }
    }

    public static final int ACT_LOCATE = 0, ACT_MUTE = 1, ACT_TIME = 2;

    /** Creator's panel action on one gem: locate it, mute its alerts, or move its end by arg minutes. */
    public record GemAction(UUID id, int action, int arg) implements CustomPacketPayload {
        public static final Type<GemAction> TYPE = new Type<>(InfinityStones.id("shard_action"));
        public static final StreamCodec<FriendlyByteBuf, GemAction> CODEC = StreamCodec.of((b, m) -> { b.writeUUID(m.id); b.writeVarInt(m.action); b.writeVarInt(m.arg); },
                b -> new GemAction(b.readUUID(), b.readVarInt(), b.readVarInt()));
        @Override public Type<GemAction> type() { return TYPE; }
    }

    /** My active gems; now = the overworld game time the expiry values refer to. */
    public record ListMsg(long now, List<Info> gems) implements CustomPacketPayload {
        public static final Type<ListMsg> TYPE = new Type<>(InfinityStones.id("shard_list"));
        public static final StreamCodec<FriendlyByteBuf, ListMsg> CODEC = StreamCodec.of((b, m) -> {
            b.writeLong(m.now); b.writeVarInt(m.gems.size());
            for (Info i : m.gems) {
                b.writeUUID(i.id); b.writeVarInt(i.stone); b.writeVarInt(i.powers.size());
                for (String p : i.powers) b.writeUtf(p, 64);
                b.writeLong(i.expiry); b.writeBoolean(i.infinite); b.writeBoolean(i.bound); b.writeUtf(i.boundName, 64);
                b.writeBoolean(i.deep);
                i.track.write(b);
            }
        }, b -> {
            long now = b.readLong();
            int n = b.readVarInt();
            List<Info> gems = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                UUID id = b.readUUID();
                int stone = b.readVarInt(), pc = b.readVarInt();
                List<String> powers = new ArrayList<>(pc);
                for (int j = 0; j < pc; j++) powers.add(b.readUtf(64));
                gems.add(new Info(id, stone, powers, b.readLong(), b.readBoolean(), b.readBoolean(), b.readUtf(64), b.readBoolean(), Track.read(b)));
            }
            return new ListMsg(now, gems);
        });
        @Override public Type<ListMsg> type() { return TYPE; }
    }

    public record Power(String node, int cdLeft, int cdTotal, int setting) {}
    /** combo: pair / full-gauntlet powers lent by a Baby Gauntlet (drawn with its icon, not a gem). */
    public record Page(UUID id, int stone, long expiry, boolean infinite, List<Power> powers, boolean deep, boolean combo) {}

    /** Gems carried and usable by the player: one wheel page each. */
    public record WheelMsg(List<Page> pages) implements CustomPacketPayload {
        public static final Type<WheelMsg> TYPE = new Type<>(InfinityStones.id("shard_wheel"));
        public static final StreamCodec<FriendlyByteBuf, WheelMsg> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.pages.size());
            for (Page p : m.pages) {
                b.writeUUID(p.id); b.writeVarInt(p.stone); b.writeLong(p.expiry); b.writeBoolean(p.infinite); b.writeBoolean(p.deep); b.writeBoolean(p.combo);
                b.writeVarInt(p.powers.size());
                for (Power w : p.powers) { b.writeUtf(w.node, 64); b.writeVarInt(w.cdLeft); b.writeVarInt(w.cdTotal); b.writeVarInt(w.setting); }
            }
        }, b -> {
            int n = b.readVarInt();
            List<Page> pages = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                UUID id = b.readUUID();
                int stone = b.readVarInt();
                long expiry = b.readLong();
                boolean inf = b.readBoolean();
                boolean deep = b.readBoolean();
                boolean combo = b.readBoolean();
                int pc = b.readVarInt();
                List<Power> powers = new ArrayList<>(pc);
                for (int j = 0; j < pc; j++) powers.add(new Power(b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readVarInt()));
                pages.add(new Page(id, stone, expiry, inf, powers, deep, combo));
            }
            return new WheelMsg(pages);
        });
        @Override public Type<WheelMsg> type() { return TYPE; }
    }

    public static final int FX_START = 0, FX_CANCEL = 1, FX_SNAP = 2; // FX_SNAP: the Mini Snap plays the real snap animation

    /** Creation animation: start / cancel on the character with this entity id. */
    public record FxMsg(int kind, int entity, int stone) implements CustomPacketPayload {
        public static final Type<FxMsg> TYPE = new Type<>(InfinityStones.id("shard_fx"));
        public static final StreamCodec<FriendlyByteBuf, FxMsg> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.kind); b.writeVarInt(m.entity); b.writeVarInt(m.stone);
        }, b -> new FxMsg(b.readVarInt(), b.readVarInt(), b.readVarInt()));
        @Override public Type<FxMsg> type() { return TYPE; }
    }

    public record BeltEntry(int stone, long expiry, boolean infinite) {}

    /** The mini gems a player carries, for the hologram at his belt (stones + expiry; empty = none). */
    public record BeltMsg(int entity, List<BeltEntry> gems) implements CustomPacketPayload {
        public static final Type<BeltMsg> TYPE = new Type<>(InfinityStones.id("shard_belt"));
        public static final StreamCodec<FriendlyByteBuf, BeltMsg> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.entity); b.writeVarInt(m.gems.size());
            for (BeltEntry e : m.gems) { b.writeVarInt(e.stone); b.writeLong(e.expiry); b.writeBoolean(e.infinite); }
        }, b -> {
            int entity = b.readVarInt(), n = Math.min(b.readVarInt(), 8);
            List<BeltEntry> gems = new ArrayList<>(n);
            for (int i = 0; i < n; i++) gems.add(new BeltEntry(b.readVarInt(), b.readLong(), b.readBoolean()));
            return new BeltMsg(entity, gems);
        });
        @Override public Type<BeltMsg> type() { return TYPE; }
    }

    /** A mini gem shattered at this point (expired or deleted). */
    public record BurstMsg(int stone, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<BurstMsg> TYPE = new Type<>(InfinityStones.id("shard_burst"));
        public static final StreamCodec<FriendlyByteBuf, BurstMsg> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.stone); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        }, b -> new BurstMsg(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<BurstMsg> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("1").optional();
        r.playToServer(Create.TYPE, Create.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) ShardCreate.begin(sp, m);
        }));
        r.playToServer(BabySocket.TYPE, BabySocket.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) MiniGauntletItem.panel(sp, m.action(), m.stone());
        }));
        r.playToServer(Delete.TYPE, Delete.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) delete(sp, m.id(), m.withGems());
        }));
        r.playToServer(EditPowers.TYPE, EditPowers.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) ShardCreate.editPowers(sp, m.id(), m.powers());
        }));
        r.playToServer(GemAction.TYPE, GemAction.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) action(sp, m);
        }));
        r.playToServer(Request.TYPE, Request.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) sendList(sp);
        }));
        r.playToClient(ListMsg.TYPE, ListMsg.CODEC, (m, ctx) -> ctx.enqueueWork(() -> ShardClientBridge.list(m)));
        r.playToClient(WheelMsg.TYPE, WheelMsg.CODEC, (m, ctx) -> ctx.enqueueWork(() -> ShardClientBridge.wheel(m)));
        r.playToClient(FxMsg.TYPE, FxMsg.CODEC, (m, ctx) -> ctx.enqueueWork(() -> ShardClientBridge.fx(m)));
        r.playToClient(BeltMsg.TYPE, BeltMsg.CODEC, (m, ctx) -> ctx.enqueueWork(() -> ShardClientBridge.belt(m)));
        r.playToClient(BurstMsg.TYPE, BurstMsg.CODEC, (m, ctx) -> ctx.enqueueWork(() -> ShardClientBridge.burst(m)));
    }

    // ---------------------------------------------------------------- server actions

    /** Only the creator can delete; the gem dies everywhere it is (online and loaded) at once. */
    static void delete(ServerPlayer p, UUID id, boolean withGems) {
        ShardRegistry reg = ShardRegistry.get();
        ShardRegistry.Shard s = ShardRegistry.live(id);
        if (reg != null && s != null && s.creator.equals(p.getUUID())) {
            if (withGems && s.stone == ShardRules.GAUNTLET) ShardSweep.WITH_GEMS.add(id);
            reg.revoke(id);
            if (p.getServer() != null) ShardSweep.sweepAll(p.getServer());
        }
        sendList(p);
    }

    /** The creator's view of where a gem is. A holder online is read live; otherwise the last place it was seen. */
    static Track track(ServerPlayer viewer, ShardRegistry.Shard s) {
        if (s.lastHolder == null) return new Track("", false, "", -1, -1, s.muted, List.copyOf(lastLines(s, 6)));
        ServerPlayer h = viewer.server.getPlayerList().getPlayer(s.lastHolder);
        boolean online = h != null;
        String dim = online ? h.level().dimension().location().toString() : s.lastDim;
        double x = online ? h.getX() : s.lastX, y = online ? h.getY() : s.lastY, z = online ? h.getZ() : s.lastZ;
        int dist = dim.equals(viewer.level().dimension().location().toString()) ? (int) Math.sqrt(viewer.distanceToSqr(x, y, z)) : -1;
        return new Track(s.lastHolderName, online, dim, dist, s.lastSeen, s.muted, List.copyOf(lastLines(s, 6)));
    }

    private static List<String> lastLines(ShardRegistry.Shard s, int n) {
        List<String> all = new ArrayList<>(s.log);
        return all.subList(Math.max(0, all.size() - n), all.size());
    }

    // ---- locate: a beam of light over the gem, seen only by its creator, for 10 s
    private record Beam(UUID viewer, UUID gem, long until) {}
    private static final List<Beam> BEAMS = new ArrayList<>();

    static void action(ServerPlayer p, GemAction m) {
        ShardRegistry reg = ShardRegistry.get();
        ShardRegistry.Shard s = ShardRegistry.live(m.id());
        if (reg == null || s == null || !s.creator.equals(p.getUUID())) return;
        switch (m.action()) {
            case ACT_LOCATE -> {
                BEAMS.removeIf(b -> b.viewer.equals(p.getUUID()));
                BEAMS.add(new Beam(p.getUUID(), s.id, ShardRegistry.now() + 200));
                Track t = track(p, s);
                p.displayClientMessage(t.holder().isEmpty() ? Component.translatable("infinity.shard.locate.never")
                        : t.dist() < 0 ? Component.translatable("infinity.shard.locate.away", t.holder(), t.dim())
                        : Component.translatable("infinity.shard.locate.here", t.holder(), t.dist()), true);
                p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.6F);
            }
            case ACT_MUTE -> { s.muted = !s.muted; reg.setDirty(); }
            case ACT_TIME -> {
                if (s.infinite || m.arg() == 0 || Math.abs(m.arg()) > 60) return;
                long now = ShardRegistry.now();
                long end = Mth.clamp(s.expiry + m.arg() * 1200L, now + 20L * ShardRules.MIN_SECONDS / 2, now + 20L * ShardRules.MAX_SECONDS);
                s.total = Math.max(1, s.total + (end - s.expiry)); // the item's life bar keeps its meaning
                s.expiry = end;
                reg.log(s, "time", (m.arg() > 0 ? "+" : "") + m.arg());
                reg.setDirty();
            }
            default -> { return; }
        }
        sendList(p);
    }

    /** Called from the registry tick: draws the beams (only the asking creator sees them, in his dimension). */
    static void tickBeams(net.minecraft.server.MinecraftServer server) {
        if (BEAMS.isEmpty()) return;
        long now = ShardRegistry.now();
        BEAMS.removeIf(b -> b.until < now || ShardRegistry.live(b.gem) == null);
        if (now % 4 != 0) return;
        for (Beam b : BEAMS) {
            ServerPlayer v = server.getPlayerList().getPlayer(b.viewer);
            ShardRegistry.Shard s = ShardRegistry.live(b.gem);
            if (v == null || s == null || s.lastHolder == null) continue;
            ServerPlayer h = server.getPlayerList().getPlayer(s.lastHolder);
            if (h != null && h.level() != v.level()) continue;
            if (h == null && !s.lastDim.equals(v.level().dimension().location().toString())) continue;
            double x = h != null ? h.getX() : s.lastX, y = h != null ? h.getY() : s.lastY, z = h != null ? h.getZ() : s.lastZ;
            int rgb = s.stone >= 0 && s.stone < 6 ? com.infinitystones.tensura.skill.Stone.values()[s.stone].color() : ShardRules.HOLO_RGB;
            var dust = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 2.5F);
            for (int k = 0; k < 64; k++) // a dense pillar of light rising from the holder, visible from far away
                v.serverLevel().sendParticles(v, dust, true, x, y + 0.6 + k * 0.75, z, 1, 0.04, 0.2, 0.04, 0);
            for (int k = 0; k < 6; k++)
                v.serverLevel().sendParticles(v, net.minecraft.core.particles.ParticleTypes.END_ROD, true, x, y + 1 + k * 8, z, 2, 0.15, 2, 0.15, 0.01);
        }
    }

    static void sendList(ServerPlayer p) {
        List<Info> out = new ArrayList<>();
        ShardRegistry reg = ShardRegistry.get();
        if (reg != null) {
            for (ShardRegistry.Shard s : reg.byCreator(p.getUUID()))
                out.add(new Info(s.id, s.stone, s.powers, s.expiry, s.infinite, s.boundTo != null, s.boundName, s.deep, track(p, s)));
        }
        PacketDistributor.sendToPlayer(p, new ListMsg(ShardRegistry.now(), out));
    }

    // ---------------------------------------------------------------- wheel pages of carried gems

    private static final Map<UUID, Integer> LAST = new HashMap<>();

    public static void syncWheel(ServerPlayer p, boolean force) {
        List<Page> pages = new ArrayList<>();
        for (ShardGrants.Held h : ShardGrants.carried(p)) {
            List<Power> powers = new ArrayList<>();
            for (String id : h.powers()) {
                String mode = h.stone().key + "." + id;
                // the power's own Alt+scroll value, so the gem page shows (and steps from) the real one, not the minimum
                powers.add(new Power(id, ShardGrants.cooldownLeft(p, mode), ShardRules.cooldownSeconds(mode) * 20,
                        com.infinitystones.tensura.wheel.AbilitySettings.get(p, mode)));
            }
            pages.add(new Page(h.pageId(), h.stone().ordinal(), h.shard().expiry, h.shard().infinite, powers, h.deep(), h.combo()));
        }
        int hash = 0;
        for (Page pg : pages) {
            hash = hash * 31 + pg.id.hashCode();
            for (Power w : pg.powers) hash = hash * 31 + w.node.hashCode() + (w.cdLeft + 19) / 20 + 7 * w.setting;
        }
        Integer prev = LAST.get(p.getUUID());
        if (!force && prev != null && prev == hash) return;
        if (prev == null && pages.isEmpty()) { LAST.put(p.getUUID(), hash); return; }
        LAST.put(p.getUUID(), hash);
        PacketDistributor.sendToPlayer(p, new WheelMsg(pages));
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 5) return;
        if (!ShardRegistry.everCreated && !LAST.containsKey(p.getUUID())) return;
        syncWheel(p, false);
        ShardBelt.sync(p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { LAST.remove(event.getEntity().getUUID()); }

    static String stoneName(int ordinal) { return ordinal >= 0 && ordinal < Stone.values().length ? Stone.values()[ordinal].key : "?"; }

    private ShardNet() {}
}
