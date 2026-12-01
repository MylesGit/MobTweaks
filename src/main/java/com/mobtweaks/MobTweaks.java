package com.mobtweaks;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.api.EnvType;
import com.mobtweaks.feature.Bats;
import com.mobtweaks.feature.BeeForaging;
import com.mobtweaks.feature.Calamari;
import com.mobtweaks.feature.CaveSpiders;
import com.mobtweaks.feature.CreeperChain;
import com.mobtweaks.feature.DrownedGrab;
import com.mobtweaks.feature.DrownedTridents;
import com.mobtweaks.feature.ExtraDrops;
import com.mobtweaks.feature.PassiveEndermen;
import com.mobtweaks.feature.PetFriendlyFire;
import com.mobtweaks.feature.PhantomAI;
import com.mobtweaks.feature.PhantomPerch;
import com.mobtweaks.feature.Predators;
import com.mobtweaks.feature.PreyFear;
import com.mobtweaks.feature.SheepWool;
import com.mobtweaks.feature.IronGolems;
import com.mobtweaks.feature.Kittens;
import com.mobtweaks.feature.Shulkers;
import com.mobtweaks.feature.SilverfishBehaviour;
import com.mobtweaks.feature.SilverfishScales;
import com.mobtweaks.feature.Slimes;
import com.mobtweaks.feature.SkeletonRetreat;
import com.mobtweaks.feature.SpiderWebs;
import com.mobtweaks.feature.TrufflePigs;
import com.mobtweaks.feature.SnowGolems;
import com.mobtweaks.feature.Squids;
import com.mobtweaks.feature.Spiderlings;
import com.mobtweaks.feature.WildCats;
import com.mobtweaks.feature.WaryRabbits;
import com.mobtweaks.feature.WolfPacks;
import com.mobtweaks.feature.ZombieKnockback;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MobTweaks entrypoint.
 *
 * <ul>
 *   <li>Pigs give birth to a litter of piglets instead of a single one ({@code Litters}, which also handles rabbits).</li>
 *   <li>Sheep never drop wool when they die; shearing is untouched ({@link SheepWool}).</li>
 *   <li>Cats spawn naturally in overworld biomes, not just villages and swamp huts ({@link WildCats}).</li>
 *   <li>Creeper explosions don't destroy items on the ground ({@code CreeperItems}).</li>
 *   <li>Creeper explosions set off nearby creepers in a chain reaction ({@link CreeperChain}).</li>
 *   <li>Endermen don't get angry when looked at, only when attacked ({@link PassiveEndermen}).</li>
 *   <li>Players can't hurt their own pets ({@link PetFriendlyFire}).</li>
 *   <li>Squid and glow squid drop calamari, a cookable food ({@link Calamari}).</li>
 *   <li>Squid ink clouds, glow ink flares, jet escapes, day/night migration and breeding ({@link Squids}).</li>
 *   <li>Cave spiders spawn naturally, rarely, deep underground ({@link CaveSpiders}).</li>
 *   <li>Sheared snow golems can get their pumpkin back, and their snowballs hurt hostile mobs ({@link SnowGolems}).</li>
 *   <li>Bats drop guano, a fertilizer that crafts into gunpowder, and flee from hostile mobs ({@link Bats}).</li>
 *   <li>Wolves, foxes and polar bears don't hunt their prey to extinction, eat what they kill, and back off
 *       from livestock guarded by llamas ({@link Predators}).</li>
 *   <li>Polar bears can be bred with fish ({@code PolarBears}, driven by PolarBearMixin).</li>
 *   <li>Wild animals slowly breed on their own ({@code NaturalBreeding}, driven by AnimalMixin).</li>
 *   <li>Baby spiders hatch from egg sacs and follow mother spiders, then grow up ({@link Spiderlings}).</li>
 *   <li>Silverfish drop scales that brew into a Potion of Haste ({@link SilverfishScales}).</li>
 *   <li>Adult zombies take less knockback ({@link ZombieKnockback}).</li>
 *   <li>Spiders shoot webs at your feet in a fight ({@link SpiderWebs}).</li>
 *   <li>Archer skeletons back off to bow range when you close in ({@link SkeletonRetreat}).</li>
 *   <li>Hunted animals and their herds run from predators, and chickens avoid foxes ({@link PreyFear}).</li>
 *   <li>Wolves live in packs with a leader, hunt together, flank, raid at night and howl ({@link WolfPacks}).</li>
 *   <li>Pigs root truffles in forests; truffles brew into the Potion of Luck ({@link TrufflePigs}).</li>
 * </ul>
 *
 * The mod adds items, so it must be installed on both the server and every client.
 */
public final class MobTweaks implements ModInitializer {
	public static final String MOD_ID = "mobtweaks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static MobTweaksConfig config = new MobTweaksConfig();

	public static MobTweaksConfig config() {
		return config;
	}

	@Override
	public void onInitialize() {
		config = MobTweaksConfig.load();

		// Pig litters are driven by AnimalMixin; nothing to register here.
		// Every feature reads MobTweaks.config() when it runs, so the config screen can change it live.
		Calamari.register(); // also registers the calamari items
		Squids.register();
		SheepWool.register();
		WildCats.register();
		PassiveEndermen.register();
		PetFriendlyFire.register();
		CreeperChain.register();
		CaveSpiders.register();
		SnowGolems.register(); // snowball damage itself is driven by SnowballMixin
		Bats.register(); // guano drops while roosting and fleeing are driven by BatMixin
		Predators.register(); // the hunting check itself is in MobMixin (Mob.setTarget)
		Spiderlings.register(); // also registers the egg sac block; growth and broods are in MobMixin
		SilverfishScales.register(); // also registers the Haste potions
		SilverfishBehaviour.register();
		Shulkers.register();
		IronGolems.register();
		Slimes.register();
		Kittens.register();
		ZombieKnockback.register();
		SpiderWebs.register(); // web cleanup; the shooting itself is driven by MobMixin
		SkeletonRetreat.register();
		PreyFear.register();
		ModSounds.init();
		WolfPacks.register(); // elections, howls, raids and pack hunts are driven by MobMixin
		TrufflePigs.register(); // the rooting itself is driven by MobMixin
		DrownedGrab.register();
		DrownedTridents.register();
		PhantomAI.register();
		PhantomPerch.register();
		WaryRabbits.register();
		ExtraDrops.register();
		// Herds are driven by AnimalMixin.
		BeeForaging.register(); // per-tick flight and pollination tracking are driven by BeeMixin
		// Creeper item protection is driven by ItemEntityMixin.

		warnIfConfigScreenUnavailable();
		LOGGER.info("MobTweaks loaded");
	}

	/**
	 * The in-game settings screen needs YetAnotherConfigLib. It's optional, so without it Mod Menu just shows
	 * no Configure button; say so in the log so the player knows why. Servers don't use the screen.
	 */
	private static void warnIfConfigScreenUnavailable() {
		FabricLoader loader = FabricLoader.getInstance();
		if (loader.getEnvironmentType() != EnvType.CLIENT || loader.isModLoaded("yet_another_config_lib_v3")) return;
		LOGGER.warn("YetAnotherConfigLib (YACL) is not installed, so MobTweaks has no in-game settings screen "
				+ "(no Configure button in Mod Menu). Install YACL 3.9.7+26.2-fabric or newer to get it, "
				+ "or edit config/mobtweaks.json directly. Everything else works normally.");
	}
}
