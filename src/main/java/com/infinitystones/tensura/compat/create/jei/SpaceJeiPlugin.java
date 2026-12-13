package com.infinitystones.tensura.compat.create.jei;

import com.infinitystones.tensura.InfinityStones;
import com.infinitystones.tensura.compat.create.CreateBlocks;
import com.infinitystones.tensura.compat.create.CreateCompat;
import com.infinitystones.tensura.compat.create.CreateItems;
import com.infinitystones.tensura.compat.create.space.VoidCondenserBlockEntity;
import com.infinitystones.tensura.residue.Residues;
import com.infinitystones.tensura.skill.Stone;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * JEI for the Space line (found by JEI itself through {@link JeiPlugin}; never loaded without JEI). Shows the Void
 * Condenser's processing and an info page for each block of the line. Crafting recipes show up on their own.
 */
@JeiPlugin
public class SpaceJeiPlugin implements IModPlugin {
    record Condensing(ItemStack input, int dust) {}

    static final RecipeType<Condensing> CONDENSING = RecipeType.create(InfinityStones.MOD_ID, "void_condensing", Condensing.class);
    static final RecipeType<com.infinitystones.tensura.compat.create.reality.TransmutingRecipe> TRANSMUTING =
            RecipeType.create(InfinityStones.MOD_ID, "transmuting", com.infinitystones.tensura.compat.create.reality.TransmutingRecipe.class);

