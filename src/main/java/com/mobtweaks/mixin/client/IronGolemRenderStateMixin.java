package com.mobtweaks.mixin.client;

import com.mobtweaks.client.IronGolemSlamState;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives the iron golem render state a slam timer. */
@Mixin(IronGolemRenderState.class)
public abstract class IronGolemRenderStateMixin implements IronGolemSlamState {
	@Unique
	private float mobtweaks$slamTicks = -1.0F;

	@Override
	public float mobtweaks$getSlamTicks() {
		return this.mobtweaks$slamTicks;
	}

	@Override
	public void mobtweaks$setSlamTicks(float ticks) {
		this.mobtweaks$slamTicks = ticks;
	}
}
