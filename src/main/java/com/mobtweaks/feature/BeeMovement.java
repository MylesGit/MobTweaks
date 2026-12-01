package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.mixin.BeeAccessor;
import com.mobtweaks.mixin.MobAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Bees, part 2 of 2: how bees physically move, and the goals that drive it. Foraging, flowers, honey,
 * size and event registration are in {@link BeeForaging}, which calls into this class.
 *
 * <ul>
 *   <li><b>Heavy when loaded:</b> a bee carrying nectar flies 20% slower, a little lower, with a deeper bob.</li>
 *   <li><b>Cruise height:</b> on trips longer than 10 blocks, bees hold 3-6 blocks above the ground (treetops
 *       count), then drop down near their destination. Skipped under a roof.</li>
 *   <li><b>Landing and resting:</b> an idle bee sometimes lands on a nearby flower or leaf block and sits for
 *       3-7 seconds.</li>
 *   <li><b>Orientation flights:</b> a bee that just grew up circles its hive in widening loops for 40 seconds
 *       before foraging.</li>
 *   <li><b>Guard bees:</b> when a player in survival comes within 5 blocks of a hive, one of its bees flies
 *       out to hover in their face and buzz, for up to 30 seconds or until they leave. Not if the hive is
 *       smoked by a campfire.</li>
 *   <li><b>Cold slows bees:</b> where it's cold enough to snow (vanilla's own check, so altitude counts),
 *       bees fly 25% slower and give up searching for nectar twice as soon, so trips are shorter.</li>
 * </ul>
 *
 * <p>Cost: a few arithmetic ops per bee tick plus one heightmap lookup for travelling bees; the guard check
 * runs once a second per bee, and the cold check every 5 seconds.
 */
public final class BeeMovement {
	private BeeMovement() {}

