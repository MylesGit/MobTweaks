package com.mobtweaks;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;

/** Sounds added by MobTweaks (files under assets/mobtweaks/sounds, listed in sounds.json). */
public final class ModSounds {
	private ModSounds() {}

	/**
	 * A wolf pack leader's howl. Vanilla's wolf sounds became per-variant sets with no howl, so MobTweaks
	 * ships its own (synthesized) howl. Variable range: at volume 4 it carries about 64 blocks.
	 */
	public static final SoundEvent WOLF_PACK_HOWL = register("wolf_pack.howl");

	private static SoundEvent register(String name) {
		Identifier id = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, ResourceKey.create(Registries.SOUND_EVENT, id),
				SoundEvent.createVariableRangeEvent(id));
	}

	/** Forces the static fields above to register. Call once from the mod initializer. */
	public static void init() {}
}
