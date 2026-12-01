package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Endermen are passive: looking at one no longer makes it angry. Hit one and it still fights back.
 *
 * Vanilla endermen pick player targets with a special target goal (the "look for player" goal). It
 * watches for players staring at them and also re-targets players they're angry at. We remove that
 * goal from each enderman as it loads. Vanilla's "hurt by target" goal is untouched, so an enderman
 * still attacks whoever hits it, and endermen still hunt endermites.
 *
 * Classes in 26.x are unobfuscated, so the goal is found by its class name. That avoids depending on
 * the private inner class or the {@code EnderMan} package. If a future version renames the goal, a
 * warning is logged once and endermen behave like vanilla.
 */
public final class PassiveEndermen {
	private PassiveEndermen() {}

	private static final String STARE_GOAL_NAME = "LookForPlayer";
	private static final AtomicBoolean warned = new AtomicBoolean();

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!MobTweaks.config().endermen.passive
					|| entity.getType() != VanillaRefs.ENDERMAN
					|| !(entity instanceof Mob mob)) {
				return;
			}

			var targetSelector = ((MobAccessor) mob).mobtweaks$getTargetSelector();
			boolean found = targetSelector.getAvailableGoals().stream()
					.map(WrappedGoal::getGoal)
					.anyMatch(goal -> goal.getClass().getSimpleName().contains(STARE_GOAL_NAME));

			if (found) {
				targetSelector.removeAllGoals(goal -> goal.getClass().getSimpleName().contains(STARE_GOAL_NAME));
			} else if (warned.compareAndSet(false, true)) {
				MobTweaks.LOGGER.warn("Passive endermen: no '{}' target goal found on endermen; "
						+ "this Minecraft version may have renamed it, so endermen keep vanilla behavior", STARE_GOAL_NAME);
			}
		});
	}
}
