package com.mobtweaks.client;

/**
 * Added to {@code IronGolemRenderState} by a mixin: how many ticks (with the partial tick) the golem is into its
 * ground slam, or a negative number when it isn't slamming.
 */
public interface IronGolemSlamState {
	float mobtweaks$getSlamTicks();

	void mobtweaks$setSlamTicks(float ticks);
}
