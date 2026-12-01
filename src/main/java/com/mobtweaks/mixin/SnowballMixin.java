package com.mobtweaks.mixin;

import com.mobtweaks.feature.SnowGolems;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Snowball.class)
public abstract class SnowballMixin {
	@Inject(method = "onHitEntity", at = @At("TAIL"))
	private void mobtweaks$golemSnowballDamage(EntityHitResult hit, CallbackInfo ci) {
		SnowGolems.onSnowballHit((Snowball) (Object) this, hit);
	}
}
