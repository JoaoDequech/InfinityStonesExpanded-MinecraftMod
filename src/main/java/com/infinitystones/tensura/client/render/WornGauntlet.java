package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.registry.ModItems;
import com.infinitystones.tensura.shard.MiniGauntletItem;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Which gauntlet is drawn on a player's arm: a real Infinity Gauntlet first (main hand, off hand, accessory slot), else a
 * Baby Gauntlet in the same places (user 11/12: the Baby Gauntlet is worn, posed and animated exactly like the real one,
 * only holographic). Main hand → main arm; off hand or accessory → the other arm.
 */
public final class WornGauntlet {
    public static boolean isReal(ItemStack s) { return !s.isEmpty() && s.is(ModItems.INFINITY_GAUNTLET.get()); }

    public static boolean isBaby(ItemStack s) { return !s.isEmpty() && s.getItem() instanceof MiniGauntletItem; }

    public static boolean isAny(ItemStack s) { return isReal(s) || isBaby(s); }

    /** The worn gauntlet stack, or EMPTY. */
    public static ItemStack worn(Player p) {
        ItemStack s = find(p, true);
        return s.isEmpty() ? find(p, false) : s;
    }

    private static ItemStack find(Player p, boolean real) {
        if (real ? isReal(p.getMainHandItem()) : isBaby(p.getMainHandItem())) return p.getMainHandItem();
        if (real ? isReal(p.getOffhandItem()) : isBaby(p.getOffhandItem())) return p.getOffhandItem();
        ItemStack[] out = {ItemStack.EMPTY};
        com.infinitystones.tensura.skill.CuriosCompat.forEach(p, s -> { if (out[0].isEmpty() && (real ? isReal(s) : isBaby(s))) out[0] = s; });
        return out[0];
    }

    /** The arm it is on (only meaningful when {@link #worn} is not empty). */
    public static HumanoidArm arm(Player p, ItemStack worn) {
        return worn == p.getMainHandItem() ? p.getMainArm() : p.getMainArm().getOpposite();
    }

    /** The arm that casts: the worn gauntlet's (real or Baby), else the main arm. */
    public static HumanoidArm castArm(Player p) {
        ItemStack w = worn(p);
        return w.isEmpty() ? p.getMainArm() : arm(p, w);
    }

    private WornGauntlet() {}
}
