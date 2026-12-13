package com.infinitystones.tensura.gauntlet;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.ability.Relocation;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A player dusted by the Snap spends one minute in the Soulworld, then wakes up where they vanished (user 13/12). */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class SnapReturn {
    public static final long TICKS = 1200;

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        CompoundTag m = Rules.data(p).getCompound(Snap.SNAPPED);
        if (!m.contains("until") || p.server.overworld().getGameTime() < m.getLong("until") || !p.isAlive()) return;
        Rules.data(p).remove(Snap.SNAPPED);
        ServerLevel dest = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(m.getString("dim"))));
        if (dest == null) dest = p.server.overworld();
        Relocation.move(p, dest, new Vec3(m.getDouble("x"), m.getDouble("y"), m.getDouble("z")), 1.0F);
        p.removeEffect(MobEffects.SLOW_FALLING);
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("infinity.gauntlet.snap.back"), false);
    }

    private SnapReturn() {}
}
