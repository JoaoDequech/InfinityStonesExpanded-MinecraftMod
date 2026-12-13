package com.infinitystones.tensura.client.wheel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side of the far-side view: what stands around one end of a gate, sent to the players near the other end
 * (who can't render that place live: another dimension, or too far). Blocks go when they change; entities stream.
 */
final class GateScenes {
    static final int R = 10, DOWN = 4, UP = 9;
    private static final double VIEWER_RANGE = 48, ENTITY_RANGE = 14;
    /** Last block view hash sent, per viewer and gate end. */
    private static final Map<String, Integer> SENT = new ConcurrentHashMap<>();

    private static List<ServerPlayer> viewers(GateService.OpenGate g, boolean aroundFrom) {
        ServerLevel dst = aroundFrom ? g.toLevel() : g.fromLevel();
        BlockPos far = aroundFrom ? g.toPos() : g.fromPos();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer v : dst.players()) if (v.blockPosition().closerThan(far, VIEWER_RANGE)) out.add(v);
        return out;
    }

    static void blocks(GateService.OpenGate g, boolean aroundFrom) {
        List<ServerPlayer> viewers = viewers(g, aroundFrom);
        // whoever is not watching now (walked off, relogged, changed dimension) dropped the view on their side:
        // forget what they were sent, so they get it again when they come back (friend saw no far side, user 11/12)
        String end = "|" + g.id() + (aroundFrom ? ":from" : ":to");
        java.util.Set<String> watching = new java.util.HashSet<>();
        for (ServerPlayer v : viewers) watching.add(v.getUUID() + end);
        SENT.keySet().removeIf(k -> k.endsWith(end) && !watching.contains(k));
        if (viewers.isEmpty()) return;
        ServerLevel src = aroundFrom ? g.fromLevel() : g.toLevel();
        BlockPos at = aroundFrom ? g.fromPos() : g.toPos();
        if (!src.isLoaded(at)) return;
        int side = 2 * R + 1, h = DOWN + UP + 1, n = side * side * h;
        int[] states = new int[n];
        byte[] light = new byte[n];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int i = 0;
        for (int y = -DOWN; y <= UP; y++) for (int z = -R; z <= R; z++) for (int x = -R; x <= R; x++, i++) {
            p.set(at.getX() + x, at.getY() + y, at.getZ() + z);
            BlockState st = src.getBlockState(p);
            states[i] = Block.getId(st);
            light[i] = (byte) (src.getBrightness(LightLayer.SKY, p) << 4 | src.getBrightness(LightLayer.BLOCK, p));
        }
        int sky = sky(src, at);
        String biome = src.getBiome(at).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
        int hash = 31 * (31 * Arrays.hashCode(states) + Arrays.hashCode(light)) + sky;
        var msg = new GatePayloads.GateBlocks(g.id(), aroundFrom, R, DOWN, UP, states, light, sky, biome);
        for (ServerPlayer v : viewers) {
            String key = v.getUUID() + "|" + g.id() + (aroundFrom ? ":from" : ":to");
            Integer last = SENT.put(key, hash);
            if (last == null || last != hash) PacketDistributor.sendToPlayer(v, msg);
        }
    }

    /** Background colour of that place now: its biome sky by daylight, or the fog of a sky-less dimension. */
    private static int sky(ServerLevel l, BlockPos at) {
        var biome = l.getBiome(at).value();
        if (l.dimension() == net.minecraft.world.level.Level.END) return 0x140C22;
        if (!l.dimensionType().hasSkyLight()) return biome.getFogColor();
        float day = Mth.clamp(Mth.cos(l.getTimeOfDay(1F) * Mth.TWO_PI) * 2F + 0.5F, 0F, 1F);
        int c = biome.getSkyColor();
        float k = 0.08F + 0.92F * day;
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    static void entities(GateService.OpenGate g, boolean aroundFrom, long age) {
        List<ServerPlayer> viewers = viewers(g, aroundFrom);
        if (viewers.isEmpty()) return;
        ServerLevel src = aroundFrom ? g.fromLevel() : g.toLevel();
        BlockPos at = aroundFrom ? g.fromPos() : g.toPos();
        boolean full = age % 15 == 0;
        List<GatePayloads.Ghost> out = new ArrayList<>();
        for (Entity e : src.getEntities((Entity) null, new AABB(at).inflate(ENTITY_RANGE), x -> !x.isSpectator() && !x.isInvisible() && x.isAlive())) {
            if (out.size() >= GatePayloads.GateScene.MAX) break;
            byte flags = (byte) ((e.getPose() == Pose.CROUCHING ? GatePayloads.Ghost.CROUCH : 0) | (e instanceof Player ? GatePayloads.Ghost.PLAYER : 0));
            float body = e instanceof LivingEntity le ? le.yBodyRot : e.getYRot();
            float head = e.getYHeadRot();
            float walk = e instanceof LivingEntity le ? le.walkAnimation.speed() : 0;
            List<ItemStack> gear = new ArrayList<>();
            if (e instanceof LivingEntity le) for (EquipmentSlot s : EquipmentSlot.values()) {
                if (s.getType() == EquipmentSlot.Type.ANIMAL_ARMOR) continue;
                gear.add(le.getItemBySlot(s).copy());
            }
            if (e instanceof net.minecraft.world.entity.item.ItemEntity it) gear.add(it.getItem().copy());
            String name = e instanceof Player pl ? pl.getGameProfile().getName() : "";
            out.add(new GatePayloads.Ghost(e.getId(), e.getUUID(), BuiltInRegistries.ENTITY_TYPE.getId(e.getType()), name,
                    (float) (e.getX() - at.getX()), (float) (e.getY() - at.getY()), (float) (e.getZ() - at.getZ()),
                    body, head, e.getXRot(), walk, flags, gear, full ? e.getEntityData().getNonDefaultValues() : null));
        }
        var msg = new GatePayloads.GateScene(g.id(), aroundFrom, out);
        for (ServerPlayer v : viewers) PacketDistributor.sendToPlayer(v, msg);
    }

    static void forgetViewer(java.util.UUID viewer) {
        String id = viewer + "|";
        SENT.keySet().removeIf(k -> k.startsWith(id));
    }

    static void forget(java.util.UUID gate) {
        String id = gate.toString();
        SENT.keySet().removeIf(k -> k.contains(id));
    }

    private GateScenes() {}
}
