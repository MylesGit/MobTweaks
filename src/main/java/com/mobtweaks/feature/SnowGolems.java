package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Snow golem tweaks.
 *
 * <ul>
 *   <li><b>Re-heading:</b> use a carved pumpkin on a sheared snow golem to put its head back. The pumpkin
 *       is used up, except in creative mode.</li>
 *   <li><b>Snowball damage:</b> snowballs thrown by snow golems hurt hostile mobs. Players' snowballs stay
 *       harmless, and golem snowballs never hurt players, villagers, pets or other non-hostile mobs that
 *       wander into the line of fire. Blazes already take vanilla snowball damage and are left alone.</li>
 * </ul>
 */
public final class SnowGolems {
	private SnowGolems() {}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!MobTweaks.config().snowGolems.pumpkinReheading
					|| player.isSpectator()
					|| !(entity instanceof SnowGolem golem)
					|| golem.hasPumpkin()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.CARVED_PUMPKIN)) {
				return InteractionResult.PASS;
			}
			// The callback runs on both sides: the client just swings the hand, the server makes the change.
			if (level instanceof ServerLevel) {
				golem.setPumpkin(true);
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Called at the end of {@code Snowball.onHitEntity}, after vanilla's (zero-damage) hit. */
	public static void onSnowballHit(Snowball snowball, EntityHitResult hit) {
		MobTweaksConfig.SnowGolems cfg = MobTweaks.config().snowGolems;
		if (cfg.snowballDamage <= 0 || !(snowball.level() instanceof ServerLevel level)) {
			return;
		}
		Entity owner = snowball.getOwner();
		Entity target = hit.getEntity();
		if (owner == null || owner.getType() != VanillaRefs.SNOW_GOLEM
				|| !(target instanceof Enemy) || target.getType() == VanillaRefs.BLAZE) {
			return;
		}
		// Vanilla's 0-damage hit has just started the target's hurt cooldown at 0, so this full amount still lands.
		target.hurtServer(level, snowball.damageSources().thrown(snowball, owner), cfg.snowballDamage);
	}
}
