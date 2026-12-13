package com.infinitystones.tensura.gauntlet.act;

import com.infinitystones.tensura.InfinityStones;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.concurrent.atomic.AtomicInteger;

/** One payload for the complete-gauntlet acts: the server sends a start (and a few stage changes); the client animates the rest. */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ActNet {
    public static final int CLAP = 0, ECHO = 1, SEAM = 2, TILT = 3, FOLIO = 4, THREAD = 5, GLOBE = 6, WARP = 7, ASTRAL = 8;
    /** Stage sent to drop an effect early. */
    public static final int STOP = -1;
    private static final int MAX_DATA = 8192;

    private static final AtomicInteger IDS = new AtomicInteger(1);
    public static int newId() { return IDS.getAndIncrement(); }

    /**
     * @param kind  which act
     * @param id    effect instance
     * @param stage 0 = start, others act-specific, {@link #STOP}
     * @param owner entity id of the caster
     * @param f     act-specific (radius, duration...)
     * @param data  act-specific list (entity ids, block state ids...)
     */
    public record Msg(int kind, int id, int stage, int owner, float f, double x, double y, double z, double dx, double dy, double dz,
                      int[] data) implements CustomPacketPayload {
        public static final Type<Msg> TYPE = new Type<>(InfinityStones.id("gauntlet_act_fx"));
        public static final StreamCodec<ByteBuf, Msg> CODEC = StreamCodec.of((buf, m) -> {
            buf.writeByte(m.kind); buf.writeInt(m.id); buf.writeByte(m.stage); buf.writeInt(m.owner); buf.writeFloat(m.f);
            buf.writeDouble(m.x); buf.writeDouble(m.y); buf.writeDouble(m.z);
            buf.writeDouble(m.dx); buf.writeDouble(m.dy); buf.writeDouble(m.dz);
            int n = Math.min(m.data.length, MAX_DATA);
            buf.writeShort(n);
            for (int i = 0; i < n; i++) buf.writeInt(m.data[i]);
        }, buf -> {
            int kind = buf.readByte(), id = buf.readInt(), stage = buf.readByte(), owner = buf.readInt();
            float f = buf.readFloat();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble(), dx = buf.readDouble(), dy = buf.readDouble(), dz = buf.readDouble();
            int n = Math.min(buf.readUnsignedShort(), MAX_DATA);
            int[] d = new int[n];
            for (int i = 0; i < n; i++) d[i] = buf.readInt();
            return new Msg(kind, id, stage, owner, f, x, y, z, dx, dy, dz, d);
        });
        @Override public Type<Msg> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Msg.TYPE, Msg.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> ActBridge.accept(msg)));
    }

    public static Msg msg(int kind, int id, int stage, int owner, float f, Vec3 a, Vec3 b, int... data) {
        return new Msg(kind, id, stage, owner, f, a.x, a.y, a.z, b.x, b.y, b.z, data);
    }

    /** To every player of the level within range (horizontal) of c. */
    public static void near(ServerLevel l, Vec3 c, double range, Msg m) {
        for (ServerPlayer sp : l.players()) {
            double dx = sp.getX() - c.x, dz = sp.getZ() - c.z;
            if (dx * dx + dz * dz <= range * range) PacketDistributor.sendToPlayer(sp, m);
        }
    }

    private ActNet() {}
}
