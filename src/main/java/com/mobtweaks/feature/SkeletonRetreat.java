package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Skeletons keep their distance: when you close in, an archer skeleton backs off to bow range instead of
 * standing its ground, then starts shooting again. Rushing every skeleton stops working, and shields,
 * your own ranged weapons and cutting off escape routes matter.
 *
 * Applies to bow-holding members of {@code #mobtweaks:retreating_skeletons} (skeletons, strays and
 * bogged by default; wither skeletons fight in melee and aren't included). A cornered skeleton with
 * nowhere to retreat keeps fighting. Scales with difficulty: off on Easy, a 4-second pause between
 * retreats on Normal, 2 seconds on Hard.
 *
 * Implemented as an extra AI goal added when the skeleton loads. It ranks above the bow attack, so the
 * skeleton stops aiming while it repositions.
 */
public final class SkeletonRetreat {
	private SkeletonRetreat() {}

	public static final TagKey<EntityType<?>> SKELETONS = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "retreating_skeletons"));

	/** Above vanilla's bow attack goal (4), below sun-avoidance (1-2). */
	private static final int GOAL_PRIORITY = 3;

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof PathfinderMob mob
					&& BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(mob.getType()).is(SKELETONS)) {
				((MobAccessor) mob).mobtweaks$getGoalSelector().addGoal(GOAL_PRIORITY, new KeepDistanceGoal(mob));
			}
		});
	}

	static final class KeepDistanceGoal extends Goal {
		private static final double TOO_CLOSE = 5.0;
		private static final double SAFE = 10.0;
		private static final double SPEED = 1.25;

		private final PathfinderMob mob;
		private Vec3 destination;
		private int readyAt;

		KeepDistanceGoal(PathfinderMob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			Difficulty difficulty = this.mob.level().getDifficulty();
			if (difficulty == Difficulty.PEACEFUL || difficulty == Difficulty.EASY || this.mob.tickCount < this.readyAt) {
				return false;
			}
			LivingEntity target = this.mob.getTarget();
			if (target == null || !target.isAlive() || !this.mob.isHolding(Items.BOW)
					|| this.mob.distanceToSqr(target) > TOO_CLOSE * TOO_CLOSE) {
				return false;
			}
			Vec3 away = DefaultRandomPos.getPosAway(this.mob, 12, 7, target.position());
			// Only retreat to a spot that actually gets us farther from the target.
			if (away == null || away.distanceToSqr(target.position()) <= this.mob.distanceToSqr(target)) {
				return false;
			}
			this.destination = away;
			return true;
		}

		@Override
		public void start() {
			this.mob.getNavigation().moveTo(this.destination.x, this.destination.y, this.destination.z, SPEED);
		}

		@Override
		public boolean canContinueToUse() {
			LivingEntity target = this.mob.getTarget();
			return target != null && target.isAlive()
					&& !this.mob.getNavigation().isDone()
					&& this.mob.distanceToSqr(target) < SAFE * SAFE;
		}

		@Override
		public void stop() {
			boolean hard = this.mob.level().getDifficulty() == Difficulty.HARD;
			this.readyAt = this.mob.tickCount + (hard ? 40 : 80);
		}
	}
}
