package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModItems;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Set;

/**
 * Squid and glow squid drop calamari.
 *
 * The drop itself is data-driven: {@code data/mobtweaks/loot_table/entities/squid_calamari.json} gives
 * 1-2 raw calamari, +1 per Looting level, cooked when the squid is on fire or killed with Fire Aspect.
 * Here we append one pool to the vanilla squid and glow squid tables that points at that table, so the
 * vanilla ink drops stay untouched and other mods or data packs can still edit those tables.
 *
 * The config toggle is checked on every drop (MODIFY_DROPS), so switching it off works immediately.
 */
public final class Calamari {
	private Calamari() {}

	private static final ResourceKey<LootTable> CALAMARI_DROPS = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "entities/squid_calamari"));

	private static final Set<ResourceKey<LootTable>> SQUID_TABLES = Set.of(
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("minecraft", "entities/squid")),
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("minecraft", "entities/glow_squid")));

	public static void register() {
		ModItems.init();

		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			// Only the built-in tables: if a data pack replaced the squid tables, respect its choice.
			if (source.isBuiltin() && SQUID_TABLES.contains(key)) {
				tableBuilder.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(CALAMARI_DROPS)));
			}
		});

		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (MobTweaks.config().squid.dropCalamari) {
				return;
			}
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity != null && (entity.getType() == VanillaRefs.SQUID || entity.getType() == VanillaRefs.GLOW_SQUID)) {
				drops.removeIf(stack -> stack.is(ModItems.RAW_CALAMARI) || stack.is(ModItems.COOKED_CALAMARI));
			}
		});

		// Creative inventory: right after the other cooked fish.
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output ->
				output.insertAfter(Items.COOKED_SALMON, ModItems.RAW_CALAMARI, ModItems.COOKED_CALAMARI));
	}
}
