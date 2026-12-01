package com.mobtweaks.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.mobtweaks.feature.PhantomPerch;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A perched phantom is asleep: it skips vanilla's client-side wing-tip particle trail and flap sound in
 * {@code Phantom.tick} (both placed for spread, flapping wings), and makes no ambient screeches.
 *
 * <p>The trail and flap hooks are optional ({@code require = 0}): if a Minecraft version changes these calls,
 * perched phantoms just keep their trail and flap sound instead of crashing. See COMPATIBILITY.md.
 */
@Mixin(Phantom.class)
public abstract class PhantomMixin {
	/** No screeching in its sleep. Ambient sounds are played server-side; returning null plays nothing. */
	@Inject(method = "getAmbientSound", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$silentWhenSleeping(CallbackInfoReturnable<SoundEvent> cir) {
		if (PhantomPerch.isPerched((Phantom) (Object) this)) cir.setReturnValue(null);
	}

	@WrapWithCondition(method = "tick", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
	private boolean mobtweaks$noWingTrailWhenPerched(Level level, ParticleOptions particle,
			double x, double y, double z, double dx, double dy, double dz) {
		return !PhantomPerch.isPerched((Phantom) (Object) this);
	}

	@WrapWithCondition(method = "tick", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
	private boolean mobtweaks$noFlapSoundWhenPerched(Level level, double x, double y, double z, SoundEvent sound,
			SoundSource source, float volume, float pitch, boolean distanceDelay) {
		return !PhantomPerch.isPerched((Phantom) (Object) this);
	}
}
