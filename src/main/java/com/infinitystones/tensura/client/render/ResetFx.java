package com.infinitystones.tensura.client.render;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.Stone;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * The tree Reset, "losing knowledge and power" (user 11/12): the hands go to the head, the player sinks to the knees,
 * sparks in the six stone colours are torn out of the body and fade into the air; in first person the screen loses its
 * colour and throbs. Seen by everyone around (the server relays the start).
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class ResetFx {
    public static final float LENGTH = 3.4F;
    private static final Map<Integer, Long> START = new HashMap<>();
    private static final RandomSource RNG = RandomSource.create();

    public static void start(int entity) {
        if (START.size() > 64) START.clear();
        START.put(entity, Util.getMillis());
    }

    /** Seconds since this player reset, or -1. */
    public static float age(int entity) {
        Long at = START.get(entity);
        if (at == null) return -1;
        float s = (Util.getMillis() - at) / 1000F;
        if (s > LENGTH) { START.remove(entity); return -1; }
        return s;
    }

    private static float ease(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    /** Third person pose, called after vanilla setupAnim (before the player model copies limbs to its outer layers). */
    public static void pose(HumanoidModel<?> m, Player p) {
        float t = age(p.getId());
        if (t < 0) return;
        float hands = ease(t / 0.4F) * (1 - ease((t - 2.8F) / 0.5F));        // hands to the head
        float kneel = ease((t - 0.4F) / 0.7F) * (1 - ease((t - 2.7F) / 0.6F)); // sink to the knees
        float shake = t < 2.6F ? Mth.sin(t * 38F) * 0.05F * hands : 0;
        float drop = 9F * kneel;
        for (ModelPart part : new ModelPart[]{m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) part.y += drop;
        m.rightLeg.xRot = Mth.lerp(kneel, m.rightLeg.xRot, 1.45F);
        m.leftLeg.xRot = Mth.lerp(kneel, m.leftLeg.xRot, 1.45F);
        m.rightLeg.yRot = Mth.lerp(kneel, m.rightLeg.yRot, 0.12F);
        m.leftLeg.yRot = Mth.lerp(kneel, m.leftLeg.yRot, -0.12F);
        m.body.xRot = Mth.lerp(kneel, m.body.xRot, 0.28F);
        m.head.xRot = Mth.lerp(Math.max(hands, kneel), m.head.xRot, 0.55F) + shake;
        m.hat.copyFrom(m.head);
        m.rightArm.xRot = Mth.lerp(hands, m.rightArm.xRot, -2.75F + shake);
        m.rightArm.yRot = Mth.lerp(hands, m.rightArm.yRot, -0.35F);
        m.rightArm.zRot = Mth.lerp(hands, m.rightArm.zRot, 0.55F);
        m.leftArm.xRot = Mth.lerp(hands, m.leftArm.xRot, -2.75F - shake);
        m.leftArm.yRot = Mth.lerp(hands, m.leftArm.yRot, 0.35F);
        m.leftArm.zRot = Mth.lerp(hands, m.leftArm.zRot, -0.55F);
    }

    /** Sparks of the six colours are pulled out of the body and fade upward. */
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || START.isEmpty()) return;
        for (Integer id : START.keySet().toArray(new Integer[0])) {
            float t = age(id);
            if (t < 0.15F || t > 2.6F) continue;
            if (!(mc.level.getEntity(id) instanceof Player p)) continue;
            int n = t < 1.4F ? 5 : 2;
            for (int i = 0; i < n; i++) {
                Stone s = Stone.values()[RNG.nextInt(Stone.values().length)];
                double a = RNG.nextDouble() * Math.PI * 2, r = 0.25 + RNG.nextDouble() * 0.2;
                double y = p.getY() + 0.3 + RNG.nextDouble() * (p.getBbHeight() - 0.4);
                RelicParticles.Mote m = new RelicParticles.Mote(mc.level, p.getX() + Math.cos(a) * r, y, p.getZ() + Math.sin(a) * r, s.color(),
                        RelicParticles.sprite(i % 2 == 0 ? "stone_mote" : "stone_spark"), false);
                double v = 0.06 + RNG.nextDouble() * 0.08;
                mc.particleEngine.add(m.push(Math.cos(a) * v, 0.05 + RNG.nextDouble() * 0.07, Math.sin(a) * v));
            }
        }
    }

    /** First person: the colour drains from the screen and throbs, then comes back. */
    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float t = age(mc.player.getId());
        if (t < 0) return;
        float k = ease(t / 0.5F) * (1 - ease((t - 2.6F) / 0.8F));
        float throb = 0.5F + 0.5F * Mth.sin(t * 9F);
        var g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, (int) (k * (0x70 + 0x30 * throb)) << 24 | 0x2A2A30); // grey veil: the world loses its colour
        int edge = (int) (k * 0xC0);
        for (int i = 0; i < 24; i++) { // dark vignette closing in
            int a = edge * (24 - i) / 24 << 24;
            g.fill(0, i * h / 48, w, i * h / 48 + h / 48, a);
            g.fill(0, h - i * h / 48 - h / 48, w, h - i * h / 48, a);
        }
    }

    private ResetFx() {}
}
