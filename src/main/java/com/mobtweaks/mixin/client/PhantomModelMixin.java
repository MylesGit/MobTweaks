package com.mobtweaks.mixin.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.phantom.PhantomModel;
import net.minecraft.client.renderer.entity.state.PhantomRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hanging phantom folds its wings around its body like a bat instead of flapping, and its tail sways slowly,
 * like a sleeping animal's, instead of beating with the wings. Applied when the render state is upside down,
 * which for phantoms means perched (see {@code LivingEntityRendererMixin}).
 *
 * <p>The fold angles are in radians, relative to the wings spread flat. If the wings fold the wrong way in
 * game, flip the signs of {@code FOLD_BASE} and {@code FOLD_TIP}.
 */
@Mixin(PhantomModel.class)
public abstract class PhantomModelMixin {
	private static final float FOLD_BASE = 1.3f; // about 75 degrees
	private static final float FOLD_TIP = 1.4f;  // tips curl further in
	/** Sleeping tail sway: about 5 seconds per swing (vanilla's beat is a bit over 1 second). */
	private static final float TAIL_SWAY_SPEED = 0.06f;
	private static final float DEG = (float) (Math.PI / 180.0);

	@Shadow @Final private ModelPart leftWingBase;
	@Shadow @Final private ModelPart leftWingTip;
	@Shadow @Final private ModelPart rightWingBase;
	@Shadow @Final private ModelPart rightWingTip;
	@Shadow @Final private ModelPart tailBase;
	@Shadow @Final private ModelPart tailTip;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PhantomRenderState;)V", at = @At("TAIL"))
	private void mobtweaks$foldWingsWhenPerched(PhantomRenderState state, CallbackInfo ci) {
		if (!state.isUpsideDown) return;
		this.leftWingBase.zRot = FOLD_BASE;
		this.leftWingTip.zRot = FOLD_TIP;
		this.rightWingBase.zRot = -FOLD_BASE;
		this.rightWingTip.zRot = -FOLD_TIP;

		float t = state.ageInTicks * TAIL_SWAY_SPEED;
		this.tailBase.xRot = -(5.0f + (float) Math.cos(t) * 6.0f) * DEG;
		this.tailTip.xRot = -(5.0f + (float) Math.cos(t - 0.6f) * 6.0f) * DEG; // tip trails the base
	}
}