    @Override public ResourceLocation getPluginUid() { return InfinityStones.id("space_line"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        if (!CreateCompat.isLoaded()) return;
        reg.addRecipeCategories(new CondensingCategory(reg.getJeiHelpers().getGuiHelper()));
        if (CreateCompat.realityLine()) reg.addRecipeCategories(new TransmutingCategory(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        info(reg, com.infinitystones.tensura.registry.ModItems.INFINITY_GAUNTLET.get().getDefaultInstance(), "infinity_gauntlet");
        info(reg, com.infinitystones.tensura.registry.ModItems.INFINITY_GAUNTLET_CAST.get().getDefaultInstance(), "infinity_gauntlet_cast");
        if (!CreateCompat.isLoaded()) return;
        reg.addRecipes(CONDENSING, List.of(
                new Condensing(new ItemStack(Items.ENDER_EYE), VoidCondenserBlockEntity.EYE_YIELD),
                new Condensing(new ItemStack(Residues.ITEM.get(Stone.SPACE).get()), VoidCondenserBlockEntity.RESIDUE_YIELD)));
        info(reg, CreateBlocks.VOID_CONDENSER_ITEM.get().getDefaultInstance(), "void_condenser");
        info(reg, CreateBlocks.FOLD_CONTROLLER_ITEM.get().getDefaultInstance(), "fold_controller");
        info(reg, CreateBlocks.FOLD_CASING_ITEM.get().getDefaultInstance(), "fold_controller");
        info(reg, CreateItems.FOLD_CARD.get().getDefaultInstance(), "fold_card");
        info(reg, CreateBlocks.STONE_SOCKET_ITEM.get().getDefaultInstance(), "stone_socket");
        info(reg, CreateBlocks.FOLD_PORT_ITEM.get().getDefaultInstance(), "fold_port");
        info(reg, CreateItems.VOID_DUST.get().getDefaultInstance(), "void_dust");
        info(reg, CreateBlocks.AETHER_DISTILLER_ITEM.get().getDefaultInstance(), "aether_distiller");
        info(reg, CreateItems.AETHER_DUST.get().getDefaultInstance(), "aether_dust");
        info(reg, CreateBlocks.REALITY_FAN_ITEM.get().getDefaultInstance(), "reality_fan");
        info(reg, CreateBlocks.UNCRAFTER_ITEM.get().getDefaultInstance(), "uncrafter");
        info(reg, CreateBlocks.REWRITE_PRESS_ITEM.get().getDefaultInstance(), "rewrite_press");
        info(reg, CreateBlocks.CHROMA_MIXER_ITEM.get().getDefaultInstance(), "chroma_mixer");
        info(reg, CreateBlocks.FORM_LATHE_ITEM.get().getDefaultInstance(), "form_lathe");
        info(reg, CreateBlocks.PHASE_CHUTE_ITEM.get().getDefaultInstance(), "phase_chute");
        info(reg, CreateBlocks.TRANSMUTER_ITEM.get().getDefaultInstance(), "transmuter");
        info(reg, CreateBlocks.GENESIS_GROVE_ITEM.get().getDefaultInstance(), "genesis_grove");
        info(reg, CreateBlocks.ILLUSION_PROJECTOR_ITEM.get().getDefaultInstance(), "illusion_projector");
        info(reg, CreateBlocks.LAW_PYLON_ITEM.get().getDefaultInstance(), "law_pylon");
        info(reg, CreateBlocks.BIOME_PAINTER_ITEM.get().getDefaultInstance(), "biome_painter");
        info(reg, CreateBlocks.MATTER_PRINTER_ITEM.get().getDefaultInstance(), "matter_printer");
        info(reg, CreateBlocks.AETHER_PIPE_ITEM.get().getDefaultInstance(), "aether_pipe");
        info(reg, CreateBlocks.AETHER_PIPE_WINDOW_ITEM.get().getDefaultInstance(), "aether_pipe_window");
        info(reg, CreateBlocks.AETHER_TANK_ITEM.get().getDefaultInstance(), "aether_tank");
        info(reg, CreateBlocks.AETHER_VALVE_ITEM.get().getDefaultInstance(), "aether_valve");
        info(reg, CreateBlocks.COSMIC_REACTOR_ITEM.get().getDefaultInstance(), "cosmic_reactor");
        info(reg, CreateBlocks.FOLD_BELT_GATE_ITEM.get().getDefaultInstance(), "fold_belt_gate");
        info(reg, CreateBlocks.FOLD_BULWARK_ITEM.get().getDefaultInstance(), "fold_bulwark");
        info(reg, CreateBlocks.FOLD_ELEVATOR_ITEM.get().getDefaultInstance(), "fold_elevator");
        info(reg, CreateBlocks.GRAVITY_WELL_ITEM.get().getDefaultInstance(), "gravity_well");
        info(reg, CreateBlocks.SPACE_TANK_ITEM.get().getDefaultInstance(), "space_tank");
        info(reg, CreateBlocks.SPACE_TANK_HORIZONTAL_ITEM.get().getDefaultInstance(), "space_tank_horizontal");
        info(reg, CreateBlocks.SPACE_VAULT_ITEM.get().getDefaultInstance(), "space_vault");
        info(reg, CreateBlocks.SPACE_VAULT_VERTICAL_ITEM.get().getDefaultInstance(), "space_vault_vertical");
        info(reg, CreateBlocks.SPATIAL_COMPRESSOR_ITEM.get().getDefaultInstance(), "spatial_compressor");
        info(reg, CreateBlocks.STELLAR_CARTOGRAPHER_ITEM.get().getDefaultInstance(), "stellar_cartographer");
        info(reg, CreateBlocks.STELLAR_CRUCIBLE_ITEM.get().getDefaultInstance(), "stellar_crucible");
        // --- Time line ---
        info(reg, CreateBlocks.CHRONAL_GRINDER_ITEM.get().getDefaultInstance(), "chronal_grinder");
        info(reg, CreateItems.CHRONAL_SAND.get().getDefaultInstance(), "chronal_sand");
        info(reg, CreateItems.CHRONAL_SHARD.get().getDefaultInstance(), "chronal_shard");
        info(reg, CreateBlocks.TEMPORAL_CHIME_ITEM.get().getDefaultInstance(), "temporal_chime");
        info(reg, CreateBlocks.VOID_PLATING_ITEM.get().getDefaultInstance(), "void_plating");
        info(reg, CreateBlocks.FOLD_CASING_ITEM.get().getDefaultInstance(), "fold_casing");
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level != null && CreateCompat.realityLine())
            reg.addRecipes(TRANSMUTING, mc.level.getRecipeManager().getAllRecipesFor(com.infinitystones.tensura.compat.create.reality.TransmutingRecipe.TYPE.get())
                    .stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList());
        info(reg, CreateItems.UNWEAVING_CORE.get().getDefaultInstance(), "unweaving_core");
    }

    private static void info(IRecipeRegistration reg, ItemStack st, String key) {
        reg.addItemStackInfo(st, Component.translatable("infinity.jei.info." + key));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        if (!CreateCompat.isLoaded()) return;
        reg.addRecipeCatalysts(CONDENSING, CreateBlocks.VOID_CONDENSER_ITEM.get(), CreateBlocks.STONE_SOCKET_ITEM.get());
        if (CreateCompat.realityLine()) reg.addRecipeCatalysts(TRANSMUTING, CreateBlocks.TRANSMUTER_ITEM.get());
    }

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime rt) {
        if (!CreateCompat.isLoaded() || CreateCompat.realityLine()) return;
        List<ItemStack> hide = java.util.stream.Stream.of("create_reality", "create_time").map(com.infinitystones.tensura.registry.TabSections::byKey)
                .filter(java.util.Objects::nonNull).flatMap(sec -> sec.ids().stream()).map(ResourceLocation::parse).filter(net.minecraft.core.registries.BuiltInRegistries.ITEM::containsKey)
                .map(id -> new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id))).toList();
        rt.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, hide);
    }

    static final class CondensingCategory implements IRecipeCategory<Condensing> {
        private final IDrawable icon;

        CondensingCategory(IGuiHelper gui) { icon = gui.createDrawableItemLike(CreateBlocks.VOID_CONDENSER_ITEM.get()); }

        @Override public RecipeType<Condensing> getRecipeType() { return CONDENSING; }
        @Override public Component getTitle() { return Component.translatable("infinity.jei.void_condensing"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 44; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Condensing r, IFocusGroup focus) {
            b.addInputSlot(10, 6).setStandardSlotBackground().addItemStack(r.input());
            b.addOutputSlot(90, 6).setStandardSlotBackground().addItemStack(new ItemStack(CreateItems.VOID_DUST.get(), r.dust()));
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder b, Condensing r, IFocusGroup focus) {
            b.addAnimatedRecipeArrow(VoidCondenserBlockEntity.WORK / 8, 50, 6);
            b.addText(Component.translatable("infinity.jei.min_rpm", VoidCondenserBlockEntity.MIN_RPM).withStyle(ChatFormatting.DARK_GRAY), 2, 30, 116, 12);
        }
    }

    static final class TransmutingCategory implements IRecipeCategory<com.infinitystones.tensura.compat.create.reality.TransmutingRecipe> {
        private final IDrawable icon;

        TransmutingCategory(IGuiHelper gui) { icon = gui.createDrawableItemLike(CreateBlocks.TRANSMUTER_ITEM.get()); }

        @Override public RecipeType<com.infinitystones.tensura.compat.create.reality.TransmutingRecipe> getRecipeType() { return TRANSMUTING; }
        @Override public Component getTitle() { return Component.translatable("infinity.jei.transmuting"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 44; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, com.infinitystones.tensura.compat.create.reality.TransmutingRecipe r, IFocusGroup focus) {
            b.addInputSlot(10, 6).setStandardSlotBackground().addItemStacks(java.util.Arrays.stream(r.ingredient().getItems()).map(s -> s.copyWithCount(r.count())).toList());
            b.addOutputSlot(90, 6).setStandardSlotBackground().addItemStack(r.result());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder b, com.infinitystones.tensura.compat.create.reality.TransmutingRecipe r, IFocusGroup focus) {
            b.addAnimatedRecipeArrow(r.time() / 2, 50, 6);
            b.addText(Component.translatable("infinity.jei.transmuting.aether", r.aether()).withStyle(ChatFormatting.DARK_RED), 2, 26, 116, 10);
            b.addText(Component.translatable("infinity.jei.min_rpm", com.infinitystones.tensura.compat.create.reality.TransmuterBlockEntity.MIN_RPM).withStyle(ChatFormatting.DARK_GRAY), 2, 34, 116, 10);
        }
    }
}
