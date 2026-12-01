package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.function.Predicate;

/**
 * Cats spawn naturally in the wild, not only in villages and swamp huts.
 *
 * Adds cats to the CREATURE spawn list of overworld land biomes. Vanilla's cat placement rule is very
 * permissive (it was only ever used by the village spawner), so {@link #rejectNaturalSpawn} adds a
 * sky-light check to keep wild cats out of caves. Village cats and witch-hut cats are unaffected,
 * and the cat variant is still picked by vanilla's data-driven spawn conditions.
 *
 * The biome selector and spawn entry read the config when Fabric applies biome modifications, which
 * happens each time a world loads. Settings changed in the config screen therefore apply the next time
 * a world is opened, with no game restart.
 *
 * Note: untamed cats despawn when no player is nearby (vanilla behavior), so wild cats come and go
 * like other wandering mobs; tame one to keep it.
 */
public final class WildCats {
	private WildCats() {}

	private static final Identifier MODIFICATION_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "wild_cats");

	/** Biome tags vanilla uses to decide where each village type can generate. */
	private static final String[] VILLAGE_TAGS = {
			"has_structure/village_plains",
			"has_structure/village_desert",
			"has_structure/village_savanna",
			"has_structure/village_snowy",
			"has_structure/village_taiga",
	};

	/** Below this sky-light level a natural cat spawn is refused (caves, under overhangs). */
	private static final int MIN_SKY_LIGHT = 10;

	public static void register() {
		Predicate<BiomeSelectionContext> overworldLand = BiomeSelectors.foundInOverworld()
				.and(BiomeSelectors.tag(VanillaRefs.biomeTag("is_ocean")).negate())
				.and(BiomeSelectors.tag(VanillaRefs.biomeTag("is_river")).negate())
				.and(BiomeSelectors.excludeByKey(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK));

		Predicate<BiomeSelectionContext> villageBiome = context -> false;
		for (String tag : VILLAGE_TAGS) {
			villageBiome = villageBiome.or(BiomeSelectors.tag(VanillaRefs.biomeTag(tag)));
		}
		Predicate<BiomeSelectionContext> anyVillageBiome = villageBiome;

		BiomeModifications.create(MODIFICATION_ID).add(ModificationPhase.ADDITIONS,
				context -> {
					MobTweaksConfig.WildCats cfg = MobTweaks.config().wildCats;
					return cfg.enabled
							&& overworldLand.test(context)
							&& !(cfg.onlyInBiomesWithoutVillages && anyVillageBiome.test(context));
				},
				context -> {
					MobTweaksConfig.WildCats cfg = MobTweaks.config().wildCats;
					context.getMobSpawnSettings().addSpawn(MobCategory.CREATURE,
							new MobSpawnSettings.SpawnerData(VanillaRefs.CAT, cfg.minGroupSize, cfg.maxGroupSize),
							cfg.spawnWeight);
				});
	}

	/** Called from {@code Mob.checkSpawnRules}; true means "refuse this spawn". */
	public static boolean rejectNaturalSpawn(Mob mob, LevelAccessor level, EntitySpawnReason reason) {
		if (mob.getType() != VanillaRefs.CAT || !MobTweaks.config().wildCats.enabled) {
			return false;
		}
		if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
			return false;
		}
		BlockPos pos = mob.blockPosition();
		return level.getBrightness(LightLayer.SKY, pos) < MIN_SKY_LIGHT;
	}
}
