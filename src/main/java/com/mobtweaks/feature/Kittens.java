package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Kittens follow their mother ({@code cats.kittensFollowMother}).
 *
 * <p>A kitten adopts the nearest adult cat within 8 blocks as its mother the first time it looks (for a bred
 * kitten, one of its parents; for one that spawned in a wild litter, the adult beside it). The choice is saved.
 * Until it grows up the kitten:
 * <ul>
 *   <li>stays close to her: more than 5 blocks away, it trots back to within about 2 blocks;</li>
 *   <li>copies her: when she sits (on a chest, a furnace, or because she was told to), it sits beside her; when
 *       she curls up on a bed, it curls up too;</li>
 *   <li>joins her hunts: when she goes after an animal (a rabbit, a chicken, a baby turtle), it goes after the
 *       same one. Never a player.</li>
 * </ul>
 * A tamed kitten told to sit stays put as usual (vanilla's sit order outranks all of this). If the mother dies
 * or is too far away to find, the kitten simply goes about its business.
 *
 * <p>Hooks: two goals added to cats on load: copying her pose (priority 3, above lying on beds and following an
 * owner) and following her (priority 5, above following an owner). Each kitten looks for its mother once a
 * second.
 */
public final class Kittens {
	private Kittens() {}

	private static final double ADOPT_RADIUS = 8.0;
	private static final double FIND_RADIUS = 32.0;
	private static final double TOO_FAR = 5.0;
	private static final double CLOSE_ENOUGH = 2.0;
	private static final double COPY_RADIUS = 4.0;
	private static final double HUNT_RADIUS = 8.0;

	/** The kitten's mother. Saved. */
	public static final AttachmentType<UUID> MOTHER = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "kitten_mother"),
			builder -> builder.persistent(UUIDUtil.CODEC));

	private static final Map<TamableAnimal, Boolean> equipped = new WeakHashMap<>();
	/** Each kitten's mother as last found, so the lookup by id runs once a second at most. */
	private static final Map<TamableAnimal, TamableAnimal> motherCache = new WeakHashMap<>();

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() == VanillaRefs.CAT && entity instanceof TamableAnimal cat && !equipped.containsKey(cat)) {
				equipped.put(cat, Boolean.TRUE);
				((MobAccessor) cat).mobtweaks$getGoalSelector().addGoal(3, new CopyMotherGoal(cat));
				((MobAccessor) cat).mobtweaks$getGoalSelector().addGoal(5, new FollowMotherGoal(cat));
			}
		});
	}

	// Cat's lying-down pose is only on the Cat class, whose package has moved between versions (animal ->
	// animal.feline in 1.21.11, possibly animal.cat later). Since 26.x is unobfuscated, it's called by name
	// instead of importing Cat; if the methods ever disappear, kittens just don't copy the lying pose.
	private static Method isLyingMethod;
	private static Method setLyingMethod;
	private static boolean lyingLookedUp;

	private static void lookUpLying(Object cat) {
		if (lyingLookedUp) return;
		lyingLookedUp = true;
		try {
			isLyingMethod = cat.getClass().getMethod("isLying");
			setLyingMethod = cat.getClass().getMethod("setLying", boolean.class);
		} catch (ReflectiveOperationException e) {
			MobTweaks.LOGGER.warn("Cat.isLying/setLying not found; kittens won't curl up with their mother", e);
		}
	}

	private static boolean isLying(TamableAnimal cat) {
		lookUpLying(cat);
		if (isLyingMethod == null) return false;
		try {
			return (boolean) isLyingMethod.invoke(cat);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}

	private static void setLying(TamableAnimal cat, boolean lying) {
		lookUpLying(cat);
		if (setLyingMethod == null) return;
		try {
			setLyingMethod.invoke(cat, lying);
		} catch (ReflectiveOperationException e) {
			// ignore: no lying pose
		}
	}

	private static boolean enabled() {
		return MobTweaks.config().cats.kittensFollowMother;
	}

	/** The kitten's mother, adopting one if it has none yet; null if it's grown, or she's gone. */
	private static TamableAnimal motherOf(TamableAnimal kitten) {
		if (!kitten.isBaby() || !(kitten.level() instanceof ServerLevel level)) return null;
		TamableAnimal cached = motherCache.get(kitten);
		if (cached != null && cached.isAlive() && !cached.isRemoved() && cached.level() == level) return cached;
		motherCache.remove(kitten);
		UUID id = kitten.getAttached(MOTHER);
		if (id == null) {
			TamableAnimal nearest = null;
			double best = ADOPT_RADIUS * ADOPT_RADIUS;
			for (TamableAnimal other : level.getEntitiesOfClass(TamableAnimal.class, kitten.getBoundingBox().inflate(ADOPT_RADIUS),
					c -> c != kitten && c.getType() == VanillaRefs.CAT && c.isAlive() && !c.isBaby())) {
				double d = other.distanceToSqr(kitten);
				if (d < best) {
					best = d;
					nearest = other;
				}
			}
			if (nearest == null) return null;
			kitten.setAttached(MOTHER, nearest.getUUID());
			motherCache.put(kitten, nearest);
			return nearest;
		}
		Entity found = level.getEntity(id);
		if (found instanceof TamableAnimal mother && mother.getType() == VanillaRefs.CAT && mother.isAlive() && mother.distanceToSqr(kitten) <= FIND_RADIUS * FIND_RADIUS) {
			motherCache.put(kitten, mother);
			return mother;
		}
		return null;
	}

	/** Sits when she sits and curls up when she curls up, while it's near her. */
	private static final class CopyMotherGoal extends Goal {
		private final TamableAnimal kitten;
		private TamableAnimal mother;
		private boolean lying;

		CopyMotherGoal(TamableAnimal kitten) {
			this.kitten = kitten;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		private static boolean resting(TamableAnimal cat) {
			return cat.isInSittingPose() || isLying(cat);
		}

		@Override
		public boolean canUse() {
			if (!enabled() || !this.kitten.isBaby() || this.kitten.isOrderedToSit() || this.kitten.getTarget() != null
					|| (this.kitten.tickCount + this.kitten.getId()) % 20 != 0) {
				return false;
			}
			TamableAnimal m = motherOf(this.kitten);
			if (m == null || !resting(m) || m.distanceToSqr(this.kitten) > COPY_RADIUS * COPY_RADIUS) return false;
			this.mother = m;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return enabled() && this.kitten.isBaby() && this.mother != null && this.mother.isAlive() && resting(this.mother)
					&& this.kitten.getTarget() == null && this.mother.distanceToSqr(this.kitten) <= COPY_RADIUS * COPY_RADIUS * 2.0;
		}

		@Override
		public void start() {
			this.kitten.getNavigation().stop();
			this.lying = isLying(this.mother);
			if (this.lying) setLying(this.kitten, true);
			else this.kitten.setInSittingPose(true);
		}

		@Override
		public void tick() {
			this.kitten.getLookControl().setLookAt(this.mother, 10.0F, (float) this.kitten.getMaxHeadXRot());
			// She switched from sitting to lying or back: follow suit.
			boolean motherLying = isLying(this.mother);
			if (motherLying != this.lying) {
				this.lying = motherLying;
				setLying(this.kitten, motherLying);
				this.kitten.setInSittingPose(!motherLying);
			}
		}

		@Override
		public void stop() {
			setLying(this.kitten, false);
			if (!this.kitten.isOrderedToSit()) this.kitten.setInSittingPose(false);
			this.mother = null;
		}
	}

	/** Trots back when it strays more than 5 blocks from her, and joins her when she hunts. */
	private static final class FollowMotherGoal extends Goal {
		private final TamableAnimal kitten;
		private TamableAnimal mother;

		FollowMotherGoal(TamableAnimal kitten) {
			this.kitten = kitten;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (!enabled() || !this.kitten.isBaby() || this.kitten.isOrderedToSit() || this.kitten.isLeashed()
					|| (this.kitten.tickCount + this.kitten.getId()) % 20 != 0) {
				return false;
			}
			TamableAnimal m = motherOf(this.kitten);
			if (m == null) return false;
			joinHunt(m);
			if (this.kitten.getTarget() != null || m.distanceToSqr(this.kitten) <= TOO_FAR * TOO_FAR) return false;
			this.mother = m;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return enabled() && this.kitten.isBaby() && this.mother != null && this.mother.isAlive() && !this.kitten.isOrderedToSit()
					&& this.kitten.getTarget() == null && this.mother.distanceToSqr(this.kitten) > CLOSE_ENOUGH * CLOSE_ENOUGH;
		}

		@Override
		public void start() {
			this.kitten.getNavigation().moveTo(this.mother, 1.1);
		}

		@Override
		public void tick() {
			if (this.kitten.tickCount % 10 == 0) this.kitten.getNavigation().moveTo(this.mother, 1.1);
		}

		@Override
		public void stop() {
			this.kitten.getNavigation().stop();
			this.mother = null;
		}

		/** When she's chasing an animal nearby, the kitten chases it too. */
		private void joinHunt(TamableAnimal m) {
			LivingEntity prey = m.getTarget();
			if (prey == null || prey instanceof Player || !prey.isAlive() || this.kitten.getTarget() != null) return;
			if (prey.distanceToSqr(this.kitten) <= HUNT_RADIUS * HUNT_RADIUS) this.kitten.setTarget(prey);
		}
	}
}
