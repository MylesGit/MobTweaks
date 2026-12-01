package com.mobtweaks.mixin.client;

import com.mobtweaks.client.IronGolemSlamState;
import com.mobtweaks.feature.IronGolems;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The ground slam pose, on top of vanilla's animation:
 * <ol>
 *   <li><b>Windup</b> (until the impact tick): both arms heave up over the head and the head tilts back.</li>
 *   <li><b>Smash</b> (2 ticks): the arms crash down to the ground in front, the head snaps down.</li>
 *   <li><b>Recovery</b> (the rest): arms and head ease back into vanilla's pose.</li>
 * </ol>
 * Angles are {@code xRot} in radians; negative raises an arm forward and up. If the arms swing the wrong way
 * in game, flip the signs of {@code OVERHEAD} and {@code GROUND}.
 */
@Mixin(IronGolemModel.class)
public abstract class IronGolemModelMixin {
	/** Arms straight up over the head (a bit past vertical). */
	private static final float OVERHEAD = -2.9F;
	/** Arms pointing down and forward, fists on the ground in front. */
	private static final float GROUND = -0.45F;
	private static final float HEAD_BACK = -0.35F;
	private static final float HEAD_DOWN = 0.4F;
	private static final float SMASH_TICKS = 2.0F;

	@Shadow @Final private ModelPart head;
	@Shadow @Final private ModelPart rightArm;
	@Shadow @Final private ModelPart leftArm;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IronGolemRenderState;)V", at = @At("TAIL"))
	private void mobtweaks$slamPose(IronGolemRenderState state, CallbackInfo ci) {
		float t = ((IronGolemSlamState) state).mobtweaks$getSlamTicks();
		if (t < 0.0F) return;
		float impact = IronGolems.IMPACT_TICK;
		float vanillaArm = this.rightArm.xRot;
		float vanillaHead = this.head.xRot;
		float arm;
		float headX;
		if (t < impact) {
			float p = smooth(t / impact);
			arm = lerp(vanillaArm, OVERHEAD, p);
			headX = lerp(vanillaHead, HEAD_BACK, p);
		} else if (t < impact + SMASH_TICKS) {
			float p = (t - impact) / SMASH_TICKS;
			p = p * p; // accelerate into the ground
			arm = lerp(OVERHEAD, GROUND, p);
			headX = lerp(HEAD_BACK, HEAD_DOWN, p);
		} else {
			float recover = IronGolems.SLAM_LENGTH - impact - SMASH_TICKS;
			float p = smooth(Math.min(1.0F, (t - impact - SMASH_TICKS) / recover));
			arm = lerp(GROUND, vanillaArm, p);
			headX = lerp(HEAD_DOWN, vanillaHead, p);
		}
		this.rightArm.xRot = arm;
		this.leftArm.xRot = arm;
		this.rightArm.zRot = 0.0F;
		this.leftArm.zRot = 0.0F;
		this.head.xRot = headX;
	}

	private static float lerp(float a, float b, float p) {
		return a + (b - a) * p;
	}

	private static float smooth(float p) {
		return p * p * (3.0F - 2.0F * p);
	}
}
