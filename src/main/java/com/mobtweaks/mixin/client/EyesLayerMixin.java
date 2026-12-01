package com.mobtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.PhantomRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sleeping (perched) phantom's eyes are closed, so its glowing-eyes layer isn't drawn. */
@Mixin(EyesLayer.class)
public abstract class EyesLayerMixin {
	@Inject(method = "submit", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$noGlowWhenSleeping(PoseStack poseStack, SubmitNodeCollector collector, int light,
			EntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (state instanceof PhantomRenderState phantom && phantom.isUpsideDown) ci.cancel();
	}
}
