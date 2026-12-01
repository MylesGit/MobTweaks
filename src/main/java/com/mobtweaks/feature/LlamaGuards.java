package com.mobtweaks.feature;

import com.mobtweaks.VanillaRefs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;

import java.util.List;

/**
 * Llamas guard livestock, like real guard llamas kept with sheep and goats.
 *
 * Vanilla llamas already spit at wild wolves, and wolves fear strong llamas, but a wolf that's hunting
 * ignores that fear, so the sheep (and often the llama) still die. Here, a wild wolf or fox won't pick an
 * animal within 12 blocks of an adult llama as prey. When one tries, the nearest llama spits at it. Because
 * hunted animals run from their hunters (see {@link PreyFear}), the predator, and its pack with it, then
 * flees from the llama. Keeping a llama in your pen breaks up night raids.
 *
 * Riders are guarded too: a wild wolf can't target a player (or anything) riding an adult llama. If one tries,
 * for example because you hit it from the saddle, or it was already angry at you when you mounted, its anger
 * is dropped and the llama spits at it, so it runs off and stays away instead of fleeing and coming back.
 * Tamed wolves are unaffected.
 *
 * Runs when a predator picks a target (from {@link Predators#shouldSpare} and {@code MobMixin.setTarget}),
 * plus a check every half second for wolves that were already angry, so it costs almost nothing in between.
 */
public final class LlamaGuards {
	private LlamaGuards() {}

	private static final double GUARD_RADIUS = 12.0;

	/** True if an adult llama guards {@code prey} from {@code predator}; also sends the llama after it. */
	public static boolean deters(Mob predator, LivingEntity prey) {
		if ((predator.getType() != VanillaRefs.WOLF && predator.getType() != VanillaRefs.FOX)
				|| !(prey instanceof Animal) || isLlama(prey)) {
			return false;
		}
		List<Mob> guards = prey.level().getEntitiesOfClass(Mob.class, prey.getBoundingBox().inflate(GUARD_RADIUS),
				mob -> isLlama(mob) && mob.isAlive() && !mob.isBaby());
		if (guards.isEmpty()) {
			return false;
		}
		Mob nearest = guards.get(0);
		for (Mob guard : guards) {
			if (guard.distanceToSqr(predator) < nearest.distanceToSqr(predator)) {
				nearest = guard;
			}
		}
		if (nearest.getTarget() == null) {
			nearest.setTarget(predator); // spit; PreyFear then makes the predator and its pack flee
		}
		return true;
	}

	/**
	 * True if {@code target} rides an adult llama that protects it from {@code attacker} (a wild wolf). Also calms
	 * the wolf (drops its anger and target) and has the llama spit at it, which makes it flee
	 * (see {@link PreyFear}).
	 */
	public static boolean protectsRider(Mob attacker, LivingEntity target) {
		if (target == null || attacker.getType() != VanillaRefs.WOLF) return false;
		if (attacker instanceof OwnableEntity owned && owned.getOwner() != null) return false; // tamed wolves obey
		if (!(target.getVehicle() instanceof Mob llama) || !isLlama(llama) || llama.isBaby()) return false;
		if (attacker instanceof NeutralMob neutral) neutral.stopBeingAngry(); // re-enters setTarget with null: fine
		if (llama.getTarget() == null) llama.setTarget(attacker); // spit; PreyFear makes the wolf flee from it
		return true;
	}

	/** For wolves that were already angry at someone before they mounted a llama. Every half second. */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.WOLF || (mob.tickCount + mob.getId()) % 10 != 0) return;
		LivingEntity target = mob.getTarget();
		if (target != null) protectsRider(mob, target);
	}

	private static boolean isLlama(LivingEntity entity) {
		return entity.getType() == VanillaRefs.LLAMA || entity.getType() == VanillaRefs.TRADER_LLAMA;
	}
}
