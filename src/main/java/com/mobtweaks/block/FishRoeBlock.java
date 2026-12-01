package com.mobtweaks.block;

import com.mobtweaks.feature.FishPonds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A clutch of fish roe on the floor of shallow water, laid by a school (see {@link FishPonds}). It hatches into
 * 2-3 fish of its kind after 2-4 minutes, and is replaced by water. Walk-through, breaks instantly, drops nothing.
 * If the water drains away first, it dries up without hatching.
 */
public class FishRoeBlock extends Block implements SimpleWaterloggedBlock {
	public static final MapCodec<FishRoeBlock> CODEC = simpleCodec(FishRoeBlock::new);
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	public static final EnumProperty<Kind> FISH = EnumProperty.create("fish", Kind.class);
	private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0);

	public FishRoeBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, true).setValue(FISH, Kind.COD));
	}

	@Override
	public MapCodec<FishRoeBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED, FISH);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level instanceof ServerLevel && !state.is(oldState.getBlock())) {
			level.scheduleTick(pos, this, FishPonds.HATCH_MIN + level.getRandom().nextInt(FishPonds.HATCH_RANGE));
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
			FishPonds.hatch(level, pos, state.getValue(FISH));
		} else {
			level.removeBlock(pos, false); // dried out
		}
	}

	/** The kind of fish that laid it. */
	public enum Kind implements StringRepresentable {
		COD("cod"), SALMON("salmon"), TROPICAL("tropical");

		private final String name;

		Kind(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}
}
