package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModSounds;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Wolf packs.
 *
 * <ol>
 *   <li><b>Leaders.</b> Wild wolves near each other form a pack and elect a leader: larger (scale 1.15),
 *       tougher (+12 health) and harder-hitting (+1). Leadership is stored as attribute modifiers, so it's
 *       saved with the wolf, and it works for wolves already in a world. Packmates follow their leader as
 *       it roams.</li>
 *   <li><b>Kill the leader, break the pack.</b> When a leader dies, its packmates stop fighting, scatter
 *       and wander alone for 2 minutes, then regroup and elect a new leader.</li>
 *   <li><b>Pack hunts.</b> When a wild packmate picks a target that isn't a player, the rest of the pack joins
 *       the hunt. (Fights with players already spread through the pack in vanilla.)</li>
 *   <li><b>Flanking.</b> Wolves that aren't closest to the target swing out to its sides before closing in,
 *       instead of queuing up behind each other. Tamed wolves do this too when they fight alongside you.</li>
 *   <li><b>Night raids on big prey.</b> At night, a pack of 3 or more goes after larger animals that lone
 *       wolves leave alone ({@code #mobtweaks:pack_prey}: cows, mooshrooms, pigs, goats, horses, donkeys,
 *       mules). Owned animals (tamed horses and the like) are left alone. The predator rules still apply:
 *       the population floor, spared babies and the "full after a kill" timer.</li>
 *   <li><b>Howling.</b> At night, a pack's leader howls now and then, audible from about 64 blocks, and the
 *       pack regroups on it.</li>
 * </ol>
 *
 * <p>Driven from {@code MobMixin}: {@code Mob.customServerAiStep} for elections, howls and night raids,
 * and {@code Mob.setTarget} for pack hunts. Following and flanking are AI goals added when a wolf loads.
 */
public final class WolfPacks {
	private WolfPacks() {}

	public static final TagKey<EntityType<?>> PACK_PREY = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "pack_prey"));

	private static final Identifier LEADER_SCALE = id("pack_leader_scale");
	private static final Identifier LEADER_HEALTH = id("pack_leader_health");
	private static final Identifier LEADER_DAMAGE = id("pack_leader_damage");

	private static final double PACK_RADIUS = 24.0;
	private static final double HUNT_RADIUS = 16.0;
	private static final int THINK_INTERVAL = 100; // ticks between a wolf's pack checks (staggered)
	private static final int SCATTER_TICKS = 2400; // 2 minutes
	private static final int MIN_RAID_PACK = 3;
	private static final int HOWL_CHANCE = 10; // 1 in N per leader check at night (about once a minute)

	private static final Map<Mob, Long> scatteredUntil = new WeakHashMap<>();
	private static boolean rallying; // guards against pack-hunt propagation recursing through setTarget

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() == VanillaRefs.WOLF && entity instanceof PathfinderMob wolf) {
				GoalSelector goals = ((MobAccessor) wolf).mobtweaks$getGoalSelector();
				goals.addGoal(4, new FlankGoal(wolf));        // above vanilla melee (5)
				goals.addGoal(7, new FollowLeaderGoal(wolf)); // above vanilla random stroll (8)
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim instanceof Mob leader && isWild(leader) && isLeader(leader)
					&& leader.level() instanceof ServerLevel level) {
				scatterPack(level, leader, source.getEntity());
			}
		});
	}

	// ---- Membership --------------------------------------------------------------------------------

	/** A wolf with no owner. */
	public static boolean isWild(Entity entity) {
		return entity != null && entity.getType() == VanillaRefs.WOLF
				&& !(entity instanceof OwnableEntity owned && owned.getOwner() != null);
	}

	public static boolean isLeader(LivingEntity wolf) {
		AttributeInstance scale = wolf.getAttribute(Attributes.SCALE);
		return scale != null && scale.hasModifier(LEADER_SCALE);
	}

	private static boolean isScattered(Mob wolf) {
		Long until = scatteredUntil.get(wolf);
		return until != null && wolf.level().getGameTime() < until;
	}

	/** Wild, alive, not scattered wolves within the pack radius of {@code center} (including itself). */
	private static List<Mob> packAround(Mob center) {
		return center.level().getEntitiesOfClass(Mob.class, center.getBoundingBox().inflate(PACK_RADIUS),
				other -> other.isAlive() && isWild(other) && !isScattered(other));
	}

	private static Mob findLeader(Mob wolf) {
		Mob best = null;
		for (Mob other : packAround(wolf)) {
			if (other != wolf && isLeader(other)
					&& (best == null || other.distanceToSqr(wolf) < best.distanceToSqr(wolf))) {
				best = other;
			}
		}
		return best;
	}

	private static void becomeLeader(Mob wolf) {
		addModifier(wolf, Attributes.SCALE, LEADER_SCALE, 0.15);
		addModifier(wolf, Attributes.MAX_HEALTH, LEADER_HEALTH, 12.0);
		addModifier(wolf, Attributes.ATTACK_DAMAGE, LEADER_DAMAGE, 1.0);
		wolf.setHealth(wolf.getMaxHealth());
	}

	private static void addModifier(Mob mob, Holder<Attribute> attribute, Identifier id, double amount) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null && !instance.hasModifier(id)) {
			instance.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	// ---- Hooks ---------------------------------------------------------------------------------------

	/** Called every server AI step for every mob: elections, and for leaders, howls and night raids. */
	public static void serverAiStep(Mob wolf) {
		if (!isWild(wolf) || (wolf.tickCount + wolf.getId()) % THINK_INTERVAL != 0
				|| !(wolf.level() instanceof ServerLevel level) || isScattered(wolf)) {
			return;
		}
		List<Mob> pack = packAround(wolf);

		if (!isLeader(wolf)) {
			// Election: a group with no leader picks its member with the lowest entity id. Every wolf in
			// the group computes the same answer, so exactly one steps up.
			if (pack.size() < 2 || pack.stream().anyMatch(WolfPacks::isLeader)) {
				return;
			}
			int lowest = pack.stream().mapToInt(Entity::getId).min().orElse(wolf.getId());
			if (wolf.getId() == lowest) {
				becomeLeader(wolf);
			}
			return;
		}

		if (!level.isDarkOutside()) {
			return;
		}
		// Howl now and then; the pack regroups on the leader.
		if (wolf.getRandom().nextInt(HOWL_CHANCE) == 0) {
			level.playSound((Player) null, wolf.getX(), wolf.getY(), wolf.getZ(), ModSounds.WOLF_PACK_HOWL,
					SoundSource.HOSTILE, 4.0F, 0.9F + wolf.getRandom().nextFloat() * 0.2F);
			for (Mob member : pack) {
				if (member != wolf && member.getTarget() == null && member instanceof PathfinderMob pathfinder) {
					pathfinder.getNavigation().moveTo(wolf, 1.1);
				}
			}
		}
		// Night raid: a big enough, idle pack goes after larger prey.
		if (pack.size() >= MIN_RAID_PACK && pack.stream().allMatch(member -> member.getTarget() == null)) {
			LivingEntity prey = null;
			for (Animal candidate : level.getEntitiesOfClass(Animal.class, wolf.getBoundingBox().inflate(HUNT_RADIUS),
					animal -> animal.isAlive()
							&& BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(animal.getType()).is(PACK_PREY)
							&& !(animal instanceof OwnableEntity owned && owned.getOwner() != null))) {
				if (prey == null || candidate.distanceToSqr(wolf) < prey.distanceToSqr(wolf)) {
					prey = candidate;
				}
			}
			if (prey != null) {
				wolf.setTarget(prey); // goes through the predator rules and rallies the pack
			}
		}
	}

	/** Called from {@code Mob.setTarget} once a target is accepted: the rest of the pack joins the hunt. */
	public static void onTargetAccepted(Mob hunter, LivingEntity target) {
		if (rallying || target instanceof Player || !isWild(hunter) || isScattered(hunter)) {
			return;
		}
		rallying = true;
		try {
			for (Mob member : packAround(hunter)) {
				if (member != hunter && member.getTarget() == null) {
					member.setTarget(target);
				}
			}
		} finally {
			rallying = false;
		}
	}

	private static void scatterPack(ServerLevel level, Mob leader, Entity killer) {
		long until = level.getGameTime() + SCATTER_TICKS;
		Vec3 danger = killer != null ? killer.position() : leader.position();
		for (Mob member : packAround(leader)) {
			if (member == leader) {
				continue;
			}
			scatteredUntil.put(member, until);
			if (member instanceof NeutralMob neutral) {
				neutral.stopBeingAngry();
			}
			member.setTarget(null);
			if (member instanceof PathfinderMob pathfinder) {
				Vec3 away = DefaultRandomPos.getPosAway(pathfinder, 16, 7, danger);
				if (away != null) {
					pathfinder.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
				}
			}
		}
	}

	// ---- Goals ---------------------------------------------------------------------------------------

	/** Wild packmates stay close to their leader while roaming. */
	static final class FollowLeaderGoal extends Goal {
		private static final double LOOSE = 8.0;
		private static final double CLOSE = 4.0;

		private final PathfinderMob wolf;
		private Mob leader;

		FollowLeaderGoal(PathfinderMob wolf) {
			this.wolf = wolf;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (this.wolf.tickCount % 10 != 0 || !isWild(this.wolf) || isLeader(this.wolf)
					|| isScattered(this.wolf) || this.wolf.getTarget() != null) {
				return false;
			}
			Mob found = findLeader(this.wolf);
			if (found == null || this.wolf.distanceToSqr(found) < LOOSE * LOOSE) {
				return false;
			}
			this.leader = found;
			return true;
		}

		@Override
		public void start() {
			this.wolf.getNavigation().moveTo(this.leader, 1.0);
		}

		@Override
		public boolean canContinueToUse() {
			return this.leader != null && this.leader.isAlive() && this.wolf.getTarget() == null
					&& !this.wolf.getNavigation().isDone()
					&& this.wolf.distanceToSqr(this.leader) > CLOSE * CLOSE;
		}

		@Override
		public void stop() {
			this.leader = null;
		}
	}

	/**
	 * When several wolves chase the same target, the ones that aren't closest swing out to its sides
	 * before closing in. Works for wild and tamed wolves alike.
	 */
	static final class FlankGoal extends Goal {
		private static final double FLANK_RADIUS = 3.0;
		private static final double MIN_DISTANCE = 4.0;
		private static final double MAX_DISTANCE = 20.0;
		private static final double ANGLE = Math.toRadians(70.0);

		private final PathfinderMob wolf;
		private final int side;
		private LivingEntity target;
		private Vec3 spot;

		FlankGoal(PathfinderMob wolf) {
			this.wolf = wolf;
			this.side = wolf.getId() % 2 == 0 ? 1 : -1;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (this.wolf.tickCount % 5 != 0) {
				return false;
			}
			LivingEntity current = this.wolf.getTarget();
			if (current == null || !current.isAlive()) {
				return false;
			}
			double distanceSq = this.wolf.distanceToSqr(current);
			if (distanceSq < MIN_DISTANCE * MIN_DISTANCE || distanceSq > MAX_DISTANCE * MAX_DISTANCE) {
				return false;
			}
			List<Mob> allies = this.wolf.level().getEntitiesOfClass(Mob.class,
					current.getBoundingBox().inflate(MAX_DISTANCE),
					other -> other != this.wolf && other.getType() == VanillaRefs.WOLF && other.isAlive()
							&& other.getTarget() == current);
			if (allies.isEmpty()) {
				return false; // a lone attacker just goes straight in
			}
			for (Mob ally : allies) {
				if (ally.distanceToSqr(current) < distanceSq) {
					// Someone else is the lead attacker; this wolf flanks.
					Vec3 flank = flankSpot(current);
					if (flank == null) {
						return false;
					}
					this.target = current;
					this.spot = flank;
					return true;
				}
			}
			return false; // this wolf is the closest: it leads the charge
		}

		private Vec3 flankSpot(LivingEntity current) {
			double dx = this.wolf.getX() - current.getX();
			double dz = this.wolf.getZ() - current.getZ();
			double length = Math.sqrt(dx * dx + dz * dz);
			if (length < 1.0E-3) {
				return null;
			}
			dx /= length;
			dz /= length;
			double angle = ANGLE * this.side;
			double rx = dx * Math.cos(angle) - dz * Math.sin(angle);
			double rz = dx * Math.sin(angle) + dz * Math.cos(angle);
			return new Vec3(current.getX() + rx * FLANK_RADIUS, current.getY(), current.getZ() + rz * FLANK_RADIUS);
		}

		@Override
		public void start() {
			this.wolf.getNavigation().moveTo(this.spot.x, this.spot.y, this.spot.z, 1.3);
		}

		@Override
		public boolean canContinueToUse() {
			return this.target != null && this.target.isAlive() && this.wolf.getTarget() == this.target
					&& !this.wolf.getNavigation().isDone()
					&& this.wolf.distanceToSqr(this.spot.x, this.spot.y, this.spot.z) > 1.5 * 1.5
					&& this.wolf.distanceToSqr(this.target) > 3.0 * 3.0;
		}

		@Override
		public void stop() {
			this.target = null;
			this.spot = null;
		}
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, path);
	}
}
