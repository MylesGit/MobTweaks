package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Molting ({@code chickens.molting}): adult chickens shed a feather now and then, so feathers for arrows and
 * quills don't require killing chickens. Like vanilla's egg timer, each chicken waits a random time between
 * molts: the configured average ({@code chickens.moltIntervalMinutes}, default 15) give or take a third, so
 * 10-20 minutes by default. Never sooner, so a coop gives a steady trickle rather than bursts.
 *
 * <p>Babies don't molt. The timer isn't saved: after a reload each chicken starts a fresh wait.
 *
 * <p>Hook: {@code MobMixin} at the end of {@code Mob.serverAiStep}; each chicken checks its timer once a second
 * (staggered by entity id).
 */
public final class Chickens {
	private Chickens() {}

	private static final int CHECK_INTERVAL = 20;
	/** Each wait is the average times a factor between 1 - VARIATION and 1 + VARIATION. */
	private static final double VARIATION = 1.0 / 3.0;

	/** Game time of each chicken's next molt. */
	private static final Map<Mob, Long> nextMolt = new WeakHashMap<>();

	/** Every mob, every tick (end of {@code Mob.serverAiStep}). */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.CHICKEN || (mob.tickCount + mob.getId()) % CHECK_INTERVAL != 0) return;
		MobTweaksConfig.Chickens cfg = MobTweaks.config().chickens;
		if (!cfg.molting || mob.isBaby() || !(mob.level() instanceof ServerLevel level)) return;
		long now = level.getGameTime();
		Long due = nextMolt.get(mob);
		if (due == null) {
			nextMolt.put(mob, now + waitTicks(mob, cfg));
			return;
		}
		if (now < due) return;
		mob.spawnAtLocation(level, new ItemStack(Items.FEATHER));
		nextMolt.put(mob, now + waitTicks(mob, cfg));
	}

	private static long waitTicks(Mob chicken, MobTweaksConfig.Chickens cfg) {
		double factor = 1.0 - VARIATION + 2 * VARIATION * chicken.getRandom().nextDouble();
		return (long) (cfg.moltIntervalMinutes * 1200 * factor);
	}
}
