package com.mobtweaks.mixin.client;

import com.mobtweaks.client.IronGolemSlamState;
import com.mobtweaks.feature.IronGolems;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.world.entity.animal.golem.IronGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Works out how far through its ground slam the golem is, from the synced start time, for the model to pose. */
@Mixin(IronGolemRenderer.class)
public abstract class IronGolemRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/golem/IronGolem;Lnet/minecraft/client/renderer/entity/state/IronGolemRenderState;F)V",
			at = @At("TAIL"))
	private void mobtweaks$extractSlam(IronGolem golem, IronGolemRenderState state, float partialTick, CallbackInfo ci) {
		Long start = golem.getAttached(IronGolems.SLAM_START);
		float ticks = -1.0F;
		if (start != null) {
			float elapsed = (golem.level().getGameTime() - start) + partialTick;
			if (elapsed >= 0.0F && elapsed < IronGolems.SLAM_LENGTH) ticks = elapsed;
		}
		((IronGolemSlamState) state).mobtweaks$setSlamTicks(ticks);
	}
}
