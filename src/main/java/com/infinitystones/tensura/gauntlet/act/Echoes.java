package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import com.infinitystones.tensura.skill.ability.extra.Tasks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Your shadow peels off the ground as six clones, one per stone; every blow you land is repeated by each of them a beat
 * later (30% of it, public caps). 20 s. The clones are drawn by the clients only (EchoFx), the repeats are server hits.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
final class Echoes {
    static final int LIFE = 400, CLONES = 6, FIRST = 5, STEP = 3;
    private static final float SHARE = 0.3F;

    private record Run(int fx, long until) {}
    private static final Map<UUID, Run> ACTIVE = new HashMap<>();
    /** Our own repeat hits must not echo again. */
    private static boolean echoing;

    static boolean press(ServerPlayer p) {
        if (!Acts.ready(p)) return false;
        ServerLevel l = p.serverLevel();
        Run old = ACTIVE.remove(p.getUUID());
        if (old != null) ActNet.near(l, p.position(), 160, ActNet.msg(ActNet.ECHO, old.fx(), ActNet.STOP, p.getId(), 0, Vec3.ZERO, Vec3.ZERO));
        int id = ActNet.newId();
        ACTIVE.put(p.getUUID(), new Run(id, l.getGameTime() + LIFE));
        ActNet.near(l, p.position(), 160, ActNet.msg(ActNet.ECHO, id, 0, p.getId(), LIFE, p.position(), Vec3.ZERO));
        Acts.sound(l, p.position(), ModSounds.ECHO_RISE, 1.2F, 1F);
        return true;
    }

    @SubscribeEvent
    public static void hit(LivingIncomingDamageEvent e) {
        if (echoing || !(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        Run run = ACTIVE.get(p.getUUID());
        if (run == null || p.serverLevel().getGameTime() > run.until()) return;
        LivingEntity target = e.getEntity();
        if (target == p || e.getAmount() < 0.5F || !Rules.canHarm(p, target)) return;
        float share = e.getAmount() * SHARE;
        ServerLevel l = p.serverLevel();
        for (int i = 0; i < CLONES; i++) {
            final int clone = i, delay = FIRST + i * STEP;
            Tasks.add(age -> {
                if (age < delay) return true;
                if (!target.isAlive() || target.level() != l || p.isRemoved()) return false;
                ActNet.near(l, target.position(), 160, ActNet.msg(ActNet.ECHO, run.fx(), 1, p.getId(), 0, target.position(), Vec3.ZERO, clone, target.getId()));
                echoing = true;
                try { Rules.hit(p, target, share, 0F, false, Rules.PUBLIC_BOSS_CAP); }
                finally { echoing = false; }
                if (clone % 2 == 0) Acts.sound(l, target.position(), ModSounds.ECHO_STRIKE, 0.7F, 0.85F + clone * 0.08F);
                return false;
            });
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        Run run = ACTIVE.get(p.getUUID());
        if (run == null) return;
        if (!p.isAlive() || p.serverLevel().getGameTime() > run.until()) {
            ACTIVE.remove(p.getUUID());
            ActNet.near(p.serverLevel(), p.position(), 160, ActNet.msg(ActNet.ECHO, run.fx(), ActNet.STOP, p.getId(), 0, Vec3.ZERO, Vec3.ZERO));
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { ACTIVE.remove(e.getEntity().getUUID()); }

    private Echoes() {}
}
