package com.mobtweaks.mixin;

import com.mobtweaks.feature.BeeForaging;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Flower constancy: when vanilla's pollinate goal picks a flower, {@link BeeForaging#chooseFlower} may swap it for
 * the nearest flower of the kind the bee is already working. The goal's bee is looked up from a map filled
 * when the bee loads, so no synthetic outer-instance field is needed.
 */
@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$BeePollinateGoal")
public abstract class BeePollinateGoalMixin {
	@Inject(method = "findNearbyFlower", at = @At("RETURN"), cancellable = true)
	private void mobtweaks$flowerConstancy(CallbackInfoReturnable<Optional<BlockPos>> cir) {
		Optional<BlockPos> vanilla = cir.getReturnValue();
		Optional<BlockPos> chosen = BeeForaging.chooseFlower(this, vanilla);
		if (chosen != vanilla) cir.setReturnValue(chosen);
	}
}
