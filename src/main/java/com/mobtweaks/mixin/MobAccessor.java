package com.mobtweaks.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes Mob's protected goal selectors: {@code targetSelector} so PassiveEndermen can remove the stare
 * goal, and {@code goalSelector} so PolarBearMixin can add a breeding goal.
 */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("targetSelector")
	GoalSelector mobtweaks$getTargetSelector();

	@Accessor("goalSelector")
	GoalSelector mobtweaks$getGoalSelector();
}
