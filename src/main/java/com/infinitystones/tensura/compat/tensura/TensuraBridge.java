package com.infinitystones.tensura.compat.tensura;

import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneData;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Everything that talks to Tensura / ManasCore lives in this package and is only touched when those mods are loaded.
 */
public final class TensuraBridge {
    private static final String OLD_BOUGHT = "infinity_bought";

    /** Copies progress saved by older versions (inside the Tensura skill) into {@link StoneData}. Safe to run every login. */
    public static void migrate(ServerPlayer p) {
        var skills = SkillAPI.getSkillsFrom(p);
        for (Stone s : Stone.values()) {
            Optional<ManasSkillInstance> inst = skills.getSkill(s.skillId());
            if (inst.isEmpty()) continue;
            StoneData.learn(p, s);
            CompoundTag tag = inst.get().getTag();
            if (tag == null || !tag.contains(OLD_BOUGHT, Tag.TAG_LIST)) continue;
            Set<String> merged = new HashSet<>(StoneData.bought(p, s));
            ListTag list = tag.getList(OLD_BOUGHT, Tag.TAG_STRING);
            int before = merged.size();
            for (int i = 0; i < list.size(); i++) merged.add(list.getString(i));
            if (merged.size() != before) StoneData.setBought(p, s, merged);
        }
    }

    /** Also lists the immortality switch in Tensura's Skills menu. */
    public static void learnImmortality(ServerPlayer p) { SkillAPI.getSkillsFrom(p).learnSkill(InfinitySkills.IMMORTALITY.get()); }

    public static net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> magicType() {
        return io.github.manasmods.tensura.damage.TensuraDamageTypes.MAGIC_GENERIC;
    }

    /** Hidden powers: Tensura's resistances, nullification and barriers do not reduce the hit. */
    public static void bypass(net.minecraft.world.damagesource.DamageSource s) {
        var t = (io.github.manasmods.tensura.damage.TensuraDamageSource) s;
        t.tensura$setResistanceBypassLevel(2F);
        t.tensura$setBarrierBypassLevel(1F);
    }

    /** Takes a fraction of the entity's magicules; returns what was taken. */
    public static double drainMagicule(net.minecraft.world.entity.LivingEntity e, double frac) {
        var ex = io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(e);
        if (ex == null) return 0;
        double got = Math.max(0, ex.getMagicule()) * frac;
        ex.setMagicule(ex.getMagicule() - got);
        return got;
    }

    /** Gives up to {@code amount} magicules (capped by the entity's maximum); returns what was given. */
    public static double giveMagicule(net.minecraft.world.entity.LivingEntity e, double amount) {
        var ex = io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(e);
        if (ex == null) return 0;
        double cap = Double.MAX_VALUE;
        var inst = e.getAttribute(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_MAGICULE);
        if (inst != null) cap = inst.getValue();
        double give = Math.min(amount, Math.max(0, cap - ex.getMagicule()));
        ex.setMagicule(ex.getMagicule() + give);
        return give;
    }

    /** Current and maximum magicules, or null when the entity has none. */
    public static double[] magicule(net.minecraft.world.entity.LivingEntity e) {
        var ex = io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(e);
        if (ex == null) return null;
        var inst = e.getAttribute(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_MAGICULE);
        return new double[]{ex.getMagicule(), inst == null ? ex.getMagicule() : inst.getValue()};
    }

    /** Takes exactly {@code amount} magicules if the entity has them; false (nothing taken) otherwise. */
    public static boolean spendMagicule(net.minecraft.world.entity.LivingEntity e, double amount) {
        var ex = io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(e);
        if (ex == null || ex.getMagicule() < amount) return false;
        ex.setMagicule(ex.getMagicule() - amount);
        return true;
    }

    private TensuraBridge() {}
}
