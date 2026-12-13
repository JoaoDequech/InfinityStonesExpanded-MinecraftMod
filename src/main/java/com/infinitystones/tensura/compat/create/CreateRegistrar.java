package com.infinitystones.tensura.compat.create;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.advancement.StellarCrucibleCraftedTrigger;
import com.infinitystones.tensura.compat.create.advancement.StellarFusionCompletedTrigger;
import com.infinitystones.tensura.compat.create.jei.StellarCrucibleJEICompat;
import net.minecraft.advancements.CriteriaTriggers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Wires Create-conditional registries into the mod bus. Called unconditionally from the main
 * mod constructor; internally gates on {@link CreateCompat#isLoaded()} so nothing touches
 * Create classes when the mod is absent.
 */
public final class CreateRegistrar {
    /**
     * Attach Create integration registries to the mod bus. Safe to call always: when Create
     * is not installed, only the always-present material items are registered.
     */
    public static void init(IEventBus modBus) {
        // Material items always registered (used by Infinity Forge even without Create)
        CreateItems.ITEMS.register(modBus);
        RealityLineCondition.CONDITIONS.register(modBus); // always: recipe files name the condition even without Create

        // Decorative blocks, machines and their block entities only when Create is present
        if (CreateCompat.isLoaded()) {
            // client hooks live in their own class: naming Ponder types in this method would make the JVM load them
            // while verifying CreateRegistrar, and without Create that kills the whole mod (standalone test 12/12)
            if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) com.infinitystones.tensura.compat.create.client.CreateClientHooks.init();
            com.infinitystones.tensura.compat.create.space.DustFluid.register(modBus);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(com.infinitystones.tensura.compat.create.space.FoldBulwarkEventHandler.class);
            CreateBlocks.BLOCKS.register(modBus);
            CreateBlocks.BLOCK_ITEMS.register(modBus);
            CreateMachineBlockEntities.BLOCK_ENTITY_TYPES.register(modBus);
            StellarCrucibleSounds.SOUNDS.register(modBus);
            com.infinitystones.tensura.compat.create.reality.RealitySounds.SOUNDS.register(modBus);
            InfinityRecipeTypes.register(modBus);
            com.infinitystones.tensura.compat.create.reality.TransmutingRecipe.TYPES.register(modBus);
            com.infinitystones.tensura.compat.create.reality.TransmutingRecipe.SERIALIZERS.register(modBus);
            // Register custom advancement triggers for Stellar Crucible
            CriteriaTriggers.register(StellarCrucibleCraftedTrigger.ID.toString(), StellarCrucibleCraftedTrigger.INSTANCE);
            CriteriaTriggers.register(StellarFusionCompletedTrigger.ID.toString(), StellarFusionCompletedTrigger.INSTANCE);
            StellarCrucibleJEICompat.logStatus();
            // Register ItemHandler capability for Stellar Crucible so hoppers/funnels/belts can interact
            modBus.addListener(CreateRegistrar::registerCapabilities);
            modBus.addListener(com.infinitystones.tensura.compat.create.reality.LawNet::register);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(com.infinitystones.tensura.compat.create.reality.LawEvents.class);
            // Event handlers that reference Create types must be registered conditionally here,
            // not via @EventBusSubscriber, to avoid classloading crashes when Create is absent.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(com.infinitystones.tensura.compat.create.space.FoldBulwarkEventHandler.class);
            modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(com.infinitystones.tensura.compat.create.space.FoldRingTrains::register));
            InfinityStones.LOGGER.info("Create detected: cosmic machines, Stellar Crucible and recipes registered");
        } else {
            InfinityStones.LOGGER.info("Create not found: cosmic machines and decorative blocks skipped");
        }
    }

    /**
     * Register ItemHandler capability for Stellar Crucible so hoppers, funnels, belts and
     * mechanical arms can insert/extract items through the standard NeoForge capability system.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                CreateMachineBlockEntities.STELLAR_CRUCIBLE.get(),
                (be, side) -> be.getItemHandlerCapability(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.VOID_CONDENSER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.AETHER_DISTILLER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.AETHER_DISTILLER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.REALITY_FAN.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.REALITY_FAN.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.UNCRAFTER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.REWRITE_PRESS.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.CHROMA_MIXER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.FORM_LATHE.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.PHASE_CHUTE.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.TRANSMUTER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.GENESIS_GROVE.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.ILLUSION_PROJECTOR.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.LAW_PYLON.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.MATTER_PRINTER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.BIOME_PAINTER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.GENESIS_GROVE.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.TRANSMUTER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.FORM_LATHE.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.CHROMA_MIXER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.REWRITE_PRESS.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.UNCRAFTER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.FOLD_CONTROLLER.get(), (be, side) -> be.dust);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.FOLD_PORT.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.VOID_CONDENSER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.FOLD_CONTROLLER.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.SPACE_TANK.get(), (be, side) -> be.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.SPACE_VAULT.get(), (be, side) -> be.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.SPACE_TANK_HORIZONTAL.get(), (be, side) -> be.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.SPACE_VAULT_VERTICAL.get(), (be, side) -> be.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.AETHER_TANK.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.FOLD_BELT_GATE.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.GRAVITY_WELL.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.STELLAR_CARTOGRAPHER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.TEMPORAL_CHIME.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.TEMPORAL_CHIME.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CreateMachineBlockEntities.CHRONAL_GRINDER.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateMachineBlockEntities.CHRONAL_GRINDER.get(), (be, side) -> be.tank);
    }

    private CreateRegistrar() {}
}