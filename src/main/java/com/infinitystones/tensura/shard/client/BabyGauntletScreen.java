package com.infinitystones.tensura.shard.client;

import com.infinitystones.tensura.shard.MiniGauntletItem;
import com.infinitystones.tensura.shard.ShardNet;
import com.infinitystones.tensura.shard.ShardRegistries;
import com.infinitystones.tensura.shard.ShardRules;
import com.infinitystones.tensura.skill.Stone;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Baby Gauntlet sockets, opened from the wheel. Same job as the real gauntlet's "Gems" screen (click a socket to set or
 * take out its gem, two buttons for all) but in the mini gems' holographic look: cyan wireframe hexagons, scan lines,
 * a flickering projected hand in the middle, the gems drawn as their own holographic items. State is read from the
 * player's own (synced) inventory; the server ({@link MiniGauntletItem}) does the moving.
 */
public final class BabyGauntletScreen extends Screen {
    private static final Stone[] ORDER = {Stone.MIND, Stone.TIME, Stone.SPACE, Stone.SOUL, Stone.REALITY, Stone.POWER};
    private static final int HOLO = ShardRules.HOLO_RGB;
    private final long openedAt = System.currentTimeMillis();
    private int cx, cy;
    private float ringR, sockR;
    private int btnY, btnW = 116, btnH = 18;

