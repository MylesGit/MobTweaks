package com.mobtweaks.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Mod Menu integration: adds a "Configure" button for MobTweaks.
 *
 * Only Mod Menu loads this class, and only on the client. The screen is built with YetAnotherConfigLib.
 * YACL is optional: without it, no factory is returned (Mod Menu then shows no config button), the YACL
 * classes are never loaded, and MobTweaks logs a warning at startup explaining why. The lambda keeps {@link MobTweaksConfigScreen} unlinked until it is called.
 */
public final class MobTweaksModMenu implements ModMenuApi {
	private static final String YACL_MOD_ID = "yet_another_config_lib_v3";

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		if (!FabricLoader.getInstance().isModLoaded(YACL_MOD_ID)) {
			return ModMenuApi.super.getModConfigScreenFactory();
		}
		return parent -> MobTweaksConfigScreen.create(parent);
	}
}
