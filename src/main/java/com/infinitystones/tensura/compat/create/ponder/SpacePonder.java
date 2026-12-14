package com.infinitystones.tensura.compat.create.ponder;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.CreateBlocks;
import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.CosmicReactorBlockEntity;
import com.infinitystones.tensura.compat.create.space.SpaceTankBlockEntity;
import com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity;
import com.infinitystones.tensura.compat.create.space.StoneSocketBlockEntity;
import com.infinitystones.tensura.compat.create.space.SpatialCompressorBlockEntity;
import com.infinitystones.tensura.compat.create.space.FoldBeltGateBlockEntity;
import com.infinitystones.tensura.compat.create.space.VoidCondenserBlockEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Ponder scenes of the Space line (client only, added from CreateRegistrar). Texts live in en_us under infinity.ponder.*. */
public class SpacePonder implements PonderPlugin {
    @Override public String getModId() { return InfinityStones.MOD_ID; }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(CreateBlocks.VOID_CONDENSER.getId(), "space/void_condenser", SpacePonder::condenser);
        helper.addStoryBoard(CreateBlocks.FOLD_CONTROLLER.getId(), "space/fold_ring", SpacePonder::foldRing);
        helper.addStoryBoard(CreateBlocks.FOLD_CASING.getId(), "space/fold_ring", SpacePonder::foldRing);
        helper.addStoryBoard(CreateBlocks.STONE_SOCKET.getId(), "space/stone_socket", SpacePonder::socket);
        helper.addStoryBoard(CreateBlocks.VOID_CONDENSER.getId(), "space/dust_pipe", SpacePonder::dustPipe);
        helper.addStoryBoard(CreateBlocks.FOLD_CONTROLLER.getId(), "space/dust_pipe", SpacePonder::dustPipe);
        helper.addStoryBoard(CreateBlocks.FOLD_PORT.getId(), "space/fold_port", SpacePonder::port);
        helper.addStoryBoard(CreateBlocks.SPACE_TANK.getId(), "space/space_tank", SpacePonder::spaceTank);
        helper.addStoryBoard(CreateBlocks.SPACE_TANK_HORIZONTAL.getId(), "space/space_tank", SpacePonder::spaceTank);
        helper.addStoryBoard(CreateBlocks.SPACE_VAULT.getId(), "space/space_vault", SpacePonder::spaceVault);
        helper.addStoryBoard(CreateBlocks.SPACE_VAULT_VERTICAL.getId(), "space/space_vault", SpacePonder::spaceVault);
        helper.addStoryBoard(CreateBlocks.COSMIC_REACTOR_BLOCK.getId(), "space/cosmic_reactor", SpacePonder::cosmicReactor);
        helper.addStoryBoard(CreateBlocks.SPATIAL_COMPRESSOR.getId(), "space/spatial_compressor", SpacePonder::spatialCompressor);
        helper.addStoryBoard(CreateBlocks.FOLD_BELT_GATE.getId(), "space/fold_belt_gate", SpacePonder::foldBeltGate);
        helper.addStoryBoard(CreateBlocks.GRAVITY_WELL.getId(), "space/gravity_well", SpacePonder::gravityWell);
        helper.addStoryBoard(CreateBlocks.FOLD_ELEVATOR.getId(), "space/fold_elevator", SpacePonder::foldElevator);
        helper.addStoryBoard(CreateBlocks.FOLD_BULWARK.getId(), "space/fold_bulwark", SpacePonder::foldBulwark);
        helper.addStoryBoard(CreateBlocks.STELLAR_CARTOGRAPHER.getId(), "space/stellar_cartographer", SpacePonder::stellarCartographer);
        helper.addStoryBoard(CreateBlocks.STELLAR_CRUCIBLE_BLOCK.getId(), "space/stellar_crucible", SpacePonder::stellarCrucible);
    }

    private static CompoundTag spaceStone() {
        CompoundTag t = new CompoundTag();
        t.putString("id", ModItems.SPACE_STONE.getId().toString());
        t.putInt("count", 1);
        return t;
    }

    static void condenser(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("void_condenser", "Condensing Void Dust");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), cond = util.grid().at(2, 2, 2), sock = util.grid().at(4, 1, 2);
        Selection condSel = util.select().position(cond);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(condSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60).text("The Void Condenser presses Eyes of Ender and Space Residue into Void Dust")
                .pointAt(util.vector().topOf(cond)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.world().setKineticSpeed(util.select().position(motor).add(condSel), 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.overlay().showText(60).text("It needs at least " + VoidCondenserBlockEntity.MIN_RPM + " RPM from a shaft below")
                .pointAt(util.vector().blockSurface(cond, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(70);
        scene.overlay().showControls(util.vector().topOf(cond), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.ENDER_EYE));
        scene.overlay().showText(70).text("Insert by hand or with funnels and hoppers: an Eye gives " + VoidCondenserBlockEntity.EYE_YIELD
                        + " dust, a Space Residue gives " + VoidCondenserBlockEntity.RESIDUE_YIELD)
                .pointAt(util.vector().topOf(cond)).placeNearTarget().attachKeyFrame();
        for (int i = 1; i <= 6; i++) {
            int out = i * 8;
            scene.world().modifyBlockEntityNBT(condSel, VoidCondenserBlockEntity.class, n -> n.putInt("Output", out));
            scene.idle(12);
        }
        scene.overlay().showText(70).text("The dial and the glowing chamber show how much dust is stored. Take it out by hand or pull it with a funnel")
                .pointAt(util.vector().blockSurface(cond, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(util.select().position(motor).add(condSel), 0);
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", spaceStone()));
        scene.world().modifyBlockEntityNBT(condSel, VoidCondenserBlockEntity.class, n -> n.putBoolean("Socket", true));
        scene.overlay().showText(70).text("A Space Stone seated in a Stone Socket nearby runs it without any rotation")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void dustPipe(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("dust_pipe", "Piping Void Dust");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos cond = util.grid().at(1, 2, 2), pump = util.grid().at(2, 2, 2), tank = util.grid().at(4, 2, 2), ctrl = util.grid().at(6, 2, 2);
        Selection drive = util.select().fromTo(2, 2, 3, 3, 2, 3).add(util.select().position(pump));
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(1, 1, 2, 1, 2, 2), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(cond), VoidCondenserBlockEntity.class, n -> n.putInt("Output", 64));
        scene.idle(15);
        scene.overlay().showText(70).text("Void Dust also flows like a fluid: one dust is 100 mB")
                .pointAt(util.vector().topOf(cond)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().fromTo(2, 2, 2, 3, 2, 3), Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(util.grid().at(3, 2, 3));
        scene.overlay().showText(70).text("A Mechanical Pump draws the dust out of the Condenser into pipes")
                .pointAt(util.vector().centerOf(pump)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70).text("Glass pipes and Fluid Tanks show the drifting grains as they pass")
                .pointAt(util.vector().centerOf(tank)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().fromTo(5, 2, 2, 6, 2, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).text("A Fold Controller takes piped dust straight into its reservoir to pay for crossings")
                .pointAt(util.vector().topOf(ctrl)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    static void port(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("fold_port", "Sending items through a Fold Ring");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos port = util.grid().at(2, 2, 2);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(1, 1, 2, 1, 3, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(port), Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(70).text("Attach a Fold Port to the outside of a formed Fold Ring")
                .pointAt(util.vector().blockSurface(port, Direction.EAST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().fromTo(2, 3, 2, 2, 4, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).text("Funnels, hoppers or chutes feed it: while the portal is open, items fly through it to the paired ring's port")
                .pointAt(util.vector().topOf(port)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80).text("The ring's filter and dust toll apply; items the filter refuses stay in the funnel instead of clogging the port")
                .pointAt(util.vector().centerOf(port)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(70).text("At the other ring, pull the arrivals out of its port with a hopper or funnel. Throwing items into the portal still works too")
                .pointAt(util.vector().centerOf(port)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void foldRing(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("fold_ring", "Building a Fold Ring");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.scaleSceneView(0.65f);
        scene.setSceneOffsetY(-1.5f);
        BlockPos motor = util.grid().at(3, 1, 3), ctrl = util.grid().at(3, 2, 3);
        Selection ctrlSel = util.select().position(ctrl);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(ctrlSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60).text("The Fold Controller opens a gate to another controller, even in another dimension")
                .pointAt(util.vector().topOf(ctrl)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        for (int y = 2; y <= 6; y++) {
            scene.world().showSection(util.select().fromTo(1, y, 3, 5, y, 3).substract(ctrlSel), Direction.DOWN);
            scene.idle(5);
        }
        scene.overlay().showText(70).text("Build an upright square ring (5x5 up to 15x15) of Fold Casing around it, the controller in the middle of the bottom edge. The inside must stay open")
                .pointAt(util.vector().centerOf(util.grid().at(3, 4, 3))).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.world().setKineticSpeed(util.select().position(motor).add(ctrlSel), 32);
        scene.effects().rotationSpeedIndicator(motor);
        scene.overlay().showText(60).text("Power it with rotation from below, or with a seated Space Stone nearby")
                .pointAt(util.vector().blockSurface(ctrl, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(70);
        scene.overlay().showControls(util.vector().blockSurface(ctrl, Direction.NORTH), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(CreateItems.VOID_DUST.get()));
        scene.overlay().showText(60).text("Each crossing costs Void Dust: right-click to fill it, or feed it with funnels")
                .pointAt(util.vector().blockSurface(ctrl, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.overlay().showControls(util.vector().blockSurface(ctrl, Direction.NORTH), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(CreateItems.FOLD_CARD.get()));
        scene.overlay().showText(70).text("To link, right-click this controller with a Fold Card, then right-click the other one")
                .pointAt(util.vector().blockSurface(ctrl, Direction.NORTH)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        Vec3 front = util.vector().of(3.5, 2.875, 3 - 0.02);
        scene.overlay().showFilterSlotInput(front, Direction.NORTH, 60);
        scene.overlay().showText(60).text("The front slot filters what may cross, and how many items at a time")
                .pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.overlay().showText(60).text("The slot on the back picks who may cross: everything, items only, no players or players only")
                .pointAt(util.vector().of(3.5, 2.875, 4.02)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        scene.markAsFinished();
    }

    static void socket(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("stone_socket", "The Stone Socket");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos sock = util.grid().at(1, 1, 2), cond = util.grid().at(3, 1, 2);
        scene.idle(10);
        scene.world().showSection(util.select().position(sock), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(sock), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(ModItems.SPACE_STONE.get()));
        scene.world().modifyBlockEntityNBT(util.select().position(sock), StoneSocketBlockEntity.class, n -> n.put("Stone", spaceStone()));
        scene.overlay().showText(70).text("Seat an Infinity Stone in the Stone Socket: the claws close and the stone powers its line")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().showSection(util.select().position(cond), Direction.DOWN);
        scene.world().modifyBlockEntityNBT(util.select().position(cond), VoidCondenserBlockEntity.class, n -> { n.putBoolean("Socket", true); n.putInt("Output", 24); });
        scene.overlay().showText(70).text("Machines of that stone's line within " + com.infinitystones.tensura.compat.create.space.SocketIndex.RANGE
                        + " blocks run without rotation")
                .pointAt(util.vector().topOf(cond)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(60).text("Only the player who seated the stone can take it back")
                .pointAt(util.vector().topOf(sock)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(70);
        scene.markAsFinished();
    }

    static void spaceTank(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/space_tank", "The Space Tank");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();

        // Tank multiblock: 2x2 wide x 3 tall at (3,1,3)-(4,3,4)
        Selection tankSel = util.select().fromTo(3, 1, 3, 4, 3, 4);
        BlockPos controller = util.grid().at(3, 1, 3);
        BlockPos pump = util.grid().at(2, 1, 3);
        BlockPos pipe = util.grid().at(1, 1, 3);
        BlockPos comparator = util.grid().at(5, 1, 3);
        BlockPos lamp = util.grid().at(6, 1, 3);

        scene.idle(10);
        scene.world().showSection(tankSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Space Tank is a Create-compatible multiblock that stores any fluid with virtually unlimited capacity")
                .pointAt(util.vector().topOf(util.grid().at(3, 2, 3))).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        // Show pump + pipe
        scene.world().showSection(util.select().position(pipe).add(util.select().position(pump)), Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(util.select().position(pump), 64);
        scene.effects().rotationSpeedIndicator(pump);
        scene.idle(10);

        // Fill sequence using modifyBlockEntity on the controller
        int[] fillSteps = {2000, 5000, 10000, 20000, 40000, 60000};
        for (int amt : fillSteps) {
            scene.world().modifyBlockEntity(controller, SpaceTankBlockEntity.class, be -> {
                be.getTankInventory().fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amt), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            });
            scene.idle(8);
        }
        scene.overlay().showText(70).text("Fill or drain from any side using pipes and pumps. The fluid level rises visibly through the glass walls")
                .pointAt(util.vector().blockSurface(controller, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);

        // Show comparator + lamp
        scene.world().showSection(util.select().position(comparator).add(util.select().position(lamp)), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70).text("A Comparator reads the fill level and outputs a redstone signal proportional to how full the tank is")
                .pointAt(util.vector().blockSurface(comparator, Direction.EAST)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);

        // Space Link demo
        scene.overlay().showControls(util.vector().blockSurface(controller, Direction.NORTH), Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(Items.NAME_TAG));
        scene.overlay().showText(70).text("Place any item in the filter slot on the controller to create a Space Link channel. Tanks sharing the same item share one fluid buffer across any distance")
                .pointAt(util.vector().blockSurface(controller, Direction.NORTH)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void spaceVault(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/space_vault", "The Space Vault");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        Selection vaultSel = util.select().fromTo(2, 1, 2, 4, 2, 4);
        scene.idle(10);
        scene.world().showSection(vaultSel, Direction.DOWN);
        // Form the 3x1x3 vault multiblock: center block is controller
        BlockPos controllerPos = util.grid().at(3, 1, 3);
        scene.world().modifyBlockEntityNBT(util.select().position(controllerPos),
                com.infinitystones.tensura.compat.create.space.SpaceVaultBlockEntity.class,
                n -> {
                    n.putInt("Length", 3);
                    n.putInt("Width", 3);
                    n.putInt("Height", 1);
                    n.putBoolean("Controller", true);
                });
        scene.idle(15);
        scene.overlay().showText(70).text("The Space Vault holds 20 slots of items per block and grows like a Create vault: stack them to expand the inventory")
                .pointAt(util.vector().topOf(util.grid().at(3, 2, 3))).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.NORTH), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.IRON_INGOT));
        scene.overlay().showText(70).text("Funnels, hoppers and belts insert and extract from any side. Goggles show the contents at a glance")
                .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.NORTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Link two vaults with a Space Link: they share one inventory across any distance, even between dimensions")
                .pointAt(util.vector().topOf(util.grid().at(3, 2, 3))).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void cosmicReactor(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/cosmic_reactor", "The Cosmic Reactor");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(2, 1, 3), cog = util.grid().at(2, 1, 2), reactor = util.grid().at(2, 1, 1);
        Selection reactorSel = util.select().position(reactor);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(cog), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(shaft).add(util.select().position(cog)), 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);
        scene.world().showSection(reactorSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Cosmic Reactor converts rotation into Cosmic Energy. It runs between " + CosmicReactorBlockEntity.MIN_RPM + " and " + CosmicReactorBlockEntity.MAX_RPM + " RPM. Below " + CosmicReactorBlockEntity.MIN_RPM + " it stops")
                .pointAt(util.vector().topOf(reactor)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("A shaft connects from the front or back face along its facing axis. A cogwheel transfers the rotation into the reactor's internal generator")
                .pointAt(util.vector().blockSurface(reactor, Direction.SOUTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        String[] states = {"IDLE", "STARTING", "WORKING", "COMPLETED"};
        for (String state : states) {
            scene.world().modifyBlockEntityNBT(reactorSel, CosmicReactorBlockEntity.class, n -> n.putString("MachineState", state));
            scene.idle(15);
        }
        scene.overlay().showText(70).text("It stores Cosmic Energy internally. When full, it flashes and resets to begin a new cycle. The accumulated energy powers advanced Create-line machines")
                .pointAt(util.vector().topOf(reactor)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Base stress impact is " + CosmicReactorBlockEntity.BASE_STRESS + ". Running outside the safe RPM band stalls the cycle until speed normalizes")
                .pointAt(util.vector().centerOf(reactor)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void spatialCompressor(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/spatial_compressor", "The Spatial Compressor");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(3, 1, 3), cog = util.grid().at(3, 2, 3), comp = util.grid().at(3, 3, 3);
        Selection compSel = util.select().position(comp);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(cog), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(shaft).add(util.select().position(cog)), 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);
        scene.world().showSection(compSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Spatial Compressor compresses 9 identical blocks into a single Folded Block for dense logistics. It requires at least 64 RPM to operate")
                .pointAt(util.vector().topOf(comp)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        // Show compress mode: 9 blocks in, 1 folded out
        scene.overlay().showText(70).text("In Compress mode, feed 9 of the same block from the top or sides. The machine processes them into one Folded Block that exits from the bottom")
                .pointAt(util.vector().blockSurface(comp, Direction.UP)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        // Simulate compression via NBT
        CompoundTag compressNbt = new CompoundTag();
        CompoundTag inv = new CompoundTag();
        CompoundTag foldedItem = new CompoundTag();
        foldedItem.putString("id", CreateItems.FOLDED_BLOCK.getId().toString());
        foldedItem.putInt("count", 1);
        inv.put("Slot9", foldedItem);
        compressNbt.put("Inventory", inv);
        scene.world().modifyBlockEntityNBT(compSel, SpatialCompressorBlockEntity.class, n -> n.merge(compressNbt));
        scene.idle(20);
        // Show decompress mode
        scene.overlay().showText(70).text("Switch to Decompress mode with the scroll panel. A Folded Block fed in returns the original 9 blocks, preserving all enchantments, names and damage")
                .pointAt(util.vector().centerOf(comp)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Folded Blocks cannot be compressed again, and items with containers or max stack size 1 are rejected to prevent exploits")
                .pointAt(util.vector().blockSurface(comp, Direction.NORTH)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void foldBeltGate(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/fold_belt_gate", "The Fold Belt Gate");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(3, 1, 3), cog = util.grid().at(3, 2, 3);
        BlockPos gateA = util.grid().at(3, 1, 1), gateB = util.grid().at(3, 1, 5);
        Selection gateASel = util.select().position(gateA);
        Selection gateBSel = util.select().position(gateB);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(cog), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(shaft).add(util.select().position(cog)), 16);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);
        scene.world().showSection(gateASel.add(gateBSel), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Fold Belt Gate teleports items between two paired gates across any distance or dimension. It sits at the end of a Create belt and requires at least 16 RPM to operate")
                .pointAt(util.vector().topOf(gateA)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().blockSurface(gateA, Direction.NORTH), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(CreateItems.FOLD_CARD.get()));
        scene.overlay().showText(70).text("Link two gates with a Fold Card: right-click the first gate to save its position, then right-click the second to pair them. The card is consumed on link")
                .pointAt(util.vector().topOf(gateA)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);
        // Simulate linked state via NBT
        CompoundTag linkNbt = new CompoundTag();
        linkNbt.putString("LinkDim", "minecraft:overworld");
        linkNbt.putLong("LinkPos", gateB.asLong());
        scene.world().modifyBlockEntityNBT(gateASel, FoldBeltGateBlockEntity.class, n -> n.merge(linkNbt));
        CompoundTag linkNbtB = new CompoundTag();
        linkNbtB.putString("LinkDim", "minecraft:overworld");
        linkNbtB.putLong("LinkPos", gateA.asLong());
        scene.world().modifyBlockEntityNBT(gateBSel, FoldBeltGateBlockEntity.class, n -> n.merge(linkNbtB));
        scene.idle(20);
        scene.overlay().showText(70).text("Items entering from the back face are buffered (1 stack) and teleported to the partner's front face. If an inventory or belt is in front of the partner, items insert directly; otherwise they eject as entities")
                .pointAt(util.vector().blockSurface(gateB, Direction.SOUTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Both gates must be powered and their chunks loaded for transfer to occur. Breaking a gate drops its buffer contents safely via the loot table")
                .pointAt(util.vector().centerOf(gateA)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void gravityWell(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/gravity_well", "The Gravity Well");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos shaft = util.grid().at(3, 1, 3), cog = util.grid().at(3, 2, 3), well = util.grid().at(3, 3, 3);
        Selection wellSel = util.select().position(well);
        scene.idle(10);
        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(cog), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(shaft).add(util.select().position(cog)), 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);
        scene.world().showSection(wellSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).text("The Gravity Well pulls dropped items and experience orbs into its internal buffer using rotation. It requires at least 32 RPM to operate")
                .pointAt(util.vector().topOf(well)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("The pull radius scales with speed: 4 blocks at 32 RPM, up to 12 blocks at 256 RPM. Only loose items and XP orbs are affected; mobs and players are never pulled")
                .pointAt(util.vector().centerOf(well)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        // Simulate items being collected via NBT
        CompoundTag bufferNbt = new CompoundTag();
        CompoundTag bufItems = new CompoundTag();
        CompoundTag item0 = new CompoundTag();
        item0.putString("id", "minecraft:iron_ingot");
        item0.putInt("count", 12);
        bufItems.put("Slot0", item0);
        CompoundTag item1 = new CompoundTag();
        item1.putString("id", "minecraft:diamond");
        item1.putInt("count", 3);
        bufItems.put("Slot1", item1);
        bufferNbt.put("Buffer", bufItems);
        scene.world().modifyBlockEntityNBT(wellSel, com.infinitystones.tensura.compat.create.space.GravityWellBlockEntity.class, n -> n.merge(bufferNbt));
        scene.idle(20);
        scene.overlay().showText(70).text("Collected items fill a 9-slot buffer that funnels, hoppers and mechanical arms can extract from any side except the front. Experience orbs are converted into Bottles of Enchanting")
                .pointAt(util.vector().blockSurface(well, Direction.NORTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Mini Gems are never pulled to prevent accidental loss. Breaking the block drops all buffered items safely via the loot table")
                .pointAt(util.vector().blockSurface(well, Direction.SOUTH)).placeNearTarget().colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void foldElevator(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/fold_elevator", "The Fold Elevator");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();

        BlockPos shaft = util.grid().at(3, 1, 3);
        BlockPos cog = util.grid().at(3, 2, 3);
        BlockPos bottomElev = util.grid().at(3, 3, 3);
        BlockPos topElev = util.grid().at(3, 6, 3);

        Selection shaftSel = util.select().position(shaft);
        Selection cogSel = util.select().position(cog);
        Selection bottomSel = util.select().position(bottomElev);
        Selection topSel = util.select().position(topElev);

        scene.idle(10);
        scene.world().showSection(shaftSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(cogSel, Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(shaftSel.add(cogSel), 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);

        scene.world().showSection(bottomSel, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(topSel, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70).text("The Fold Elevator teleports players vertically between linked floors sharing the same filter item. It requires at least 48 RPM to operate")
                .pointAt(util.vector().topOf(bottomElev)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Place a filter item in the slot to join a network. All elevators with the same filter form a vertical chain sorted by Y level. Jump on top to go up, sneak to go down")
                .pointAt(util.vector().centerOf(bottomElev)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Both the origin and destination must be powered and have two air blocks above for safe arrival. A one-second cooldown prevents rapid re-triggering")
                .pointAt(util.vector().centerOf(topElev)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("By default, travel is limited to the same dimension. Goggles show the network size and all floor positions when sneaking")
                .pointAt(util.vector().blockSurface(bottomElev, Direction.NORTH)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);

        scene.markAsFinished();
    }

    static void foldBulwark(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/fold_bulwark", "The Fold Bulwark");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();

        BlockPos shaft = util.grid().at(3, 1, 3);
        BlockPos cog = util.grid().at(3, 2, 3);
        BlockPos bulwark = util.grid().at(3, 3, 3);
        Selection shaftSel = util.select().position(shaft);
        Selection cogSel = util.select().position(cog);
        Selection bulwarkSel = util.select().position(bulwark);

        scene.idle(10);
        scene.world().showSection(shaftSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(cogSel, Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(shaftSel.add(cogSel), 64);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);

        scene.world().showSection(bulwarkSel, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70).text("The Fold Bulwark creates a protective dome powered by kinetic rotation. Use the scroll value to select one of three shield tiers")
                .pointAt(util.vector().topOf(bulwark)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Tier I blocks explosions and stops incoming projectiles. Tier II also reduces damage taken inside the dome. Tier III prevents all block breaking")
                .pointAt(util.vector().centerOf(bulwark)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Bosses ignore damage reduction. When respect_claims is enabled, the shield does not protect blocks inside another player's claims")
                .pointAt(util.vector().blockSurface(bulwark, Direction.NORTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);

        scene.markAsFinished();
    }

    static void stellarCartographer(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/stellar_cartographer", "The Stellar Cartographer");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();

        BlockPos shaft = util.grid().at(3, 1, 3);
        BlockPos cog = util.grid().at(3, 2, 3);
        BlockPos cartographer = util.grid().at(3, 3, 3);
        Selection shaftSel = util.select().position(shaft);
        Selection cogSel = util.select().position(cog);
        Selection cartSel = util.select().position(cartographer);

        scene.idle(10);
        scene.world().showSection(shaftSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(cogSel, Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(shaftSel.add(cogSel), 96);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);

        scene.world().showSection(cartSel, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70).text("The Stellar Cartographer scans for the nearest vanilla structure of a chosen type. It requires at least 96 RPM to operate")
                .pointAt(util.vector().topOf(cartographer)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Insert an empty Fold Card in the first slot and Void Dust in the second. Use the scroll to select which structure type to search for")
                .pointAt(util.vector().centerOf(cartographer)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("When a structure is found, the Fold Card is engraved with its location. Higher RPM increases scan radius: 16 chunks at 96 RPM, 32 chunks at 256 RPM")
                .pointAt(util.vector().blockSurface(cartographer, Direction.NORTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);

        scene.markAsFinished();
    }

    static void stellarCrucible(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("space/stellar_crucible", "The Stellar Crucible");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();

        BlockPos shaft = util.grid().at(3, 1, 3);
        BlockPos cog = util.grid().at(3, 2, 3);
        BlockPos crucible = util.grid().at(3, 3, 3);
        Selection shaftSel = util.select().position(shaft);
        Selection cogSel = util.select().position(cog);
        Selection crucibleSel = util.select().position(crucible);

        scene.idle(10);
        scene.world().showSection(shaftSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(cogSel, Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(shaftSel.add(cogSel), 128);
        scene.effects().rotationSpeedIndicator(cog);
        scene.idle(10);

        scene.world().showSection(crucibleSel, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70).text("The Stellar Crucible fuses items using an Infinity Stone as a permanent catalyst. It requires between 32 and 256 RPM to operate, with 128 RPM being optimal")
                .pointAt(util.vector().topOf(crucible)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Place an Infinity Stone in the gem slot (right-click). The stone determines which stellar fusion recipes are available and modifies outputs")
                .pointAt(util.vector().centerOf(crucible)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Insert input items from the top or sides. Output is extracted from the bottom only. Stress scales from 8 to 24 su depending on RPM")
                .pointAt(util.vector().blockSurface(crucible, Direction.NORTH)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(70).text("Above 256 RPM the machine overloads and stalls. Goggles show the current state, RPM band, progress and accumulated cosmic energy")
                .pointAt(util.vector().blockSurface(crucible, Direction.SOUTH)).placeNearTarget().colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(80);

        scene.markAsFinished();
    }

}
