package com.mobtweaks.mixin;

import com.mobtweaks.feature.BeeForaging;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.bee.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Per-tick bee logic (bumbling flight, pollination tracking). Bee overrides customServerAiStep itself. */
@Mixin(Bee.class)
public abstract class BeeMixin {
	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void mobtweaks$beeAiStep(ServerLevel level, CallbackInfo ci) {
		BeeForaging.serverAiStep((Bee) (Object) this);
	}
}
