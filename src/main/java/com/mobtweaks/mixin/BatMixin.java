package com.mobtweaks.mixin;

import com.mobtweaks.feature.Bats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ambient.Bat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bat.class)
public abstract class BatMixin {
	/** Where the bat is flying to; vanilla steers toward it every tick. */
	@Shadow
	private BlockPos targetPosition;

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void mobtweaks$guanoAndFleeing(ServerLevel level, CallbackInfo ci) {
		BlockPos fleeTarget = Bats.serverAiStep((Bat) (Object) this, level);
		if (fleeTarget != null) {
			this.targetPosition = fleeTarget;
		}
	}
}
