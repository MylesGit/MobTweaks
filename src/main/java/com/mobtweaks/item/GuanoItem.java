package com.mobtweaks.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Guano: a strong fertilizer. One use applies a bone-meal effect to every plant in the 3x3 area around
 * the clicked block. Clicking farmland or the ground also reaches the crops or grass one block up.
 */
public class GuanoItem extends Item {
	/** Vanilla's level event for the green bone-meal particles and sound. */
	private static final int PLANT_GROWTH_EVENT = 1505;

	public GuanoItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos center = context.getClickedPos();
		boolean grewAnything = false;

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos column = center.offset(dx, 0, dz);
				// Try the clicked layer first, then one block up (crops on farmland, plants on grass).
				for (BlockPos pos : new BlockPos[] {column, column.above()}) {
					// growCrop uses up the stack it's given, so hand it a throwaway bone meal.
					if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos)) {
						grewAnything = true;
						if (level instanceof ServerLevel) {
							level.levelEvent(PLANT_GROWTH_EVENT, pos, 15);
						}
						break;
					}
				}
			}
		}

		if (!grewAnything) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			context.getItemInHand().consume(1, context.getPlayer());
		}
		return InteractionResult.SUCCESS;
	}
}
