package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/**
 * Creeper explosions don't destroy items lying on the ground. Blocks still break as usual.
 *
 * Called from {@code ItemEntity.hurtServer}. An explosion damages every entity in range, and for a
 * dropped item that damage destroys it. We cancel that damage when the explosion came from a creeper,
 * plain or charged. TNT, beds, respawn anchors and other explosions keep vanilla behavior. Items are
 * still knocked back by the blast.
 */
public final class CreeperItems {
	private CreeperItems() {}

	/** True means "ignore this damage". */
	public static boolean protect(DamageSource source) {
		return MobTweaks.config().creepers.protectGroundItems && isCreeperExplosion(source);
	}

	/** True when the damage is a blast from a creeper (plain or charged). Also used by {@link CreeperChain}. */
	public static boolean isCreeperExplosion(DamageSource source) {
		return source.is(VanillaRefs.IS_EXPLOSION)
				&& (isCreeper(source.getDirectEntity()) || isCreeper(source.getEntity()));
	}

	private static boolean isCreeper(Entity entity) {
		return entity != null && entity.getType() == VanillaRefs.CREEPER;
	}
}
