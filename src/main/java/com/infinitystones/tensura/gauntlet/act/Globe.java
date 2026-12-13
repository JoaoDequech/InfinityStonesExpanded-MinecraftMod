package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Aim;
import com.infinitystones.tensura.skill.ability.extra.Fx;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scoops a 9x9x9 piece of the world (blocks and creatures) into a snow globe held in your hand. Right: shake it (the
 * creatures inside tumble and get hurt). Left: put it back where it was. Shift + Left (own claims at both ends): set it
 * down where you aim instead, for good. If you hold it for a minute, log out, die or the server stops, it goes back by
 * itself. Nothing ever lives in an item: the contents stay on the server, so there is nothing to copy.
 * Blocks with contents (chests...), unbreakable blocks, bosses, players and other people's pets are left where they are.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
final class Globe {
    static final int N = 9, BELOW = 2, GRAB = 20, LIFE = 1200, PLACE = 20, SHAKE_GAP = 15, MAX_MOBS = 24;

    private static final class Held {
        int fx; ServerLevel level; BlockPos min;
        final BlockState[] blocks = new BlockState[N * N * N];
        final List<CompoundTag> mobs = new ArrayList<>();
        int age, releasedAt = -1, lastShake = -100;
        BlockPos dest; boolean done;
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();
    /** The real cooldown starts when the piece is back down (the wheel one is short so shake/release stay usable). */
    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    static final int COOLDOWN = 900;

    static int idx(int x, int y, int z) { return (y * N + z) * N + x; }

    static boolean press(ServerPlayer p, boolean shake) {
        Held h = HELD.get(p.getUUID());
        if (h == null) return shake ? Fx.fail(p, "infinity.gauntlet.act.globe.empty") : grab(p);
        if (h.releasedAt >= 0) return false;
        if (shake) return shake(p, h);
        if (p.isShiftKeyDown()) return place(p, h);
        release(p, h, h.min);
        return true;
    }

