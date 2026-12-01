package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;

/**
 * Pigs and rabbits give birth to litters.
 *
 * Hooked from {@code Animal.finalizeSpawnChildFromBreeding}, which vanilla runs once per successful
 * breeding, after the first piglet has been created and positioned but before it enters the world.
 * The extra piglets are created the same way vanilla makes the first one ({@code getBreedOffspring},
 * so they inherit the parents' pig variant). Parent cooldowns, breeding XP, the "bred animals" stat and
 * advancements still happen exactly once, as in vanilla.
 *
 * Natural births from {@link NaturalBreeding} also call {@link #onBred}, so wild pigs and rabbits have
 * litters too (its crowding limit still applies).
 *
 * The config is read on every breeding, so changes from the config screen apply immediately.
 */
public final class Litters {
	private Litters() {}

	public static void onBred(Animal parent, ServerLevel level, Animal partner, AgeableMob firstBaby) {
		// firstBaby is null for egg-laying animals (turtles, frogs) that share this code path.
		if (firstBaby == null) return;
		MobTweaksConfig cfg = MobTweaks.config();
		if (parent.getType() == VanillaRefs.PIG && cfg.pigLitters.enabled) {
			litter(parent, level, partner, firstBaby, cfg.pigLitters.minLitterSize, cfg.pigLitters.maxLitterSize);
		} else if (parent.getType() == VanillaRefs.RABBIT && cfg.rabbits.litters) {
			litter(parent, level, partner, firstBaby, cfg.rabbits.minLitterSize, cfg.rabbits.maxLitterSize);
		}
	}

	private static void litter(Animal parent, ServerLevel level, Animal partner, AgeableMob firstBaby, int min, int max) {
		int litterSize = min + parent.getRandom().nextInt(max - min + 1);
		for (int i = 1; i < litterSize; i++) { // i = 0 is the vanilla baby
			AgeableMob piglet = parent.getBreedOffspring(level, partner);
			if (piglet == null) {
				continue;
			}
			piglet.setBaby(true);
			piglet.snapTo(firstBaby.getX(), firstBaby.getY(), firstBaby.getZ(),
					parent.getRandom().nextFloat() * 360.0F, 0.0F);
			level.addFreshEntityWithPassengers(piglet);
		}
	}
}
