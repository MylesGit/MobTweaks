package com.mobtweaks.feature;

import com.mobtweaks.VanillaRefs;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spiders web you: in a fight, spiders and cave spiders spit a strand of silk that leaves a cobweb where
 * you were standing. Spiderlings don't.
 *
 * <p>The attack is built to be read and reacted to:
 * <ol>
 *   <li><b>Wind-up (half a second):</b> the spider stops, hisses at a high pitch and silk gathers at its
 *       mouth.</li>
 *   <li><b>Shot:</b> it aims at the block you're standing on <i>at that moment</i>, and a strand of cobweb
 *       fragments travels there over a few ticks.</li>
 *   <li><b>Impact:</b> a cobweb lands with the cobweb sound and a burst of silk. If you moved after the
 *       hiss, it misses you, but the web still blocks that spot.</li>
 * </ol>
 *
 * <p>Range 3 to 10 blocks with line of sight. Scales with difficulty: never on Easy; on Normal about every
 * 12-16 seconds per spider; on Hard about every 8-12 seconds. Webs disappear after 5 seconds, so fights
 * don't litter the world (shears, swords and water clear them sooner). Shots and webs in progress are
 * kept in memory; if the world closes mid-shot, a web that already landed stays as a normal cobweb.
 *
 * <p>The decision to shoot is made in {@code MobMixin} ({@code Mob.customServerAiStep}); the wind-up,
 * flight and cleanup run on Fabric's end-of-level-tick event.
 */
public final class SpiderWebs {
	private SpiderWebs() {}

	private static final double MIN_RANGE = 3.0;
	private static final double MAX_RANGE = 10.0;
	private static final int WINDUP_TICKS = 10;
	private static final double STRAND_SPEED = 1.5; // blocks per tick
	private static final int WEB_LIFETIME = 100; // ticks
	private static final int NORMAL_COOLDOWN = 240;
	private static final int HARD_COOLDOWN = 160;
	private static final int COOLDOWN_SPREAD = 80;

	private static final BlockParticleOption SILK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState());

	private static final Map<Mob, Long> nextShot = new WeakHashMap<>();
	private static final Map<ServerLevel, List<Shot>> shots = new WeakHashMap<>();
	private static final Map<ServerLevel, Map<BlockPos, Long>> webs = new WeakHashMap<>();

	/** One web shot in progress. */
	private static final class Shot {
		final Mob spider;
		final LivingEntity target;
		final long fireAt;
		Vec3 from;
		Vec3 aim;
		BlockPos aimBlock;
		long landAt = -1;
		double progress;

		Shot(Mob spider, LivingEntity target, long fireAt) {
			this.spider = spider;
			this.target = target;
			this.fireAt = fireAt;
		}
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			long now = level.getGameTime();
			List<Shot> active = shots.get(level);
			if (active != null && !active.isEmpty()) {
				active.removeIf(shot -> updateShot(level, shot, now));
			}
			Map<BlockPos, Long> pending = webs.get(level);
			if (pending != null && !pending.isEmpty()) {
				pending.entrySet().removeIf(entry -> {
					BlockPos pos = entry.getKey();
					if (entry.getValue() > now || !level.isLoaded(pos)) {
						return false; // not due yet, or its chunk is unloaded: try again later
					}
					if (level.getBlockState(pos).is(Blocks.COBWEB)) {
						level.removeBlock(pos, false);
					}
					return true;
				});
			}
		});
	}

	/** Called every server AI step for every mob; cheap type checks first. Starts a wind-up when ready. */
	public static void serverAiStep(Mob mob) {
		if (mob.getType() != VanillaRefs.SPIDER && mob.getType() != VanillaRefs.CAVE_SPIDER) {
			return;
		}
		if (Spiderlings.isSpiderling(mob) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		Difficulty difficulty = level.getDifficulty();
		if (difficulty == Difficulty.PEACEFUL || difficulty == Difficulty.EASY) {
			return;
		}
		LivingEntity target = mob.getTarget();
		if (!(target instanceof Player player) || player.isCreative() || player.isSpectator()) {
			return;
		}
		long now = level.getGameTime();
		Long ready = nextShot.get(mob);
		if (ready != null && now < ready) {
			return;
		}
		double distanceSq = mob.distanceToSqr(target);
		if (distanceSq < MIN_RANGE * MIN_RANGE || distanceSq > MAX_RANGE * MAX_RANGE || !mob.hasLineOfSight(target)) {
			return;
		}

		int cooldown = difficulty == Difficulty.HARD ? HARD_COOLDOWN : NORMAL_COOLDOWN;
		nextShot.put(mob, now + cooldown + mob.getRandom().nextInt(COOLDOWN_SPREAD));

		// Telegraph: a sharp, high-pitched hiss.
		mob.playSound(SoundEvents.SPIDER_AMBIENT, 1.5F, 1.8F);
		shots.computeIfAbsent(level, key -> new ArrayList<>()).add(new Shot(mob, target, now + WINDUP_TICKS));
	}

	/** Advances one shot; returns true when it's finished (landed or cancelled). */
	private static boolean updateShot(ServerLevel level, Shot shot, long now) {
		Mob spider = shot.spider;
		if (shot.landAt < 0) {
			// Wind-up: the spider holds still while silk gathers at its mouth.
			if (!spider.isAlive() || spider.isRemoved() || !shot.target.isAlive() || shot.target.isRemoved()) {
				return true;
			}
			spider.getNavigation().stop();
			level.sendParticles(SILK, spider.getX(), spider.getEyeY(), spider.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
			if (now < shot.fireAt) {
				return false;
			}
			// Fire at where the target stands right now; moving after the hiss dodges it.
			shot.from = new Vec3(spider.getX(), spider.getEyeY(), spider.getZ());
			shot.aim = shot.target.position();
			shot.aimBlock = shot.target.blockPosition().immutable();
			double distance = shot.from.distanceTo(shot.aim);
			shot.landAt = now + Math.max(2, (long) Math.ceil(distance / STRAND_SPEED));
			return false;
		}

		// Flight: draw the stretch of strand covered this tick.
		double total = Math.max(1.0, shot.landAt - shot.fireAt);
		double next = Math.min(1.0, (now - shot.fireAt + 1) / total);
		for (int i = 0; i < 4; i++) {
			double t = shot.progress + (next - shot.progress) * (i / 4.0);
			level.sendParticles(SILK,
					shot.from.x + (shot.aim.x - shot.from.x) * t,
					shot.from.y + (shot.aim.y + 0.4 - shot.from.y) * t,
					shot.from.z + (shot.aim.z - shot.from.z) * t,
					1, 0.02, 0.02, 0.02, 0.0);
		}
		shot.progress = next;
		if (now < shot.landAt) {
			return false;
		}

		// Impact.
		BlockPos pos = shot.aimBlock;
		if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
			level.setBlock(pos, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
			webs.computeIfAbsent(level, key -> new HashMap<>()).put(pos, now + WEB_LIFETIME);
			SoundType sound = Blocks.COBWEB.defaultBlockState().getSoundType();
			level.playSound((Player) null, pos, sound.getPlaceSound(), SoundSource.HOSTILE,
					sound.getVolume() + 0.5F, sound.getPitch() * 0.8F);
		}
		level.sendParticles(SILK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.05);
		return true;
	}
}
