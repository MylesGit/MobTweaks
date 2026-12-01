package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Creeper chain reactions: a creeper caught in another creeper's blast lights its own fuse.
 *
 * Normally the blast just damages (usually kills) nearby creepers. Instead, we cancel that damage and
 * call {@link Creeper#ignite()}, the same thing flint and steel does. The creeper hisses, swells for its
 * normal fuse time (1.5 seconds) and explodes, which can set off the next one. A group of creepers
 * goes off in a rolling cascade rather than all at once.
 *
 * Only creeper blasts start a chain. TNT, beds and other explosions hurt creepers as usual, and a
 * creeper fully shielded from the blast by walls isn't affected, because it takes no blast damage.
 * The blast still knocks chained creepers back.
 */
public final class CreeperChain {
	private CreeperChain() {}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!MobTweaks.config().creepers.chainReaction
					|| !(entity instanceof Creeper creeper)
					|| !CreeperItems.isCreeperExplosion(source)) {
				return true;
			}
			creeper.ignite();
			return false;
		});
	}
}
