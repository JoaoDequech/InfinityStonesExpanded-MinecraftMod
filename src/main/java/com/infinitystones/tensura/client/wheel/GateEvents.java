package com.infinitystones.tensura.client.wheel;

import com.infinitystones.tensura.InfinityStones;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Hooks the gate tick into the server loop and cleans up on player logout and server stop.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class GateEvents {

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post e) {
        // Pass any overworld-level reference so GateService can read game time
        var server = e.getServer();
        if (server == null) return;
        var level = server.overworld();
        if (level != null) GateService.tick(level);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        GateService.cleanupPlayer(e.getEntity().getUUID());
        GateScenes.forgetViewer(e.getEntity().getUUID()); // their client dropped every far-side view
    }

    /** Fix #5: clear all static state holding ServerLevel references on server stop. */
    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent e) {
        GateService.cleanupAll();
    }

    private GateEvents() {}
}