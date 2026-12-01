package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.worldgen.OuterIslandShulkerFeature;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Outer island shulkers ({@code shulkers.outerIslandSpawns}): a few shulkers generate on the outer End islands,
 * on end stone near chorus groves, not only inside End cities. A risky early source of shells.
 *
 * <p>How: a custom worldgen feature ({@link OuterIslandShulkerFeature}, registered as
 * {@code mobtweaks:outer_island_shulker}) is added to the End highlands and midlands, where chorus grows, in the
 * vegetal decoration step (after the chorus plants). The placed feature
 * ({@code data/mobtweaks/worldgen/placed_feature/outer_island_shulker.json}) runs in about 1 in 6 chunks. The
 * central island (biome {@code the_end}) is untouched. New chunks only; the setting is read when a world loads.
 */
public final class Shulkers {
	private Shulkers() {}

	private static final Identifier FEATURE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "outer_island_shulker");
	private static final ResourceKey<PlacedFeature> PLACED = ResourceKey.create(Registries.PLACED_FEATURE, FEATURE_ID);

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE, FEATURE_ID, new OuterIslandShulkerFeature(NoneFeatureConfiguration.CODEC));
		BiomeModifications.create(FEATURE_ID).add(ModificationPhase.ADDITIONS,
				BiomeSelectors.includeByKey(Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS)
						.and(context -> MobTweaks.config().shulkers.outerIslandSpawns),
				context -> context.getGenerationSettings().addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, PLACED));
	}
}
