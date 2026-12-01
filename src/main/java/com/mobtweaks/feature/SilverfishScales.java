package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModItems;
import com.mobtweaks.ModPotions;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;

/**
 * Silverfish scales and the Potion of Haste.
 *
 * Silverfish killed by a player sometimes drop a scale ({@code data/mobtweaks/loot_table/entities/
 * silverfish_scale.json}: 20%, more with Looting). Scales brew into Haste, filling a gap in vanilla
 * brewing, which has no Haste potion. That gives windswept hills (infested stone) and strongholds a
 * resource worth hunting, and makes mining and building speed something you can prepare for.
 *
 * Brewing (26.2 brewing is code-registered; data-driven brewing only arrives in 26.3):
 * <ul>
 *   <li>Awkward Potion + Silverfish Scale = Potion of Haste (3:00)</li>
 *   <li>Haste + Redstone = Haste, extended (8:00)</li>
 *   <li>Haste + Glowstone Dust = Haste II (1:30)</li>
 * </ul>
 * Splash, lingering and tipped-arrow versions follow automatically from vanilla's container recipes.
 */
public final class SilverfishScales {
	private SilverfishScales() {}

	private static final ResourceKey<LootTable> SILVERFISH_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath("minecraft", "entities/silverfish"));
	private static final ResourceKey<LootTable> SCALE_DROPS = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "entities/silverfish_scale"));

	public static void register() {
		ModItems.init();
		ModPotions.init();

		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (source.isBuiltin() && key.equals(SILVERFISH_TABLE)) {
				tableBuilder.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(SCALE_DROPS)));
			}
		});

		FabricPotionBrewingBuilder.BUILD.register(builder -> {
			builder.addMix(Potions.AWKWARD, ModItems.SILVERFISH_SCALE, ModPotions.HASTE);
			builder.addMix(ModPotions.HASTE, Items.REDSTONE, ModPotions.LONG_HASTE);
			builder.addMix(ModPotions.HASTE, Items.GLOWSTONE_DUST, ModPotions.STRONG_HASTE);
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output ->
				output.insertAfter(Items.PHANTOM_MEMBRANE, ModItems.SILVERFISH_SCALE));
	}
}
