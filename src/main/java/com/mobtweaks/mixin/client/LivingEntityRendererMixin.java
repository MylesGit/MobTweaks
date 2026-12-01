package com.mobtweaks.mixin.client;

import com.mobtweaks.VanillaRefs;
import com.mobtweaks.feature.PhantomPerch;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Perched phantoms render upside down, reusing vanilla's own upside-down rendering (the "Dinnerbone" name
 * easter egg), which flips the model and keeps it inside the hitbox.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "isEntityUpsideDown", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$perchedPhantomUpsideDown(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		try {
			if (entity.getType() == VanillaRefs.PHANTOM && PhantomPerch.isPerched(entity)) cir.setReturnValue(true);
		} catch (Throwable ignored) {
			// Rendering must never crash over a cosmetic detail.
		}
	}
}
