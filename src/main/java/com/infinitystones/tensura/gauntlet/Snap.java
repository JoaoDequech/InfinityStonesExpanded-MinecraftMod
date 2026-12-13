package com.infinitystones.tensura.gauntlet;

import com.infinitystones.tensura.skill.ability.Relocation;
import com.infinitystones.tensura.skill.ability.extra.Effects;
import com.infinitystones.tensura.skill.ability.extra.Fx;
import com.infinitystones.tensura.skill.ability.extra.RealityPets;
import com.infinitystones.tensura.skill.ability.extra.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * The Snap and its aftermath (original gauntlet powers, rebuilt in Java):
 * <ul>
 *   <li><b>Snap</b> — half of every living creature in every loaded dimension turns to dust over ~5 s and is sent away
 *       (kept in the {@link SnapArchive}). Never touched: you, your allies, pets / tamed animals / pact creatures of
 *       ANY player, name-tagged creatures, the Ender Dragon and bosses. Other players are included only when the server
 *       allows PvP, and like the original they are sent to the Soulworld, not killed.</li>
 *   <li><b>Kill All Hostile</b> — the same dust, for every hostile monster.</li>
 *   <li><b>Bring Back</b> — left: everything you snapped reappears around you (players too); right: each one returns to
 *       the exact place it vanished from (if that area is loaded; the rest wait for the next call).</li>
 * </ul>
 */
