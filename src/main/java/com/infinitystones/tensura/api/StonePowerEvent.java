package com.infinitystones.tensura.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) right before a player's stone power runs from the power wheel.
 * Cancel it to refuse the cast, e.g. inside a protected area; the player gets the usual "can't use that here" message.
 */
public class StonePowerEvent extends Event implements ICancellableEvent {
    private final ServerPlayer player;
    private final String stone, power;

    public StonePowerEvent(ServerPlayer player, String stone, String power) {
        this.player = player;
        this.stone = stone;
        this.power = power;
    }

    public ServerPlayer getPlayer() { return player; }
    /** Stone key: power, space, reality, soul, mind or time. */
    public String getStone() { return stone; }
    /** Power id, as listed by {@link InfinityStonesApi#powers}. */
    public String getPower() { return power; }
}
