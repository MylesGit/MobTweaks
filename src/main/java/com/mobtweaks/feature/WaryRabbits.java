package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Wary rabbits: they freeze when you come near, and bolt in zigzags if you rush them. Sneak to get close.
 *
 * <ul>
 *   <li><b>Walking</b> within 10 blocks: the rabbit freezes and stays still while you keep your distance.
 *       Come within 4.5 blocks and it bolts.</li>
 *   <li><b>Sprinting</b> within 10 blocks: it bolts straight away.</li>
 *   <li><b>Sneaking:</b> it keeps calm until you're within 2.5 blocks (vanilla rabbits run from sneaking players
 *       at about 6 blocks).</li>
 *   <li><b>Bolting:</b> it runs away in sharp zigzags, changing direction every half second, for 3-5 seconds
 *       or until it's 16 blocks away.</li>
 *   <li>Players holding rabbit food (carrots, dandelions) are ignored, so tempting still works. Creative and
 *       spectator players are ignored. A hurt rabbit uses vanilla's panic, which comes first.</li>
 * </ul>
 *
 * <p>They also take falls well: 6 blocks before fall damage (vanilla 3) and half damage beyond that
 * ({@code rabbits.fallResistance}).
 *
 * <p>A goal at priority 3, above vanilla's avoid-player goal (4), so it decides what happens when a player
 * is near. Cost: one nearest-player lookup per rabbit every half second while it's calm.
 */
public final class WaryRabbits {
	private WaryRabbits() {}

	private static final double NOTICE = 10.0;
	private static final double BOLT_WALKING = 4.5;
	private static final double BOLT_SNEAKING = 2.5;
	private static final double SAFE = 16.0;
	private static final double BOLT_SPEED = 2.2;
	/** Ticks between looks for a nearby player while calm. */
	private static final int SCAN_INTERVAL = 10;

