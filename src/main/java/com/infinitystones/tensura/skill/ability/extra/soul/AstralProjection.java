package com.infinitystones.tensura.skill.ability.extra.soul;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.infinitystones.tensura.registry.ModSounds;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.ability.Relocation;
import com.infinitystones.tensura.skill.ability.extra.Ability;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Astral Projection (Soul, toggle; user 13/12, reference: a glowing golden astral body tethered to the real one).
 * On: the soul leaves the body. The body stays standing where you were (drawn on every client), you fly as a golden
 * see-through astral form, bound to it by a curved cord of light. No time limit. Off (or the stone dropped, logout,
 * death, server stop): the soul snaps back into the body.
 * The astral form passes through walls (user 13/12, public), cannot hurt, be hurt, break, place, use or pick up anything,
 * is ignored by mobs and cannot go farther than {@link #REACH} blocks from the body. Hitting the body yanks the soul back.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class AstralProjection implements Ability {
    public static final AstralProjection INSTANCE = new AstralProjection();
    public static final double REACH = 96;
    private static final String TAG = "infinity_astral";

    private record State(int fx, ResourceKey<net.minecraft.world.level.Level> dim, Vec3 body, float yaw, boolean mayfly, boolean flying, UUID hitbox) {}
    private static final String BODY_TAG = "infinity_astral_body";
    private static final Map<UUID, State> LIVE = new HashMap<>();

    @Override public Stone stone() { return Stone.SOUL; }

    public static boolean isAstral(Player p) { return LIVE.containsKey(p.getUUID()); }

    @Override
    public void start(ServerPlayer p) {
        if (LIVE.containsKey(p.getUUID())) return;
        // the body's hitbox: a vanilla interaction entity, so anyone striking the empty body pulls the soul back
        net.minecraft.world.entity.Interaction box = net.minecraft.world.entity.EntityType.INTERACTION.create(p.serverLevel());
        UUID hit = null;
        if (box != null) {
            CompoundTag bt = new CompoundTag(); bt.putFloat("width", 0.7F); bt.putFloat("height", 1.9F); bt.putBoolean("response", true);
            box.load(box.saveWithoutId(new CompoundTag()).merge(bt));
            box.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
            box.addTag(BODY_TAG);
            box.getPersistentData().putUUID("owner", p.getUUID());
            hit = box.getUUID();
        }
        State s = new State(ActNet.newId(), p.level().dimension(), p.position(), p.getYRot(), p.getAbilities().mayfly, p.getAbilities().flying, hit);
        LIVE.put(p.getUUID(), s); // before the hitbox spawns: the orphan check reads it
        if (box != null) p.serverLevel().addFreshEntity(box);
        AstralState.SERVER.add(p.getUUID());
        // remembered on the player too: a crash or kill -9 must still put the soul back in its body on the next login
        CompoundTag t = new CompoundTag();
        t.putString("dim", s.dim.location().toString());
        t.putDouble("x", s.body.x); t.putDouble("y", s.body.y); t.putDouble("z", s.body.z);
        t.putBoolean("mayfly", s.mayfly);
        Rules.data(p).put(TAG, t);
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.setDeltaMovement(0, 0.35, 0); // the soul lifts out of the body
        p.hurtMarked = true;
        send(p, s, 0);
        p.serverLevel().playSound(null, p.getX(), p.getY() + 1, p.getZ(), ModSounds.ECHO_RISE.get(), SoundSource.PLAYERS, 0.9F, 1.25F);
    }

    @Override
    public void tick(ServerPlayer p) {
        State s = LIVE.get(p.getUUID());
        if (s == null) return;
        if (p.level().dimension() != s.dim) { back(p); return; }
        if (!p.getAbilities().flying || !p.getAbilities().mayfly) { p.getAbilities().mayfly = true; p.getAbilities().flying = true; p.onUpdateAbilities(); }
        Vec3 d = p.position().subtract(s.body);
        if (d.length() > REACH) { // the cord is taut: pulled back to its end
            Vec3 at = s.body.add(d.normalize().scale(REACH - 1));
            p.teleportTo(at.x, at.y, at.z);
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
        }
        p.fallDistance = 0;
        if (p.tickCount % 40 == 0) send(p, s, 0); // players arriving later still see the body and the cord
    }

    @Override
    public void stop(ServerPlayer p) { back(p); }

    private static void back(ServerPlayer p) {
        State s = LIVE.remove(p.getUUID());
        AstralState.SERVER.remove(p.getUUID());
        Rules.data(p).remove(TAG);
        if (s == null) return;
        ServerLevel l = p.server.getLevel(s.dim);
        if (l == null) l = p.server.overworld();
        if (s.hitbox != null && l.getEntity(s.hitbox) != null) l.getEntity(s.hitbox).discard();
        ActNet.near(p.serverLevel(), p.position(), 160, ActNet.msg(ActNet.ASTRAL, s.fx, ActNet.STOP, p.getId(), 0, p.position(), s.body));
        if (l == p.serverLevel()) { p.teleportTo(s.body.x, s.body.y, s.body.z); p.setYRot(s.yaw); }
        else Relocation.move(p, l, s.body, p.getXRot());
        restoreFlight(p, s.mayfly, s.flying);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        l.playSound(null, s.body.x, s.body.y + 1, s.body.z, ModSounds.ECHO_STRIKE.get(), SoundSource.PLAYERS, 0.9F, 1.4F);
    }

    private static void restoreFlight(ServerPlayer p, boolean mayfly, boolean flying) {
        boolean allowed = mayfly || p.isCreative() || p.isSpectator();
        p.getAbilities().mayfly = allowed;
        p.getAbilities().flying = allowed && flying;
        p.onUpdateAbilities();
    }

    private static void send(ServerPlayer p, State s, int stage) {
        ActNet.near(p.serverLevel(), s.body, 160, ActNet.msg(ActNet.ASTRAL, s.fx, stage, p.getId(), s.yaw, s.body, Vec3.ZERO));
    }

    // ------------------------------------------------------------------ the astral form touches nothing

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hurt(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof Player p && isAstral(p)) { e.setCanceled(true); return; }
        if (e.getSource().getEntity() instanceof Player p && isAstral(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent e) {
        if (isAstral(e.getEntity())) { e.setCanceled(true); return; }
        if (e.getTarget().getTags().contains(BODY_TAG) && e.getTarget().getPersistentData().hasUUID("owner")
                && e.getEntity().getServer() != null
                && e.getEntity().getServer().getPlayerList().getPlayer(e.getTarget().getPersistentData().getUUID("owner")) instanceof ServerPlayer o) {
            e.setCanceled(true);
            o.displayClientMessage(net.minecraft.network.chat.Component.translatable("infinity.extra.soul.astral_struck"), true);
            back(o);
        }
    }

    /** A body hitbox left behind by a crash: nobody is out of it any more. */
    @SubscribeEvent
    public static void orphan(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !e.getEntity().getTags().contains(BODY_TAG)) return;
        var d = e.getEntity().getPersistentData();
        if (!d.hasUUID("owner") || !LIVE.containsKey(d.getUUID("owner")) || !e.getEntity().getUUID().equals(LIVE.get(d.getUUID("owner")).hitbox)) e.setCanceled(true);
    }
    @SubscribeEvent public static void breakBlock(BlockEvent.BreakEvent e) { if (isAstral(e.getPlayer())) e.setCanceled(true); }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent e) { if (e.getEntity() instanceof Player p && isAstral(p)) e.setCanceled(true); }
    @SubscribeEvent public static void useBlock(PlayerInteractEvent.RightClickBlock e) { if (isAstral(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void useItem(PlayerInteractEvent.RightClickItem e) { if (isAstral(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void useEntity(PlayerInteractEvent.EntityInteract e) { if (isAstral(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void leftBlock(PlayerInteractEvent.LeftClickBlock e) { if (isAstral(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void pickup(ItemEntityPickupEvent.Pre e) { if (isAstral(e.getPlayer())) e.setCanPickup(TriState.FALSE); }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof Player p && isAstral(p)) e.setCanceled(true);
    }

    /** A crash left the soul out: put it back on login. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag t = Rules.data(p).getCompound(TAG);
        if (t.isEmpty() || LIVE.containsKey(p.getUUID())) return;
        Rules.data(p).remove(TAG);
        ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (l == null) l = p.server.overworld();
        Relocation.move(p, l, new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), p.getXRot());
        restoreFlight(p, t.getBoolean("mayfly"), false);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) back(p); }

    @SubscribeEvent
    public static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) { if (e.getEntity() instanceof ServerPlayer p && LIVE.containsKey(p.getUUID())) back(p); }

    @SubscribeEvent
    public static void serverStop(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) back(p);
    }

    private AstralProjection() {}
}
