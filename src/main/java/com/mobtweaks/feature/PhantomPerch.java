package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import com.mobtweaks.mixin.PhantomAccessor;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Phantoms perch under cliffs by day.
 *
 * <ul>
 *   <li><b>Finding a perch:</b> when day breaks (or the sun sets it alight), a phantom gives up its target and
 *       looks within 48 blocks: it scans columns of terrain from the surface down for the first solid ceiling
 *       (not leaves) with room under it and open sky up to 8 blocks to the side: cliff overhangs, cave mouths,
 *       the undersides of floating islands. A phantom that was just woken or hit keeps fighting for 10 seconds
 *       first, and one hit on its way to a perch turns to fight.</li>
 *   <li><b>Getting there:</b> vanilla phantom steering can't make tight moves, so the perch flight steers
 *       directly: it cruises 3 blocks above the terrain to a point over the overhang's open side (climbing first
 *       if something's in the way), spirals gently down beside the cliff (about 2 blocks a second; or, where there
 *       isn't room, descends slowly at an angle), then glides in under the ceiling. If it stops making progress for 2 seconds it climbs higher, or on the final legs gives up on
 *       that perch for the day and picks another. If other phantoms
 *       are already perched nearby it searches around them, so flocks roost together. It flies to the open
 *       side first, then in under the overhang.</li>
 *   <li><b>Perched:</b> it hangs upside down under the ceiling with folded wings (client side: see
 *       {@code LivingEntityRendererMixin} and {@code PhantomModelMixin}), doesn't burn, and ignores players.</li>
 *   <li><b>Waking:</b> hitting a perched phantom, or coming within 4 blocks without sneaking, wakes it and every
 *       perched phantom within 12 blocks, and they all go after that player for 10 seconds, burning in the sun
 *       if it's day. Only real hits count (from a player or mob, via the damage event), never fire or sunlight,
 *       so a phantom still smouldering when it arrives stays put.
 *       If the overhang is broken and the sun reaches it, it moves to a new perch.</li>
 *   <li><b>Sun kills count:</b> if a player hit a phantom and the sun or fire finishes it off within 30 seconds,
 *       the player gets the kill (membrane and XP). Vanilla only credits hits from the last 5 seconds, which a
 *       woken phantom usually outlasts.</li>
 *   <li><b>Nightfall:</b> perched phantoms drop off and hunt, circling near their roost.</li>
 *   <li><b>Cap:</b> at most 8 phantoms perch within 48 blocks of each other. Extras, and phantoms that find no
 *       perch, burn at sunrise as in vanilla.</li>
 * </ul>
 *
 * <p>The "perched" flag is a Fabric data attachment: saved with the phantom and synced to clients, which use
 * it to draw the phantom upside down.
 *
 * <p>Cost: one perch search (96 terrain columns, scanned top-down until the first ceiling) per phantom at dawn.
 * If two searches in a row find nothing, it stops looking for the day. Perched phantoms only check for nightfall and nearby players once a second.
 */
public final class PhantomPerch {
	private PhantomPerch() {}

