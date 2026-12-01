package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Squid and glow squid.
 *
 * <ul>
 *   <li><b>Ink clouds</b> ({@code squid.inkClouds}): a squid hurt in water leaves a cloud of ink about 5 blocks
 *       across for 3 seconds. Players inside are blinded, and mobs inside the cloud, or hunting something inside
 *       it, lose their target. Like a real squid's ink, it covers the escape.</li>
 *   <li><b>Glow ink flares</b> ({@code squid.glowInkFlares}): a hurt glow squid instead lets out a cloud of
 *       glowing ink that makes every mob within 12 blocks glow for 5 seconds, visible through walls. No
 *       blindness.</li>
 *   <li><b>Jet escape</b> ({@code squid.jetEscape}): a hurt squid shoots away from its attacker in three strong
 *       pulses (about 0.6 seconds apart), then goes back to vanilla swimming.</li>
 *   <li><b>Day and night migration</b> ({@code squid.dayNightMigration}): like real squid, regular squid stay
 *       within a few blocks of the bottom by day and rise to within a few blocks of the surface at night. Glow
 *       squid, which live in dark water anyway, are left alone.</li>
 *   <li><b>Breeding</b> ({@code squid.breeding}): feed two adult squid (or two glow squid) raw cod and they swim
 *       together and have a baby, which grows up like other baby mobs. Fed and bred squid don't despawn, so a
 *       squid pen keeps its squid. 5-minute cooldown, like animals.</li>
 * </ul>
 *
 * <p>How movement is changed without a squid mixin: vanilla squid set their velocity at the end of each AI
 * step, and it's used for the next tick's move. This class adjusts that velocity at the end of the level tick
 * (after every entity has ticked), so the change is what the squid moves by next tick, and vanilla then sets
 * a fresh velocity again. Only loaded squid are tracked (load/unload events).
 *
 * <p>Cost: clouds and jets only exist for a few seconds after a hit. Migration rescans the water column every
 * 2 seconds per squid (staggered) and otherwise just adds a small vertical push each tick.
 */
public final class Squids {
	private Squids() {}

	private static final int CLOUD_TICKS = 60;
	private static final double CLOUD_RADIUS = 2.5;
	/** Mobs this close to a cloud are checked for hunting something inside it. */
	private static final double CLOUD_REACH = 8.0;
	private static final int CLOUD_COOLDOWN = 40;
	private static final double FLARE_RADIUS = 12.0;
	private static final int FLARE_TICKS = 100;

	private static final int JET_PULSES = 3;
	private static final int JET_PULSE_LENGTH = 12;
	private static final int JET_THRUST_TICKS = 5;
	private static final double JET_SPEED = 0.6;
	private static final double JET_FADE = 0.7;

	private static final int COLUMN_SCAN_INTERVAL = 40;
	private static final int COLUMN_SCAN_RANGE = 24;
	private static final double MIGRATION_PUSH = 0.02;
	private static final double DAY_MAX_ABOVE_FLOOR = 4.0;
	private static final double NIGHT_MAX_BELOW_SURFACE = 3.0;

	private static final int LOVE_TICKS = 600;
	private static final int BREEDING_COOLDOWN = 6000;
	private static final double PARTNER_RADIUS = 8.0;
	private static final double MATE_DISTANCE = 1.5;
	private static final double SEEK_PUSH = 0.04;

	/** What this class tracks for each loaded squid. */
	private static final class State {
		// Jet escape.
		int jetFrame = -1;
		Vec3 jetDir = Vec3.ZERO;
		Entity jetFrom;
		// Migration: distance to floor and surface, rescanned every 2 seconds. Infinity = not found in range;
		// surfaceAbove is -1 under a solid roof (a cave), where there's nothing to rise toward.
		double floorBelow = Double.POSITIVE_INFINITY;
		double surfaceAbove = Double.POSITIVE_INFINITY;
		// Breeding.
		long loveUntil;
		// Ink.
		long nextInk;
	}

	private record Cloud(ServerLevel level, Vec3 centre, long until, boolean glow) {}

	private static final Map<Mob, State> squids = new WeakHashMap<>();
	private static final List<Cloud> clouds = new ArrayList<>();

	private static MobTweaksConfig.Squid cfg() {
		return MobTweaks.config().squid;
	}