    public BabyGauntletScreen() { super(Component.translatable("item.infinity.mini_gauntlet")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        cx = width / 2;
        ringR = Mth.clamp((height - 150) / 2F, 36F, 76F);
        sockR = Mth.clamp(ringR * 0.24F, 12F, 17F);
        cy = height / 2 - 26; // room for the Mini Snap button under the two others
        btnY = (int) (cy + ringR + sockR + 26);
    }

    private ItemStack gauntlet() { return minecraft == null || minecraft.player == null ? ItemStack.EMPTY : MiniGauntletItem.carried(minecraft.player); }

    private float sx(int i) { return cx + Mth.cos(angle(i)) * ringR; }
    private float sy(int i) { return cy + Mth.sin(angle(i)) * ringR; }
    private static float angle(int i) { return -Mth.HALF_PI + i * Mth.TWO_PI / 6; }
    private float open() { return ShardGfx.easeOutCubic((System.currentTimeMillis() - openedAt) / 260F); }

    private int hovered(double mx, double my) {
        for (int i = 0; i < 6; i++) if (Math.hypot(mx - sx(i), my - sy(i)) <= sockR + 3) return i;
        return -1;
    }

    private int button(double mx, double my) {
        if (my < btnY || my > btnY + btnH) return -1;
        if (mx > cx - btnW - 6 && mx < cx - 6) return 0;
        if (mx > cx + 6 && mx < cx + btnW + 6) return 1;
        return -1;
    }

    /** The hidden switch (where the Mini Snap button was; the snap now lives in the wheel, user 13/12). */
    private boolean deepButton(double mx, double my) {
        int y = btnY + btnH + 4;
        return deepShown() && my >= y && my <= y + btnH && mx > cx - btnW / 2 && mx < cx + btnW / 2;
    }

    private boolean deepShown() { return minecraft != null && minecraft.player != null && com.infinitystones.tensura.shard.ShardRules.deepBaby(minecraft.player); }

    /** This Baby's own hidden switch, as the server last listed it. */
    private boolean deepOn() {
        var d = gauntlet().get(com.infinitystones.tensura.shard.ShardRegistries.SHARD.get());
        if (d == null) return false;
        for (var i : com.infinitystones.tensura.shard.ShardClientState.list().gems()) if (i.id().equals(d.id())) return i.deep();
        return false;
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        float a = open();
        g.fillGradient(0, 0, width, height, ShardGfx.alpha(0x02060C, 0.8F * a), ShardGfx.alpha(0x041018, 0.9F * a));
        long t = System.currentTimeMillis();
        for (int y = (int) ((t / 40) % 4); y < height; y += 4) g.fill(0, y, width, y + 1, ShardGfx.alpha(HOLO, 0.025F * a)); // scan lines
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        float a = open();
        float t = (System.currentTimeMillis() % 600_000) / 1000F;
        ItemStack gs = gauntlet();
        if (gs.isEmpty()) { onClose(); return; }
        int mask = MiniGauntletItem.mask(gs);
        int count = Integer.bitCount(mask);
        var p = minecraft.player;
        // title
        text(g, Component.translatable("item.infinity.mini_gauntlet").withStyle(ChatFormatting.BOLD), cx, cy - ringR * 1.2F - 16, 1.2F, ShardGfx.alpha(HOLO, a));
        // ring: thin double circle + spokes, slowly rotating ticks
        ShardGfx.additive(true);
        ShardGfx.glow(g, cx, cy, ringR * 1.25F, HOLO, 0.12F * a);
        ShardGfx.circle(g, cx, cy, ringR, 0.9F, ShardGfx.alpha(HOLO, 0.4F * a));
        ShardGfx.circle(g, cx, cy, ringR * 0.55F, 0.7F, ShardGfx.alpha(HOLO, 0.25F * a));
        for (int k = 0; k < 24; k++) {
            float an = t * 0.25F + k * Mth.TWO_PI / 24;
            float r0 = ringR * 1.12F, r1 = ringR * (k % 4 == 0 ? 1.2F : 1.16F);
            ShardGfx.line(g, cx + Mth.cos(an) * r0, cy + Mth.sin(an) * r0, cx + Mth.cos(an) * r1, cy + Mth.sin(an) * r1, 0.8F,
                    ShardGfx.alpha(HOLO, 0.35F * a), ShardGfx.alpha(HOLO, 0.1F * a));
        }
        ShardGfx.additive(false);
        // projected hand, flickering
        float flick = 0.8F + 0.2F * Mth.sin(t * 9F) * Mth.sin(t * 2.3F);
        item(g, gs, cx, cy, 3.4F * Mth.clamp(ringR / 70F, 0.7F, 1.1F), a * flick);
        int hot = hovered(mx, my);
        Component hint = Component.translatable("infinity.shard.baby.panel.hint").withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < 6; i++) {
            Stone s = ORDER[i];
            boolean set = (mask >> s.ordinal() & 1) != 0;
            boolean loose = !set && MiniGauntletItem.looseSlot(p, s.ordinal()) >= 0;
            int col = s.color() & 0xFFFFFF;
            float x = sx(i), y = sy(i);
            boolean h = i == hot;
            ShardGfx.additive(true);
            if (set) ShardGfx.glow(g, x, y, sockR * 2.4F, col, (0.35F + 0.1F * Mth.sin(t * 3 + i)) * a);
            hexagon(g, x, y, sockR * (h ? 1.12F : 1F), set ? col : loose ? HOLO : 0x3A4A58, (set ? 0.95F : loose ? 0.4F + 0.35F * (0.5F + 0.5F * Mth.sin(t * 5)) : 0.35F) * a, !set && loose);
            ShardGfx.additive(false);
            if (set || loose) {
                ItemStack gem = new ItemStack(ShardRegistries.MINI_JOIA.get());
                gem.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(s.ordinal() + 1));
                item(g, gem, x, y, 1.5F, (set ? 1F : 0.45F) * a);
            }
            if (h) hint = Component.translatable(set ? "infinity.shard.baby.panel.take" : loose ? "infinity.shard.baby.panel.set" : "infinity.shard.baby.panel.none",
                    Component.translatable("infinity.skill." + s.key + "_stone")).withStyle(set ? ChatFormatting.AQUA : loose ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY);
        }
        // status: resonance and Mini Snap
        int res = count > 1 ? Math.min(50, (count - 1) * 10) : 0;
        text(g, res == 0 ? Component.translatable("infinity.shard.baby.panel.resonance_none") : Component.translatable("infinity.shard.baby.panel.resonance", res), cx, cy + ringR + sockR + 4, 0.85F, ShardGfx.alpha(res > 0 ? HOLO : 0x7A8A98, a));
        text(g, Component.translatable(count == 6 ? "infinity.shard.baby.panel.snap_ready" : "infinity.shard.baby.panel.snap_need", count),
                cx, cy + ringR + sockR + 14, 0.85F, ShardGfx.alpha(count == 6 ? 0xFFFFFF : 0x7A8A98, a));
        int combos = com.infinitystones.tensura.shard.ShardRules.comboNodes(mask, 0).size(); // hidden ones not counted here
        text(g, Component.translatable("infinity.shard.baby.panel.combos", combos), cx, cy + ringR + sockR - 6, 0.85F, ShardGfx.alpha(combos > 0 ? 0xFFFFFF : 0x7A8A98, a));
        // buttons
        int hb = button(mx, my);
        glassButton(g, cx - btnW - 6, btnY, Component.translatable("infinity.shard.baby.panel.all_in"), hb == 0, a);
        glassButton(g, cx + 6, btnY, Component.translatable("infinity.shard.baby.panel.all_out"), hb == 1, a);
        if (deepShown()) // hidden powers: off = public powers only, even with all six gems
            glassButton(g, cx - btnW / 2, btnY + btnH + 4, Component.translatable("infinity.shard.deep").append(": ")
                    .append(Component.translatable(deepOn() ? "options.on" : "options.off")), deepButton(mx, my), a);
        text(g, hint, cx, btnY + 2 * btnH + 12, 0.85F, 0xFFFFFFFF & ShardGfx.alpha(0xFFFFFF, a));
    }

    /** Wireframe hexagon; dashed = a loose gem you can set here. */
    private static void hexagon(GuiGraphics g, float x, float y, float r, int rgb, float a, boolean dashed) {
        for (int k = 0; k < 6; k++) {
            if (dashed && k % 2 == 1) continue;
            float a0 = k * Mth.TWO_PI / 6 + Mth.PI / 6, a1 = (k + 1) * Mth.TWO_PI / 6 + Mth.PI / 6;
            ShardGfx.line(g, x + Mth.cos(a0) * r, y + Mth.sin(a0) * r, x + Mth.cos(a1) * r, y + Mth.sin(a1) * r, 1.2F, ShardGfx.alpha(rgb, a), ShardGfx.alpha(rgb, a));
        }
    }

    private void glassButton(GuiGraphics g, int x, int y, Component msg, boolean hot, float a) {
        g.fill(x, y, x + btnW, y + btnH, ShardGfx.alpha(hot ? 0x0C3040 : 0x061820, (hot ? 0.9F : 0.75F) * a));
        g.fill(x, y, x + btnW, y + 1, ShardGfx.alpha(HOLO, (hot ? 0.9F : 0.5F) * a));
        g.fill(x, y + btnH - 1, x + btnW, y + btnH, ShardGfx.alpha(HOLO, (hot ? 0.6F : 0.25F) * a));
        g.drawCenteredString(font, msg, x + btnW / 2, y + (btnH - 8) / 2, ShardGfx.alpha(hot ? 0xFFFFFF : HOLO, a));
    }

    private void item(GuiGraphics g, ItemStack st, float x, float y, float scale, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        RenderSystem.setShaderColor(1F, 1F, 1F, Mth.clamp(alpha, 0, 1));
        g.renderItem(st, -8, -8);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
    }

    private void text(GuiGraphics g, Component c, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, -font.width(c) / 2, 0, color, false);
        g.pose().popPose();
    }

    private void send(int action, int stone) {
        PacketDistributor.sendToServer(new ShardNet.BabySocket(action, stone));
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.8F));
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int b = button(mx, my);
        if (b >= 0) { send(b == 0 ? MiniGauntletItem.ALL_IN : MiniGauntletItem.ALL_OUT, 0); return true; }
        if (deepButton(mx, my)) { send(deepOn() ? MiniGauntletItem.DEEP_OFF : MiniGauntletItem.DEEP_ON, 0); return true; }
        int i = hovered(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, button);
        Stone s = ORDER[i];
        boolean set = (MiniGauntletItem.mask(gauntlet()) >> s.ordinal() & 1) != 0;
        if (set) send(MiniGauntletItem.UNSOCKET, s.ordinal());
        else if (MiniGauntletItem.looseSlot(minecraft.player, s.ordinal()) >= 0) send(MiniGauntletItem.SOCKET, s.ordinal());
        else if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F, 0.5F));
        return true;
    }
}
