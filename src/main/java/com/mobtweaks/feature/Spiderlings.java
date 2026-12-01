package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.ModBlocks;
import com.mobtweaks.VanillaRefs;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.function.Predicate;

/**
 * Baby spiders ("spiderlings").
 *
 * <p>Sizes: every spider (adult or baby) gets a saved scale modifier of -0.2, so adults are 80% of vanilla
 * size. A spiderling has a further -0.45 on top, for 35% of vanilla size. Both are re-applied when a spider
 * loads, so spiders saved with older sizes update.
 *
 * <p>A spiderling is a regular spider with four permanent attribute modifiers. Those modifiers are both
 * the look and the marker:
 * <ul>
 *   <li>an extra -0.45 scale, so it renders and collides tiny, with no new model needed,</li>
 *   <li>3 health instead of 16, 1 attack damage instead of 2, and 20% faster.</li>
 * </ul>
 * Attribute modifiers are saved with the entity, so spiderlings stay spiderlings across reloads. Growing
 * up just removes the modifiers. Each spiderling keeps a saved age (a data attachment) and grows up once it
 * reaches its own grow-up time: the configured minutes, varied by up to 20% either way per spiderling (taken
 * from its UUID, so nothing else needs saving). A brood hatched together grows up over a few minutes rather
 * than all at once, and none grows up early. Age only counts while the spiderling is loaded, like vanilla
 * baby animals.
 *
 * <p>Where spiderlings come from:
 * <ul>
 *   <li><b>Spider egg sacs</b> ({@code SpiderEggSacBlock}), placed on dark cave floors and in mineshaft
 *       corridors. A sac hatches when a player comes close or breaks it (Silk Touch picks it up instead).</li>
 *   <li><b>Mother spiders:</b> a naturally spawned spider sometimes brings a small brood.</li>
 *   <li><b>Spawn eggs:</b> using a spider spawn egg on a spider spawns a spiderling, the way spawn eggs
 *       make baby zombies.</li>
 *   <li><b>Bursting broods:</b> a rare (configurable, 5% by default) chance that an adult spider killed by
 *       a player bursts open, releasing 3-5 spiderlings.</li>
 * </ul>
 * Spiderlings drop no loot, so egg sacs can't be farmed for string.
 */
public final class Spiderlings {
	private Spiderlings() {}

