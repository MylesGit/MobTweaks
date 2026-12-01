package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Sheep don't drop wool on death.
 *
 * Done on the final drop list (Fabric's MODIFY_DROPS) rather than by editing loot tables, so it works
 * for every wool color and keeps working if a data pack restructures the sheep tables. Only death drops
 * are touched: they are the only sheep loot rolled with a damage source. Shearing (and anything else
 * without a damage source) still gives wool.
 *
 * The listener is always registered and checks the config on every drop, so the setting can be
 * toggled in-game without a restart.
 */
public final class SheepWool {
	private SheepWool() {}

	public static void register() {
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (!MobTweaks.config().sheepWool.noWoolOnDeath) {
				return;
			}
			if (!context.hasParameter(LootContextParams.DAMAGE_SOURCE)) {
				return;
			}
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity == null || entity.getType() != VanillaRefs.SHEEP) {
				return;
			}
			drops.removeIf(stack -> stack.is(VanillaRefs.WOOL));
		});
	}
}
