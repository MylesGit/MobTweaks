package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import com.mobtweaks.mixin.PhantomAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Smarter phantoms. Replaces vanilla's attack-strategy and swoop goals with one flock-aware attack goal.
 *
 * <ul>
 *   <li><b>Smarter swoops:</b> a phantom only dives when it can see its target, and calls the dive off if
 *       its view is blocked for a quarter of a second or it hits a wall. While circling, it looks ahead and
 *       climbs or turns away from terrain (End islands, hills, trees) instead of flying into it.</li>
 *   <li><b>Flocks:</b> phantoms hunting the same player circle together and take turns: one dives at a time,
 *       or two in a flock of four or more, at least 1.5 seconds apart. The others keep circling.</li>
 *   <li><b>Hunting gliders:</b> phantoms within 64 blocks switch to a player flying with an elytra, chase
 *       them at their speed, lead their flight path, and dive from above.</li>
 *   <li><b>Keeping pace:</b> the faster the target moves (sprinting, riding, boating, flying), the faster
 *       phantoms chase it, matching its speed plus 15% (up to 3 blocks a tick), aiming where it's heading
 *       ({@code phantoms.matchSpeed}). The target's speed is measured from its position each tick.</li>
 *   <li><b>Shield counters:</b> blocking a swoop with a shield (facing the phantom) staggers it for 2 seconds:
 *       it reels back and sinks, giving you a window to hit back.</li>
 *   <li><b>Light keeps them away:</b> a phantom won't dive at a player standing in block light of
 *       {@code phantoms.safeLightLevel} or more (default 10: within about 4 blocks of a torch, 5 of a lantern),
 *       measured at the feet or head, whichever is brighter. It breaks off a dive if its target steps into the
 *       light, and circles and screeches instead ({@code phantoms.avoidLight}).</li>
 *   <li>Kept from vanilla: phantoms won't dive when a cat is within 16 blocks, and they circle their anchor
 *       when they have no target.</li>
 * </ul>
 *
 * <p>Applied as phantoms load, when {@code phantoms.smarterAI} is on. If this Minecraft version renamed the
 * vanilla goals, phantoms keep vanilla behaviour and a warning is logged once.
 *
 * <p>Cost: per phantom with a target, a little vector maths each tick, a short look-ahead raycast every
 * 5 ticks while circling, and a line-of-sight check while diving. The glider scan runs every half second.
 */
public final class PhantomAI {
	private PhantomAI() {}

	private static final String STRATEGY_GOAL = "PhantomAttackStrategyGoal";
	private static final String SWEEP_GOAL = "PhantomSweepAttackGoal";
	private static final AtomicBoolean warned = new AtomicBoolean();

	private static final int DIVE_SPACING = 30;
	private static final int STAGGER_TICKS = 40;
	private static final double GLIDER_RANGE = 64.0;
	/** Target speed (blocks per tick) above which phantoms lead and keep pace: sprinting is about 0.28. */
	private static final double FAST_TARGET = 0.25;
	/** Fastest a phantom will go to keep pace (blocks per tick); a rocket-boosted elytra is around 1.7-3. */
	private static final double MAX_PACE = 3.0;

	private static final Map<Mob, Boolean> equipped = new WeakHashMap<>();
	private static final Map<LivingEntity, Flock> flocks = new WeakHashMap<>();

	private static MobTweaksConfig.Phantoms cfg() {
		return MobTweaks.config().phantoms;
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() != VanillaRefs.PHANTOM || !(entity instanceof Mob phantom)) return;
			if (!cfg().smarterAI || equipped.containsKey(phantom)) return;

