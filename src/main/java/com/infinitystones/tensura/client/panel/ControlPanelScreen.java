package com.infinitystones.tensura.client.panel;

import com.infinitystones.tensura.client.will.QuickSlotsScreen;
import com.infinitystones.tensura.shard.ShardClientState;
import com.infinitystones.tensura.shard.ShardData;
import com.infinitystones.tensura.shard.ShardNet;
import com.infinitystones.tensura.shard.ShardRegistries;
import com.infinitystones.tensura.shard.ShardRules;
import com.infinitystones.tensura.shard.client.ShardGfx;
import com.infinitystones.tensura.shard.client.ShardMenuScreen;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneTier;
import com.infinitystones.tensura.skill.StoneTree;
import com.infinitystones.tensura.wheel.AbilityMeta;
import com.infinitystones.tensura.wheel.WheelClientState;
import com.infinitystones.tensura.wheel.WheelPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Control Panel: one place for everything of the mod the player owns. Sidebar of sections on the left, cards on the
 * right. A section exists only if the player can see its power (hidden powers stay invisible, as in the Codex).
 * Sections: overview, saved constructs (spinning hard-light preview, summon, rename, star, delete), mini gems.
 */
public final class ControlPanelScreen extends Screen {
    /** Sidebar width: narrower on small GUI-scaled screens (GUI scale 3 at 720p is 427 wide). */
    private int SIDE_W = 132;
    private static final int[] STONE_RGB = new int[6];
    static { for (Stone s : Stone.values()) STONE_RGB[s.ordinal()] = s.color() & 0xFFFFFF; }

    private enum Section { OVERVIEW, POWERS, CONSTRUCTS, GEMS, SOULS, SKINS }

    private final List<Section> sections = new ArrayList<>();
    private Section current = Section.OVERVIEW;
    private long openedAt, sectionAt;
    private float scroll, scrollTarget;
    private int hoverSection = -1;
    // construct card being renamed / armed for delete
    private int renaming = -1, armed = -1;
    private long armedAt;
    private EditBox renameBox;
    private final float[] starX = new float[90], starY = new float[90], starP = new float[90];

    public ControlPanelScreen() {
        super(Component.translatable("infinity.panel.title"));
        Random r = new Random(7);
        for (int i = 0; i < starX.length; i++) { starX[i] = r.nextFloat(); starY[i] = r.nextFloat(); starP[i] = r.nextFloat() * 6.28F; }
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        if (openedAt == 0) {
            openedAt = sectionAt = System.currentTimeMillis();
            PacketDistributor.sendToServer(new WheelPayloads.ConstructAction(0, -1, "")); // fresh construct list
            PacketDistributor.sendToServer(new ShardNet.Request());                      // fresh gem list
            play(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 0.35F);
            play(SoundEvents.BEACON_POWER_SELECT, 1.8F, 0.18F);
        }
        renameBox = new EditBox(font, 0, 0, 110, 14, Component.empty());
        renameBox.setMaxLength(32);
        renameBox.setVisible(false);
        addRenderableWidget(renameBox);
        if (renaming >= 0) startRename(renaming);
    }

    // ------------------------------------------------------------ what this player may see

    /** A power's section shows only when the power exists for this player (never a hint of hidden ones). */
    private boolean visible(Stone stone, String node) {
        if (minecraft == null || minecraft.player == null) return false;
        StoneTree.Node n = StoneTree.of(stone).nodes.get(node);
        return n != null && !StoneTier.hidden(minecraft.player, n);
    }

    private void refreshSections() {
        sections.clear();
        sections.add(Section.OVERVIEW);
        if (visible(Stone.REALITY, "will_construct") || !WheelPayloads.constructs.names().isEmpty()) sections.add(Section.CONSTRUCTS);
        boolean wearsAll = minecraft != null && minecraft.player != null && com.infinitystones.tensura.skill.GauntletStones.wearsComplete(minecraft.player);
        if (wearsAll || !ShardClientState.list().gems().isEmpty()) sections.add(Section.GEMS);
        if (!switches().isEmpty()) sections.add(1, Section.POWERS);
        if (soulCapture() || fallenPets()) sections.add(Section.SOULS);
        if (!wornGauntlet().isEmpty()) sections.add(Section.SKINS);
        if (!sections.contains(current)) current = Section.OVERVIEW;
    }

    private static Component title(Section s) { return Component.translatable("infinity.panel.section." + s.name().toLowerCase(java.util.Locale.ROOT)); }

    private static ItemStack icon(Section s) {
        return switch (s) {
            case OVERVIEW -> new ItemStack(Items.ENDER_EYE);
            case CONSTRUCTS -> new ItemStack(Items.RED_STAINED_GLASS);
            case GEMS -> new ItemStack(ShardRegistries.MINI_GAUNTLET.get());
            case POWERS -> new ItemStack(Items.REDSTONE_TORCH);
            case SOULS -> new ItemStack(Items.SOUL_LANTERN);
            case SKINS -> new ItemStack(com.infinitystones.tensura.skill.GauntletStones.gauntletItem());
        };
    }