	private static final Identifier SAFE_FALL_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "rabbit_safe_fall");
	private static final Identifier FALL_DAMAGE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "rabbit_fall_damage");

	private static final Map<PathfinderMob, Boolean> equipped = new WeakHashMap<>();

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() != VanillaRefs.RABBIT || !(entity instanceof PathfinderMob rabbit)) return;
			applyFallResistance(rabbit);
			if (!equipped.containsKey(rabbit)) {
				equipped.put(rabbit, Boolean.TRUE);
				((MobAccessor) rabbit).mobtweaks$getGoalSelector().addGoal(3, new WaryGoal(rabbit));
			}
		});
	}

	/**
	 * Rabbits land well: 6 blocks before fall damage starts (vanilla 3), and half damage beyond that.
	 * Permanent attribute modifiers, added or removed as rabbits load to follow the config.
	 */
	private static void applyFallResistance(PathfinderMob rabbit) {
		boolean on = MobTweaks.config().rabbits.fallResistance;
		modifier(rabbit.getAttribute(Attributes.SAFE_FALL_DISTANCE), SAFE_FALL_ID, on, 3.0, AttributeModifier.Operation.ADD_VALUE);
		modifier(rabbit.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), FALL_DAMAGE_ID, on, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	private static void modifier(AttributeInstance instance, Identifier id, boolean on, double amount, AttributeModifier.Operation op) {
		if (instance == null) return;
		if (on) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, op));
		} else {
			instance.removeModifier(id);
		}
	}

	private enum Mode { CALM, FREEZE, BOLT }

	private static final class WaryGoal extends Goal {
		private final PathfinderMob rabbit;
		private Player player;
		private Mode mode = Mode.CALM;
		private int boltTicks;
		private int nextTurn;
		private boolean turnLeft;
		private int scanCooldown;

		WaryGoal(PathfinderMob rabbit) {
			this.rabbit = rabbit;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		private Player nearestThreat() {
			return this.rabbit.level().getNearestPlayer(this.rabbit.getX(), this.rabbit.getY(), this.rabbit.getZ(), NOTICE,
					e -> e instanceof Player p && !p.isCreative() && !p.isSpectator()
							&& !p.getItemInHand(InteractionHand.MAIN_HAND).is(ItemTags.RABBIT_FOOD)
							&& !p.getItemInHand(InteractionHand.OFF_HAND).is(ItemTags.RABBIT_FOOD));
		}

		/** What the rabbit should be doing about this player right now. */
		private Mode judge(Player p) {
			double dist = this.rabbit.distanceToSqr(p);
			if (p.isShiftKeyDown()) {
				return dist < BOLT_SNEAKING * BOLT_SNEAKING ? Mode.BOLT : Mode.CALM;
			}
			if (p.isSprinting() || dist < BOLT_WALKING * BOLT_WALKING) return Mode.BOLT;
			return Mode.FREEZE;
		}

		@Override
		public boolean canUse() {
			if (!MobTweaks.config().rabbits.wary || this.rabbit.getTarget() != null) return false; // killer bunnies attack
			if (--this.scanCooldown > 0) return false; // look around every half second, not every tick
			this.scanCooldown = SCAN_INTERVAL;
			Player p = nearestThreat();
			if (p == null) return false;
			this.player = p;
			this.mode = judge(p);
			// Calm around a sneaking player still claims movement, so vanilla's flee goal stays quiet.
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			if (!MobTweaks.config().rabbits.wary || this.player == null || !this.player.isAlive()
					|| this.player.isCreative() || this.player.isSpectator()) return false;
			if (this.mode == Mode.BOLT) {
				return this.boltTicks > 0 && this.rabbit.distanceToSqr(this.player) < SAFE * SAFE;
			}
			return this.rabbit.distanceToSqr(this.player) < NOTICE * NOTICE;
		}

		@Override
		public void start() {
			if (this.mode == Mode.BOLT) startBolt();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (this.mode != Mode.BOLT) {
				Mode now = judge(this.player);
				if (now == Mode.BOLT) {
					startBolt();
				} else {
					this.mode = now;
					if (now == Mode.FREEZE) {
						this.rabbit.getNavigation().stop();
						Vec3 v = this.rabbit.getDeltaMovement();
						this.rabbit.setDeltaMovement(0, v.y, 0);
					}
					return;
				}
			}
			this.boltTicks--;
			if (--this.nextTurn <= 0) zig();
		}

		private void startBolt() {
			this.mode = Mode.BOLT;
			this.boltTicks = 60 + this.rabbit.getRandom().nextInt(41);
			this.turnLeft = this.rabbit.getRandom().nextBoolean();
			zig();
		}

		/** Pick the next leg of the zigzag: away from the player, angled alternately left and right. */
		private void zig() {
			this.nextTurn = 8 + this.rabbit.getRandom().nextInt(5);
			Vec3 away = this.rabbit.position().subtract(this.player.position());
			double len = Math.sqrt(away.x * away.x + away.z * away.z);
			double ax = len < 1.0e-3 ? 1 : away.x / len;
			double az = len < 1.0e-3 ? 0 : away.z / len;
			for (int attempt = 0; attempt < 2; attempt++) {
				double angle = Math.toRadians(40 + this.rabbit.getRandom().nextInt(25)) * (this.turnLeft ? 1 : -1);
				this.turnLeft = !this.turnLeft;
				double cos = Math.cos(angle), sin = Math.sin(angle);
				double dx = ax * cos - az * sin;
				double dz = ax * sin + az * cos;
				if (this.rabbit.getNavigation().moveTo(this.rabbit.getX() + dx * 6, this.rabbit.getY(), this.rabbit.getZ() + dz * 6, BOLT_SPEED)) {
					return;
				}
			}
		}

		@Override
		public void stop() {
			this.player = null;
			this.mode = Mode.CALM;
			this.rabbit.getNavigation().stop();
		}
	}
}
