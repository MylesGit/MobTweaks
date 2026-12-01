package com.mobtweaks.client;

import com.mobtweaks.VanillaRefs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.model.animal.llama.LlamaModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.LlamaRenderer;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.LlamaRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;

/** Client-only setup: extra render layers, and optional integrations with client mods. */
public final class MobTweaksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Saddled llamas show their saddle. Drawn like vanilla draws horse saddles (an equipment layer), on the
		// llama decoration model that carpets use; the texture comes from the saddle equipment asset's
		// "llama_body" layer (assets/minecraft/equipment/saddle.json).
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if ((entityType == VanillaRefs.LLAMA || entityType == VanillaRefs.TRADER_LLAMA) && renderer instanceof LlamaRenderer llama) {
				helper.register(new SimpleEquipmentLayer<LlamaRenderState, LlamaModel, LlamaModel>(llama, context.getEquipmentRenderer(),
						EquipmentClientInfo.LayerType.LLAMA_BODY, state -> ((LlamaSaddleState) state).mobtweaks$getSaddle(),
						new LlamaModel(context.bakeLayer(ModelLayers.LLAMA_DECOR)),
						new LlamaModel(context.bakeLayer(ModelLayers.LLAMA_BABY_DECOR))));
			}
		});

		if (FabricLoader.getInstance().isModLoaded("entity_model_features")) {
			EmfCompat.register();
		}
	}
}
