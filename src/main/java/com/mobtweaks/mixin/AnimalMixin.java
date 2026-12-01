package com.mobtweaks.mixin;

import com.mobtweaks.feature.Herds;
import com.mobtweaks.feature.NaturalBreeding;
import com.mobtweaks.feature.Litters;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class AnimalMixin {
	@Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
	private void mobtweaks$pigLitter(ServerLevel level, Animal partner, AgeableMob baby, CallbackInfo ci) {
		Litters.onBred((Animal) (Object) this, level, partner, baby);
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void mobtweaks$naturalBreeding(ServerLevel level, CallbackInfo ci) {
		NaturalBreeding.serverAiStep((Animal) (Object) this, level);
		Herds.serverAiStep((Animal) (Object) this);
	}
}
