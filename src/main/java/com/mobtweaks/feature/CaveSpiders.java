package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.function.Predicate;

/**
 * Cave spiders spawn naturally, rarely, deep underground, not only from mineshaft spawners.
 *
 * They join the MONSTER spawn list of overworld biomes, so vanilla's monster rules still apply (darkness,
 * mob cap, difficulty). {@link #rejectNaturalSpawn} then limits natural spawns to the configured depth,
 * so they never show up on the surface at night. Mineshaft spawners are untouched.
 *
 * Like wild cats, the biome settings are read when a world loads.
 */
public final class CaveSpiders {
	private CaveSpiders() {}

	private static final Identifier MODIFICATION_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "cave_spiders");

	public static void register() {
		// Deep dark has no monster spawning in vanilla, and mushroom fields have none at all; keep it that way.
		Predicate<BiomeSelectionContext> biomes = BiomeSelectors.foundInOverworld()
				.and(BiomeSelectors.excludeByKey(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK));

		BiomeModifications.create(MODIFICATION_ID).add(ModificationPhase.ADDITIONS,
				context -> MobTweaks.config().caveSpiders.naturalSpawning && biomes.test(context),
				context -> {
					MobTweaksConfig.CaveSpiders cfg = MobTweaks.config().caveSpiders;
					context.getMobSpawnSettings().addSpawn(MobCategory.MONSTER,
							new MobSpawnSettings.SpawnerData(VanillaRefs.CAVE_SPIDER, cfg.minGroupSize, cfg.maxGroupSize),
							cfg.spawnWeight);
				});
	}

	/** Called from {@code Mob.checkSpawnRules}; true means "refuse this spawn". */
	public static boolean rejectNaturalSpawn(Mob mob, EntitySpawnReason reason) {
		if (mob.getType() != VanillaRefs.CAVE_SPIDER) {
			return false;
		}
		// Spawners, eggs and commands keep vanilla behavior.
		if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
			return false;
		}
		return mob.blockPosition().getY() > MobTweaks.config().caveSpiders.maxSpawnHeight;
	}
}
