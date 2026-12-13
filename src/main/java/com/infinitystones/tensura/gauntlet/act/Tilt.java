package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The sky turns upside down around you: creatures and loose items fall UP, hang there turning, then the world remembers
 * gravity and slams them down. The camera of everyone inside rolls over with it. Shift (own claims only): the top of the
 * ground really tears loose and stays hanging overhead, upside down, as floating islands.
 */
final class Tilt {
    static final int RISE = 24, HOVER = 36, SLAM = RISE + HOVER, END = SLAM + 24;
    static final double R = 20, LIFT = 14;
    private static final int ISLAND = 12, DEPTH = 3, COLUMNS_PER_TICK = 120;

    static boolean press(ServerPlayer p) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position();
        boolean keep = p.isShiftKeyDown();
        List<Entity> bodies = new ArrayList<>(l.getEntities(p, new AABB(c, c).inflate(R), e -> e.position().distanceToSqr(c) <= R * R
                && (e instanceof ItemEntity || (e instanceof LivingEntity le && Rules.isLiving(le) && Rules.canHarm(p, le) && !Rules.isBoss(le)))));
        if (bodies.size() > 200) bodies = bodies.subList(0, 200);
        Map<Entity, Boolean> gravity = new HashMap<>();
        Map<Entity, Double> base = new HashMap<>();
        int[] data = new int[bodies.size() + 1];
        data[0] = keep ? 1 : 0;
        for (int i = 0; i < bodies.size(); i++) {
            Entity e = bodies.get(i);
            data[i + 1] = e.getId();
            base.put(e, e.getY());
            if (!(e instanceof Player)) gravity.put(e, e.isNoGravity());
        }
        int id = ActNet.newId();
        ActNet.near(l, c, 160, ActNet.msg(ActNet.TILT, id, 0, p.getId(), (float) R, c, Vec3.ZERO, data));
        Acts.sound(l, c, ModSounds.TILT_LIFT, 2F, 1F);
        final List<Entity> list = bodies;
        Tasks.add(new Tasks.Task() {
            final List<BlockPos> columns = new ArrayList<>();
            int done;
            @Override public boolean tick(int age) {
                if (age < SLAM) {
                    for (Entity e : list) {
                        if (!e.isAlive() || e.level() != l) continue;
                        double goal = base.get(e) + LIFT * (age < RISE ? ease((age + 1F) / RISE) : 1) + (age >= RISE ? Math.sin((age - RISE) * 0.2 + e.getId()) * 0.4 : 0);
                        Vec3 v = new Vec3(e.getDeltaMovement().x * 0.6, (goal - e.getY()) * 0.35, e.getDeltaMovement().z * 0.6);
                        if (!(e instanceof Player)) e.setNoGravity(true);
                        e.fallDistance = 0;
                        if (e instanceof LivingEntity le) Acts.push(le, v);
                        else { e.setDeltaMovement(v); e.hurtMarked = true; }
                    }
                }
                if (age == RISE && keep) plan(p, l, c, columns);
                if (age >= RISE && done < columns.size()) {
                    int to = Math.min(columns.size(), done + COLUMNS_PER_TICK);
                    for (; done < to; done++) lift(p, l, columns.get(done));
                }
                if (age == SLAM) {
                    restore(gravity);
                    for (Entity e : list) {
                        if (!e.isAlive() || e.level() != l) continue;
                        e.fallDistance = (float) LIFT;
                        Vec3 v = new Vec3(0, -2.4, 0);
                        if (e instanceof LivingEntity le) Acts.push(le, v); else { e.setDeltaMovement(v); e.hurtMarked = true; }
                    }
                    Acts.sound(l, c, ModSounds.TILT_SLAM, 2.5F, 1F);
                }
                return age < END || done < columns.size();
            }
            @Override public void end() { restore(gravity); }
        });
        return true;
    }

    private static float ease(float x) { x = Math.min(1F, Math.max(0F, x)); return x * x * (3 - 2 * x); }

    private static void restore(Map<Entity, Boolean> gravity) {
        for (Map.Entry<Entity, Boolean> g : gravity.entrySet()) if (!g.getKey().isRemoved()) g.getKey().setNoGravity(g.getValue());
        gravity.clear();
    }

    private static void plan(ServerPlayer p, ServerLevel l, Vec3 c, List<BlockPos> out) {
        int cx = (int) Math.floor(c.x), cz = (int) Math.floor(c.z);
        for (int dx = -ISLAND; dx <= ISLAND; dx++) for (int dz = -ISLAND; dz <= ISLAND; dz++) {
            if (dx * dx + dz * dz > ISLAND * ISLAND) continue;
            int x = cx + dx, z = cz + dz;
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            out.add(new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z));
        }
    }

    /** The top DEPTH blocks of a column go up LIFT blocks, upside down (grass under, dirt on top). */
    private static void lift(ServerPlayer p, ServerLevel l, BlockPos top) {
        BlockState[] taken = new BlockState[DEPTH];
        int n = 0;
        for (int k = 0; k < DEPTH; k++) {
            BlockPos q = top.below(k);
            BlockState s = l.getBlockState(q);
            if (!Acts.movable(p, l, q, s)) break;
            taken[n++] = s;
        }
        if (n == 0) return;
        BlockPos dest = top.above((int) LIFT);
        for (int k = 0; k < n; k++) if (!l.getBlockState(dest.above(k)).isAir() || !Rules.mayEdit(p, dest.above(k))) return;
        for (int k = 0; k < n; k++) l.setBlock(top.below(k), Blocks.AIR.defaultBlockState(), 2);
        for (int k = 0; k < n; k++) l.setBlock(dest.above(k), taken[k], 2);
    }

    private Tilt() {}
}
