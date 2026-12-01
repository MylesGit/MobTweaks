package com.mobtweaks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@code moveTargetPoint}: the point vanilla's phantom move control steers toward (set each tick by the
 * smarter phantom AI and by perching). {@code anchorPoint}: what a phantom circles when it has no target
 * (moved to the roost when a perched phantom takes off).
 */
@Mixin(Phantom.class)
public interface PhantomAccessor {
	@Accessor("moveTargetPoint")
	void mobtweaks$setMoveTargetPoint(Vec3 point);

	@Accessor("anchorPoint")
	void mobtweaks$setAnchorPoint(BlockPos pos);
}
