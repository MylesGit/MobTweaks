package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Witches support the monsters around them ({@code witches.covens}). Once every 3 seconds at most (the same pace
 * as its attacks, and not while drinking), a witch throws one splash potion at something within 8 blocks that it
 * can see, in this order:
 * <ol>
 *   <li><b>A hurt witch</b> (missing 4 or more health, most hurt first): Healing if she's low (8 health or less),
 *       otherwise Regeneration. If an undead mob is close enough to be splashed, Regeneration instead of Healing,
 *       because instant health damages undead.</li>
 *   <li><b>Another hostile monster in a fight</b> (it has a target) that doesn't already have Strength:
 *       Strength, so it hits harder. Witches never heal other monsters. Creepers and mobs holding a bow or
 *       crossbow are skipped, since Strength only boosts melee.</li>
 * </ol>
 * Like any splash potion, it also hits whoever is standing next to the target, you included: get close to a
 * buffed zombie at the wrong moment and you get the Strength too.
 *
 * <p>Vanilla witches already heal raiders during a raid; this adds the same care between witches anywhere, so
 * two witches together are a real fight: take one down fast, or break their line of sight.
 *
 * <p>Hook: {@code MobMixin} at the end of {@code Mob.serverAiStep} (Witch doesn't override it). Each witch looks
 * for a hurt ally once a second (staggered); everything else returns after one type check. The throw copies
 * vanilla's {@code Witch.performRangedAttack}: same aim, speed, spread and sound.
 */
public final class Witches {
	private Witches() {}

	private static final int CHECK_INTERVAL = 20;
	private static final int HEAL_COOLDOWN = 60;
	private static final double COVEN_RADIUS = 8.0;
	/** An ally missing at least this much health is worth a potion. */
	private static final float HURT_THRESHOLD = 4.0F;
	/** At or below this health the ally gets Healing instead of Regeneration. */
	private static final float LOW_HEALTH = 8.0F;
	/** How far from its target a splash potion's effect reaches (vanilla uses a 4-block box). */
	private static final double SPLASH_REACH = 4.0;

	/** Game time each witch can next throw a potion. */
	private static final Map<Mob, Long> nextHeal = new WeakHashMap<>();

	/** Every mob, every tick (end of {@code Mob.serverAiStep}). */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.WITCH || (mob.tickCount + mob.getId()) % CHECK_INTERVAL != 0) return;
		if (!MobTweaks.config().witches.covens || !mob.isAlive() || !(mob.level() instanceof ServerLevel level)) return;
		// Drinking: the witch holds the potion in her main hand.
		if (mob.getMainHandItem().is(Items.POTION)) return;
		long now = level.getGameTime();
		Long ready = nextHeal.get(mob);
		if (ready != null && now < ready) return;

		Mob ally = mostHurtAlly(level, mob);
		if (ally != null) {
			boolean healing = ally.getHealth() <= LOW_HEALTH && !undeadNear(level, ally);
			throwAt(level, mob, ally, healing ? Potions.HEALING : Potions.REGENERATION);
			nextHeal.put(mob, now + HEAL_COOLDOWN);
			return;
		}
		Mob fighter = fighterToStrengthen(level, mob);
		if (fighter != null) {
			throwAt(level, mob, fighter, Potions.STRENGTH);
			nextHeal.put(mob, now + HEAL_COOLDOWN);
		}
	}

	/** An undead mob within a splash potion's reach of {@code target} (instant health would hurt it). */
	private static boolean undeadNear(ServerLevel level, Mob target) {
		return !level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(SPLASH_REACH, 2.0, SPLASH_REACH),
				e -> e.isAlive() && BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(e.getType()).is(EntityTypeTags.UNDEAD)).isEmpty();
	}

	/** The nearest hostile monster (not a witch) that's fighting, fights in melee, and lacks Strength. */
	private static Mob fighterToStrengthen(ServerLevel level, Mob witch) {
		Mob best = null;
		double bestDistance = COVEN_RADIUS * COVEN_RADIUS;
		for (Mob other : level.getEntitiesOfClass(Mob.class, witch.getBoundingBox().inflate(COVEN_RADIUS),
				m -> m != witch && m instanceof Enemy && m.getType() != VanillaRefs.WITCH && m.isAlive())) {
			if (other.getTarget() == null || other.hasEffect(MobEffects.STRENGTH) || other.getType() == VanillaRefs.CREEPER) continue;
			ItemStack held = other.getMainHandItem();
			if (held.is(Items.BOW) || held.is(Items.CROSSBOW)) continue;
			double d = other.distanceToSqr(witch);
			if (d < bestDistance && witch.hasLineOfSight(other)) {
				bestDistance = d;
				best = other;
			}
		}
		return best;
	}

	private static Mob mostHurtAlly(ServerLevel level, Mob witch) {
		Mob best = null;
		float bestMissing = HURT_THRESHOLD;
		for (Mob other : level.getEntitiesOfClass(Mob.class, witch.getBoundingBox().inflate(COVEN_RADIUS),
				m -> m != witch && m.getType() == VanillaRefs.WITCH && m.isAlive())) {
			float missing = other.getMaxHealth() - other.getHealth();
			if (missing >= bestMissing && other.distanceToSqr(witch) <= COVEN_RADIUS * COVEN_RADIUS && witch.hasLineOfSight(other)) {
				bestMissing = missing;
				best = other;
			}
		}
		return best;
	}

	/** Same throw as vanilla's {@code Witch.performRangedAttack}. */
	private static void throwAt(ServerLevel level, Mob witch, Mob target, Holder<Potion> potion) {
		witch.getLookControl().setLookAt(target, 30.0F, 30.0F);
		Vec3 motion = target.getDeltaMovement();
		double dx = target.getX() + motion.x - witch.getX();
		double dy = target.getEyeY() - 1.1 - witch.getY();
		double dz = target.getZ() + motion.z - witch.getZ();
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, potion);
		Projectile.spawnProjectileUsingShoot(ThrownSplashPotion::new, level, stack, witch, dx, dy + horizontal * 0.2, dz, 0.75F, 8.0F);
		if (!witch.isSilent()) {
			level.playSound(null, witch.getX(), witch.getY(), witch.getZ(), SoundEvents.WITCH_THROW, witch.getSoundSource(),
					1.0F, 0.8F + witch.getRandom().nextFloat() * 0.4F);
		}
	}
}
