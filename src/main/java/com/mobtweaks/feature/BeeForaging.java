package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.mixin.BeeAccessor;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Bees, part 1 of 2: the bee entry point (event registration, size) plus foraging, flowers and honey.
 * How bees physically move (flight, cruising, resting, orientation, guards, cold) is in {@link BeeMovement}.
 *
 * <p>Smaller, livelier bees that forage like real bees and shape the land around their hives.
 *
 * <ul>
 *   <li><b>Smaller:</b> 55% size (a permanent scale modifier; the hitbox shrinks too).</li>
 *   <li><b>Bumbling flight:</b> a gentle zigzag and bob while cruising. Purely a nudge to motion; no extra
 *       pathfinding.</li>
 *   <li><b>Flower constancy:</b> during a trip a bee keeps to the kind of flower it started on, and only
 *       switches when none of that kind is within reach. Hook: {@code BeePollinateGoalMixin}.</li>
 *   <li><b>Remembered patches:</b> a bee leaving its hive flies straight back to the patch where it last
 *       found nectar, using vanilla's own go-to-known-flower goal (normally it only does that after two
 *       minutes of fruitless wandering).</li>
 *   <li><b>Waggle dance:</b> a bee that brings nectar home "advertises" its patch for 10 minutes. Hivemates
 *       leaving the hive without a patch of their own, and half of those with one, head there.</li>
 *   <li><b>Spreading flowers:</b> after pollinating a small flower, a bee sometimes plants another of the same
 *       kind on nearby dirt or grass, up to a density cap. Not for flowers in
 *       {@code #mobtweaks:bees_dont_spread} (wither roses).</li>
 *   <li><b>Variety bonus:</b> each nectar delivery may add an extra honey level, more likely the more kinds
 *       of flower grow within 8 blocks of the hive (3-4 kinds 20%, 5-6 kinds 40%, 7+ kinds 60%).</li>
 * </ul>
 *
 * <p>Cost: a few arithmetic ops per bee tick; block scans only on events (a pollination finishing, a
 * nectar delivery, cached per hive for 5 minutes, or a flower choice that needs correcting).
 */
public final class BeeForaging {
	private BeeForaging() {}

	private static final Identifier SIZE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "smaller_bee");
	private static final double SIZE = -0.45; // 1.0 -> 0.55

	private static final TagKey<Block> DONT_SPREAD = TagKey.create(Registries.BLOCK,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "bees_dont_spread"));

	private static final int FLOWER_REACH = 5;
	private static final int AD_LIFETIME = 12000;
	private static final int VARIETY_CACHE_TICKS = 6000;
	private static final int VARIETY_RADIUS = 8;
	private static final int SPREAD_RADIUS = 3;
	private static final int SPREAD_MAX_NEARBY = 6;
	/** Above vanilla's 2400-tick threshold, so the go-to-known-flower goal runs right away. */
	private static final int WANTS_KNOWN_FLOWER = 2401;

	/** Per-bee state. Bees are re-created each time they leave a hive, so this is naturally per trip. */
	private static final class BeeState {
		Block flower;
		boolean hadNectar;
		BlockPos lastOverride;
		int overrideRepeats;
		boolean headingToPatch;
		long headingSince;
	}

	private record Ad(BlockPos pos, Block flower, long until) {}

	private record Variety(int kinds, long until) {}

	private static final Map<Bee, BeeState> states = new WeakHashMap<>();
	/** Vanilla pollinate goal instance -> its bee, so the goal mixin can find its owner. */
	private static final Map<Object, Bee> goalOwners = new WeakHashMap<>();
	/** Bees whose goals have been set up. */
	private static final Map<Bee, Boolean> loaded = new WeakHashMap<>();
	private static final Map<ServerLevel, Map<Long, Ad>> ads = new WeakHashMap<>();
	private static final Map<ServerLevel, Map<Long, Variety>> varieties = new WeakHashMap<>();
	private static final Map<ServerLevel, List<BlockPos>> pendingHoney = new WeakHashMap<>();

	private static MobTweaksConfig.Bees cfg() {
		return MobTweaks.config().bees;
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof Bee bee)) return;
			applySize(bee);
			if (!loaded.containsKey(bee)) {
				loaded.put(bee, Boolean.TRUE);
				for (WrappedGoal wrapped : ((MobAccessor) bee).mobtweaks$getGoalSelector().getAvailableGoals()) {
					goalOwners.put(wrapped.getGoal(), bee);
				}
				BeeMovement.onLoad(bee);
			}
			if (cfg().smartForaging) onLeaveHive(bee, level);
		});

		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Bee bee && entity.getRemovalReason() == Entity.RemovalReason.DISCARDED) {
				onEnterHive(bee, level);
			}
		});

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			List<BlockPos> honey = pendingHoney.remove(level);
			if (honey == null) return;
			for (BlockPos pos : honey) {
				BlockState state = level.getBlockState(pos);
				if (!state.hasProperty(BeehiveBlock.HONEY_LEVEL)) continue;
				int lvl = state.getValue(BeehiveBlock.HONEY_LEVEL);
				if (lvl < BeehiveBlock.MAX_HONEY_LEVELS) {
					level.setBlock(pos, state.setValue(BeehiveBlock.HONEY_LEVEL, lvl + 1), Block.UPDATE_ALL);
				}
			}
		});
	}

	// ---------------------------------------------------------------- size

	private static void applySize(Bee bee) {
		AttributeInstance scale = bee.getAttribute(Attributes.SCALE);
		if (scale == null) return;
		if (cfg().smaller) {
			scale.addOrReplacePermanentModifier(new AttributeModifier(SIZE_ID, SIZE, AttributeModifier.Operation.ADD_VALUE));
		} else {
			scale.removeModifier(SIZE_ID);
		}
	}

	// ---------------------------------------------------------------- per tick (BeeMixin)

	public static void serverAiStep(Bee bee) {
		if (!(bee.level() instanceof ServerLevel level)) return;
		BeeState state = states.computeIfAbsent(bee, b -> new BeeState());

		boolean nectar = bee.hasNectar();
		if (nectar && !state.hadNectar) onPollinated(bee, level);
		state.hadNectar = nectar;

		// Arrived at the remembered patch (or gave up): reset vanilla's no-nectar timer, which we raised to
		// send the bee there, so it doesn't count toward the bee giving up and going home early.
		if (state.headingToPatch && (nectar || !bee.hasSavedFlowerPos()
				|| bee.getSavedFlowerPos().closerToCenterThan(bee.position(), 3.0)
				|| level.getGameTime() - state.headingSince > 600)) {
			state.headingToPatch = false;
			((BeeAccessor) bee).mobtweaks$setTicksWithoutNectar(0);
		}

		if (cfg().bumblingFlight) bumble(bee);
		BeeMovement.serverAiStep(bee, level);
	}

	/** True while a bee is flying out to its remembered or advertised patch. */
	public static boolean isHeadingToPatch(Bee bee) {
		BeeState state = states.get(bee);
		return state != null && state.headingToPatch;
	}

	private static void bumble(Bee bee) {
		if (bee.onGround() || bee.getTarget() != null || !bee.getNavigation().isInProgress()) return;
		if (bee.hasSavedFlowerPos() && bee.getSavedFlowerPos().closerToCenterThan(bee.position(), 3.0)) return; // hovering at a flower
		Vec3 v = bee.getDeltaMovement();
		double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
		if (horizontal < 0.02) return;
		double t = bee.tickCount + bee.getId() * 7;
		double side = Math.sin(t * 0.25) * 0.03;
		double bob = Math.cos(t * 0.35) * 0.02;
		bee.setDeltaMovement(v.x - v.z / horizontal * side, v.y + bob, v.z + v.x / horizontal * side);
	}

	// ---------------------------------------------------------------- flower constancy (BeePollinateGoalMixin)

	/**
	 * Called with the flower vanilla picked. Returns a flower of the bee's current kind if one is within
	 * reach, otherwise vanilla's pick (and the bee switches kind).
	 */
	public static Optional<BlockPos> chooseFlower(Object goal, Optional<BlockPos> vanilla) {
		if (vanilla.isEmpty() || !cfg().smartForaging) return vanilla;
		Bee bee = goalOwners.get(goal);
		if (bee == null || !(bee.level() instanceof ServerLevel level)) return vanilla;
		BeeState state = states.computeIfAbsent(bee, b -> new BeeState());

		Block picked = level.getBlockState(vanilla.get()).getBlock();
		if (state.flower == null || state.flower == picked) {
			state.flower = picked;
			return vanilla;
		}

		BlockPos same = nearestFlowerOfKind(level, bee.blockPosition(), state.flower);
		if (same != null && !(same.equals(state.lastOverride) && state.overrideRepeats >= 3)) {
			state.overrideRepeats = same.equals(state.lastOverride) ? state.overrideRepeats + 1 : 0;
			state.lastOverride = same;
			return Optional.of(same);
		}
		// None of its kind in reach (or it keeps failing to reach it): switch.
		state.flower = picked;
		state.lastOverride = null;
		state.overrideRepeats = 0;
		return vanilla;
	}

	private static BlockPos nearestFlowerOfKind(ServerLevel level, BlockPos center, Block kind) {
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-FLOWER_REACH, -FLOWER_REACH, -FLOWER_REACH),
				center.offset(FLOWER_REACH, FLOWER_REACH, FLOWER_REACH))) {
			BlockState state = level.getBlockState(pos);
			if (!state.is(kind) || !isPollinatable(state)) continue;
			double d = pos.distSqr(center);
			if (d < bestDist) {
				bestDist = d;
				best = pos.immutable();
			}
		}
		return best;
	}

	/** Mirrors vanilla's pollination check. */
	private static boolean isPollinatable(BlockState state) {
		if (!state.is(BlockTags.BEE_ATTRACTIVE) || !state.getFluidState().isEmpty()) return false;
		return !state.is(Blocks.SUNFLOWER) || state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
	}

	// ---------------------------------------------------------------- remembered patches + waggle dance

	private static void onLeaveHive(Bee bee, ServerLevel level) {
		if (bee.hasNectar() || !bee.hasHive()) return;
		BlockPos hive = bee.getHivePos();
		if (!hive.closerToCenterThan(bee.position(), 3.0)) return; // only bees that just came out

		Ad ad = adsFor(level).get(hive.asLong());
		if (ad != null && level.getGameTime() < ad.until() && level.getBlockState(ad.pos()).is(ad.flower())
				&& (!bee.hasSavedFlowerPos() || bee.getRandom().nextBoolean())) {
			bee.setSavedFlowerPos(ad.pos());
			states.computeIfAbsent(bee, b -> new BeeState()).flower = ad.flower();
		}
		if (bee.hasSavedFlowerPos()) {
			((BeeAccessor) bee).mobtweaks$setTicksWithoutNectar(WANTS_KNOWN_FLOWER);
			BeeState state = states.computeIfAbsent(bee, b -> new BeeState());
			state.headingToPatch = true;
			state.headingSince = level.getGameTime();
		}
	}

	private static void onEnterHive(Bee bee, ServerLevel level) {
		if (!bee.hasNectar() || !bee.hasHive()) return;
		BlockPos hive = bee.getHivePos();
		if (!hive.closerToCenterThan(bee.position(), 3.0)) return;

		if (cfg().smartForaging && bee.hasSavedFlowerPos()) {
			BlockPos flower = bee.getSavedFlowerPos();
			Block kind = level.getBlockState(flower).getBlock();
			if (isPollinatable(level.getBlockState(flower))) {
				adsFor(level).put(hive.asLong(), new Ad(flower.immutable(), kind, level.getGameTime() + AD_LIFETIME));
			}
		}

		if (cfg().varietyBonus) {
			int chance = switch (Math.min(flowerVariety(level, hive), 7)) {
				case 0, 1, 2 -> 0;
				case 3, 4 -> 20;
				case 5, 6 -> 40;
				default -> 60;
			};
			if (chance > 0 && bee.getRandom().nextInt(100) < chance) {
				// Applied at the end of the tick, not while the hive is busy taking the bee in.
				pendingHoney.computeIfAbsent(level, l -> new ArrayList<>()).add(hive.immutable());
			}
		}
	}

	private static Map<Long, Ad> adsFor(ServerLevel level) {
		return ads.computeIfAbsent(level, l -> new HashMap<>());
	}

	private static int flowerVariety(ServerLevel level, BlockPos hive) {
		Map<Long, Variety> cache = varieties.computeIfAbsent(level, l -> new HashMap<>());
		Variety cached = cache.get(hive.asLong());
		long now = level.getGameTime();
		if (cached != null && now < cached.until()) return cached.kinds();

		Set<Block> kinds = new HashSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(hive.offset(-VARIETY_RADIUS, -4, -VARIETY_RADIUS),
				hive.offset(VARIETY_RADIUS, 4, VARIETY_RADIUS))) {
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.BEE_ATTRACTIVE)) kinds.add(state.getBlock());
		}
		if (cache.size() > 512) cache.clear(); // keep it bounded
		cache.put(hive.asLong(), new Variety(kinds.size(), now + VARIETY_CACHE_TICKS));
		return kinds.size();
	}

	// ---------------------------------------------------------------- spreading flowers

	private static void onPollinated(Bee bee, ServerLevel level) {
		if (!cfg().spreadFlowers || !bee.hasSavedFlowerPos()) return;
		RandomSource random = bee.getRandom();
		if (random.nextInt(100) >= cfg().spreadChancePercent) return;

		BlockPos flowerPos = bee.getSavedFlowerPos();
		BlockState flower = level.getBlockState(flowerPos);
		if (!flower.is(BlockTags.SMALL_FLOWERS) || flower.is(DONT_SPREAD)) return;
		if (countSmallFlowers(level, flowerPos) >= SPREAD_MAX_NEARBY) return;

		BlockState planted = flower.getBlock().defaultBlockState();
		for (int attempt = 0; attempt < 6; attempt++) {
			BlockPos pos = flowerPos.offset(random.nextInt(SPREAD_RADIUS * 2 + 1) - SPREAD_RADIUS,
					random.nextInt(3) - 1, random.nextInt(SPREAD_RADIUS * 2 + 1) - SPREAD_RADIUS);
			if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(BlockTags.DIRT)) continue;
			if (!planted.canSurvive(level, pos)) continue;
			level.setBlock(pos, planted, Block.UPDATE_ALL);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 5, 0.3, 0.2, 0.3, 0.0);
			return;
		}
	}

	private static int countSmallFlowers(ServerLevel level, BlockPos center) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
			if (level.getBlockState(pos).is(BlockTags.SMALL_FLOWERS)) count++;
		}
		return count;
	}
}
