package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Extra drops: leather, so leather (books, armor, item frames) is easier to get early on, and ink sacs.
 *
 * <ul>
 *   <li><b>Cows and mooshrooms:</b> {@code cows.extraLeather} (default 1), so vanilla's 0-2 becomes 1-3.</li>
 *   <li><b>Horses, donkeys and mules:</b> {@code horses.extraLeather} (default 2), so 0-2 becomes 2-4: bigger
 *       animals, more hide.</li>
 *   <li><b>Squid and glow squid:</b> {@code squid.extraInkSacs} (default 2) more ink sacs (glow ink sacs from
 *       glow squid), so vanilla's 1-3 becomes 3-5.</li>
 * </ul>
 *
 * <p>Added on top of whatever vanilla rolled, and Looting still adds on top. Done on the final drop list (Fabric's MODIFY_DROPS), so
 * it keeps working if a data pack changes the loot tables.
 *
 * <p>Only death drops count, babies drop nothing (as in vanilla), and animals killed by wild predators get
 * nothing extra, because {@link Predators} clears those drops (the predator ate it).
 */
public final class ExtraDrops {
	private ExtraDrops() {}

	public static void register() {
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (!context.hasParameter(LootContextParams.DAMAGE_SOURCE)) return;
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity == null) return;
			int extra = extraFor(entity);
			if (extra <= 0) return;
			var item = itemFor(entity);
			if (Predators.isWildPredator(context.getOptionalParameter(LootContextParams.ATTACKING_ENTITY))) return;

			for (ItemStack stack : drops) {
				if (stack.is(item) && stack.getCount() + extra <= stack.getMaxStackSize()) {
					stack.grow(extra);
					return;
				}
			}
			drops.add(new ItemStack(item, extra));
		});
	}

	private static int extraFor(Entity entity) {
		var type = entity.getType();
		if (type == VanillaRefs.COW || type == VanillaRefs.MOOSHROOM) return MobTweaks.config().cows.extraLeather;
		if (type == VanillaRefs.HORSE || type == VanillaRefs.DONKEY || type == VanillaRefs.MULE) return MobTweaks.config().horses.extraLeather;
		if (type == VanillaRefs.SQUID || type == VanillaRefs.GLOW_SQUID) return MobTweaks.config().squid.extraInkSacs;
		return 0;
	}

	private static net.minecraft.world.item.Item itemFor(Entity entity) {
		var type = entity.getType();
		if (type == VanillaRefs.SQUID) return Items.INK_SAC;
		if (type == VanillaRefs.GLOW_SQUID) return Items.GLOW_INK_SAC;
		return Items.LEATHER;
	}
}
