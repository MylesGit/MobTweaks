package com.mobtweaks.mixin;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mineshaft egg sacs: whenever a corridor tries to place a cobweb, there's a small chance of a spider egg
 * sac on the corridor floor below it. Extends StructurePiece (an ancestor of the target) so the piece's
 * protected helpers can be called directly.
 *
 * The chance is decided from the block position, not the corridor's random generator, so vanilla mineshaft
 * layouts for a given seed are unchanged.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftCorridor")
public abstract class MineShaftCorridorMixin extends StructurePiece {
	/** Chance per cobweb attempt, in thousandths. */
	private static final int EGG_SAC_CHANCE_PER_MILLE = 40;

	protected MineShaftCorridorMixin(StructurePieceType type, int genDepth, BoundingBox boundingBox) {
		super(type, genDepth, boundingBox);
	}

	@Inject(method = "maybePlaceCobWeb", at = @At("TAIL"))
	private void mobtweaks$maybePlaceEggSac(WorldGenLevel level, BoundingBox box, RandomSource random, float chance,
			int x, int y, int z, CallbackInfo ci) {
		if (!MobTweaks.config().spiderlings.eggSacs) {
			return;
		}
		BlockPos floor = this.getWorldPos(x, 0, z).immutable();
		long hash = floor.asLong() * 0x9E3779B97F4A7C15L;
		if (Long.remainderUnsigned(hash >>> 16, 1000) >= EGG_SAC_CHANCE_PER_MILLE) {
			return;
		}
		// Only on open floor with something solid underneath.
		if (!this.getBlock(level, x, 0, z, box).isAir() || this.getBlock(level, x, -1, z, box).isAir()) {
			return;
		}
		this.placeBlock(level, ModBlocks.SPIDER_EGG_SAC.defaultBlockState(), x, 0, z, box);
		if (box.isInside(floor)) {
			level.scheduleTick(floor, ModBlocks.SPIDER_EGG_SAC, 20);
		}
	}
}
