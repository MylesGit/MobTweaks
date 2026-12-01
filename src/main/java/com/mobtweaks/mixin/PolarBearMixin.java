package com.mobtweaks.mixin;

import com.mobtweaks.feature.PolarBears;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PolarBear.class)
public abstract class PolarBearMixin {
	@Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$fishIsFood(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (PolarBears.isFood(stack)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void mobtweaks$addBreedGoal(CallbackInfo ci) {
		((MobAccessor) this).mobtweaks$getGoalSelector()
				.addGoal(PolarBears.BREED_GOAL_PRIORITY, new BreedGoal((Animal) (Object) this, 1.0));
	}
}