	/** True while a phantom hangs from its perch. Persistent, and synced to all clients for rendering. */
	public static final AttachmentType<Boolean> PERCHED = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "perched"),
			builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	private static final int SEARCH_RADIUS = 48;
	/** Columns sampled per search. Each is scanned top-down for the first ceiling with room under it. */
	private static final int COLUMNS = 96;
	private static final int COLUMN_DEPTH = 48;
	private static final int OPEN_SIDE_REACH = 8;
	/** A phantom you just woke or hit keeps attacking this long before heading for shelter again. */
	private static final int WOKEN_TICKS = 200;
	private static final int ROOST_RADIUS = 48;
	private static final int ROOST_CAP = 8;
	private static final double WAKE_DISTANCE = 4.0;
	private static final double WAKE_SPREAD = 12.0;
	private static final int SEEK_TIMEOUT = 600;
	/** Blocks per tick while flying to a perch, and on the final glide under the overhang. */
	private static final double CRUISE_SPEED = 0.45;
	private static final double GLIDE_SPEED = 0.25;
	/** Ticks without getting closer before it climbs higher (cruising) or gives up on the perch (final legs). */
	private static final int STUCK_TICKS = 40;
	/** After this many searches in a row find nothing, a phantom stops looking for the day (and burns, as in vanilla). */
	private static final int MAX_FAILED_SEARCHES = 2;
	/** Descent rate (blocks per tick) while spiralling down, and the most a slow straight descent may drop per tick. */
	private static final double SPIRAL_DROP = 0.1;
	private static final double SLOW_DROP = 0.12;
	/** Speed along the spiral, in blocks per tick. */
	private static final double SPIRAL_SPEED = 0.3;

	private static final Map<Mob, Boolean> equipped = new WeakHashMap<>();
	/** Game time until which a phantom stays awake and keeps fighting. */
	private static final Map<Mob, Long> wokenUntil = new WeakHashMap<>();
	/** The last player to hit each phantom, and when: used to credit them if the sun finishes it off. */
	private static final Map<Mob, PlayerHit> lastPlayerHit = new WeakHashMap<>();
	/** How long after a player's hit a death by sun or fire still counts as their kill (vanilla: 5 seconds). */
	private static final int SUN_KILL_CREDIT = 600;

	private record PlayerHit(java.util.UUID player, long time) {}

	private static boolean isAwake(Mob phantom, long now) {
		Long until = wokenUntil.get(phantom);
		return until != null && now < until;
	}

	public static boolean isPerched(Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(PERCHED));
	}

	/**
	 * Wakes {@code phantom} and every phantom perched within 12 blocks of it. They stay awake and fight for
	 * 10 seconds, going after {@code player} if there is one, before heading for shelter again.
	 */
	private static void wakeRoost(ServerLevel level, Mob phantom, Player player) {
		long until = level.getGameTime() + WOKEN_TICKS;
		List<Mob> roost = new ArrayList<>(level.getEntitiesOfClass(Mob.class, phantom.getBoundingBox().inflate(WAKE_SPREAD),
				e -> e.getType() == VanillaRefs.PHANTOM && isPerched(e)));
		if (!roost.contains(phantom)) roost.add(phantom);
		for (Mob other : roost) {
			wokenUntil.put(other, until);
			if (isPerched(other)) {
				other.removeAttached(PERCHED);
				((PhantomAccessor) other).mobtweaks$setAnchorPoint(other.blockPosition().above(12));
			}
			if (player != null) other.setTarget(player);
		}
	}

	public static void register() {
		// Only real hits count (from a player or mob), never fire, sunlight or falls. A hit perched phantom wakes
		// its roost; one hit on its way to a perch turns to fight.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (entity.getType() != VanillaRefs.PHANTOM || !(entity instanceof Mob phantom)) return;
			if (!(source.getEntity() instanceof LivingEntity attacker) || !(phantom.level() instanceof ServerLevel level)) return;
			if (attacker instanceof Player p) lastPlayerHit.put(phantom, new PlayerHit(p.getUUID(), level.getGameTime()));
			wakeRoost(level, phantom, attacker instanceof Player p ? p : null);
		});

		// A phantom you hit and woke usually burns for longer than vanilla's 5-second kill credit lasts, so you'd
		// get nothing. If the sun or fire kills it within 30 seconds of your last hit, the kill (membrane, XP)
		// is still yours. Runs on fatal damage, before loot is rolled.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity.getType() != VanillaRefs.PHANTOM || !(entity instanceof Mob phantom)) return true;
			if (!source.is(DamageTypeTags.IS_FIRE) || !(phantom.level() instanceof ServerLevel level)) return true;
			PlayerHit hit = lastPlayerHit.get(phantom);
			if (hit != null && level.getGameTime() - hit.time() <= SUN_KILL_CREDIT) {
				phantom.setLastHurtByPlayer(hit.player(), 100);
			}
			return true;
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() != VanillaRefs.PHANTOM || !(entity instanceof Mob phantom) || equipped.containsKey(phantom)) return;
			equipped.put(phantom, Boolean.TRUE);
			((MobAccessor) phantom).mobtweaks$getGoalSelector().addGoal(0, new PerchGoal(phantom));
		});
	}

	/**
	 * The route to a perch: cruise above the terrain to a point straight over the overhang's open side, drop
	 * down that open-sky column, then glide sideways in under the ceiling, then hang.
	 */
	private enum Stage { CRUISE, DESCEND, TO_PERCH, PERCHED }

	private static final class PerchGoal extends Goal {
		private final Mob phantom;
		private Stage stage;
		private Vec3 opening;
		private Vec3 perch;
		private int seekTicks;
		private long nextSearch;
		private Vec3 aboveOpening;
		private double lastDistance;
		private int stuckTicks;
		private boolean blockedAhead;
		/** Spiral descent beside the overhang: centre (on the open side), radius, current angle and height. */
		private boolean spiral;
		private Vec3 spiralCenter;
		private double spiralRadius;
		private double spiralAngle;
		private double spiralY;
		private boolean spiralDone;
		/** Searches in a row that found nothing; after {@link #MAX_FAILED_SEARCHES} it stops looking for the day. */
		private int failedSearches;
		/** Perches this phantom failed to reach today; skipped by the search. */
		private final java.util.Set<Long> badPerches = new java.util.HashSet<>();

		PerchGoal(Mob phantom) {
			this.phantom = phantom;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		private boolean enabled() {
			return MobTweaks.config().phantoms.perchByDay;
		}

		/** Daytime, or the sun has already set it alight. */
		private boolean needsShelter(ServerLevel level) {
			return !level.isDarkOutside() || (this.phantom.isOnFire() && !level.isRaining());
		}

		@Override
		public boolean canUse() {
			if (!(this.phantom.level() instanceof ServerLevel level) || !enabled()) {
				if (isPerched(this.phantom)) this.phantom.removeAttached(PERCHED);
				return false;
			}
			if (isPerched(this.phantom)) { // e.g. loaded from a save while perched
				this.stage = Stage.PERCHED;
				this.perch = this.phantom.position();
				return true;
			}
			// At daybreak a phantom gives up the hunt and heads for shelter, unless it was just woken or hit.
			long now = level.getGameTime();
			if (!needsShelter(level)) {
				this.badPerches.clear(); // a new day, a fresh look
				this.failedSearches = 0;
				return false;
			}
			if (this.failedSearches >= MAX_FAILED_SEARCHES) return false; // nowhere to perch around here today
			if (now < this.nextSearch || isAwake(this.phantom, now)) return false;
			this.nextSearch = now + 40;
			if (roostCount(level, this.phantom.position()) >= ROOST_CAP) return false;
			if (findPerch(level)) {
				this.failedSearches = 0;
				return true;
			}
			this.failedSearches++;
			this.nextSearch = now + 100; // nothing nearby: look once more in a while
			return false;
		}

		@Override
		public void start() {
			this.seekTicks = 0;
			this.phantom.setTarget(null);
			if (this.stage == null) this.stage = Stage.CRUISE;
			this.lastDistance = Double.MAX_VALUE;
			this.stuckTicks = 0;
		}

		@Override
		public boolean canContinueToUse() {
			// No stage means it just woke or lost its perch: end the goal (canUse can start a new search).
			if (this.stage == null || !enabled() || !(this.phantom.level() instanceof ServerLevel level)) return false;
			if (this.stage == Stage.PERCHED) return isPerched(this.phantom) && !level.isDarkOutside();
			return needsShelter(level) && this.seekTicks < SEEK_TIMEOUT && !isAwake(this.phantom, level.getGameTime());
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (!(this.phantom.level() instanceof ServerLevel level) || this.stage == null) return;
			PhantomAccessor acc = (PhantomAccessor) this.phantom;
			if (this.stage != Stage.PERCHED) {
				// On the way to a perch it ignores players. (Being hit is handled by the damage event in register.)
				if (this.phantom.getTarget() != null) this.phantom.setTarget(null);
			}
			if (this.stage == Stage.PERCHED) {
				hang(level);
				return;
			}
			this.seekTicks++;
			Vec3 target = switch (this.stage) {
				case CRUISE -> this.aboveOpening;
				case DESCEND -> descentTarget();
				default -> this.perch;
			};
			double speed = switch (this.stage) {
				case CRUISE -> CRUISE_SPEED;
				case DESCEND -> this.spiral && !this.spiralDone ? SPIRAL_SPEED : GLIDE_SPEED;
				default -> GLIDE_SPEED;
			};
			fly(level, target, speed);

			Vec3 pos = this.phantom.position();
			double dx = target.x - pos.x, dz = target.z - pos.z;
			switch (this.stage) {
				case CRUISE -> {
					if (dx * dx + dz * dz < 2.25 && Math.abs(target.y - pos.y) < 2) startDescent(level);
				}
				case DESCEND -> {
					if ((!this.spiral || this.spiralDone) && pos.distanceToSqr(this.opening) < 0.64) nextStage(Stage.TO_PERCH);
				}
				case TO_PERCH -> {
					if (pos.distanceToSqr(target) < 0.36) settle(level);
				}
				default -> { }
			}
			if (this.stage == null || this.stage == Stage.PERCHED) return;

			// Not getting any closer: climb higher while cruising, or give up on this perch on the final legs.
			// (The spiral's target moves along with the phantom, so it's held to a time limit instead.)
			if (this.stage == Stage.DESCEND && this.spiral && !this.spiralDone) {
				if (++this.stuckTicks > 600) abandonPerch();
				return;
			}
			double distance = pos.distanceTo(target);
			if (distance < this.lastDistance - 0.02) {
				this.stuckTicks = 0;
				this.lastDistance = distance;
			} else if (++this.stuckTicks > STUCK_TICKS) {
				if (this.stage == Stage.CRUISE) {
					this.aboveOpening = this.aboveOpening.add(0, 4, 0);
					this.stuckTicks = 0;
					this.lastDistance = Double.MAX_VALUE;
				} else {
					abandonPerch();
				}
			}
		}

		private void abandonPerch() {
			this.badPerches.add(BlockPos.containing(this.perch).asLong());
			this.stage = null;
			this.nextSearch = 0;
		}

		/**
		 * Starts the descent from above the opening. Prefers a spiral on the open side of the opening whose
		 * innermost point is the opening itself; if there isn't room (radius 3, then 2), descends slowly at an angle.
		 */
		private void startDescent(ServerLevel level) {
			nextStage(Stage.DESCEND);
			this.spiral = false;
			this.spiralDone = false;
			Vec3 away = new Vec3(this.opening.x - this.perch.x, 0, this.opening.z - this.perch.z);
			if (away.lengthSqr() < 1.0e-4) return;
			away = away.normalize();
			Vec3 pos = this.phantom.position();
			for (double radius : new double[] {3.0, 2.0}) {
				Vec3 center = this.opening.add(away.scale(radius));
				if (!spiralClear(level, center, radius, this.opening.y, pos.y)) continue;
				this.spiral = true;
				this.spiralCenter = center;
				this.spiralRadius = radius;
				this.spiralAngle = Math.atan2(pos.z - center.z, pos.x - center.x);
				this.spiralY = pos.y;
				return;
			}
		}

		/** Is the ring around {@code center} open air at several heights between {@code bottom} and {@code top}? */
		private boolean spiralClear(ServerLevel level, Vec3 center, double radius, double bottom, double top) {
			for (double y = bottom; y <= top + 0.5; y += 2) {
				for (int k = 0; k < 8; k++) {
					double a = k * Math.PI / 4;
					BlockPos p = BlockPos.containing(center.x + Math.cos(a) * radius, y, center.z + Math.sin(a) * radius);
					if (!level.getBlockState(p).isAir()) return false;
				}
			}
			return true;
		}

		/** Where the phantom heads during the descent: the next point down the spiral, or the opening. */
		private Vec3 descentTarget() {
			if (!this.spiral || this.spiralDone) return this.opening;
			this.spiralAngle += SPIRAL_SPEED / this.spiralRadius;
			this.spiralY = Math.max(this.opening.y, this.spiralY - SPIRAL_DROP);
			if (this.spiralY <= this.opening.y + 0.05) {
				// At the bottom: finish when the spiral comes round to the opening (its innermost point).
				double openingAngle = Math.atan2(this.opening.z - this.spiralCenter.z, this.opening.x - this.spiralCenter.x);
				double diff = Math.abs(Math.atan2(Math.sin(this.spiralAngle - openingAngle), Math.cos(this.spiralAngle - openingAngle)));
				if (diff < 0.5) {
					this.spiralDone = true;
					this.stuckTicks = 0;
					this.lastDistance = Double.MAX_VALUE;
					return this.opening;
				}
			}
			return new Vec3(this.spiralCenter.x + Math.cos(this.spiralAngle) * this.spiralRadius, this.spiralY,
					this.spiralCenter.z + Math.sin(this.spiralAngle) * this.spiralRadius);
		}

		private void nextStage(Stage next) {
			this.stage = next;
			this.stuckTicks = 0;
			this.lastDistance = Double.MAX_VALUE;
		}

		/**
		 * Steers directly toward {@code target}, bypassing vanilla's phantom steering (which turns only a few
		 * degrees a tick and can't make tight moves). While cruising, if the line ahead is blocked it climbs
		 * first. Vanilla's move control is idled by pointing its target at the phantom itself.
		 */
		private void fly(ServerLevel level, Vec3 target, double speed) {
			Vec3 pos = this.phantom.position();
			Vec3 to = target.subtract(pos);
			double length = to.length();
			if (length < 1.0e-4) return;

			if (this.stage == Stage.CRUISE && this.seekTicks % 5 == 0) {
				this.blockedAhead = level.clip(new ClipContext(pos, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
						this.phantom)).getType() != HitResult.Type.MISS;
			}
			Vec3 desired;
			if (this.stage == Stage.CRUISE && this.blockedAhead) {
				Vec3 flat = new Vec3(to.x, 0, to.z);
				Vec3 forward = flat.lengthSqr() > 1.0e-4 ? flat.normalize().scale(speed * 0.3) : Vec3.ZERO;
				desired = forward.add(0, speed, 0); // climb over whatever is in the way
			} else {
				desired = to.scale(Math.min(speed, length * 0.5) / length); // ease in on arrival
				if (this.stage == Stage.DESCEND && !this.spiral) {
					// No room to spiral: come down slowly rather than dropping.
					desired = new Vec3(desired.x, Math.max(desired.y, -SLOW_DROP), desired.z);
				}
			}
			Vec3 v = this.phantom.getDeltaMovement().scale(0.6).add(desired.scale(0.4));
			this.phantom.setDeltaMovement(v);
			((PhantomAccessor) this.phantom).mobtweaks$setMoveTargetPoint(pos);

			double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
			if (horizontal > 0.01) {
				float yaw = (float) (Math.atan2(v.z, v.x) * 180.0 / Math.PI) - 90.0f;
				this.phantom.setYRot(yaw);
				this.phantom.setYBodyRot(yaw);
			}
			this.phantom.setXRot((float) (-Math.atan2(v.y, Math.max(horizontal, 1.0e-4)) * 180.0 / Math.PI));
		}

		private void settle(ServerLevel level) {
			BlockPos spot = BlockPos.containing(this.perch);
			// Top of the phantom just under the ceiling block.
			double y = spot.above().getY() - this.phantom.getBbHeight() - 0.05;
			this.perch = new Vec3(this.perch.x, y, this.perch.z);
			this.phantom.setPos(this.perch.x, this.perch.y, this.perch.z);
			this.phantom.setDeltaMovement(Vec3.ZERO);
			this.phantom.setXRot(0);
			this.phantom.clearFire();
			this.phantom.setTarget(null);
			this.phantom.setAttached(PERCHED, true);
			this.stage = Stage.PERCHED;
		}

		private void hang(ServerLevel level) {
			this.phantom.setDeltaMovement(Vec3.ZERO);
			this.phantom.setPos(this.perch.x, this.perch.y, this.perch.z);
			((PhantomAccessor) this.phantom).mobtweaks$setMoveTargetPoint(this.perch);
			if (this.phantom.getTarget() != null) this.phantom.setTarget(null); // ignores players while perched

			if ((this.phantom.tickCount + this.phantom.getId()) % 20 != 0) return;
			if (level.canSeeSky(this.phantom.blockPosition())) { // the overhang is gone: find another
				unperch(level);
				this.nextSearch = 0;
				return;
			}
			Player intruder = level.getNearestPlayer(this.phantom.getX(), this.phantom.getY(), this.phantom.getZ(), WAKE_DISTANCE,
					e -> e instanceof Player p && !p.isShiftKeyDown() && !p.isCreative() && !p.isSpectator());
			if (intruder != null) wake(level, intruder);
		}

		@Override
		public void stop() {
			if (isPerched(this.phantom) && this.phantom.level() instanceof ServerLevel level) unperch(level);
			this.stage = null;
		}

		private void unperch(ServerLevel level) {
			this.phantom.removeAttached(PERCHED);
			// Circle near the roost tonight rather than wherever it first spawned.
			((PhantomAccessor) this.phantom).mobtweaks$setAnchorPoint(this.phantom.blockPosition().above(12));
			this.stage = null;
		}

		private void wake(ServerLevel level, Player player) {
			wakeRoost(level, this.phantom, player);
			this.stage = null;
		}

		// ---------------------------------------------------------------- perch search

		private boolean findPerch(ServerLevel level) {
			// Roost with others if any are perched nearby.
			Vec3 center = this.phantom.position();
			List<Mob> perched = level.getEntitiesOfClass(Mob.class, this.phantom.getBoundingBox().inflate(ROOST_RADIUS),
					e -> e.getType() == VanillaRefs.PHANTOM && isPerched(e));
			if (!perched.isEmpty()) center = perched.get(0).position();

			int cx = (int) Math.floor(center.x);
			int cz = (int) Math.floor(center.z);
			double best = Double.MAX_VALUE;
			for (int i = 0; i < COLUMNS; i++) {
				int x = cx + this.phantom.getRandom().nextInt(SEARCH_RADIUS * 2 + 1) - SEARCH_RADIUS;
				int z = cz + this.phantom.getRandom().nextInt(SEARCH_RADIUS * 2 + 1) - SEARCH_RADIUS;
				BlockPos pos = firstCeilingIn(level, x, z);
				if (pos == null || this.badPerches.contains(pos.asLong())) continue;
				Vec3 open = openSide(level, pos);
				if (open == null) continue;
				double d = this.phantom.position().distanceToSqr(Vec3.atCenterOf(pos));
				if (d < best) {
					best = d;
					this.perch = Vec3.atCenterOf(pos);
					this.opening = open;
				}
			}
			if (best == Double.MAX_VALUE) return false;
			this.aboveOpening = new Vec3(this.opening.x, cruiseHeight(level, this.phantom.position(), this.opening), this.opening.z);
			this.stage = Stage.CRUISE;
			return true;
		}

		/** A height that clears the terrain (3 blocks over the highest surface) along the line to the opening. */
		private double cruiseHeight(ServerLevel level, Vec3 from, Vec3 to) {
			double dx = to.x - from.x, dz = to.z - from.z;
			int steps = Math.max(1, (int) (Math.sqrt(dx * dx + dz * dz) / 2));
			int highest = (int) Math.floor(to.y);
			for (int i = 0; i <= steps; i++) {
				double t = i / (double) steps;
				highest = Math.max(highest, level.getHeight(Heightmap.Types.MOTION_BLOCKING,
						(int) Math.floor(from.x + dx * t), (int) Math.floor(from.z + dz * t)));
			}
			return highest + 3;
		}

		/**
		 * Scans a column down from the surface and returns the first spot with a solid ceiling and two blocks of
		 * air under it: the underside of an overhang, a cave mouth's roof, or a floating island's base.
		 */
		private BlockPos firstCeilingIn(ServerLevel level, int x, int z) {
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
			for (int y = top; y > top - COLUMN_DEPTH; y--) {
				BlockPos ceiling = new BlockPos(x, y, z);
				BlockPos spot = ceiling.below();
				if (isPerchSpot(level, spot)) return spot;
			}
			return null;
		}

		/** Air here and below, a solid ceiling above (not leaves: cliffs and rock, not trees), and no view of the sky. */
		private boolean isPerchSpot(ServerLevel level, BlockPos pos) {
			BlockState ceiling = level.getBlockState(pos.above());
			return level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir()
					&& !ceiling.is(BlockTags.LEAVES)
					&& ceiling.isFaceSturdy(level, pos.above(), Direction.DOWN)
					&& !level.canSeeSky(pos);
		}

		/** A point a few blocks to the side at the same height that's open to the sky, i.e. the overhang's mouth. */
		private Vec3 openSide(ServerLevel level, BlockPos pos) {
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos p = pos;
				for (int step = 1; step <= OPEN_SIDE_REACH; step++) {
					p = p.relative(dir);
					if (!level.getBlockState(p).isAir()) break;
					if (level.canSeeSky(p)) return Vec3.atCenterOf(p.relative(dir));
				}
			}
			return null;
		}
	}

	private static int roostCount(ServerLevel level, Vec3 around) {
		return level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(around, around).inflate(ROOST_RADIUS),
				e -> e.getType() == VanillaRefs.PHANTOM && isPerched(e)).size();
	}
}
