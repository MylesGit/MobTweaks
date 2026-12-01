package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Herds stay together: wild animals in {@code #mobtweaks:herd_animals} (cows, mooshrooms, sheep, goats,
 * horses, donkeys, camels, llamas) drift back toward the others of their kind instead of scattering.
 *
 * <p>Every 5 seconds an idle animal looks for others of its type within 16 blocks. If it has strayed more
 * than 6 blocks from the middle of that group, it walks back to somewhere near the middle. It leaves the
 * animal alone while it's already moving (fleeing, being tempted, following a parent), leashed, ridden,
 * tamed, in love or fighting.
 *
 * <p>Crowds are skipped: with 16 or more of the same kind within 16 blocks (a farm, or a herd that's already
 * together), the animal does nothing and doesn't search again for 30 seconds. That keeps big pens from
 * bunching into the middle and caps the cost there.
 *
 * <p>Hook: {@code AnimalMixin} → {@code Animal.customServerAiStep}. Cost: one small entity search per herd
 * animal every 5 seconds, staggered; every 30 seconds in crowds.
 */
public final class Herds {
	private Herds() {}

	public static final TagKey<EntityType<?>> HERD_ANIMALS = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "herd_animals"));

	private static final int INTERVAL = 100;
	private static final double SEARCH = 16.0;
	private static final double STRAY = 6.0;
	/** This many of the same kind nearby means a farm or an already-gathered herd: nothing to do. */
	private static final int CROWDED = 16;
	/** After finding a crowd, wait this long before searching again. */
	private static final int CROWDED_BACKOFF = 600;

	private static final Map<Animal, Long> crowdedUntil = new WeakHashMap<>();

	public static void serverAiStep(Animal animal) {
		if ((animal.tickCount + animal.getId()) % INTERVAL != 0) return;
		if (!MobTweaks.config().herds.stayTogether || !(animal.level() instanceof ServerLevel level)) return;
		if (!BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(animal.getType()).is(HERD_ANIMALS)) return;
		if (!animal.getNavigation().isDone() || animal.isLeashed() || animal.isVehicle() || animal.isInLove()
				|| animal.getTarget() != null) return;
		if (animal instanceof OwnableEntity owned && owned.getOwner() != null) return;
		Long backoff = crowdedUntil.get(animal);
		if (backoff != null && level.getGameTime() < backoff) return;

		List<Animal> herd = level.getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(SEARCH, 6.0, SEARCH),
				other -> other != animal && other.isAlive() && other.getType() == animal.getType());
		if (herd.isEmpty()) return;
		if (herd.size() >= CROWDED) {
			crowdedUntil.put(animal, level.getGameTime() + CROWDED_BACKOFF);
			return;
		}
		crowdedUntil.remove(animal);

		double x = 0, y = 0, z = 0;
		for (Animal other : herd) {
			x += other.getX();
			y += other.getY();
			z += other.getZ();
		}
		Vec3 middle = new Vec3(x / herd.size(), y / herd.size(), z / herd.size());
		if (animal.position().distanceToSqr(middle) < STRAY * STRAY) return;

		double ox = (animal.getRandom().nextDouble() - 0.5) * 6.0;
		double oz = (animal.getRandom().nextDouble() - 0.5) * 6.0;
		animal.getNavigation().moveTo(middle.x + ox, middle.y, middle.z + oz, 1.0);
	}
}