public final class Snap {
    static final ResourceKey<Level> SOULWORLD = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("infinity:soulworld"));
    static final String SNAPPED = "infinity_snapped";

    public static boolean snap(ServerPlayer p) {
        if (!GauntletPowers.snapReady(p)) return false;
        List<Entity> victims = new ArrayList<>();
        for (ServerLevel l : p.server.getAllLevels()) {
            for (Entity e : l.getAllEntities()) {
                if (!(e instanceof LivingEntity) || !snappable(p, e)) continue;
                if (l.random.nextBoolean()) victims.add(e);
            }
        }
        start(p, victims, "infinity.gauntlet.snap.done");
        return true;
    }

    public static boolean purge(ServerPlayer p) {
        if (!GauntletPowers.snapReady(p)) return false;
        List<Entity> victims = new ArrayList<>();
        for (ServerLevel l : p.server.getAllLevels())
            for (Entity e : l.getAllEntities()) if (e instanceof Enemy && !(e instanceof Player) && snappable(p, e)) victims.add(e);
        start(p, victims, "infinity.gauntlet.purge.done");
        return true;
    }

    static boolean snappable(ServerPlayer caster, Entity e) {
        if (e == caster || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand || Rules.isBoss(e)) return false;
        if (e instanceof Player pl) return !pl.isCreative(); // every player, allies too: the trip is 1 min, not damage (user 13/12)
        if (Rules.isAlly(caster, e) || e.hasCustomName()) return false;
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) return false;
        if (RealityPets.ownerOf(e) != null || e.getPersistentData().hasUUID("infinity_pact_owner")) return false;
        for (Entity pass : e.getPassengers()) if (pass instanceof Player) return false;
        return true;
    }

    private static void start(ServerPlayer p, List<Entity> victims, String doneKey) {
        ServerLevel l = p.serverLevel();
        Vec3 at = p.position().add(0, 1, 0);
        // the release: a white wave of all six stones rolls out from the caster (no damage, no block touched)
        com.infinitystones.tensura.skill.ability.extra.fx.FxNet.flashAround(l, at, 96, 0xFFFFFF, 0.3F, 4); // short: the fist and its burst must stay readable
        // the rings roll along the ground: at chest height they sat just under the caster's eye and filled the screen white
        Vec3 feet = p.position().add(0, 0.05, 0);
        com.infinitystones.tensura.skill.ability.extra.fx.FxNet.shockwave(l, feet, WAVE_RADIUS, 0xFFFFFFFF, WAVE_TICKS);
        int k = 0;
        for (com.infinitystones.tensura.skill.Stone s : com.infinitystones.tensura.skill.Stone.values())
            com.infinitystones.tensura.skill.ability.extra.fx.FxNet.shockwave(l, feet, WAVE_RADIUS * (0.55F + 0.07F * k++), s.color(), WAVE_TICKS - 4 + k);
        // the snap: a dry crack and a cosmic boom heard by everyone, then the wave rolling out
        GauntletPowers.global(p, com.infinitystones.tensura.registry.ModSounds.SNAP_CLICK.get(), 1F, 1F);
        GauntletPowers.global(p, com.infinitystones.tensura.registry.ModSounds.SNAP_WAVE.get(), 0.8F, 1F);
        GauntletPowers.global(p, com.infinitystones.tensura.registry.ModSounds.SNAP_IMPACT.get(), 1F, 1F); // air drawn in, sub boom, six-stone chord
        com.infinitystones.tensura.skill.ability.extra.fx.FxNet.shake(l, at, 96, 1.6F, 18);
        com.infinitystones.tensura.skill.ability.extra.fx.FxNet.flare(l, at.add(0, 0.2, 0), 3.5F, 0xFFFFFF, 14);
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.x, at.y, at.z, 60, 0.4, 0.5, 0.4, 0.35);
        GauntletPowers.burn(p);
        // victims near the caster go as the wave reaches them; the rest of the world right after it passes
        Collections.shuffle(victims);
        double speed = WAVE_RADIUS / (double) WAVE_TICKS;
        List<Victim> order = new ArrayList<>(victims.size());
        for (Entity e : victims) {
            int delay = e.level() == l ? (int) Math.min(WAVE_TICKS + 10, e.position().distanceTo(p.position()) / speed) : WAVE_TICKS + 10;
            order.add(new Victim(e, delay));
        }
        order.sort(java.util.Comparator.comparingInt(Victim::delay));
        Vec3 look = p.getLookAngle();
        Effects.add(new Dust(l, p.getUUID(), order, doneKey, (float) look.x, (float) look.z));
    }

    static final float WAVE_RADIUS = 48F;
    static final int WAVE_TICKS = 32, FADE_TICKS = 50;

    record Victim(Entity e, int delay) {}

    /**
     * Each victim freezes and turns to dust in the wind ({@code WheelPayloads.DustAway}, drawn by the client) for
     * {@link #FADE_TICKS}, then is archived (players: sent to the Soulworld). AI/gravity/invulnerability are restored
     * before archiving so a creature brought back is normal again.
     */
    static final class Dust extends Effects.Effect {
        final List<Victim> queue; final String doneKey; final int perTick; final float wx, wz; int gone, next;
        final List<Fading> fading = new ArrayList<>();
        record Fading(Entity e, int startAge, boolean noAi, boolean noGravity, boolean invulnerable) {}

        Dust(ServerLevel l, UUID owner, List<Victim> queue, String doneKey, float wx, float wz) {
            super(l, owner, 0);
            this.queue = queue; this.doneKey = doneKey; this.perTick = Math.max(2, queue.size() / 80 + 2);
            double len = Math.sqrt(wx * wx + wz * wz);
            this.wx = len < 1e-3 ? 1 : (float) (wx / len); this.wz = len < 1e-3 ? 0 : (float) (wz / len);
        }

        @Override protected void tick() {
            int since = age - 6; // a beat after the flash, the wave starts eating
            for (int n = 0; n < perTick * 3 && next < queue.size() && queue.get(next).delay() <= since; n++) begin(queue.get(next++).e());
            SnapArchive archive = null;
            for (java.util.Iterator<Fading> it = fading.iterator(); it.hasNext(); ) {
                Fading f = it.next();
                Entity e = f.e();
                if (!e.isAlive() || e.isRemoved()) { it.remove(); continue; }
                if (!(e instanceof Player)) e.setDeltaMovement(Vec3.ZERO);
                if (age - f.startAge() < FADE_TICKS) continue;
                it.remove();
                if (e instanceof Mob m) m.setNoAi(f.noAi());
                e.setNoGravity(f.noGravity());
                e.setInvulnerable(f.invulnerable());
                ServerLevel el = (ServerLevel) e.level();
                Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
                if (e instanceof ServerPlayer victim) sendAway(victim, owner);
                else { if (archive == null) archive = SnapArchive.get(level.getServer()); archive(archive, e, owner); }
                gone++;
            }
            if (next >= queue.size() && fading.isEmpty()) {
                ServerPlayer o = ownerPlayer();
                if (o != null) Fx.bar(o, doneKey, gone);
                kill();
            }
        }

        private void begin(Entity e) {
            if (!e.isAlive() || e.isRemoved()) return;
            if (!(e instanceof Player) && !watched(e)) { // nobody can see it: no show, it goes on the next tick (server-light)
                fading.add(new Fading(e, age - FADE_TICKS, e instanceof Mob m && m.isNoAi(), e.isNoGravity(), e.isInvulnerable()));
                return;
            }
            fading.add(new Fading(e, age, e instanceof Mob m && m.isNoAi(), e.isNoGravity(), e.isInvulnerable()));
            if (e instanceof Mob m) { m.setNoAi(true); m.setTarget(null); }
            if (e instanceof ServerPlayer sp) sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FADE_TICKS + 5, 6, false, false));
            e.setNoGravity(true);
            e.setInvulnerable(true);
            e.setDeltaMovement(Vec3.ZERO);
            if (fading.size() % 3 == 1) // not every body, or a big snap becomes noise
                e.level().playSound(null, e.getX(), e.getY(), e.getZ(), com.infinitystones.tensura.registry.ModSounds.DUST_AWAY.get(), net.minecraft.sounds.SoundSource.HOSTILE, 0.7F, 0.9F + e.getRandom().nextFloat() * 0.25F);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(e,
                    new com.infinitystones.tensura.wheel.WheelPayloads.DustAway(e.getId(), FADE_TICKS, wx, wz));
        }
    }

    /** Some player has this body in render range (tracked, within 96 blocks): only then it crumbles on screen. */
    static boolean watched(Entity e) {
        for (Player p : e.level().players()) if (p.distanceToSqr(e) < 96 * 96) return true;
        return false;
    }

    static void archive(SnapArchive archive, Entity e, UUID by) {
        e.stopRiding();
        e.ejectPassengers();
        CompoundTag tag = new CompoundTag();
        if (!e.save(tag)) { e.discard(); return; }
        tag.remove("Passengers");
        archive.add(new SnapArchive.Entry(by, e.level().dimension().location().toString(), e.getX(), e.getY(), e.getZ(), tag));
        e.discard();
    }

    /** Players are not killed: like the original, they are sent to the Soulworld (and remembered for Bring Back). */
    static void sendAway(ServerPlayer victim, UUID by) {
        CompoundTag mark = new CompoundTag();
        mark.putUUID("by", by);
        mark.putString("dim", victim.level().dimension().location().toString());
        mark.putDouble("x", victim.getX()); mark.putDouble("y", victim.getY()); mark.putDouble("z", victim.getZ());
        // a punishment, not an exile: back to the same spot after a minute (user 13/12); Bring Back still works sooner
        mark.putLong("until", victim.server.overworld().getGameTime() + SnapReturn.TICKS);
        Rules.data(victim).put(SNAPPED, mark);
        victim.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false));
        victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 2400, 1, false, false));
        ServerLevel soul = victim.server.getLevel(SOULWORLD);
        if (soul != null) victim.teleportTo(soul, 1000.5, 78, 1000.5, victim.getYRot(), victim.getXRot());
        victim.displayClientMessage(net.minecraft.network.chat.Component.translatable("infinity.gauntlet.snap.you"), false);
    }

    // ------------------------------------------------------------ Bring Back

    public static boolean bringBack(ServerPlayer p, boolean toOrigin) {
        if (!GauntletPowers.ready(p, true)) return false;
        SnapArchive archive = SnapArchive.get(p.server);
        UUID me = p.getUUID();
        List<SnapArchive.Entry> list = archive.take(e -> e.by().equals(me) && (!toOrigin || loaded(p, e)));
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            CompoundTag m = Rules.data(o).getCompound(SNAPPED);
            if (m.hasUUID("by") && m.getUUID("by").equals(me)) players.add(o);
        }
        int pending = toOrigin ? archive.count(me) : 0;
        if (list.isEmpty() && players.isEmpty()) return Fx.fail(p, pending > 0 ? "infinity.gauntlet.return.unloaded" : "infinity.gauntlet.return.none");
        for (ServerPlayer o : players) {
            CompoundTag m = Rules.data(o).getCompound(SNAPPED);
            Rules.data(o).remove(SNAPPED);
            ServerLevel dest = toOrigin ? p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(m.getString("dim")))) : p.serverLevel();
            Vec3 at = toOrigin && dest != null ? new Vec3(m.getDouble("x"), m.getDouble("y"), m.getDouble("z")) : p.position();
            if (dest == null) { dest = p.serverLevel(); at = p.position(); }
            Relocation.move(o, dest, at, 1.0F);
            o.removeEffect(MobEffects.SLOW_FALLING);
        }
        Effects.add(new Rebuild(p.serverLevel(), me, list, toOrigin, p.position()));
        GauntletPowers.global(p, SoundEvents.BEACON_ACTIVATE, 0.6F, 0.6F);
        if (pending > 0) Fx.bar(p, "infinity.gauntlet.return.pending", pending);
        return true;
    }

    private static boolean loaded(ServerPlayer p, SnapArchive.Entry e) {
        ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(e.dim())));
        return l != null && l.isLoaded(BlockPos.containing(e.x(), e.y(), e.z()));
    }

    /** Re-creates the snapped, 12 per tick, with the dust running backwards. */
    static final class Rebuild extends Effects.Effect {
        final List<SnapArchive.Entry> list; final boolean toOrigin; final Vec3 around; int i;
        Rebuild(ServerLevel l, UUID owner, List<SnapArchive.Entry> list, boolean toOrigin, Vec3 around) {
            super(l, owner, 0); this.list = list; this.toOrigin = toOrigin; this.around = around;
        }

        @Override protected void tick() {
            ServerPlayer o = ownerPlayer();
            for (int n = 0; n < 12 && i < list.size(); n++, i++) {
                SnapArchive.Entry e = list.get(i);
                ServerLevel dest = toOrigin ? level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(e.dim()))) : (o != null ? o.serverLevel() : level);
                if (dest == null) dest = level;
                Entity ent = EntityType.create(e.nbt(), dest).orElse(null);
                if (ent == null) continue;
                Vec3 at = toOrigin ? new Vec3(e.x(), e.y(), e.z()) : spot(dest, o != null ? o.position() : around, ent, i);
                ent.moveTo(at.x, at.y, at.z, ent.getYRot(), ent.getXRot());
                ent.setDeltaMovement(Vec3.ZERO);
                ent.fallDistance = 0;
                if (!dest.addFreshEntity(ent)) continue;
                Vec3 c = at.add(0, ent.getBbHeight() / 2, 0);
                dest.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 16, 0.3, 0.4, 0.3, 0.02);
                dest.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new Vector3f(1F, 0.85F, 0.3F), 1.2F), c.x, c.y, c.z, 12, 0.3, 0.4, 0.3, 0);
                if (ent instanceof Mob m) m.setTarget(null);
            }
            if (i >= list.size()) kill();
        }

        /** Rings around the caster, on a free spot near their height. */
        private static Vec3 spot(ServerLevel l, Vec3 c, Entity ent, int i) {
            double ring = 2 + Math.sqrt(i) * 0.9, ang = i * 2.399963;
            Vec3 t = new Vec3(c.x + Math.cos(ang) * ring, c.y, c.z + Math.sin(ang) * ring);
            for (int dy : new int[]{0, 1, -1, 2, -2, 3}) {
                Vec3 q = t.add(0, dy, 0);
                if (l.noCollision(ent, ent.getType().getDimensions().makeBoundingBox(q))) return q;
            }
            return c;
        }
    }

    private Snap() {}
}
