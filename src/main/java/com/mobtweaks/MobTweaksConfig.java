package com.mobtweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gson config stored at {@code config/mobtweaks.json}, written with defaults on first launch.
 *
 * <p>Two ways to change it:
 * <ul>
 *   <li>Edit the file by hand, then restart the game or server.</li>
 *   <li>Use the in-game screen (Mod Menu → MobTweaks → Configure, needs YetAnotherConfigLib). It saves back
 *       to this same file.</li>
 * </ul>
 *
 * <p>Most settings apply right away, because they are read each time they are needed. The exceptions:
 * wild-cat, cave-spider and egg-sac world settings are read when a world loads (egg sacs only appear in
 * newly generated chunks), and the enderman setting applies
 * to endermen as they load. These take full effect the next time a world is opened.
 */
public final class MobTweaksConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = MobTweaks.MOD_ID + ".json";

	/** Default values, used by the config screen's reset buttons. Never modified. */
	public static final MobTweaksConfig DEFAULTS = new MobTweaksConfig();

	public PigLitters pigLitters = new PigLitters();
	public SheepWool sheepWool = new SheepWool();
	public WildCats wildCats = new WildCats();
	public Creepers creepers = new Creepers();
	public Endermen endermen = new Endermen();
	public Pets pets = new Pets();
	public Squid squid = new Squid();
	public CaveSpiders caveSpiders = new CaveSpiders();
	public SnowGolems snowGolems = new SnowGolems();
	public Bats bats = new Bats();
	public Chickens chickens = new Chickens();
	public Silverfish silverfish = new Silverfish();
	public Witches witches = new Witches();
	public Shulkers shulkers = new Shulkers();
	public IronGolems ironGolems = new IronGolems();
	public Slimes slimes = new Slimes();
	public Cats cats = new Cats();
	public Predators predators = new Predators();
	public NaturalBreeding naturalBreeding = new NaturalBreeding();
	public Spiderlings spiderlings = new Spiderlings();
	public Drowned drowned = new Drowned();
	public Bees bees = new Bees();
	public Herds herds = new Herds();
	public Rabbits rabbits = new Rabbits();
	public Cows cows = new Cows();
	public Horses horses = new Horses();
	public Llamas llamas = new Llamas();
	public Fish fish = new Fish();
	public Phantoms phantoms = new Phantoms();

	public static final class PigLitters {
		public boolean enabled = true;
		/** Piglets born per breeding, including the vanilla one. Vanilla is 1. */
		public int minLitterSize = 2;
		public int maxLitterSize = 4;
	}

	public static final class SheepWool {
		/** When true, a killed sheep drops only mutton. Shearing still gives wool. */
		public boolean noWoolOnDeath = true;
	}

	public static final class WildCats {
		public boolean enabled = true;
		/** Spawn weight in the CREATURE category. For scale: vanilla pigs/sheep/cows are 10-12. */
		public int spawnWeight = 4;
		public int minGroupSize = 1;
		public int maxGroupSize = 2;
		/**
		 * false: cats can spawn in every eligible overworld biome (oceans, rivers, mushroom fields and
		 * the deep dark excluded). true: only in biomes where villages can't generate.
		 */
		public boolean onlyInBiomesWithoutVillages = false;
	}

	public static final class Creepers {
		/** Creeper explosions still break blocks, but items lying on the ground survive them. */
		public boolean protectGroundItems = true;
		/** A creeper caught in another creeper's blast lights its own fuse instead of taking damage. */
		public boolean chainReaction = true;
	}

	public static final class Endermen {
		/**
		 * Endermen no longer get angry when you look at them. They still fight back when attacked.
		 * Applies to endermen as they load into the world.
		 */
		public boolean passive = true;
	}

	public static final class Pets {
		/** Your own attacks (melee, sweeps, arrows, potions) can't hurt your tamed animals. */
		public boolean noFriendlyFire = true;
		/** When true, you can still hurt your own pet while sneaking. */
		public boolean allowWhenSneaking = false;
	}

	public static final class Squid {
		/** Squid and glow squid drop raw calamari (cooked if they die on fire). */
		public boolean dropCalamari = true;
		/** A hurt squid leaves an ink cloud that blinds players and makes mobs lose their target. */
		public boolean inkClouds = true;
		/** A hurt glow squid makes nearby mobs glow for a few seconds. */
		public boolean glowInkFlares = true;
		/** A hurt squid jets away from its attacker in a few strong pulses. */
		public boolean jetEscape = true;
		/** Squid stay near the bottom by day and rise toward the surface at night. */
		public boolean dayNightMigration = true;
		/** Squid can be bred with raw cod. */
		public boolean breeding = true;
		/** Extra ink sacs (glow ink sacs from glow squid) on top of vanilla's 1-3. */
		public int extraInkSacs = 2;
	}

	public static final class CaveSpiders {
		/** Cave spiders spawn naturally (rarely) deep underground, not only from mineshaft spawners. */
		public boolean naturalSpawning = true;
		/** Weight in the MONSTER spawn list. For scale: vanilla zombies are 95, spiders 100. */
		public int spawnWeight = 10;
		public int minGroupSize = 1;
		public int maxGroupSize = 2;
		/** Natural cave spider spawns only happen at or below this Y level. */
		public int maxSpawnHeight = 0;
	}

	public static final class SnowGolems {
		/** Use a carved pumpkin on a sheared snow golem to give it its head back. */
		public boolean pumpkinReheading = true;
		/** Damage (in half-hearts) a snow golem's snowball deals to hostile mobs. 0 = vanilla (none). */
		public int snowballDamage = 2;
	}

	public static final class Bats {
		/** Roosting bats occasionally drop guano, and killed bats sometimes drop one. */
		public boolean dropGuano = true;
		/** Average minutes between guano drops for each roosting bat. */
		public int guanoIntervalMinutes = 10;
		/** Bats wake up and fly away from nearby hostile mobs. */
		public boolean fleeDanger = true;
		/** How close (in blocks) a hostile mob must be to scare a bat. */
		public int fleeRadius = 8;
	}

	public static final class Chickens {
		/** Adult chickens shed a feather now and then. */
		public boolean molting = true;
		/** Average minutes between molts for each chicken (each wait varies by a third either way). */
		public int moltIntervalMinutes = 15;
	}

	public static final class Silverfish {
		/** Silverfish hide from block light: they dig into stone or run for the dark, and won't attack in light. */
		public boolean lightShy = true;
		/** Block light at or above this scares silverfish. */
		public int lightLevel = 8;
		/** Silverfish move in quick bursts with short stops. */
		public boolean darting = true;
		/** More infested stone in dripstone and lush caves (new chunks), and hiding silverfish prefer stone next to water. */
		public boolean dampHomes = true;
		/** Silverfish size as a percentage of vanilla (hitbox included). */
		public int sizePercent = 85;
	}

	public static final class Witches {
		/** Witches near each other throw Healing and Regeneration at a hurt ally. */
		public boolean covens = true;
	}

	public static final class Shulkers {
		/** A few shulkers generate on outer End islands near chorus groves (new chunks; read when a world loads). */
		public boolean outerIslandSpawns = true;
	}

	public static final class IronGolems {
		/** Iron golems slam the ground when 3 or more hostile mobs crowd around them. */
		public boolean groundSlam = true;
	}

	public static final class Slimes {
		/** In a fight, small and medium slimes pair up and hop at each other to merge into the next size. */
		public boolean merging = true;
		/** Slimeballs grow slimes, and well-fed large slimes bud off small ones. */
		public boolean ranching = true;
		/** Buds trust whoever fed their parent; trusted slimes never target or hurt those players. */
		public boolean trust = true;
		/** Players a slime trusts can put it on a lead. */
		public boolean leads = true;
		/** Small slime size as a percentage of vanilla (hitbox included). */
		public int smallSizePercent = 100;
		/** Medium slime size as a percentage of vanilla (hitbox included). */
		public int mediumSizePercent = 100;
		/** Large slime size as a percentage of vanilla (hitbox included). */
		public int largeSizePercent = 85;
		/** Small slimes always drop at least one slimeball. */
		public boolean guaranteedSlimeball = true;
		/** Calm slimes gradually fall into step and hop in unison. */
		public boolean syncedHopping = true;
		/** Slimes that trust you greet you and follow you while you hold slimeballs. */
		public boolean greetRancher = true;
		/** Calm slimes sleep at night and only wake when you come close or hit them. */
		public boolean sleepAtNight = true;
		/** Calm slimes squelch now and then, and others nearby answer. */
		public boolean callAndAnswer = true;
	}

	public static final class Cats {
		/** Kittens stay near their mother, sit and curl up when she does, and join her hunts. */
		public boolean kittensFollowMother = true;
	}

	public static final class Predators {
		/** Wild wolves and foxes leave some prey alive instead of hunting it to extinction. */
		public boolean sparePrey = true;
		/** Predators stop hunting a species when this many or fewer are within 32 blocks of the prey. 0 = no floor. */
		public int minPopulation = 3;
		/** Predators never hunt baby animals. */
		public boolean spareBabies = true;
		/** Minutes a predator stays full (won't hunt) after a kill. 0 = never full. */
		public int fullMinutes = 5;
	}

	public static final class NaturalBreeding {
		/** Wild adult animals occasionally have a baby on their own. */
		public boolean enabled = true;
		/** Average minutes between natural births for each eligible animal. */
		public int averageMinutes = 20;
		/** No natural breeding when this many of the species are within 16 blocks. */
		public int maxNearby = 8;
	}

	public static final class Spiderlings {
		/** Spider egg sacs generate on dark cave floors and in mineshafts (new chunks only). */
		public boolean eggSacs = true;
		/** Spiderlings released by one egg sac. */
		public int eggSacHatchMin = 3;
		public int eggSacHatchMax = 5;
		/** Naturally spawned spiders sometimes bring a brood of spiderlings. */
		public boolean motherSpiders = true;
		/** Chance (percent) that a naturally spawned spider is a mother. */
		public int motherChancePercent = 10;
		public int broodMin = 2;
		public int broodMax = 3;
		/** Average minutes before a spiderling grows into a spider. */
		public int growUpMinutes = 20;
		/** Chance (percent) that an adult spider killed by a player bursts into spiderlings. */
		public int deathBroodChancePercent = 5;
	}

	public static final class Drowned {
		/** Drowned can grab swimming players and drag them under; hit the drowned to break free. */
		public boolean dragUnder = true;
		/** Show "A drowned has you!" / "You broke free!" above the hotbar. */
		public boolean showMessages = true;
		/** Chance (percent) a drowned drops the trident it spawned with. Vanilla is 8.5; lower values act as vanilla. */
		public int tridentDropPercent = 15;
	}

	public static final class Bees {
		/** Bees are 55% of vanilla size (applies as bees load). */
		public boolean smaller = true;
		/** Bees zigzag and bob gently while flying. */
		public boolean bumblingFlight = true;
		/** Flower constancy, flying straight back to known patches, and the waggle dance. */
		public boolean smartForaging = true;
		/** Bees sometimes plant a matching small flower near one they pollinated. */
		public boolean spreadFlowers = true;
		/** Chance (percent) per finished pollination that a bee plants a flower. */
		public int spreadChancePercent = 10;
		/** Hives surrounded by more kinds of flowers sometimes gain extra honey per delivery. */
		public boolean varietyBonus = true;
		/** Bees carrying nectar fly 20% slower, lower, with a deeper bob. */
		public boolean heavyWhenLoaded = true;
		/** Bees hold 3-6 blocks above the ground on long trips. */
		public boolean cruiseHeight = true;
		/** Idle bees sometimes land on flowers or leaves and rest. */
		public boolean landAndRest = true;
		/** Newly grown bees circle their hive before foraging. */
		public boolean orientationFlights = true;
		/** A bee comes out to buzz at players near its hive (not if smoked). */
		public boolean guardBees = true;
		/** Where it's cold enough to snow, bees fly slower and make shorter trips. */
		public boolean coldSlowsBees = true;
		/** How many bees a hive or nest holds (vanilla: 3). */
		public int maxPerHive = 6;
	}

	public static final class Herds {
		/** Wild herd animals drift back toward others of their kind instead of scattering. */
		public boolean stayTogether = true;
	}

	public static final class Rabbits {
		/** Rabbits freeze when you approach and bolt in zigzags if you rush them; sneak to get close. */
		public boolean wary = true;
		/** Rabbits take falls of up to 6 blocks without damage, and half damage from higher. */
		public boolean fallResistance = true;
		/** Rabbits give birth to litters, from player breeding and natural breeding alike. */
		public boolean litters = true;
		/** Kits born per breeding, including the vanilla one. Vanilla is 1. */
		public int minLitterSize = 2;
		public int maxLitterSize = 5;
	}

	public static final class Cows {
		/** Extra leather per cow or mooshroom, on top of vanilla's 0-2. 0 = vanilla. */
		public int extraLeather = 1;
	}

	public static final class Horses {
		/** Extra leather per horse, donkey or mule, on top of vanilla's 0-2. 0 = vanilla. */
		public int extraLeather = 2;
	}

	public static final class Llamas {
		/** Spawning llamas roll strength 1-5 with an equal 20% chance each (vanilla: 4 and 5 are under 1%). */
		public boolean evenStrength = true;
		/** Llamas can be saddled, then ridden and steered like a donkey. */
		public boolean saddles = true;
	}

	public static final class Fish {
		/** Schools in still, shallow water lay roe that hatches into more fish. */
		public boolean ponds = true;
	}

	public static final class Phantoms {
		/** Line-of-sight swoops, terrain avoidance and flock turn-taking (applies as phantoms load). */
		public boolean smarterAI = true;
		/** Phantoms prefer and chase players flying with an elytra. Needs smarterAI. */
		public boolean huntGliders = true;
		/** Phantoms chase faster the faster their target moves, and aim where it's heading. Needs smarterAI. */
		public boolean matchSpeed = true;
		/** Blocking a swoop with a shield staggers the phantom. Needs smarterAI. */
		public boolean shieldStagger = true;
		/** Phantoms won't dive at players standing in bright block light. Needs smarterAI. */
		public boolean avoidLight = true;
		/** Block light level (at feet or head) that keeps phantoms from diving. Torch = 14 at the torch, -1 per block. */
		public int safeLightLevel = 10;
		/** Phantoms hang upside down under overhangs by day instead of burning, and wake if disturbed. */
		public boolean perchByDay = true;
	}

	// Limits shared by sanitize() and the config screen's sliders.
	public static final int MAX_LITTER_SIZE = 16;
	public static final int MAX_SPAWN_WEIGHT = 100;
	public static final int MAX_GROUP_SIZE = 8;
	public static final int MIN_SPAWN_HEIGHT = -64;
	public static final int MAX_SPAWN_HEIGHT = 128;
	public static final int MAX_SNOWBALL_DAMAGE = 10;
	public static final int MAX_GUANO_INTERVAL = 60;
	public static final int MIN_FLEE_RADIUS = 2;
	public static final int MAX_FLEE_RADIUS = 16;
	public static final int MAX_MIN_POPULATION = 16;
	public static final int MAX_FULL_MINUTES = 30;
	public static final int MIN_BREEDING_MINUTES = 5;
	public static final int MAX_BREEDING_MINUTES = 120;
	public static final int MIN_MAX_NEARBY = 2;
	public static final int MAX_MAX_NEARBY = 32;
	public static final int MAX_CLUTCH = 8;
	public static final int MIN_GROW_MINUTES = 5;
	public static final int MAX_GROW_MINUTES = 120;
	public static final int MAX_BEES_PER_HIVE = 12;

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public static MobTweaksConfig load() {
		Path path = path();
		MobTweaksConfig cfg = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				cfg = GSON.fromJson(reader, MobTweaksConfig.class);
			} catch (Exception e) {
				MobTweaks.LOGGER.error("Could not read {}, using defaults", path, e);
			}
		}
		if (cfg == null) {
			cfg = new MobTweaksConfig();
		}

		// Rewrite so new options show up after an update, and bad values are corrected.
		cfg.save();
		return cfg;
	}

	/** Corrects out-of-range values, then writes the config to disk. */
	public void save() {
		sanitize();
		Path path = path();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			MobTweaks.LOGGER.warn("Could not write {}", path, e);
		}
	}

	private void sanitize() {
		if (pigLitters == null) pigLitters = new PigLitters();
		if (sheepWool == null) sheepWool = new SheepWool();
		if (wildCats == null) wildCats = new WildCats();
		if (creepers == null) creepers = new Creepers();
		if (endermen == null) endermen = new Endermen();
		if (pets == null) pets = new Pets();
		if (squid == null) squid = new Squid();
		if (caveSpiders == null) caveSpiders = new CaveSpiders();
		if (snowGolems == null) snowGolems = new SnowGolems();
		if (bats == null) bats = new Bats();
		if (chickens == null) chickens = new Chickens();
		if (silverfish == null) silverfish = new Silverfish();
		if (witches == null) witches = new Witches();
		if (shulkers == null) shulkers = new Shulkers();
		if (ironGolems == null) ironGolems = new IronGolems();
		if (slimes == null) slimes = new Slimes();
		if (cats == null) cats = new Cats();
		slimes.smallSizePercent = clamp(slimes.smallSizePercent, 50, 150);
		slimes.mediumSizePercent = clamp(slimes.mediumSizePercent, 50, 150);
		slimes.largeSizePercent = clamp(slimes.largeSizePercent, 50, 150);
		silverfish.lightLevel = clamp(silverfish.lightLevel, 1, 15);
		silverfish.sizePercent = clamp(silverfish.sizePercent, 50, 100);
		chickens.moltIntervalMinutes = clamp(chickens.moltIntervalMinutes, 2, 60);
		if (predators == null) predators = new Predators();
		if (naturalBreeding == null) naturalBreeding = new NaturalBreeding();
		if (spiderlings == null) spiderlings = new Spiderlings();
		if (drowned == null) drowned = new Drowned();
		drowned.tridentDropPercent = clamp(drowned.tridentDropPercent, 0, 100);
		if (bees == null) bees = new Bees();
		if (herds == null) herds = new Herds();
		if (rabbits == null) rabbits = new Rabbits();
		if (cows == null) cows = new Cows();
		if (phantoms == null) phantoms = new Phantoms();
		phantoms.safeLightLevel = clamp(phantoms.safeLightLevel, 1, 15);
		cows.extraLeather = clamp(cows.extraLeather, 0, 4);
		squid.extraInkSacs = clamp(squid.extraInkSacs, 0, 4);
		if (horses == null) horses = new Horses();
		horses.extraLeather = clamp(horses.extraLeather, 0, 4);
		if (llamas == null) llamas = new Llamas();
		if (fish == null) fish = new Fish();
		bees.spreadChancePercent = clamp(bees.spreadChancePercent, 0, 100);
		bees.maxPerHive = clamp(bees.maxPerHive, 3, MAX_BEES_PER_HIVE);

		pigLitters.minLitterSize = clamp(pigLitters.minLitterSize, 1, MAX_LITTER_SIZE);
		pigLitters.maxLitterSize = clamp(pigLitters.maxLitterSize, pigLitters.minLitterSize, MAX_LITTER_SIZE);
		rabbits.minLitterSize = clamp(rabbits.minLitterSize, 1, MAX_LITTER_SIZE);
		rabbits.maxLitterSize = clamp(rabbits.maxLitterSize, rabbits.minLitterSize, MAX_LITTER_SIZE);

		wildCats.spawnWeight = clamp(wildCats.spawnWeight, 1, MAX_SPAWN_WEIGHT);
		wildCats.minGroupSize = clamp(wildCats.minGroupSize, 1, MAX_GROUP_SIZE);
		wildCats.maxGroupSize = clamp(wildCats.maxGroupSize, wildCats.minGroupSize, MAX_GROUP_SIZE);

		caveSpiders.spawnWeight = clamp(caveSpiders.spawnWeight, 1, MAX_SPAWN_WEIGHT);
		caveSpiders.minGroupSize = clamp(caveSpiders.minGroupSize, 1, MAX_GROUP_SIZE);
		caveSpiders.maxGroupSize = clamp(caveSpiders.maxGroupSize, caveSpiders.minGroupSize, MAX_GROUP_SIZE);
		caveSpiders.maxSpawnHeight = clamp(caveSpiders.maxSpawnHeight, MIN_SPAWN_HEIGHT, MAX_SPAWN_HEIGHT);

		snowGolems.snowballDamage = clamp(snowGolems.snowballDamage, 0, MAX_SNOWBALL_DAMAGE);

		bats.guanoIntervalMinutes = clamp(bats.guanoIntervalMinutes, 1, MAX_GUANO_INTERVAL);
		bats.fleeRadius = clamp(bats.fleeRadius, MIN_FLEE_RADIUS, MAX_FLEE_RADIUS);

		predators.minPopulation = clamp(predators.minPopulation, 0, MAX_MIN_POPULATION);
		predators.fullMinutes = clamp(predators.fullMinutes, 0, MAX_FULL_MINUTES);

		naturalBreeding.averageMinutes = clamp(naturalBreeding.averageMinutes, MIN_BREEDING_MINUTES, MAX_BREEDING_MINUTES);
		naturalBreeding.maxNearby = clamp(naturalBreeding.maxNearby, MIN_MAX_NEARBY, MAX_MAX_NEARBY);

		spiderlings.eggSacHatchMin = clamp(spiderlings.eggSacHatchMin, 1, MAX_CLUTCH);
		spiderlings.eggSacHatchMax = clamp(spiderlings.eggSacHatchMax, spiderlings.eggSacHatchMin, MAX_CLUTCH);
		spiderlings.motherChancePercent = clamp(spiderlings.motherChancePercent, 0, 100);
		spiderlings.broodMin = clamp(spiderlings.broodMin, 1, MAX_CLUTCH);
		spiderlings.broodMax = clamp(spiderlings.broodMax, spiderlings.broodMin, MAX_CLUTCH);
		spiderlings.growUpMinutes = clamp(spiderlings.growUpMinutes, MIN_GROW_MINUTES, MAX_GROW_MINUTES);
		spiderlings.deathBroodChancePercent = clamp(spiderlings.deathBroodChancePercent, 0, 100);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
