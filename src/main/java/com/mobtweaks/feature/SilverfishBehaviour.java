package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Silverfish behave more like the real insects: light-shy, darting, and fond of damp places.
 *
 * <ul>
 *   <li><b>Afraid of light</b> ({@code silverfish.lightShy}, threshold {@code silverfish.lightLevel}, default 8):
 *       a silverfish standing in block light at or above the threshold digs into the nearest stone it can hide in
 *       or, if there's none next to it, runs for a darker spot within 8 blocks. It won't pick a target standing in
 *       the light, and gives up on one that steps into it. Silverfish woken or uncovered in a lit room dig
 *       straight back into the walls instead of joining the fight. Only block light counts (torches, lanterns),
 *       not daylight.</li>
 *   <li><b>Darting</b> ({@code silverfish.darting}): a moving silverfish goes in quick bursts (about 60% faster
 *       for half a second or so) with short stops in between, instead of a steady walk. Stops are shorter while
 *       it's chasing something.</li>
 *   <li><b>Damp homes</b> ({@code silverfish.dampHomes}): infested stone generates more often in dripstone and
 *       lush caves (new chunks only; read when a world loads), and a silverfish hiding from light picks stone
 *       next to water when it has the choice.</li>
 *   <li><b>Size</b> ({@code silverfish.sizePercent}, default 85): silverfish are a little smaller, hitbox
 *       included, through the {@code SCALE} attribute. Applied whenever a silverfish loads, so a changed setting
 *       reaches existing silverfish the next time they load; 100 removes it.</li>
 * </ul>
 *
 * <p>Hiding follows vanilla's own rule for silverfish entering stone: only blocks that have an infested form
 * (stone, cobblestone, deepslate, stone bricks), and only with the {@code mobGriefing} game rule on.
 *
 * <p>Hooks: a goal added on load (priority 2, MOVE, so it overrides attacking and wandering), {@code MobMixin}
 * ({@code setTarget} for refusing lit targets, {@code customServerAiStep} for darting), and a Fabric biome
 * modification for the extra infested stone. Cost: one light lookup per silverfish every half second.
 */
public final class SilverfishBehaviour {
	private SilverfishBehaviour() {}

	private static final int LIGHT_CHECK = 10;
	private static final int DARK_SEARCH_TRIES = 16;
	private static final int DARK_SEARCH_RADIUS = 8;
	private static final double FLEE_SPEED = 1.3;

