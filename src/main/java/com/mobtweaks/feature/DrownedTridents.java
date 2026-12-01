package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;

/**
 * Drowned drop their tridents more often: {@code drowned.tridentDropPercent} (default 15%) instead of
 * vanilla's 8.5%. Looting still adds on top, the vanilla way.
 *
 * <p>Set as each drowned loads, so it covers new spawns and drowned already in the world, and follows the
 * config if it's changed later. A trident a drowned picked up from a player is "preserved" (it always
 * drops) and is left alone. How often drowned spawn with a trident is unchanged.
 */
public final class DrownedTridents {
	private DrownedTridents() {}

	/** Vanilla's default equipment drop chance. */
	private static final float VANILLA = 0.085f;

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() != VanillaRefs.DROWNED || !(entity instanceof Mob drowned)) return;
			if (!drowned.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.TRIDENT)) return;
			if (drowned.getDropChances().isPreserved(EquipmentSlot.MAINHAND)) return;

			float target = Math.max(VANILLA, MobTweaks.config().drowned.tridentDropPercent / 100f);
			if (drowned.getDropChances().byEquipment(EquipmentSlot.MAINHAND) != target) {
				drowned.setDropChance(EquipmentSlot.MAINHAND, target);
			}
		});
	}
}
