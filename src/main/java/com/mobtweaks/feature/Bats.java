package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.ModItems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Bat tweaks.
 *
 * <ul>
 *   <li><b>Guano:</b> roosting bats occasionally drop guano, which falls to the floor below their roost.
 *       Killed bats sometimes drop one too ({@code data/mobtweaks/loot_table/entities/bat_guano.json}).
 *       Guano is a 3x3 fertilizer and crafts into gunpowder with coal or charcoal (data recipe).</li>
 *   <li><b>Fleeing danger:</b> when a hostile mob comes near, bats wake up and fly away from it. A sudden
 *       scatter of bats in a cave means something is lurking.</li>
 * </ul>
 *
 * The per-bat logic runs from {@code BatMixin}, at the start of the bat's own AI step.
 */
public final class Bats {
	private Bats() {}

	private static final ResourceKey<LootTable> BAT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath("minecraft", "entities/bat"));
	private static final ResourceKey<LootTable> GUANO_DROPS = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "entities/bat_guano"));

	/** Vanilla's level event for the bat take-off sound. */
	private static final int BAT_TAKEOFF_EVENT = 1025;
	/** How often (in ticks) each bat looks for danger. */
	private static final int SCAN_INTERVAL = 10;
	/** How far away from the danger a fleeing bat aims. */
	private static final double FLEE_DISTANCE = 10.0;

	public static void register() {
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (source.isBuiltin() && key.equals(BAT_TABLE)) {
				tableBuilder.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(GUANO_DROPS)));
			}
		});

		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (!MobTweaks.config().bats.dropGuano && holder.unwrapKey().map(BAT_TABLE::equals).orElse(false)) {
				drops.removeIf(stack -> stack.is(ModItems.GUANO));
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output ->
				output.insertAfter(Items.BONE_MEAL, ModItems.GUANO));
	}

	/**
	 * Called at the start of {@code Bat.customServerAiStep}. Returns the new flight target, or null to
	 * leave vanilla's target alone.
	 */
	public static BlockPos serverAiStep(Bat bat, ServerLevel level) {
		MobTweaksConfig.Bats cfg = MobTweaks.config().bats;

		if (cfg.dropGuano && bat.isResting()
				&& bat.getRandom().nextInt(cfg.guanoIntervalMinutes * 1200) == 0) {
			bat.spawnAtLocation(level, new ItemStack(ModItems.GUANO));
		}

		if (!cfg.fleeDanger || bat.tickCount % SCAN_INTERVAL != 0) {
			return null;
		}
		AABB area = bat.getBoundingBox().inflate(cfg.fleeRadius);
		List<Mob> threats = level.getEntitiesOfClass(Mob.class, area, mob -> mob instanceof Enemy && mob.isAlive());
		if (threats.isEmpty()) {
			return null;
		}

		Mob nearest = threats.get(0);
		for (Mob threat : threats) {
			if (threat.distanceToSqr(bat) < nearest.distanceToSqr(bat)) {
				nearest = threat;
			}
		}

		if (bat.isResting()) {
			bat.setResting(false);
			if (!bat.isSilent()) {
				level.levelEvent(BAT_TAKEOFF_EVENT, bat.blockPosition(), 0);
			}
		}

		// Aim for a point well away from the threat, slightly randomized so a group scatters.
		Vec3 away = bat.position().subtract(nearest.position());
		if (away.lengthSqr() < 1.0E-4) {
			away = new Vec3(bat.getRandom().nextDouble() - 0.5, 0.0, bat.getRandom().nextDouble() - 0.5);
		}
		away = away.normalize().scale(FLEE_DISTANCE);
		return BlockPos.containing(
				bat.getX() + away.x + bat.getRandom().nextInt(5) - 2,
				bat.getY() + bat.getRandom().nextInt(4) - 1,
				bat.getZ() + away.z + bat.getRandom().nextInt(5) - 2);
	}
}
