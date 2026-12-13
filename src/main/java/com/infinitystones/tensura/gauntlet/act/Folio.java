package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground around you turns out to be pages: they peel up one after another and flip over like a book, the world is
 * blank paper for a moment, then they flip back. Whatever was standing there comes out flat as a paper cut-out for 10 s
 * (slow, weak, can barely hit). Shift (own claims only): the paper stays, a ruled sheet with a red margin.
 */
final class Folio {
    static final int PAGES = 16, STAGGER = 2, FLIP = 12, SLAP = 4 + PAGES * STAGGER + FLIP, BACK = 78, END = BACK + PAGES * STAGGER + FLIP + 8;
    static final double R = 12;
    static final int FLAT_TICKS = 200, PER_TICK = 160;

    static boolean press(ServerPlayer p) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position();
        boolean keep = p.isShiftKeyDown();
        int id = ActNet.newId();
        ActNet.near(l, c, 128, ActNet.msg(ActNet.FOLIO, id, 0, p.getId(), (float) R, c, Vec3.ZERO, keep ? 1 : 0));
        Acts.sound(l, c, ModSounds.FOLIO_FLIP, 1.6F, 1F);
        Tasks.add(new Tasks.Task() {
            final List<BlockPos> sheet = new ArrayList<>();
            int done;
            @Override public boolean tick(int age) {
                if (age == SLAP) {
                    List<LivingEntity> hit = Acts.victims(p, c.add(0, 1, 0), R, false);
                    int[] ids = new int[hit.size()];
                    for (int i = 0; i < ids.length; i++) {
                        LivingEntity e = hit.get(i);
                        ids[i] = e.getId();
                        Rules.hit(p, e, 8F, 0.06F, false, Rules.PUBLIC_BOSS_CAP);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FLAT_TICKS, 2, false, true));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, FLAT_TICKS, 2, false, true));
                    }
                    if (ids.length > 0) ActNet.near(l, c, 128, ActNet.msg(ActNet.WARP, 0, 1 /* BodyWarp.FLAT */, p.getId(), FLAT_TICKS, c, Vec3.ZERO, ids));
                    if (keep) plan(p, l, c, sheet);
                }
                if (age == BACK) Acts.sound(l, c, ModSounds.FOLIO_FLIP, 1.4F, 0.8F);
                if (age > SLAP && done < sheet.size()) {
                    int to = Math.min(sheet.size(), done + PER_TICK);
                    for (; done < to; done++) write(l, sheet.get(done), c);
                }
                return age < END || done < sheet.size();
            }
        });
        return true;
    }

    private static void plan(ServerPlayer p, ServerLevel l, Vec3 c, List<BlockPos> out) {
        int cx = (int) Math.floor(c.x), cz = (int) Math.floor(c.z), r = (int) R;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz > r * r) continue;
            int x = cx + dx, z = cz + dz;
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos q = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockState s = l.getBlockState(q);
            if (s.isSolidRender(l, q) && Acts.movable(p, l, q, s)) out.add(q);
        }
    }

    /** Ruled paper: white sheet, pale blue lines every third row, a red margin. */
    private static void write(ServerLevel l, BlockPos q, Vec3 c) {
        int lx = q.getX() - (int) Math.floor(c.x - R), lz = q.getZ() - (int) Math.floor(c.z);
        BlockState s = lx == 3 ? Blocks.RED_WOOL.defaultBlockState()
                : Math.floorMod(lz, 3) == 0 ? Blocks.LIGHT_BLUE_WOOL.defaultBlockState() : Blocks.WHITE_WOOL.defaultBlockState();
        l.setBlock(q, s, 2);
    }

    private Folio() {}
}
