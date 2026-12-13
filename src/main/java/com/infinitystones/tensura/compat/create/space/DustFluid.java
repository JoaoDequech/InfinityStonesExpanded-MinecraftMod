package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.InfinityStones;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Void Dust as a pipeable stream (Space line): 1 dust = {@link #UNIT} mB. Moves through Create pipes, pumps and tanks
 * like a fluid but is drawn as drifting blue grains. Never placed in the world (no block, no bucket).
 */
public final class DustFluid {
    public static final int UNIT = 100;
    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, InfinityStones.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, InfinityStones.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("void_dust", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.infinity.void_dust").density(400).viscosity(600).lightLevel(6).canSwim(false).canDrown(false).canPushEntity(false)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("void_dust", () -> new BaseFlowingFluid.Source(props()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_void_dust", () -> new BaseFlowingFluid.Flowing(props()));

    private static BaseFlowingFluid.Properties props() { return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING); }

    /** Aether Dust (Reality line), drawn as drifting crimson grains. */
    public static final DeferredHolder<FluidType, FluidType> AETHER_TYPE = TYPES.register("aether_dust", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.infinity.aether_dust").density(400).viscosity(600).lightLevel(6).canSwim(false).canDrown(false).canPushEntity(false)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> AETHER_SOURCE = FLUIDS.register("aether_dust", () -> new BaseFlowingFluid.Source(aether()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> AETHER_FLOWING = FLUIDS.register("flowing_aether_dust", () -> new BaseFlowingFluid.Flowing(aether()));
    private static BaseFlowingFluid.Properties aether() { return new BaseFlowingFluid.Properties(AETHER_TYPE, AETHER_SOURCE, AETHER_FLOWING); }

    /** Chronal Dust (Time line), drawn as drifting emerald grains. */
    public static final DeferredHolder<FluidType, FluidType> CHRONAL_TYPE = TYPES.register("chronal_dust", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.infinity.chronal_dust").density(400).viscosity(600).lightLevel(6).canSwim(false).canDrown(false).canPushEntity(false)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CHRONAL_SOURCE = FLUIDS.register("chronal_dust", () -> new BaseFlowingFluid.Source(chronal()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> CHRONAL_FLOWING = FLUIDS.register("flowing_chronal_dust", () -> new BaseFlowingFluid.Flowing(chronal()));
    private static BaseFlowingFluid.Properties chronal() { return new BaseFlowingFluid.Properties(CHRONAL_TYPE, CHRONAL_SOURCE, CHRONAL_FLOWING); }

    public static void register(IEventBus bus) { TYPES.register(bus); FLUIDS.register(bus); }

    private DustFluid() {}
}
