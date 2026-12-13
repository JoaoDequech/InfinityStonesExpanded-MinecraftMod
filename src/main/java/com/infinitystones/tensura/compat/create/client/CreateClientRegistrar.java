package com.infinitystones.tensura.compat.create.client;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.CreateCompat;
import com.infinitystones.tensura.compat.create.CreateMachineBlockEntities;
import com.simibubi.create.content.fluids.pipes.TransparentStraightPipeRenderer;
import com.infinitystones.tensura.compat.create.CosmicReactorBlockEntity;
import com.infinitystones.tensura.compat.create.StellarCrucibleBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Client-side registration for Create-conditional renderers and model layers.
 * Only active when Create is loaded; gated by {@link CreateCompat#isLoaded()}.
 */
@EventBusSubscriber(modid = InfinityStones.MOD_ID, value = Dist.CLIENT)
public final class CreateClientRegistrar {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (!CreateCompat.isLoaded()) return;
        event.registerBlockEntityRenderer(
                CreateMachineBlockEntities.STELLAR_CRUCIBLE.get(),
                StellarCrucibleRenderer::new);
        event.registerBlockEntityRenderer(
                CreateMachineBlockEntities.COSMIC_REACTOR.get(),
                CosmicReactorRenderer::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.VOID_CONDENSER.get(), SpaceRenderers.Condenser::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.AETHER_DISTILLER.get(), RealityRenderers.Distiller::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.REALITY_FAN.get(), RealityRenderers.Fan::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.UNCRAFTER.get(), RealityRenderers.Uncrafter::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.REWRITE_PRESS.get(), RealityRenderers.Press::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.CHROMA_MIXER.get(), RealityRenderers.Chroma::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.FORM_LATHE.get(), RealityRenderers.Lathe::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.PHASE_CHUTE.get(), RealityRenderers.Chute::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.TRANSMUTER.get(), RealityRenderers.Transmuter::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.GENESIS_GROVE.get(), RealityRenderers.Grove::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.ILLUSION_PROJECTOR.get(), RealityRenderers.Projector::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.LAW_PYLON.get(), RealityRenderers.Pylon::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.BIOME_PAINTER.get(), RealityRenderers.Painter::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.MATTER_PRINTER.get(), RealityRenderers.Printer::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.FOLD_CONTROLLER.get(), SpaceRenderers.Controller::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.STONE_SOCKET.get(), SpaceRenderers.Socket::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.FOLD_PORT.get(), SpaceRenderers.Port::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.SPACE_TANK.get(), SpaceStorageRenderers.Tank::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.SPACE_VAULT.get(), SpaceStorageRenderers.Vault::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.SPACE_TANK_HORIZONTAL.get(), SpaceStorageRenderers.Tank::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.SPACE_VAULT_VERTICAL.get(), SpaceStorageRenderers.Vault::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.AETHER_PIPE_WINDOW.get(), TransparentStraightPipeRenderer::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.AETHER_VALVE.get(), AetherValveRenderer::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.AETHER_TANK.get(), AetherTankRenderer::new);
        event.registerBlockEntityRenderer(CreateMachineBlockEntities.STELLAR_CARTOGRAPHER.get(), StellarCartographerRenderer::new);
    }

    @SubscribeEvent
    public static void registerFluids(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        if (!CreateCompat.isLoaded()) return;
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            private final net.minecraft.resources.ResourceLocation still = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "block/fluid/void_dust_still");
            private final net.minecraft.resources.ResourceLocation flow = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "block/fluid/void_dust_flow");
            @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return still; }
            @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return flow; }
        }, com.infinitystones.tensura.compat.create.space.DustFluid.TYPE.get());
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            private final net.minecraft.resources.ResourceLocation still = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "block/fluid/aether_dust_still");
            private final net.minecraft.resources.ResourceLocation flow = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "block/fluid/aether_dust_flow");
            @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return still; }
            @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return flow; }
        }, com.infinitystones.tensura.compat.create.space.DustFluid.AETHER_TYPE.get());
        // These two machines are drawn only by their block-entity renderer: their items draw that same renderer
        // (vanilla chest trick), or the inventory slot stays empty.
        event.registerItem(machineItem(() -> new StellarCrucibleBlockEntity(CreateMachineBlockEntities.STELLAR_CRUCIBLE.get(), BlockPos.ZERO,
                com.infinitystones.tensura.compat.create.CreateBlocks.STELLAR_CRUCIBLE_BLOCK.get().defaultBlockState())),
                com.infinitystones.tensura.compat.create.CreateBlocks.STELLAR_CRUCIBLE_ITEM.get());
        event.registerItem(machineItem(() -> new CosmicReactorBlockEntity(CreateMachineBlockEntities.COSMIC_REACTOR.get(), BlockPos.ZERO,
                com.infinitystones.tensura.compat.create.CreateBlocks.COSMIC_REACTOR_BLOCK.get().defaultBlockState())),
                com.infinitystones.tensura.compat.create.CreateBlocks.COSMIC_REACTOR_ITEM.get());
    }

    private static net.neoforged.neoforge.client.extensions.common.IClientItemExtensions machineItem(java.util.function.Supplier<BlockEntity> make) {
        return new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer; // built on first use: the dispatcher is not ready at registration
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = machineRenderer(make);
                return renderer;
            }
        };
    }

    private static net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer machineRenderer(java.util.function.Supplier<BlockEntity> make) {
        return new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(
                Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()) {
            private BlockEntity be;
            private boolean failed;
            @Override public void renderByItem(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.ItemDisplayContext ctx,
                                               com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
                if (failed) return;
                try {
                    if (be == null) be = make.get();
                    Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(be, pose, buffers, light, overlay);
                } catch (RuntimeException ex) { // never take the inventory down with a machine preview
                    failed = true;
                    InfinityStones.LOGGER.error("Machine item preview failed, showing nothing for it", ex);
                }
            }
        };
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        if (!CreateCompat.isLoaded()) return;
        event.registerLayerDefinition(StellarCrucibleModel.LAYER, StellarCrucibleModel::layer);
        event.registerLayerDefinition(CosmicReactorModel.LAYER, CosmicReactorModel::layer);
    }

    /** Active hum sound instances keyed by block position. */
    private static final Map<BlockPos, StellarCrucibleSoundInstance> ACTIVE_HUMS = new HashMap<>();
    private static final Map<BlockPos, CosmicReactorSoundInstance> ACTIVE_REACTOR_HUMS = new HashMap<>();

    /**
     * Client tick handler that manages StellarCrucibleSoundInstance lifecycle.
     * Starts a looping hum when a crucible enters WORKING/STARTING state and stops it
     * when the BE is removed or returns to IDLE/OVERLOADED. Runs every client tick.
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!CreateCompat.isLoaded()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE_HUMS.values().forEach(StellarCrucibleSoundInstance::stopSound);
            ACTIVE_HUMS.clear();
            ACTIVE_REACTOR_HUMS.values().forEach(CosmicReactorSoundInstance::stopSound);
            ACTIVE_REACTOR_HUMS.clear();
            return;
        }

        // Stop sounds for removed or non-working BEs
        ACTIVE_HUMS.entrySet().removeIf(entry -> {
            BlockEntity be = mc.level.getBlockEntity(entry.getKey());
            if (!(be instanceof StellarCrucibleBlockEntity crucible)) {
                entry.getValue().stopSound();
                return true;
            }
            var state = crucible.getMachineState();
            boolean shouldHum = state == StellarCrucibleBlockEntity.MachineState.WORKING
                    || state == StellarCrucibleBlockEntity.MachineState.STARTING;
            if (!shouldHum) {
                entry.getValue().stopSound();
                return true;
            }
            return false;
        });

        // Stop reactor sounds for removed or inactive BEs
        ACTIVE_REACTOR_HUMS.entrySet().removeIf(entry -> {
            BlockEntity be = mc.level.getBlockEntity(entry.getKey());
            if (!(be instanceof CosmicReactorBlockEntity reactor)) {
                entry.getValue().stopSound();
                return true;
            }
            var state = reactor.getMachineState();
            boolean shouldHum = state == CosmicReactorBlockEntity.MachineState.WORKING
                    || state == CosmicReactorBlockEntity.MachineState.STARTING
                    || state == CosmicReactorBlockEntity.MachineState.COMPLETED;
            if (!shouldHum) {
                entry.getValue().stopSound();
                return true;
            }
            return false;
        });

        // Start sounds for newly active BEs within render distance
        int range = 32;
        BlockPos playerPos = mc.player != null ? mc.player.blockPosition() : BlockPos.ZERO;
        for (int x = -range; x <= range; x += 4) {
            for (int y = -range; y <= range; y += 4) {
                for (int z = -range; z <= range; z += 4) {
                    BlockPos checkPos = playerPos.offset(x, y, z);
                    if (ACTIVE_HUMS.containsKey(checkPos)) continue;
                    BlockEntity be = mc.level.getBlockEntity(checkPos);
                    if (!(be instanceof StellarCrucibleBlockEntity crucible)) continue;
                    var state = crucible.getMachineState();
                    boolean shouldHum = state == StellarCrucibleBlockEntity.MachineState.WORKING
                            || state == StellarCrucibleBlockEntity.MachineState.STARTING;
                    if (shouldHum) {
                        StellarCrucibleSoundInstance sound = new StellarCrucibleSoundInstance(checkPos);
                        mc.getSoundManager().play(sound);
                        ACTIVE_HUMS.put(checkPos, sound);
                    }
                }
            }
        }

        // Start reactor sounds for newly active BEs within render distance
        for (int x = -range; x <= range; x += 4) {
            for (int y = -range; y <= range; y += 4) {
                for (int z = -range; z <= range; z += 4) {
                    BlockPos checkPos = playerPos.offset(x, y, z);
                    if (ACTIVE_REACTOR_HUMS.containsKey(checkPos)) continue;
                    BlockEntity be = mc.level.getBlockEntity(checkPos);
                    if (!(be instanceof CosmicReactorBlockEntity reactor)) continue;
                    var state = reactor.getMachineState();
                    boolean shouldHum = state == CosmicReactorBlockEntity.MachineState.WORKING
                            || state == CosmicReactorBlockEntity.MachineState.STARTING
                            || state == CosmicReactorBlockEntity.MachineState.COMPLETED;
                    if (shouldHum) {
                        CosmicReactorSoundInstance sound = new CosmicReactorSoundInstance(checkPos);
                        mc.getSoundManager().play(sound);
                        ACTIVE_REACTOR_HUMS.put(checkPos, sound);
                    }
                }
            }
        }
    }

    private CreateClientRegistrar() {}
}