    // ------------------------------------------------------------ render

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        SIDE_W = Mth.clamp((int) (width * 0.24F), 92, 132);
        refreshSections();
        long now = System.currentTimeMillis();
        float t = (now - openedAt) / 1000F;
        float open = ShardGfx.easeOutCubic((now - openedAt) / 380F);
        scroll += (scrollTarget - scroll) * 0.3F;
        // backdrop: deep space, drifting stars, the six stones' colours breathing along the top edge
        g.fill(0, 0, width, height, ShardGfx.alpha(0x05060C, 0.96F * open));
        ShardGfx.additive(true);
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(t * 1.3F + starP[i]));
            float sx = (starX[i] * width + t * 3F * (0.3F + starX[i])) % width;
            ShardGfx.disc(g, sx, starY[i] * height, 0.7F, ShardGfx.alpha(0xFFFFFF, 0.5F * tw * open));
        }
        for (int i = 0; i < 6; i++) {
            float x0 = width * i / 6F, w = width / 6F;
            float breathe = 0.55F + 0.45F * Mth.sin(t * 1.6F + i);
            ShardGfx.gradient(g, x0, 0, w, 3, ShardGfx.alpha(STONE_RGB[i], 0.9F * open * breathe), ShardGfx.alpha(STONE_RGB[i], 0));
            ShardGfx.glow(g, x0 + w / 2, 0, w * 0.45F, STONE_RGB[i], 0.12F * open * breathe);
        }
        ShardGfx.additive(false);
        renderSidebar(g, mx, my, now, t, open);
        float cx = SIDE_W + 18, cy = 40, cw = width - cx - 16, ch = height - cy - 12;
        float enter = ShardGfx.easeOutCubic((now - sectionAt) / 300F);
        g.pose().pushPose();
        g.pose().translate((1 - enter) * 24, 0, 0);
        text(g, title(current).copy().withStyle(ChatFormatting.BOLD), cx, 16, 1.4F, ShardGfx.alpha(0xF2F0FF, enter * open), false);
        g.enableScissor((int) cx - 4, (int) cy, (int) (cx + cw + 4), (int) (cy + ch));
        float content = switch (current) {
            case OVERVIEW -> renderOverview(g, mx, my, now, t, cx, cy - scroll, cw, enter * open);
            case CONSTRUCTS -> renderConstructs(g, mx, my, now, cx, cy - scroll, cw, enter * open);
            case GEMS -> renderGems(g, mx, my, now, t, cx, cy - scroll, cw, enter * open);
            case POWERS -> renderPowers(g, mx, my, now, t, cx, cy - scroll, cw, enter * open);
            case SOULS -> renderSouls(g, mx, my, now, t, cx, cy - scroll, cw, enter * open);
            case SKINS -> renderSkins(g, mx, my, now, t, cx, cy - scroll, cw, enter * open);
        };
        g.disableScissor();
        g.pose().popPose();
        scrollTarget = Mth.clamp(scrollTarget, 0, Math.max(0, content - ch));
        super.render(g, mx, my, pt); // rename box
    }

    private void renderSidebar(GuiGraphics g, int mx, int my, long now, float t, float open) {
        float slide = (1 - open) * -SIDE_W;
        g.pose().pushPose();
        g.pose().translate(slide, 0, 0);
        g.fill(0, 0, SIDE_W, height, ShardGfx.alpha(0x0A0B16, 0.92F));
        ShardGfx.gradientH(g, SIDE_W - 1, 0, 1, height, ShardGfx.alpha(0x8070FF, 0.5F), ShardGfx.alpha(0x8070FF, 0.5F));
        // brand: the infinity sign over the mod name
        ShardGfx.additive(true);
        ShardGfx.glow(g, SIDE_W / 2F, 22, 34, 0xB090FF, 0.25F + 0.1F * Mth.sin(t * 2F));
        ShardGfx.additive(false);
        text(g, Component.literal("∞"), SIDE_W / 2F, 8, 2.2F, ShardGfx.alpha(0xFFFFFF, open), true);
        text(g, Component.translatable("infinity.panel.title").withStyle(ChatFormatting.BOLD), SIDE_W / 2F, 30, 0.85F, ShardGfx.alpha(0xD8D0FF, open), true);
        hoverSection = -1;
        for (int i = 0; i < sections.size(); i++) {
            Section s = sections.get(i);
            float y = 52 + i * 26;
            float appear = ShardGfx.easeOutCubic((now - openedAt - 80 - i * 60) / 260F);
            boolean hov = mx >= 0 && mx < SIDE_W && my > y && my < y + 22;
            if (hov) hoverSection = i;
            boolean sel = s == current;
            int col = sel ? 0xB090FF : hov ? 0x9AA0C8 : 0x707898;
            if (sel || hov) {
                ShardGfx.gradientH(g, 0, y, SIDE_W, 22, ShardGfx.alpha(col, (sel ? 0.28F : 0.14F) * appear), ShardGfx.alpha(col, 0));
                g.fill(0, (int) y, 3, (int) y + 22, ShardGfx.alpha(col, appear));
            }
            renderIcon(g, icon(s), 16 + (1 - appear) * -20, y + 3, appear);
            text(g, title(s), 36 + (1 - appear) * -20, y + 7, 0.9F, ShardGfx.alpha(sel ? 0xFFFFFF : 0xC0C4DC, appear), false);
        }
        text(g, Component.translatable("infinity.panel.hint"), SIDE_W / 2F, height - 14, 0.65F, ShardGfx.alpha(0x6A6E88, open), true);
        g.pose().popPose();
    }

    private float renderOverview(GuiGraphics g, int mx, int my, long now, float t, float x, float y, float w, float a) {
        List<Object[]> cards = new ArrayList<>(); // section, value, label key, rgb
        if (sections.contains(Section.POWERS)) {
            List<WheelPayloads.Entry> sw = switches();
            cards.add(new Object[]{Section.POWERS, sw.stream().filter(WheelPayloads.Entry::toggled).count() + "/" + sw.size(), "infinity.panel.ov.powers", 0xFFC060});
        }
        if (sections.contains(Section.CONSTRUCTS))
            cards.add(new Object[]{Section.CONSTRUCTS, String.valueOf(WheelPayloads.constructs.names().size()), "infinity.panel.ov.constructs", STONE_RGB[Stone.REALITY.ordinal()]});
        if (sections.contains(Section.GEMS))
            cards.add(new Object[]{Section.GEMS, String.valueOf(ShardClientState.list().gems().size()), "infinity.panel.ov.gems", ShardRules.HOLO_RGB});
        if (sections.contains(Section.SOULS))
            cards.add(new Object[]{Section.SOULS, String.valueOf(com.infinitystones.tensura.soul.SoulNet.jar.entries().size()), "infinity.panel.ov.souls", STONE_RGB[Stone.SOUL.ordinal()]});
        if (cards.isEmpty()) { text(g, Component.translatable("infinity.panel.empty"), x + w / 2, y + 60, 1F, ShardGfx.alpha(0x8088A8, a), true); return 120; }
        float cw = Math.min(220, (w - 12) / 2), chh = 72;
        for (int i = 0; i < cards.size(); i++) {
            Object[] c = cards.get(i);
            float px = x + (i % 2) * (cw + 12), py = y + (i / 2) * (chh + 12);
            float in = ShardGfx.easeOutBack((now - sectionAt - i * 70) / 360F);
            int rgb = (int) c[3];
            boolean hov = mx > px && mx < px + cw && my > py && my < py + chh;
            card(g, px, py + (1 - in) * 16, cw, chh, rgb, hov, a * Mth.clamp(in, 0, 1));
            ShardGfx.additive(true);
            ShardGfx.glow(g, px + 20, py + 20, 26, rgb, (0.22F + 0.08F * Mth.sin(t * 2 + i)) * a);
            ShardGfx.additive(false);
            renderIcon(g, icon((Section) c[0]), px + 12, py + 12, a);
            text(g, Component.literal((String) c[1]).withStyle(ChatFormatting.BOLD), px + 36, py + 10, 1.8F, ShardGfx.alpha(0xFFFFFF, a), false);
            float ly = py + 40;
            for (var line : font.split(Component.translatable((String) c[2]), (int) ((cw - 20) / 0.8F))) {
                g.pose().pushPose(); g.pose().translate(px + 10, ly, 0); g.pose().scale(0.8F, 0.8F, 1);
                g.drawString(font, line, 0, 0, ShardGfx.alpha(0xB8BCD8, a), true);
                g.pose().popPose(); ly += 9;
            }
        }
        return ((cards.size() + 1) / 2) * (chh + 12);
    }

    // ------------------------------------------------------------ constructs

    private static final float CARD_W = 138, CARD_H = 150;

    /** Card order: starred first, then as saved. Returns the saved index of each card. */
    private static List<Integer> constructOrder() {
        WheelPayloads.ConstructList l = WheelPayloads.constructs;
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < l.names().size(); i++) if (l.fav(i)) out.add(i);
        for (int i = 0; i < l.names().size(); i++) if (!l.fav(i)) out.add(i);
        return out;
    }

    private int columns(float w) { return Math.max(1, (int) ((w + 10) / (CARD_W + 10))); }

    /** Buttons of a construct card: summon, rename, delete; plus the star at the top right. */
    private static float[][] constructButtons(float px, float py) {
        float by = py + CARD_H - 22;
        return new float[][]{{px + 6, by, 48, 16}, {px + 58, by, 40, 16}, {px + 102, by, 30, 16}, {px + CARD_W - 20, py + 4, 16, 16}};
    }

    private float renderConstructs(GuiGraphics g, int mx, int my, long now, float x, float y, float w, float a) {
        WheelPayloads.ConstructList l = WheelPayloads.constructs;
        if (l.names().isEmpty()) {
            text(g, Component.translatable("infinity.panel.constructs.empty"), x + w / 2, y + 60, 1F, ShardGfx.alpha(0x8088A8, a), true);
            return 120;
        }
        int red = STONE_RGB[Stone.REALITY.ordinal()];
        text(g, Component.translatable("infinity.panel.constructs.summoned", l.active()), x, y, 0.8F, ShardGfx.alpha(0xB8BCD8, a), false);
        y += 14;
        List<Integer> order = constructOrder();
        int cols = columns(w);
        if (armed >= 0 && now - armedAt > 2600) armed = -1;
        for (int k = 0; k < order.size(); k++) {
            int idx = order.get(k);
            float px = x + (k % cols) * (CARD_W + 10), py = y + (k / cols) * (CARD_H + 10);
            float in = Mth.clamp(ShardGfx.easeOutBack((now - sectionAt - k * 45) / 360F), 0, 1.1F);
            boolean hov = mx > px && mx < px + CARD_W && my > py && my < py + CARD_H && my > 40;
            card(g, px, py + (1 - in) * 18, CARD_W, CARD_H, red, hov, a * Mth.clamp(in, 0, 1));
            // spinning miniature (faster under the cursor)
            ShardGfx.additive(true);
            ShardGfx.glow(g, px + CARD_W / 2, py + 58, 46, red, (hov ? 0.3F : 0.16F) * a);
            ShardGfx.additive(false);
            if (py + 100 > 40 && py < height) QuickSlotsScreen.preview(g, idx, px + CARD_W / 2, py + 58, 74, hov ? now * 3 : now + idx * 1300L, a);
            if (l.fav(idx)) text(g, Component.literal("★"), px + CARD_W - 12, py + 6, 1.1F, ShardGfx.alpha(0xFFD860, a), true);
            String nm = font.plainSubstrByWidth(l.names().get(idx), (int) (CARD_W - 12));
            if (renaming != idx) text(g, Component.literal(nm).withStyle(ChatFormatting.BOLD), px + CARD_W / 2, py + 104, 0.95F, ShardGfx.alpha(0xFFFFFF, a), true);
            text(g, Component.translatable("infinity.panel.constructs.blocks", idx < l.counts().size() ? l.counts().get(idx) : 0), px + CARD_W / 2, py + 116, 0.72F, ShardGfx.alpha(0xA8AACB, a), true);
            float[][] bs = constructButtons(px, py);
            String[] keys = {"infinity.panel.constructs.summon", "infinity.panel.constructs.rename", armed == idx ? "infinity.panel.constructs.confirm" : "infinity.panel.constructs.delete"};
            for (int b = 0; b < 3; b++) {
                float[] r = bs[b];
                boolean bh = mx > r[0] && mx < r[0] + r[2] && my > r[1] && my < r[1] + r[3] && my > 40;
                int bc = b == 2 ? (armed == idx ? 0xFF4A4A : 0xC05A5A) : red;
                g.fill((int) r[0], (int) r[1], (int) (r[0] + r[2]), (int) (r[1] + r[3]), ShardGfx.alpha(bh ? ShardGfx.darken(bc, 0.4F) : 0x120C12, 0.92F * a));
                g.renderOutline((int) r[0], (int) r[1], (int) r[2], (int) r[3], ShardGfx.alpha(bh ? 0xFFFFFF : bc, a));
                text(g, Component.translatable(keys[b]), r[0] + r[2] / 2, r[1] + 4.5F, 0.68F, ShardGfx.alpha(0xFFFFFF, a), true);
            }
            if (renaming == idx && renameBox != null) { renameBox.setX((int) px + 14); renameBox.setY((int) py + 100); }
        }
        return 14 + ((order.size() + cols - 1) / cols) * (CARD_H + 10);
    }

    private void startRename(int idx) {
        WheelPayloads.ConstructList l = WheelPayloads.constructs;
        if (idx < 0 || idx >= l.names().size() || renameBox == null) return;
        renaming = idx;
        renameBox.setValue(l.names().get(idx));
        renameBox.setVisible(true);
        setFocused(renameBox);
        renameBox.setFocused(true);
    }

    private void finishRename(boolean apply) {
        if (renaming < 0) return;
        String v = renameBox.getValue().trim();
        if (apply && !v.isEmpty()) {
            PacketDistributor.sendToServer(new WheelPayloads.ConstructAction(8, renaming, v));
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.4F);
        }
        renaming = -1;
        renameBox.setVisible(false);
        renameBox.setFocused(false);
    }

    // ------------------------------------------------------------ mini gems

    private static final float GEM_H = 48;

    private float renderGems(GuiGraphics g, int mx, int my, long now, float t, float x, float y, float w, float a) {
        long nowT = ShardClientState.list().now() + ShardClientState.listAge() / 50L;
        var gems = ShardClientState.list().gems().stream().filter(i -> i.infinite() || i.expiry() > nowT).toList(); // spent gems leave before the next refresh
        float bw = 150, bh = 22;
        boolean oh = mx > x && mx < x + bw && my > y && my < y + bh;
        card(g, x, y, bw, bh, ShardRules.HOLO_RGB, oh, a);
        text(g, Component.translatable("infinity.panel.gems.open"), x + bw / 2, y + 7, 0.85F, ShardGfx.alpha(0xFFFFFF, a), true);
        y += bh + 10;
        if (gems.isEmpty()) {
            text(g, Component.translatable("infinity.shard.list.empty"), x + w / 2, y + 40, 1F, ShardGfx.alpha(0x8088A8, a), true);
            return bh + 100;
        }
        long nowTicks = ShardClientState.list().now() + ShardClientState.listAge() / 50L;
        for (int i = 0; i < gems.size(); i++) {
            ShardNet.Info info = gems.get(i);
            boolean baby = info.stone() == ShardRules.GAUNTLET;
            int col = baby ? ShardRules.HOLO_RGB : STONE_RGB[Mth.clamp(info.stone(), 0, 5)];
            float py = y + i * (GEM_H + 8);
            float in = ShardGfx.easeOutCubic((now - sectionAt - i * 55) / 320F);
            boolean hov = mx > x && mx < x + w && my > py && my < py + GEM_H && my > 40;
            card(g, x + (1 - in) * 30, py, w, GEM_H, col, hov, a * in);
            ShardGfx.additive(true);
            ShardGfx.glow(g, x + 24, py + GEM_H / 2, 22, col, (0.25F + 0.1F * Mth.sin(t * 2 + i)) * a);
            ShardGfx.additive(false);
            ItemStack icon = baby ? new ItemStack(ShardRegistries.MINI_GAUNTLET.get()) : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("infinity", Stone.values()[Mth.clamp(info.stone(), 0, 5)].key + "_stone")));
            renderIcon(g, icon, x + 16, py + GEM_H / 2 - 8, a);
            text(g, Component.literal("#" + ShardData.codeOf(info.id())).withStyle(ChatFormatting.BOLD), x + 44, py + 8, 1F, ShardGfx.alpha(col, a), false);
            ShardNet.Track tr = info.track();
            Component who = tr.holder().isEmpty() ? Component.translatable("infinity.shard.track.never")
                    : Component.translatable(tr.online() ? "infinity.panel.gems.with_online" : "infinity.panel.gems.with_offline", tr.holder());
            text(g, who, x + 44, py + 22, 0.78F, ShardGfx.alpha(tr.online() ? 0x9FE8B8 : 0xA8AACB, a), false);
            String time = info.infinite() ? "∞" : fmt(Math.max(0, (info.expiry() - nowTicks) / 20));
            text(g, Component.literal(time), x + w - 40, py + GEM_H / 2 - 4, 1F, ShardGfx.alpha(0xFFFFFF, a), true);
        }
        return bh + 10 + gems.size() * (GEM_H + 8);
    }

    private static String fmt(long s) { return s >= 3600 ? (s / 3600) + "h " + (s % 3600 / 60) + "m" : (s / 60) + ":" + String.format("%02d", s % 60); }

    // ------------------------------------------------------------ powers (switches) and souls

    private static final float ROW_H = 30;

    /** Unlocked on/off powers of the six stones, never hidden ones. */
    private List<WheelPayloads.Entry> switches() {
        List<WheelPayloads.Entry> out = new ArrayList<>();
        if (minecraft == null || minecraft.player == null) return out;
        for (WheelPayloads.Entry e : WheelClientState.get().entries()) {
            if (!e.unlocked() || e.stone() < 0 || e.stone() >= 6) continue;
            StoneTree.Node n = StoneTree.of(Stone.values()[e.stone()]).nodes.get(e.node());
            if (n != null && AbilityMeta.isSwitch(n) && !StoneTier.hidden(minecraft.player, n)) out.add(e);
        }
        // fixed order (stone, then wheel order): a row must never slide away from under the cursor after a click
        out.sort(java.util.Comparator.comparingInt(WheelPayloads.Entry::stone));
        return out;
    }

    private boolean has(Stone stone, String node) {
        for (WheelPayloads.Entry e : WheelClientState.get().entries())
            if (e.unlocked() && e.stone() == stone.ordinal() && e.node().equals(node)) return visible(stone, node);
        return false;
    }
    private boolean soulCapture() { return has(Stone.SOUL, "soul_capture"); }
    private boolean fallenPets() { return has(Stone.REALITY, "reincarnate_pet"); }

    private float renderPowers(GuiGraphics g, int mx, int my, long now, float t, float x, float y, float w, float a) {
        List<WheelPayloads.Entry> sw = switches();
        text(g, Component.translatable("infinity.panel.powers.hint"), x, y, 0.75F, ShardGfx.alpha(0x8C90AE, a), false);
        y += 14;
        for (int i = 0; i < sw.size(); i++) {
            WheelPayloads.Entry e = sw.get(i);
            StoneTree.Node n = StoneTree.of(Stone.values()[e.stone()]).nodes.get(e.node());
            int col = STONE_RGB[e.stone()];
            float py = y + i * (ROW_H + 6);
            float in = ShardGfx.easeOutCubic((now - sectionAt - i * 45) / 300F);
            boolean hov = mx > x && mx < x + w && my > py && my < py + ROW_H && my > 40;
            card(g, x + (1 - in) * 30, py, w, ROW_H, col, hov, a * in);
            if (e.toggled()) {
                ShardGfx.additive(true);
                ShardGfx.glow(g, x + 18, py + ROW_H / 2, 18, col, (0.3F + 0.12F * Mth.sin(t * 3 + i)) * a);
                ShardGfx.additive(false);
            }
            renderIcon(g, stoneItem(e.stone()), x + 10, py + ROW_H / 2 - 8, a);
            text(g, n == null ? Component.literal(e.node()) : n.displayName(), x + 32, py + ROW_H / 2 - 4, 0.9F, ShardGfx.alpha(e.toggled() ? 0xFFFFFF : 0xB0B4CC, a), false);
            // the switch itself: a pill that slides, lit in the stone's colour when on
            float sx = x + w - 34, sy = py + ROW_H / 2 - 6;
            g.fill((int) sx, (int) sy, (int) sx + 24, (int) sy + 12, ShardGfx.alpha(e.toggled() ? ShardGfx.darken(col, 0.3F) : 0x262838, a));
            g.renderOutline((int) sx, (int) sy, 24, 12, ShardGfx.alpha(e.toggled() ? ShardGfx.lighten(col, 0.3F) : 0x4A4E66, a));
            float knob = e.toggled() ? sx + 13 : sx + 1;
            g.fill((int) knob, (int) sy + 1, (int) knob + 10, (int) sy + 11, ShardGfx.alpha(e.toggled() ? 0xFFFFFF : 0x8A8EA8, a));
        }
        return 14 + sw.size() * (ROW_H + 6);
    }

    private float renderSouls(GuiGraphics g, int mx, int my, long now, float t, float x, float y, float w, float a) {
        List<net.minecraft.nbt.CompoundTag> jar = com.infinitystones.tensura.soul.SoulNet.jar.entries();
        int col = STONE_RGB[Stone.SOUL.ordinal()];
        float bw = Math.min((w - 10) / 2, 220), bh = 44;
        if (fallenPets()) { // second card: the fallen companions' holographic menu (Reincarnate Companion)
            float px = soulCapture() ? x + bw + 10 : x;
            int pc = STONE_RGB[Stone.REALITY.ordinal()];
            boolean ph = mx > px && mx < px + bw && my > y && my < y + bh && my > 40;
            card(g, px, y, bw, bh, pc, ph, a);
            ShardGfx.additive(true);
            ShardGfx.glow(g, px + 20, y + bh / 2, 24, pc, (0.25F + 0.1F * Mth.sin(t * 2 + 1)) * a);
            ShardGfx.additive(false);
            renderIcon(g, new ItemStack(Items.BONE), px + 12, y + bh / 2 - 8, a);
            text(g, Component.translatable("infinity.panel.pets.open").withStyle(ChatFormatting.BOLD), px + 36, y + 10, 0.85F, ShardGfx.alpha(0xFFFFFF, a), false);
            text(g, Component.translatable("infinity.panel.pets.sub"), px + 36, y + 25, 0.7F, ShardGfx.alpha(0xD8B0B4, a), false);
            if (!soulCapture()) return bh + 20;
        }
        boolean hov = mx > x && mx < x + bw && my > y && my < y + bh && my > 40;
        card(g, x, y, bw, bh, col, hov, a);
        ShardGfx.additive(true);
        ShardGfx.glow(g, x + 20, y + bh / 2, 24, col, (0.25F + 0.1F * Mth.sin(t * 2)) * a);
        ShardGfx.additive(false);
        renderIcon(g, new ItemStack(Items.SOUL_LANTERN), x + 12, y + bh / 2 - 8, a);
        text(g, Component.translatable("infinity.panel.souls.open").withStyle(ChatFormatting.BOLD), x + 36, y + 10, 0.95F, ShardGfx.alpha(0xFFFFFF, a), false);
        text(g, Component.translatable("infinity.panel.souls.count", jar.size()), x + 36, y + 25, 0.75F, ShardGfx.alpha(0xC8B8A8, a), false);
        y += bh + 10;
        if (jar.isEmpty()) {
            text(g, Component.translatable("infinity.panel.souls.empty"), x + w / 2, y + 30, 0.9F, ShardGfx.alpha(0x8088A8, a), true);
            return bh + 80;
        }
        int cols = Math.max(1, (int) (w / 130));
        for (int i = 0; i < jar.size(); i++) {
            float px = x + (i % cols) * 130, py = y + (i / cols) * 16;
            float in = ShardGfx.easeOutCubic((now - sectionAt - i * 25) / 260F);
            ShardGfx.additive(true);
            ShardGfx.disc(g, px + 4, py + 4, 1.6F, ShardGfx.alpha(col, (0.6F + 0.4F * Mth.sin(t * 2.4F + i)) * a * in));
            ShardGfx.additive(false);
            text(g, Component.literal(jar.get(i).getString("name")), px + 10, py, 0.8F, ShardGfx.alpha(0xE0D6CC, a * in), false);
        }
        return bh + 10 + ((jar.size() + cols - 1) / cols) * 16;
    }

    // ------------------------------------------------------------ gauntlet skins (user 13/12)

    private static final int SKIN_W = 104, SKIN_H = 118;

    private ItemStack wornGauntlet() {
        return minecraft == null || minecraft.player == null ? ItemStack.EMPTY : com.infinitystones.tensura.client.render.WornGauntlet.find(minecraft.player, true);
    }

    private static List<com.infinitystones.tensura.gauntlet.GauntletSkin> skins() {
        return java.util.Arrays.stream(com.infinitystones.tensura.gauntlet.GauntletSkin.values()).filter(k -> k.ready).toList();
    }

    private float renderSkins(GuiGraphics g, int mx, int my, long now, float t, float x, float y, float w, float a) {
        ItemStack worn = wornGauntlet();
        var mine = com.infinitystones.tensura.gauntlet.GauntletSkin.of(worn);
        text(g, Component.translatable("infinity.panel.skins.sub"), x, y, 0.75F, ShardGfx.alpha(0xA8ACC8, a), false);
        y += 14;
        List<com.infinitystones.tensura.gauntlet.GauntletSkin> list = skins();
        int cols = Math.max(1, (int) ((w + 10) / (SKIN_W + 10)));
        for (int i = 0; i < list.size(); i++) {
            var k = list.get(i);
            float px = x + (i % cols) * (SKIN_W + 10), py = y + (i / cols) * (SKIN_H + 10);
            float in = ShardGfx.easeOutCubic((now - sectionAt - i * 50) / 300F);
            boolean hov = mx > px && mx < px + SKIN_W && my > py && my < py + SKIN_H && my > 40, on = k == mine;
            int col = on ? 0xE9C25A : 0x8FA8FF;
            card(g, px, py + (1 - in) * 20, SKIN_W, SKIN_H, col, hov || on, a * in);
            if (on) {
                ShardGfx.additive(true);
                ShardGfx.glow(g, px + SKIN_W / 2F, py + 52, 46, col, (0.22F + 0.08F * Mth.sin(t * 2.2F)) * a * in);
                ShardGfx.additive(false);
            }
            if (a * in > 0.3F) { // the real gauntlet, in this skin, slowly turning (its gems too)
                ItemStack shown = worn.copy();
                shown.set(com.infinitystones.tensura.gauntlet.GauntletSkin.COMPONENT.get(), k.id);
                g.pose().pushPose();
                g.pose().translate(px + SKIN_W / 2F, py + 52 + (1 - in) * 20, 120);
                g.pose().scale(4.4F, 4.4F, 4.4F);
                g.pose().mulPose(com.mojang.math.Axis.YP.rotation(t * 0.6F + i * 0.8F));
                g.renderItem(shown, -8, -8);
                g.pose().popPose();
            }
            text(g, Component.translatable("infinity.skin." + k.id).withStyle(ChatFormatting.BOLD), px + SKIN_W / 2F, py + SKIN_H - 26, 0.85F, ShardGfx.alpha(on ? 0xFFE7A0 : 0xFFFFFF, a * in), true);
            text(g, Component.translatable(on ? "infinity.panel.skins.on" : "infinity.panel.skins.pick"), px + SKIN_W / 2F, py + SKIN_H - 13, 0.7F, ShardGfx.alpha(on ? 0xE9C25A : 0x8088A8, a * in), true);
        }
        return 14 + ((list.size() + cols - 1) / cols) * (SKIN_H + 10);
    }

    private static ItemStack stoneItem(int stone) {
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("infinity", Stone.values()[Mth.clamp(stone, 0, 5)].key + "_stone")));
    }

    // ------------------------------------------------------------ shared pieces

    private void card(GuiGraphics g, float x, float y, float w, float h, int rgb, boolean hov, float a) {
        if (a <= 0.01F) return;
        if (hov) {
            ShardGfx.additive(true);
            ShardGfx.glow(g, x + w / 2, y + h / 2, Math.max(w, h) * 0.6F, rgb, 0.12F * a);
            ShardGfx.additive(false);
        }
        g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), ShardGfx.alpha(0x0C0D1A, (hov ? 0.95F : 0.85F) * a));
        ShardGfx.gradient(g, x, y, w, Math.min(28, h), ShardGfx.alpha(rgb, (hov ? 0.22F : 0.12F) * a), ShardGfx.alpha(rgb, 0));
        g.renderOutline((int) x, (int) y, (int) w, (int) h, ShardGfx.alpha(hov ? ShardGfx.lighten(rgb, 0.4F) : ShardGfx.darken(rgb, 0.35F), a));
    }

    private void renderIcon(GuiGraphics g, ItemStack st, float x, float y, float a) {
        if (a < 0.3F) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.renderItem(st, 0, 0);
        g.pose().popPose();
    }

    private void text(GuiGraphics g, Component c, float x, float y, float scale, int color, boolean centered) {
        if ((color >>> 24) < 6) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, centered ? -font.width(c) / 2 : 0, 0, color, true);
        g.pose().popPose();
    }

    private void play(SoundEvent s, float pitch, float vol) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, vol));
    }

    // ------------------------------------------------------------ input

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (renaming >= 0 && renameBox.isMouseOver(mx, my)) return super.mouseClicked(mx, my, button);
        if (renaming >= 0) finishRename(true);
        if (button != 0) return super.mouseClicked(mx, my, button);
        long now = System.currentTimeMillis();
        int hit = mx >= 0 && mx < SIDE_W ? (int) Math.floor((my - 52) / 26) : -1;
        if (hit >= 0 && hit < sections.size() && my - 52 - hit * 26 < 22) {
            Section s = sections.get(hit);
            if (s != current) {
                current = s; sectionAt = now; scroll = scrollTarget = 0; armed = -1;
                play(SoundEvents.AMETHYST_BLOCK_STEP, 1.3F, 0.6F);
                play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F, 0.25F);
            }
            return true;
        }
        float x = SIDE_W + 18, y = 40 - scroll, w = width - x - 16;
        if (my < 40) return super.mouseClicked(mx, my, button);
        switch (current) {
            case OVERVIEW -> {
                float cw = Math.min(220, (w - 12) / 2), chh = 72;
                int i = 0;
                for (Section s : new Section[]{Section.POWERS, Section.CONSTRUCTS, Section.GEMS, Section.SOULS}) {
                    if (!sections.contains(s)) continue;
                    float px = x + (i % 2) * (cw + 12), py = y + (i / 2) * (chh + 12);
                    if (mx > px && mx < px + cw && my > py && my < py + chh) {
                        current = s; sectionAt = now; scroll = scrollTarget = 0;
                        play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 0.35F);
                        return true;
                    }
                    i++;
                }
            }
            case CONSTRUCTS -> {
                y += 14;
                List<Integer> order = constructOrder();
                int cols = columns(w);
                for (int k = 0; k < order.size(); k++) {
                    int idx = order.get(k);
                    float px = x + (k % cols) * (CARD_W + 10), py = y + (k / cols) * (CARD_H + 10);
                    float[][] bs = constructButtons(px, py);
                    for (int b = 0; b < 4; b++) {
                        float[] r = bs[b];
                        if (!(mx > r[0] && mx < r[0] + r[2] && my > r[1] && my < r[1] + r[3])) continue;
                        switch (b) {
                            case 0 -> { PacketDistributor.sendToServer(new WheelPayloads.ConstructAction(5, idx, "")); play(SoundEvents.BEACON_ACTIVATE, 1.6F, 0.4F); onClose(); }
                            case 1 -> { startRename(idx); play(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.3F); }
                            case 2 -> {
                                if (armed == idx && now - armedAt < 2600) {
                                    PacketDistributor.sendToServer(new WheelPayloads.ConstructAction(7, idx, ""));
                                    armed = -1;
                                    play(SoundEvents.GLASS_BREAK, 1.3F, 0.5F);
                                } else { armed = idx; armedAt = now; play(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7F, 0.4F); }
                            }
                            default -> {
                                PacketDistributor.sendToServer(new WheelPayloads.ConstructAction(12, idx, ""));
                                play(SoundEvents.AMETHYST_BLOCK_CHIME, WheelPayloads.constructs.fav(idx) ? 0.8F : 1.8F, 0.45F);
                            }
                        }
                        return true;
                    }
                }
            }
            case POWERS -> {
                y += 14;
                List<WheelPayloads.Entry> sw = switches();
                for (int i = 0; i < sw.size(); i++) {
                    float py = y + i * (ROW_H + 6);
                    if (mx > x && mx < x + w && my > py && my < py + ROW_H) {
                        WheelPayloads.Entry e = sw.get(i);
                        com.infinitystones.tensura.client.wheel.WheelActions.activate(e.stone(), e.node(), 0);
                        play(e.toggled() ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE, 1.6F, 0.35F);
                        return true;
                    }
                }
            }
            case SOULS -> {
                float bw = Math.min((w - 10) / 2, 220);
                float px = soulCapture() ? x + bw + 10 : x;
                if (fallenPets() && mx > px && mx < px + bw && my > y && my < y + 44) {
                    PacketDistributor.sendToServer(new WheelPayloads.Use(Stone.REALITY.ordinal(), "reincarnate_pet", 0)); // the server checks it and opens the menu
                    play(SoundEvents.SOUL_ESCAPE.value(), 1.2F, 0.5F);
                    return true;
                }
                if (soulCapture() && mx > x && mx < x + bw && my > y && my < y + 44) {
                    // same path as the power's right-click: the server checks it and answers with the jar menu
                    PacketDistributor.sendToServer(new WheelPayloads.Use(Stone.SOUL.ordinal(), "soul_capture", 2));
                    play(SoundEvents.SOUL_ESCAPE.value(), 0.9F, 0.5F);
                    return true;
                }
            }
            case SKINS -> {
                y += 14;
                List<com.infinitystones.tensura.gauntlet.GauntletSkin> list = skins();
                int cols = Math.max(1, (int) ((w + 10) / (SKIN_W + 10)));
                for (int i = 0; i < list.size(); i++) {
                    float px = x + (i % cols) * (SKIN_W + 10), py = y + (i / cols) * (SKIN_H + 10);
                    if (mx > px && mx < px + SKIN_W && my > py && my < py + SKIN_H) {
                        PacketDistributor.sendToServer(new com.infinitystones.tensura.gauntlet.GauntletSkin.Pick(list.get(i).id));
                        play(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.1F, 0.5F);
                        play(SoundEvents.BEACON_POWER_SELECT, 1.6F, 0.3F);
                        return true;
                    }
                }
            }
            case GEMS -> {
                if (mx > x && mx < x + 150 && my > y && my < y + 22) { if (minecraft != null) minecraft.setScreen(ShardMenuScreen.mine(null)); return true; }
                y += 32;
                long nowT = ShardClientState.list().now() + ShardClientState.listAge() / 50L;
                var gems = ShardClientState.list().gems().stream().filter(i -> i.infinite() || i.expiry() > nowT).toList();
                for (int i = 0; i < gems.size(); i++) {
                    float py = y + i * (GEM_H + 8);
                    if (mx > x && mx < x + w && my > py && my < py + GEM_H) {
                        play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.35F);
                        if (minecraft != null) minecraft.setScreen(ShardMenuScreen.mine(gems.get(i).id()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx > SIDE_W) { scrollTarget -= (float) sy * 30; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (renaming >= 0) {
            if (key == 257 || key == 335) { finishRename(true); return true; }  // Enter
            if (key == 256) { finishRename(false); return true; }              // Esc cancels the rename only
            return renameBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
        }
        if (minecraft != null && ControlPanelKeys.PANEL.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void onClose() {
        play(SoundEvents.AMETHYST_BLOCK_STEP, 0.8F, 0.4F);
        super.onClose();
    }
}
