package com.infinitystones.tensura.compat.create.space;

import com.infinitystones.tensura.InfinityStones;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Scroll options for the Stellar Cartographer: vanilla structures only.
 * Each option maps to a TagKey used by ServerLevel.findNearestMapStructure.
 * The actual structure list is in data/infinity/tags/worldgen/structure/cartographer_targets.json.
 */
public enum CartographerTarget implements INamedIconOptions {
 VILLAGE("village", "minecraft:village"),
 DESERT_PYRAMID("desert_pyramid", "minecraft:desert_pyramid"),
 JUNGLE_PYRAMID("jungle_pyramid", "minecraft:jungle_pyramid"),
 OCEAN_MONUMENT("ocean_monument", "minecraft:ocean_monument"),
 STRONGHOLD("stronghold", "minecraft:stronghold"),
 MANSION("mansion", "minecraft:mansion"),
 ANCIENT_CITY("ancient_city", "minecraft:ancient_city"),
 TRIAL_CHAMBERS("trial_chambers", "minecraft:trial_chambers"),
 RUINED_PORTAL("ruined_portal", "minecraft:ruined_portal");

 private final String translationKey;
 private final TagKey<Structure> structureTag;

 CartographerTarget(String key, String structureId) {
 this.translationKey = "infinity.cartographer.target." + key;
 // Each target uses its own single-entry tag so findNearestMapStructure can search by type.
 // Tags are defined in data/infinity/tags/worldgen/structure/cartographer_<key>.json
 this.structureTag = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(InfinityStones.MOD_ID, "cartographer_" + key));
 }

 @Override
 public String getTranslationKey() {
 return translationKey;
 }

 @Override
 public AllIcons getIcon() {
 return AllIcons.I_CONFIG_OPEN;
 }

 public TagKey<Structure> structureTag() {
 return structureTag;
 }
}