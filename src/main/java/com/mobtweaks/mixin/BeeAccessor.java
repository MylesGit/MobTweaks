package com.mobtweaks.mixin;

import net.minecraft.world.entity.animal.bee.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Vanilla's "ticks without nectar" timer: raised so a bee leaving its hive heads straight to its remembered
 * patch, and advanced faster in the cold so bees give up and go home sooner.
 */
@Mixin(Bee.class)
public interface BeeAccessor {
	@Accessor("ticksWithoutNectarSinceExitingHive")
	void mobtweaks$setTicksWithoutNectar(int ticks);

	@Accessor("ticksWithoutNectarSinceExitingHive")
	int mobtweaks$getTicksWithoutNectar();
}