    private static boolean grab(ServerPlayer p) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        long wait = READY_AT.getOrDefault(p.getUUID(), 0L) - l.getGameTime();
        if (wait > 0) return Fx.fail(p, "infinity.gauntlet.act.globe.cooldown", wait / 20 + 1);
        BlockHitResult hit = Aim.block(p, 32);
        if (hit.getType() == HitResult.Type.MISS) return Fx.fail(p, "infinity.extra.no_target");
        BlockPos o = hit.getBlockPos();
        Held h = new Held();
        h.level = l;
        h.min = o.offset(-N / 2, -BELOW, -N / 2);
        int count = 0;
        for (int y = N - 1; y >= 0; y--) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            BlockPos q = h.min.offset(x, y, z);
            BlockState s = l.isLoaded(q) ? l.getBlockState(q) : Blocks.AIR.defaultBlockState();
            boolean ok = !s.isAir() && !s.hasBlockEntity() && s.getDestroySpeed(l, q) >= 0 && (s.getFluidState().isEmpty() || s.getFluidState().isSource())
                    && Rules.mayEdit(p, q);
            h.blocks[idx(x, y, z)] = ok ? s : Blocks.AIR.defaultBlockState();
            if (ok) { l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); count++; }
        }
        AABB box = new AABB(h.min.getX(), h.min.getY(), h.min.getZ(), h.min.getX() + N, h.min.getY() + N, h.min.getZ() + N);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof Player) && Rules.isLiving(e) && !Rules.isBoss(e)
                && Rules.foreignOwner(p, e) == null && !e.isPassenger() && !e.isVehicle())) {
            if (h.mobs.size() >= MAX_MOBS) break;
            CompoundTag tag = new CompoundTag();
            if (!e.saveAsPassenger(tag)) continue;
            h.mobs.add(tag);
            e.discard();
        }
        if (count == 0 && h.mobs.isEmpty()) return Fx.fail(p, "infinity.extra.no_target");
        h.fx = ActNet.newId();
        HELD.put(p.getUUID(), h);
        int[] data = new int[N * N * N];
        for (int i = 0; i < data.length; i++) data[i] = Block.getId(h.blocks[i]);
        ActNet.near(l, p.position(), 128, ActNet.msg(ActNet.GLOBE, h.fx, 0, p.getId(), h.mobs.size(), Vec3.atLowerCornerOf(h.min), Vec3.ZERO, data));
        Acts.sound(l, p.position(), ModSounds.GLOBE_GRAB, 1.4F, 1F);
        UUID who = p.getUUID();
        Tasks.add(new Tasks.Task() {
            @Override public boolean tick(int age) {
                h.age = age;
                if (h.done) return false;
                ServerPlayer owner = p.server.getPlayerList().getPlayer(who);
                if (h.releasedAt < 0 && (owner == null || !owner.isAlive() || age >= LIFE)) {
                    if (owner != null) release(owner, h, h.min);
                    else { write(h, h.min); finish(who, h); return false; }
                }
                if (h.releasedAt >= 0 && age >= h.releasedAt + PLACE) { write(h, h.dest); finish(who, h); return false; }
                return true;
            }
            @Override public void end() { if (!h.done) { write(h, h.dest != null ? h.dest : h.min); finish(who, h); } }
        });
        return true;
    }

    private static boolean shake(ServerPlayer p, Held h) {
        if (h.age - h.lastShake < SHAKE_GAP) return false;
        h.lastShake = h.age;
        for (CompoundTag t : h.mobs) if (t.contains("Health")) t.putFloat("Health", Math.max(1F, t.getFloat("Health") - 3F));
        ActNet.near(p.serverLevel(), p.position(), 128, ActNet.msg(ActNet.GLOBE, h.fx, 1, p.getId(), h.mobs.size(), p.position(), Vec3.ZERO));
        Acts.sound(p.serverLevel(), p.position(), ModSounds.GLOBE_SHAKE, 1.2F, 1F);
        return true;
    }

    /** Shift: the piece goes down where you aim, for good. Every cell it fills must be free and yours. */
    private static boolean place(ServerPlayer p, Held h) {
        if (p.serverLevel() != h.level) return Fx.fail(p, "infinity.gauntlet.act.globe.blocked");
        BlockHitResult hit = Aim.block(p, 48);
        if (hit.getType() == HitResult.Type.MISS) return Fx.fail(p, "infinity.extra.no_target");
        BlockPos base = hit.getBlockPos().relative(hit.getDirection());
        BlockPos min = base.offset(-N / 2, 0, -N / 2);
        for (int y = 0; y < N; y++) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            if (h.blocks[idx(x, y, z)].isAir()) continue;
            BlockPos q = min.offset(x, y, z);
            if (!h.level.isLoaded(q) || !Rules.mayEdit(p, q) || !h.level.getBlockState(q).canBeReplaced())
                return Fx.fail(p, "infinity.gauntlet.act.globe.blocked");
        }
        release(p, h, min);
        return true;
    }

    private static void release(ServerPlayer p, Held h, BlockPos dest) {
        h.dest = dest;
        h.releasedAt = h.age;
        ActNet.near(h.level, Vec3.atCenterOf(dest), 128, ActNet.msg(ActNet.GLOBE, h.fx, 2, p.getId(), h.mobs.size(), Vec3.atLowerCornerOf(dest), Vec3.ZERO));
        Acts.sound(h.level, p.position(), ModSounds.GLOBE_GRAB, 1.2F, 0.7F);
    }

    /** Bottom up, so plants and torches find their floor. Cells now taken by something else keep it (nothing is overwritten). */
    private static void write(Held h, BlockPos min) {
        ServerLevel l = h.level;
        for (int y = 0; y < N; y++) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            BlockState s = h.blocks[idx(x, y, z)];
            if (s.isAir()) continue;
            BlockPos q = min.offset(x, y, z);
            if (!l.isLoaded(q)) l.getChunkAt(q); // the piece always comes back, even if its chunk unloaded meanwhile
            if (!l.getBlockState(q).canBeReplaced()) continue;
            l.setBlock(q, s, Block.UPDATE_ALL);
        }
        Vec3 shift = Vec3.atLowerCornerOf(min.subtract(h.min));
        for (CompoundTag t : h.mobs) {
            ListTag pos = t.getList("Pos", 6);
            if (pos.size() == 3) {
                ListTag moved = new ListTag();
                moved.add(net.minecraft.nbt.DoubleTag.valueOf(pos.getDouble(0) + shift.x));
                moved.add(net.minecraft.nbt.DoubleTag.valueOf(pos.getDouble(1) + shift.y));
                moved.add(net.minecraft.nbt.DoubleTag.valueOf(pos.getDouble(2) + shift.z));
                t.put("Pos", moved);
            }
            Entity e = EntityType.loadEntityRecursive(t, l, x -> x);
            if (e != null && !l.tryAddFreshEntityWithPassengers(e)) InfinityStones.LOGGER.warn("[act] a creature from the globe could not come back: {}", e);
        }
        h.mobs.clear();
        h.done = true;
    }

    private static void finish(UUID who, Held h) {
        h.done = true;
        HELD.remove(who, h);
        READY_AT.put(who, h.level.getGameTime() + COOLDOWN);
        ActNet.near(h.level, Vec3.atCenterOf(h.dest != null ? h.dest : h.min), 160, ActNet.msg(ActNet.GLOBE, h.fx, ActNet.STOP, -1, 0, Vec3.ZERO, Vec3.ZERO));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        Held h = HELD.get(e.getEntity().getUUID());
        if (h != null && !h.done) { write(h, h.dest != null ? h.dest : h.min); finish(e.getEntity().getUUID(), h); }
    }

    private Globe() {}
}
