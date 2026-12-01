package com.mobtweaks.mixin.client;

import com.mobtweaks.client.LlamaSaddleState;
import net.minecraft.client.renderer.entity.LlamaRenderer;
import net.minecraft.client.renderer.entity.state.LlamaRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Copies the llama's saddle into its render state each frame, for the saddle layer to draw. */
@Mixin(LlamaRenderer.class)
public abstract class LlamaRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/equine/Llama;Lnet/minecraft/client/renderer/entity/state/LlamaRenderState;F)V",
			at = @At("TAIL"))
	private void mobtweaks$extractSaddle(Llama llama, LlamaRenderState state, float partialTick, CallbackInfo ci) {
		((LlamaSaddleState) state).mobtweaks$setSaddle(llama.getItemBySlot(EquipmentSlot.SADDLE).copy());
	}
}
