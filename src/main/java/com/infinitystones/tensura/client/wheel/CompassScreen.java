package com.infinitystones.tensura.client.wheel;

import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.ability.extra.space.CompassService;
import com.infinitystones.tensura.wheel.WheelClientState;
import com.infinitystones.tensura.wheel.WheelPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Search menu of the Space search power: pick a structure, biome, creature or dimension; the server finds the nearest
 * one, then Teleport / Open portal / Favourite use the normal destination requests of the same node.
 */
public final class CompassScreen extends Screen {
    private static final int W = 340, H = 214, LIST_W = 156, ROW = 13, TAB_W = 80;
    private static final String[] TABS = {"structure", "biome", "entity", "dimension"};
    private static final int DIM_TAB = 3;

    private static List<String> structures = List.of(), biomes = List.of();
    private static CompassService.Result last;
    private static int lastTab;

    private final int col;
    private final long openedAt = System.currentTimeMillis();
    private final List<ResourceLocation> dims = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private int tab = lastTab, dimIdx, scroll, selected = -1;
    private Integer fromX, fromZ; // a point picked on the map, instead of the player's position
    private EditBox search;
    private long favFlash = -1;

    public CompassScreen(int color) { this(color, null, null, null); }

    /** Opened from the world map: searches start from that point of that dimension. */
    public CompassScreen(int color, ResourceLocation dim, Integer x, Integer z) {
        super(Component.translatable("infinity.compass.title"));
        this.col = color;
        this.fromX = x; this.fromZ = z;
        if (dim != null) startDim = dim;
        last = null;
    }
    private ResourceLocation startDim;

    /** True when the player owns the power (the wheel only lists it then). */
    public static boolean available() {
        for (WheelPayloads.Entry e : WheelClientState.get().entries())
            if (e.stone() == Stone.SPACE.ordinal() && CompassService.NODE.equals(e.node()) && e.unlocked()) return true;
        return false;
    }

    public static void receive(CompassService.Lists l) { structures = l.structures(); biomes = l.biomes(); if (Minecraft.getInstance().screen instanceof CompassScreen s) s.refilter(); }
    public static void receive(CompassService.Result r) { last = r; }