	private static final Identifier SCALE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "silverfish_scale");
	private static final Identifier DART_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "silverfish_dart");
	private static final double DASH_BOOST = 0.6;
	private static final double STOP = -1.0; // multiplies speed by 0

	private static final Identifier DAMP_MODIFICATION = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "damp_silverfish");
	private static final ResourceKey<PlacedFeature> DAMP_INFESTED = ResourceKey.create(Registries.PLACED_FEATURE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "ore_infested_damp"));

	private static final Map<Mob, Boolean> equipped = new WeakHashMap<>();
	/** Darting: ticks left in the current dash or stop; positive = dashing, negative = stopped. */
	private static final Map<Mob, Integer> dartPhase = new WeakHashMap<>();

	private static MobTweaksConfig.Silverfish cfg() {
		return MobTweaks.config().silverfish;
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() == VanillaRefs.SILVERFISH && entity instanceof Mob mob) applySize(mob);
			if (entity.getType() == VanillaRefs.SILVERFISH && entity instanceof Mob mob && !equipped.containsKey(mob)) {
				equipped.put(mob, Boolean.TRUE);
				((MobAccessor) mob).mobtweaks$getGoalSelector().addGoal(2, new HideFromLightGoal(mob));
			}
		});

		BiomeModifications.create(DAMP_MODIFICATION).add(ModificationPhase.ADDITIONS,
				BiomeSelectors.includeByKey(Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES).and(context -> cfg().dampHomes),
				context -> context.getGenerationSettings().addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, DAMP_INFESTED));
	}

	private static void applySize(Mob silverfish) {
		AttributeInstance scale = silverfish.getAttribute(Attributes.SCALE);
		if (scale == null) return;
		int percent = cfg().sizePercent;
		if (percent >= 100) {
			if (scale.hasModifier(SCALE_ID)) scale.removeModifier(SCALE_ID);
		} else {
			scale.addOrReplacePermanentModifier(new AttributeModifier(SCALE_ID, percent / 100.0 - 1.0, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	// ================================================================ light

	private static boolean isLit(ServerLevel level, BlockPos pos) {
		return level.getBrightness(LightLayer.BLOCK, pos) >= cfg().lightLevel;
	}

	/** From {@code MobMixin.setTarget}: true means a silverfish refuses this target because it stands in light. */
	public static boolean refusesTarget(Mob mob, LivingEntity target) {
		return target != null && mob.getType() == VanillaRefs.SILVERFISH && cfg().lightShy
				&& mob.level() instanceof ServerLevel level && isLit(level, target.blockPosition());
	}

	/**
	 * Digs into an adjacent block that has an infested form, preferring one next to water (with damp homes on).
	 * Returns true if the silverfish is now hidden (and removed).
	 */
	private static boolean tryHide(ServerLevel level, Mob silverfish) {
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return false;
		BlockPos at = silverfish.blockPosition();
		BlockPos best = null;
		boolean bestDamp = false;
		for (Direction side : Direction.values()) {
			BlockPos pos = at.relative(side);
			if (!InfestedBlock.isCompatibleHostBlock(level.getBlockState(pos))) continue;
			boolean damp = cfg().dampHomes && nextToWater(level, pos);
			if (best == null || (damp && !bestDamp)) {
				best = pos;
				bestDamp = damp;
			}
		}
		if (best == null) return false;
		BlockState host = level.getBlockState(best);
		level.setBlock(best, InfestedBlock.infestedStateByHost(host), 3);
		silverfish.spawnAnim();
		silverfish.discard();
		return true;
	}

	private static boolean nextToWater(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) return true;
		}
		return false;
	}

	/** Runs from light: hides in the stone next to it, or heads for a darker spot. */
	private static final class HideFromLightGoal extends Goal {
		private final Mob silverfish;
		private BlockPos dark;

		HideFromLightGoal(Mob silverfish) {
			this.silverfish = silverfish;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (!cfg().lightShy || (this.silverfish.tickCount + this.silverfish.getId()) % LIGHT_CHECK != 0
					|| !(this.silverfish.level() instanceof ServerLevel level) || !isLit(level, this.silverfish.blockPosition())) {
				return false;
			}
			if (tryHide(level, this.silverfish)) return false;
			// A target that's standing in the light is given up.
			LivingEntity target = this.silverfish.getTarget();
			if (target != null && isLit(level, target.blockPosition())) this.silverfish.setTarget(null);
			this.dark = findDarkSpot(level);
			return this.dark != null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.dark != null && !this.silverfish.getNavigation().isDone() && cfg().lightShy;
		}

		@Override
		public void start() {
			this.silverfish.getNavigation().moveTo(this.dark.getX() + 0.5, this.dark.getY(), this.dark.getZ() + 0.5, FLEE_SPEED);
		}

		@Override
		public void tick() {
			// On the way, slip into any stone it passes while still in the light.
			if (this.silverfish.tickCount % 5 == 0 && this.silverfish.level() instanceof ServerLevel level
					&& isLit(level, this.silverfish.blockPosition())) {
				tryHide(level, this.silverfish);
			}
		}

		@Override
		public void stop() {
			this.dark = null;
		}

		private BlockPos findDarkSpot(ServerLevel level) {
			RandomSource random = this.silverfish.getRandom();
			BlockPos from = this.silverfish.blockPosition();
			BlockPos best = null;
			double bestDistance = Double.MAX_VALUE;
			for (int i = 0; i < DARK_SEARCH_TRIES; i++) {
				BlockPos pos = from.offset(random.nextInt(DARK_SEARCH_RADIUS * 2 + 1) - DARK_SEARCH_RADIUS,
						random.nextInt(5) - 2, random.nextInt(DARK_SEARCH_RADIUS * 2 + 1) - DARK_SEARCH_RADIUS);
				if (isLit(level, pos) || !level.getBlockState(pos).isAir()
						|| !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
					continue;
				}
				double d = pos.distSqr(from);
				if (d < bestDistance) {
					bestDistance = d;
					best = pos;
				}
			}
			return best;
		}
	}

	// ================================================================ darting

	/** From {@code MobMixin.customServerAiStep}: bursts and stops while moving. */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.SILVERFISH) return;
		AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) return;
		if (!cfg().darting) {
			if (speed.hasModifier(DART_ID)) speed.removeModifier(DART_ID);
			dartPhase.remove(mob);
			return;
		}
		boolean moving = !mob.getNavigation().isDone() || mob.getTarget() != null;
		if (!moving) {
			if (speed.hasModifier(DART_ID)) speed.removeModifier(DART_ID);
			dartPhase.remove(mob);
			return;
		}
		RandomSource random = mob.getRandom();
		int phase = dartPhase.getOrDefault(mob, 0);
		if (phase > 0) {
			phase--;
			if (phase == 0) {
				// Dash over: a short stop (shorter when chasing).
				phase = -(mob.getTarget() != null ? 3 + random.nextInt(4) : 5 + random.nextInt(8));
				setDart(speed, STOP);
			}
		} else if (phase < 0) {
			phase++;
			if (phase == 0) phase = startDash(speed, random);
		} else {
			phase = startDash(speed, random);
		}
		dartPhase.put(mob, phase);
	}

	private static int startDash(AttributeInstance speed, RandomSource random) {
		setDart(speed, DASH_BOOST);
		return 8 + random.nextInt(8);
	}

	private static void setDart(AttributeInstance speed, double amount) {
		speed.addOrReplacePermanentModifier(new AttributeModifier(DART_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}
}
