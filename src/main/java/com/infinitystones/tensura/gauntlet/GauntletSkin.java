package com.infinitystones.tensura.gauntlet;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.client.render.WornGauntlet;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Looks of the Infinity Gauntlet (user 13/12). Visual only: the skin rides on the item (synced, so everyone sees it)
 * and changes the hand, its animations and the look of the stones set in it; a stone taken out is a plain stone again.
 * {@code ready}: on the picker. A look still being validated in the lab is ready only in a dev run (-Dinfinity.dev).
 */
public enum GauntletSkin {
    ORIGINAL("original", true),
    TECH("tech", true),
    CLOUD("cloud", Boolean.getBoolean("infinity.dev")),
    COSMIC("cosmic", Boolean.getBoolean("infinity.dev")),
    CRYSTAL("crystal", Boolean.getBoolean("infinity.dev")),
    FORGE("forge", Boolean.getBoolean("infinity.dev")),
    SPECTRAL("spectral", Boolean.getBoolean("infinity.dev")),
    LIVING("living", Boolean.getBoolean("infinity.dev"));

    public final String id;
    public final boolean ready;

    GauntletSkin(String id, boolean ready) { this.id = id; this.ready = ready; }

    public static GauntletSkin byId(String id) {
        for (GauntletSkin s : values()) if (s.id.equals(id)) return s;
        return ORIGINAL;
    }

    public static GauntletSkin of(ItemStack gauntlet) {
        String id = gauntlet.isEmpty() ? null : gauntlet.get(COMPONENT.get());
        return id == null ? ORIGINAL : byId(id);
    }

    // ---------------------------------------------------------------- component + packet

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, InfinityStones.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> COMPONENT = COMPONENTS.register("gauntlet_skin",
            () -> DataComponentType.<String>builder().persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Client to server: put this skin on the gauntlet the player wears (hand or accessory slot). */
    public record Pick(String skin) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(InfinityStones.id("gauntlet_skin"));
        public static final StreamCodec<ByteBuf, Pick> CODEC = ByteBufCodecs.stringUtf8(32).map(Pick::new, Pick::skin);
        @Override public Type<Pick> type() { return TYPE; }
    }

    @EventBusSubscriber(modid = InfinityStones.MOD_ID)
    public static final class Net {
        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("infinity_skin").playToServer(Pick.TYPE, Pick.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer p)) return;
                GauntletSkin s = byId(msg.skin());
                if (!s.ready) return;
                ItemStack g = WornGauntlet.find(p, true); // the real gauntlet only; the Baby keeps its hologram
                if (g.isEmpty()) return;
                if (s == ORIGINAL) g.remove(COMPONENT.get()); else g.set(COMPONENT.get(), s.id);
            }));
        }
    }
}
