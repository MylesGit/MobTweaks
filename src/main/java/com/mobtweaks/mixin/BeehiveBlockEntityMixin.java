package com.mobtweaks.mixin;

import com.mobtweaks.MobTweaks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bigger colonies: hives and nests hold {@code bees.maxPerHive} bees instead of vanilla's 3.
 *
 * <p>{@code isFull()} is what bees and other code ask; the {@code @ModifyConstant} covers any place that
 * compares against the inlined {@code MAX_OCCUPANTS} (3) directly. It's optional ({@code require = 0}) so a
 * version that has no such comparison still loads.
 */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {
	@Shadow
	public abstract int getOccupantCount();

	@Inject(method = "isFull", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$biggerColonies(CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(this.getOccupantCount() >= MobTweaks.config().bees.maxPerHive);
	}

	@ModifyConstant(method = {"addOccupant", "storeBee", "addBee"}, constant = @Constant(intValue = 3), require = 0)
	private int mobtweaks$biggerColoniesLimit(int vanilla) {
		return MobTweaks.config().bees.maxPerHive;
	}
}
