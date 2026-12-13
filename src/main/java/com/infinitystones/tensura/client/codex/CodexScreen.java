package com.infinitystones.tensura.client.codex;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.client.render.GlowFx;
import com.infinitystones.tensura.client.wheel.GauntletGemsScreen;
import com.infinitystones.tensura.client.wheel.StoneTreeScreen;
import com.infinitystones.tensura.client.wheel.WheelKeys;
import com.infinitystones.tensura.skill.GauntletStones;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneData;
import com.infinitystones.tensura.skill.StoneProgress;
import com.infinitystones.tensura.skill.StoneTree;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Infinity Codex: the mod's own menu (its own key, O by default). A cosmic tome in gold and the six stone colours,
 * with five chapters: the Stones (opens each stone's unlock tree), the Gauntlet, the Guardians (bestiary), the Codex
 * (in-game guide) and Info (integrations and controls). Works with or without Tensura.
 */
public class CodexScreen extends Screen {
    enum Tab { STONES, GAUNTLET, GUARDIANS, CODEX, INFO }

    static final int GOLD = 0xFFE8B64C, GOLD_DIM = 0xFF8A6A2A, INK = 0xF0090816, INK2 = 0xF0141228, TEXT = 0xFFE9E4D4, MUTED = 0xFF9A93B0;
    static final String[] CHAPTERS = {"start", "stones", "tree", "gauntlet", "snap", "residue", "guardians", "rituals", "fear", "mini_gems", "create"};

    private static Tab lastTab = Tab.STONES;
    private static int lastChapter = 0;

    private Tab tab = lastTab;
    private int chapter = lastChapter;
    private float scroll, maxScroll;
    private String guardian; // open bestiary page, null = grid
    private int x0, y0, w, h;
    private float time;
    private final Map<String, LivingEntity> models = new HashMap<>();

    public CodexScreen() { super(Component.translatable("infinity.codex.title")); }

    @Override protected void init() {
        w = Math.min(width - 24, 460);
        h = Math.min(height - 24, 270);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
        PacketDistributor.sendToServer(new StoneData.Request());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void removed() { lastTab = tab; lastChapter = chapter; }

    // ------------------------------------------------------------------ frame

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        time += pt;
        renderBackground(g, mx, my, pt);
        frame(g);
        tabs(g, mx, my);
        int cx = x0 + 34, cy = y0 + 26, cw = w - 44, ch = h - 36;
        g.enableScissor(cx, cy, cx + cw, cy + ch);
        switch (tab) {
            case STONES -> stones(g, cx, cy, cw, ch, mx, my);
            case GAUNTLET -> gauntlet(g, cx, cy, cw, ch, mx, my);
            case GUARDIANS -> guardians(g, cx, cy, cw, ch, mx, my);
            case CODEX -> codex(g, cx, cy, cw, ch, mx, my);
            case INFO -> info(g, cx, cy, cw, ch, mx, my);
        }
        g.disableScissor();
        if (hoverTip != null) { g.renderComponentTooltip(font, hoverTip, mx, my); hoverTip = null; }
    }

    private List<Component> hoverTip;

    private void frame(GuiGraphics g) {
        g.fillGradient(x0, y0, x0 + w, y0 + h, INK, INK2);
        // drifting starfield
        long seed = 1469598103934665603L;
        for (int i = 0; i < 90; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float fx = ((seed >>> 33) & 0xFFFF) / 65535F, fy = ((seed >>> 17) & 0xFFFF) / 65535F;
            float tw = 0.5F + 0.5F * Mth.sin(time * 0.05F + i * 1.7F);
            int sx = x0 + 2 + (int) (((fx * w) + time * 0.04F * (1 + i % 3)) % (w - 4)), sy = y0 + 2 + (int) (fy * (h - 4));
            int a = (int) (40 + 140 * tw);
            g.fill(sx, sy, sx + (i % 11 == 0 ? 2 : 1), sy + (i % 11 == 0 ? 2 : 1), a << 24 | (i % 6 == 0 ? Stone.values()[(i / 6) % 6].color() & 0xFFFFFF : 0xFFFFFF));
        }
        // gold double border
        border(g, x0, y0, w, h, GOLD);
        border(g, x0 + 3, y0 + 3, w - 6, h - 6, GOLD_DIM);
        // six-stone corner jewels
        Stone[] st = Stone.values();
        int[][] corners = {{x0, y0}, {x0 + w, y0}, {x0, y0 + h}, {x0 + w, y0 + h}};
        for (int i = 0; i < 4; i++) jewel(g, corners[i][0], corners[i][1], st[i].color());
        jewel(g, x0 + w / 2, y0, st[4].color());
        jewel(g, x0 + w / 2, y0 + h, st[5].color());
        // title plate
        Component title = Component.translatable("infinity.codex.title").withStyle(ChatFormatting.BOLD);
        int tw = font.width(title) + 16;
        g.fill(x0 + (w - tw) / 2, y0 + 6, x0 + (w + tw) / 2, y0 + 19, 0xC0000000);
        g.drawCenteredString(font, title, x0 + w / 2, y0 + 9, GOLD);
        for (int i = 0; i < 6; i++) { // rainbow underline of the six stones
            int sx = x0 + (w - tw) / 2 + i * tw / 6;
            g.fill(sx, y0 + 19, sx + tw / 6, y0 + 20, 0xFF000000 | st[i].color());
        }
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static void jewel(GuiGraphics g, int x, int y, int rgb) {
        g.fill(x - 3, y - 3, x + 3, y + 3, GOLD);
        g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF000000 | rgb);
        g.fill(x - 1, y - 2, x, y - 1, 0xA0FFFFFF);
    }

    private void glow(GuiGraphics g, float x, float y, float size, int rgb, float a) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        g.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, a);
        g.pose().pushPose();
        g.pose().translate(x - size / 2, y - size / 2, 0);
        g.pose().scale(size / 64F, size / 64F, 1);
        g.blit(GlowFx.HALO, 0, 0, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------ tabs

    private static final Tab[] TABS = Tab.values();

    private ItemStack tabIcon(Tab t) {
        return switch (t) {
            case STONES -> new ItemStack(GauntletStones.gem(Stone.SPACE));
            case GAUNTLET -> new ItemStack(GauntletStones.gauntletItem());
            case GUARDIANS -> new ItemStack(item("titan_core", Items.WITHER_SKELETON_SKULL));
            case CODEX -> new ItemStack(Items.ENCHANTED_BOOK);
            case INFO -> new ItemStack(Items.COMPASS);
        };
    }

    private static net.minecraft.world.item.Item item(String path, net.minecraft.world.item.Item fallback) {
        var id = InfinityStones.id(path);
        return BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : fallback;
    }

    private void tabs(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < TABS.length; i++) {
            int tx = x0 + 8, ty = y0 + 28 + i * 26;
            boolean sel = TABS[i] == tab, hov = in(mx, my, tx, ty, 22, 22);
            g.fill(tx, ty, tx + 22, ty + 22, sel ? 0xE0302448 : hov ? 0xC0201A34 : 0xA0100C1E);
            border(g, tx, ty, 22, 22, sel ? GOLD : GOLD_DIM);
            if (sel) glow(g, tx + 11, ty + 11, 34, 0xE8B64C, 0.35F + 0.1F * Mth.sin(time * 0.15F));
            g.renderItem(tabIcon(TABS[i]), tx + 3, ty + 3);
            if (hov) hoverTip = List.of(Component.translatable("infinity.codex.tab." + TABS[i].name().toLowerCase()).withStyle(s -> s.withColor(GOLD)));
        }
    }

    // ------------------------------------------------------------------ STONES: the orrery

    private void stones(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        var p = minecraft.player;
        // the ring stays clear of the tally (bottom right) and the hint (bottom left)
        int cx = x + w / 2, cy = y + h / 2 - 4;
        float r = Math.min(w, h) * 0.32F;
        int learnedN = 0, bought = 0, total = 0;
        // orbit ring
        for (int i = 0; i < 120; i++) {
            float a = i / 120F * Mth.TWO_PI;
            g.fill((int) (cx + Mth.cos(a) * r), (int) (cy + Mth.sin(a) * r), (int) (cx + Mth.cos(a) * r) + 1, (int) (cy + Mth.sin(a) * r) + 1, 0x60E8B64C);
        }
        Stone hovered = null;
        for (Stone s : Stone.values()) {
            float a = s.ordinal() / 6F * Mth.TWO_PI - Mth.HALF_PI + time * 0.004F;
            float sx = cx + Mth.cos(a) * r, sy = cy + Mth.sin(a) * r;
            boolean learned = StoneProgress.learned(p, s), held = s.isHeldBy(p);
            if (learned) learnedN++;
            int[] c = counts(p, s);
            bought += c[0]; total += c[1];
            boolean hov = Mth.square(mx - sx) + Mth.square(my - sy) < 15 * 15;
            if (hov) hovered = s;
            if (learned) glow(g, sx, sy, hov ? 62 : 44 + 4 * Mth.sin(time * 0.1F + s.ordinal()), s.color(), held ? 0.9F : 0.5F);
            g.pose().pushPose();
            g.pose().translate(sx - 12, sy - 12, 0);
            g.pose().scale(1.5F, 1.5F, 1);
            g.renderItem(new ItemStack(GauntletStones.gem(s)), 0, 0);
            g.pose().popPose();
            if (!learned) {
                g.pose().pushPose(); g.pose().translate(0, 0, 200);
                g.fill((int) sx - 12, (int) sy - 12, (int) sx + 12, (int) sy + 12, 0xD0050410);
                g.drawCenteredString(font, "?", (int) sx, (int) sy - 4, MUTED);
                g.pose().popPose();
            }
            if (learned && c[1] > 0) { // progress arc under the stone
                int bw = 24, fillW = bw * c[0] / c[1];
                g.fill((int) sx - bw / 2, (int) sy + 15, (int) sx + bw / 2, (int) sy + 17, 0xA0000000);
                g.fill((int) sx - bw / 2, (int) sy + 15, (int) sx - bw / 2 + fillW, (int) sy + 17, 0xFF000000 | s.color());
            }
        }
        // centre: the gauntlet and the tally
        glow(g, cx, cy, 70, 0xE8B64C, 0.25F + 0.08F * Mth.sin(time * 0.08F));
        g.pose().pushPose();
        g.pose().translate(cx - 16, cy - 20, 0);
        g.pose().scale(2F, 2F, 1);
        g.renderItem(new ItemStack(GauntletStones.gauntletItem()), 0, 0);
        g.pose().popPose();
        Component cnt = Component.translatable("infinity.codex.stones.count", learnedN), nodes = Component.translatable("infinity.codex.stones.nodes", bought, total);
        g.drawString(font, cnt, x + w - 2 - font.width(cnt), y + h - 21, GOLD, false);
        g.drawString(font, nodes, x + w - 2 - font.width(nodes), y + h - 10, MUTED, false);
        g.drawString(font, Component.translatable("infinity.codex.stones.hint"), x + 2, y + h - 10, MUTED, false);
        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(stoneName(hovered));
            boolean learned = StoneProgress.learned(p, hovered);
            tip.add(Component.translatable(hovered.isHeldBy(p) ? "infinity.codex.stones.held" : learned ? "infinity.codex.stones.learned" : "infinity.codex.stones.unknown")
                    .withStyle(hovered.isHeldBy(p) ? ChatFormatting.GREEN : learned ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            if (learned) {
                int[] c = counts(p, hovered);
                tip.add(Component.translatable("infinity.codex.stones.progress", c[0], c[1]).withStyle(ChatFormatting.GRAY));
                tip.add(Component.translatable("infinity.codex.stones.open").withStyle(ChatFormatting.GOLD));
            } else tip.add(Component.translatable("infinity.codex.stones.find").withStyle(ChatFormatting.DARK_GRAY));
            hoverTip = tip;
        }
        stoneHover = hovered;
    }

    private Stone stoneHover;

    /** Public nodes only: {bought, buyable}. Hidden powers never show up in any count. */
    private static int[] counts(net.minecraft.world.entity.player.Player p, Stone s) {
        int b = 0, t = 0;
        var bought = StoneProgress.bought(p, s);
        for (StoneTree.Node n : StoneTree.of(s).nodes.values()) {
            if (n.cost() == null || n.upper() || com.infinitystones.tensura.skill.ModGate.missing(n)) continue; // a partner mod's power only counts when that mod is installed
            t++;
            if (bought.contains(n.id())) b++;
        }
        return new int[]{b, t};
    }

    private static Component stoneName(Stone s) {
        return Component.translatable("infinity.skill." + s.key + "_stone").withStyle(st -> st.withColor(s.color()).withBold(true));
    }

    // ------------------------------------------------------------------ GAUNTLET

    private boolean gemsButton;

    private void gauntlet(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        var p = minecraft.player;
        ItemStack gl = GauntletStones.primary(p);
        int lx = x + 70, ly = y + h / 2 - 10;
        glow(g, lx, ly, 110, 0xE8B64C, gl.isEmpty() ? 0.12F : 0.35F + 0.08F * Mth.sin(time * 0.08F));
        g.pose().pushPose();
        g.pose().translate(lx - 32, ly - 32, 0);
        g.pose().scale(4F, 4F, 1);
        g.renderItem(gl.isEmpty() ? new ItemStack(GauntletStones.gauntletItem()) : gl, 0, 0);
        g.pose().popPose();
        if (gl.isEmpty()) g.drawCenteredString(font, Component.translatable("infinity.codex.gauntlet.none"), lx, ly + 40, MUTED);

        int rx = x + 150, ry = y + 10;
        g.drawString(font, Component.translatable("infinity.codex.gauntlet.sockets").withStyle(ChatFormatting.BOLD), rx, ry, GOLD, false);
        ry += 14;
        for (Stone s : Stone.values()) {
            boolean in = !gl.isEmpty() && GauntletStones.has(gl, s);
            g.fill(rx, ry, rx + 10, ry + 10, 0xFF000000 | (in ? s.color() : 0x2A2638));
            border(g, rx, ry, 10, 10, in ? GOLD : GOLD_DIM);
            g.drawString(font, stoneName(s), rx + 15, ry + 1, 0xFFFFFFFF, false);
            g.drawString(font, Component.translatable(in ? "infinity.codex.gauntlet.set" : "infinity.codex.gauntlet.empty"), rx + 130, ry + 1, in ? 0xFF7CE07C : MUTED, false);
            ry += 14;
        }
        ry += 6;
        long burn = StoneData.burnLeftClient(minecraft.level.getGameTime());
        boolean complete = !gl.isEmpty() && GauntletStones.isComplete(gl);
        g.drawString(font, Component.translatable("infinity.codex.gauntlet.snap").withStyle(ChatFormatting.BOLD), rx, ry, GOLD, false);
        ry += 12;
        Component snap = burn > 0
                ? Component.translatable("infinity.codex.gauntlet.burned", String.format("%d:%02d", burn / 20 / 60, burn / 20 % 60)).withStyle(ChatFormatting.RED)
                : complete ? Component.translatable("infinity.codex.gauntlet.ready").withStyle(ChatFormatting.GREEN)
                : Component.translatable("infinity.codex.gauntlet.needs_all").withStyle(ChatFormatting.GRAY);
        g.drawString(font, snap, rx, ry, 0xFFFFFFFF, false);
        ry += 16;
        gemsButton = !gl.isEmpty() && button(g, rx, ry, 140, Component.translatable("infinity.codex.gauntlet.open_gems"), mx, my);
    }

    private boolean button(GuiGraphics g, int x, int y, int w, Component label, int mx, int my) {
        boolean hov = in(mx, my, x, y, w, 16);
        g.fill(x, y, x + w, y + 16, hov ? 0xE0403060 : 0xC0201A34);
        border(g, x, y, w, 16, hov ? GOLD : GOLD_DIM);
        g.drawCenteredString(font, label, x + w / 2, y + 4, hov ? 0xFFFFF0C0 : TEXT);
        lastButton = new int[]{x, y, w};
        return true;
    }

    private int[] lastButton;

    // ------------------------------------------------------------------ GUARDIANS (bestiary)

    private static final Map<String, Stone> GUARDS = new java.util.LinkedHashMap<>();
    static {
        GUARDS.put("hollow_warden", null);
        GUARDS.put("titan", Stone.POWER);
        GUARDS.put("clockmaker", Stone.TIME);
        GUARDS.put("rift_warden", Stone.SPACE);
        GUARDS.put("crimson_weaver", Stone.REALITY);
        GUARDS.put("whispering_oracle", Stone.MIND);
    }

    private LivingEntity model(String id) {
        return models.computeIfAbsent(id, k -> {
            try {
                var type = BuiltInRegistries.ENTITY_TYPE.get(InfinityStones.id(k));
                Entity e = type.create(minecraft.level);
                return e instanceof LivingEntity le ? le : null;
            } catch (RuntimeException ex) { return null; }
        });
    }

    private void drawModel(GuiGraphics g, String id, int x1, int y1, int x2, int y2, int mx, int my, boolean known) {
        LivingEntity e = model(id);
        if (e == null) return;
        float hgt = Math.max(1F, e.getBbHeight());
        int scale = (int) Math.max(8, (y2 - y1) * 0.8F / hgt);
        if (!known) g.setColor(0.08F, 0.06F, 0.14F, 1F);
        try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, mx, my, e);
        } catch (RuntimeException ignored) {}
        g.setColor(1, 1, 1, 1);
    }

    private String guardHover;

    private void guardians(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        var p = minecraft.player;
        guardHover = null;
        if (guardian != null) { guardianPage(g, x, y, w, h, mx, my); return; }
        int cols = 3, cw = (w - 8) / cols, chh = (h - 8) / 2;
        int i = 0;
        for (var en : GUARDS.entrySet()) {
            String id = en.getKey();
            int cx = x + 2 + (i % cols) * cw, cy = y + 2 + (i / cols) * chh;
            boolean known = StoneData.defeated(p, id), hov = in(mx, my, cx, cy, cw - 4, chh - 4);
            int col = en.getValue() == null ? 0xE8B64C : en.getValue().color();
            g.fill(cx, cy, cx + cw - 4, cy + chh - 4, hov ? 0xC0241C3C : 0xA0120E22);
            border(g, cx, cy, cw - 4, chh - 4, hov ? GOLD : GOLD_DIM);
            g.fill(cx + 1, cy + chh - 7, cx + cw - 5, cy + chh - 5, 0xFF000000 | col);
            glow(g, cx + (cw - 4) / 2F, cy + (chh - 4) / 2F - 6, chh, col, known ? 0.35F : 0.1F);
            drawModel(g, id, cx + 4, cy + 4, cx + cw - 8, cy + chh - 22, mx, my, known);
            fitCentered(g, Component.translatable("entity.infinity." + id), cx + (cw - 4) / 2, cy + chh - 19, cw - 10, known ? 0xFFFFFFFF : MUTED);
            if (known) g.drawString(font, "✔", cx + cw - 14, cy + 4, 0xFF7CE07C, false);
            if (hov) guardHover = id;
            i++;
        }
    }

    private void guardianPage(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        var p = minecraft.player;
        boolean known = StoneData.defeated(p, guardian);
        Stone s = GUARDS.get(guardian);
        int col = s == null ? 0xE8B64C : s.color();
        glow(g, x + 70, y + h / 2F, 160, col, 0.3F + 0.06F * Mth.sin(time * 0.08F));
        drawModel(g, guardian, x + 6, y + 10, x + 134, y + h - 24, mx, my, true);
        int tx = x + 148, tw = w - 154, ty = y + 4;
        g.drawString(font, Component.translatable("entity.infinity." + guardian).withStyle(ChatFormatting.BOLD), tx, ty, col | 0xFF000000, false);
        ty += 11;
        g.drawString(font, Component.translatable("infinity.codex.boss." + guardian + ".title"), tx, ty, MUTED, false);
        ty += 14;
        String[] fields = {"stone", "temple", "ritual", "reward"};
        for (String f : fields) {
            g.drawString(font, Component.translatable("infinity.codex.boss.field." + f).withStyle(ChatFormatting.BOLD), tx, ty, GOLD, false);
            ty += 10;
            for (FormattedCharSequence line : font.split(Component.translatable("infinity.codex.boss." + guardian + "." + f), tw)) {
                g.drawString(font, line, tx, ty, TEXT, false);
                ty += 9;
            }
            ty += 4;
        }
        g.drawString(font, Component.translatable(known ? "infinity.codex.boss.defeated" : "infinity.codex.boss.undefeated")
                .withStyle(known ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY), tx, y + h - 12, 0xFFFFFFFF, false);
        backButton = in(mx, my, x + 4, y + h - 18, 50, 16);
        g.fill(x + 4, y + h - 18, x + 54, y + h - 2, backButton ? 0xE0403060 : 0xC0201A34);
        border(g, x + 4, y + h - 18, 50, 16, backButton ? GOLD : GOLD_DIM);
        g.drawCenteredString(font, Component.translatable("infinity.codex.back"), x + 29, y + h - 14, TEXT);
    }

    private boolean backButton;

    // ------------------------------------------------------------------ CODEX (in-game guide)

    private List<String> chapters() {
        List<String> out = new ArrayList<>();
        for (String c : CHAPTERS) if (!c.equals("create") || ModList.get().isLoaded("create")) out.add(c);
        return out;
    }

    private void codex(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        List<String> ch = chapters();
        chapter = Mth.clamp(chapter, 0, ch.size() - 1);
        int listW = 110;
        g.fill(x, y, x + listW, y + h, 0x80000000);
        for (int i = 0; i < ch.size(); i++) {
            int ly = y + 4 + i * 14;
            boolean sel = i == chapter, hov = in(mx, my, x, ly - 2, listW, 13);
            if (sel) { g.fill(x, ly - 2, x + listW, ly + 11, 0xC0302448); g.fill(x, ly - 2, x + 2, ly + 11, GOLD); }
            else if (hov) g.fill(x, ly - 2, x + listW, ly + 11, 0x80201A34);
            g.drawString(font, Component.translatable("infinity.codex.chapter." + ch.get(i) + ".title"), x + 6, ly, sel ? GOLD : hov ? TEXT : MUTED, false);
        }
        int tx = x + listW + 10, tw = w - listW - 16;
        String id = ch.get(chapter);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String para : Component.translatable("infinity.codex.chapter." + id + ".body").getString().split("\n")) {
            if (para.isBlank()) { lines.add(FormattedCharSequence.EMPTY); continue; }
            lines.addAll(font.split(Component.literal(para), tw));
        }
        int titleH = 16, lineH = 10;
        maxScroll = Math.max(0, titleH + lines.size() * lineH - (h - 4));
        scroll = Mth.clamp(scroll, 0, maxScroll);
        int ty = y + 4 - (int) scroll;
        g.drawString(font, Component.translatable("infinity.codex.chapter." + id + ".title").withStyle(ChatFormatting.BOLD), tx, ty, GOLD, false);
        ty += titleH;
        for (FormattedCharSequence l : lines) { g.drawString(font, l, tx, ty, TEXT, false); ty += lineH; }
        if (maxScroll > 0) { // scrollbar
            int bh = Math.max(12, (int) ((h - 4) * (h - 4) / (float) (h - 4 + maxScroll)));
            int by = y + 2 + (int) ((h - 4 - bh) * scroll / maxScroll);
            g.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, 0x40FFFFFF);
            g.fill(x + w - 3, by, x + w - 1, by + bh, GOLD);
        }
    }

    // ------------------------------------------------------------------ INFO (integrations + controls)

    private boolean controlsButton;

    private void info(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        int ty = y + 4;
        String ver = ModList.get().getModContainerById(InfinityStones.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        g.drawString(font, Component.translatable("infinity.codex.info.version", ver).withStyle(ChatFormatting.BOLD), x + 4, ty, GOLD, false);
        ty += 16;
        g.drawString(font, Component.translatable("infinity.codex.info.integrations").withStyle(ChatFormatting.BOLD), x + 4, ty, GOLD, false);
        ty += 12;
        String[][] mods = {{"tensura", "Tensura"}, {"create", "Create"}, {"jei", "JEI"}, {"curios", "Curios"}, {"openpartiesandclaims", "Open Parties and Claims"}};
        for (String[] m : mods) {
            boolean on = ModList.get().isLoaded(m[0]);
            g.drawString(font, (on ? "● " : "○ ") + m[1], x + 8, ty, on ? 0xFF7CE07C : MUTED, false);
            g.drawString(font, Component.translatable("infinity.codex.info." + (on ? "active" : "absent")), x + 160, ty, on ? 0xFF7CE07C : MUTED, false);
            ty += 11;
        }
        ty += 8;
        g.drawString(font, Component.translatable("infinity.codex.info.keys").withStyle(ChatFormatting.BOLD), x + 4, ty, GOLD, false);
        ty += 12;
        for (KeyMapping k : new KeyMapping[]{CodexKeys.CODEX, WheelKeys.WHEEL}) {
            String name = Component.translatable(k.getName()).getString(); // long names are cut so they never run into the key
            if (font.width(name) > 148) name = font.plainSubstrByWidth(name, 148 - font.width("…")) + "…";
            g.drawString(font, name, x + 8, ty, TEXT, false);
            g.drawString(font, k.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW), x + 160, ty, 0xFFFFFFFF, false);
            ty += 11;
        }
        ty += 8;
        controlsButton = true;
        button(g, x + 4, ty, 160, Component.translatable("infinity.codex.info.controls"), mx, my);
    }

    // ------------------------------------------------------------------ input

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.6F)); }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, x0 + 8, y0 + 28 + i * 26, 22, 22)) {
                if (tab != TABS[i]) { tab = TABS[i]; scroll = 0; guardian = null; click(); }
                return true;
            }
        }
        var p = minecraft.player;
        switch (tab) {
            case STONES -> {
                if (stoneHover != null && StoneProgress.learned(p, stoneHover)) { click(); minecraft.setScreen(new StoneTreeScreen(stoneHover)); return true; }
            }
            case GAUNTLET -> {
                if (gemsButton && lastButton != null && in(mx, my, lastButton[0], lastButton[1], lastButton[2], 16)) { click(); minecraft.setScreen(new GauntletGemsScreen()); return true; }
            }
            case GUARDIANS -> {
                if (guardian != null && backButton) { guardian = null; click(); return true; }
                if (guardian == null && guardHover != null) { guardian = guardHover; click(); return true; }
            }
            case CODEX -> {
                List<String> ch = chapters();
                int cx = x0 + 34, cy = y0 + 26;
                for (int i = 0; i < ch.size(); i++) if (in(mx, my, cx, cy + 2 + i * 14, 110, 13)) { chapter = i; scroll = 0; click(); return true; }
            }
            case INFO -> {
                if (controlsButton && lastButton != null && in(mx, my, lastButton[0], lastButton[1], lastButton[2], 16)) { click(); minecraft.setScreen(new KeyBindsScreen(this, minecraft.options)); return true; }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == Tab.CODEX) { scroll = Mth.clamp(scroll - (float) sy * 18, 0, maxScroll); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (CodexKeys.CODEX.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    /** Centred text scaled down to fit maxW (boss names on the cards). */
    private void fitCentered(GuiGraphics g, Component text, int cx, int y, int maxW, int color) {
        int tw = font.width(text);
        if (tw <= maxW) { g.drawCenteredString(font, text, cx, y, color); return; }
        float k = maxW / (float) tw;
        g.pose().pushPose();
        g.pose().translate(cx, y + 4 * (1 - k), 0);
        g.pose().scale(k, k, 1);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }
}
