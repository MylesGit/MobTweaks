package com.mobtweaks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

/**
 * Vanilla objects looked up by id rather than by class/constant.
 *
 * Mojang has been moving entity classes into subpackages (1.21.11, 26.1) and EntityType constants
 * around, so comparing {@code entity.getType()} against registry lookups keeps this mod independent of
 * where {@code Pig}, {@code Sheep}, {@code Cat}, {@code Creeper} and {@code EnderMan} live in a given version.
 */
public final class VanillaRefs {
	private VanillaRefs() {}

	public static final EntityType<?> PIG = entityType("pig");
	public static final EntityType<?> SHEEP = entityType("sheep");
	public static final EntityType<?> CAT = entityType("cat");
	public static final EntityType<?> CREEPER = entityType("creeper");
	public static final EntityType<?> ENDERMAN = entityType("enderman");
	public static final EntityType<?> SQUID = entityType("squid");
	public static final EntityType<?> GLOW_SQUID = entityType("glow_squid");
	public static final EntityType<?> CAVE_SPIDER = entityType("cave_spider");
	public static final EntityType<?> SNOW_GOLEM = entityType("snow_golem");
	public static final EntityType<?> BLAZE = entityType("blaze");
	public static final EntityType<?> WOLF = entityType("wolf");
	public static final EntityType<?> FOX = entityType("fox");
	public static final EntityType<?> SPIDER = entityType("spider");
	public static final EntityType<?> POLAR_BEAR = entityType("polar_bear");
	public static final EntityType<?> LLAMA = entityType("llama");
	public static final EntityType<?> TRADER_LLAMA = entityType("trader_llama");
	public static final EntityType<?> DROWNED = entityType("drowned");
	public static final EntityType<?> RABBIT = entityType("rabbit");
	public static final EntityType<?> COW = entityType("cow");
	public static final EntityType<?> CHICKEN = entityType("chicken");
	public static final EntityType<?> WITCH = entityType("witch");
	public static final EntityType<?> SHULKER = entityType("shulker");
	public static final EntityType<?> IRON_GOLEM = entityType("iron_golem");
	public static final EntityType<?> SLIME = entityType("slime");
	public static final EntityType<?> SILVERFISH = entityType("silverfish");
	public static final EntityType<?> MOOSHROOM = entityType("mooshroom");
	public static final EntityType<?> HORSE = entityType("horse");
	public static final EntityType<?> DONKEY = entityType("donkey");
	public static final EntityType<?> MULE = entityType("mule");
	public static final EntityType<?> COD = entityType("cod");
	public static final EntityType<?> SALMON = entityType("salmon");
	public static final EntityType<?> TROPICAL_FISH = entityType("tropical_fish");
	public static final EntityType<?> PUFFERFISH = entityType("pufferfish");
	public static final EntityType<?> DOLPHIN = entityType("dolphin");
	public static final EntityType<?> AXOLOTL = entityType("axolotl");
	public static final EntityType<?> GUARDIAN = entityType("guardian");
	public static final EntityType<?> ELDER_GUARDIAN = entityType("elder_guardian");
	public static final EntityType<?> PHANTOM = entityType("phantom");

	public static final TagKey<Item> WOOL = TagKey.create(Registries.ITEM, mc("wool"));

	public static final TagKey<DamageType> IS_EXPLOSION = TagKey.create(Registries.DAMAGE_TYPE, mc("is_explosion"));

	public static TagKey<Biome> biomeTag(String path) {
		return TagKey.create(Registries.BIOME, mc(path));
	}

	private static EntityType<?> entityType(String path) {
		Identifier id = mc(path);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			throw new IllegalStateException("MobTweaks: vanilla entity type " + id + " is not registered");
		}
		return BuiltInRegistries.ENTITY_TYPE.getValue(id);
	}

	private static Identifier mc(String path) {
		return Identifier.fromNamespaceAndPath("minecraft", path);
	}
}
