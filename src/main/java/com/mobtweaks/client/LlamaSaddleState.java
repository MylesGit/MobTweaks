package com.mobtweaks.client;

import net.minecraft.world.item.ItemStack;

/** Added to {@code LlamaRenderState} so the saddle layer knows what the llama wears in its saddle slot. */
public interface LlamaSaddleState {
	ItemStack mobtweaks$getSaddle();

	void mobtweaks$setSaddle(ItemStack saddle);
}
