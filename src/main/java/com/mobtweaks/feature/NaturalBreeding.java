package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;

import java.util.List;

/**
 * Slow natural breeding: wild animals occasionally have a baby on their own, so wild populations can
 * recover instead of only ever shrinking.
 *
 * Every 30 seconds, each wild adult animal has a small chance (on average once per configured number of
 * minutes) to breed, if:
 * <ul>
 *   <li>it's an adult that isn't on breeding cooldown or already in love,</li>
 *   <li>an eligible adult of the same species is within 8 blocks, and</li>
 *   <li>fewer than the configured number of its species are within 16 blocks. This crowding cap keeps
 *       herds small, and keeps natural breeding out of packed farm pens.</li>
 * </ul>
 * The baby is spawned directly (the same way vanilla makes one, so it gets a proper variant), and both
 * parents get vanilla's 5-minute breeding cooldown. Unlike player breeding, no XP orbs drop. Wild pigs
 * get a litter, following the pig litter settings.
 *
 * Excluded: tamed or owned animals (your pets and horses are yours to manage), and anything in the
 * {@code #mobtweaks:no_natural_breeding} entity tag. By default that tag holds the egg-laying animals
 * (turtles, frogs, sniffers), whose breeding goes through eggs in vanilla. Data packs can add to it.
 */
public final class NaturalBreeding {
	private NaturalBreeding() {}

	public static final TagKey<EntityType<?>> EXCLUDED = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "no_natural_breeding"));

	private static final int CHECK_INTERVAL = 600; // ticks = 30 seconds
	private static final int CHECKS_PER_MINUTE = 2;
	private static final double PARTNER_RADIUS = 8.0;
	private static final double CROWD_RADIUS = 16.0;
	/** Vanilla's breeding cooldown for parents, in ticks (5 minutes). */
	private static final int BREEDING_COOLDOWN = 6000;
	/** Vanilla entity event that shows love hearts over an animal. */
	private static final byte LOVE_HEARTS_EVENT = 18;

	/** Called at the start of {@code Animal.customServerAiStep}. */
	public static void serverAiStep(Animal animal, ServerLevel level) {
		MobTweaksConfig.NaturalBreeding cfg = MobTweaks.config().naturalBreeding;
		// Spread the checks out: each animal checks on its own tick, not all on the same one.
		if (!cfg.enabled || (animal.tickCount + animal.getId()) % CHECK_INTERVAL != 0) {
			return;
		}
		if (!canBreedNaturally(animal) || animal.getRandom().nextInt(cfg.averageMinutes * CHECKS_PER_MINUTE) != 0) {
			return;
		}

		EntityType<?> species = animal.getType();
		List<Animal> sameSpecies = level.getEntitiesOfClass(Animal.class,
				animal.getBoundingBox().inflate(CROWD_RADIUS),
				other -> other.getType() == species && other.isAlive());
		if (sameSpecies.size() >= cfg.maxNearby) {
			return;
		}

		Animal partner = null;
		for (Animal other : sameSpecies) {
			if (other != animal && canBreedNaturally(other)
					&& other.distanceToSqr(animal) <= PARTNER_RADIUS * PARTNER_RADIUS
					&& (partner == null || other.distanceToSqr(animal) < partner.distanceToSqr(animal))) {
				partner = other;
			}
		}
		if (partner == null) {
			return;
		}

		AgeableMob baby = animal.getBreedOffspring(level, partner);
		if (baby == null) {
			return;
		}
		baby.setBaby(true);
		baby.snapTo(animal.getX(), animal.getY(), animal.getZ(), animal.getRandom().nextFloat() * 360.0F, 0.0F);
		level.addFreshEntityWithPassengers(baby);
		// Wild pigs have litters too, using the same settings as player breeding.
		Litters.onBred(animal, level, partner, baby);

		animal.setAge(BREEDING_COOLDOWN);
		partner.setAge(BREEDING_COOLDOWN);
		level.broadcastEntityEvent(animal, LOVE_HEARTS_EVENT);
		level.broadcastEntityEvent(partner, LOVE_HEARTS_EVENT);
	}

	private static boolean canBreedNaturally(Animal animal) {
		return animal.isAlive()
				&& animal.getAge() == 0
				&& !animal.isInLove()
				// EntityType.is(tag) no longer exists in 26.2; check the tag through the entity type registry.
				&& !BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(animal.getType()).is(EXCLUDED)
				&& !(animal instanceof OwnableEntity owned && owned.getOwner() != null);
	}
}
