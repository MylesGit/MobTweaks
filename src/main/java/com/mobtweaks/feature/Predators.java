package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Wolves, foxes and polar bears don't hunt their prey to extinction.
 *
 * Wild animals barely repopulate in vanilla: most only appear when chunks generate. So once wolves or
 * foxes clear an area of sheep, rabbits or chickens, they're gone for good. A wild wolf, fox or polar bear now
 * passes up prey when:
 * <ul>
 *   <li>only a few of that species are left nearby (the population floor),</li>
 *   <li>the prey is a baby, or</li>
 *   <li>it has eaten recently (it's full for a few minutes after a kill), or</li>
 *   <li>an adult llama is guarding the prey ({@link LlamaGuards}).</li>
 * </ul>
 *
 * Predators also eat what they kill: anything killed by a wild predator drops nothing, so they compete
 * with you for food. Kills by tamed wolves drop normally, so they work as hunting dogs.
 *
 * "Prey" means any non-hostile, non-player target, so this also covers foxes hunting fish and baby
 * turtles, wolves hunting foxes, and polar bears hunting foxes. Unchanged: tamed wolves (they still fight whatever you or they are
 * attacked by), self-defense against anything that hurt the predator, and attacks on hostile mobs such as
 * wolves going after skeletons.
 *
 * Hooked from {@code Mob.setTarget}, which every targeting goal goes through.
 */
public final class Predators {
	private Predators() {}

	/** Radius (blocks) around the prey in which its species is counted. */
	private static final double COUNT_RADIUS = 32.0;

	/** Game time until which each predator is full. In memory only; resets when the world reloads. */
	private static final Map<Entity, Long> fullUntil = new WeakHashMap<>();

	public static void register() {
		// The predator ate its kill: no drops. Tamed wolves aren't "wild", so their kills drop normally.
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (context.hasParameter(LootContextParams.DAMAGE_SOURCE)
					&& isWildPredator(context.getOptionalParameter(LootContextParams.ATTACKING_ENTITY))) {
				drops.clear();
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			Entity killer = source.getEntity();
			if (isWildPredator(killer) && isPrey(victim) && killer.level() instanceof ServerLevel level) {
				int minutes = MobTweaks.config().predators.fullMinutes;
				fullUntil.put(killer, level.getGameTime() + minutes * 1200L);
			}
		});
	}

	/** Called from {@code Mob.setTarget}; true means "don't attack this target". */
	public static boolean shouldSpare(Mob predator, LivingEntity target) {
		MobTweaksConfig.Predators cfg = MobTweaks.config().predators;
		if (!cfg.sparePrey || target == null || !isWildPredator(predator) || !isPrey(target)
				|| !(predator.level() instanceof ServerLevel level)) {
			return false;
		}
		// Self-defense always wins.
		if (predator.getLastHurtByMob() == target) {
			return false;
		}
		// A guard llama nearby: back off (and the llama chases the predator off).
		if (LlamaGuards.deters(predator, target)) {
			return true;
		}
		if (cfg.spareBabies && target.isBaby()) {
			return true;
		}
		Long full = fullUntil.get(predator);
		if (full != null && full > level.getGameTime()) {
			return true;
		}
		if (cfg.minPopulation > 0) {
			int population = level.getEntitiesOfClass(LivingEntity.class,
					target.getBoundingBox().inflate(COUNT_RADIUS),
					other -> other.getType() == target.getType() && other.isAlive()).size();
			return population <= cfg.minPopulation;
		}
		return false;
	}

	/** An untamed wolf, a fox or a polar bear. */
	public static boolean isWildPredator(Entity entity) {
		if (entity == null) {
			return false;
		}
		if (entity.getType() == VanillaRefs.FOX || entity.getType() == VanillaRefs.POLAR_BEAR) {
			return true;
		}
		return entity.getType() == VanillaRefs.WOLF
				&& !(entity instanceof OwnableEntity pet && pet.getOwner() != null);
	}

	private static boolean isPrey(Entity entity) {
		return entity instanceof LivingEntity && !(entity instanceof Player) && !(entity instanceof Enemy);
	}
}
