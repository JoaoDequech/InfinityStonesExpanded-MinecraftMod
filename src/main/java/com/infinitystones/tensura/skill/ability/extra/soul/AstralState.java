package com.infinitystones.tensura.skill.ability.extra.soul;

import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is out of their body right now, readable on both sides (the movement mixin runs on client and server). */
public final class AstralState {
    static final Set<UUID> SERVER = ConcurrentHashMap.newKeySet();
    /** Filled by the client effect (entity ids of astral players it knows about). */
    public static final Set<Integer> CLIENT = ConcurrentHashMap.newKeySet();

    public static boolean is(Player p) { return p.level().isClientSide ? CLIENT.contains(p.getId()) : SERVER.contains(p.getUUID()); }

    private AstralState() {}
}
