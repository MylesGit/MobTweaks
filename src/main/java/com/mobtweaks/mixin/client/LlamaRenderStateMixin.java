package com.mobtweaks.mixin.client;

import com.mobtweaks.client.LlamaSaddleState;
import net.minecraft.client.renderer.entity.state.LlamaRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives the llama render state a saddle slot, next to vanilla's {@code bodyItem} (carpet). */
@Mixin(LlamaRenderState.class)
public abstract class LlamaRenderStateMixin implements LlamaSaddleState {
	@Unique
	private ItemStack mobtweaks$saddle = ItemStack.EMPTY;

	@Override
	public ItemStack mobtweaks$getSaddle() {
		return this.mobtweaks$saddle;
	}

	@Override
	public void mobtweaks$setSaddle(ItemStack saddle) {
		this.mobtweaks$saddle = saddle;
	}
}
