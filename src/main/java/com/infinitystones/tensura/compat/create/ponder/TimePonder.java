package com.infinitystones.tensura.compat.create.ponder;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.CreateBlocks;
import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.time.ChronalGrinderBlockEntity;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ponder scenes for the Time Create addon line (client only, added from CreateRegistrar). */
public class TimePonder implements PonderPlugin {
    @Override public String getModId() { return InfinityStones.MOD_ID; }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(CreateBlocks.CHRONAL_GRINDER.getId(), "time/chronal_grinder", TimePonder::grinder);
        helper.addStoryBoard(CreateBlocks.TEMPORAL_CHIME.getId(), "time/temporal_chime", TimePonder::chime);
    }

    static void grinder(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("chronal_grinder", "Processing Sand with the Chronal Grinder");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), grinder = util.grid().at(2, 2, 2);
        Selection grinderSel = util.select().position(grinder);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(grinderSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60).text("The Chronal Grinder requires rotational power from below (min " + ChronalGrinderBlockEntity.MIN_RPM + " RPM)")
                .pointAt(util.vector().blockSurface(grinder, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(70);
        scene.world().setKineticSpeed(util.select().position(motor).add(grinderSel), 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(grinder), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.SAND));
        scene.overlay().showText(70).text("Right-click with Sand or Time Residue to feed it. Residue produces far more output")
                .pointAt(util.vector().topOf(grinder)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("Empty hand retrieves Chronal Sand. A pump can extract the Chronal Dust fluid from any side")
                .pointAt(util.vector().blockSurface(grinder, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }

    static void chime(SceneBuilder b, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(b);
        scene.title("temporal_chime", "Redstone Pulses with the Temporal Chime");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos motor = util.grid().at(2, 1, 2), chime = util.grid().at(2, 2, 2);
        Selection chimeSel = util.select().position(chime);
        scene.idle(10);
        scene.world().showSection(util.select().position(motor), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(chimeSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60).text("The Temporal Chime needs rotational power from below (min 16 RPM) and Chronal Sand fuel")
                .pointAt(util.vector().blockSurface(chime, Direction.DOWN)).placeNearTarget().colored(PonderPalette.INPUT).attachKeyFrame();
        scene.idle(70);
        scene.world().setKineticSpeed(util.select().position(motor).add(chimeSel), 64);
        scene.effects().rotationSpeedIndicator(motor);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(chime), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(CreateItems.CHRONAL_SAND.get()));
        scene.overlay().showText(70).text("Right-click with Chronal Sand to fuel it. A Stone Socket removes the fuel cost entirely")
                .pointAt(util.vector().topOf(chime)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70).text("It emits a 2-tick redstone pulse at intervals based on RPM. Scroll to adjust the divider (1x/2x/4x/8x)")
                .pointAt(util.vector().blockSurface(chime, Direction.NORTH)).placeNearTarget().colored(PonderPalette.BLUE).attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }
}