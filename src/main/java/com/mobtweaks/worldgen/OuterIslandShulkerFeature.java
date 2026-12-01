package com.mobtweaks.worldgen;

import com.mobtweaks.VanillaRefs;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places one shulker on the surface of an outer End island, sitting on end stone near a chorus grove. Runs as a
 * worldgen feature (after chorus plants), so it only affects newly generated chunks. The shulker is persistent,
 * like the ones End cities place.
 *
 * <p>Tries up to 12 random spots in the chunk: the top of the column must be open air on end stone, with a
 * chorus plant or flower within 4 blocks. If none qualifies, nothing is placed.
 */
public final class OuterIslandShulkerFeature extends Feature<NoneFeatureConfiguration> {
	private static final int TRIES = 12;
	private static final int CHORUS_RADIUS = 4;

	public OuterIslandShulkerFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		RandomSource random = context.random();
		BlockPos origin = context.origin();
		for (int i = 0; i < TRIES; i++) {
			int x = origin.getX() + random.nextInt(16) - 8;
			int z = origin.getZ() + random.nextInt(16) - 8;
			int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
			BlockPos pos = new BlockPos(x, y, z);
			if (y <= level.getMinY() || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(Blocks.END_STONE)
					|| !nearChorus(level, pos)) {
				continue;
			}
			Entity entity = VanillaRefs.SHULKER.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
			if (!(entity instanceof Mob shulker)) return false;
			shulker.snapTo(x + 0.5, y, z + 0.5, 0.0F, 0.0F);
			shulker.setPersistenceRequired();
			level.addFreshEntityWithPassengers(shulker);
			return true;
		}
		return false;
	}

	private static boolean nearChorus(WorldGenLevel level, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-CHORUS_RADIUS, -1, -CHORUS_RADIUS), pos.offset(CHORUS_RADIUS, 2, CHORUS_RADIUS))) {
			BlockState state = level.getBlockState(p);
			if (state.is(Blocks.CHORUS_PLANT) || state.is(Blocks.CHORUS_FLOWER)) return true;
		}
		return false;
	}
}
