package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Adult zombies take less knockback.
 *
 * Adults of the zombie family ({@code #mobtweaks:knockback_resistant_zombies}: zombies, husks, drowned
 * and zombie villagers) get +0.3 knockback resistance, so hits push them back 70% as far. Babies keep
 * vanilla knockback. It uses the same knockback-resistance attribute as netherite armor, so it stacks with
 * armor the vanilla way (capped at full resistance) and shows up in {@code /attribute}. Explosion knockback
 * uses a separate attribute and is unchanged.
 *
 * The modifier is saved with the entity, and it's re-applied (or removed, for babies) whenever a zombie
 * loads, so existing zombies pick it up too, including zombies saved with an older value. Data packs can change which mobs count via the tag.
 */
public final class ZombieKnockback {
	private ZombieKnockback() {}

	public static final TagKey<EntityType<?>> ZOMBIES = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "knockback_resistant_zombies"));

	private static final Identifier MODIFIER_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "adult_zombie_knockback_resistance");
	private static final double RESISTANCE = 0.3;

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof LivingEntity living)
					|| !BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(living.getType()).is(ZOMBIES)) {
				return;
			}
			AttributeInstance resistance = living.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
			if (resistance == null) {
				return;
			}
			if (living.isBaby()) {
				resistance.removeModifier(MODIFIER_ID);
			} else {
				// Replace rather than skip, so zombies saved with an older value get the current one.
				resistance.addOrReplacePermanentModifier(
						new AttributeModifier(MODIFIER_ID, RESISTANCE, AttributeModifier.Operation.ADD_VALUE));
			}
		});
	}
}
