package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Prey that reacts to its predators, rounding out the predator rules.
 *
 * <ul>
 *   <li><b>Hunted animals run.</b> When any mob targets a wild animal (a wolf after a sheep, a fox after a
 *       rabbit, a zombie after a baby turtle), the animal bolts away immediately. Vanilla animals mostly
 *       only panic once they've been hit.</li>
 *   <li><b>Herds react together.</b> Animals of the same kind within 8 blocks of the one being hunted run
 *       too (for 5 seconds), so a flock scatters instead of standing by while one is picked off.</li>
 *   <li><b>Foxes are extra alert:</b> they notice a hunter from up to 24 blocks (16 for other animals) and
 *       run faster. Vanilla foxes only react to wolves and polar bears within about 8 blocks.</li>
 *   <li><b>Chickens avoid foxes on sight</b> (anything in {@code #mobtweaks:scares_chickens}) within 8
 *       blocks, the way vanilla rabbits avoid wolves. Sleeping foxes don't scare them.</li>
 * </ul>
 *
 * <p>Left out: tamed or owned animals (your pets hold their ground), hostile animals such as hoglins, and
 * animals whose AI runs on vanilla's "brain" system instead of goals (goats, axolotls, frogs, camels,
 * armadillos, sniffers), which have their own panic behavior.
 *
 * <p>Who is hunting whom is recorded when a mob picks a target ({@code MobMixin}, {@code Mob.setTarget}),
 * so animals look it up instead of scanning for hunters every tick.
 */
public final class PreyFear {
	private PreyFear() {}

	public static final TagKey<EntityType<?>> SCARES_CHICKENS = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "scares_chickens"));

	private static final EntityType<?> CHICKEN = BuiltInRegistries.ENTITY_TYPE.getValue(
			Identifier.fromNamespaceAndPath("minecraft", "chicken"));

	private static final double HERD_RADIUS = 8.0;
	private static final int HERD_ALARM_TICKS = 100;

	/** prey -> the mob currently hunting it. */
	private static final Map<LivingEntity, Mob> hunters = new WeakHashMap<>();
	/** herd member -> an alarm raised because a neighbour of its kind is being hunted. */
	private static final Map<LivingEntity, Alarm> alarms = new WeakHashMap<>();

	private record Alarm(Mob hunter, long until) {}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof Animal animal) || entity instanceof Enemy) {
				return;
			}
			GoalSelector goals = ((MobAccessor) animal).mobtweaks$getGoalSelector();
			// Brain-driven animals register no goals; they keep their own panic behavior.
			if (goals.getAvailableGoals().isEmpty()) {
				return;
			}
			if (animal.getType() == VanillaRefs.FOX) {
				// Above vanilla's avoid-on-sight goals (4), so a hunted fox reacts first.
				goals.addGoal(3, new FleeHunterGoal(animal, 24.0, 1.6));
				return;
			}
			// Same priority as vanilla panic: running from a hunter beats following food or breeding.
			goals.addGoal(1, new FleeHunterGoal(animal, 16.0, 1.4));
			if (animal.getType() == CHICKEN) {
				goals.addGoal(1, new AvoidEntityGoal<>(animal, LivingEntity.class, 8.0F, 1.2, 1.5,
						threat -> !threat.isSleeping()
								&& BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(threat.getType()).is(SCARES_CHICKENS)));
			}
		});
	}

	/** Called from {@code Mob.setTarget} once a target is accepted. Records the hunt and alarms the herd. */
	public static void onTargeted(Mob hunter, LivingEntity target) {
		if (!(target instanceof Animal) || target instanceof Enemy || !(hunter.level() instanceof ServerLevel level)) {
			return;
		}
		hunters.put(target, hunter);
		long until = level.getGameTime() + HERD_ALARM_TICKS;
		EntityType<?> species = target.getType();
		for (Animal neighbour : level.getEntitiesOfClass(Animal.class, target.getBoundingBox().inflate(HERD_RADIUS),
				other -> other != target && other.getType() == species && other.isAlive())) {
			alarms.put(neighbour, new Alarm(hunter, until));
		}
	}

	/** Runs from the mob hunting this animal, or from the hunter its herd is alarmed about. */
	static final class FleeHunterGoal extends Goal {
		private final PathfinderMob mob;
		private final double range;
		private final double speed;
		private Mob hunter;
		private Vec3 destination;

		FleeHunterGoal(PathfinderMob mob, double range, double speed) {
			this.mob = mob;
			this.range = range;
			this.speed = speed;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private Mob currentThreat() {
			if (this.mob instanceof OwnableEntity owned && owned.getOwner() != null) {
				return null; // pets hold their ground
			}
			Mob direct = hunters.get(this.mob);
			if (direct != null && direct.isAlive() && direct.getTarget() == this.mob) {
				return direct;
			}
			Alarm alarm = alarms.get(this.mob);
			if (alarm != null && alarm.hunter().isAlive() && alarm.hunter().getTarget() != null
					&& this.mob.level().getGameTime() < alarm.until()) {
				return alarm.hunter();
			}
			return null;
		}

		@Override
		public boolean canUse() {
			Mob threat = currentThreat();
			if (threat == null || this.mob.getTarget() == threat // fighting back, not fleeing
					|| this.mob.distanceToSqr(threat) > this.range * this.range) {
				return false;
			}
			Vec3 away = DefaultRandomPos.getPosAway(this.mob, 16, 7, threat.position());
			if (away == null || away.distanceToSqr(threat.position()) <= this.mob.distanceToSqr(threat)) {
				return false;
			}
			this.hunter = threat;
			this.destination = away;
			return true;
		}

		@Override
		public void start() {
			this.mob.getNavigation().moveTo(this.destination.x, this.destination.y, this.destination.z, this.speed);
		}

		@Override
		public boolean canContinueToUse() {
			return this.hunter != null && currentThreat() == this.hunter
					&& !this.mob.getNavigation().isDone()
					&& this.mob.distanceToSqr(this.hunter) < this.range * this.range;
		}

		@Override
		public void stop() {
			this.hunter = null;
		}
	}
}
