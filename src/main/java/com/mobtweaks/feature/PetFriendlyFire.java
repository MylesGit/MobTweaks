package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;

/**
 * Players can't hurt their own pets.
 *
 * Any damage caused by a pet's owner is cancelled: melee, sweeping edge, arrows, tridents, thrown
 * potions and so on. "Pets" means every ownable animal: wolves, cats and parrots, plus tamed horses,
 * donkeys, mules, llamas and camels. Other players can still hurt your pets (use team settings for
 * that), and your pets can still be hurt by mobs, falls, lava and the like.
 *
 * Optionally, the owner can still hurt their pet while sneaking.
 */
public final class PetFriendlyFire {
	private PetFriendlyFire() {}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			MobTweaksConfig.Pets cfg = MobTweaks.config().pets;
			if (!cfg.noFriendlyFire || !(entity instanceof OwnableEntity pet)) {
				return true;
			}
			Entity attacker = source.getEntity();
			if (attacker == null) {
				return true;
			}
			LivingEntity owner = pet.getOwner();
			if (owner == null || !owner.getUUID().equals(attacker.getUUID())) {
				return true;
			}
			return cfg.allowWhenSneaking && attacker.isShiftKeyDown();
		});
	}
}
