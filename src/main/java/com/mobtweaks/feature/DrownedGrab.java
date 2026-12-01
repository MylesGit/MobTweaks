package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Drowned drag swimmers under. When an adult drowned lands a melee hit on a player who is swimming, it may
 * grab hold and pull them down for a few seconds.
 *
 * <ul>
 *   <li><b>Break free:</b> hit the drowned that's holding you, or get out of the water.</li>
 *   <li><b>Grab chance and length</b> scale with difficulty: Easy 25% / 2 s, Normal 50% / 3 s, Hard 75% / 4 s.</li>
 *   <li><b>Conduit Power or Dolphin's Grace</b> halves the hold, so conduits and dolphins make the sea safer.</li>
 *   <li>Players in boats aren't in the water, so they can't be grabbed. Tridents thrown from range don't grab.</li>
 *   <li>Each drowned can grab once every 10 seconds, and a player is held by one drowned at a time.</li>
 * </ul>
 *
 * <p>Toggle: {@code drowned.dragUnder} in the config (on by default).
 *
 * <p>Cost: one check per hit taken by a player; the per-tick work runs only while someone is actually held.
 */
public final class DrownedGrab {
	private DrownedGrab() {}

	private static final int COOLDOWN_TICKS = 200;
	private static final double MAX_DISTANCE_SQR = 6.0 * 6.0;
	private static final double PULL_STRENGTH = 0.25;
	private static final double MAX_PULL = 0.3;
	private static final double SINK = 0.05;

	private static final class Grab {
		final LivingEntity drowned;
		int ticksLeft;

		Grab(LivingEntity drowned, int ticksLeft) {
			this.drowned = drowned;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final Map<ServerPlayer, Grab> grabs = new WeakHashMap<>();
	private static final Map<Entity, Long> cooldowns = new WeakHashMap<>();

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			Entity attacker = source.getEntity();
			if (attacker == null) return;

			// The held player hits back: break free.
			if (entity.getType() == VanillaRefs.DROWNED && attacker instanceof ServerPlayer player) {
				Grab grab = grabs.get(player);
				if (grab != null && grab.drowned == entity) release(player, grab, true);
				return;
			}

			// A drowned hits a swimmer in melee: maybe grab.
			if (blocked || damageTaken <= 0) return;
			if (!(entity instanceof ServerPlayer player)) return;
			if (attacker.getType() != VanillaRefs.DROWNED || source.getDirectEntity() != attacker) return;
			if (!(attacker instanceof LivingEntity drowned) || drowned.isBaby()) return;
			tryGrab(player, drowned);
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (grabs.isEmpty()) return;
			Iterator<Map.Entry<ServerPlayer, Grab>> it = grabs.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<ServerPlayer, Grab> entry = it.next();
				if (!tick(entry.getKey(), entry.getValue())) {
					it.remove();
				}
			}
		});
	}

	private static void tryGrab(ServerPlayer player, LivingEntity drowned) {
		if (!MobTweaks.config().drowned.dragUnder) return;
		if (grabs.containsKey(player) || !canBeHeld(player) || !drowned.isInWater()) return;
		if (!(player.level() instanceof ServerLevel level)) return;

		Difficulty difficulty = level.getDifficulty();
		int chance;
		int ticks;
		switch (difficulty) {
			case EASY -> { chance = 25; ticks = 40; }
			case NORMAL -> { chance = 50; ticks = 60; }
			case HARD -> { chance = 75; ticks = 80; }
			default -> { return; }
		}

		long now = level.getGameTime();
		Long readyAt = cooldowns.get(drowned);
		if (readyAt != null && now < readyAt) return;
		if (drowned.getRandom().nextInt(100) >= chance) return;

		if (player.hasEffect(MobEffects.CONDUIT_POWER) || player.hasEffect(MobEffects.DOLPHINS_GRACE)) {
			ticks /= 2;
		}

		cooldowns.put(drowned, now + COOLDOWN_TICKS);
		grabs.put(player, new Grab(drowned, ticks));
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DROWNED_AMBIENT_WATER, SoundSource.HOSTILE, 1.2f, 0.7f);
		actionBar(player, "message.mobtweaks.drowned_grab");
	}

	private static boolean canBeHeld(ServerPlayer player) {
		return player.isAlive() && player.isInWater() && !player.isCreative() && !player.isSpectator() && !player.isPassenger();
	}

	/** Returns false when the grab is over. */
	private static boolean tick(ServerPlayer player, Grab grab) {
		LivingEntity drowned = grab.drowned;
		if (!MobTweaks.config().drowned.dragUnder // turned off mid-grab: let go at once
				|| --grab.ticksLeft <= 0
				|| !canBeHeld(player)
				|| !drowned.isAlive() || drowned.isRemoved()
				|| drowned.level() != player.level()
				|| drowned.distanceToSqr(player) > MAX_DISTANCE_SQR) {
			return false;
		}

		// The drowned sinks, and the player is hauled toward a point just above it (it holds you by the legs).
		Vec3 dv = drowned.getDeltaMovement();
		drowned.setDeltaMovement(dv.x * 0.5, Math.min(dv.y, -SINK * 1.5), dv.z * 0.5);

		Vec3 anchor = drowned.position().add(0, drowned.getBbHeight() * 0.6, 0);
		Vec3 pull = anchor.subtract(player.position()).scale(PULL_STRENGTH);
		if (pull.length() > MAX_PULL) pull = pull.normalize().scale(MAX_PULL);
		Vec3 old = player.getDeltaMovement();
		player.setDeltaMovement(old.x * 0.4 + pull.x, Math.min(old.y * 0.4 + pull.y, 0) - SINK, old.z * 0.4 + pull.z);
		player.hurtMarked = true; // sync the new motion to the client

		if (player.level() instanceof ServerLevel level) {
			if (grab.ticksLeft % 4 == 0) {
				level.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getY() + 0.5, player.getZ(), 4, 0.3, 0.4, 0.3, 0.05);
			}
			if (grab.ticksLeft % 20 == 0) {
				level.playSound(null, drowned.getX(), drowned.getY(), drowned.getZ(), SoundEvents.DROWNED_SWIM, SoundSource.HOSTILE, 1.0f, 0.8f);
			}
		}
		return true;
	}

	private static void release(ServerPlayer player, Grab grab, boolean brokeFree) {
		grabs.remove(player);
		if (!brokeFree || !(player.level() instanceof ServerLevel level)) return;

		// Kick away: a short upward push so the player can make for the surface.
		Vec3 away = player.position().subtract(grab.drowned.position());
		Vec3 flat = new Vec3(away.x, 0, away.z);
		if (flat.lengthSqr() > 1.0e-4) flat = flat.normalize().scale(0.3);
		player.setDeltaMovement(flat.x, 0.45, flat.z);
		player.hurtMarked = true;
		level.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getY() + 0.3, player.getZ(), 12, 0.4, 0.3, 0.4, 0.1);
		actionBar(player, "message.mobtweaks.drowned_free");
	}

	/** Shows a line above the hotbar. Sent as the packet directly, since the player helper was renamed in 26.x. */
	private static void actionBar(ServerPlayer player, String key) {
		if (!MobTweaks.config().drowned.showMessages) return;
		player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable(key)));
	}
}
