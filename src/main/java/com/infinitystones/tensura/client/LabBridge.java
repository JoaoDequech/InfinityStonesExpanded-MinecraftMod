package com.infinitystones.tensura.client;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;

/**
 * Dev-only lab driver (only with -Dinfinity.dev=true): lets automated tests drive the game without keyboard or mouse,
 * so the window can stay off-screen while the person uses the computer. Reads {gameDir}/labctl/in.txt, one action per
 * line, then deletes it: {@code cmd <command>} · {@code shot <name>} (screenshots/<name>.png) · {@code wait <ticks>} ·
 * {@code close} (closes any open screen) · {@code look <yaw> <pitch>} · {@code hide} / {@code show} (moves the window
 * off-screen / back). Every executed line is appended to labctl/out.txt.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class LabBridge {
    private LabBridge() {}

    private static final boolean ON = Boolean.getBoolean("infinity.dev");
    /** Passive lab: the window is parked on another monitor and never keeps the mouse (see launch-ofa-test.ps1 -Passive). */
    private static final boolean PASSIVE = Boolean.getBoolean("infinity.lab.passive");
    private static final ArrayDeque<String> QUEUE = new ArrayDeque<>();
    private static int waitTicks, poll, mineTicks;
    private static boolean sneak;
    private static boolean placed;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (PASSIVE) {
            long w = mc.getWindow().getWindow();
            if (!placed) {
                placed = true;
                GLFW.glfwSetWindowAttrib(w, GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
                GLFW.glfwSetWindowPos(w, Integer.getInteger("infinity.lab.x", 1960), Integer.getInteger("infinity.lab.y", 40));
            }
            if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();   // never trap the cursor
            mc.getToasts().clear();   // screenshot toasts would stack into the next shots
        }
        Path dir = mc.gameDirectory.toPath().resolve("labctl");
        if (++poll % 10 == 0) {
            Path in = dir.resolve("in.txt");
            try {
                if (Files.exists(in)) {
                    List<String> lines = Files.readAllLines(in, StandardCharsets.UTF_8);
                    Files.delete(in);
                    for (String s : lines) if (!s.isBlank()) QUEUE.add(s.strip());
                }
            } catch (Exception ex) { InfinityStones.LOGGER.warn("labctl read failed: {}", ex.toString()); }
        }
        if (mineTicks > 0 && mc.player != null && mc.gameMode != null) {     // holding the attack key on a block
            if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bh && bh.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                mc.gameMode.continueDestroyBlock(bh.getBlockPos(), bh.getDirection());
                mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            if (--mineTicks == 0) mc.gameMode.stopDestroyBlock();
        }
        if (sneak && mc.player != null) mc.options.keyShift.setDown(true);   // the unfocused window would drop the key
        while (!QUEUE.isEmpty()) {
            if (waitTicks > 0) { waitTicks--; return; }
            String line = QUEUE.poll();
            String verb = line.contains(" ") ? line.substring(0, line.indexOf(' ')) : line;
            String arg = line.contains(" ") ? line.substring(line.indexOf(' ') + 1) : "";
            boolean ok = true;
            try {
                switch (verb) {
                    case "cmd" -> { if (mc.player != null) mc.player.connection.sendCommand(arg.startsWith("/") ? arg.substring(1) : arg); else ok = false; }
                    case "probe" -> {   // synced data of the nearest non-player entity, to see a boss's live state
                        net.minecraft.world.entity.Entity best = null; double bd = 1e9;
                        if (mc.level != null && mc.player != null) for (var en : mc.level.entitiesForRendering())
                            if (en != mc.player && !(en instanceof net.minecraft.world.entity.item.ItemEntity) && en.distanceToSqr(mc.player) < bd) { bd = en.distanceToSqr(mc.player); best = en; }
                        if (best != null) { var vals = best.getEntityData().getNonDefaultValues(); line = line + " " + best.getType() + " " + (vals == null ? "[]" : vals.stream().map(v -> v.id() + "=" + v.value()).toList()); }
                    }
                    case "input" -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.infinitystones.tensura.skill.ability.extra.v2a.V2aNet.Input(Integer.parseInt(arg.trim()))); // power input (10 press, 11 pull, 2 release)
                    case "view" -> mc.options.setCameraType(net.minecraft.client.CameraType.values()[Integer.parseInt(arg.trim())]); // 0 first, 1 back, 2 front
                    case "gui" -> mc.options.hideGui = arg.trim().equals("off");
                    case "click" -> {  // left click on the open screen, in GUI-scaled pixels: "click x y"
                        String[] xy = arg.trim().split("\s+");
                        if (mc.screen != null && xy.length == 2) { double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]);
                            var scr = mc.screen; // through the NeoForge events, like a real click (map overlays listen there)
                            if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(scr, x, y, 0)) scr.mouseClicked(x, y, 0);
                            if (mc.screen == scr) scr.mouseReleased(x, y, 0); } else ok = false;
                    }
                    case "sclick" -> {  // shift-click (quick move) the slot under GUI-scaled x y of the open container screen
                        String[] xy = arg.trim().split("\s+");
                        ok = false;
                        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> cs && xy.length == 2) {
                            double x = Double.parseDouble(xy[0]) - cs.getGuiLeft(), y = Double.parseDouble(xy[1]) - cs.getGuiTop();
                            for (var sl : cs.getMenu().slots)
                                if (x >= sl.x - 1 && x < sl.x + 17 && y >= sl.y - 1 && y < sl.y + 17) {
                                    mc.gameMode.handleInventoryMouseClick(cs.getMenu().containerId, sl.index, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
                                    ok = true; break;
                                }
                        }
                    }
                    case "srclick" -> {  // right click on the open screen, GUI-scaled, through the NeoForge events: "rclick x y"
                        String[] xy = arg.trim().split("\\s+");
                        if (mc.screen != null && xy.length == 2) { double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]); var scr = mc.screen;
                            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * mc.getWindow().getGuiScale(), y * mc.getWindow().getGuiScale());
                            if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(scr, x, y, 1)) scr.mouseClicked(x, y, 1);
                            if (mc.screen == scr) scr.mouseReleased(x, y, 1); } else ok = false;
                    }
                    case "press", "release" -> {  // half a click, for hold buttons: "press x y" ... "wait n" ... "release x y"
                        String[] xy = arg.trim().split("\\s+");
                        if (mc.screen != null && xy.length == 2) { double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]);
                            if (verb.equals("press")) mc.screen.mouseClicked(x, y, 0); else mc.screen.mouseReleased(x, y, 0); } else ok = false;
                    }
                    case "tree" -> mc.setScreen(new com.infinitystones.tensura.client.wheel.StoneTreeScreen(com.infinitystones.tensura.skill.Stone.valueOf(arg.trim().toUpperCase(java.util.Locale.ROOT))));
                    case "shardui" -> mc.setScreen(new com.infinitystones.tensura.shard.client.ShardMenuScreen());
                    case "babyui" -> mc.setScreen(new com.infinitystones.tensura.shard.client.BabyGauntletScreen());
                    case "gemsui" -> mc.setScreen(new com.infinitystones.tensura.client.wheel.GauntletGemsScreen());
                    case "orb" -> { if (mc.screen instanceof com.infinitystones.tensura.shard.client.ShardMenuScreen sm) sm.labClickOrb(Integer.parseInt(arg.trim())); else ok = false; }
                    case "node" -> { if (mc.screen instanceof com.infinitystones.tensura.shard.client.ShardMenuScreen sm) sm.labClickNode(Integer.parseInt(arg.trim())); else ok = false; }
                    case "screen" -> InfinityStones.LOGGER.info("[lab] screen {} {}x{}", mc.screen == null ? "none" : mc.screen.getClass().getSimpleName(),
                            mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                    case "shot" -> Screenshot.grab(mc.gameDirectory, arg + ".png", mc.getMainRenderTarget(), c -> {});
                    case "wait" -> waitTicks = Integer.parseInt(arg.trim());
                    case "close" -> { mc.setScreen(null); com.infinitystones.tensura.client.wheel.WheelScreen.labMouse = null; }
                    case "fear" -> com.infinitystones.tensura.skill.ability.extra.fear.client.FearClient.open();   // the Fear panel key
                    case "type" -> { if (mc.screen != null) for (char ch : arg.toCharArray()) mc.screen.charTyped(ch, 0); else ok = false; } // text into the focused box
                    case "scroll" -> {  // mouse wheel on the open screen at the lab cursor: "scroll 1" / "scroll -1"
                        double[] m = com.infinitystones.tensura.client.wheel.WheelScreen.labMouse;
                        if (mc.screen != null) mc.screen.mouseScrolled(m == null ? 0 : m[0], m == null ? 0 : m[1], 0, Double.parseDouble(arg.trim())); else ok = false;
                    }
                    case "ponder" -> {  // open the Ponder scenes of an item: "ponder infinity:space_tank" (reflection: Create stays optional)
                        try {
                            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(arg.trim()));
                            Object ui = Class.forName("net.createmod.ponder.foundation.ui.PonderUI").getMethod("of", net.minecraft.world.item.ItemStack.class).invoke(null, new net.minecraft.world.item.ItemStack(item));
                            Class.forName("net.createmod.catnip.gui.ScreenOpener").getMethod("transitionTo", Class.forName("net.createmod.catnip.gui.NavigatableSimiScreen")).invoke(null, ui);
                        } catch (Exception ex) { InfinityStones.LOGGER.warn("[lab] ponder failed", ex); ok = false; }
                    }
                    case "skey" -> {  // a key on the open screen, GLFW code: "skey 85" (U = JEI recipes of the hovered item)
                        int k = Integer.parseInt(arg.trim());
                        long w = mc.getWindow().getWindow(); mc.keyboardHandler.keyPress(w, k, 0, GLFW.GLFW_PRESS, 0); mc.keyboardHandler.keyPress(w, k, 0, GLFW.GLFW_RELEASE, 0); // through the handler so mod key events fire
                    }
                    case "mouse" -> {  // move the real cursor, GUI-scaled pixels: "mouse x y" (screens that pick by hover)
                        String[] xy = arg.trim().split("\s+"); double g = mc.getWindow().getGuiScale();
                        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), Double.parseDouble(xy[0]) * g, Double.parseDouble(xy[1]) * g);
                        long win = mc.getWindow().getWindow();  // setting the position fires no callback on Windows: feed Minecraft's own
                        var cb = GLFW.glfwSetCursorPosCallback(win, null);
                        GLFW.glfwSetCursorPosCallback(win, cb);
                        if (cb != null) cb.invoke(win, Double.parseDouble(xy[0]) * g, Double.parseDouble(xy[1]) * g);
                        com.infinitystones.tensura.client.wheel.WheelScreen.labMouse = new double[]{Double.parseDouble(xy[0]), Double.parseDouble(xy[1])};
                    }
                    case "dest" -> {   // the destination panel of a stone power, as its wheel slot opens it: "dest space teleport_gui"
                        String[] sn = arg.trim().split(" ");
                        com.infinitystones.tensura.skill.Stone st = com.infinitystones.tensura.skill.Stone.valueOf(sn[0].toUpperCase(java.util.Locale.ROOT));
                        mc.setScreen(new com.infinitystones.tensura.client.wheel.DestinationScreen(st.ordinal(), sn[1],
                                com.infinitystones.tensura.skill.DualModes.movesTarget(st.key + "." + sn[1]), 0xFF4B9DFF));
                    }
                    case "codex" -> mc.setScreen(new com.infinitystones.tensura.client.codex.CodexScreen());
                    case "createworld" -> net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, mc.screen); // bare instances (standalone test): then click Create
                    case "sinkfx" -> com.infinitystones.tensura.skill.ability.extra.fear.client.SinkClient.preview(false);
                    case "sinkfx3d" -> com.infinitystones.tensura.skill.ability.extra.fear.client.SinkClient.preview(true);
                    case "wheel" -> mc.setScreen(com.infinitystones.tensura.client.wheel.WheelScreen.released());
                    case "inv" -> { if (mc.player != null) mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get())); }
                    case "ctab" -> {    // select a creative tab by id, e.g. "ctab infinity:infinity_resources"
                        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen cs) {
                            var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(net.minecraft.resources.ResourceLocation.parse(arg.trim()));
                            try { var m = cs.getClass().getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class); m.setAccessible(true); m.invoke(cs, tab); }
                            catch (ReflectiveOperationException ex) { ok = false; }
                        } else ok = false;
                    }
                    case "use" -> {     // right-click whatever the crosshair is on
                        if (mc.player != null && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh)
                        {   // as the mouse does it: the precise hit first (armor stands, item frames), then the plain one
                            var r = mc.gameMode.interactAt(mc.player, eh.getEntity(), eh, net.minecraft.world.InteractionHand.MAIN_HAND);
                            if (!r.consumesAction()) mc.gameMode.interact(mc.player, eh.getEntity(), net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                        else if (mc.player != null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bh && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, bh);
                            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                        else ok = false;
                    }
                    // the real right mouse button: goes through the client input events mods listen to (Create bogeys, etc.)
                    case "rclick" -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
                    case "train" -> {   // hold a train key for one input packet: "train 0" forward, "train 1" back
                        ok = com.infinitystones.tensura.compat.create.CreateCompat.isLoaded()
                                && com.infinitystones.tensura.compat.create.client.LabTrain.press(java.util.List.of(Integer.parseInt(arg.trim())));
                    }
                    case "attack" -> {  // one left click, as the mouse does it (air, block or entity)
                        if (mc.player == null || mc.gameMode == null) ok = false;
                        else {
                            var hr = mc.hitResult;
                            if (hr instanceof net.minecraft.world.phys.EntityHitResult eh) mc.gameMode.attack(mc.player, eh.getEntity());
                            else if (hr instanceof net.minecraft.world.phys.BlockHitResult bh && hr.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK)
                                mc.gameMode.startDestroyBlock(bh.getBlockPos(), bh.getDirection());
                            else net.neoforged.neoforge.common.CommonHooks.onEmptyLeftClick(mc.player);
                            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                    }
                    case "mine" -> {    // hold the attack key on the targeted block for N ticks (breaks it by hand)
                        if (mc.player != null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bh && bh.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                            mc.gameMode.startDestroyBlock(bh.getBlockPos(), bh.getDirection());
                            mineTicks = Integer.parseInt(arg.trim());
                            waitTicks = mineTicks;
                        } else ok = false;
                    }
                    case "snaparm" -> com.infinitystones.tensura.client.render.SnapCharge.arm(com.infinitystones.tensura.skill.Stone.SOUL.ordinal(), "gauntlet_snap"); // as picking it on the wheel
                    case "atk" -> {     // "atk on" presses and holds attack (a real click), "atk off" lets go
                        boolean on = arg.trim().equals("on");
                        if (on) net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
                        mc.options.keyAttack.setDown(on);
                    }
                    case "walk" -> mc.options.keyUp.setDown(arg.trim().equals("on"));       // hold W
                    case "back" -> mc.options.keyDown.setDown(arg.trim().equals("on"));     // hold S
                    case "sprint" -> { boolean on = arg.trim().equals("on"); mc.options.keySprint.setDown(on); if (mc.player != null) mc.player.setSprinting(on); }
                    case "jump" -> mc.options.keyJump.setDown(arg.trim().equals("on"));
                    case "sneak" -> { sneak = arg.trim().equals("on"); mc.options.keyShift.setDown(sneak); }
                    case "slot" -> { if (mc.player != null) mc.player.getInventory().selected = Integer.parseInt(arg.trim()); else ok = false; }
                    case "drop" -> {    // the Q key: throws the held stack forward, as a player would
                        if (mc.player != null && !mc.player.getMainHandItem().isEmpty()) { mc.player.drop(true); mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND); }
                        else ok = false;
                    }
                    case "respawn" -> { if (mc.player != null) { mc.player.respawn(); mc.setScreen(null); } else ok = false; }
                    case "look" -> { if (mc.player != null) { String[] p = arg.split(" "); mc.player.setYRot(Float.parseFloat(p[0])); mc.player.setXRot(Float.parseFloat(p[1])); } }
                    case "persp" -> mc.options.setCameraType(net.minecraft.client.CameraType.values()[Integer.parseInt(arg.trim())]);
                    case "aim" -> {   // face the toughest living thing within 50 blocks (the boss, not its minions)
                        net.minecraft.world.entity.LivingEntity best = null; double bd = 1e9;
                        if (mc.level != null && mc.player != null) for (var en : mc.level.entitiesForRendering())
                            if (en != mc.player && en instanceof net.minecraft.world.entity.LivingEntity le && !(en instanceof net.minecraft.world.entity.player.Player) && en.distanceToSqr(mc.player) < 2500 && -le.getMaxHealth() < bd) { bd = -le.getMaxHealth(); best = le; }
                        if (best != null) mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, best.position().add(0, best.getBbHeight() * 0.5, 0));
                        else ok = false;
                    }
                    case "hide" -> GLFW.glfwSetWindowPos(mc.getWindow().getWindow(), -5000, 60);
                    case "show" -> GLFW.glfwSetWindowPos(mc.getWindow().getWindow(), Integer.getInteger("infinity.lab.x", 1960), Integer.getInteger("infinity.lab.y", 40));
                    default -> ok = false;
                }
            } catch (Exception ex) { ok = false; InfinityStones.LOGGER.warn("labctl '{}' failed: {}", line, ex.toString()); }
            try {
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("out.txt"), (ok ? "ok " : "fail ") + line + System.lineSeparator(), StandardCharsets.UTF_8,
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (Exception ignored) { }
            if (verb.equals("wait") || verb.equals("shot")) return;   // one screenshot per frame
        }
    }
}
