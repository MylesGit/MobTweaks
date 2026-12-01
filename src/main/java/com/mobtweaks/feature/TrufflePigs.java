package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.ModItems;
import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Truffle pigs: pigs in forests occasionally root a truffle out of the soil, like real truffle pigs.
 *
 * <ul>
 *   <li>Every 30 seconds, an adult pig standing on {@code #mobtweaks:truffle_soil} (dirt, grass, podzol,
 *       coarse and rooted dirt, moss) rolls for a truffle: about 1 in 6 in forest biomes
 *       ({@code #minecraft:is_forest}), 1 in 3 in truffle-rich ones ({@code #mobtweaks:truffle_rich}: dark
 *       forests, pale gardens, old-growth taigas). Elsewhere, never. On average a pig in a dark forest finds
 *       one every couple of minutes; lead or tempt one through the woods to go truffle hunting.</li>
 *   <li>The pig snuffles (its own ambient sound), soil sprays up, and the truffle drops at its feet.</li>
 *   <li>Truffles are edible, and Awkward Potion + Truffle brews vanilla's Potion of Luck, which otherwise
 *       can't be brewed in survival. Luck improves fishing catches and loot rolls. Splash, lingering and
 *       tipped-arrow versions follow automatically.</li>
 * </ul>
 * Driven from {@code MobMixin} ({@code Mob.customServerAiStep}); the check is staggered per pig.
 */
public final class TrufflePigs {
	private TrufflePigs() {}

	public static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, id("truffle_soil"));
	public static final TagKey<Biome> RICH_BIOMES = TagKey.create(Registries.BIOME, id("truffle_rich"));
	private static final TagKey<Biome> FORESTS = VanillaRefs.biomeTag("is_forest");

	private static final int CHECK_INTERVAL = 600; // 30 seconds
	private static final int FOREST_ODDS = 6;
	private static final int RICH_ODDS = 3;

	public static void register() {
		ModItems.init();

		FabricPotionBrewingBuilder.BUILD.register(builder ->
				builder.addMix(Potions.AWKWARD, ModItems.TRUFFLE, Potions.LUCK));

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output ->
				output.insertAfter(ModItems.SILVERFISH_SCALE, ModItems.TRUFFLE));
	}

	/** Called every server AI step for every mob; cheap checks first. */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.PIG || mob.isBaby()
				|| (mob.tickCount + mob.getId()) % CHECK_INTERVAL != 0
				|| !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		BlockPos ground = mob.blockPosition().below();
		BlockState soil = level.getBlockState(ground);
		if (!soil.is(SOIL)) {
			return;
		}
		Holder<Biome> biome = level.getBiome(mob.blockPosition());
		int odds = biome.is(RICH_BIOMES) ? RICH_ODDS : biome.is(FORESTS) ? FOREST_ODDS : 0;
		if (odds == 0 || mob.getRandom().nextInt(odds) != 0) {
			return;
		}
		mob.playAmbientSound();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil),
				mob.getX(), mob.getY() + 0.1, mob.getZ(), 14, 0.25, 0.05, 0.25, 0.08);
		mob.spawnAtLocation(level, new ItemStack(ModItems.TRUFFLE));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, path);
	}
}
