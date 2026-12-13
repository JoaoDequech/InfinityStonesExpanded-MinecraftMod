package com.infinitystones.tensura.client.wheel;

import com.infinitystones.tensura.wheel.WheelPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Constructor;

/**
 * Optional world map link of the destination menu: Xaero's World Map, JourneyMap or FTB Chunks, whichever is installed.
 * The map is opened by reflection (nothing breaks without them) and, while it is on screen because of us, a right click on
 * it does not open the map's own menu: the clicked block is used for the mode picked in our corner menu (teleport, portal,
 * favourite, search) instead. Xaero goes through mixin XaeroMapMixin, the others through the screen events below.
 * The server validates every request like any other.
 */
@EventBusSubscriber(modid = com.infinitystones.tensura.InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class MapPick {
    /** What a right click on the map does: teleport, open a portal, save a favourite or search around the point. */
    private static final int TP = 0, PORTAL = 1, FAV = 2, COMPASS = 3;
    private static final String[] MODE_KEYS = {"infinity.compass.tp", "infinity.compass.portal", "infinity.compass.fav", "infinity.compass.map.locate"};
    private static int mode = TP;
    private static boolean dropOpen;
    private static final int BY = 4, BW = 160, BH = 16; // fits "Open in the Star Compass"
    private static int BX = 6;
    private static final String MAP_SCREEN = "xaero.map.gui.GuiMap";
    private static int stone = -1;
    private static String node = "";
    private static boolean movesTarget;

    /** Map mods we can pick a point on, in order of preference. */
    private enum Kind { XAERO, JOURNEYMAP, FTB_CHUNKS }
    private static Kind kind;
    private static long openedAt;

    private static boolean loaded(String id) { ModList mods = ModList.get(); return mods != null && mods.isLoaded(id); }

    /** True when any supported world map mod is installed; without one the map button is not shown. */
    public static boolean available() { return loaded("xaeroworldmap") || loaded("journeymap") || loaded("ftbchunks"); }

    /** Opens the world map for picking a destination; false if it could not be opened. */
    public static boolean open(int stoneOrdinal, String nodeId, boolean movesTargetMode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        stone = stoneOrdinal;
        node = nodeId;
        movesTarget = movesTargetMode;
        openedAt = System.currentTimeMillis();
        dropOpen = false;
        for (Kind k : Kind.values()) {
            try {
                if (k == Kind.XAERO && loaded("xaeroworldmap") && openXaero(mc)) { kind = k; return true; }
                if (k == Kind.JOURNEYMAP && loaded("journeymap")) {
                    Object ui = Class.forName("journeymap.client.ui.UIManager").getField("INSTANCE").get(null);
                    ui.getClass().getMethod("getOrOpenFullscreenMap").invoke(ui);
                    kind = k;
                    return true;
                }
                if (k == Kind.FTB_CHUNKS && loaded("ftbchunks")) {
                    Class.forName("dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen").getMethod("openMap").invoke(null);
                    kind = k;
                    return true;
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // that mod's map could not be opened: try the next one
            }
        }
        stone = -1;
        return false;
    }

    private static boolean openXaero(Minecraft mc) throws ReflectiveOperationException {
        Object session = Class.forName("xaero.map.WorldMapSession").getMethod("getCurrentSession").invoke(null);
        if (session == null || !(Boolean) session.getClass().getMethod("isUsable").invoke(session)) return false;
        Object processor = session.getClass().getMethod("getMapProcessor").invoke(session);
        Constructor<?> ctor = null;
        for (Constructor<?> c : Class.forName(MAP_SCREEN).getConstructors()) if (c.getParameterCount() == 4) ctor = c;
        if (ctor == null) return false;
        Entity camera = mc.getCameraEntity();
        mc.setScreen((Screen) ctor.newInstance(null, null, processor, camera));
        return true;
    }

    private static boolean isMapScreen(Screen s) {
        if (s == null || kind == null) return false;
        String n = s.getClass().getName();
        return switch (kind) {
            case XAERO -> n.equals(MAP_SCREEN);
            case JOURNEYMAP -> n.equals("journeymap.client.ui.fullscreen.Fullscreen");
            case FTB_CHUNKS -> ftbMap(s) != null;
        };
    }

    private static Object ftbMap(Screen s) {
        if (!s.getClass().getName().equals("dev.ftb.mods.ftblibrary.ui.ScreenWrapper")) return null;
        try {
            Object gui = s.getClass().getMethod("getGui").invoke(s);
            return gui != null && gui.getClass().getName().equals("dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen") ? gui : null;
        } catch (ReflectiveOperationException | RuntimeException e) { return null; }
    }

    /** True while a map opened by {@link #open} is the current screen. */
    public static boolean active() {
        if (stone < 0) return false;
        Screen s = Minecraft.getInstance().screen;
        if (isMapScreen(s)) return true;
        if (System.currentTimeMillis() - openedAt < 1500) return false; // some maps open a tick later
        stone = -1;
        return false;
    }

    /** JourneyMap / FTB Chunks have no hook of ours: read the block under the mouse from their screen. */
    private static boolean pickGeneric(Screen s) {
        try {
            if (kind == Kind.JOURNEYMAP) {
                Object pos = s.getClass().getMethod("getBlockAtMouse").invoke(s);
                Object state = s.getClass().getMethod("state").invoke(null);
                @SuppressWarnings("unchecked") ResourceKey<Level> dim = (ResourceKey<Level>) state.getClass().getMethod("getDimension").invoke(state);
                if (!(pos instanceof net.minecraft.core.BlockPos bp)) return false;
                picked(bp.getX(), bp.getZ(), dim);
                return true;
            }
            if (kind == Kind.FTB_CHUNKS) {
                Object map = ftbMap(s);
                if (map == null) return false;
                var f = map.getClass().getDeclaredField("regionPanel");
                f.setAccessible(true);
                Object panel = f.get(map);
                net.minecraft.core.BlockPos bp = (net.minecraft.core.BlockPos) panel.getClass().getMethod("blockPos").invoke(panel);
                @SuppressWarnings("unchecked") ResourceKey<Level> dim = (ResourceKey<Level>) map.getClass().getMethod("currentDimension").invoke(map);
                picked(bp.getX(), bp.getZ(), dim);
                return true;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {}
        return false;
    }

    /** Called by the mixin on a right click of the map: x / z are in the dimension shown by the map. */
    public static void picked(int x, int z, ResourceKey<Level> dim) {
        if (!active() || dim == null) return;
        Minecraft mc = Minecraft.getInstance();
        int m = movesTarget ? TP : mode; // moving a target (Banishment) only has its own flow
        int st = stone;
        String nd = node;
        boolean aim = movesTarget;
        stone = -1;
        dropOpen = false;
        switch (m) {
            case PORTAL -> {
                mc.setScreen(null);
                PacketDistributor.sendToServer(new GatePayloads.OpenRequest(st, nd, dim.location().toString(), x + 0.5, 0, z + 0.5, false, true, 0));
            }
            case FAV -> {
                DestFavorites.add(new DestFavorites.Place(x + ", " + z, dim.location().toString(), x + 0.5, surfaceY(mc, dim, x, z), z + 0.5));
                if (mc.player != null) mc.player.displayClientMessage(Component.translatable("infinity.compass.fav_saved"), true);
                mc.setScreen(null);
            }
            case COMPASS -> mc.setScreen(new CompassScreen(0xFF4FC3F7, dim.location(), x, z));
            default -> {
                WheelPayloads.Destination dest = new WheelPayloads.Destination(st, nd, dim.location().toString(), false, x + 0.5, 0, z + 0.5, true);
                mc.setScreen(null);
                if (aim) AimMode.startDestination(dest); else PacketDistributor.sendToServer(dest);
            }
        }
    }

    /** The map only gives x / z: use the client's height there when that chunk is loaded, else sea level. */
    private static double surfaceY(Minecraft mc, ResourceKey<Level> dim, int x, int z) {
        var l = mc.level;
        if (l == null || !l.dimension().equals(dim) || !l.hasChunk(x >> 4, z >> 4)) return 64;
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); // the client only has this one
    }

    private static int modes() { return CompassScreen.available() ? 4 : 3; }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post e) {
        if (!active() || movesTarget) return;
        GuiGraphics g = e.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        int mx = e.getMouseX(), my = e.getMouseY();
        if (mode >= modes()) mode = TP;
        BX = e.getScreen().width / 2 - BW / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 500); // above the map
        boolean hov = in(mx, my, BX, BY, BW, BH);
        g.fill(BX - 1, BY - 1, BX + BW + 1, BY + BH + 1, 0xFF4FC3F7);
        g.fill(BX, BY, BX + BW, BY + BH, hov || dropOpen ? 0xF0204058 : 0xE00A0A12);
        String label = Component.translatable("infinity.compass.map.mode", Component.translatable(MODE_KEYS[mode])).getString();
        g.drawString(font, font.plainSubstrByWidth(label, BW - 16), BX + 5, BY + 4, 0xFFFFFFFF, false);
        g.drawString(font, dropOpen ? "\u25B2" : "\u25BC", BX + BW - 10, BY + 4, 0xFF9FD8F0, false);
        if (dropOpen) for (int i = 0; i < modes(); i++) {
            int y = BY + BH + 2 + i * BH;
            boolean h = in(mx, my, BX, y, BW, BH);
            g.fill(BX, y, BX + BW, y + BH, i == mode ? 0xF0285A78 : h ? 0xF0203848 : 0xF00A0A12);
            g.drawString(font, Component.translatable(MODE_KEYS[i]), BX + 8, y + 4, i == mode ? 0xFFFFFFFF : 0xFFC8CCD8, false);
        }
        g.pose().popPose();
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre e) {
        if (!active()) return;
        double mx = e.getMouseX(), my = e.getMouseY();
        if (e.getButton() == 1 && kind != Kind.XAERO) {
            if (dropOpen) { dropOpen = false; e.setCanceled(true); return; }
            if (pickGeneric(e.getScreen())) e.setCanceled(true);
            return;
        }
        if (movesTarget || e.getButton() != 0) return;
        if (in(mx, my, BX, BY, BW, BH)) { dropOpen = !dropOpen; e.setCanceled(true); return; }
        if (!dropOpen) return;
        for (int i = 0; i < modes(); i++) if (in(mx, my, BX, BY + BH + 2 + i * BH, BW, BH)) { mode = i; dropOpen = false; e.setCanceled(true); return; }
        dropOpen = false;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private MapPick() {}
}
