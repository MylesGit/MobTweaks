package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Polar bears can be bred with fish.
 *
 * Vanilla polar bears have no food item and no breeding behavior. {@code PolarBearMixin} makes the items
 * in {@code #mobtweaks:polar_bear_food} (raw cod and salmon by default) count as food, so feeding works
 * like any other animal: adults fall in love, babies grow faster. It also gives polar bears vanilla's
 * breeding goal, so two bears in love find each other and have a cub.
 *
 * Polar bears also join two existing features without any code here: natural breeding (wild adults
 * occasionally have a cub on their own) and the predator rules (they spare the last few foxes, fox kits,
 * and stay full after a kill).
 */
public final class PolarBears {
	private PolarBears() {}

	public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "polar_bear_food"));

	/** Vanilla breeding goal priority used by most farm animals. */
	public static final int BREED_GOAL_PRIORITY = 2;

	public static boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}
}
