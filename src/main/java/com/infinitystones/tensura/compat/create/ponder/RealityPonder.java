package com.infinitystones.tensura.compat.create.ponder;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.CreateBlocks;
import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.reality.AetherDistillerBlockEntity;
import com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity;
import com.infinitystones.tensura.compat.create.reality.RealityFanBlockEntity;
import com.infinitystones.tensura.compat.create.reality.UncrafterBlockEntity;
import com.infinitystones.tensura.compat.create.reality.RewritePressBlockEntity;
import com.infinitystones.tensura.compat.create.reality.ChromaMixerBlockEntity;
import com.infinitystones.tensura.compat.create.reality.FormLatheBlockEntity;
import com.infinitystones.tensura.compat.create.reality.PhaseChuteBlockEntity;
import com.infinitystones.tensura.compat.create.reality.TransmuterBlockEntity;
import com.infinitystones.tensura.compat.create.reality.GenesisGroveBlockEntity;
import com.infinitystones.tensura.compat.create.reality.IllusionProjectorBlockEntity;
import com.infinitystones.tensura.compat.create.reality.LawPylonBlockEntity;
import com.infinitystones.tensura.compat.create.reality.BiomePainterBlockEntity;
import com.infinitystones.tensura.compat.create.reality.MatterPrinterBlockEntity;
import com.infinitystones.tensura.compat.create.space.DustMakerBlockEntity;
import com.infinitystones.tensura.compat.create.space.StoneSocketBlockEntity;
import com.infinitystones.tensura.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ponder scenes of the Reality line (client only, added from CreateRegistrar). Texts live in en_us under infinity.ponder.*. */
public class RealityPonder implements PonderPlugin {
    @Override public String getModId() { return InfinityStones.MOD_ID; }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(CreateBlocks.AETHER_DISTILLER.getId(), "reality/aether_distiller", RealityPonder::distiller);
        helper.addStoryBoard(CreateBlocks.REALITY_FAN.getId(), "reality/reality_fan", RealityPonder::fan);
        helper.addStoryBoard(CreateBlocks.UNCRAFTER.getId(), "reality/uncrafter", RealityPonder::uncrafter);
        helper.addStoryBoard(CreateBlocks.REWRITE_PRESS.getId(), "reality/rewrite_press", RealityPonder::press);
        helper.addStoryBoard(CreateBlocks.CHROMA_MIXER.getId(), "reality/chroma_mixer", RealityPonder::chroma);
        helper.addStoryBoard(CreateBlocks.FORM_LATHE.getId(), "reality/form_lathe", RealityPonder::lathe);
        helper.addStoryBoard(CreateBlocks.PHASE_CHUTE.getId(), "reality/phase_chute", RealityPonder::chute);
        helper.addStoryBoard(CreateBlocks.TRANSMUTER.getId(), "reality/transmuter", RealityPonder::transmuter);
        helper.addStoryBoard(CreateBlocks.GENESIS_GROVE.getId(), "reality/genesis_grove", RealityPonder::grove);
        helper.addStoryBoard(CreateBlocks.ILLUSION_PROJECTOR.getId(), "reality/illusion_projector", RealityPonder::projector);
        helper.addStoryBoard(CreateBlocks.LAW_PYLON.getId(), "reality/law_pylon", RealityPonder::pylon);
        helper.addStoryBoard(CreateBlocks.BIOME_PAINTER.getId(), "reality/biome_painter", RealityPonder::painter);
        helper.addStoryBoard(CreateBlocks.MATTER_PRINTER.getId(), "reality/matter_printer", RealityPonder::printer);
        helper.addStoryBoard(CreateBlocks.AETHER_PIPE.getId(), "reality/aether_pipe", RealityPonder::aetherPipe);
        helper.addStoryBoard(CreateBlocks.AETHER_PIPE_WINDOW.getId(), "reality/aether_pipe", RealityPonder::aetherPipe);
        helper.addStoryBoard(CreateBlocks.AETHER_VALVE.getId(), "reality/aether_valve", RealityPonder::aetherValve);
        helper.addStoryBoard(CreateBlocks.AETHER_TANK.getId(), "reality/aether_tank", RealityPonder::aetherTank);
    }

    private static CompoundTag stack(ResourceLocation id) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id.toString());
        t.putInt("count", 1);
        return t;
    }

    private static CompoundTag realityStone() { return stack(ModItems.REALITY_STONE.getId()); }

    static void distiller(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("aether_distiller", "Distilling Aether Dust");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), still = util.grid().at(2, 2, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(still);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60).text("The Aether Distiller boils redstone and Reality Residue into crimson Aether Dust")
                .pointAt(util.vector().topOf(still)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.world().setKineticSpeed(util.select().position(motor).add(sel), 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.overlay().showText(60).text("It needs at least " + DustMakerBlockEntity.MIN_RPM + " RPM from a shaft below")
                .pointAt(util.vector().blockSurface(still, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(70);
        scene.overlay().showControls(util.vector().topOf(still), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.REDSTONE));
        scene.overlay().showText(80).text("Insert by hand or with funnels: redstone gives " + AetherDistillerBlockEntity.REDSTONE_YIELD
                        + " dust, a block of redstone " + AetherDistillerBlockEntity.BLOCK_YIELD + ", a Reality Residue " + AetherDistillerBlockEntity.RESIDUE_YIELD)
                .pointAt(util.vector().topOf(still)).placeNearTarget().attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, AetherDistillerBlockEntity.class, n -> n.putBoolean("Running", true));
        for (int i = 1; i <= 6; i++) {
            int out = i * 8;
            scene.world().modifyBlockEntityNBT(sel, AetherDistillerBlockEntity.class, n -> n.putInt("Output", out));
            scene.idle(14);
        }
        scene.overlay().showText(70).text("The crimson haze rises with the stock. Take the dust by hand, pull it with a funnel, or pump it as a fluid")
                .pointAt(util.vector().blockSurface(still, Direction.NORTH)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(util.select().position(motor).add(sel), 0);
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", realityStone()));
        scene.world().modifyBlockEntityNBT(sel, AetherDistillerBlockEntity.class, n -> n.putBoolean("Socket", true));
        scene.overlay().showText(70).text("A Reality Stone seated in a Stone Socket nearby runs it without any rotation")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void fan(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("reality_fan", "Rewriting the air");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(0, 1, 2), fan = util.grid().at(1, 1, 2), d1 = util.grid().at(3, 1, 2), d2 = util.grid().at(4, 1, 2),
                sock = util.grid().at(1, 1, 4);
        Selection fanSel = util.select().position(fan), drive = util.select().position(motor).add(fanSel);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.world().showSection(fanSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(d1).add(util.select().position(d2)), Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(drive, 64);
        scene.overlay().showText(70).text("The Reality Fan is a Create fan that can carry any fan processing, with nothing placed in front of it")
                .pointAt(util.vector().topOf(fan)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(fan), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(CreateItems.AETHER_DUST.get()));
        scene.world().modifyBlockEntityNBT(fanSel, RealityFanBlockEntity.class, n -> n.putInt("Aether", 32));
        scene.overlay().showText(70).text("Rewriting the air burns Aether Dust over time. Feed it by hand, with funnels, or pump it in")
                .pointAt(util.vector().topOf(fan)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(fan), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.LAVA_BUCKET));
        scene.world().modifyBlockEntityNBT(fanSel, RealityFanBlockEntity.class, n -> n.put("Catalyst", stack(ResourceLocation.withDefaultNamespace("lava_bucket"))));
        scene.world().createItemOnBeltLike(d1, Direction.UP, new ItemStack(Items.RAW_IRON));
        scene.world().createItemOnBeltLike(d2, Direction.UP, new ItemStack(Items.RAW_GOLD));
        scene.overlay().showText(80).text("Right-click a catalyst in: lava for blasting, a campfire for smoking, water for washing, a soul campfire for haunting")
                .pointAt(util.vector().topOf(fan)).placeNearTarget().attachKeyFrame();
        scene.idle(60);
        scene.world().removeItemsFromBelt(d1);
        scene.world().removeItemsFromBelt(d2);
        scene.world().createItemOnBeltLike(d1, Direction.UP, new ItemStack(Items.IRON_INGOT));
        scene.world().createItemOnBeltLike(d2, Direction.UP, new ItemStack(Items.GOLD_INGOT));
        scene.idle(30);
        scene.overlay().showControls(util.vector().blockSurface(fan, Direction.NORTH), Pointing.RIGHT, 50).rightClick().withItem(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "wrench"))));
        scene.overlay().showText(80).text("Or pick the processing with a wrench on the side panel: every fan type of Create and its add-ons is on the list")
                .pointAt(util.vector().blockSurface(fan, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(90);
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", realityStone()));
        scene.world().modifyBlockEntityNBT(fanSel, RealityFanBlockEntity.class, n -> n.putBoolean("Socket", true));
        scene.overlay().showText(70).text("With a Reality Stone seated nearby it never needs Aether. Out of Aether, it is a plain fan again")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    private static CompoundTag slot(String id, int slot) {
        CompoundTag t = stack(ResourceLocation.withDefaultNamespace(id));
        t.putByte("Slot", (byte) slot);
        return t;
    }

    static void uncrafter(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("uncrafter", "Taking things apart");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), unc = util.grid().at(2, 2, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(unc), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Uncrafter runs a crafting recipe backwards: an item goes in, its ingredients come out")
                .pointAt(util.vector().topOf(unc)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.overlay().showText(70).text("It needs " + UncrafterBlockEntity.MIN_RPM + " RPM from below and burns " + UncrafterBlockEntity.AETHER_COST + " Aether Dust per item")
                .pointAt(util.vector().blockSurface(unc, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(unc), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.PISTON));
        scene.world().modifyBlockEntityNBT(sel, UncrafterBlockEntity.class, n -> {
            n.put("Job", stack(ResourceLocation.withDefaultNamespace("piston")));
            net.minecraft.nbt.ListTag plan = new net.minecraft.nbt.ListTag();
            String[] grid = {"oak_planks", "oak_planks", "oak_planks", "cobblestone", "iron_ingot", "cobblestone", "cobblestone", "redstone", "cobblestone"};
            for (int i = 0; i < 9; i++) plan.add(slot(grid[i], i));
            n.put("Plan", plan);
            n.putInt("Progress", 0);
            n.putInt("Aether", 16);
        });
        scene.overlay().showText(90).text("The item spins up, breaks in a crimson flash, and its ingredients unravel into a ghost crafting grid, each in its recipe place")
                .pointAt(util.vector().topOf(unc).add(0, 0.3, 0)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(110);
        scene.world().modifyBlockEntityNBT(sel, UncrafterBlockEntity.class, n -> { n.remove("Job"); n.put("Plan", new net.minecraft.nbt.ListTag()); n.putInt("Progress", 0); });
        scene.overlay().showText(90).text("It always takes the whole output of the recipe (4 planks give 1 log), and refuses damaged, enchanted, named or filled items")
                .pointAt(util.vector().topOf(unc)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(70).text("Take the parts by hand, or pull them out with funnels. Sneak with an empty hand to take the item back")
                .pointAt(util.vector().blockSurface(unc, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", realityStone()));
        scene.world().modifyBlockEntityNBT(sel, UncrafterBlockEntity.class, n -> n.putBoolean("Socket", true));
        scene.overlay().showText(70).text("A Reality Stone seated nearby runs it with no rotation and no Aether")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    private static CompoundTag stack(String id, int n) { CompoundTag t = stack(ResourceLocation.withDefaultNamespace(id)); t.putInt("count", n); return t; }

    private static void socketEnding(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos sock, Runnable powered) {
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", realityStone()));
        powered.run();
        scene.overlay().showText(70).text("A Reality Stone seated nearby pays for all of it")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void press(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("rewrite_press", "Rewriting matter");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(1, 3, 2), press = util.grid().at(2, 3, 2), depot = util.grid().at(2, 1, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(press), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Rewrite Press stamps blocks into their look-alikes instead of pressing them")
                .pointAt(util.vector().topOf(press)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().modifyBlockEntityNBT(sel, RewritePressBlockEntity.class, n -> n.putInt("Aether", 16));
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(motor);
        String[][] steps = {{"stone", "deepslate"}, {"deepslate", "blackstone"}, {"oak_log", "spruce_log"}};
        for (int i = 0; i < steps.length; i++) {
            ItemStack in = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(steps[i][0])), 16);
            ItemStack out = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(steps[i][1])), 16);
            scene.world().createItemOnBeltLike(depot, Direction.UP, in);
            if (i == 0) scene.overlay().showText(70).text("Whole stacks on a depot, a belt or the floor go one step along their family with every stamp")
                    .pointAt(util.vector().topOf(depot)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
            scene.idle(10);
            scene.world().modifyBlockEntity(press, RewritePressBlockEntity.class, be -> be.getPressingBehaviour().start(com.simibubi.create.content.kinetics.press.PressingBehaviour.Mode.BELT));
            scene.idle(20);
            scene.world().removeItemsFromBelt(depot);
            scene.world().createItemOnBeltLike(depot, Direction.UP, out);
            scene.idle(i == 0 ? 60 : 30);
        }
        scene.world().removeItemsFromBelt(depot);
        scene.overlay().showText(80).text("Every family is a loop and every step can be undone: pick forwards or backwards with a wrench on its side")
                .pointAt(util.vector().blockSurface(press, Direction.SOUTH)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(60).text("1 Aether Dust pays for 8 stamps")
                .pointAt(util.vector().topOf(press)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, RewritePressBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void chroma(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("chroma_mixer", "Recolouring in bulk");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 2, 2), mixer = util.grid().at(2, 1, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(mixer), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Chroma Mixer recolours a whole stack of anything that comes in colours")
                .pointAt(util.vector().blockSurface(mixer, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(mixer), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.RED_DYE));
        scene.world().modifyBlockEntityNBT(sel, ChromaMixerBlockEntity.class, n -> { n.put("Dye", stack("red_dye", 4)); n.putInt("Aether", 8); });
        scene.idle(30);
        scene.overlay().showControls(util.vector().topOf(mixer), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.WHITE_WOOL, 64));
        scene.world().modifyBlockEntityNBT(sel, ChromaMixerBlockEntity.class, n -> n.put("Input", stack("white_wool", 64)));
        scene.overlay().showText(70).text("One dye and one Aether Dust turn the whole stack, wool, glass, concrete, beds or shulker boxes alike")
                .pointAt(util.vector().topOf(mixer)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(40);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.idle(70);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlockEntityNBT(sel, ChromaMixerBlockEntity.class, n -> { n.remove("Input"); n.put("Output", stack("red_wool", 64)); n.put("Dye", stack("red_dye", 3)); n.putInt("Progress", 0); });
        scene.overlay().showText(80).text("Names and contents are kept. Take the result by hand or pull it out with a funnel")
                .pointAt(util.vector().topOf(mixer)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(60).text("It needs 32 RPM from above")
                .pointAt(util.vector().topOf(motor)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, ChromaMixerBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void lathe(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("form_lathe", "Cutting any block into shapes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), lathe = util.grid().at(2, 2, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(lathe), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Form Lathe cuts full blocks into their slabs, stairs, walls, fences, buttons or pressure plates")
                .pointAt(util.vector().topOf(lathe)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(lathe), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.STONE_BRICKS, 16));
        scene.world().modifyBlockEntityNBT(sel, FormLatheBlockEntity.class, n -> { n.put("Input", stack("stone_bricks", 16)); n.putInt("Aether", 8); });
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.overlay().showText(80).text("It finds the shape by name, so blocks from other mods work even without a stonecutter recipe")
                .pointAt(util.vector().topOf(lathe)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(70).text("Pick the shape with a wrench on its side. A block gives 2 slabs, or 1 of any other shape")
                .pointAt(util.vector().blockSurface(lathe, Direction.NORTH)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(60).text("It needs 32 RPM from below; 1 Aether Dust pays for 16 cuts")
                .pointAt(util.vector().blockSurface(lathe, Direction.DOWN)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.world().setKineticSpeed(drive, 0);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, FormLatheBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void chute(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("phase_chute", "Sending items through walls");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos chute = util.grid().at(1, 1, 2), chest = util.grid().at(4, 1, 2), sock = util.grid().at(1, 1, 4);
        Selection sel = util.select().position(chute), wall = util.select().fromTo(2, 1, 1, 3, 3, 3);
        scene.idle(10);
        scene.world().showSection(wall, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(chest), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(sel, Direction.EAST);
        scene.idle(15);
        scene.overlay().showText(70).text("The Phase Chute faces into a wall and sends items through it, up to 8 blocks deep")
                .pointAt(util.vector().blockSurface(chute, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        Item[] sent = {Items.IRON_INGOT, Items.REDSTONE, Items.COPPER_INGOT};
        for (int i = 0; i < sent.length; i++) {
            ItemStack st = new ItemStack(sent[i]);
            scene.world().modifyBlockEntityNBT(sel, PhaseChuteBlockEntity.class, n -> {
                n.put("Last", stack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem())));
                n.putInt("Distance", 3);
                n.putInt("Flight", 16);
            });
            if (i == 0) scene.overlay().showText(70).text("They come out in the first inventory behind the wall, or drop into the first open space past it")
                    .pointAt(util.vector().topOf(chest)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
            scene.idle(i == 0 ? 80 : 25);
        }
        scene.overlay().showText(70).text("Feed it by hand, funnel, chute or belt. 1 Aether Dust carries 64 items")
                .pointAt(util.vector().topOf(chute)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, PhaseChuteBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void transmuter(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("transmuter", "Rewriting worthless matter");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), vat = util.grid().at(2, 2, 2), sock = util.grid().at(4, 1, 2);
        Selection sel = util.select().position(vat), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Transmuter rewrites worthless matter into useful matter, a whole batch at a time")
                .pointAt(util.vector().topOf(vat)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(vat), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.COBBLESTONE, 64));
        scene.world().modifyBlockEntityNBT(sel, TransmuterBlockEntity.class, n -> { n.put("Input", stack("cobblestone", 64)); n.putInt("Aether", 16); });
        scene.idle(30);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.world().modifyBlockEntityNBT(sel, TransmuterBlockEntity.class, n -> { n.put("Result", stack("raw_iron", 1)); n.putInt("Time", 200); n.putInt("Progress", 0); });
        scene.overlay().showText(80).text("It needs 64 RPM from below and a lot of stress. Its rings rise, and the matter dissolves and re-forms")
                .pointAt(util.vector().blockSurface(vat, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(110);
        scene.world().modifyBlockEntityNBT(sel, TransmuterBlockEntity.class, n -> { n.remove("Result"); n.put("Input", stack("cobblestone", 48)); n.put("Output", stack("raw_iron", 1)); n.putInt("Progress", 0); });
        scene.overlay().showText(80).text("16 cobblestone and 2 Aether Dust make a raw iron. Every recipe and its cost is listed in JEI")
                .pointAt(util.vector().topOf(vat)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(90);
        scene.world().setKineticSpeed(drive, 0);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, TransmuterBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void grove(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("genesis_grove", "Growing a field in seconds");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(3, 0, 3), grove = util.grid().at(3, 1, 3), sock = util.grid().at(6, 1, 6);
        Selection sel = util.select().position(grove), drive = util.select().position(motor).add(sel);
        Selection crops = util.select().fromTo(1, 1, 1, 5, 1, 5).substract(sel).substract(util.select().position(sock));
        scene.idle(10);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(crops, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Genesis Grove speeds up everything that grows around it, 9 by 9: crops, trees, cane, cactus and more")
                .pointAt(util.vector().topOf(grove)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().modifyBlockEntityNBT(sel, GenesisGroveBlockEntity.class, n -> n.putInt("Aether", 16));
        scene.world().setKineticSpeed(drive, 64);
        scene.overlay().showText(70).text("Each pulse works like bone meal: once at 32 RPM, twice at 64, three times at 128")
                .pointAt(util.vector().blockSurface(grove, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        for (int age = 2; age <= 7; age += 2) {
            scene.idle(25);
            scene.world().setBlocks(crops, net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, Math.min(7, age + 1)), true);
        }
        scene.idle(20);
        scene.overlay().showText(80).text("Ripe crops are reaped and replanted at once; the harvest goes into any chest or vault touching it")
                .pointAt(util.vector().topOf(grove)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80).text("It acts as the player who placed it, so land claims keep it out of other people's land")
                .pointAt(util.vector().topOf(grove)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.world().setKineticSpeed(drive, 0);
        socketEnding(scene, util, sock, () -> scene.world().modifyBlockEntityNBT(sel, GenesisGroveBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void projector(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("illusion_projector", "Walls that are not there");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos proj = util.grid().at(3, 1, 5), lever = util.grid().at(4, 1, 5);
        Selection sel = util.select().position(proj), room = util.select().fromTo(0, 1, 0, 6, 3, 2);
        scene.idle(10);
        scene.world().showSection(room, Direction.DOWN);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Illusion Projector paints a wall of fake blocks in front of it, in empty air only")
                .pointAt(util.vector().topOf(proj)).placeNearTarget().attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, IllusionProjectorBlockEntity.class, n -> { n.putInt("Aether", 8); n.putInt("ScrollValue", 3); });
        scene.idle(80);
        scene.overlay().showText(70).text("They look real, but anything walks through them: secret doors and hidden rooms")
                .pointAt(util.vector().centerOf(3, 2, 4)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Put a block in the filter slot on its side to pick the look; the value panel on its back sets the size")
                .pointAt(util.vector().topOf(proj)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.overlay().showText(70).text("A redstone signal hides the wall, so it opens like a door")
                .pointAt(util.vector().topOf(lever)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.idle(30);
        socketEnding(scene, util, util.grid().at(6, 1, 6), () -> scene.world().modifyBlockEntityNBT(sel, IllusionProjectorBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void pylon(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("law_pylon", "Rewriting the rules of an area");
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        BlockPos pylon = util.grid().at(4, 1, 4);
        Selection sel = util.select().position(pylon);
        scene.idle(10);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Law Pylon writes one law over a sphere around it")
                .pointAt(util.vector().topOf(pylon)).placeNearTarget().attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, LawPylonBlockEntity.class, n -> { n.putInt("Aether", 16); n.putString("Law", "flight"); n.putInt("Radius", 4); });
        scene.idle(80);
        scene.overlay().showText(90).text("Flight, no damage, no PvP, no fall damage, speed, blindness, no monster spawns, floating items and more")
                .pointAt(util.vector().topOf(pylon)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(90).text("Its panel picks the law, the radius up to 64 blocks, and who it touches: everyone, everyone but you, or only you")
                .pointAt(util.vector().topOf(pylon)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(80).text("Only the player who placed it can open the panel")
                .pointAt(util.vector().topOf(pylon)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80).text("Bigger areas burn Aether faster, and strong laws twice as fast")
                .pointAt(util.vector().topOf(pylon)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        socketEnding(scene, util, util.grid().at(8, 1, 8), () -> scene.world().modifyBlockEntityNBT(sel, LawPylonBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void painter(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("biome_painter", "Painting a new biome");
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(4, 0, 4), painter = util.grid().at(4, 1, 4);
        Selection sel = util.select().position(painter), drive = util.select().position(motor).add(sel);
        Selection ground = util.select().fromTo(0, 1, 0, 8, 1, 8).substract(sel).substract(util.select().position(8, 1, 8));
        scene.idle(10);
        scene.world().showSection(ground, Direction.UP);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80).text("The Biome Painter repaints the biome around it: grass, leaves, water, sky and what spawns")
                .pointAt(util.vector().topOf(painter)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80).text("Its owner picks the biome in the filter slot on its north or south face: sand for desert, a cherry sapling for a cherry grove")
                .pointAt(util.vector().topOf(painter)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, BiomePainterBlockEntity.class, n -> { n.putString("Biome", "desert"); n.putInt("Aether", 16); n.putInt("Water", 0x32A598); });
        scene.idle(90);
        scene.world().setKineticSpeed(drive, 64);
        scene.overlay().showText(80).text("With 64 RPM from below it paints one 4x4 column at a time, spiralling out to the radius on its panel")
                .pointAt(util.vector().blockSurface(painter, Direction.DOWN)).placeNearTarget().attachKeyFrame();
        for (int r = 1; r <= 4; r++) {
            scene.idle(20);
            scene.world().setBlocks(util.select().fromTo(4 - r, 1, 4 - r, 4 + r, 1, 4 + r).substract(sel).substract(util.select().position(8, 1, 8)),
                    net.minecraft.world.level.block.Blocks.SAND.defaultBlockState(), false);
        }
        scene.idle(20);
        scene.overlay().showText(80).text("Columns in land claimed by others are skipped. 1 Aether Dust paints 4 columns")
                .pointAt(util.vector().topOf(painter)).placeNearTarget().colored(PonderPalette.OUTPUT).attachKeyFrame();
        scene.idle(90);
        scene.world().setKineticSpeed(drive, 0);
        socketEnding(scene, util, util.grid().at(8, 1, 8), () -> scene.world().modifyBlockEntityNBT(sel, BiomePainterBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void printer(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("matter_printer", "Printing blocks from neutral matter");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 0, 2), printer = util.grid().at(2, 1, 2);
        Selection sel = util.select().position(printer), drive = util.select().position(motor).add(sel);
        scene.idle(10);
        scene.world().showSection(sel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(printer), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.BRICKS));
        scene.overlay().showText(70).text("Right-click a plain block into the Matter Printer to scan it")
                .pointAt(util.vector().topOf(printer)).placeNearTarget().attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, MatterPrinterBlockEntity.class, n -> n.put("Template", templateTag("minecraft:bricks", 1)));
        scene.idle(80);
        scene.overlay().showText(80).text("Feed it neutral matter, like cobblestone or dirt, and Aether Dust: each print turns 1 matter into a copy")
                .pointAt(util.vector().topOf(printer)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.world().modifyBlockEntityNBT(sel, MatterPrinterBlockEntity.class, n -> { n.put("Matter", templateTag("minecraft:cobblestone", 32)); n.putInt("Aether", 8); });
        scene.world().setKineticSpeed(drive, 64);
        scene.idle(90);
        scene.overlay().showText(80).text("Common blocks cost 1 Aether per 8 prints; uncommon 1 per print; rare 4")
                .pointAt(util.vector().topOf(printer)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80).text("It refuses ores, storage blocks, blocks with data and other valuables")
                .pointAt(util.vector().topOf(printer)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(90);
        scene.world().setKineticSpeed(drive, 0);
        socketEnding(scene, util, util.grid().at(4, 1, 4), () -> scene.world().modifyBlockEntityNBT(sel, MatterPrinterBlockEntity.class, n -> n.putBoolean("Socket", true)));
    }

    static void aetherPipe(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("aether_pipe", "Transporting Aether Dust through pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(0, 1, 2), cog = util.grid().at(0, 1, 3),
                pump = util.grid().at(1, 1, 2), pipe1 = util.grid().at(2, 1, 2),
                window = util.grid().at(3, 1, 2), pipe2 = util.grid().at(4, 1, 2),
                copper = util.grid().at(5, 1, 2);
        Selection drive = util.select().position(shaft).add(util.select().position(cog)).add(util.select().position(pump));
        Selection pipes = util.select().fromTo(2, 1, 2, 5, 1, 2);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft).add(util.select().position(cog)), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(pump), Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.overlay().showText(70).text("A Mechanical Pump pushes the crimson dust through the network")
                .pointAt(util.vector().topOf(pump)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(pipes, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("Aether Dust flows through pipes like any Create fluid")
                .pointAt(util.vector().topOf(pipe1)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Glass windows reveal the flow inside")
                .pointAt(util.vector().topOf(window)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Aether Pipes connect seamlessly to copper Fluid Pipes")
                .pointAt(util.vector().blockSurface(copper, Direction.WEST)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void aetherValve(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("aether_valve", "Controlling the Flow");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(0, 1, 2), cog = util.grid().at(0, 1, 3),
                pipe1 = util.grid().at(1, 1, 2), valve = util.grid().at(2, 1, 2),
                pipe2 = util.grid().at(3, 1, 2), tank = util.grid().at(4, 1, 2);
        Selection drive = util.select().position(shaft).add(util.select().position(cog)).add(util.select().position(valve));
        Selection valveSel = util.select().position(valve);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft).add(util.select().position(cog)), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(1, 1, 2, 4, 1, 2), Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.overlay().showText(70).text("Rotation opens the Aether Valve")
                .pointAt(util.vector().topOf(valve)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("When open, fluid passes freely; the pointer shows the current state")
                .pointAt(util.vector().blockSurface(valve, Direction.EAST)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(drive, -64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.world().modifyBlocks(valveSel, s -> s.setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.ENABLED, false), false);
        scene.idle(20);
        scene.overlay().showText(70).text("Reversing the rotation closes the valve")
                .pointAt(util.vector().topOf(valve)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.world().modifyBlocks(valveSel, s -> s.setValue(com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock.ENABLED, true), false);
        scene.idle(20);
        scene.overlay().showText(70).text("Forward rotation opens it again")
                .pointAt(util.vector().blockSurface(valve, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void aetherTank(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("aether_tank", "Storing Aether Dust");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos pipeW = util.grid().at(0, 1, 2), pipeN = util.grid().at(2, 1, 1),
                tankPos = util.grid().at(2, 1, 2), comp = util.grid().at(3, 1, 2);
        Selection tankSel = util.select().position(tankPos);
        scene.idle(10);
        scene.world().showSection(util.select().position(pipeW).add(util.select().position(pipeN)), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(tankSel.add(util.select().position(comp)), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Aether Tank stores up to 8,000 mB of crimson dust")
                .pointAt(util.vector().topOf(tankPos)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Fill or drain from any connected side")
                .pointAt(util.vector().blockSurface(tankPos, Direction.WEST)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        for (int i = 1; i <= 6; i++) {
            int amount = i * 1333;
            scene.world().modifyBlockEntityNBT(tankSel, com.infinitystones.tensura.compat.create.reality.AetherTankBlockEntity.class,
                    n -> {
                        CompoundTag fluidTag = new CompoundTag();
                        fluidTag.putString("id", "infinity:aether_dust");
                        fluidTag.putInt("amount", amount);
                        CompoundTag tankTag = new CompoundTag();
                        tankTag.put("Fluid", fluidTag);
                        n.put("Tank", tankTag);
                    });
            scene.idle(12);
        }
        scene.overlay().showText(70).text("A Comparator reads how full the tank is")
                .pointAt(util.vector().topOf(comp)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Breaking it keeps the contents inside the item")
                .pointAt(util.vector().blockSurface(tankPos, Direction.DOWN)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    private static net.minecraft.nbt.CompoundTag templateTag(String id, int count) {
        var t = new net.minecraft.nbt.CompoundTag();
        t.putString("id", id); t.putInt("count", count);
        return t;
    }
}
