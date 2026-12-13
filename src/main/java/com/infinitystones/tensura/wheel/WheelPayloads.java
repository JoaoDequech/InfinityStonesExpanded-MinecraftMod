package com.infinitystones.tensura.wheel;

import com.infinitystones.tensura.InfinityStones;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

/** Network messages for the Infinity wheel. */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class WheelPayloads {

    /** Client → server: use a node (phase 0) or stop channelling it (phase 1). stone = -1 for immortality. */
    public record Use(int stone, String node, int phase) implements CustomPacketPayload {
        public static final Type<Use> TYPE = new Type<>(InfinityStones.id("wheel_use"));
        public static final StreamCodec<ByteBuf, Use> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Use::stone, ByteBufCodecs.STRING_UTF8, Use::node, ByteBufCodecs.VAR_INT, Use::phase, Use::new);
        @Override public Type<Use> type() { return TYPE; }
    }

    /** setting = current Alt+scroll value of the power (0 if it has none). */
    public record Entry(int stone, String node, boolean unlocked, boolean toggled, int cooldownLeft, int cooldownTotal, int setting) {
        public static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.of((buf, e) -> {
            ByteBufCodecs.VAR_INT.encode(buf, e.stone); ByteBufCodecs.STRING_UTF8.encode(buf, e.node);
            buf.writeBoolean(e.unlocked); buf.writeBoolean(e.toggled);
            ByteBufCodecs.VAR_INT.encode(buf, e.cooldownLeft); ByteBufCodecs.VAR_INT.encode(buf, e.cooldownTotal);
            ByteBufCodecs.INT.encode(buf, e.setting);
        }, buf -> new Entry(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf), buf.readBoolean(), buf.readBoolean(),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.INT.decode(buf)));
    }

    /** Server → flyer + trackers: entity is in the "paladin" horizontal flight pose. */
    public record FlyPose(int entity, boolean on, boolean lie) implements CustomPacketPayload {
        public static final Type<FlyPose> TYPE = new Type<>(InfinityStones.id("fly_pose"));
        public static final StreamCodec<ByteBuf, FlyPose> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FlyPose::entity, ByteBufCodecs.BOOL, FlyPose::on, ByteBufCodecs.BOOL, FlyPose::lie, FlyPose::new);
        @Override public Type<FlyPose> type() { return TYPE; }
    }
    /** Client copy: entity ids currently in the paladin pose. */
    public static final java.util.Set<Integer> paladinFlyers = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Flyers at speed 4 or more: only they lie down when flying fast (Palladium style). */
    public static final java.util.Set<Integer> lyingFlyers = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Client → server: Alt + mouse wheel on a power with a setting. delta = +1 / -1. */
    public record Setting(int stone, String node, int delta) implements CustomPacketPayload {
        public static final Type<Setting> TYPE = new Type<>(InfinityStones.id("wheel_setting"));
        public static final StreamCodec<ByteBuf, Setting> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Setting::stone, ByteBufCodecs.stringUtf8(64), Setting::node, ByteBufCodecs.VAR_INT, Setting::delta, Setting::new);
        @Override public Type<Setting> type() { return TYPE; }
    }

    /**
     * Server → client: what the wheel shows. holding = mode id of the channel in progress ("" if none).
     * gauntlet = stones set in the gauntlet the player carries (bit per stone ordinal), -1 when none is carried.
     */
    public record State(List<Entry> entries, String holding, int tiers, int gauntlet) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(InfinityStones.id("wheel_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.of((buf, s) -> {
            Entry.CODEC.apply(ByteBufCodecs.list()).encode(buf, s.entries);
            ByteBufCodecs.STRING_UTF8.encode(buf, s.holding);
            ByteBufCodecs.VAR_INT.encode(buf, s.tiers);
            ByteBufCodecs.VAR_INT.encode(buf, s.gauntlet + 1);
        }, buf -> {
            List<Entry> entries = Entry.CODEC.apply(ByteBufCodecs.list()).decode(buf);
            String holding = ByteBufCodecs.STRING_UTF8.decode(buf);
            int tiers = buf.isReadable() ? ByteBufCodecs.VAR_INT.decode(buf) : 0;
            int gauntlet = buf.isReadable() ? ByteBufCodecs.VAR_INT.decode(buf) - 1 : -1;
            return new State(entries, holding, tiers, gauntlet);
        });
        @Override public Type<State> type() { return TYPE; }
    }

    /**
     * Client → server: destination-menu use (middle click). dimension = level id; useDefault = the dimension's default
     * point, otherwise x/y/z (autoY = find the safe floor at x/z).
     */
    public record Destination(int stone, String node, String dimension, boolean useDefault, double x, double y, double z, boolean autoY)
            implements CustomPacketPayload {
        public static final Type<Destination> TYPE = new Type<>(InfinityStones.id("wheel_destination"));
        public static final StreamCodec<FriendlyByteBuf, Destination> CODEC = StreamCodec.of((buf, d) -> {
            buf.writeVarInt(d.stone); buf.writeUtf(d.node, 64); buf.writeUtf(d.dimension, 256); buf.writeBoolean(d.useDefault);
            buf.writeDouble(d.x); buf.writeDouble(d.y); buf.writeDouble(d.z); buf.writeBoolean(d.autoY);
        }, buf -> new Destination(buf.readVarInt(), buf.readUtf(64), buf.readUtf(256), buf.readBoolean(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean()));
        @Override public Type<Destination> type() { return TYPE; }
    }

    /** Client → server: "bring it back" menu. action 0 = list, 1 = bring back entry #index. */
    public record BanishAction(int action, int index) implements CustomPacketPayload {
        public static final Type<BanishAction> TYPE = new Type<>(InfinityStones.id("banish_action"));
        public static final StreamCodec<ByteBuf, BanishAction> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BanishAction::action, ByteBufCodecs.VAR_INT, BanishAction::index, BanishAction::new);
        @Override public Type<BanishAction> type() { return TYPE; }
    }

    public record Banished(String name, String inDim, String fromDim) {
        public static final StreamCodec<ByteBuf, Banished> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Banished::name, ByteBufCodecs.STRING_UTF8, Banished::inDim, ByteBufCodecs.STRING_UTF8, Banished::fromDim,
                Banished::new);
    }

    /** Server → client: the caster's recent banishments, most recent first. */
    public record BanishedList(List<Banished> entries) implements CustomPacketPayload {
        public static final Type<BanishedList> TYPE = new Type<>(InfinityStones.id("banished_list"));
        public static final StreamCodec<ByteBuf, BanishedList> CODEC = StreamCodec.composite(
                Banished.CODEC.apply(ByteBufCodecs.list()), BanishedList::entries, BanishedList::new);
        @Override public Type<BanishedList> type() { return TYPE; }
    }

    /** Client → server: buy a tree node (server re-validates and pays). */
    /** Tree Reset (held 6 s on the tree screen). */
    public record TreeReset() implements CustomPacketPayload {
        public static final Type<TreeReset> TYPE = new Type<>(InfinityStones.id("tree_reset"));
        public static final StreamCodec<ByteBuf, TreeReset> CODEC = StreamCodec.unit(new TreeReset());
        @Override public Type<TreeReset> type() { return TYPE; }
    }

    /** Someone reset their tree: play the "losing power" animation on them. */
    public record ResetFxMsg(int entity) implements CustomPacketPayload {
        public static final Type<ResetFxMsg> TYPE = new Type<>(InfinityStones.id("tree_reset_fx"));
        public static final StreamCodec<ByteBuf, ResetFxMsg> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ResetFxMsg::entity, ResetFxMsg::new);
        @Override public Type<ResetFxMsg> type() { return TYPE; }
    }

    public record TreeBuy(int stone, String node) implements CustomPacketPayload {
        public static final Type<TreeBuy> TYPE = new Type<>(InfinityStones.id("tree_buy"));
        public static final StreamCodec<ByteBuf, TreeBuy> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, TreeBuy::stone, ByteBufCodecs.STRING_UTF8, TreeBuy::node, TreeBuy::new);
        @Override public Type<TreeBuy> type() { return TYPE; }
    }

    /** Client to server: residue vault button on the stone screen (see Residues.TAKE_ONE etc.). */
    public record ResidueAction(int stone, int action) implements CustomPacketPayload {
        public static final Type<ResidueAction> TYPE = new Type<>(InfinityStones.id("residue_action"));
        public static final StreamCodec<ByteBuf, ResidueAction> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ResidueAction::stone, ByteBufCodecs.VAR_INT, ResidueAction::action, ResidueAction::new);
        @Override public Type<ResidueAction> type() { return TYPE; }
    }

    // ---------------- Will (Reality) grip mode ----------------

    /** Server → owner: grip mode on/off. */
    public record WillState(boolean active) implements CustomPacketPayload {
        public static final Type<WillState> TYPE = new Type<>(InfinityStones.id("will_state"));
        public static final StreamCodec<ByteBuf, WillState> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, WillState::active, WillState::new);
        @Override public Type<WillState> type() { return TYPE; }
    }

    /** Client → server: grip input. action 0 = left (grab/pin), 1 = right (hurl), 2 = scroll (value), 3 = middle (release). */
    public record WillInput(int action, float value) implements CustomPacketPayload {
        public static final Type<WillInput> TYPE = new Type<>(InfinityStones.id("will_input"));
        public static final StreamCodec<ByteBuf, WillInput> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, WillInput::action, ByteBufCodecs.FLOAT, WillInput::value, WillInput::new);
        @Override public Type<WillInput> type() { return TYPE; }
    }

    /** One hard-light beam: holder entity id → target entity id, or a Sable body uuid ("" when it is an entity). */
    public record Beam(int holder, int entity, String body) {
        public static final StreamCodec<ByteBuf, Beam> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Beam::holder, ByteBufCodecs.VAR_INT, Beam::entity, ByteBufCodecs.STRING_UTF8, Beam::body, Beam::new);
    }

    /** Server → everyone: all active beams (drawn for every player, so the grip is visible in multiplayer). */
    public record WillBeams(List<Beam> beams) implements CustomPacketPayload {
        public static final Type<WillBeams> TYPE = new Type<>(InfinityStones.id("will_beams"));
        public static final StreamCodec<ByteBuf, WillBeams> CODEC = StreamCodec.composite(
                Beam.CODEC.apply(ByteBufCodecs.list()), WillBeams::beams, WillBeams::new);
        @Override public Type<WillBeams> type() { return TYPE; }
    }

    // ---------------- Will constructs ----------------

    /** Client → server: construct menu action (see Constructs.action). */
    public record ConstructAction(int action, int index, String name) implements CustomPacketPayload {
        public static final Type<ConstructAction> TYPE = new Type<>(InfinityStones.id("construct_action"));
        public static final StreamCodec<ByteBuf, ConstructAction> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ConstructAction::action, ByteBufCodecs.VAR_INT, ConstructAction::index,
                ByteBufCodecs.stringUtf8(64), ConstructAction::name, ConstructAction::new);
        @Override public Type<ConstructAction> type() { return TYPE; }
    }

    /** Server → owner: saved constructs (first 8 = quick slots), design state, how many are summoned. */
    /** previews: per construct a flat list x,y,z,blockStateId,... (capped) for the 3D preview in the construct wheel. */
    public record ConstructList(List<String> names, List<Integer> counts, boolean designing, int designCount, int active,
                                List<List<Integer>> previews, List<Boolean> favs) implements CustomPacketPayload {
        public static final Type<ConstructList> TYPE = new Type<>(InfinityStones.id("construct_list"));
        private static final StreamCodec<ByteBuf, List<String>> NAMES = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());
        private static final StreamCodec<ByteBuf, List<Integer>> INTS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());
        private static final StreamCodec<ByteBuf, List<List<Integer>>> PREVIEWS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list());
        private static final StreamCodec<ByteBuf, List<Boolean>> BOOLS = ByteBufCodecs.BOOL.apply(ByteBufCodecs.list());
        // seven fields: past what StreamCodec.composite takes, so written by hand
        public static final StreamCodec<ByteBuf, ConstructList> CODEC = StreamCodec.of((b, m) -> {
            NAMES.encode(b, m.names); INTS.encode(b, m.counts); ByteBufCodecs.BOOL.encode(b, m.designing);
            ByteBufCodecs.VAR_INT.encode(b, m.designCount); ByteBufCodecs.VAR_INT.encode(b, m.active);
            PREVIEWS.encode(b, m.previews); BOOLS.encode(b, m.favs);
        }, b -> new ConstructList(NAMES.decode(b), INTS.decode(b), ByteBufCodecs.BOOL.decode(b), ByteBufCodecs.VAR_INT.decode(b),
                ByteBufCodecs.VAR_INT.decode(b), PREVIEWS.decode(b), BOOLS.decode(b)));

        public boolean fav(int i) { return i >= 0 && i < favs.size() && favs.get(i); }
        @Override public Type<ConstructList> type() { return TYPE; }
    }

    /** Server → owner: blocks of the construct being designed (drawn as glowing hard light). */
    public record DesignBlocks(List<net.minecraft.core.BlockPos> blocks) implements CustomPacketPayload {
        public static final Type<DesignBlocks> TYPE = new Type<>(InfinityStones.id("design_blocks"));
        public static final StreamCodec<ByteBuf, DesignBlocks> CODEC = StreamCodec.composite(
                net.minecraft.core.BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), DesignBlocks::blocks, DesignBlocks::new);
        @Override public Type<DesignBlocks> type() { return TYPE; }
    }

    /** Server → everyone: ids of every summoned construct body (drawn with the hard-light glow for all players). */
    public record ConstructBodies(List<String> ids) implements CustomPacketPayload {
        public static final Type<ConstructBodies> TYPE = new Type<>(InfinityStones.id("construct_bodies"));
        public static final StreamCodec<ByteBuf, ConstructBodies> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ConstructBodies::ids, ConstructBodies::new);
        @Override public Type<ConstructBodies> type() { return TYPE; }
    }
    public static volatile List<String> constructBodies = List.of();

    public static volatile ConstructList constructs = new ConstructList(List.of(), List.of(), false, 0, 0, List.of(), List.of());
    public static volatile List<net.minecraft.core.BlockPos> designBlocks = List.of();

    /** Client-side copies (read by the client renderer / input handler). */
    public static volatile boolean willActive;
    public static volatile List<Beam> willBeams = List.of();

    /** Last list received (read by the destination screen). */
    public static volatile List<Banished> lastBanished = List.of();

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToServer(com.infinitystones.tensura.skill.StoneData.Request.TYPE, com.infinitystones.tensura.skill.StoneData.Request.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) com.infinitystones.tensura.skill.StoneData.sync(sp); }));
        r.playToClient(com.infinitystones.tensura.skill.StoneData.Sync.TYPE, com.infinitystones.tensura.skill.StoneData.Sync.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.skill.StoneData.receive(msg, ctx.player().level().getGameTime())));
        r.playToServer(WillInput.TYPE, WillInput.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp && Float.isFinite(msg.value()))
                com.infinitystones.tensura.will.WillMode.input(sp, msg.action(), Math.max(-10, Math.min(10, msg.value())));
        }));
        r.playToServer(ConstructAction.TYPE, ConstructAction.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.infinitystones.tensura.will.Constructs.action(sp, msg.action(), msg.index(), msg.name());
        }));
        r.playToClient(ConstructBodies.TYPE, ConstructBodies.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> constructBodies = msg.ids()));
        r.playToClient(ConstructList.TYPE, ConstructList.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> constructs = msg));
        r.playToClient(DesignBlocks.TYPE, DesignBlocks.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> designBlocks = msg.blocks()));
        r.playToClient(WillState.TYPE, WillState.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> willActive = msg.active()));
        r.playToClient(WillBeams.TYPE, WillBeams.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> willBeams = msg.beams()));
        r.playToServer(ResidueAction.TYPE, ResidueAction.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp && msg.stone() >= 0 && msg.stone() < com.infinitystones.tensura.skill.Stone.values().length)
                com.infinitystones.tensura.residue.Residues.vaultAction(sp, com.infinitystones.tensura.skill.Stone.values()[msg.stone()], msg.action());
        }));
        r.playToServer(TreeReset.TYPE, TreeReset.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WheelService.handleReset(sp);
        }));
        r.playToClient(ResetFxMsg.TYPE, ResetFxMsg.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.ResetFx.start(msg.entity())));
        r.playToServer(TreeBuy.TYPE, TreeBuy.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WheelService.handleBuy(sp, msg.stone(), msg.node());
        }));
        r.playToServer(BanishAction.TYPE, BanishAction.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WheelService.handleBanished(sp, msg.action(), msg.index());
        }));
        r.playToClient(BanishedList.TYPE, BanishedList.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> lastBanished = msg.entries()));
        r.playToServer(Destination.TYPE, Destination.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WheelService.handleDestination(sp, msg);
        }));
        r.playToClient(com.infinitystones.tensura.skill.ability.ported.SecondSkin.Flag.TYPE, com.infinitystones.tensura.skill.ability.ported.SecondSkin.Flag.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (msg.on()) com.infinitystones.tensura.skill.ability.ported.SecondSkin.CLIENT.add(msg.entity()); else com.infinitystones.tensura.skill.ability.ported.SecondSkin.CLIENT.remove(msg.entity());
        }));
        r.playToClient(FlyPose.TYPE, FlyPose.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (msg.on()) paladinFlyers.add(msg.entity()); else paladinFlyers.remove(msg.entity());
            if (msg.on() && msg.lie()) lyingFlyers.add(msg.entity()); else lyingFlyers.remove(msg.entity());
        }));
        r.playToServer(Setting.TYPE, Setting.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WheelService.handleSetting(sp, msg.stone(), msg.node(), msg.delta());
        }));
        r.playToServer(Use.TYPE, Use.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                WheelService.handleUse(sp, msg.stone(), msg.node(), msg.phase());
                // shortcut: relays the attempt even if a cooldown refuses it; only cosmetic for onlookers
                if (msg.phase() != 1 && msg.stone() >= 0 && msg.stone() < 6)
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(sp, new Cast(sp.getId(), msg.stone()));
            }
        }));
        r.playToServer(Charge.TYPE, Charge.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                if (msg.on() && !com.infinitystones.tensura.gauntlet.GauntletPowers.snapReady(sp)) { // burned arm: refuse before any show
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new ChargeRelay(sp.getId(), false));
                    return;
                }
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(sp, new ChargeRelay(sp.getId(), msg.on()));
                if (msg.on()) sp.level().playSound(null, sp.getX(), sp.getY() + 1, sp.getZ(), com.infinitystones.tensura.registry.ModSounds.SNAP_CHARGE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1F);
            }
        }));
        r.playToClient(ChargeRelay.TYPE, ChargeRelay.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.SnapCharge.relay(msg.entity(), msg.on())));
        r.playToClient(DustAway.TYPE, DustAway.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.DustFx.start(msg.entity(), msg.ticks(), msg.wx(), msg.wz())));
        r.playToClient(BodyPose.TYPE, BodyPose.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.BodyPoseClient.set(msg.entity(), msg.kind(), msg.ticks(), msg.stone(), msg.node())));
        r.playToClient(Veil.TYPE, Veil.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.BodyPoseClient.veil(msg.entity(), msg.hidden())));
        r.playToClient(Cast.TYPE, Cast.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> com.infinitystones.tensura.client.render.GauntletFx.remote(msg.entity(), msg.stone())));
        r.playToClient(State.TYPE, State.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> WheelClientState.accept(msg)));
    }

    /** Server -> client (caster and onlookers): body pose of a power (kind from {@link BodyPoses}; ticks -1 = until a NONE arrives). */
    public record BodyPose(int entity, int kind, int ticks, int stone, String node) implements CustomPacketPayload {
        public static final Type<BodyPose> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("body_pose"));
        public static final StreamCodec<FriendlyByteBuf, BodyPose> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.entity); b.writeVarInt(m.kind); b.writeVarInt(m.ticks); b.writeVarInt(m.stone + 1); b.writeUtf(m.node, 64); },
                b -> new BodyPose(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt() - 1, b.readUtf(64)));
        @Override public Type<BodyPose> type() { return TYPE; }
    }

    /** Server -> trackers: that player's worn gauntlet is hidden (sent again every 2 s while on, so late trackers learn it). */
    public record Veil(int entity, boolean hidden) implements CustomPacketPayload {
        public static final Type<Veil> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("gauntlet_veil"));
        public static final StreamCodec<FriendlyByteBuf, Veil> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.entity); b.writeBoolean(m.hidden); },
                b -> new Veil(b.readVarInt(), b.readBoolean()));
        @Override public Type<Veil> type() { return TYPE; }
    }

    /** Relay of a player's cast to everyone tracking them: their gauntlet socket flashes and their arm gestures. */
    public record Cast(int entity, int stone) implements CustomPacketPayload {
        public static final Type<Cast> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("gauntlet_cast"));
        public static final StreamCodec<FriendlyByteBuf, Cast> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.entity); b.writeVarInt(m.stone); },
                b -> new Cast(b.readVarInt(), b.readVarInt()));
        @Override public Type<Cast> type() { return TYPE; }
    }

    /** Client -> server: my Snap charge started/stopped (relayed to onlookers as {@link ChargeRelay}). */
    public record Charge(boolean on) implements CustomPacketPayload {
        public static final Type<Charge> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("gauntlet_charge"));
        public static final StreamCodec<FriendlyByteBuf, Charge> CODEC = StreamCodec.of((b, m) -> b.writeBoolean(m.on), b -> new Charge(b.readBoolean()));
        @Override public Type<Charge> type() { return TYPE; }
    }

    public record ChargeRelay(int entity, boolean on) implements CustomPacketPayload {
        public static final Type<ChargeRelay> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("gauntlet_charge_relay"));
        public static final StreamCodec<FriendlyByteBuf, ChargeRelay> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.entity); b.writeBoolean(m.on); },
                b -> new ChargeRelay(b.readVarInt(), b.readBoolean()));
        @Override public Type<ChargeRelay> type() { return TYPE; }
    }

    /** Server -> client: this entity dusts away over {@code ticks}, blown toward (wx, wz). */
    public record DustAway(int entity, int ticks, float wx, float wz) implements CustomPacketPayload {
        public static final Type<DustAway> TYPE = new Type<>(com.infinitystones.tensura.InfinityStones.id("snap_dust"));
        public static final StreamCodec<FriendlyByteBuf, DustAway> CODEC = StreamCodec.of(
                (b, m) -> { b.writeVarInt(m.entity); b.writeVarInt(m.ticks); b.writeFloat(m.wx); b.writeFloat(m.wz); },
                b -> new DustAway(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat()));
        @Override public Type<DustAway> type() { return TYPE; }
    }

    private WheelPayloads() {}
}
