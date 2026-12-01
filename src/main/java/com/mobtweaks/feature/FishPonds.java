package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModBlocks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.block.FishRoeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Fish ponds ({@code fish.ponds}): 3 or more cod, salmon or tropical fish of one kind in still, shallow water
 * (4 blocks deep or less) sometimes lay a clutch of roe ({@link FishRoeBlock}) on the floor, which hatches into
 * 2-3 fish after 2-4 minutes. A pond stops filling at 12 fish of that kind within 12 blocks. Hatched fish don't
 * despawn. Fish movement is left entirely to vanilla (or other mods).
 *
 * <p>Hook: {@code MobMixin} at the end of {@code Mob.serverAiStep}. Each schooling fish checks once a minute
 * (staggered by entity id); everything else returns after one type check.
 */
public final class FishPonds {
	private FishPonds() {}

	public static final int HATCH_MIN = 2400;
	public static final int HATCH_RANGE = 2400;

	private static final int POND_CHECK = 1200;
	private static final int MAX_DEPTH = 4;
	private static final int POND_CAP = 12;

	/** Every mob, every tick (end of {@code Mob.serverAiStep}). */
	public static void serverAiStep(Mob mob) {
		if (!(mob instanceof AbstractSchoolingFish fish) || (fish.tickCount + fish.getId()) % POND_CHECK != 0) return;
		if (MobTweaks.config().fish.ponds && fish.level() instanceof ServerLevel level) maybeLayRoe(level, fish);
	}

	private static FishRoeBlock.Kind kindOf(Entity fish) {
		var type = fish.getType();
		if (type == VanillaRefs.COD) return FishRoeBlock.Kind.COD;
		if (type == VanillaRefs.SALMON) return FishRoeBlock.Kind.SALMON;
		if (type == VanillaRefs.TROPICAL_FISH) return FishRoeBlock.Kind.TROPICAL;
		return null;
	}

	private static void maybeLayRoe(ServerLevel level, AbstractSchoolingFish fish) {
		FishRoeBlock.Kind kind = kindOf(fish);
		if (kind == null || !fish.isInWater() || fish.getRandom().nextInt(3) != 0) return;

		// Still, shallow water: find the floor within 4 blocks below.
		BlockPos floor = null;
		BlockPos p = fish.blockPosition();
		for (int d = 0; d <= MAX_DEPTH; d++, p = p.below()) {
			FluidState fluid = level.getFluidState(p);
			if (!fluid.is(FluidTags.WATER)) return;
			if (!fluid.isSource()) return; // flowing water: not a pond
			BlockState below = level.getBlockState(p.below());
			if (below.isFaceSturdy(level, p.below(), Direction.UP)) {
				floor = p;
				break;
			}
		}
		if (floor == null || !level.getBlockState(floor).is(net.minecraft.world.level.block.Blocks.WATER)) return;

		var type = fish.getType();
		int school = level.getEntitiesOfClass(AbstractFish.class, fish.getBoundingBox().inflate(6), f -> f.getType() == type).size();
		if (school < 3) return;
		int pond = level.getEntitiesOfClass(AbstractFish.class, fish.getBoundingBox().inflate(12), f -> f.getType() == type).size();
		if (pond >= POND_CAP) return;
		for (BlockPos near : BlockPos.betweenClosed(floor.offset(-4, -2, -4), floor.offset(4, 2, 4))) {
			if (level.getBlockState(near).is(ModBlocks.FISH_ROE)) return; // one clutch at a time
		}
		level.setBlock(floor, ModBlocks.FISH_ROE.defaultBlockState().setValue(FishRoeBlock.FISH, kind), Block.UPDATE_ALL);
	}

	/** Called by the roe block when it hatches. */
	public static void hatch(ServerLevel level, BlockPos pos, FishRoeBlock.Kind kind) {
		EntityType<?> type = switch (kind) {
			case COD -> VanillaRefs.COD;
			case SALMON -> VanillaRefs.SALMON;
			case TROPICAL -> VanillaRefs.TROPICAL_FISH;
		};
		int count = 2 + level.getRandom().nextInt(2);
		for (int i = 0; i < count; i++) {
			Entity fish = type.spawn(level, pos, EntitySpawnReason.BREEDING);
			if (fish instanceof Mob mob) mob.setPersistenceRequired(); // pond fish stay
		}
		level.sendParticles(ParticleTypes.BUBBLE, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.05);
	}
}