	private static boolean isSquid(Entity entity) {
		return entity.getType() == VanillaRefs.SQUID || entity.getType() == VanillaRefs.GLOW_SQUID;
	}

	private static boolean isGlow(Entity entity) {
		return entity.getType() == VanillaRefs.GLOW_SQUID;
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (isSquid(entity) && entity instanceof Mob squid) squids.putIfAbsent(squid, new State());
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Mob squid) squids.remove(squid);
		});

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (!isSquid(entity) || !(entity instanceof Mob squid) || !squid.isAlive() || damageTaken <= 0
					|| !squid.isInWater() || !(squid.level() instanceof ServerLevel level)) {
				return;
			}
			State state = squids.computeIfAbsent(squid, s -> new State());
			Entity attacker = source.getEntity();
			onHurt(level, squid, state, attacker);
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!cfg().breeding || player.isSpectator() || !isSquid(entity) || !(entity instanceof AgeableMob squid)
					|| squid.isBaby() || !squid.isInWater()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.COD)) return InteractionResult.PASS;
			if (level instanceof ServerLevel server) {
				State state = squids.computeIfAbsent(squid, s -> new State());
				if (squid.getAge() != 0 || state.loveUntil > server.getGameTime()) return InteractionResult.PASS;
				state.loveUntil = server.getGameTime() + LOVE_TICKS;
				squid.setPersistenceRequired();
				stack.consume(1, player);
				hearts(server, squid, 5);
			}
			return InteractionResult.SUCCESS;
		});

		ServerTickEvents.END_LEVEL_TICK.register(Squids::tick);
	}

	// ================================================================ ink and jets

	private static void onHurt(ServerLevel level, Mob squid, State state, Entity attacker) {
		long now = level.getGameTime();
		boolean glow = isGlow(squid);
		if (now >= state.nextInk && (glow ? cfg().glowInkFlares : cfg().inkClouds)) {
			state.nextInk = now + CLOUD_COOLDOWN;
			Vec3 centre = squid.position().add(0, squid.getBbHeight() * 0.5, 0);
			clouds.add(new Cloud(level, centre, now + CLOUD_TICKS, glow));
			inkParticles(level, centre, glow, 40);
			if (glow) {
				flare(level, squid, centre);
			} else if (attacker instanceof Player player && player.distanceToSqr(centre) < 4.0 * 4.0) {
				blind(player); // a squid hit at arm's length inks its attacker
			}
		}
		if (cfg().jetEscape && state.jetFrame < 0) {
			state.jetFrame = 0;
			state.jetFrom = attacker;
		}
	}

	/** Glow ink: every mob nearby glows for a few seconds, through walls. */
	private static void flare(ServerLevel level, Mob squid, Vec3 centre) {
		AABB area = new AABB(centre, centre).inflate(FLARE_RADIUS);
		for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, area,
				e -> e instanceof Mob && e != squid && e.isAlive() && e.distanceToSqr(centre) <= FLARE_RADIUS * FLARE_RADIUS)) {
			other.addEffect(new MobEffectInstance(MobEffects.GLOWING, FLARE_TICKS, 0, false, false));
		}
	}

	private static void blind(Player player) {
		player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
	}

	private static void inkParticles(ServerLevel level, Vec3 at, boolean glow, int count) {
		ParticleOptions ink = glow ? ParticleTypes.GLOW_SQUID_INK : ParticleTypes.SQUID_INK;
		level.sendParticles(ink, at.x, at.y, at.z, count, CLOUD_RADIUS * 0.4, CLOUD_RADIUS * 0.4, CLOUD_RADIUS * 0.4, 0.01);
	}

	/** A cloud's effect, every 5 ticks while it lasts. */
	private static void tickCloud(Cloud cloud) {
		ServerLevel level = cloud.level();
		Vec3 c = cloud.centre();
		inkParticles(level, c, cloud.glow(), 12);
		if (cloud.glow()) return; // glow ink is a flare, not a smokescreen
		double r2 = CLOUD_RADIUS * CLOUD_RADIUS;
		AABB reach = new AABB(c, c).inflate(CLOUD_REACH);
		for (Player player : level.getEntitiesOfClass(Player.class, new AABB(c, c).inflate(CLOUD_RADIUS))) {
			if (!player.isSpectator() && player.distanceToSqr(c) <= r2) blind(player);
		}
		for (Mob mob : level.getEntitiesOfClass(Mob.class, reach, Entity::isAlive)) {
			LivingEntity target = mob.getTarget();
			if (target == null) continue;
			if (mob.distanceToSqr(c) <= r2 || target.distanceToSqr(c) <= r2) mob.setTarget(null);
		}
	}

	/** The jet's push for this tick, or false when the jet is over. */
	private static boolean tickJet(ServerLevel level, Mob squid, State state) {
		int pulse = state.jetFrame / JET_PULSE_LENGTH;
		int frame = state.jetFrame % JET_PULSE_LENGTH;
		if (pulse >= JET_PULSES || !squid.isInWater()) return false;
		RandomSource random = squid.getRandom();
		if (frame == 0) {
			// Aim each pulse away from the attacker (or straight on if it's gone), a little off-line.
			Vec3 away = state.jetFrom != null && state.jetFrom.isAlive()
					? squid.position().subtract(state.jetFrom.position())
					: (state.jetDir.lengthSqr() > 0 ? state.jetDir : new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5));
			away = away.add((random.nextDouble() - 0.5) * 0.4, (random.nextDouble() - 0.5) * 0.4, (random.nextDouble() - 0.5) * 0.4);
			Vec3 dir = clearDirection(level, squid, away.normalize());
			if (dir == null) return false; // cornered
			state.jetDir = dir;
			level.sendParticles(ParticleTypes.BUBBLE, squid.getX(), squid.getY() + squid.getBbHeight() * 0.5, squid.getZ(),
					8, 0.2, 0.2, 0.2, 0.05);
		}
		if (frame < JET_THRUST_TICKS) {
			double scale = squid.isBaby() ? 0.6 : 1.0;
			squid.setDeltaMovement(state.jetDir.scale(JET_SPEED * scale * Math.pow(JET_FADE, frame)));
		}
		state.jetFrame++;
		return true;
	}

	/** The given direction if there's water 2 blocks that way; else the same direction kept level; else null. */
	private static Vec3 clearDirection(ServerLevel level, Mob squid, Vec3 dir) {
		Vec3 mid = squid.position().add(0, squid.getBbHeight() * 0.5, 0);
		if (isWater(level, mid.add(dir.scale(2)))) return dir;
		Vec3 flat = new Vec3(dir.x, 0, dir.z);
		if (flat.lengthSqr() < 1.0e-4) return null;
		flat = flat.normalize();
		return isWater(level, mid.add(flat.scale(2))) ? flat : null;
	}

	private static boolean isWater(ServerLevel level, Vec3 at) {
		return level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER);
	}

	// ================================================================ the level tick

	private static void tick(ServerLevel level) {
		long now = level.getGameTime();

		if (!clouds.isEmpty()) {
			for (Iterator<Cloud> it = clouds.iterator(); it.hasNext(); ) {
				Cloud cloud = it.next();
				if (cloud.level() != level) continue;
				if (now >= cloud.until()) it.remove();
				else if (now % 5 == 0) tickCloud(cloud);
			}
		}

		if (squids.isEmpty()) return;
		MobTweaksConfig.Squid cfg = cfg();
		boolean night = level.isDarkOutside();
		List<Mob> inLove = null;
		for (Map.Entry<Mob, State> entry : squids.entrySet()) {
			Mob squid = entry.getKey();
			if (squid.level() != level || !squid.isAlive() || squid.isRemoved()) continue;
			State state = entry.getValue();

			if (state.jetFrame >= 0) {
				if (tickJet(level, squid, state)) continue; // the jet overrides everything else this tick
				state.jetFrame = -1;
				state.jetFrom = null;
			}
			if (!squid.isInWater()) continue;

			if (state.loveUntil > now) {
				if (inLove == null) inLove = new ArrayList<>();
				inLove.add(squid);
			}

			if (cfg.dayNightMigration && !isGlow(squid)) migrate(level, squid, state, night);
		}

		if (inLove != null) {
			if (cfg.breeding) pairUp(level, inLove);
			else for (Mob squid : inLove) squids.get(squid).loveUntil = 0;
		}
	}

	// ================================================================ migration

	private static void migrate(ServerLevel level, Mob squid, State state, boolean night) {
		if ((squid.tickCount + squid.getId()) % COLUMN_SCAN_INTERVAL == 0) scanColumn(level, squid, state);
		double push = 0;
		if (night) {
			// Rise toward the surface, but not under a cave roof.
			if (state.surfaceAbove > NIGHT_MAX_BELOW_SURFACE) push = MIGRATION_PUSH; // includes "too deep to see"
		} else {
			if (state.floorBelow != Double.POSITIVE_INFINITY && state.floorBelow > DAY_MAX_ABOVE_FLOOR) push = -MIGRATION_PUSH;
			else if (state.floorBelow == Double.POSITIVE_INFINITY) push = -MIGRATION_PUSH; // very deep: just sink
		}
		if (push != 0) {
			Vec3 v = squid.getDeltaMovement();
			squid.setDeltaMovement(v.x, v.y + push, v.z);
		}
	}

	private static void scanColumn(ServerLevel level, Mob squid, State state) {
		BlockPos pos = squid.blockPosition();
		state.floorBelow = Double.POSITIVE_INFINITY;
		for (int d = 1; d <= COLUMN_SCAN_RANGE; d++) {
			BlockPos p = pos.below(d);
			if (!level.getFluidState(p).is(FluidTags.WATER)) {
				state.floorBelow = squid.getY() - (p.getY() + 1);
				break;
			}
		}
		state.surfaceAbove = Double.POSITIVE_INFINITY;
		for (int d = 1; d <= COLUMN_SCAN_RANGE; d++) {
			BlockPos p = pos.above(d);
			if (!level.getFluidState(p).is(FluidTags.WATER)) {
				// Only open air counts as the surface.
				state.surfaceAbove = level.getBlockState(p).isAir() ? p.getY() - (squid.getY() + squid.getBbHeight()) : -1;
				break;
			}
		}
	}

	// ================================================================ breeding

	private static void pairUp(ServerLevel level, List<Mob> inLove) {
		for (Mob squid : inLove) {
			State state = squids.get(squid);
			if (state == null || state.loveUntil <= level.getGameTime()) continue; // already paired this tick
			Mob partner = null;
			double best = PARTNER_RADIUS * PARTNER_RADIUS;
			for (Mob other : inLove) {
				State os = squids.get(other);
				if (other == squid || other.getType() != squid.getType() || os == null || os.loveUntil <= level.getGameTime()) continue;
				double d = other.distanceToSqr(squid);
				if (d < best) {
					best = d;
					partner = other;
				}
			}
			if (partner == null) {
				if (squid.tickCount % 20 == 0) hearts(level, squid, 1);
				continue;
			}
			if (best > MATE_DISTANCE * MATE_DISTANCE) {
				// Swim toward each other.
				Vec3 toward = partner.position().subtract(squid.position()).normalize().scale(SEEK_PUSH);
				squid.setDeltaMovement(squid.getDeltaMovement().add(toward));
				if (squid.tickCount % 20 == 0) hearts(level, squid, 1);
				continue;
			}
			breed(level, squid, partner);
			state.loveUntil = 0;
			squids.get(partner).loveUntil = 0;
		}
	}

	private static void breed(ServerLevel level, Mob parent, Mob partner) {
		EntityType<?> type = parent.getType();
		Entity created = type.create(level, EntitySpawnReason.BREEDING);
		if (!(created instanceof AgeableMob baby)) return;
		baby.setBaby(true);
		baby.setPersistenceRequired();
		baby.snapTo((parent.getX() + partner.getX()) / 2, (parent.getY() + partner.getY()) / 2,
				(parent.getZ() + partner.getZ()) / 2, parent.getRandom().nextFloat() * 360.0F, 0.0F);
		level.addFreshEntityWithPassengers(baby);
		if (parent instanceof AgeableMob a) a.setAge(BREEDING_COOLDOWN);
		if (partner instanceof AgeableMob b) b.setAge(BREEDING_COOLDOWN);
		parent.setPersistenceRequired();
		partner.setPersistenceRequired();
		hearts(level, baby, 7);
	}

	private static void hearts(ServerLevel level, Entity at, int count) {
		level.sendParticles(ParticleTypes.HEART, at.getX(), at.getY() + at.getBbHeight() + 0.2, at.getZ(), count, 0.3, 0.2, 0.3, 0.0);
	}
}