	private static final Identifier LOADED_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "bee_loaded");
	private static final Identifier COLD_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "bee_cold");
	private static final int ORIENTATION_TICKS = 800;
	private static final double GUARD_TRIGGER = 5.0;
	private static final double GUARD_RELEASE = 8.0;
	private static final int GUARD_MAX_TICKS = 600;
	private static final int GUARD_COOLDOWN = 200;

	private static final class State {
		boolean wasBaby;
		long orientUntil;
		boolean cold;
		/** Modifier states last applied (null = not yet checked), so attributes are only touched on a change. */
		Boolean appliedCold;
		Boolean appliedLoaded;
		Player guarding;
		long guardUntil;
	}

	private static final Map<Bee, State> states = new WeakHashMap<>();
	/** Hive -> its current guard, and when the hive may send another. */
	private static final Map<ServerLevel, Map<Long, Bee>> guards = new WeakHashMap<>();
	private static final Map<ServerLevel, Map<Long, Long>> guardCooldowns = new WeakHashMap<>();

	private static MobTweaksConfig.Bees cfg() {
		return MobTweaks.config().bees;
	}

	private static State state(Bee bee) {
		return states.computeIfAbsent(bee, b -> {
			State s = new State();
			s.wasBaby = b.isBaby();
			return s;
		});
	}

	/** Called once when a bee loads. */
	static void onLoad(Bee bee) {
		var goals = ((MobAccessor) bee).mobtweaks$getGoalSelector();
		goals.addGoal(2, new GuardGoal(bee));
		goals.addGoal(3, new OrientationGoal(bee));
		goals.addGoal(7, new RestGoal(bee));
	}

	static void serverAiStep(Bee bee, ServerLevel level) {
		State s = state(bee);
		long now = level.getGameTime();

		// Orientation flight after growing up.
		boolean baby = bee.isBaby();
		if (s.wasBaby && !baby && cfg().orientationFlights) s.orientUntil = now + ORIENTATION_TICKS;
		s.wasBaby = baby;

		// Cold.
		if ((bee.tickCount + bee.getId()) % 100 == 0) {
			s.cold = cfg().coldSlowsBees
					&& level.getBiome(bee.blockPosition()).value().coldEnoughToSnow(bee.blockPosition(), level.getSeaLevel());
		}
		if (s.appliedCold == null || s.appliedCold != s.cold) {
			setModifier(bee, COLD_ID, s.cold ? -0.25 : 0);
			s.appliedCold = s.cold;
		}
		if (s.cold && !bee.hasNectar() && !BeeForaging.isHeadingToPatch(bee)) {
			BeeAccessor acc = (BeeAccessor) bee;
			acc.mobtweaks$setTicksWithoutNectar(acc.mobtweaks$getTicksWithoutNectar() + 1); // tires twice as fast
		}

		// Heavy when loaded.
		boolean loaded = cfg().heavyWhenLoaded && bee.hasNectar();
		if (s.appliedLoaded == null || s.appliedLoaded != loaded) {
			setModifier(bee, LOADED_ID, loaded ? -0.2 : 0);
			s.appliedLoaded = loaded;
		}
		if (loaded && !bee.onGround()) {
			Vec3 v = bee.getDeltaMovement();
			double bob = Math.cos((bee.tickCount + bee.getId() * 3) * 0.3) * 0.015;
			bee.setDeltaMovement(v.x, v.y + bob - 0.004, v.z);
		}

		if (cfg().cruiseHeight) cruise(bee, level);
		if (cfg().guardBees && (bee.tickCount + bee.getId()) % 20 == 0) maybeBecomeGuard(bee, level, s, now);
	}

	private static void setModifier(Bee bee, Identifier id, double amount) {
		AttributeInstance speed = bee.getAttribute(Attributes.FLYING_SPEED);
		if (speed == null) return;
		boolean has = speed.hasModifier(id);
		if (amount == 0) {
			if (has) speed.removeModifier(id);
		} else if (!has) {
			speed.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	// ---------------------------------------------------------------- cruise height

	private static void cruise(Bee bee, ServerLevel level) {
		if (bee.onGround() || bee.getTarget() != null || !bee.getNavigation().isInProgress()) return;
		BlockPos dest = bee.getNavigation().getTargetPos();
		if (dest == null) return;
		double dx = dest.getX() + 0.5 - bee.getX();
		double dz = dest.getZ() + 0.5 - bee.getZ();
		if (dx * dx + dz * dz < 100) return; // close: let it come down to the flower or hive

		int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bee.getBlockX(), bee.getBlockZ());
		double above = bee.getY() - ground;
		if (above < -2) return; // under a roof or in a cave
		Vec3 v = bee.getDeltaMovement();
		if (above < 3) {
			bee.setDeltaMovement(v.x, v.y + 0.025, v.z);
		} else if (above > 6) {
			bee.setDeltaMovement(v.x, v.y - 0.02, v.z);
		}
	}

	// ---------------------------------------------------------------- guard bees

	private static void maybeBecomeGuard(Bee bee, ServerLevel level, State s, long now) {
		if (s.guarding != null || !bee.hasHive() || bee.hasNectar() || bee.isBaby() || bee.getTarget() != null) return;
		BlockPos hive = bee.getHivePos();
		if (!hive.closerToCenterThan(bee.position(), 12.0)) return;

		Map<Long, Bee> hiveGuards = guards.computeIfAbsent(level, l -> new HashMap<>());
		Bee current = hiveGuards.get(hive.asLong());
		if (current != null && current.isAlive() && state(current).guarding != null) return;
		Long cooldown = guardCooldowns.computeIfAbsent(level, l -> new HashMap<>()).get(hive.asLong());
		if (cooldown != null && now < cooldown) return;
		if (CampfireBlock.isSmokeyPos(level, hive)) return; // smoked hives stay calm

		Player player = level.getNearestPlayer(hive.getX() + 0.5, hive.getY() + 0.5, hive.getZ() + 0.5, GUARD_TRIGGER,
				e -> e instanceof Player p && !p.isCreative() && !p.isSpectator());
		if (player == null) return;

		s.guarding = player;
		s.guardUntil = now + GUARD_MAX_TICKS;
		hiveGuards.put(hive.asLong(), bee);
	}

	private static final class GuardGoal extends Goal {
		private final Bee bee;
		private int buzz;

		GuardGoal(Bee bee) {
			this.bee = bee;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private boolean valid() {
			State s = state(this.bee);
			Player p = s.guarding;
			return cfg().guardBees && p != null && p.isAlive() && !p.isCreative() && !p.isSpectator()
					&& this.bee.hasHive() && this.bee.getTarget() == null
					&& this.bee.level().getGameTime() < s.guardUntil
					&& this.bee.getHivePos().closerToCenterThan(p.position(), GUARD_RELEASE);
		}

		@Override
		public boolean canUse() {
			if (valid()) return true;
			if (state(this.bee).guarding != null) release();
			return false;
		}

		@Override
		public boolean canContinueToUse() {
			return valid();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Player p = state(this.bee).guarding;
			if (p == null) return;
			Vec3 look = p.getLookAngle();
			double x = p.getX() + look.x * 1.6;
			double z = p.getZ() + look.z * 1.6;
			this.bee.getMoveControl().setWantedPosition(x, p.getEyeY() - 0.2, z, 1.0);
			if (this.buzz-- <= 0) {
				this.buzz = 30;
				this.bee.level().playSound(null, this.bee.getX(), this.bee.getY(), this.bee.getZ(),
						SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.NEUTRAL, 0.8f, 1.1f);
			}
		}

		@Override
		public void stop() {
			release();
		}

		private void release() {
			State s = state(this.bee);
			s.guarding = null;
			if (this.bee.level() instanceof ServerLevel level && this.bee.hasHive()) {
				long hive = this.bee.getHivePos().asLong();
				Map<Long, Bee> hiveGuards = guards.get(level);
				if (hiveGuards != null && hiveGuards.get(hive) == this.bee) hiveGuards.remove(hive);
				guardCooldowns.computeIfAbsent(level, l -> new HashMap<>()).put(hive, level.getGameTime() + GUARD_COOLDOWN);
			}
		}
	}

	// ---------------------------------------------------------------- orientation flights

	private static final class OrientationGoal extends Goal {
		private final Bee bee;

		OrientationGoal(Bee bee) {
			this.bee = bee;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return cfg().orientationFlights && this.bee.level().getGameTime() < state(this.bee).orientUntil
					&& this.bee.hasHive() && !this.bee.hasNectar() && this.bee.getTarget() == null
					&& !this.bee.level().isRaining() && !this.bee.level().isDarkOutside();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			long now = this.bee.level().getGameTime();
			double progress = 1.0 - (state(this.bee).orientUntil - now) / (double) ORIENTATION_TICKS;
			double radius = 2.0 + 6.0 * Math.max(0, Math.min(1, progress));
			double angle = now * 0.07 + this.bee.getId();
			BlockPos hive = this.bee.getHivePos();
			this.bee.getMoveControl().setWantedPosition(
					hive.getX() + 0.5 + Math.cos(angle) * radius,
					hive.getY() + 2.0 + Math.sin(angle * 0.5) * 0.8,
					hive.getZ() + 0.5 + Math.sin(angle) * radius,
					0.8);
		}
	}

	// ---------------------------------------------------------------- landing and resting

	private static final class RestGoal extends Goal {
		private final Bee bee;
		private Vec3 spot;
		private int travel;
		private int restLeft;
		private boolean resting;

		RestGoal(Bee bee) {
			this.bee = bee;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (!cfg().landAndRest || this.bee.hasNectar() || this.bee.getTarget() != null) return false;
			if (BeeForaging.isHeadingToPatch(this.bee) || this.bee.getRandom().nextInt(400) != 0) return false;
			this.spot = findSpot();
			return this.spot != null;
		}

		private Vec3 findSpot() {
			BlockPos base = this.bee.blockPosition();
			for (int i = 0; i < 8; i++) {
				BlockPos pos = base.offset(this.bee.getRandom().nextInt(9) - 4, this.bee.getRandom().nextInt(5) - 2,
						this.bee.getRandom().nextInt(9) - 4);
				BlockState state = this.bee.level().getBlockState(pos);
				if (state.is(BlockTags.FLOWERS)) {
					return new Vec3(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
				}
				if (state.is(BlockTags.LEAVES) && this.bee.level().getBlockState(pos.above()).isAir()) {
					return new Vec3(pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5);
				}
			}
			return null;
		}

		@Override
		public void start() {
			this.travel = 0;
			this.resting = false;
			this.restLeft = 60 + this.bee.getRandom().nextInt(81);
			this.bee.getNavigation().moveTo(this.spot.x, this.spot.y, this.spot.z, 1.0);
		}

		@Override
		public boolean canContinueToUse() {
			return cfg().landAndRest && this.spot != null && !this.bee.hasNectar() && this.bee.getTarget() == null
					&& this.restLeft > 0 && this.travel < 160;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (this.resting) {
				// Settle onto the block (bees have no gravity) and sit still.
				this.bee.getNavigation().stop();
				Vec3 v = this.bee.getDeltaMovement();
				this.bee.setDeltaMovement(0, this.bee.onGround() ? 0 : Math.min(v.y, 0) - 0.04, 0);
				this.restLeft--;
				return;
			}
			this.travel++;
			if (this.bee.position().distanceToSqr(this.spot) < 0.5) {
				this.resting = true;
			} else if (this.bee.getNavigation().isDone()) {
				this.bee.getMoveControl().setWantedPosition(this.spot.x, this.spot.y, this.spot.z, 0.8);
			}
		}

		@Override
		public void stop() {
			this.spot = null;
			this.bee.getNavigation().stop();
		}
	}
}
