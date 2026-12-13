package com.infinitystones.tensura.skill.ability.extra.space;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneProgress;
import com.infinitystones.tensura.skill.StoneTier;
import com.infinitystones.tensura.skill.StoneTree;
import com.mojang.datafixers.util.Pair;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Space search power: finds a structure, a biome or a loaded creature anywhere in a dimension. The client then uses the
 * normal destination teleport / portal requests (the node is a destination node, so the server checks those again).
 * Searches run one step per tick with a growing radius, so a near result comes back at once and a far one never
 * stalls the server in a single call.
 */
public final class CompassService {
    public static final String NODE = "star_compass";
    public static final int STRUCTURE = 0, BIOME = 1, ENTITY = 2;
    /** Result states sent to the client. */
    public static final int SEARCHING = 0, FOUND = 1, NOT_FOUND = 2, CANNOT_HERE = 3, NONE_LOADED = 4;

    // structure radii in chunks, biome radii in blocks with their sampling step
    private static final int[] STRUCT_R = {32, 128, 512, 2048, 8192};
    /** Biome scan: square rings around the start, ring spacing grows with the radius, a fixed budget of samples per tick. */
    private static final int BIOME_MAX_R = 102400, BIOME_BUDGET = 2500;

    private record Job(int kind, ResourceLocation id, ResourceKey<net.minecraft.world.level.Level> dim, BlockPos from, int[] step) {}
    private static final Map<UUID, Job> JOBS = new HashMap<>();

    // ------------------------------------------------------------ payloads

    /** Client → server: send me the searchable structure and biome ids. */
    public record OpenReq(int unused) implements CustomPacketPayload {
        public static final Type<OpenReq> TYPE = new Type<>(InfinityStones.id("compass_open"));
        public static final StreamCodec<ByteBuf, OpenReq> CODEC = ByteBufCodecs.VAR_INT.map(OpenReq::new, OpenReq::unused);
        @Override public Type<OpenReq> type() { return TYPE; }
    }

