package com.mobtweaks;

import com.mobtweaks.block.FishRoeBlock;
import com.mobtweaks.block.SpiderEggSacBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Function;

/** Blocks added by MobTweaks, with their block items. */
public final class ModBlocks {
	private ModBlocks() {}

	public static final Block SPIDER_EGG_SAC = register("spider_egg_sac", SpiderEggSacBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOL)
					.strength(0.5F)
					.sound(SoundType.WOOL)
					.noOcclusion()
					.randomTicks()
					.pushReaction(PushReaction.DESTROY));

	public static final Item SPIDER_EGG_SAC_ITEM = registerItem("spider_egg_sac", SPIDER_EGG_SAC);

	/** Laid by schools in shallow water; hatches into fish. No item: it can't be picked up or placed. */
	public static final Block FISH_ROE = register("fish_roe", FishRoeBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_ORANGE)
					.noCollision()
					.instabreak()
					.sound(SoundType.FROGSPAWN)
					.noOcclusion()
					.pushReaction(PushReaction.DESTROY));

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, name));
		// The id must be on the Properties before the Block is constructed (1.21.2+).
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static Item registerItem(String name, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, name));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
	}

	/** Forces the static fields above to register. Call once from the mod initializer. */
	public static void init() {}
}