			var goals = ((MobAccessor) phantom).mobtweaks$getGoalSelector();
			boolean hasStrategy = false, hasSweep = false;
			for (WrappedGoal wrapped : goals.getAvailableGoals()) {
				String name = wrapped.getGoal().getClass().getSimpleName();
				if (name.equals(STRATEGY_GOAL)) hasStrategy = true;
				if (name.equals(SWEEP_GOAL)) hasSweep = true;
			}
			if (!hasStrategy || !hasSweep) {
				if (warned.compareAndSet(false, true)) {
					MobTweaks.LOGGER.warn("Smarter phantoms: vanilla goals '{}' / '{}' not found; this Minecraft version "
							+ "may have renamed them, so phantoms keep vanilla behavior", STRATEGY_GOAL, SWEEP_GOAL);
				}
				return;
			}

			equipped.put(phantom, Boolean.TRUE);
			goals.removeAllGoals(goal -> {
				String name = goal.getClass().getSimpleName();
				return name.equals(STRATEGY_GOAL) || name.equals(SWEEP_GOAL);
			});
			goals.addGoal(1, new FlockAttackGoal(phantom));
			((MobAccessor) phantom).mobtweaks$getTargetSelector().addGoal(0, new HuntGlidersGoal(phantom));
		});
	}

	// ---------------------------------------------------------------- flocks

	/** The phantoms hunting one target, and which of them are diving. */
	private static final class Flock {
		final Set<Mob> members = new HashSet<>();
		final Set<Mob> divers = new HashSet<>();
		long lastDiveStart = Long.MIN_VALUE / 2;

		boolean tryDive(Mob phantom, long now) {
			members.removeIf(m -> !m.isAlive());
			divers.removeIf(m -> !m.isAlive());
			int maxDivers = members.size() >= 4 ? 2 : 1;
			if (divers.size() >= maxDivers || now - lastDiveStart < DIVE_SPACING) return false;
			divers.add(phantom);
			lastDiveStart = now;
			return true;
		}
	}

	private static Flock flockFor(LivingEntity target) {
		return flocks.computeIfAbsent(target, t -> new Flock());
	}

	// ---------------------------------------------------------------- attack goal

	private enum Phase { CIRCLE, SWOOP, RECOVER, STAGGER }

	private static final class FlockAttackGoal extends Goal {
		private final Mob phantom;
		private LivingEntity target;
		private Flock flock;
		private Phase phase = Phase.CIRCLE;
		private int phaseTicks;
		private int losLost;
		private long nextDiveAt;
		private double angle;
		private double radius;
		private double height;
		private int direction;
		private Vec3 recoverPoint;
		private long nextScreech;
		/** The target's real speed, measured from its position each tick (smoothed), since the server's
		 *  velocity value for players is unreliable: their movement is mostly computed on the client. */
		private Vec3 lastTargetPos;
		private Vec3 targetVelocity = Vec3.ZERO;

		FlockAttackGoal(Mob phantom) {
			this.phantom = phantom;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private PhantomAccessor acc() {
			return (PhantomAccessor) this.phantom;
		}

		private boolean validTarget(LivingEntity t) {
			return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()))
					&& t.level() == this.phantom.level();
		}

		@Override
		public boolean canUse() {
			return validTarget(this.phantom.getTarget());
		}

		@Override
		public boolean canContinueToUse() {
			return validTarget(this.phantom.getTarget());
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.target = this.phantom.getTarget();
			this.flock = flockFor(this.target);
			this.flock.members.add(this.phantom);
			this.phase = Phase.CIRCLE;
			this.phaseTicks = 0;
			this.angle = this.phantom.getRandom().nextDouble() * Math.PI * 2;
			this.radius = 8 + this.phantom.getRandom().nextInt(5);
			this.height = 9 + this.phantom.getRandom().nextInt(5);
			this.direction = this.phantom.getRandom().nextBoolean() ? 1 : -1;
			this.nextDiveAt = this.phantom.level().getGameTime() + 40 + this.phantom.getRandom().nextInt(60);
			this.lastTargetPos = null;
			this.targetVelocity = Vec3.ZERO;
		}

		@Override
		public void stop() {
			if (this.flock != null) {
				this.flock.members.remove(this.phantom);
				this.flock.divers.remove(this.phantom);
			}
			this.flock = null;
			this.target = null;
			this.phase = Phase.CIRCLE;
		}

		@Override
		public void tick() {
			// The target can be cleared or become invalid mid-tick (e.g. the player switched to creative, or the
			// phantom went to perch): do nothing this tick; the goal selector stops the goal right after.
			LivingEntity current = this.phantom.getTarget();
			if (!validTarget(current)) return;
			// The target can change (e.g. to a glider) while the goal keeps running.
			if (current != this.target) {
				stop();
				start();
			}
			if (!(this.phantom.level() instanceof ServerLevel level)) return;
			long now = level.getGameTime();
			this.phaseTicks++;
			trackTargetSpeed();
			switch (this.phase) {
				case CIRCLE -> circle(level, now);
				case SWOOP -> swoop(level, now);
				case RECOVER -> recover();
				case STAGGER -> stagger();
			}
		}

		private boolean chasingGlider() {
			return cfg().huntGliders && this.target.isFallFlying();
		}

		private void trackTargetSpeed() {
			Vec3 pos = this.target.position();
			if (this.lastTargetPos != null) {
				Vec3 step = pos.subtract(this.lastTargetPos);
				if (step.lengthSqr() < 25) { // ignore teleports
					this.targetVelocity = this.targetVelocity.scale(0.7).add(step.scale(0.3));
				}
			}
			this.lastTargetPos = pos;
		}

		/** The target is moving fast (sprinting or faster: riding, boating, flying), so lead it and keep pace. */
		private boolean pursuing() {
			return chasingGlider() || (cfg().matchSpeed && this.targetVelocity.length() > FAST_TARGET);
		}

		private void circle(ServerLevel level, long now) {
			boolean glider = chasingGlider();
			boolean pursuing = pursuing();
			Vec3 center = this.target.position();
			if (pursuing) center = center.add(this.targetVelocity.scale(10)); // circle where it's heading
			this.angle += (glider ? 0.08 : 0.05) * this.direction;
			double h = glider ? 6 : this.height;
			Vec3 point = clearOf(level, center.add(Math.cos(this.angle) * this.radius, h, Math.sin(this.angle) * this.radius));

			// Look ahead and steer away from terrain.
			if (this.phaseTicks % 5 == 0 && blockedAhead(level)) {
				this.angle += 0.6 * this.direction;
				this.height = Math.min(this.height + 2, 20);
				point = point.add(0, 4, 0);
			}
			acc().mobtweaks$setMoveTargetPoint(point);
			if (pursuing) keepPace(point);

			if (now < this.nextDiveAt) return;
			if (litUp(level)) { // light keeps them off: circle and screech instead
				this.nextDiveAt = now + 20;
				if (now >= this.nextScreech) {
					this.nextScreech = now + 40 + this.phantom.getRandom().nextInt(40);
					level.playSound(null, this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(),
							SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 2.0f, 0.8f + this.phantom.getRandom().nextFloat() * 0.2f);
				}
				return;
			}
			if (catNearby()) { // vanilla: phantoms are scared of cats
				this.nextDiveAt = now + 40;
				return;
			}
			if (!this.phantom.hasLineOfSight(this.target)) { // reposition and try again shortly
				this.nextDiveAt = now + 20;
				this.angle += 0.8 * this.direction;
				return;
			}
			if (this.flock.tryDive(this.phantom, now)) {
				setPhase(Phase.SWOOP);
				this.losLost = 0;
				level.playSound(null, this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(),
						SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 10.0f, 0.95f + this.phantom.getRandom().nextFloat() * 0.1f);
			} else {
				this.nextDiveAt = now + 10;
			}
		}

		private void swoop(ServerLevel level, long now) {
			boolean pursuing = pursuing();
			Vec3 aim = this.target.position().add(0, this.target.getBbHeight() * 0.5, 0);
			if (pursuing) { // aim where the target will be
				double lead = Math.min(this.phantom.distanceTo(this.target) / 1.5, 10);
				aim = aim.add(this.targetVelocity.scale(lead));
			}
			acc().mobtweaks$setMoveTargetPoint(aim);
			if (pursuing) keepPace(aim);

			if (!this.phantom.hasLineOfSight(this.target)) {
				if (++this.losLost > 5) { endDive(now); return; }
			} else {
				this.losLost = 0;
			}
			if (this.phaseTicks % 5 == 0 && litUp(level)) { // target stepped into the light
				endDive(now);
				return;
			}
			// Hitting a wall, being hit (as in vanilla), or taking too long ends the dive.
			if (this.phantom.horizontalCollision || this.phantom.hurtTime > 0 || this.phaseTicks > 100) {
				endDive(now);
				return;
			}

			if (this.phantom.getBoundingBox().inflate(0.2).intersects(this.target.getBoundingBox())) {
				boolean blocked = cfg().shieldStagger && this.target.isBlocking() && facing(this.target, this.phantom);
				this.phantom.doHurtTarget(level, this.target);
				if (blocked) {
					startStagger(level);
				} else {
					level.playSound(null, this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(),
							SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 1.0f, 1.0f);
					endDive(now);
				}
			}
		}

		private void recover() {
			acc().mobtweaks$setMoveTargetPoint(this.recoverPoint);
			if (this.phaseTicks > 30 || this.phantom.position().distanceToSqr(this.recoverPoint) < 4) {
				setPhase(Phase.CIRCLE);
			}
		}

		private void stagger() {
			// Reel and sink; the move target sits just below the phantom so it doesn't fly off.
			acc().mobtweaks$setMoveTargetPoint(this.phantom.position().add(0, -1, 0));
			Vec3 v = this.phantom.getDeltaMovement();
			this.phantom.setDeltaMovement(v.x * 0.6, v.y * 0.6 - 0.04, v.z * 0.6);
			if (this.phaseTicks % 5 == 0 && this.phantom.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.SMOKE, this.phantom.getX(), this.phantom.getY() + 0.3, this.phantom.getZ(),
						3, 0.3, 0.1, 0.3, 0.01);
			}
			if (this.phaseTicks > STAGGER_TICKS) {
				setRecoverPoint();
				setPhase(Phase.RECOVER);
			}
		}

		private void startStagger(ServerLevel level) {
			this.flock.divers.remove(this.phantom);
			this.nextDiveAt = level.getGameTime() + (6 + this.phantom.getRandom().nextInt(4)) * 20L;
			Vec3 away = this.phantom.position().subtract(this.target.position());
			Vec3 flat = new Vec3(away.x, 0, away.z);
			if (flat.lengthSqr() > 1.0e-4) flat = flat.normalize().scale(0.6);
			this.phantom.setDeltaMovement(flat.x, 0.1, flat.z);
			level.playSound(null, this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(),
					SoundEvents.PHANTOM_HURT, SoundSource.HOSTILE, 1.0f, 0.6f);
			setPhase(Phase.STAGGER);
		}

		private void endDive(long now) {
			this.flock.divers.remove(this.phantom);
			this.nextDiveAt = now + (6 + this.phantom.getRandom().nextInt(4)) * 20L;
			setRecoverPoint();
			setPhase(Phase.RECOVER);
		}

		private void setRecoverPoint() {
			Vec3 away = this.phantom.position().subtract(this.target.position());
			Vec3 flat = new Vec3(away.x, 0, away.z);
			flat = flat.lengthSqr() > 1.0e-4 ? flat.normalize().scale(8) : new Vec3(8, 0, 0);
			this.recoverPoint = clearOf((ServerLevel) this.phantom.level(), this.phantom.position().add(flat.x, 8, flat.z));
		}

		private void setPhase(Phase phase) {
			this.phase = phase;
			this.phaseTicks = 0;
		}

		/** Raises a point until it isn't inside a block (up to 16 blocks). */
		private Vec3 clearOf(ServerLevel level, Vec3 point) {
			for (int i = 0; i < 8; i++) {
				if (level.getBlockState(BlockPos.containing(point)).isAir()) return point;
				point = point.add(0, 2, 0);
			}
			return point;
		}

		private boolean blockedAhead(ServerLevel level) {
			Vec3 v = this.phantom.getDeltaMovement();
			if (v.lengthSqr() < 1.0e-4) return false;
			Vec3 from = this.phantom.position();
			Vec3 to = from.add(v.normalize().scale(5));
			return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.phantom))
					.getType() != HitResult.Type.MISS;
		}

		/** Speeds the phantom up to a little faster than its target, however fast that is (capped). */
		private void keepPace(Vec3 point) {
			Vec3 to = point.subtract(this.phantom.position());
			if (to.lengthSqr() < 1.0e-4) return;
			Vec3 v = this.phantom.getDeltaMovement();
			double want = Math.min(this.targetVelocity.length() * 1.15, MAX_PACE);
			double have = v.length();
			if (have < want) {
				this.phantom.setDeltaMovement(v.add(to.normalize().scale(Math.min(0.15, want - have))));
			}
		}

		/** Block light (not sky light) at the target's feet or head, whichever is brighter, is at the safe level. */
		private boolean litUp(ServerLevel level) {
			if (!cfg().avoidLight) return false;
			BlockPos feet = this.target.blockPosition();
			int light = Math.max(level.getBrightness(LightLayer.BLOCK, feet), level.getBrightness(LightLayer.BLOCK, feet.above()));
			return light >= cfg().safeLightLevel;
		}

		private boolean catNearby() {
			return !this.phantom.level().getEntitiesOfClass(LivingEntity.class, this.phantom.getBoundingBox().inflate(16.0),
					e -> e.getType() == VanillaRefs.CAT && e.isAlive()).isEmpty();
		}
	}

	/** True if {@code defender} is facing {@code attacker} (within 90 degrees either side). */
	private static boolean facing(LivingEntity defender, LivingEntity attacker) {
		Vec3 look = defender.getViewVector(1.0f);
		Vec3 to = attacker.position().subtract(defender.position());
		return new Vec3(look.x, 0, look.z).dot(new Vec3(to.x, 0, to.z)) > 0;
	}

	// ---------------------------------------------------------------- glider targeting

	private static final class HuntGlidersGoal extends Goal {
		private final Mob phantom;
		private Player glider;
		private int scan;

		HuntGlidersGoal(Mob phantom) {
			this.phantom = phantom;
			this.setFlags(EnumSet.of(Goal.Flag.TARGET));
		}

		private static boolean isGlider(Player p) {
			return p.isAlive() && p.isFallFlying() && !p.isCreative() && !p.isSpectator();
		}

		@Override
		public boolean canUse() {
			if (!cfg().huntGliders || --this.scan > 0) return false;
			this.scan = 10;
			LivingEntity current = this.phantom.getTarget();
			if (current instanceof Player p && isGlider(p)) return false; // already on one
			Player p = this.phantom.level().getNearestPlayer(this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(),
					GLIDER_RANGE, e -> e instanceof Player pl && isGlider(pl));
			if (p == null) return false;
			this.glider = p;
			return true;
		}

		@Override
		public void start() {
			this.phantom.setTarget(this.glider);
		}

		@Override
		public boolean canContinueToUse() {
			return cfg().huntGliders && this.glider != null && isGlider(this.glider)
					&& this.phantom.getTarget() == this.glider
					&& this.phantom.distanceToSqr(this.glider) < GLIDER_RANGE * GLIDER_RANGE * 2.25;
		}

		@Override
		public void stop() {
			this.glider = null;
		}
	}
}
