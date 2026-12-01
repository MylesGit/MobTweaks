package com.mobtweaks;

import com.mobtweaks.item.GuanoItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

import java.util.function.Function;

/**
 * Items added by MobTweaks. Registered unconditionally: registries can't change per world, so the
 * config only controls whether mobs drop them, not whether the items exist.
 */
public final class ModItems {
	private ModItems() {}

	/** Same food value as raw cod. */
	public static final Item RAW_CALAMARI = register("raw_calamari",
			new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build());

	/** Same food value as cooked salmon: squid are big, so this is one of the better fish foods. */
	public static final Item COOKED_CALAMARI = register("cooked_calamari",
			new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build());

	/** Dropped by bats; a 3x3 fertilizer that also crafts into gunpowder. */
	public static final Item GUANO = register("guano", GuanoItem::new, new Item.Properties());

	/** Rooted up by pigs in forests. Edible, and brews into the Potion of Luck. */
	public static final Item TRUFFLE = register("truffle",
			new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build());

	/** Rare drop from silverfish killed by a player; brews into the Potion of Haste. */
	public static final Item SILVERFISH_SCALE = register("silverfish_scale", Item::new, new Item.Properties());

	private static Item register(String name, FoodProperties food) {
		return register(name, Item::new, new Item.Properties().food(food));
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, name));
		// The id must be on the Properties before the Item is constructed (1.21.2+), or the constructor throws.
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	/** Forces the static fields above to register. Call once from the mod initializer. */
	public static void init() {}
}