    @Override public boolean isPauseScreen() { return false; }
    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override protected void init() {
        dims.clear();
        var mc = minecraft;
        if (mc != null && mc.getConnection() != null) {
            boolean fearTier = mc.player != null && (com.infinitystones.tensura.skill.StoneTier.has(mc.player, Stone.MIND) || com.infinitystones.tensura.skill.StoneTier.has(mc.player, Stone.SPACE));
            for (ResourceKey<Level> k : mc.getConnection().levels()) {
                if (!fearTier && k.location().equals(com.infinitystones.tensura.skill.ability.extra.fear.FearRealm.DIM.location())) continue;
                dims.add(k.location());
            }
        }
        dims.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        ResourceLocation here = startDim != null ? startDim : mc != null && mc.player != null ? mc.player.level().dimension().location() : Level.OVERWORLD.location();
        dimIdx = Math.max(0, dims.indexOf(here));
        String keep = search == null ? "" : search.getValue();
        search = new EditBox(font, left() + 12, top() + 52, LIST_W - 8, 12, Component.empty());
        search.setBordered(false);
        search.setMaxLength(40);
        search.setHint(Component.translatable("infinity.compass.search"));
        search.setValue(keep);
        search.setResponder(s -> { scroll = 0; selected = -1; refilter(); });
        addRenderableWidget(search);
        setInitialFocus(search);
        if (structures.isEmpty()) PacketDistributor.sendToServer(new CompassService.OpenReq(0));
        refilter();
        if (mc != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.1F, 0.3F));
    }

    // ------------------------------------------------------------ list

    private List<String> source() {
        return switch (tab) {
            case 0 -> structures;
            case 1 -> biomes;
            case 2 -> {
                List<String> l = new ArrayList<>();
                for (var t : BuiltInRegistries.ENTITY_TYPE) if (t.getCategory() != MobCategory.MISC) l.add(BuiltInRegistries.ENTITY_TYPE.getKey(t).toString());
                l.sort(null);
                yield l;
            }
            default -> dims.stream().map(ResourceLocation::toString).toList();
        };
    }

    private void refilter() {
        shown.clear();
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        for (String id : source()) if (q.isEmpty() || id.contains(q) || name(id).toLowerCase(Locale.ROOT).contains(q)) shown.add(id);
        shown.sort(java.util.Comparator.comparing((String id) -> name(id).toLowerCase(Locale.ROOT)).thenComparing(id -> id));
    }

    private String name(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return id;
        String key = switch (tab) {
            case 1 -> "biome." + rl.getNamespace() + "." + rl.getPath();
            case 2 -> "entity." + rl.getNamespace() + "." + rl.getPath();
            case 0 -> "structure." + rl.getNamespace() + "." + rl.getPath();
            default -> null;
        };
        if (tab == DIM_TAB) return DestinationScreen.dimName(rl);
        if (key != null && I18n.exists(key)) return I18n.get(key);
        String p = rl.getPath().substring(rl.getPath().lastIndexOf('/') + 1).replace('_', ' ');
        return p.isEmpty() ? id : Character.toUpperCase(p.charAt(0)) + p.substring(1);
    }

    private int rows() { return (H - 74) / ROW; }
    private ResourceLocation dim() { return dims.isEmpty() ? Level.OVERWORLD.location() : dims.get(dimIdx); }

    private void pick(int idx) {
        selected = idx;
        last = null;
        click(1.2F);
        if (tab == DIM_TAB) return; // a dimension needs no search: its default point
        var p = minecraft == null ? null : minecraft.player;
        int x = fromX != null ? fromX : p != null ? p.getBlockX() : 0, z = fromZ != null ? fromZ : p != null ? p.getBlockZ() : 0;
        PacketDistributor.sendToServer(new CompassService.Find(tab, shown.get(idx), dim().toString(), x, z));
    }

    // ------------------------------------------------------------ render

    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, (int) (0x70 * open()) << 24);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        float open = open();
        int x0 = left(), y0 = top();
        float pulse = 0.5F + 0.5F * Mth.sin(System.currentTimeMillis() / 380F);
        for (int i = 4; i >= 1; i--) g.fill(x0 - i, y0 - i, x0 + W + i, y0 + H + i, a((int) ((10 + 16 * pulse) * (5 - i)), col, open));
        g.fill(x0, y0, x0 + W, y0 + H, a(0xE0, 0x0A0A12, open));
        g.fill(x0, y0, x0 + W, y0 + 24, a(0x70, darken(col, 0.35F), open));
        g.fill(x0, y0 + 24, x0 + W, y0 + 25, a(0xFF, col, open));
        g.drawString(font, title.copy().withStyle(st -> st.withColor(lighten(col, 0.35F) & 0xFFFFFF)), x0 + 10, y0 + 8, 0xFFFFFFFF, true);
        if (tab != DIM_TAB) {
            Component in = Component.translatable("infinity.compass.in", DestinationScreen.dimName(dim()));
            int w = font.width(in) + 12;
            pill(g, x0 + W - 8 - w, y0 + 4, w, in, false, mx, my, open);
        }

        // tabs
        for (int t = 0; t < TABS.length; t++)
            pill(g, x0 + 8 + t * (TAB_W + 3), y0 + 30, TAB_W, Component.translatable("infinity.compass.tab." + TABS[t]), t == tab, mx, my, open);

        // search box + list
        int lx = x0 + 8, ly = y0 + 49;
        g.fill(lx, ly, lx + LIST_W, ly + 16, a(0xFF, search.isFocused() ? darken(col, 0.8F) : 0x2A2A36, open));
        g.fill(lx + 1, ly + 1, lx + LIST_W - 1, ly + 15, a(0xFF, 0x05050A, open));
        int listY = ly + 20;
        g.fill(lx, listY, lx + LIST_W, listY + rows() * ROW, a(0x90, 0x000000, open));
        if (shown.isEmpty()) g.drawString(font, Component.translatable("infinity.compass.empty"), lx + 6, listY + 4, 0xFF7E8496, false);
        for (int i = 0; i < rows() && i + scroll < shown.size(); i++) {
            int idx = i + scroll, ry = listY + i * ROW;
            boolean sel = idx == selected, hov = inside(mx, my, lx, ry, LIST_W, ROW);
            if (sel) {
                g.fill(lx, ry, lx + LIST_W, ry + ROW, a(0xB0, darken(col, 0.55F), open));
                g.fill(lx, ry, lx + 2, ry + ROW, a(0xFF, lighten(col, 0.4F), open));
            } else if (hov) g.fill(lx, ry, lx + LIST_W, ry + ROW, a(0x40, col, open));
            g.drawString(font, font.plainSubstrByWidth(name(shown.get(idx)), LIST_W - 12), lx + 6, ry + 3, sel ? 0xFFFFFFFF : 0xFFC8CCD8, false);
        }
        if (shown.size() > rows()) {
            int track = rows() * ROW, thumb = Math.max(10, track * rows() / shown.size());
            int ty = listY + (track - thumb) * scroll / Math.max(1, shown.size() - rows());
            g.fill(lx + LIST_W - 2, ty, lx + LIST_W, ty + thumb, a(0xC0, col, open));
        }

        // right side
        int rx = x0 + LIST_W + 20, ry0 = y0 + 52, rw = W - LIST_W - 28;
        if (fromX != null) {
            g.drawString(font, Component.translatable("infinity.compass.from_map", fromX, fromZ), x0 + 18 + font.width(title), y0 + 8, 0xFF6E7486, false);
        }
        if (selected < 0 || selected >= shown.size()) {
            int yy = ry0;
            for (FormattedCharSequence l : font.split(Component.translatable("infinity.compass.pick"), rw)) { g.drawString(font, l, rx, yy, 0xFF8A90A0, false); yy += 10; }
            super.render(g, mx, my, pt);
            return;
        }
        String id = shown.get(selected);
        int yy = ry0;
        for (FormattedCharSequence l : font.split(Component.literal(name(id)).withStyle(ChatFormatting.BOLD), rw)) { g.drawString(font, l, rx, yy, 0xFFFFFFFF, true); yy += 10; }
        g.drawString(font, font.plainSubstrByWidth(id, rw), rx, yy + 1, 0xFF6E7486, false);
        yy += 18;
        Component status;
        int sc = 0xFFB8BED0;
        if (tab == DIM_TAB) status = Component.translatable("infinity.dest.mode_default");
        else if (last == null) status = Component.translatable("infinity.compass.searching", "…");
        else status = switch (last.state()) {
            case CompassService.SEARCHING -> Component.translatable("infinity.compass.searching", last.extra());
            case CompassService.FOUND -> { sc = lighten(col, 0.5F) | 0xFF000000; yield Component.translatable("infinity.compass.found"); }
            case CompassService.CANNOT_HERE -> { sc = 0xFFE08080; yield Component.translatable("infinity.compass.cannot_here", DestinationScreen.dimName(dim())); }
            case CompassService.NONE_LOADED -> { sc = 0xFFE08080; yield Component.translatable("infinity.compass.not_loaded"); }
            default -> { sc = 0xFFE08080; yield Component.translatable("infinity.compass.not_found", DestinationScreen.dimName(dim())); }
        };
        for (FormattedCharSequence l : font.split(status, rw)) { g.drawString(font, l, rx, yy, sc, false); yy += 10; }
        if (suggestion() != null) {
            Component go = Component.translatable("infinity.compass.search_in", DestinationScreen.dimName(suggestion()));
            pill(g, rx, yy + 4, Math.min(rw, font.width(go) + 12), go, false, mx, my, open);
        }
        if (found()) {
            String coords = last.x() + (last.y() == Integer.MIN_VALUE ? "" : " " + last.y()) + " " + last.z();
            g.drawString(font, coords, rx, yy + 2, 0xFFFFFFFF, false);
            var p = minecraft == null ? null : minecraft.player;
            Component dist = p != null && p.level().dimension().location().toString().equals(last.dim())
                    ? Component.translatable("infinity.compass.distance", (int) Math.sqrt(Mth.square(p.getX() - last.x()) + Mth.square(p.getZ() - last.z())))
                    : Component.translatable("infinity.compass.elsewhere");
            g.drawString(font, dist, rx, yy + 13, 0xFF8A90A0, false);
        }
        boolean ready = found() || tab == DIM_TAB;
        boolean flash = System.currentTimeMillis() - favFlash < 1200;
        for (int b = 0; b < 3; b++)
            button(g, rx, btnY(b), rw, Component.translatable(b == 0 ? "infinity.compass.tp" : b == 1 ? "infinity.compass.portal" : flash ? "infinity.compass.fav_saved" : "infinity.compass.fav"), ready, mx, my, open);
        super.render(g, mx, my, pt);
    }

    /** The dimension the server says it can be found in, while it can't be here. */
    private ResourceLocation suggestion() {
        if (tab == DIM_TAB || last == null || last.state() != CompassService.CANNOT_HERE || last.dim().isEmpty()) return null;
        ResourceLocation s = ResourceLocation.tryParse(last.dim());
        return s != null && dims.contains(s) ? s : null;
    }

    private int statusBottom() { // y under the status lines, where the suggestion pill sits
        int rw = W - LIST_W - 28, yy = top() + 52;
        yy += font.split(Component.literal(name(shown.get(selected))).withStyle(ChatFormatting.BOLD), rw).size() * 10 + 18;
        Component st = Component.translatable("infinity.compass.cannot_here", DestinationScreen.dimName(dim()));
        return yy + font.split(st, rw).size() * 10 + 4;
    }

    private boolean found() { return tab != DIM_TAB && last != null && last.state() == CompassService.FOUND; }

    private static final int BTN_H = 16;
    private int btnY(int b) { return top() + H - 8 - (3 - b) * (BTN_H + 3) + 3; }

    private void button(GuiGraphics g, int x, int y, int w, Component text, boolean on, int mx, int my, float open) {
        boolean hov = on && inside(mx, my, x, y, w, BTN_H);
        g.fill(x, y, x + w, y + BTN_H, a(0xFF, !on ? 0x16161E : hov ? col : darken(col, 0.55F), open));
        if (on) g.fill(x, y + BTN_H - 1, x + w, y + BTN_H, a(0xFF, lighten(col, 0.5F), open));
        g.drawCenteredString(font, font.plainSubstrByWidth(text.getString(), w - 4), x + w / 2, y + 4, on ? 0xFFFFFFFF : 0xFF5A5E6A);
    }

    private void pill(GuiGraphics g, int x, int y, int w, Component text, boolean on, int mx, int my, float open) {
        boolean hov = inside(mx, my, x, y, w, 16);
        g.fill(x, y, x + w, y + 16, a(0xFF, on ? col : hov ? darken(col, 0.6F) : 0x1C1C26, open));
        if (on) g.fill(x, y + 15, x + w, y + 16, a(0xFF, lighten(col, 0.6F), open));
        g.drawCenteredString(font, text, x + w / 2, y + 4, on ? 0xFFFFFFFF : 0xFFAAB0C0);
    }

    // ------------------------------------------------------------ input

    @Override public boolean mouseClicked(double mx, double my, int button) {
        int x0 = left(), y0 = top();
        for (int t = 0; t < TABS.length; t++) if (inside(mx, my, x0 + 8 + t * (TAB_W + 3), y0 + 30, TAB_W, 16)) {
            if (tab != t) { tab = lastTab = t; scroll = 0; selected = -1; last = null; refilter(); click(1.0F); }
            return true;
        }
        if (tab != DIM_TAB) {
            Component in = Component.translatable("infinity.compass.in", DestinationScreen.dimName(dim()));
            int w = font.width(in) + 12;
            if (inside(mx, my, x0 + W - 8 - w, y0 + 4, w, 16) && !dims.isEmpty()) {
                dimIdx = (dimIdx + (button == 1 ? dims.size() - 1 : 1)) % dims.size();
                fromX = fromZ = null; // another dimension: search from the player's own x / z
                if (selected >= 0) pick(selected); else click(1.0F);
                return true;
            }
        }
        int lx = x0 + 8, listY = y0 + 69;
        if (inside(mx, my, lx, listY, LIST_W, rows() * ROW)) {
            int idx = scroll + (int) ((my - listY) / ROW);
            if (idx < shown.size()) pick(idx);
            return true;
        }
        int rx = x0 + LIST_W + 20, rw = W - LIST_W - 28;
        ResourceLocation sug = selected >= 0 && selected < shown.size() ? suggestion() : null;
        if (sug != null && inside(mx, my, rx, statusBottom(), rw, 16)) {
            dimIdx = dims.indexOf(sug);
            fromX = fromZ = null;
            pick(selected);
            return true;
        }
        if ((found() || tab == DIM_TAB) && selected >= 0 && selected < shown.size()) {
            if (inside(mx, my, rx, btnY(0), rw, BTN_H)) { go(false); return true; }
            if (inside(mx, my, rx, btnY(1), rw, BTN_H)) { go(true); return true; }
            if (inside(mx, my, rx, btnY(2), rw, BTN_H)) { favourite(); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int max = Math.max(0, shown.size() - rows());
        scroll = Mth.clamp(scroll - (int) Math.signum(sy) * 3, 0, max);
        return true;
    }

    private void go(boolean portal) {
        boolean def = tab == DIM_TAB;
        String d = def ? shown.get(selected) : last.dim();
        double x = def ? 0 : last.x() + 0.5, z = def ? 0 : last.z() + 0.5;
        boolean autoY = def || last.y() == Integer.MIN_VALUE;
        double y = autoY ? 0 : last.y();
        int stone = Stone.SPACE.ordinal();
        if (portal) PacketDistributor.sendToServer(new GatePayloads.OpenRequest(stone, CompassService.NODE, d, x, y, z, def, autoY, 0));
        else PacketDistributor.sendToServer(new WheelPayloads.Destination(stone, CompassService.NODE, d, def, x, y, z, autoY));
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.35F));
        onClose();
    }

    private void favourite() {
        String nm = name(shown.get(selected));
        if (tab == DIM_TAB) {
            var p = minecraft == null ? null : minecraft.player;
            if (p == null) return;
            // a dimension has no point of its own: keep the player's x / z there, floor found on arrival
            DestFavorites.add(new DestFavorites.Place(nm, shown.get(selected), p.getBlockX() + 0.5, 64, p.getBlockZ() + 0.5));
        } else {
            DestFavorites.add(new DestFavorites.Place(nm, last.dim(), last.x() + 0.5, last.y() == Integer.MIN_VALUE ? 64 : last.y(), last.z() + 0.5));
        }
        favFlash = System.currentTimeMillis();
        click(1.6F);
    }

    // ------------------------------------------------------------ helpers

    private void click(float pitch) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.2F));
    }
    private static boolean inside(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    private float open() { return Mth.clamp((System.currentTimeMillis() - openedAt) / 200F, 0, 1); }
    private static int a(int alpha, int rgb, float open) { return (Mth.clamp((int) (alpha * open), 0, 255) << 24) | (rgb & 0xFFFFFF); }
    private static int darken(int c, float f) { return ((int) (((c >> 16) & 255) * f) << 16) | ((int) (((c >> 8) & 255) * f) << 8) | (int) ((c & 255) * f); }
    private static int lighten(int c, float f) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r + (int) ((255 - r) * f)) << 16) | ((g + (int) ((255 - g) * f)) << 8) | (b + (int) ((255 - b) * f));
    }
}
