package com.infinitystones.tensura.skill.ability.ported;

import com.infinitystones.tensura.InfinityStones;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who wears the faint violet "second skin" (punch at its top level). Checked twice a second; sent to the player and everyone tracking them. */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class SecondSkin {
    private static final Set<UUID> ON = ConcurrentHashMap.newKeySet();
    /** Client mirror: entity ids drawn with the second skin. */
    public static final Set<Integer> CLIENT = ConcurrentHashMap.newKeySet();

    public record Flag(int entity, boolean on) implements CustomPacketPayload {
        public static final Type<Flag> TYPE = new Type<>(InfinityStones.id("second_skin"));
        public static final StreamCodec<ByteBuf, Flag> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Flag::entity, ByteBufCodecs.BOOL, Flag::on, Flag::new);
        @Override public Type<Flag> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        boolean now = p.isAlive() && CommandPorts.infinitePunch(p);
        if (now == ON.contains(p.getUUID())) return;
        if (now) ON.add(p.getUUID()); else ON.remove(p.getUUID());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Flag(p.getId(), now));
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer worn && ON.contains(worn.getUUID()) && e.getEntity() instanceof ServerPlayer viewer)
            PacketDistributor.sendToPlayer(viewer, new Flag(worn.getId(), true));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { ON.remove(e.getEntity().getUUID()); }

    /** A respawned or teleported player gets a new entity id on clients: resend. */
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) { ON.remove(e.getEntity().getUUID()); }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { ON.remove(e.getEntity().getUUID()); }

    private SecondSkin() {}
}
