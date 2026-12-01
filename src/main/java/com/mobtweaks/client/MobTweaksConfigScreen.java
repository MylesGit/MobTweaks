package com.mobtweaks.client;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The in-game config screen, built with YetAnotherConfigLib.
 *
 * Options are bound straight to the live config ({@link MobTweaks#config()}). YACL only calls the setters
 * when the player presses Save, and then we write {@code config/mobtweaks.json}, so the file and the
 * screen always agree.
 *
 * A note for multiplayer: this edits the config of the game it runs in. In singleplayer or LAN, that is
 * the world you are playing. On a dedicated server, the server's own {@code config/mobtweaks.json} is
 * what counts.
 */
public final class MobTweaksConfigScreen {
	private MobTweaksConfigScreen() {}

	public static Screen create(Screen parent) {
		MobTweaksConfig cfg = MobTweaks.config();
		MobTweaksConfig def = MobTweaksConfig.DEFAULTS;

		return YetAnotherConfigLib.createBuilder()
				.title(text("title"))
				.category(ConfigCategory.createBuilder()
						.name(text("category.general"))
						.group(OptionGroup.createBuilder()
								.name(text("pigs"))
								.description(desc("pigs"))
								.option(toggle("pigs.enabled",
										def.pigLitters.enabled,
										() -> cfg.pigLitters.enabled, v -> cfg.pigLitters.enabled = v))
								.option(slider("pigs.min_litter_size", 1, MobTweaksConfig.MAX_LITTER_SIZE,
										def.pigLitters.minLitterSize,
										() -> cfg.pigLitters.minLitterSize, v -> cfg.pigLitters.minLitterSize = v))
								.option(slider("pigs.max_litter_size", 1, MobTweaksConfig.MAX_LITTER_SIZE,
										def.pigLitters.maxLitterSize,
										() -> cfg.pigLitters.maxLitterSize, v -> cfg.pigLitters.maxLitterSize = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("sheep"))
								.description(desc("sheep"))
								.option(toggle("sheep.no_wool_on_death",
										def.sheepWool.noWoolOnDeath,
										() -> cfg.sheepWool.noWoolOnDeath, v -> cfg.sheepWool.noWoolOnDeath = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("cats"))
								.description(desc("cats"))
								.option(toggle("cats.enabled",
										def.wildCats.enabled,
										() -> cfg.wildCats.enabled, v -> cfg.wildCats.enabled = v))
								.option(slider("cats.spawn_weight", 1, MobTweaksConfig.MAX_SPAWN_WEIGHT,
										def.wildCats.spawnWeight,
										() -> cfg.wildCats.spawnWeight, v -> cfg.wildCats.spawnWeight = v))
								.option(slider("cats.min_group_size", 1, MobTweaksConfig.MAX_GROUP_SIZE,
										def.wildCats.minGroupSize,
										() -> cfg.wildCats.minGroupSize, v -> cfg.wildCats.minGroupSize = v))
								.option(slider("cats.max_group_size", 1, MobTweaksConfig.MAX_GROUP_SIZE,
										def.wildCats.maxGroupSize,
										() -> cfg.wildCats.maxGroupSize, v -> cfg.wildCats.maxGroupSize = v))
								.option(toggle("cats.only_in_biomes_without_villages",
										def.wildCats.onlyInBiomesWithoutVillages,
										() -> cfg.wildCats.onlyInBiomesWithoutVillages,
										v -> cfg.wildCats.onlyInBiomesWithoutVillages = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("creepers"))
								.description(desc("creepers"))
								.option(toggle("creepers.protect_ground_items",
										def.creepers.protectGroundItems,
										() -> cfg.creepers.protectGroundItems, v -> cfg.creepers.protectGroundItems = v))
								.option(toggle("creepers.chain_reaction",
										def.creepers.chainReaction,
										() -> cfg.creepers.chainReaction, v -> cfg.creepers.chainReaction = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("endermen"))
								.description(desc("endermen"))
								.option(toggle("endermen.passive",
										def.endermen.passive,
										() -> cfg.endermen.passive, v -> cfg.endermen.passive = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("pets"))
								.description(desc("pets"))
								.option(toggle("pets.no_friendly_fire",
										def.pets.noFriendlyFire,
										() -> cfg.pets.noFriendlyFire, v -> cfg.pets.noFriendlyFire = v))
								.option(toggle("pets.allow_when_sneaking",
										def.pets.allowWhenSneaking,
										() -> cfg.pets.allowWhenSneaking, v -> cfg.pets.allowWhenSneaking = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("squid"))
								.description(desc("squid"))
								.option(toggle("squid.drop_calamari",
										def.squid.dropCalamari,
										() -> cfg.squid.dropCalamari, v -> cfg.squid.dropCalamari = v))
								.option(slider("squid.extra_ink_sacs", 0, 4, def.squid.extraInkSacs,
										() -> cfg.squid.extraInkSacs, v -> cfg.squid.extraInkSacs = v))
								.option(toggle("squid.ink_clouds", def.squid.inkClouds,
										() -> cfg.squid.inkClouds, v -> cfg.squid.inkClouds = v))
								.option(toggle("squid.glow_ink_flares", def.squid.glowInkFlares,
										() -> cfg.squid.glowInkFlares, v -> cfg.squid.glowInkFlares = v))
								.option(toggle("squid.jet_escape", def.squid.jetEscape,
										() -> cfg.squid.jetEscape, v -> cfg.squid.jetEscape = v))
								.option(toggle("squid.day_night_migration", def.squid.dayNightMigration,
										() -> cfg.squid.dayNightMigration, v -> cfg.squid.dayNightMigration = v))
								.option(toggle("squid.breeding", def.squid.breeding,
										() -> cfg.squid.breeding, v -> cfg.squid.breeding = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("drowned"))
								.description(desc("drowned"))
								.option(toggle("drowned.drag_under",
										def.drowned.dragUnder,
										() -> cfg.drowned.dragUnder, v -> cfg.drowned.dragUnder = v))
								.option(toggle("drowned.show_messages",
										def.drowned.showMessages,
										() -> cfg.drowned.showMessages, v -> cfg.drowned.showMessages = v))
								.option(slider("drowned.trident_drop", 0, 100, def.drowned.tridentDropPercent,
										() -> cfg.drowned.tridentDropPercent, v -> cfg.drowned.tridentDropPercent = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("bees"))
								.description(desc("bees"))
								.option(toggle("bees.smaller", def.bees.smaller,
										() -> cfg.bees.smaller, v -> cfg.bees.smaller = v))
								.option(toggle("bees.bumbling_flight", def.bees.bumblingFlight,
										() -> cfg.bees.bumblingFlight, v -> cfg.bees.bumblingFlight = v))
								.option(toggle("bees.smart_foraging", def.bees.smartForaging,
										() -> cfg.bees.smartForaging, v -> cfg.bees.smartForaging = v))
								.option(toggle("bees.spread_flowers", def.bees.spreadFlowers,
										() -> cfg.bees.spreadFlowers, v -> cfg.bees.spreadFlowers = v))
								.option(slider("bees.spread_chance", 0, 100, def.bees.spreadChancePercent,
										() -> cfg.bees.spreadChancePercent, v -> cfg.bees.spreadChancePercent = v))
								.option(toggle("bees.variety_bonus", def.bees.varietyBonus,
										() -> cfg.bees.varietyBonus, v -> cfg.bees.varietyBonus = v))
								.option(toggle("bees.heavy_when_loaded", def.bees.heavyWhenLoaded,
										() -> cfg.bees.heavyWhenLoaded, v -> cfg.bees.heavyWhenLoaded = v))
								.option(toggle("bees.cruise_height", def.bees.cruiseHeight,
										() -> cfg.bees.cruiseHeight, v -> cfg.bees.cruiseHeight = v))
								.option(toggle("bees.land_and_rest", def.bees.landAndRest,
										() -> cfg.bees.landAndRest, v -> cfg.bees.landAndRest = v))
								.option(toggle("bees.orientation_flights", def.bees.orientationFlights,
										() -> cfg.bees.orientationFlights, v -> cfg.bees.orientationFlights = v))
								.option(toggle("bees.guard_bees", def.bees.guardBees,
										() -> cfg.bees.guardBees, v -> cfg.bees.guardBees = v))
								.option(toggle("bees.cold_slows_bees", def.bees.coldSlowsBees,
										() -> cfg.bees.coldSlowsBees, v -> cfg.bees.coldSlowsBees = v))
								.option(slider("bees.max_per_hive", 3, MobTweaksConfig.MAX_BEES_PER_HIVE, def.bees.maxPerHive,
										() -> cfg.bees.maxPerHive, v -> cfg.bees.maxPerHive = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("herds"))
								.description(desc("herds"))
								.option(toggle("herds.stay_together", def.herds.stayTogether,
										() -> cfg.herds.stayTogether, v -> cfg.herds.stayTogether = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("rabbits"))
								.description(desc("rabbits"))
								.option(toggle("rabbits.wary", def.rabbits.wary,
										() -> cfg.rabbits.wary, v -> cfg.rabbits.wary = v))
								.option(toggle("rabbits.fall_resistance", def.rabbits.fallResistance,
										() -> cfg.rabbits.fallResistance, v -> cfg.rabbits.fallResistance = v))
								.option(toggle("rabbits.litters", def.rabbits.litters,
										() -> cfg.rabbits.litters, v -> cfg.rabbits.litters = v))
								.option(slider("rabbits.min_litter_size", 1, MobTweaksConfig.MAX_LITTER_SIZE, def.rabbits.minLitterSize,
										() -> cfg.rabbits.minLitterSize, v -> cfg.rabbits.minLitterSize = v))
								.option(slider("rabbits.max_litter_size", 1, MobTweaksConfig.MAX_LITTER_SIZE, def.rabbits.maxLitterSize,
										() -> cfg.rabbits.maxLitterSize, v -> cfg.rabbits.maxLitterSize = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("cows"))
								.description(desc("cows"))
								.option(slider("cows.extra_leather", 0, 4, def.cows.extraLeather,
										() -> cfg.cows.extraLeather, v -> cfg.cows.extraLeather = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("horses"))
								.description(desc("horses"))
								.option(slider("horses.extra_leather", 0, 4, def.horses.extraLeather,
										() -> cfg.horses.extraLeather, v -> cfg.horses.extraLeather = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("llamas"))
								.description(desc("llamas"))
								.option(toggle("llamas.even_strength", def.llamas.evenStrength,
										() -> cfg.llamas.evenStrength, v -> cfg.llamas.evenStrength = v))
								.option(toggle("llamas.saddles", def.llamas.saddles,
										() -> cfg.llamas.saddles, v -> cfg.llamas.saddles = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("fish"))
								.description(desc("fish"))
								.option(toggle("fish.ponds", def.fish.ponds,
										() -> cfg.fish.ponds, v -> cfg.fish.ponds = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("phantoms"))
								.description(desc("phantoms"))
								.option(toggle("phantoms.smarter_ai", def.phantoms.smarterAI,
										() -> cfg.phantoms.smarterAI, v -> cfg.phantoms.smarterAI = v))
								.option(toggle("phantoms.hunt_gliders", def.phantoms.huntGliders,
										() -> cfg.phantoms.huntGliders, v -> cfg.phantoms.huntGliders = v))
								.option(toggle("phantoms.match_speed", def.phantoms.matchSpeed,
										() -> cfg.phantoms.matchSpeed, v -> cfg.phantoms.matchSpeed = v))
								.option(toggle("phantoms.shield_stagger", def.phantoms.shieldStagger,
										() -> cfg.phantoms.shieldStagger, v -> cfg.phantoms.shieldStagger = v))
								.option(toggle("phantoms.avoid_light", def.phantoms.avoidLight,
										() -> cfg.phantoms.avoidLight, v -> cfg.phantoms.avoidLight = v))
								.option(slider("phantoms.safe_light_level", 1, 15, def.phantoms.safeLightLevel,
										() -> cfg.phantoms.safeLightLevel, v -> cfg.phantoms.safeLightLevel = v))
								.option(toggle("phantoms.perch_by_day", def.phantoms.perchByDay,
										() -> cfg.phantoms.perchByDay, v -> cfg.phantoms.perchByDay = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("cave_spiders"))
								.description(desc("cave_spiders"))
								.option(toggle("cave_spiders.natural_spawning",
										def.caveSpiders.naturalSpawning,
										() -> cfg.caveSpiders.naturalSpawning, v -> cfg.caveSpiders.naturalSpawning = v))
								.option(slider("cave_spiders.spawn_weight", 1, MobTweaksConfig.MAX_SPAWN_WEIGHT,
										def.caveSpiders.spawnWeight,
										() -> cfg.caveSpiders.spawnWeight, v -> cfg.caveSpiders.spawnWeight = v))
								.option(slider("cave_spiders.min_group_size", 1, MobTweaksConfig.MAX_GROUP_SIZE,
										def.caveSpiders.minGroupSize,
										() -> cfg.caveSpiders.minGroupSize, v -> cfg.caveSpiders.minGroupSize = v))
								.option(slider("cave_spiders.max_group_size", 1, MobTweaksConfig.MAX_GROUP_SIZE,
										def.caveSpiders.maxGroupSize,
										() -> cfg.caveSpiders.maxGroupSize, v -> cfg.caveSpiders.maxGroupSize = v))
								.option(slider("cave_spiders.max_spawn_height",
										MobTweaksConfig.MIN_SPAWN_HEIGHT, MobTweaksConfig.MAX_SPAWN_HEIGHT,
										def.caveSpiders.maxSpawnHeight,
										() -> cfg.caveSpiders.maxSpawnHeight, v -> cfg.caveSpiders.maxSpawnHeight = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("snow_golems"))
								.description(desc("snow_golems"))
								.option(toggle("snow_golems.pumpkin_reheading",
										def.snowGolems.pumpkinReheading,
										() -> cfg.snowGolems.pumpkinReheading, v -> cfg.snowGolems.pumpkinReheading = v))
								.option(slider("snow_golems.snowball_damage", 0, MobTweaksConfig.MAX_SNOWBALL_DAMAGE,
										def.snowGolems.snowballDamage,
										() -> cfg.snowGolems.snowballDamage, v -> cfg.snowGolems.snowballDamage = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("bats"))
								.description(desc("bats"))
								.option(toggle("bats.drop_guano",
										def.bats.dropGuano,
										() -> cfg.bats.dropGuano, v -> cfg.bats.dropGuano = v))
								.option(slider("bats.guano_interval_minutes", 1, MobTweaksConfig.MAX_GUANO_INTERVAL,
										def.bats.guanoIntervalMinutes,
										() -> cfg.bats.guanoIntervalMinutes, v -> cfg.bats.guanoIntervalMinutes = v))
								.option(toggle("bats.flee_danger",
										def.bats.fleeDanger,
										() -> cfg.bats.fleeDanger, v -> cfg.bats.fleeDanger = v))
								.option(slider("bats.flee_radius", MobTweaksConfig.MIN_FLEE_RADIUS, MobTweaksConfig.MAX_FLEE_RADIUS,
										def.bats.fleeRadius,
										() -> cfg.bats.fleeRadius, v -> cfg.bats.fleeRadius = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("chickens"))
								.description(desc("chickens"))
								.option(toggle("chickens.molting", def.chickens.molting,
										() -> cfg.chickens.molting, v -> cfg.chickens.molting = v))
								.option(slider("chickens.molt_interval_minutes", 2, 60, def.chickens.moltIntervalMinutes,
										() -> cfg.chickens.moltIntervalMinutes, v -> cfg.chickens.moltIntervalMinutes = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("silverfish"))
								.description(desc("silverfish"))
								.option(toggle("silverfish.light_shy", def.silverfish.lightShy,
										() -> cfg.silverfish.lightShy, v -> cfg.silverfish.lightShy = v))
								.option(slider("silverfish.light_level", 1, 15, def.silverfish.lightLevel,
										() -> cfg.silverfish.lightLevel, v -> cfg.silverfish.lightLevel = v))
								.option(toggle("silverfish.darting", def.silverfish.darting,
										() -> cfg.silverfish.darting, v -> cfg.silverfish.darting = v))
								.option(toggle("silverfish.damp_homes", def.silverfish.dampHomes,
										() -> cfg.silverfish.dampHomes, v -> cfg.silverfish.dampHomes = v))
								.option(slider("silverfish.size_percent", 50, 100, def.silverfish.sizePercent,
										() -> cfg.silverfish.sizePercent, v -> cfg.silverfish.sizePercent = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("witches"))
								.description(desc("witches"))
								.option(toggle("witches.covens", def.witches.covens,
										() -> cfg.witches.covens, v -> cfg.witches.covens = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("shulkers"))
								.description(desc("shulkers"))
								.option(toggle("shulkers.outer_island_spawns", def.shulkers.outerIslandSpawns,
										() -> cfg.shulkers.outerIslandSpawns, v -> cfg.shulkers.outerIslandSpawns = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("iron_golems"))
								.description(desc("iron_golems"))
								.option(toggle("iron_golems.ground_slam", def.ironGolems.groundSlam,
										() -> cfg.ironGolems.groundSlam, v -> cfg.ironGolems.groundSlam = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("slimes"))
								.description(desc("slimes"))
								.option(toggle("slimes.merging", def.slimes.merging,
										() -> cfg.slimes.merging, v -> cfg.slimes.merging = v))
								.option(toggle("slimes.ranching", def.slimes.ranching,
										() -> cfg.slimes.ranching, v -> cfg.slimes.ranching = v))
								.option(toggle("slimes.trust", def.slimes.trust,
										() -> cfg.slimes.trust, v -> cfg.slimes.trust = v))
								.option(toggle("slimes.leads", def.slimes.leads,
										() -> cfg.slimes.leads, v -> cfg.slimes.leads = v))
								.option(slider("slimes.small_size_percent", 50, 150, def.slimes.smallSizePercent,
										() -> cfg.slimes.smallSizePercent, v -> cfg.slimes.smallSizePercent = v))
								.option(slider("slimes.medium_size_percent", 50, 150, def.slimes.mediumSizePercent,
										() -> cfg.slimes.mediumSizePercent, v -> cfg.slimes.mediumSizePercent = v))
								.option(slider("slimes.large_size_percent", 50, 150, def.slimes.largeSizePercent,
										() -> cfg.slimes.largeSizePercent, v -> cfg.slimes.largeSizePercent = v))
								.option(toggle("slimes.guaranteed_slimeball", def.slimes.guaranteedSlimeball,
										() -> cfg.slimes.guaranteedSlimeball, v -> cfg.slimes.guaranteedSlimeball = v))
								.option(toggle("slimes.synced_hopping", def.slimes.syncedHopping,
										() -> cfg.slimes.syncedHopping, v -> cfg.slimes.syncedHopping = v))
								.option(toggle("slimes.greet_rancher", def.slimes.greetRancher,
										() -> cfg.slimes.greetRancher, v -> cfg.slimes.greetRancher = v))
								.option(toggle("slimes.sleep_at_night", def.slimes.sleepAtNight,
										() -> cfg.slimes.sleepAtNight, v -> cfg.slimes.sleepAtNight = v))
								.option(toggle("slimes.call_and_answer", def.slimes.callAndAnswer,
										() -> cfg.slimes.callAndAnswer, v -> cfg.slimes.callAndAnswer = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("cats"))
								.description(desc("cats"))
								.option(toggle("cats.kittens_follow_mother", def.cats.kittensFollowMother,
										() -> cfg.cats.kittensFollowMother, v -> cfg.cats.kittensFollowMother = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("predators"))
								.description(desc("predators"))
								.option(toggle("predators.spare_prey",
										def.predators.sparePrey,
										() -> cfg.predators.sparePrey, v -> cfg.predators.sparePrey = v))
								.option(slider("predators.min_population", 0, MobTweaksConfig.MAX_MIN_POPULATION,
										def.predators.minPopulation,
										() -> cfg.predators.minPopulation, v -> cfg.predators.minPopulation = v))
								.option(toggle("predators.spare_babies",
										def.predators.spareBabies,
										() -> cfg.predators.spareBabies, v -> cfg.predators.spareBabies = v))
								.option(slider("predators.full_minutes", 0, MobTweaksConfig.MAX_FULL_MINUTES,
										def.predators.fullMinutes,
										() -> cfg.predators.fullMinutes, v -> cfg.predators.fullMinutes = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("natural_breeding"))
								.description(desc("natural_breeding"))
								.option(toggle("natural_breeding.enabled",
										def.naturalBreeding.enabled,
										() -> cfg.naturalBreeding.enabled, v -> cfg.naturalBreeding.enabled = v))
								.option(slider("natural_breeding.average_minutes",
										MobTweaksConfig.MIN_BREEDING_MINUTES, MobTweaksConfig.MAX_BREEDING_MINUTES,
										def.naturalBreeding.averageMinutes,
										() -> cfg.naturalBreeding.averageMinutes, v -> cfg.naturalBreeding.averageMinutes = v))
								.option(slider("natural_breeding.max_nearby",
										MobTweaksConfig.MIN_MAX_NEARBY, MobTweaksConfig.MAX_MAX_NEARBY,
										def.naturalBreeding.maxNearby,
										() -> cfg.naturalBreeding.maxNearby, v -> cfg.naturalBreeding.maxNearby = v))
								.build())
						.group(OptionGroup.createBuilder()
								.name(text("spiderlings"))
								.description(desc("spiderlings"))
								.option(toggle("spiderlings.egg_sacs",
										def.spiderlings.eggSacs,
										() -> cfg.spiderlings.eggSacs, v -> cfg.spiderlings.eggSacs = v))
								.option(slider("spiderlings.egg_sac_hatch_min", 1, MobTweaksConfig.MAX_CLUTCH,
										def.spiderlings.eggSacHatchMin,
										() -> cfg.spiderlings.eggSacHatchMin, v -> cfg.spiderlings.eggSacHatchMin = v))
								.option(slider("spiderlings.egg_sac_hatch_max", 1, MobTweaksConfig.MAX_CLUTCH,
										def.spiderlings.eggSacHatchMax,
										() -> cfg.spiderlings.eggSacHatchMax, v -> cfg.spiderlings.eggSacHatchMax = v))
								.option(toggle("spiderlings.mother_spiders",
										def.spiderlings.motherSpiders,
										() -> cfg.spiderlings.motherSpiders, v -> cfg.spiderlings.motherSpiders = v))
								.option(slider("spiderlings.mother_chance_percent", 0, 100,
										def.spiderlings.motherChancePercent,
										() -> cfg.spiderlings.motherChancePercent, v -> cfg.spiderlings.motherChancePercent = v))
								.option(slider("spiderlings.brood_min", 1, MobTweaksConfig.MAX_CLUTCH,
										def.spiderlings.broodMin,
										() -> cfg.spiderlings.broodMin, v -> cfg.spiderlings.broodMin = v))
								.option(slider("spiderlings.brood_max", 1, MobTweaksConfig.MAX_CLUTCH,
										def.spiderlings.broodMax,
										() -> cfg.spiderlings.broodMax, v -> cfg.spiderlings.broodMax = v))
								.option(slider("spiderlings.grow_up_minutes",
										MobTweaksConfig.MIN_GROW_MINUTES, MobTweaksConfig.MAX_GROW_MINUTES,
										def.spiderlings.growUpMinutes,
										() -> cfg.spiderlings.growUpMinutes, v -> cfg.spiderlings.growUpMinutes = v))
								.option(slider("spiderlings.death_brood_chance_percent", 0, 100,
										def.spiderlings.deathBroodChancePercent,
										() -> cfg.spiderlings.deathBroodChancePercent, v -> cfg.spiderlings.deathBroodChancePercent = v))
								.build())
						.build())
				// Clamps out-of-range values (e.g. a minimum above the maximum), then writes the file.
				.save(cfg::save)
				.build()
				.generateScreen(parent);
	}

	private static Option<Boolean> toggle(String key, boolean def, Supplier<Boolean> getter, Consumer<Boolean> setter) {
		return Option.<Boolean>createBuilder()
				.name(text(key))
				.description(desc(key))
				.binding(def, getter, setter)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
				.build();
	}

	private static Option<Integer> slider(String key, int min, int max, int def, Supplier<Integer> getter, Consumer<Integer> setter) {
		return Option.<Integer>createBuilder()
				.name(text(key))
				.description(desc(key))
				.binding(def, getter, setter)
				.controller(opt -> IntegerSliderControllerBuilder.create(opt).range(min, max).step(1))
				.build();
	}

	private static Component text(String key) {
		return Component.translatable("config." + MobTweaks.MOD_ID + "." + key);
	}

	private static OptionDescription desc(String key) {
		return OptionDescription.of(Component.translatable("config." + MobTweaks.MOD_ID + "." + key + ".desc"));
	}
}
