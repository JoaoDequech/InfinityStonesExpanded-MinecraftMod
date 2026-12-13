package com.infinitystones.tensura.command;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.skill.Stone;
import com.infinitystones.tensura.skill.StoneProgress;
import com.infinitystones.tensura.skill.StoneTier;
import com.infinitystones.tensura.skill.StoneTree;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Interim tree interface until the high-end tree screen exists: /infinity_tree <stone> [buy <node>].
 * Permission level 0 — players on a server without OP must be able to unlock their own powers.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID)
public final class TreeCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("infinity_tree")
                .then(Commands.argument("stone", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Stone.values()).map(s -> s.key), b))
                        .executes(TreeCommand::list)
                        .then(Commands.literal("buy").then(Commands.argument("node", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    Stone s = stone(c);
                                    var me = c.getSource().getPlayer();
                                    return s == null ? b.buildFuture() : SharedSuggestionProvider.suggest(
                                            StoneTree.of(s).nodes.values().stream()
                                                    .filter(n -> n.cost() != null && !(me != null && StoneTier.hidden(me, n))).map(StoneTree.Node::id), b);
                                })
                                .executes(TreeCommand::buy)))));
        // test harness: only exists when the JVM runs with -Dinfinity.dev=true (lab), never in a normal game
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_grant").requires(s -> s.hasPermission(2))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    com.infinitystones.tensura.gauntlet.GauntletPowers.devHeal(p);
                    int n = StoneProgress.devGrantAll(p);
                    c.getSource().sendSuccess(() -> Component.literal("dev grant: " + n + " stones"), false);
                    return 1;
                }));
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_boss").requires(s -> s.hasPermission(2))
                .then(Commands.argument("attack", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 40)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int atk = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "attack");
                    int n = 0;
                    for (var t : p.serverLevel().getEntitiesOfClass(com.infinitystones.tensura.entity.boss.TitanEntity.class, p.getBoundingBox().inflate(64)))
                        if (t.devAttack(atk)) n++;
                    for (var t : p.serverLevel().getEntitiesOfClass(com.infinitystones.tensura.entity.boss.ClockmakerEntity.class, p.getBoundingBox().inflate(64)))
                        if (t.devAttack(atk)) n++;
                    for (var t : p.serverLevel().getEntitiesOfClass(com.infinitystones.tensura.entity.boss.RiftWardenEntity.class, p.getBoundingBox().inflate(64)))
                        if (t.devAttack(atk)) n++;
                    for (var t : p.serverLevel().getEntitiesOfClass(com.infinitystones.tensura.entity.boss.CrimsonWeaverEntity.class, p.getBoundingBox().inflate(64)))
                        if (t.devAttack(atk)) n++;
                    for (var t : p.serverLevel().getEntitiesOfClass(com.infinitystones.tensura.entity.boss.WhisperingOracleEntity.class, p.getBoundingBox().inflate(64)))
                        if (t.devAttack(atk)) n++;
                    final int fn = n;
                    c.getSource().sendSuccess(() -> Component.literal("dev boss attack " + atk + " on " + fn), false);
                    return n;
                })));
        // lab only: show and reset a stone's seats/temples here, so the temple attaches again
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_temple").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stone", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    String st = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "stone");
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var led = com.infinitystones.tensura.entity.boss.StoneBossLedger.get(c.getSource().getServer());
                    int seats = led.seats(st).size();
                    int forgot = led.devForgetForges(st, p.level().dimension().location().toString());
                    led.devUnclaim(st);
                    com.infinitystones.tensura.entity.boss.PowerForge.devReset();
                    int sealed = com.infinitystones.tensura.entity.boss.StoneSeats.devReseal(p.serverLevel(), p.position());
                    c.getSource().sendSuccess(() -> Component.literal("temple " + st + ": seats " + seats + ", forgot " + forgot + ", resealing " + sealed), false);
                    return 1;
                })));
        // lab only: save the whole world now (singleplayer has no save-all; the lab is closed by killing the process)
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_save").requires(s -> s.hasPermission(2))
                .executes(c -> {
                    boolean ok = c.getSource().getServer().saveEverything(false, true, true);
                    c.getSource().sendSuccess(() -> Component.literal("dev save " + ok), false);
                    return 1;
                }));
        // lab only: forget that a stone was released in this world (new seats seal again, its temple can attach)
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_unclaim").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stone", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                    String st = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "stone");
                    com.infinitystones.tensura.entity.boss.StoneBossLedger.get(c.getSource().getServer()).devUnclaim(st);
                    c.getSource().sendSuccess(() -> Component.literal("unclaimed " + st), false);
                    return 1;
                })));
        // lab only: plays the stone-release camera film from 10 blocks ahead of the player to 14 blocks to its side
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_release").requires(s -> s.hasPermission(2))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var fwd = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot());
                    var from = p.position().add(fwd.scale(10)).add(0, 2.4, 0);
                    var to = p.position().add(fwd.yRot((float) Math.PI / 2).scale(14)).add(0, 1.5, 0);
                    com.infinitystones.tensura.skill.ability.extra.fx.FxNet.releaseFilm(p.serverLevel(), from, to, 30, 60, 80, 0xA040FF);
                    return 1;
                }));
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_use").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stone", StringArgumentType.word()).then(Commands.argument("node", StringArgumentType.word())
                        .then(Commands.argument("phase", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 2)).executes(c -> {
                            Stone s = stone(c);
                            if (s == null || visible(c, s, StringArgumentType.getString(c, "node")) == null) return 0;
                            com.infinitystones.tensura.wheel.WheelService.use(c.getSource().getPlayerOrException(), s.ordinal(),
                                    StringArgumentType.getString(c, "node"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "phase"), true);
                            return 1;
                        })))));
        // lab: a power's level, same as scrolling over it on the wheel (the client sees it on the next wheel sync)
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_why").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stone", StringArgumentType.word()).then(Commands.argument("node", StringArgumentType.word()).executes(c -> {
                    Stone s = stone(c);
                    if (s == null || visible(c, s, StringArgumentType.getString(c, "node")) == null) return 0;
                    String r = com.infinitystones.tensura.skill.NodeEffects.why(c.getSource().getPlayerOrException(), s, StringArgumentType.getString(c, "node"));
                    c.getSource().sendSuccess(() -> Component.literal(r), false);
                    return 1;
                }))));
        if (Boolean.getBoolean("infinity.dev")) event.getDispatcher().register(Commands.literal("infinity_dev_level").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stone", StringArgumentType.word()).then(Commands.argument("node", StringArgumentType.word())
                        .then(Commands.argument("value", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).executes(c -> {
                            Stone s = stone(c);
                            var n = s == null ? null : visible(c, s, StringArgumentType.getString(c, "node"));
                            if (n == null) return 0;
                            int v = com.infinitystones.tensura.wheel.AbilitySettings.set(c.getSource().getPlayerOrException(), n,
                                    com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "value"));
                            c.getSource().sendSuccess(() -> Component.literal(n.id() + " = " + v), false);
                            return 1;
                        })))));
    }

    private static Stone stone(CommandContext<CommandSourceStack> c) {
        String key = StringArgumentType.getString(c, "stone").toLowerCase(Locale.ROOT);
        for (Stone s : Stone.values()) if (s.key.equals(key)) return s;
        return null;
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Stone s = stone(c);
        if (s == null) { c.getSource().sendFailure(Component.translatable("infinity.tree.unknown_stone")); return 0; }
        if (!StoneProgress.learned(p, s)) { c.getSource().sendFailure(Component.translatable("infinity.tree.not_learned")); return 0; }
        Set<String> bought = StoneProgress.bought(p, s);
        Set<Stone> held = StoneProgress.heldStones(p);
        c.getSource().sendSuccess(() -> Component.translatable("infinity.tree.header", Component.translatable("infinity.skill." + s.key + "_stone"))
                .withStyle(ChatFormatting.GOLD), false);
        for (StoneTree.Node n : StoneTree.of(s).nodes.values()) {
            if (!n.inTree() || n.title().isBlank() || StoneTier.hidden(p, n)) continue;
            boolean unlocked = StoneProgress.isUnlocked(p, s, n.id(), held);
            MutableComponent line = Component.literal(unlocked ? " ✔ " : " ✖ ").withStyle(unlocked ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
                    .append(n.displayName().copy().withStyle(unlocked ? ChatFormatting.WHITE : ChatFormatting.GRAY))
                    .append(Component.literal(" [" + n.id() + "]").withStyle(ChatFormatting.DARK_GRAY));
            if (n.cost() != null && !bought.contains(n.id())) {
                String cost = "xp_levels".equals(n.cost().type()) ? n.cost().amount() + " XP" : n.cost().amount() + "x Aspects";
                line.append(Component.literal("  " + cost).withStyle(ChatFormatting.YELLOW));
            }
            c.getSource().sendSuccess(() -> line, false);
        }
        return 1;
    }

    private static int buy(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Stone s = stone(c);
        if (s == null) { c.getSource().sendFailure(Component.translatable("infinity.tree.unknown_stone")); return 0; }
        String node = StringArgumentType.getString(c, "node");
        StoneProgress.BuyResult r = StoneProgress.buy(p, s, node);
        if (r == StoneProgress.BuyResult.OK) {
            StoneTree.Node n = StoneTree.of(s).nodes.get(node);
            c.getSource().sendSuccess(() -> Component.translatable("infinity.tree.result.ok", n.displayName()).withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        c.getSource().sendFailure(StoneProgress.describe(r));
        return 0;
    }

    /** A node the caller may name: hidden ones answer exactly like a node that does not exist, for every command and every permission level. */
    private static StoneTree.Node visible(CommandContext<CommandSourceStack> c, Stone s, String id) {
        StoneTree.Node n = StoneTree.of(s).nodes.get(id);
        ServerPlayer p = c.getSource().getPlayer();
        return n == null || p == null || StoneTier.hidden(p, n) ? null : n;
    }

    private TreeCommand() {}
}
