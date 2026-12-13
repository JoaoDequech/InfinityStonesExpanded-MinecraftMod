package com.infinitystones.tensura.shard;

import com.infinitystones.tensura.skill.Stone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Baby Gauntlet (user 11/12): made in the mini gem panel with its own time, holographic like the gems. Holds one mini
 * gem per stone (never a real stone), all lent at once from one slot. Gems of different stones in it resonate (-10%
 * cooldown each, {@link ShardGrants#linked}); a power from another of its gems right after one is free of magicules
 * (echo, {@link ShardGrants#echoes}); with all six it can do a Mini Snap. It lives in the registry like a gem, so it is
 * bound, swept and shattered wherever it is, and its gems fall out when it dies.
 *
 * Sockets: right-click it in an inventory with a mini gem on the cursor (swaps the same stone's gem), or with an empty
 * cursor to take the last one out. Using it in the world does nothing, like the real gauntlet (user 12/12): its powers
 * and the Mini Snap are cast from the wheel.
 */
public final class MiniGauntletItem extends ShardItem {
    public static final int SNAP_COOLDOWN_TICKS = 10 * 60 * 20;
    public static final float SNAP_RADIUS = 10F;
    private static final Map<UUID, Long> SNAP_READY = new HashMap<>();

    public MiniGauntletItem(Properties props) { super(props); }

    @Override public boolean isFoil(ItemStack stack) { return false; } // the hologram draws its own shimmer

    // ---------------------------------------------------------------- sockets

    /** The six sockets (index = stone ordinal), copies. */
    public static NonNullList<ItemStack> gems(ItemStack gauntlet) {
        NonNullList<ItemStack> list = NonNullList.withSize(ShardRules.GAUNTLET, ItemStack.EMPTY);
        gauntlet.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        return list;
    }

    static void setGems(ItemStack gauntlet, List<ItemStack> list) {
        gauntlet.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }

    /** Bit mask of filled sockets (client: drives which gems the model shows). */
    public static int mask(ItemStack gauntlet) {
        int m = 0;
        NonNullList<ItemStack> list = gems(gauntlet);
        for (int i = 0; i < list.size(); i++) if (!list.get(i).isEmpty()) m |= 1 << i;
        return m;
    }

    /** The player may use this shard item: bound to him, or unbound and his own. Works on both sides (synced data). */
    static boolean mine(ItemStack s, Player p) {
        ShardData d = s.get(ShardRegistries.SHARD.get());
        if (d == null) return false;
        return d.boundTo() != null ? d.boundTo().equals(p.getUUID()) : d.creator().equals(p.getUUID());
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack me, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (!mine(me, player)) {
            if (!player.level().isClientSide) player.displayClientMessage(Component.translatable("infinity.shard.baby.not_yours"), true);
            return true;
        }
        NonNullList<ItemStack> list = gems(me);
        if (other.isEmpty()) { // take the last gem out
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i).isEmpty()) continue;
                access.set(list.get(i));
                list.set(i, ItemStack.EMPTY);
                setGems(me, list);
                player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 0.8F);
                return true;
            }
            return false;
        }
        if (!ShardSweep.isGem(other)) return false;
        ShardData d = other.get(ShardRegistries.SHARD.get());
        if (d == null || d.stone() < 0 || d.stone() >= ShardRules.GAUNTLET || !mine(other, player)) {
            if (!player.level().isClientSide) player.displayClientMessage(Component.translatable("infinity.shard.baby.gem_not_yours"), true);
            return true;
        }
        ItemStack old = list.get(d.stone());
        list.set(d.stone(), other.copy());
        setGems(me, list);
        access.set(old);
        player.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.4F + d.stone() * 0.08F);
        player.playSound(SoundEvents.BEACON_POWER_SELECT, 0.25F, 2.0F);
        return true;
    }

    /** When the gauntlet dies: its live gems drop where it was (they keep their own time). */
    static void release(ItemStack gauntlet, ServerLevel level, Vec3 pos) {
        for (ItemStack gem : gems(gauntlet)) {
            if (gem.isEmpty() || ShardSweep.dead(gem)) continue;
            ItemEntity e = new ItemEntity(level, pos.x, pos.y, pos.z, gem.copy());
            e.setDeltaMovement(level.random.nextGaussian() * 0.12, 0.25, level.random.nextGaussian() * 0.12);
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
        gauntlet.remove(DataComponents.CONTAINER);
    }

    // ---------------------------------------------------------------- wheel panel

    public static final int SOCKET = 0, UNSOCKET = 1, ALL_IN = 2, ALL_OUT = 3, SNAP = 4, DEEP_ON = 5, DEEP_OFF = 6;

    /** The Baby Gauntlet the player carries (hands, accessory slots, then inventory), or EMPTY. */
    public static ItemStack carried(Player p) {
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) if (s.getItem() instanceof MiniGauntletItem) return s;
        ItemStack[] found = {ItemStack.EMPTY};
        com.infinitystones.tensura.skill.CuriosCompat.forEach(p, s -> { if (found[0].isEmpty() && s.getItem() instanceof MiniGauntletItem) found[0] = s; });
        if (!found[0].isEmpty()) return found[0];
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof MiniGauntletItem) return s;
        return ItemStack.EMPTY;
    }

    /** Inventory slot of a loose mini gem of this stone the player may socket, or -1. Both sides. */
    public static int looseSlot(Player p, int stone) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!ShardSweep.isGem(s) || !mine(s, p)) continue;
            ShardData d = s.get(ShardRegistries.SHARD.get());
            if (d != null && d.stone() == stone) return i;
        }
        return -1;
    }

    /** Server side of the panel: moves gems between the inventory and the carried Baby Gauntlet. */
    static void panel(ServerPlayer p, int action, int stone) {
        ItemStack g = carried(p);
        if (g.isEmpty()) return;
        if (!mine(g, p)) { p.displayClientMessage(Component.translatable("infinity.shard.baby.not_yours"), true); return; }
        if (action == SNAP) { snap(p, g); return; }
        if (action == DEEP_ON || action == DEEP_OFF) {
            if (!ShardRules.deepBaby(p)) return;
            ShardData gd = g.get(ShardRegistries.SHARD.get());
            ShardRegistry reg = ShardRegistry.get();
            ShardRegistry.Shard sh = gd == null ? null : ShardRegistry.live(gd.id());
            if (sh == null || reg == null) return;
            sh.deep = action == DEEP_ON;
            reg.setDirty();
            ShardNet.syncWheel(p, true);
            ShardNet.sendList(p);
            return;
        }
        NonNullList<ItemStack> list = gems(g);
        var inv = p.getInventory();
        boolean changed = false;
        for (int s = 0; s < ShardRules.GAUNTLET; s++) {
            if ((action == SOCKET || action == UNSOCKET) && s != stone) continue;
            boolean in = action == SOCKET || action == ALL_IN;
            if (in && list.get(s).isEmpty()) {
                int slot = looseSlot(p, s);
                if (slot < 0) continue;
                list.set(s, inv.getItem(slot).copy());
                inv.setItem(slot, ItemStack.EMPTY);
                changed = true;
            } else if (!in && !list.get(s).isEmpty()) {
                if (!inv.add(list.get(s).copy())) p.drop(list.get(s).copy(), false);
                list.set(s, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (!changed) return;
        setGems(g, list);
        p.inventoryMenu.broadcastChanges();
        boolean in = action == SOCKET || action == ALL_IN;
        p.serverLevel().playSound(null, p.getX(), p.getY() + 1, p.getZ(), in ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, in ? 1.5F : 0.9F);
        ShardNet.syncWheel(p, true);
    }

    // ---------------------------------------------------------------- use: nothing (like the real gauntlet); Mini Snap from the panel

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /** Mini Snap, asked from the Baby Gauntlet panel: needs the gauntlet worn (a hand or an accessory slot) with six live gems. */
    static void snap(ServerPlayer sp, ItemStack me) {
        boolean worn = sp.getMainHandItem() == me || sp.getOffhandItem() == me;
        if (!worn) { boolean[] f = {false}; com.infinitystones.tensura.skill.CuriosCompat.forEach(sp, s -> { if (s == me) f[0] = true; }); worn = f[0]; }
        if (!worn) { sp.displayClientMessage(Component.translatable("infinity.shard.baby.snap_wear"), true); return; }
        int live = 0;
        for (ItemStack g : gems(me)) if (!g.isEmpty() && !ShardSweep.dead(g)) live++;
        if (live < ShardRules.GAUNTLET) { sp.displayClientMessage(Component.translatable("infinity.shard.baby.snap_need", live), true); return; }
        long now = sp.serverLevel().getGameTime();
        long ready = SNAP_READY.getOrDefault(sp.getUUID(), 0L);
        if (now < ready) {
            sp.displayClientMessage(Component.translatable("infinity.shard.cooldown", (ready - now + 19) / 20).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!payMagicule(sp)) return;
        SNAP_READY.put(sp.getUUID(), now + SNAP_COOLDOWN_TICKS);
        miniSnap(sp);
    }

    /** With Tensura: a quarter of the max magicules. Without it: free (the long cooldown is the price). */
    private static boolean payMagicule(ServerPlayer p) {
        if (!com.infinitystones.tensura.compat.TensuraCompat.isLoaded()) return true;
        try {
            double[] m = com.infinitystones.tensura.compat.tensura.TensuraBridge.magicule(p);
            if (m == null) return true;
            double cost = Math.max(100, m[1] * 0.25);
            if (com.infinitystones.tensura.compat.tensura.TensuraBridge.spendMagicule(p, cost)) return true;
            p.displayClientMessage(Component.translatable("infinity.shard.no_magicule", (int) Math.ceil(cost)).withStyle(ChatFormatting.GRAY), true);
            return false;
        } catch (LinkageError e) { return true; }
    }

    /**
     * The Mini Snap: a weakened snap. Mobs within 10 blocks take 30% of their max health and are thrown back; players,
     * the caster's own pets and bosses are never touched. Six rings of the stones' colours roll out from the hand.
     */
    static void miniSnap(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 1.2, 0);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4F, 0.6F);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.8F);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 0.7F, 1.3F);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F, 2.0F);
        Stone[] st = Stone.values();
        for (int i = 0; i < st.length; i++) {
            int rgb = st[i].color() & 0xFFFFFF;
            var dust = new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 1.6F);
            float r = 1.5F + i * 1.6F;
            for (int k = 0; k < 36; k++) {
                double a = k * Math.PI * 2 / 36 + i * 0.3;
                l.sendParticles(dust, c.x + Math.cos(a) * r, c.y - 0.6 + i * 0.05, c.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0);
            }
        }
        l.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 40, 0.3, 0.3, 0.3, 0.35);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(SNAP_RADIUS), e -> e != p && e.isAlive())) {
            if (e instanceof Player) continue;                                                                // never players
            if (e instanceof TamableAnimal t && p.getUUID().equals(t.getOwnerUUID())) continue;               // nor his pets
            if (e.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)) continue;             // nor bosses
            if (e.distanceToSqr(p) > SNAP_RADIUS * SNAP_RADIUS) continue;
            e.hurt(p.damageSources().indirectMagic(p, p), e.getMaxHealth() * 0.3F);
            Vec3 push = e.position().subtract(p.position()).normalize().scale(1.1);
            e.push(push.x, 0.45, push.z);
            e.hurtMarked = true;
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 8, 0.2, 0.3, 0.2, 0.1);
        }
        p.displayClientMessage(Component.translatable("infinity.shard.baby.snapped").withStyle(ChatFormatting.AQUA), true);
        // everyone around sees the arm rise and the fingers snap, like the real gauntlet
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new ShardNet.FxMsg(ShardNet.FX_SNAP, p.getId(), 0));
    }

    public static void forget(UUID id) { SNAP_READY.remove(id); }

    // ---------------------------------------------------------------- tooltip

    @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        NonNullList<ItemStack> list = gems(stack);
        Stone[] st = Stone.values();
        for (int i = 0; i < list.size(); i++) {
            Stone s = st[i];
            boolean set = !list.get(i).isEmpty();
            tip.add(Component.literal(set ? " ◆ " : " ◇ ").withStyle(x -> x.withColor(set ? s.color() & 0xFFFFFF : 0x555566))
                    .append(Component.translatable("infinity.skill." + s.key + "_stone").withStyle(set ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY)));
        }
        tip.add(Component.translatable("infinity.shard.baby.tip").withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.translatable("infinity.shard.baby.combo.desc").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, ctx, tip, flag);
    }
}
