package com.infinitystones.tensura.gauntlet.act.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.gauntlet.act.ActNet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.util.TriState;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Astral Projection (Soul): the body left standing where the soul came out, the soul itself drawn as a bright golden
 * see-through copy of the player, and a curved cord of light between them with a pulse running along it.
 */
final class AstralFx extends ActFx.Fx {
    private static final int GOLD = 0xFFB347, CORE = 0xFFF2D6, SOUL = 0xFFD98A, GLOW_DIM = 0x8A6A2A, OUT = 14, BACK = 10;
    /** Player entity id -> its astral effect, for the render hook that turns the player golden. */
    static final Map<Integer, AstralFx> BY_OWNER = new HashMap<>();
    private static boolean drawing;

    private final int owner;
    private final Vec3 body;
    private final float yaw;

    AstralFx(ActNet.Msg m) {
        super(m.id());
        owner = m.owner();
        body = new Vec3(m.x(), m.y(), m.z());
        yaw = m.f();
        BY_OWNER.put(owner, this);
        com.infinitystones.tensura.skill.ability.extra.soul.AstralState.CLIENT.add(owner);
    }

    @Override
    boolean tick(Minecraft mc, ClientLevel l) {
        if (stopping) com.infinitystones.tensura.skill.ability.extra.soul.AstralState.CLIENT.remove(owner); // walls stop the soul the moment it returns
        if (stopping && age - stopAge > BACK) { BY_OWNER.remove(owner, this); return false; }
        Player o = l.getEntity(owner) instanceof Player p ? p : null;
        if (o == null) return true;
        if (stopping) return true;
        float dens = ActFx.density();
        // golden motes drifting off the soul, and a faint breath at the body
        if (l.random.nextFloat() < 0.6F * dens)
            l.addParticle(ParticleTypes.END_ROD, o.getX() + (l.random.nextDouble() - 0.5) * 0.7, o.getY() + l.random.nextDouble() * 1.8,
                    o.getZ() + (l.random.nextDouble() - 0.5) * 0.7, 0, 0.01, 0);
        if (age < OUT) for (int i = 0; i < 3 * dens; i++) // the soul tearing out of the body
            l.addParticle(ParticleTypes.SOUL_FIRE_FLAME, body.x + (l.random.nextDouble() - 0.5) * 0.8, body.y + l.random.nextDouble() * 1.9,
                    body.z + (l.random.nextDouble() - 0.5) * 0.8, 0, 0.06, 0);
        return true;
    }

    /** 0..1: the soul out (grows in when leaving, shrinks back on return). */
    private float out(float t) {
        if (stopping) return 1 - ActFx.ease((t - stopAge) / BACK);
        return ActFx.ease(t / OUT);
    }

