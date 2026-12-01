package com.mobtweaks;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;

/**
 * Potions added by MobTweaks. Vanilla has no Haste potion; Haste only comes from beacons and conduits.
 * Durations follow vanilla's pattern (like Swiftness): 3:00, extended 8:00, level II 1:30.
 *
 * All three share the base name "haste", so their names come from the "...effect.haste" translation keys,
 * the same way vanilla's long and strong variants share their base potion's name.
 */
public final class ModPotions {
	private ModPotions() {}

	public static final Holder<Potion> HASTE = register("haste", new MobEffectInstance(MobEffects.HASTE, 3600, 0));
	public static final Holder<Potion> LONG_HASTE = register("long_haste", new MobEffectInstance(MobEffects.HASTE, 9600, 0));
	public static final Holder<Potion> STRONG_HASTE = register("strong_haste", new MobEffectInstance(MobEffects.HASTE, 1800, 1));

	private static Holder<Potion> register(String id, MobEffectInstance effect) {
		return Registry.registerForHolder(BuiltInRegistries.POTION,
				Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, id), new Potion("haste", effect));
	}

	/** Forces the static fields above to register. Call once from the mod initializer. */
	public static void init() {}
}