    public record Lists(List<String> structures, List<String> biomes) implements CustomPacketPayload {
        public static final Type<Lists> TYPE = new Type<>(InfinityStones.id("compass_lists"));
        public static final StreamCodec<ByteBuf, Lists> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Lists::structures,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Lists::biomes, Lists::new);
        @Override public Type<Lists> type() { return TYPE; }
    }

    /** Client → server: find {@code id} of {@code kind} in {@code dim}, nearest to x / z. */
    public record Find(int kind, String id, String dim, int x, int z) implements CustomPacketPayload {
        public static final Type<Find> TYPE = new Type<>(InfinityStones.id("compass_find"));
        public static final StreamCodec<ByteBuf, Find> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Find::kind, ByteBufCodecs.STRING_UTF8, Find::id, ByteBufCodecs.STRING_UTF8, Find::dim,
                ByteBufCodecs.VAR_INT, Find::x, ByteBufCodecs.VAR_INT, Find::z, Find::new);
        @Override public Type<Find> type() { return TYPE; }
    }

    /** Server → client: state of the current search; extra = radius in blocks while searching. */
    public record Result(int state, String dim, int x, int y, int z, int extra) implements CustomPacketPayload {
        public static final Type<Result> TYPE = new Type<>(InfinityStones.id("compass_result"));
        public static final StreamCodec<ByteBuf, Result> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Result::state, ByteBufCodecs.STRING_UTF8, Result::dim, ByteBufCodecs.VAR_INT, Result::x,
                ByteBufCodecs.VAR_INT, Result::y, ByteBufCodecs.VAR_INT, Result::z, ByteBufCodecs.VAR_INT, Result::extra, Result::new);
        @Override public Type<Result> type() { return TYPE; }
    }

    @EventBusSubscriber(modid = InfinityStones.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Net {
        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            var r = event.registrar("1").optional();
            r.playToServer(OpenReq.TYPE, OpenReq.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) open(sp);
            }));
            r.playToServer(Find.TYPE, Find.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) find(sp, m);
            }));
            r.playToClient(Lists.TYPE, Lists.CODEC, (m, ctx) -> ctx.enqueueWork(() ->
                    com.infinitystones.tensura.client.wheel.CompassScreen.receive(m)));
            r.playToClient(Result.TYPE, Result.CODEC, (m, ctx) -> ctx.enqueueWork(() ->
                    com.infinitystones.tensura.client.wheel.CompassScreen.receive(m)));
        }
        private Net() {}
    }

    // ------------------------------------------------------------ server

    private static boolean allowed(ServerPlayer p) {
        StoneTree.Node node = StoneTree.of(Stone.SPACE).nodes.get(NODE);
        return node != null && !StoneTier.hidden(p, node) && Stone.SPACE.isHeldBy(p) && StoneProgress.isUnlocked(p, Stone.SPACE, NODE)
                && !SpiritualGathering.isTrapped(p);
    }

    private static void open(ServerPlayer p) {
        if (!allowed(p)) return;
        var reg = p.server.registryAccess();
        List<String> s = new ArrayList<>(), b = new ArrayList<>();
        reg.registryOrThrow(Registries.STRUCTURE).keySet().forEach(k -> s.add(k.toString()));
        reg.registryOrThrow(Registries.BIOME).keySet().forEach(k -> b.add(k.toString()));
        s.sort(null);
        b.sort(null);
        PacketDistributor.sendToPlayer(p, new Lists(s, b));
    }

    private static void find(ServerPlayer p, Find f) {
        if (!allowed(p) || f.kind() < STRUCTURE || f.kind() > ENTITY) return;
        ResourceLocation id = ResourceLocation.tryParse(f.id()), dimId = ResourceLocation.tryParse(f.dim());
        if (id == null || dimId == null) return;
        ResourceKey<net.minecraft.world.level.Level> dim = ResourceKey.create(Registries.DIMENSION, dimId);
        ServerLevel level = p.server.getLevel(dim);
        if (level == null) return;
        var border = level.getWorldBorder();
        BlockPos from = BlockPos.containing(Math.clamp(f.x(), border.getMinX(), border.getMaxX()), 64, Math.clamp(f.z(), border.getMinZ(), border.getMaxZ()));
        JOBS.put(p.getUUID(), new Job(f.kind(), id, dim, from, new int[3]));
    }

    @EventBusSubscriber(modid = InfinityStones.MOD_ID)
    public static final class Ticker {
        @SubscribeEvent
        public static void tick(ServerTickEvent.Post e) {
            if (JOBS.isEmpty()) return;
            MinecraftServer server = e.getServer();
            // one step of one search per tick: several players searching at once queue up instead of stacking
            var it = JOBS.entrySet().iterator();
            var entry = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            Job job = entry.getValue();
            ServerLevel level = server.getLevel(job.dim());
            if (p == null || level == null) { it.remove(); return; }
            Result r = step(level, job);
            if (r.state() != SEARCHING) it.remove();
            if (r.state() != SEARCHING || job.step()[0] % 10 == 1) PacketDistributor.sendToPlayer(p, r);
        }
        private Ticker() {}
    }

    private static Result step(ServerLevel level, Job job) {
        String dim = job.dim().location().toString();
        int i = job.step()[0]++;
        switch (job.kind()) {
            case STRUCTURE -> {
                var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
                var holder = reg.getHolder(ResourceKey.create(Registries.STRUCTURE, job.id())).orElse(null);
                if (holder == null) return new Result(NOT_FOUND, dim, 0, 0, 0, 0);
                if (i == 0 && !canGenerate(level, holder.value())) return new Result(CANNOT_HERE, elsewhere(level, l -> canGenerate(l, holder.value())), 0, 0, 0, 0);
                Pair<BlockPos, Holder<Structure>> hit = level.getChunkSource().getGenerator()
                        .findNearestMapStructure(level, HolderSet.direct(holder), job.from(), STRUCT_R[i], false);
                if (hit != null) return new Result(FOUND, dim, hit.getFirst().getX(), Integer.MIN_VALUE, hit.getFirst().getZ(), 0);
                return i + 1 < STRUCT_R.length ? new Result(SEARCHING, dim, 0, 0, 0, STRUCT_R[i + 1] * 16) : new Result(NOT_FOUND, dim, 0, 0, 0, 0);
            }
            case BIOME -> {
                ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, job.id());
                if (i == 0 && !hasBiome(level, key)) return new Result(CANNOT_HERE, elsewhere(level, l -> hasBiome(l, key)), 0, 0, 0, 0);
                return scanBiome(level, job, key, dim);
            }
            default -> {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(job.id()).orElse(null);
                Entity best = null;
                double bestD = Double.MAX_VALUE;
                if (type != null) for (Entity en : level.getAllEntities()) {
                    if (en.getType() != type || !en.isAlive()) continue;
                    double d = en.distanceToSqr(job.from().getX(), en.getY(), job.from().getZ());
                    if (d < bestD) { bestD = d; best = en; }
                }
                if (best == null) return new Result(NONE_LOADED, dim, 0, 0, 0, 0);
                return new Result(FOUND, dim, best.getBlockX(), best.getBlockY(), best.getBlockZ(), 0);
            }
        }
    }

    /**
     * One tick of the biome scan. step()[1] = ring radius in blocks, step()[2] = position along that ring. The work per
     * tick is capped (BIOME_BUDGET samples), so a far biome takes a few seconds instead of freezing the server.
     */
    private static Result scanBiome(ServerLevel level, Job job, ResourceKey<Biome> key, String dim) {
        int[] st = job.step();
        var gen = level.getChunkSource().getGenerator();
        var src = gen.getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        int cx = job.from().getX(), cz = job.from().getZ(), budget = BIOME_BUDGET;
        while (budget > 0) {
            int r = st[1], spacing = Math.max(32, r / 48);
            int perSide = r == 0 ? 1 : Math.max(1, 2 * r / spacing), total = r == 0 ? 1 : perSide * 4;
            for (; st[2] < total && budget > 0; st[2]++) {
                int x, z;
                if (r == 0) { x = cx; z = cz; }
                else {
                    int side = st[2] / perSide, k = st[2] % perSide, off = -r + k * spacing;
                    x = side == 0 ? cx + off : side == 1 ? cx + r : side == 2 ? cx - off : cx - r;
                    z = side == 0 ? cz - r : side == 1 ? cz + off : side == 2 ? cz + r : cz - off;
                }
                for (int y = minY + 8; y < maxY && budget > 0; y += 64, budget--)
                    if (src.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), net.minecraft.core.QuartPos.fromBlock(y),
                            net.minecraft.core.QuartPos.fromBlock(z), sampler).is(key))
                        return new Result(FOUND, dim, x, Integer.MIN_VALUE, z, 0);
            }
            if (st[2] < total) break;
            st[2] = 0;
            st[1] = r == 0 ? 32 : r + spacing;
            if (st[1] > BIOME_MAX_R) return new Result(NOT_FOUND, dim, 0, 0, 0, 0);
        }
        return new Result(SEARCHING, dim, 0, 0, 0, st[1]);
    }

    private static boolean hasBiome(ServerLevel level, ResourceKey<Biome> key) {
        return level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().anyMatch(h -> h.is(key));
    }

    /** With CANNOT_HERE the dimension field names one where it can generate ("" if none), so the menu can offer it. */
    private static String elsewhere(ServerLevel here, java.util.function.Predicate<ServerLevel> ok) {
        for (ServerLevel l : here.getServer().getAllLevels()) if (l != here && ok.test(l)) return l.dimension().location().toString();
        return "";
    }

    private static boolean canGenerate(ServerLevel level, Structure s) {
        var possible = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        for (Holder<Biome> b : s.biomes()) if (possible.contains(b)) return true;
        return false;
    }

    private CompassService() {}
}
