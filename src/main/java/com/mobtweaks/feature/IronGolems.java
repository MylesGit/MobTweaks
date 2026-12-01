package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Ground slam ({@code ironGolems.groundSlam}): when 3 or more hostile mobs crowd within 3.5 blocks of an iron
 * golem, it stops, heaves both arms up over its head (half a second), and brings them crashing down. On impact
 * every hostile mob within 4 blocks takes 3 damage and is thrown
 * back several blocks and slightly up (less for mobs with knockback resistance). Then it has a 5-second
 * cooldown. Players, pets and passive animals are never hit.
 *
 * <p>The animation: the server records when the slam started in a synced data attachment
 * ({@link #SLAM_START}); the client works out how far through the slam each golem is and poses its arms
 * ({@code IronGolemRendererMixin}, {@code IronGolemModelMixin}). Damage lands on the impact frame
 * ({@link #IMPACT_TICK} ticks in), so mobs that leave during the windup escape it.
 *
 * <p>Hook: {@code MobMixin} at the end of {@code Mob.serverAiStep} (IronGolem doesn't override it). Each golem
 * counts nearby hostiles twice a second (staggered); everything else returns after one type check.
 */
public final class IronGolems {
	private IronGolems() {}

	private static final int CHECK_INTERVAL = 10;
	private static final int COOLDOWN = 100;
	private static final int CROWD = 3;
	private static final double CROWD_RADIUS = 3.5;
	private static final double SLAM_RADIUS = 4.0;
	private static final float SLAM_DAMAGE = 3.0F;
	private static final double SLAM_KNOCKBACK = 1.5;
	private static final double SLAM_LIFT = 0.4;
	/** Ticks from the start of a slam to the impact (the windup). */
	public static final int IMPACT_TICK = 10;
	/** Total length of the slam animation, including recovery. */
	public static final int SLAM_LENGTH = 22;

	/** Game time the golem's current slam started. Synced to clients for the animation; not saved. */
	public static final AttachmentType<Long> SLAM_START = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "golem_slam"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

	private static final Map<Mob, Long> nextSlam = new WeakHashMap<>();
	/** Golems mid-slam: game time of the impact. */
	private static final Map<Mob, Long> impactAt = new WeakHashMap<>();

	/** Registers the synced attachment (called on both sides from the mod initializer). */
	public static void register() {
		// Loading the class creates SLAM_START.
	}

	/** Every mob, every tick (end of {@code Mob.serverAiStep}). */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.IRON_GOLEM || !(mob.level() instanceof ServerLevel level)) return;
		long now = level.getGameTime();

		// Mid-slam: hold still, and strike on the impact tick.
		Long impact = impactAt.get(mob);
		if (impact != null) {
			mob.getNavigation().stop();
			if (now >= impact) {
				impactAt.remove(mob);
				if (mob.isAlive()) impact(level, mob);
			}
			return;
		}

		if ((mob.tickCount + mob.getId()) % CHECK_INTERVAL != 0) return;
		if (!MobTweaks.config().ironGolems.groundSlam || !mob.isAlive()) return;
		Long ready = nextSlam.get(mob);
		if (ready != null && now < ready) return;

		if (hostilesWithin(level, mob, CROWD_RADIUS).size() < CROWD) return;

		// Wind up: the clients animate from this start time.
		mob.setAttached(SLAM_START, now);
		mob.getNavigation().stop();
		impactAt.put(mob, now + IMPACT_TICK);
		nextSlam.put(mob, now + COOLDOWN);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1.0F, 0.5F);
	}

	private static List<LivingEntity> hostilesWithin(ServerLevel level, Mob golem, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(radius),
				e -> e instanceof Enemy && e != golem && e.isAlive() && e.distanceToSqr(golem) <= radius * radius);
	}

	/**
	 * Pushes {@code target} away from the golem, the way vanilla knockback does (half the old velocity plus the
	 * push), scaled down by its knockback resistance, with a small hop.
	 */
	private static void throwBack(Mob golem, LivingEntity target) {
		double resistance = 0.0;
		AttributeInstance attribute = target.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (attribute != null) resistance = attribute.getValue();
		double strength = SLAM_KNOCKBACK * Math.max(0.0, 1.0 - resistance);
		if (strength <= 0.0) return;
		Vec3 away = new Vec3(target.getX() - golem.getX(), 0.0, target.getZ() - golem.getZ());
		if (away.lengthSqr() < 1.0e-6) away = new Vec3(1.0, 0.0, 0.0);
		away = away.normalize().scale(strength);
		Vec3 v = target.getDeltaMovement();
		target.setDeltaMovement(v.x / 2.0 + away.x, Math.max(v.y, 0.0) / 2.0 + SLAM_LIFT, v.z / 2.0 + away.z);
	}

	/** The arms hit the ground: damage and throw back every hostile still in range. */
	private static void impact(ServerLevel level, Mob golem) {
		level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.NEUTRAL, 1.5F, 0.6F);
		level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.5F, 1.6F);
		level.sendParticles(ParticleTypes.EXPLOSION, golem.getX(), golem.getY() + 0.2, golem.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.CLOUD, golem.getX(), golem.getY() + 0.1, golem.getZ(), 30, 1.5, 0.1, 1.5, 0.05);
		for (LivingEntity target : hostilesWithin(level, golem, SLAM_RADIUS)) {
			target.hurtServer(level, golem.damageSources().mobAttack(golem), SLAM_DAMAGE);
			throwBack(golem, target);
		}
	}
}
