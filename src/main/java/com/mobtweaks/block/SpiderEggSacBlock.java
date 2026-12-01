package com.mobtweaks.block;

import com.mobtweaks.feature.Spiderlings;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A spider egg sac. It hatches a clutch of spiderlings when:
 * <ul>
 *   <li>a player in survival or adventure comes within a few blocks (checked every second), or</li>
 *   <li>it's broken without Silk Touch, or blown up.</li>
 * </ul>
 * Silk Touch picks it up safely (its loot table drops it only with Silk Touch), so it can be used as
 * decoration or a trap.
 *
 * The once-a-second check runs on a scheduled tick. Placing the block starts it, and so does world
 * generation (cave sacs use the feature's schedule_tick option; mineshaft sacs schedule it directly). As a
 * safety net, a random tick restarts the check if it was ever lost.
 */
public class SpiderEggSacBlock extends Block {
	public static final MapCodec<SpiderEggSacBlock> CODEC = simpleCodec(SpiderEggSacBlock::new);
	private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 10.0, 13.0);

	public SpiderEggSacBlock(Properties properties) {
		super(properties);
	}

	@Override
	public MapCodec<SpiderEggSacBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level instanceof ServerLevel) {
			level.scheduleTick(pos, this, Spiderlings.EGG_SAC_CHECK_DELAY);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (Spiderlings.playerNearEggSac(level, pos)) {
			level.destroyBlock(pos, false); // break particles and sound, no drop
			Spiderlings.hatch(level, pos);
		} else {
			level.scheduleTick(pos, this, Spiderlings.EGG_SAC_CHECK_DELAY);
		}
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, Spiderlings.EGG_SAC_CHECK_DELAY);
		}
	}

	/** Same hook infested stone uses for silverfish: runs when broken by a player or an explosion. */
	@Override
	protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
		super.spawnAfterBreak(state, level, pos, tool, dropExperience);
		// The same enchantment tag that stops infested blocks from releasing silverfish (Silk Touch).
		if (!EnchantmentHelper.hasTag(tool, EnchantmentTags.PREVENTS_INFESTED_SPAWNS)) {
			Spiderlings.hatch(level, pos);
		}
	}
}