    @Override
    void render(PoseStack ps, MultiBufferSource.BufferSource buf, float pt, Vec3 cam, float time) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || !(l.getEntity(owner) instanceof Player o)) return;
        float t = age + pt, k = out(t);
        // ---- the body, left standing with its head bowed (drawn by the real renderer, its own skin and armour)
        float bodyRot = o.yBodyRot, bodyRotO = o.yBodyRotO, head = o.yHeadRot, headO = o.yHeadRotO, pitch = o.getXRot(), pitchO = o.xRotO;
        try {
            drawing = true;
            o.yBodyRot = o.yBodyRotO = yaw;
            o.yHeadRot = o.yHeadRotO = yaw;
            o.setXRot(35F); o.xRotO = 35F;
            int light = LevelRenderer.getLightColor(l, BlockPos.containing(body.x, body.y + 1, body.z));
            mc.getEntityRenderDispatcher().render(o, body.x, body.y, body.z, yaw, 1F, ps, buf, light);
        } catch (Exception ex) {
            InfinityStones.LOGGER.error("[act] astral body draw failed", ex);
            stop();
        } finally {
            drawing = false;
            o.yBodyRot = bodyRot; o.yBodyRotO = bodyRotO; o.yHeadRot = head; o.yHeadRotO = headO; o.setXRot(pitch); o.xRotO = pitchO;
        }
        // ---- the cord: from the body's chest to the soul's, sagging under its own weight, a pulse running to the soul
        Vec3 a = body.add(0, 1.05, 0);
        Vec3 soul = o.getPosition(pt).add(0, 0.95, 0);
        Vec3 b = a.lerp(soul, k);
        double len = a.distanceTo(b);
        if (len > 0.3) {
            Vec3 mid = a.lerp(b, 0.5).add(0, -Math.min(4.0, len * 0.18), 0);
            VertexConsumer g = buf.getBuffer(ActFx.glow());
            Matrix4f m = ps.last().pose();
            int n = Mth.clamp((int) (len * 2), 12, 48);
            float pulse = Mth.frac(time * 0.7F);
            Vec3 prev = a;
            for (int i = 1; i <= n; i++) {
                double u = (double) i / n, v = 1 - u;
                Vec3 p = a.scale(v * v).add(mid.scale(2 * u * v)).add(b.scale(u * u));
                float glowK = 0.35F + 0.65F * Mth.clamp(1 - Math.abs((float) u - pulse) * 8F, 0F, 1F);
                ActFx.beam(g, m, prev, p, 0.16, GOLD, 0.28F * k, 0.28F * k, cam, true);
                ActFx.beam(g, m, prev, p, 0.045, CORE, glowK * k, glowK * k, cam, true);
                prev = p;
            }
            ActFx.disc(g, m, a, 0.22, GOLD, 0.6F * k, 0F, cam, 14, true);
            buf.endBatch(ActFx.glow());
        }
        // ---- a soft golden halo around the soul
        VertexConsumer g = buf.getBuffer(ActFx.glow());
        ActFx.disc(g, ps.last().pose(), soul, 1.3 * k, GOLD, (0.22F + 0.05F * Mth.sin(time * 3)) * k, 0F, cam, 20, true);
        buf.endBatch(ActFx.glow());
    }

    /** The player in astral form is drawn golden, see-through and full-bright (everyone sees it, the player too in 3rd person). */
    @EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
    static final class Hooks {
        private static boolean redraw;

        @SubscribeEvent(priority = EventPriority.LOW)
        public static void player(RenderPlayerEvent.Pre e) {
            if (redraw || drawing) return;
            AstralFx fx = BY_OWNER.get(e.getEntity().getId());
            if (fx == null) return;
            float k = fx.out(fx.age + e.getPartialTick());
            if (k <= 0.05F) return;
            e.setCanceled(true);
            Player p = e.getEntity();
            Minecraft mc = Minecraft.getInstance();
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            Vec3 at = p.getPosition(e.getPartialTick());
            PoseStack ps = e.getPoseStack();
            ps.pushPose();
            try {
                redraw = true;
                // the event's pose is already at the entity: undo it, the dispatcher puts it back
                ps.translate(-(at.x - cam.x), -(at.y - cam.y), -(at.z - cam.z));
                var skin = ((net.minecraft.client.player.AbstractClientPlayer) p).getSkin().texture();
                MultiBufferSource src = e.getMultiBufferSource();
                // body of light: the skin redrawn see-through and emissive in gold, then an additive pass that makes it shine
                mc.getEntityRenderDispatcher().render(p, at.x - cam.x, at.y - cam.y, at.z - cam.z, p.getYRot(), e.getPartialTick(), ps,
                        new TintBuffer(soul(src, skin, net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(skin), true), SOUL, 0.5F * k), LightTexture.FULL_BRIGHT);
                mc.getEntityRenderDispatcher().render(p, at.x - cam.x, at.y - cam.y, at.z - cam.z, p.getYRot(), e.getPartialTick(), ps,
                        new TintBuffer(soul(src, skin, net.minecraft.client.renderer.RenderType.eyes(skin), false), GLOW_DIM, 1F), LightTexture.FULL_BRIGHT);
            } catch (Exception ex) {
                InfinityStones.LOGGER.error("[act] astral form draw failed", ex);
            } finally {
                redraw = false;
                ps.popPose();
            }
        }

        private static final VertexConsumer NONE = new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        };

        /** Skin layers go to {@code as}; everything else (armour, items, the gauntlet) is kept as is, or dropped. */
        private static MultiBufferSource soul(MultiBufferSource src, net.minecraft.resources.ResourceLocation skin, net.minecraft.client.renderer.RenderType as, boolean keepOthers) {
            var a = net.minecraft.client.renderer.RenderType.entityTranslucent(skin);
            var b = net.minecraft.client.renderer.RenderType.entityCutoutNoCull(skin);
            var c = net.minecraft.client.renderer.RenderType.entitySolid(skin);
            return t -> t == a || t == b || t == c ? src.getBuffer(as) : keepOthers ? src.getBuffer(t) : NONE;
        }

        @SubscribeEvent
        public static void tag(RenderNameTagEvent e) { if (drawing) e.setCanRender(TriState.FALSE); }
    }
}
