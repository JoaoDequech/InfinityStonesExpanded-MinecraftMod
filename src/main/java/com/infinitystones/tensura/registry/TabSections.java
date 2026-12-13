package com.infinitystones.tensura.registry;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The creative tabs, split into titled sections. Each section starts on a fresh row with a full-width banner row
 * (nine {@code section_banner} stacks; the client draws one title strip over them). Items from optional companion
 * mods are skipped when absent, and a section with nothing to show is left out entirely.
 */
public final class TabSections {
    public record Section(String key, int color, String icon, List<String> ids) {}

    private static Section s(String key, int color, String icon, String... ids) { return new Section(key, color, icon, List.of(ids)); }
    private static String[] ids(String... names) { String[] r = new String[names.length]; for (int i = 0; i < names.length; i++) r[i] = "infinity:" + names[i]; return r; }

    public static final List<Section> MAIN = List.of(
            s("stones", 0xB26BFF, "infinity:space_stone", ids("power_stone", "space_stone", "reality_stone", "soul_stone", "time_stone", "mind_stone",
                    "orb", "tesseract", "aether", "best_friends_soul", "eye_of_agamotto", "scepter")),
            s("relics", 0xFFC24A, "infinity:infinity_gauntlet", ids("infinity_gauntlet", "infinity_gauntlet_cast", "cosmi-rod", "aspects_of_existance",
                    "shards_of_existance", "fancy_bottle")),
            s("arsenal", 0xE0563B, "infinity:thanos_mcu_helmet", ids("thanos_classic_helmet", "thanos_classic_chestplate", "thanos_classic_leggings",
                    "thanos_classic_boots", "thanos_mcu_helmet", "thanos_mcu_chestplate", "thanos_mcu_leggings", "thanos_mcu_boots",
                    "double_edged_sword", "single_edged_sword")));

    public static final List<Section> RESOURCES = List.of(
            s("tools", 0x9AA7B8, "infinity:hammer", ids("hammer", "injection", "coal_dust", "iron_dust", "iron_plate", "gold_dust", "gold_plate")),
            s("metals", 0xC9D3DE, "infinity:titanium_ingot", ids("steel_dust", "steel_ingot", "steel_nugget", "steel_plate", "steel_block",
                    "titanium_dust", "titanium_ingot", "titanium_nugget", "titanium_plate", "titanium_block",
                    "gold_titanium_alloy_dust", "gold_titanium_alloy_ingot", "gold_titanium_alloy_nugget", "gold_titanium_alloy_plate",
                    "gold_titanium_alloy_handle", "gold_titanium_alloy_block",
                    "dwarf_star_meteor", "dwarf_star_alloy_dust", "dwarf_star_alloy_ingot", "dwarf_star_alloy_nugget", "dwarf_star_alloy_plate",
                    "dwarf_star_alloy_block", "endosym_ingot", "ferro-titanium-gold_alloy_ingot", "soul_infused_netherite_ingot")),
            s("otherworld", 0x6FD6C2, "infinity:uru_ingot", ids("uru_ore", "raw_uru", "uru_dust", "uru_ingot", "uru_nugget", "uru_plate", "uru_block",
                    "uru_blade", "morag_stone", "svartelheim_sand", "svartelheim_stone", "vormir_sand", "vormir_stone", "52-d_unit")),
            s("trophies", 0xD94B6A, "infinity:titan_core", ids("titan_core", "molten_chain_link", "clockwork_heart", "rift_heart", "weaver_spool",
                    "oracle_lens", "titan_spawn_egg", "clockmaker_spawn_egg", "rift_warden_spawn_egg", "crimson_weaver_spawn_egg",
                    "whispering_oracle_spawn_egg")),
            s("residues", 0x8C7BFF, "infinity:space_residue", ids("power_residue", "space_residue", "reality_residue", "soul_residue",
                    "mind_residue", "time_residue")),
            s("create_space", 0x2F8CFF, "infinity:fold_controller", ids("void_dust", "void_condenser", "fold_casing", "fold_controller",
                    "fold_port", "fold_card", "stone_socket", "space_tank", "space_tank_horizontal", "space_vault", "space_vault_vertical",
                    "fold_elevator", "fold_belt_gate", "fold_bulwark", "gravity_well", "spatial_compressor", "spatial_press_plate", "stellar_cartographer",
                    "cartographer_frame", "cartographer_core", "cartographer_lens_assembly", "star_chart_film", "stellar_crucible", "cosmic_reactor",
                    "cosmic_crystal", "cosmic_gear", "graviton_lens", "graviton_mixture")),
            s("create_reality", 0xE22B3B, "infinity:aether_distiller", ids("aether_dust", "aether_distiller", "reality_fan", "uncrafter", "unweaving_core", "rewrite_press", "chroma_mixer", "form_lathe", "phase_chute", "transmuter", "genesis_grove", "illusion_projector", "law_pylon", "biome_painter", "matter_printer", "crimson_alloy", "crimson_sheet",
                    "aether_pane", "reality_lens", "reality_mechanism", "crimson_casing",
                    "aether_pipe", "aether_pipe_window", "aether_valve", "aether_tank")),
            s("create_time", 0x3FD27A, "infinity:chronal_grinder", ids("chronal_grinder", "chronal_sand", "chronal_shard", "temporal_chime", "temporal_bell", "temporal_chime_core")));

    private static final Map<String, Section> BY_KEY = new HashMap<>();
    static { for (Section x : MAIN) BY_KEY.put(x.key(), x); for (Section x : RESOURCES) BY_KEY.put(x.key(), x); }

    @Nullable public static Section byKey(String key) { return BY_KEY.get(key); }

    /** Section key of a banner stack: the title for the row's first slot, "" for padding and the rest of the row; null if not a banner. */
    @Nullable
    public static String sectionOf(ItemStack st) {
        if (!st.is(ModItems.SECTION_BANNER.get())) return null;
        CustomData d = st.get(DataComponents.CUSTOM_DATA);
        return d == null ? "" : d.copyTag().getString("Section");
    }

    /** Machine lines still in the works: shown only in dev builds (tab and JEI). */
    public static boolean devOnly(String key) { return key.equals("create_reality") || key.equals("create_time"); }

    static void fill(CreativeModeTab.Output out, List<Section> sections) {
        int n = 0, uid = 0;
        for (Section sec : sections) {
            if (devOnly(sec.key()) && !com.infinitystones.tensura.compat.create.CreateCompat.realityLine()) continue;
            List<Item> items = sec.ids().stream().map(ResourceLocation::parse).filter(BuiltInRegistries.ITEM::containsKey).map(BuiltInRegistries.ITEM::get).toList();
            if (items.isEmpty()) continue;
            while (n % 9 != 0) { out.accept(banner("", uid++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY); n++; }
            for (int k = 0; k < 9; k++) { out.accept(banner(k == 0 ? sec.key() : "", uid++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY); n++; }
            for (Item it : items) { out.accept(new ItemStack(it)); n++; }
        }
    }

    /** Every stack in a tab must differ, so each banner carries its own index. */
    private static ItemStack banner(String section, int uid) {
        ItemStack st = new ItemStack(ModItems.SECTION_BANNER.get());
        CompoundTag t = new CompoundTag();
        t.putString("Section", section);
        t.putInt("N", uid);
        st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return st;
    }

    private TabSections() {}
}