	private static final Identifier ADULT_SCALE_ID = id("spider_scale");
	private static final double ADULT_SCALE = -0.2;       // all spiders: 80% of vanilla size
	private static final double SPIDERLING_SCALE = -0.45; // spiderlings on top of that: 35% of vanilla size
	/** Spiderling health: vanilla spiders have 16, spiderlings 3 (one and a half hearts). */
	private static final double SPIDERLING_HEALTH = -13.0;
	private static final int DEATH_BROOD_MIN = 3;
	private static final int DEATH_BROOD_MAX = 5;
	private static final BlockParticleOption SILK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState());

	private static final Identifier SCALE_ID = id("spiderling_scale");
	private static final Identifier HEALTH_ID = id("spiderling_health");
	private static final Identifier DAMAGE_ID = id("spiderling_damage");
	private static final Identifier SPEED_ID = id("spiderling_speed");

	private static final Identifier EGG_SAC_FEATURE_MODIFICATION = id("spider_egg_sacs");
	private static final ResourceKey<PlacedFeature> EGG_SAC_FEATURE = ResourceKey.create(Registries.PLACED_FEATURE,
			id("spider_egg_sac"));

	/** How close (blocks) a player must come to make an egg sac hatch. */
	public static final double HATCH_RADIUS = 4.0;
	/** Ticks between an egg sac's proximity checks. */
	public static final int EGG_SAC_CHECK_DELAY = 20;

	private static final int GROWTH_CHECK_INTERVAL = 600; // 30 seconds
	/** Each spiderling's grow-up time is the configured minutes times a factor in this range. */
	private static final double GROWTH_VARIATION = 0.2;

	/** Ticks a spiderling has spent loaded since hatching, counted in 30-second steps. Saved with the spider. */
	public static final AttachmentType<Integer> AGE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "spiderling_age"),
			builder -> builder.persistent(Codec.INT));

	public static void register() {
		ModBlocks.init();

		// Sizes: shrink every spider, and bring spiderlings saved with an older size up to date.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.getType() != VanillaRefs.SPIDER || !(entity instanceof LivingEntity spider)) {
				return;
			}
			AttributeInstance scale = spider.getAttribute(Attributes.SCALE);
			if (scale == null) {
				return;
			}
			scale.addOrReplacePermanentModifier(new AttributeModifier(ADULT_SCALE_ID, ADULT_SCALE, AttributeModifier.Operation.ADD_VALUE));
			if (scale.hasModifier(SCALE_ID)) {
				scale.addOrReplacePermanentModifier(new AttributeModifier(SCALE_ID, SPIDERLING_SCALE, AttributeModifier.Operation.ADD_VALUE));
				// Spiderlings saved with an older health value update too.
				AttributeInstance health = spider.getAttribute(Attributes.MAX_HEALTH);
				if (health != null) {
					health.addOrReplacePermanentModifier(new AttributeModifier(HEALTH_ID, SPIDERLING_HEALTH, AttributeModifier.Operation.ADD_VALUE));
					if (spider.getHealth() > spider.getMaxHealth()) spider.setHealth(spider.getMaxHealth());
				}
			}
		});

		// Bursting broods: rarely, an adult spider killed by a player releases spiderlings.
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim.getType() != VanillaRefs.SPIDER || isSpiderling(victim)
					|| !(source.getEntity() instanceof Player) || !(victim.level() instanceof ServerLevel level)) {
				return;
			}
			if (victim.getRandom().nextInt(100) >= MobTweaks.config().spiderlings.deathBroodChancePercent) {
				return;
			}
			RandomSource random = victim.getRandom();
			int brood = DEATH_BROOD_MIN + random.nextInt(DEATH_BROOD_MAX - DEATH_BROOD_MIN + 1);
			for (int i = 0; i < brood; i++) {
				spawnSpiderling(level,
						victim.getX() + (random.nextDouble() - 0.5),
						victim.getY() + 0.1,
						victim.getZ() + (random.nextDouble() - 0.5),
						EntitySpawnReason.TRIGGERED);
			}
			level.sendParticles(SILK, victim.getX(), victim.getY() + 0.4, victim.getZ(), 24, 0.4, 0.3, 0.4, 0.05);
			victim.playSound(SoundEvents.SPIDER_AMBIENT, 1.5F, 2.0F);
		});

		// Egg sacs on dark cave floors, read from config when a world loads.
		Predicate<BiomeSelectionContext> biomes = BiomeSelectors.foundInOverworld()
				.and(BiomeSelectors.excludeByKey(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK));
		BiomeModifications.create(EGG_SAC_FEATURE_MODIFICATION).add(ModificationPhase.ADDITIONS,
				context -> MobTweaks.config().spiderlings.eggSacs && biomes.test(context),
				context -> context.getGenerationSettings().addFeature(
						GenerationStep.Decoration.UNDERGROUND_DECORATION, EGG_SAC_FEATURE));

		// Spiderlings drop nothing.
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity instanceof LivingEntity living && isSpiderling(living)) {
				drops.clear();
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output ->
				output.insertAfter(Items.COBWEB, ModBlocks.SPIDER_EGG_SAC_ITEM));

		// Spider spawn egg on a spider -> spiderling, like a zombie egg on a zombie makes a baby zombie.
		// Vanilla does nothing here, because spiders have no baby form.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (player.isSpectator() || entity.getType() != VanillaRefs.SPIDER) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.SPIDER_SPAWN_EGG)) {
				return InteractionResult.PASS;
			}
			// Runs on both sides: the client just swings the hand, the server spawns the spiderling.
			if (level instanceof ServerLevel serverLevel) {
				Mob spiderling = spawnSpiderling(serverLevel, entity.getX(), entity.getY(), entity.getZ(),
						EntitySpawnReason.SPAWN_ITEM_USE);
				if (spiderling != null) {
					Component name = stack.get(DataComponents.CUSTOM_NAME);
					if (name != null) {
						spiderling.setCustomName(name);
					}
					stack.consume(1, player);
				}
			}
			return InteractionResult.SUCCESS;
		});
	}

	// ---- Spiderling state --------------------------------------------------------------------------

	public static boolean isSpiderling(LivingEntity entity) {
		if (entity.getType() != VanillaRefs.SPIDER) {
			return false;
		}
		AttributeInstance scale = entity.getAttribute(Attributes.SCALE);
		return scale != null && scale.hasModifier(SCALE_ID);
	}

	private static void makeSpiderling(Mob spider) {
		AttributeInstance scale = spider.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.addOrReplacePermanentModifier(new AttributeModifier(SCALE_ID, SPIDERLING_SCALE, AttributeModifier.Operation.ADD_VALUE));
		}
		addModifier(spider, Attributes.MAX_HEALTH, HEALTH_ID, SPIDERLING_HEALTH, AttributeModifier.Operation.ADD_VALUE);
		addModifier(spider, Attributes.ATTACK_DAMAGE, DAMAGE_ID, -1.0, AttributeModifier.Operation.ADD_VALUE);
		addModifier(spider, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		spider.setHealth(spider.getMaxHealth());
	}

	private static void growUp(Mob spider) {
		removeModifier(spider, Attributes.SCALE, SCALE_ID);
		removeModifier(spider, Attributes.MAX_HEALTH, HEALTH_ID);
		removeModifier(spider, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
		removeModifier(spider, Attributes.MOVEMENT_SPEED, SPEED_ID);
		spider.setHealth(spider.getMaxHealth());
		spider.removeAttached(AGE);
	}

	/** This spiderling's own grow-up time in ticks: the configured minutes, varied +-20% by its UUID. */
	private static int growUpTicks(Mob spider) {
		long bits = spider.getUUID().getLeastSignificantBits();
		double unit = (bits >>> 11) * 0x1.0p-53; // 0..1, fixed for this spiderling
		double factor = 1.0 - GROWTH_VARIATION + 2 * GROWTH_VARIATION * unit;
		return (int) (MobTweaks.config().spiderlings.growUpMinutes * 1200 * factor);
	}

	private static void addModifier(Mob mob, Holder<Attribute> attribute, Identifier id, double amount,
			AttributeModifier.Operation operation) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null && !instance.hasModifier(id)) {
			instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
		}
	}

	private static void removeModifier(Mob mob, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.removeModifier(id);
		}
	}

	/**
	 * Spawns one spiderling and returns it (null if the spider couldn't be created). It skips the usual
	 * spawn setup, so it never becomes a spider jockey.
	 */
	private static Mob spawnSpiderling(ServerLevel level, double x, double y, double z, EntitySpawnReason reason) {
		Entity entity = VanillaRefs.SPIDER.create(level, reason);
		if (!(entity instanceof Mob spider)) {
			return null;
		}
		spider.snapTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
		makeSpiderling(spider);
		level.addFreshEntityWithPassengers(spider);
		return spider;
	}

	// ---- Hooks ---------------------------------------------------------------------------------------

	/** Called at the start of {@code Mob.customServerAiStep}: spiderlings age, and grow up when old enough. */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.SPIDER || (mob.tickCount + mob.getId()) % GROWTH_CHECK_INTERVAL != 0
				|| !isSpiderling(mob)) {
			return;
		}
		Integer saved = mob.getAttached(AGE);
		int age = (saved == null ? 0 : saved) + GROWTH_CHECK_INTERVAL;
		if (age >= growUpTicks(mob)) {
			growUp(mob);
		} else {
			mob.setAttached(AGE, age);
		}
	}

	/** Called at the end of {@code Mob.finalizeSpawn}: a naturally spawned spider may bring a brood. */
	public static void afterFinalizeSpawn(Mob mob, ServerLevelAccessor levelAccessor, EntitySpawnReason reason) {
		MobTweaksConfig.Spiderlings cfg = MobTweaks.config().spiderlings;
		if (!cfg.motherSpiders || reason != EntitySpawnReason.NATURAL || mob.getType() != VanillaRefs.SPIDER
				|| isSpiderling(mob) || mob.getRandom().nextInt(100) >= cfg.motherChancePercent) {
			return;
		}
		ServerLevel level = levelAccessor.getLevel();
		RandomSource random = mob.getRandom();
		int brood = cfg.broodMin + random.nextInt(cfg.broodMax - cfg.broodMin + 1);
		for (int i = 0; i < brood; i++) {
			spawnSpiderling(level,
					mob.getX() + random.nextDouble() - 0.5,
					mob.getY(),
					mob.getZ() + random.nextDouble() - 0.5,
					EntitySpawnReason.NATURAL);
		}
	}

	/** An egg sac's scheduled check: hatches if a player (not creative or spectator) is close. */
	public static boolean playerNearEggSac(ServerLevel level, BlockPos pos) {
		return level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				HATCH_RADIUS, EntitySelector.NO_CREATIVE_OR_SPECTATOR) != null;
	}

	/** Releases a clutch of spiderlings from an egg sac at {@code pos}. */
	public static void hatch(ServerLevel level, BlockPos pos) {
		MobTweaksConfig.Spiderlings cfg = MobTweaks.config().spiderlings;
		RandomSource random = level.getRandom();
		int clutch = cfg.eggSacHatchMin + random.nextInt(cfg.eggSacHatchMax - cfg.eggSacHatchMin + 1);
		for (int i = 0; i < clutch; i++) {
			spawnSpiderling(level,
					pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
					pos.getY() + 0.1,
					pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
					EntitySpawnReason.TRIGGERED);
		}
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, path);
	}
}
