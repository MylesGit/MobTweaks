package com.mobtweaks.feature;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.MobTweaksConfig;
import com.mobtweaks.VanillaRefs;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.mobtweaks.mixin.MobAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Slimes (magma cubes are left alone).
 *
 * <ul>
 *   <li><b>Merging</b> ({@code slimes.merging}): in a fight, small and medium slimes deliberately regroup. A
 *       slime that's fighting picks the nearest free slime of the same size within 8 blocks as a partner; the
 *       two call out with a squelch, leave a dripping trail and hop straight at each other. When they touch they
 *       start to fuse: for 4 seconds they press together and quiver while a bridge of slime thickens between
 *       them and the squelching rises in pitch. Then they become one slime of the next size (two small make a
 *       medium, two medium make a large). Hitting either one during the fuse tears them apart, and both wait 10
 *       seconds before trying again; kill one before they meet and the other goes back to fighting.
 *       Fresh pieces wait 2 seconds before regrouping, a slime that just merged waits 10 seconds before it can
 *       merge again, and a pair that hasn't met within 10 seconds gives up (fusing doesn't count toward that). Calm
 *       slimes never merge.</li>
 *   <li><b>Ranching</b> ({@code slimes.ranching}): feed slimeballs to a slime and it grows: 2 slimeballs take a
 *       small slime to medium, 4 more take it to large. Reaching large by feeding, or feeding a large slime, keeps
 *       it well fed for 10 minutes (it gives off happy particles). A large slime that's already well fed and
 *       already trusts you refuses more slimeballs (a puff of smoke), so none are wasted, and a well-fed large slime buds off its first
 *       small slime after 1-2 minutes and another every 3-5 minutes after that (not when 12 or more slimes are
 *       already within 8 blocks). Fed slimes and buds don't despawn, so a slime pen works anywhere, not just in
 *       slime chunks and swamps. They're still hostile: build the pen first. Slimes vanish in Peaceful.</li>
 * </ul>
 *
 * <p><b>Trust</b> ({@code slimes.trust}): every slime keeps its own list of players it trusts. A
 * slime never targets a player it trusts and never hurts them, touch damage included. Slimes grow fond of whoever
 * feeds them: each slimeball calms the slime toward its feeder for a while (15 seconds after the first, 30
 * after the second), and the third wins its trust for good. A slime that buds off a ranch slime trusts everyone
 * who fed that parent, from birth, like fox kits trust the players who bred them. Trust carries through merging (the merged slime trusts everyone either one
 * did) and splitting (the pieces keep the trust). Hitting a slime that trusts you makes it forget you, turn on
 * you, and stop passing trust in you on to its buds; you'd have to raise new ones. In multiplayer, a pen is
 * friendly only to the players who raised it.
 *
 * <p><b>Guaranteed slimeball</b> ({@code slimes.guaranteedSlimeball}): a small slime always drops at least one
 * slimeball when it dies (vanilla drops 0-2, so a run of empty kills can happen). Looting still raises the
 * maximum. Added to the drops with Fabric's {@code LootTableEvents.MODIFY_DROPS}, so data packs that change the
 * slime loot table still apply first.
 *
 * <p><b>Size</b> ({@code slimes.smallSizePercent}, {@code mediumSizePercent}, {@code largeSizePercent}; defaults
 * 100, 100, 85): each slime size can be scaled separately, hitbox included. By default only large slimes are a
 * bit smaller than vanilla.
 *
 * <p><b>Synced hopping</b> ({@code slimes.syncedHopping}): calm slimes hop on a shared rhythm and gradually fall
 * into step with the slimes around them, until a group bounces in unison ({@link CalmHopGoal}).
 *
 * <p><b>Greeting the rancher</b> ({@code slimes.greetRancher}): slimes that trust you hop over with a happy
 * squelch when you come back after 30 seconds away, and follow you while you hold slimeballs
 * ({@link RancherGoal}).
 *
 * <p><b>Sleeping</b> ({@code slimes.sleepAtNight}): calm slimes doze off after dark and stop hopping; a sleeping
 * slime won't notice you unless you come within 4 blocks (1.5 sneaking) or hit it ({@link SleepGoal}).
 *
 * <p><b>Call and answer</b> ({@code slimes.callAndAnswer}): calm slimes squelch now and then, and others nearby
 * answer at their own pitch.
 *
 * <p><b>Leads</b> ({@code slimes.leads}): a slime can be put on a lead by a player it trusts, so you can lead
 * slimes into a pen or tie them to a fence. Vanilla never lets you leash enemies, so {@code MobMixin} lets
 * {@code canBeLeashed} return true for slimes that trust someone, and a lead used by anyone it doesn't trust is
 * refused.
 *
 * <p><b>No duplication:</b> a slime made by merging or grown by feeding is marked ({@link #BOUND}), and when it
 * dies it splits into exactly 2 pieces instead of vanilla's 2-4; the pieces are marked too. So a merged medium
 * gives back exactly the 2 small slimes it was made from, and a fed large slime gives back 4 small slimes, fewer
 * than the 6 slimeballs it cost. Natural slimes and buds split as usual. How: when a marked slime dies, the next
 * slimes to appear within 3 blocks of its body in the following 3 seconds are counted, the first 2 kept and the
 * rest removed at the end of that tick.
 *
 * <p>Growth progress, the well-fed time and the time of the next bud are saved on the slime (data attachments). Hooks: a {@link MergeGoal} added to slimes on load (priority 1,
 * holding movement, look and jumping while the pair seeks each other, so the slime's own hopping stands
 * down), {@code MobMixin} at the end of {@code Mob.serverAiStep} for budding (each large slime checks once a
 * second, staggered), and {@code UseEntityCallback} for feeding.
 */
public final class Slimes {
	private Slimes() {}

	private static final int CHECK_INTERVAL = 20;
	/** Fresh slimes (just split, just spawned) wait this long before they regroup. */
	private static final int MERGE_MIN_AGE = 40;
	private static final double MERGE_SEARCH = 8.0;
	private static final double MERGE_GIVE_UP_DISTANCE = 12.0;
	private static final int MERGE_TIMEOUT = 200;
	private static final int MERGE_COOLDOWN = 200;
	/** How long two touching slimes take to fuse: 4 seconds, during which a hit on either one stops it. */
	private static final int FUSE_TICKS = 80;
	private static final int LARGE = 4;
	private static final long WELL_FED_TICKS = 12000;
	private static final int BUD_MIN = 3600;
	private static final int BUD_RANGE = 2400;
	private static final double CROWD_RADIUS = 8.0;
	private static final int CROWD_CAP = 12;

	/** Slimeballs fed toward the next size. Saved. */
	public static final AttachmentType<Integer> GROWTH = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_growth"),
			builder -> builder.persistent(Codec.INT));
	/** Game time until which a large slime is well fed (and buds). Saved. */
	public static final AttachmentType<Long> WELL_FED_UNTIL = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_well_fed_until"),
			builder -> builder.persistent(Codec.LONG));

	/**
	 * Marks a slime made by merging or grown by feeding (and the pieces it splits into). A marked slime splits
	 * into exactly 2 pieces when it dies instead of vanilla's 2-4, so merging and feeding can't multiply slimes
	 * or slimeballs. Saved.
	 */
	public static final AttachmentType<Boolean> BOUND = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_bound"),
			builder -> builder.persistent(Codec.BOOL));
	/** Pieces a marked slime splits into. */
	private static final int BOUND_PIECES = 2;
	/** How long after death the split is watched (vanilla splits when the body is removed, about 1 second). */
	private static final int SPLIT_WINDOW = 60;
	private static final double SPLIT_RADIUS = 3.0;

	/**
	 * A slime that just died and will split: the pieces that appear at its body inherit its trust and ranchers,
	 * and if it was marked, only the first 2 are kept and the rest removed.
	 */
	private static final class SplitWatch {
		final ServerLevel level;
		final Vec3 at;
		final long until;
		final boolean bound;
		final List<UUID> trusted;
		final List<UUID> ranchers;
		int kept;

		SplitWatch(ServerLevel level, Vec3 at, long until, boolean bound, List<UUID> trusted, List<UUID> ranchers) {
			this.level = level;
			this.at = at;
			this.until = until;
			this.bound = bound;
			this.trusted = trusted;
			this.ranchers = ranchers;
		}
	}

	/** Players a slime trusts: it never targets or hurts them. Saved. */
	public static final AttachmentType<List<UUID>> TRUSTED = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_trusted"),
			builder -> builder.persistent(UUIDUtil.CODEC.listOf()));
	/** Players who have fed a slime: slimes it buds off trust them. Saved. */
	public static final AttachmentType<List<UUID>> RANCHERS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_ranchers"),
			builder -> builder.persistent(UUIDUtil.CODEC.listOf()));
	/** Most players a single slime remembers in each list. */
	private static final int MAX_REMEMBERED = 16;

	private static List<UUID> list(Slime slime, AttachmentType<List<UUID>> type) {
		List<UUID> stored = slime.getAttached(type);
		return stored == null ? List.of() : stored;
	}

	/** Stores the union of the given lists (no duplicates, capped), or removes the attachment if empty. */
	@SafeVarargs
	private static void setList(Slime slime, AttachmentType<List<UUID>> type, List<UUID>... lists) {
		List<UUID> merged = new ArrayList<>();
		for (List<UUID> l : lists) {
			for (UUID id : l) {
				if (!merged.contains(id) && merged.size() < MAX_REMEMBERED) merged.add(id);
			}
		}
		if (merged.isEmpty()) slime.removeAttached(type);
		else slime.setAttached(type, List.copyOf(merged));
	}

	private static boolean trusts(Slime slime, Entity player) {
		return list(slime, TRUSTED).contains(player.getUUID());
	}

	/** Slimeballs from one player that win a slime over completely. */
	private static final int FEEDS_TO_TRUST = 3;
	/** After each slimeball, the slime is calm toward the feeder for this long (15 s, longer as trust grows). */
	private static final int CALM_TICKS = 300;

	/** How many slimeballs each player has fed this slime toward trust. Saved. */
	public static final AttachmentType<Map<String, Integer>> FONDNESS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_fondness"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)));
	/** Slimes calmed by a recent slimeball: feeder and the game time the calm ends. */
	private static final Map<Slime, Map<UUID, Long>> calmUntil = new WeakHashMap<>();

	private static boolean calmToward(Slime slime, Entity player) {
		Map<UUID, Long> calm = calmUntil.get(slime);
		if (calm == null) return false;
		Long until = calm.get(player.getUUID());
		return until != null && slime.level() instanceof ServerLevel level && level.getGameTime() < until;
	}

	/** A slime won't target or hurt a player it trusts, or one who just fed it. */
	private static boolean spares(Slime slime, Entity player) {
		return trusts(slime, player) || calmToward(slime, player);
	}

	/**
	 * A slimeball from {@code player}: the slime grows fonder of them. Each one calms it toward them for a while
	 * (longer the fonder it is); the third wins its trust for good.
	 */
	private static void growFonder(ServerLevel level, Slime slime, Player player) {
		if (!cfg().trust || trusts(slime, player)) return;
		String key = player.getUUID().toString();
		Map<String, Integer> fondness = new java.util.HashMap<>(slime.getAttachedOrElse(FONDNESS, Map.of()));
		int fed = fondness.getOrDefault(key, 0) + 1;
		if (fed >= FEEDS_TO_TRUST) {
			fondness.remove(key);
			setList(slime, TRUSTED, list(slime, TRUSTED), List.of(player.getUUID()));
			calmUntil.computeIfAbsent(slime, s -> new java.util.HashMap<>()).remove(player.getUUID());
			level.sendParticles(ParticleTypes.HEART, slime.getX(), slime.getY() + slime.getBbHeight() + 0.2, slime.getZ(), 7, 0.4, 0.3, 0.4, 0.0);
			level.playSound(null, slime.getX(), slime.getY(), slime.getZ(), SoundEvents.SLIME_JUMP_SMALL, SoundSource.HOSTILE, 1.0F, 1.6F);
		} else {
			fondness.put(key, fed);
			calmUntil.computeIfAbsent(slime, s -> new java.util.HashMap<>()).put(player.getUUID(), level.getGameTime() + (long) CALM_TICKS * fed);
			level.sendParticles(ParticleTypes.HEART, slime.getX(), slime.getY() + slime.getBbHeight() + 0.2, slime.getZ(), fed, 0.3, 0.2, 0.3, 0.0);
		}
		if (fondness.isEmpty()) slime.removeAttached(FONDNESS);
		else slime.setAttached(FONDNESS, Map.copyOf(fondness));
		if (slime.getTarget() == player) slime.setTarget(null);
	}

	/**
	 * From {@code MobMixin.canBeLeashed}: a slime that trusts at least one player can wear a lead. Who may put it
	 * on is checked when a player uses the lead (only players it trusts).
	 */
	public static boolean canBeLeashed(Mob mob) {
		return cfg().leads && isSlime(mob) && !list((Slime) mob, TRUSTED).isEmpty();
	}

	/** From {@code MobMixin.setTarget}: a slime never targets a player it trusts. */
	public static boolean refusesTarget(Mob mob, LivingEntity target) {
		if (target != null && isSlime(mob) && asleep.containsKey((Slime) mob)) return true; // asleep: notices nothing
		return target instanceof Player && cfg().trust && isSlime(mob) && spares((Slime) mob, target);
	}

	private static final List<SplitWatch> splitWatches = new ArrayList<>();
	private static final List<Slime> extraPieces = new ArrayList<>();

	private static boolean isBound(Slime slime) {
		return Boolean.TRUE.equals(slime.getAttached(BOUND));
	}

	/** Game time of a well-fed slime's next bud. Saved, so reloading the area doesn't restart the wait. */
	public static final AttachmentType<Long> NEXT_BUD = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_next_bud"),
			builder -> builder.persistent(Codec.LONG));
	private static final int FIRST_BUD_MIN = 1200;
	private static final int FIRST_BUD_RANGE = 1200;
	/** Fusing pairs: ticks of fusing so far, keyed by the pair's lower-id slime. */
	private static final Map<Slime, Integer> fuseProgress = new WeakHashMap<>();
	/** Merge partners, both ways. */
	private static final Map<Slime, Slime> partners = new WeakHashMap<>();
	/** Game time each slime can next merge. */
	private static final Map<Slime, Long> nextMerge = new WeakHashMap<>();
	private static final Map<Slime, Boolean> equipped = new WeakHashMap<>();

	private static MobTweaksConfig.Slimes cfg() {
		return MobTweaks.config().slimes;
	}

	private static boolean isSlime(Entity entity) {
		return entity.getType() == VanillaRefs.SLIME && entity instanceof Slime;
	}

	/** Slimeballs needed to grow from this size to the next; 0 when already large. */
	private static int growthCost(int size) {
		return size <= 1 ? 2 : size < LARGE ? 4 : 0;
	}

	private static int nextSize(int size) {
		return size <= 1 ? 2 : LARGE;
	}

	public static void register() {
		// Small slimes always drop at least one slimeball (vanilla: 0-2).
		LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
			if (!cfg().guaranteedSlimeball || !context.hasParameter(LootContextParams.DAMAGE_SOURCE)) return;
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity == null || !isSlime(entity) || ((Slime) entity).getSize() != 1) return;
			for (ItemStack stack : drops) {
				if (stack.is(Items.SLIME_BALL)) return;
			}
			drops.add(new ItemStack(Items.SLIME_BALL));
		});
		// Marked slimes split into exactly 2 pieces.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!isSlime(entity) || !(entity.level() instanceof ServerLevel level) || ((Slime) entity).getSize() <= 1) return;
			Slime slime = (Slime) entity;
			List<UUID> trusted = list(slime, TRUSTED);
			List<UUID> ranchers = list(slime, RANCHERS);
			boolean bound = isBound(slime);
			if (bound || !trusted.isEmpty() || !ranchers.isEmpty()) {
				splitWatches.add(new SplitWatch(level, entity.position(), level.getGameTime() + SPLIT_WINDOW, bound, trusted, ranchers));
			}
		});
		// A trusted slime never hurts the players it trusts (its touch damage included).
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(cfg().trust && entity instanceof Player player && source.getEntity() instanceof Slime slime && isSlime(slime) && spares(slime, player)));
		// Betrayal: hit a slime that trusts you and it forgets you, and won't pass trust in you on to its buds.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (!isSlime(entity) || !(source.getEntity() instanceof Player player)) return;
			Slime slime = (Slime) entity;
			UUID id = player.getUUID();
			// Any fondness or calm is gone too.
			Map<UUID, Long> calm = calmUntil.get(slime);
			if (calm != null) calm.remove(id);
			Map<String, Integer> fondness = slime.getAttached(FONDNESS);
			if (fondness != null && fondness.containsKey(id.toString())) {
				Map<String, Integer> left = new java.util.HashMap<>(fondness);
				left.remove(id.toString());
				if (left.isEmpty()) slime.removeAttached(FONDNESS);
				else slime.setAttached(FONDNESS, Map.copyOf(left));
			}
			if (!list(slime, TRUSTED).contains(id) && !list(slime, RANCHERS).contains(id)) return;
			List<UUID> trusted = new ArrayList<>(list(slime, TRUSTED));
			List<UUID> ranchers = new ArrayList<>(list(slime, RANCHERS));
			trusted.remove(id);
			ranchers.remove(id);
			setList(slime, TRUSTED, trusted);
			setList(slime, RANCHERS, ranchers);
			if (slime.isAlive()) slime.setTarget(player);
			if (slime.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.ANGRY_VILLAGER, slime.getX(), slime.getY() + slime.getBbHeight(), slime.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (splitWatches.isEmpty() || !isSlime(entity)) return;
			Slime piece = (Slime) entity;
			for (SplitWatch watch : splitWatches) {
				if (watch.level != level || level.getGameTime() > watch.until || piece.distanceToSqr(watch.at) > SPLIT_RADIUS * SPLIT_RADIUS) continue;
				if (watch.bound && watch.kept >= BOUND_PIECES) {
					extraPieces.add(piece); // removed at the end of the tick, not mid-spawn
					return;
				}
				watch.kept++;
				if (watch.bound) piece.setAttached(BOUND, true);
				setList(piece, TRUSTED, watch.trusted);
				setList(piece, RANCHERS, watch.ranchers);
				return;
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (!extraPieces.isEmpty()) {
				extraPieces.removeIf(piece -> {
					if (piece.level() != level) return false;
					piece.discard();
					return true;
				});
			}
			if (!splitWatches.isEmpty()) splitWatches.removeIf(w -> w.level == level && level.getGameTime() > w.until);
			if (!answers.isEmpty()) playAnswers(level);
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (isSlime(entity)) applySizeScale((Slime) entity);
			if (isSlime(entity) && !equipped.containsKey((Slime) entity)) {
				Slime slime = (Slime) entity;
				equipped.put(slime, Boolean.TRUE);
				((MobAccessor) slime).mobtweaks$getGoalSelector().addGoal(1, new MergeGoal(slime));
				((MobAccessor) slime).mobtweaks$getGoalSelector().addGoal(2, new RancherGoal(slime));
				((MobAccessor) slime).mobtweaks$getGoalSelector().addGoal(3, new SleepGoal(slime));
				((MobAccessor) slime).mobtweaks$getGoalSelector().addGoal(4, new CalmHopGoal(slime));
			}
		});
		// Only a player a slime trusts can put a lead on it.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!cfg().leads || !(level instanceof ServerLevel) || !isSlime(entity) || !player.getItemInHand(hand).is(Items.LEAD)) {
				return InteractionResult.PASS;
			}
			Slime slime = (Slime) entity;
			if (slime.isLeashed() || trusts(slime, player)) return InteractionResult.PASS;
			return InteractionResult.FAIL;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!cfg().ranching || player.isSpectator() || !isSlime(entity)) return InteractionResult.PASS;
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.SLIME_BALL)) return InteractionResult.PASS;
			if (level instanceof ServerLevel server) {
				Slime slime = (Slime) entity;
				if (isFull(server, slime, player)) {
					// Nothing to gain: keep the slimeball.
					server.sendParticles(ParticleTypes.SMOKE, slime.getX(), slime.getY() + slime.getBbHeight(), slime.getZ(), 4, 0.2, 0.1, 0.2, 0.01);
					return InteractionResult.FAIL;
				}
				feed(server, slime, stack, player);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/**
	 * A slimeball would be wasted: the slime is already large, already well fed, and already trusts this player
	 * (or trust is off). Once its well-fed time runs out it takes slimeballs again, to keep budding.
	 */
	private static boolean isFull(ServerLevel level, Slime slime, Player player) {
		if (slime.getSize() < LARGE) return false;
		Long fedUntil = slime.getAttached(WELL_FED_UNTIL);
		boolean wellFed = fedUntil != null && fedUntil > level.getGameTime();
		return wellFed && (!cfg().trust || trusts(slime, player));
	}

	private static void feed(ServerLevel level, Slime slime, ItemStack stack, net.minecraft.world.entity.player.Player player) {
		int size = slime.getSize();
		stack.consume(1, player);
		setList(slime, RANCHERS, list(slime, RANCHERS), List.of(player.getUUID()));
		growFonder(level, slime, player);
		slime.setPersistenceRequired();
		level.playSound(null, slime.getX(), slime.getY(), slime.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0F, 1.2F);
		int cost = growthCost(size);
		if (cost == 0) {
			makeWellFed(level, slime);
			return;
		}
		Integer saved = slime.getAttached(GROWTH);
		int progress = (saved == null ? 0 : saved) + 1;
		if (progress >= cost) {
			int grown = nextSize(size);
			slime.setSize(grown, true);
			applySizeScale(slime);
			slime.setAttached(BOUND, true);
			slime.removeAttached(GROWTH);
			squishBurst(level, slime, 16);
			// Reaching large on a full stomach: it's well fed straight away.
			if (grown >= LARGE) makeWellFed(level, slime);
		} else {
			slime.setAttached(GROWTH, progress);
			squishBurst(level, slime, 4);
		}
	}

	/** Well fed for the next 10 minutes; the first bud comes 1-2 minutes after a slime becomes well fed. */
	private static void makeWellFed(ServerLevel level, Slime slime) {
		long now = level.getGameTime();
		Long fedUntil = slime.getAttached(WELL_FED_UNTIL);
		boolean wasFed = fedUntil != null && fedUntil > now;
		slime.setAttached(WELL_FED_UNTIL, now + WELL_FED_TICKS);
		if (!wasFed || slime.getAttached(NEXT_BUD) == null) {
			slime.setAttached(NEXT_BUD, now + FIRST_BUD_MIN + slime.getRandom().nextInt(FIRST_BUD_RANGE));
		}
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, slime.getX(), slime.getY() + slime.getBbHeight(), slime.getZ(), 8, 0.4, 0.3, 0.4, 0.0);
	}

	private static final Identifier SIZE_SCALE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "slime_size_scale");
	/** The modifier 1.16.1 used for large slimes only; removed when found. */
	private static final Identifier OLD_LARGE_SCALE_ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "large_slime_scale");

	/** The size setting for this slime: small (size 1), medium (2-3) or large (4 and up). */
	private static int sizePercent(Slime slime) {
		int size = slime.getSize();
		if (size <= 1) return cfg().smallSizePercent;
		if (size < LARGE) return cfg().mediumSizePercent;
		return cfg().largeSizePercent;
	}

	/**
	 * Scales the slime to its size setting through the SCALE attribute, hitbox included (100 = vanilla, no
	 * modifier). Rechecked on load, once a second and whenever the size may have changed.
	 */
	private static void applySizeScale(Slime slime) {
		AttributeInstance scale = slime.getAttribute(Attributes.SCALE);
		if (scale == null) return;
		if (scale.hasModifier(OLD_LARGE_SCALE_ID)) scale.removeModifier(OLD_LARGE_SCALE_ID);
		int percent = sizePercent(slime);
		if (percent != 100) {
			double amount = percent / 100.0 - 1.0;
			AttributeModifier current = scale.getModifier(SIZE_SCALE_ID);
			if (current == null || current.amount() != amount) {
				scale.addOrReplacePermanentModifier(new AttributeModifier(SIZE_SCALE_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		} else if (scale.hasModifier(SIZE_SCALE_ID)) {
			scale.removeModifier(SIZE_SCALE_ID);
		}
	}

	/** Every mob, every tick (end of {@code Mob.serverAiStep}). */
	public static void serverAiStep(Mob mob) {
		if (!isSlime(mob) || (mob.tickCount + mob.getId()) % CHECK_INTERVAL != 0) return;
		if (!mob.isAlive() || !(mob.level() instanceof ServerLevel level)) return;
		Slime slime = (Slime) mob;
		applySizeScale(slime);
		if (slime.getSize() >= LARGE && cfg().ranching) tryBud(level, slime);
		if (cfg().callAndAnswer) maybeCall(level, slime);
	}

	// ================================================================ merging

	private static boolean validPartner(Slime slime, Slime other) {
		return other != null && other.isAlive() && !other.isRemoved() && other.getSize() == slime.getSize()
				&& other.level() == slime.level() && other.distanceToSqr(slime) <= MERGE_GIVE_UP_DISTANCE * MERGE_GIVE_UP_DISTANCE;
	}

	private static void unpair(Slime slime) {
		Slime other = partners.remove(slime);
		if (other != null && partners.get(other) == slime) partners.remove(other);
	}

	/**
	 * Two fighting slimes of the same size hop at each other and merge on contact. Holds MOVE, LOOK and JUMP so
	 * the slime's own attack and hopping goals stand down while it seeks its partner; it hops on its own here.
	 */
	private static final class MergeGoal extends Goal {
		private final Slime slime;
		private int startTick;
		private int hopCooldown;

		MergeGoal(Slime slime) {
			this.slime = slime;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!cfg().merging || this.slime.getSize() >= LARGE || this.slime.tickCount < MERGE_MIN_AGE) return false;
			if (!(this.slime.level() instanceof ServerLevel level)) return false;
			// Already picked by another slime: go meet it.
			Slime chosen = partners.get(this.slime);
			if (chosen != null) {
				if (validPartner(this.slime, chosen) && partners.get(chosen) == this.slime) return true;
				unpair(this.slime);
			}
			if (this.slime.getTarget() == null || this.slime.tickCount % 10 != 0) return false;
			Long ready = nextMerge.get(this.slime);
			if (ready != null && level.getGameTime() < ready) return false;
			Slime best = null;
			double bestDistance = MERGE_SEARCH * MERGE_SEARCH;
			for (Slime other : level.getEntitiesOfClass(Slime.class, this.slime.getBoundingBox().inflate(MERGE_SEARCH),
					o -> o != this.slime && isSlime(o) && o.isAlive() && o.getSize() == this.slime.getSize()
							&& o.tickCount >= MERGE_MIN_AGE && !partners.containsKey(o))) {
				Long otherReady = nextMerge.get(other);
				if (otherReady != null && level.getGameTime() < otherReady) continue;
				double d = other.distanceToSqr(this.slime);
				if (d < bestDistance) {
					bestDistance = d;
					best = other;
				}
			}
			if (best == null) return false;
			partners.put(this.slime, best);
			partners.put(best, this.slime);
			// A wet call to each other, so the player hears the pair form.
			level.playSound(null, this.slime.getX(), this.slime.getY(), this.slime.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0F, 0.6F);
			level.playSound(null, best.getX(), best.getY(), best.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0F, 0.6F);
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			Slime partner = partners.get(this.slime);
			return cfg().merging && validPartner(this.slime, partner) && partners.get(partner) == this.slime
					&& (this.slime.tickCount - this.startTick < MERGE_TIMEOUT || fuseProgress.containsKey(driver(this.slime, partner)));
		}

		@Override
		public void start() {
			this.startTick = this.slime.tickCount;
			this.hopCooldown = 0;
		}

		@Override
		public void stop() {
			Slime partner = partners.get(this.slime);
			// Gave up (timeout, too far): both partners stop seeking, and wait before trying again.
			if (partner != null && partners.get(partner) == this.slime && this.slime.level() instanceof ServerLevel level) {
				nextMerge.put(this.slime, level.getGameTime() + MERGE_COOLDOWN / 2);
			}
			if (partner != null) fuseProgress.remove(driver(this.slime, partner));
			unpair(this.slime);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Slime partner = partners.get(this.slime);
			if (partner == null || !(this.slime.level() instanceof ServerLevel level)) return;
			this.slime.lookAt(partner, 30.0F, 30.0F);
			double reach = this.slime.getBbWidth() * 0.6 + partner.getBbWidth() * 0.6;
			Slime driver = driver(this.slime, partner);
			boolean fusing = fuseProgress.containsKey(driver);
			double distanceSqr = this.slime.distanceToSqr(partner);
			// Fusing holds while they stay close; touching starts it.
			if (distanceSqr <= reach * reach || (fusing && distanceSqr <= reach * reach * 2.5)) {
				fuseTick(level, this.slime, partner, driver == this.slime);
				return;
			}
			if (fusing && driver == this.slime) fuseProgress.remove(driver); // pulled apart: start over
			if (this.slime.tickCount % 4 == 0) {
				// A dripping trail while it seeks its partner.
				level.sendParticles(ParticleTypes.ITEM_SLIME, this.slime.getX(), this.slime.getY() + 0.1, this.slime.getZ(),
						2, this.slime.getBbWidth() * 0.3, 0.05, this.slime.getBbWidth() * 0.3, 0.02);
			}
			if (--this.hopCooldown <= 0 && this.slime.onGround()) {
				hopToward(level, this.slime, partner);
				this.hopCooldown = 8 + this.slime.getRandom().nextInt(5);
			}
		}
	}

	/** The pair's lower-id slime, which counts the fuse and does the merge. */
	private static Slime driver(Slime a, Slime b) {
		return a.getId() < b.getId() ? a : b;
	}

	/**
	 * One tick of two slimes fusing. Both press toward each other and quiver; the driver counts up, draws a
	 * bridge of slime between them that thickens as it goes, and plays squelches that rise in pitch. A hit on
	 * either slime tears them apart. At {@link #FUSE_TICKS} they merge.
	 */
	private static void fuseTick(ServerLevel level, Slime slime, Slime partner, boolean isDriver) {
		Vec3 mid = slime.position().add(partner.position()).scale(0.5);
		Vec3 toMid = mid.subtract(slime.position());
		Vec3 v = slime.getDeltaMovement();
		slime.setDeltaMovement(toMid.x * 0.08, v.y, toMid.z * 0.08);
		// Quiver: tiny hops in place, faster near the end.
		int progress = fuseProgress.getOrDefault(driver(slime, partner), 0);
		int quiver = progress > FUSE_TICKS * 2 / 3 ? 5 : 10;
		if (slime.onGround() && (slime.tickCount % quiver) == 0) slime.setDeltaMovement(toMid.x * 0.08, 0.15, toMid.z * 0.08);
		if (!isDriver) return;

		if (slime.hurtTime > 0 || partner.hurtTime > 0) {
			tearApart(level, slime, partner);
			return;
		}
		progress++;
		fuseProgress.put(slime, progress);
		float done = progress / (float) FUSE_TICKS;
		if (progress % 3 == 0) {
			// A bridge of slime between them, thicker as the fuse goes on.
			Vec3 a = slime.position().add(0, slime.getBbHeight() * 0.5, 0);
			Vec3 b = partner.position().add(0, partner.getBbHeight() * 0.5, 0);
			int points = 6;
			int perPoint = 1 + (int) (done * 3);
			for (int i = 0; i <= points; i++) {
				Vec3 at = a.lerp(b, i / (double) points);
				level.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, perPoint, 0.08, 0.08, 0.08, 0.01);
			}
		}
		if (progress % 10 == 0) {
			level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 0.8F + done * 0.6F, 0.5F + done);
		}
		if (progress >= FUSE_TICKS) {
			fuseProgress.remove(slime);
			merge(level, slime, partner);
		}
	}

	/** A hit during fusing: the bridge snaps, they spring apart, and both wait before trying again. */
	private static void tearApart(ServerLevel level, Slime a, Slime b) {
		fuseProgress.remove(driver(a, b));
		unpair(a);
		unpair(b);
		long ready = level.getGameTime() + MERGE_COOLDOWN;
		nextMerge.put(a, ready);
		nextMerge.put(b, ready);
		Vec3 apart = b.position().subtract(a.position());
		apart = apart.lengthSqr() < 1.0e-6 ? new Vec3(0.3, 0, 0) : new Vec3(apart.x, 0, apart.z).normalize().scale(0.35);
		a.setDeltaMovement(-apart.x, 0.3, -apart.z);
		b.setDeltaMovement(apart.x, 0.3, apart.z);
		Vec3 mid = a.position().add(b.position()).scale(0.5);
		level.sendParticles(ParticleTypes.ITEM_SLIME, mid.x, mid.y + 0.3, mid.z, 20, 0.4, 0.3, 0.4, 0.15);
		level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.2F, 1.8F);
	}

	// ================================================================ synced hopping

	/** Calm slimes hop once every this many ticks, each at its own phase. */
	private static final int HOP_PERIOD = 30;
	private static final double SYNC_RADIUS = 8.0;
	/** How far a slime moves its phase toward its neighbours' each time it checks (every 2 seconds). */
	private static final double SYNC_PULL = 0.3;
	/** Each slime's hop phase, 0 to HOP_PERIOD. */
	private static final Map<Slime, Double> hopPhase = new WeakHashMap<>();

	private static double phaseOf(Slime slime) {
		return hopPhase.computeIfAbsent(slime, s -> s.getRandom().nextDouble() * HOP_PERIOD);
	}

	private static boolean isCalm(Slime slime) {
		return slime.getTarget() == null && !slime.isInWater() && !partners.containsKey(slime);
	}

	/**
	 * Calm slimes hop on a shared rhythm. Each has a phase; every 2 seconds it shifts its phase part of the way
	 * toward the average phase of the calm slimes around it (a circular average, since phases wrap), so a group
	 * gradually falls into step, like fireflies syncing their flashes. Holds MOVE and JUMP while the slime is
	 * calm, so vanilla's random hopping stands down; vanilla still picks which way it faces, and it hops that
	 * way. In a fight vanilla's hopping takes over again.
	 */
	private static final class CalmHopGoal extends Goal {
		private final Slime slime;

		CalmHopGoal(Slime slime) {
			this.slime = slime;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return cfg().syncedHopping && isCalm(this.slime);
		}

		@Override
		public boolean canContinueToUse() {
			return canUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (!(this.slime.level() instanceof ServerLevel level)) return;
			long now = level.getGameTime();
			if ((this.slime.tickCount + this.slime.getId()) % 40 == 0) syncPhase(level, this.slime);
			double phase = phaseOf(this.slime);
			if (this.slime.onGround() && (long) Math.floor((now + phase) % HOP_PERIOD) == 0) {
				float yaw = this.slime.getYRot() * ((float) Math.PI / 180.0F);
				double speed = 0.1 + 0.03 * Math.min(this.slime.getSize(), LARGE);
				this.slime.setDeltaMovement(-Math.sin(yaw) * speed, 0.42, Math.cos(yaw) * speed);
				level.playSound(null, this.slime.getX(), this.slime.getY(), this.slime.getZ(),
						this.slime.getSize() == 1 ? SoundEvents.SLIME_JUMP_SMALL : SoundEvents.SLIME_JUMP, SoundSource.HOSTILE, 0.4F, 1.0F);
			}
		}
	}

	private static void syncPhase(ServerLevel level, Slime slime) {
		double sin = 0, cos = 0;
		int count = 0;
		for (Slime other : level.getEntitiesOfClass(Slime.class, slime.getBoundingBox().inflate(SYNC_RADIUS),
				o -> o != slime && isSlime(o) && o.isAlive() && isCalm(o))) {
			double angle = phaseOf(other) / HOP_PERIOD * Math.PI * 2;
			sin += Math.sin(angle);
			cos += Math.cos(angle);
			count++;
		}
		if (count == 0) return;
		double mine = phaseOf(slime) / HOP_PERIOD * Math.PI * 2;
		double target = Math.atan2(sin, cos);
		double diff = Math.atan2(Math.sin(target - mine), Math.cos(target - mine)); // shortest way round
		double next = mine + diff * SYNC_PULL;
		double phase = (next / (Math.PI * 2) * HOP_PERIOD) % HOP_PERIOD;
		hopPhase.put(slime, phase < 0 ? phase + HOP_PERIOD : phase);
	}

	// ================================================================ sleeping

	/** A player this close who isn't sneaking wakes a sleeping slime; anyone at all this close does. */
	private static final double WAKE_RADIUS = 4.0;
	private static final double WAKE_RADIUS_SNEAKING = 1.5;
	/** After being woken, a slime stays awake this long before it can doze off again. */
	private static final int STAY_AWAKE = 400;
	/** Sleeping slimes, and when each slime was last woken. */
	private static final Map<Slime, Boolean> asleep = new WeakHashMap<>();
	private static final Map<Slime, Long> wokenAt = new WeakHashMap<>();

	/** Someone close enough to wake it: any non-spectator player within 4 blocks, or within 1.5 if sneaking. */
	private static boolean disturbed(ServerLevel level, Slime slime) {
		for (Player p : level.players()) {
			if (p.isSpectator()) continue;
			double reach = p.isShiftKeyDown() ? WAKE_RADIUS_SNEAKING : WAKE_RADIUS;
			if (p.distanceToSqr(slime) <= reach * reach) return true;
		}
		return false;
	}

	/**
	 * Calm slimes sleep at night: they doze off one by one after dark, stop hopping, and now and then a bubble
	 * pops above them. A sleeping slime notices nothing (it won't pick a target), so you can sneak past a
	 * sleeping colony. It wakes with a start when hit, at dawn, or when a player comes within 4 blocks (1.5 if
	 * sneaking), and stays awake for 20 seconds before it can doze off again.
	 */
	private static final class SleepGoal extends Goal {
		private final Slime slime;
		private boolean woken;

		SleepGoal(Slime slime) {
			this.slime = slime;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!cfg().sleepAtNight || (this.slime.tickCount + this.slime.getId()) % 20 != 0 || !this.slime.onGround()
					|| !isCalm(this.slime) || this.slime.isLeashed() || !(this.slime.level() instanceof ServerLevel level)
					|| !level.isDarkOutside()) {
				return false;
			}
			Long woke = wokenAt.get(this.slime);
			if (woke != null && level.getGameTime() - woke < STAY_AWAKE) return false;
			// Doze off one by one rather than all at once.
			return this.slime.getRandom().nextInt(6) == 0 && !disturbed(level, this.slime);
		}

		@Override
		public boolean canContinueToUse() {
			if (!cfg().sleepAtNight || !(this.slime.level() instanceof ServerLevel level) || !level.isDarkOutside()) return false;
			if (this.slime.hurtTime > 0 || this.slime.isInWater() || this.slime.isLeashed() || disturbed(level, this.slime)) {
				this.woken = true;
				return false;
			}
			return true;
		}

		@Override
		public void start() {
			this.woken = false;
			asleep.put(this.slime, Boolean.TRUE);
			this.slime.setTarget(null);
			this.slime.getNavigation().stop();
		}

		@Override
		public void stop() {
			asleep.remove(this.slime);
			if (this.slime.level() instanceof ServerLevel level) {
				wokenAt.put(this.slime, level.getGameTime());
				if (this.woken) {
					// Startled awake.
					level.playSound(null, this.slime.getX(), this.slime.getY(), this.slime.getZ(), callSound(this.slime),
							SoundSource.HOSTILE, 0.8F, callPitch(this.slime) + 0.3F);
				}
			}
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Vec3 v = this.slime.getDeltaMovement();
			this.slime.setDeltaMovement(0.0, v.y, 0.0);
			if ((this.slime.tickCount + this.slime.getId()) % 70 == 0 && this.slime.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.BUBBLE_POP, this.slime.getX(), this.slime.getY() + this.slime.getBbHeight() + 0.1,
						this.slime.getZ(), 1, 0.1, 0.05, 0.1, 0.0);
			}
		}
	}

	// ================================================================ call and answer

	/** Chance per second that a calm, awake slime calls out (about once every 40 seconds each). */
	private static final int CALL_ODDS = 40;
	private static final double ANSWER_RADIUS = 12.0;
	/** No new call within this distance of a recent one, so a big colony doesn't turn into a racket. */
	private static final double CALL_SPACING = 8.0;
	private static final int CALL_QUIET = 100;
	private static final int MAX_ANSWERS = 2;

	private record Answer(ServerLevel level, Slime slime, long at) {}
	private record Call(ServerLevel level, Vec3 at, long time) {}

	private static final List<Answer> answers = new ArrayList<>();
	private static final List<Call> recentCalls = new ArrayList<>();

	private static net.minecraft.sounds.SoundEvent callSound(Slime slime) {
		return slime.getSize() == 1 ? SoundEvents.SLIME_SQUISH_SMALL : SoundEvents.SLIME_SQUISH;
	}

	/** Small slimes call high, large ones low, with a little variation. */
	private static float callPitch(Slime slime) {
		float base = slime.getSize() <= 1 ? 1.5F : slime.getSize() < LARGE ? 1.0F : 0.6F;
		return base + (slime.getRandom().nextFloat() - 0.5F) * 0.2F;
	}

	/**
	 * Now and then a calm, awake slime squelches, and up to two others within 12 blocks answer a moment later at
	 * their own pitch. A colony sounds like it's talking.
	 */
	private static void maybeCall(ServerLevel level, Slime slime) {
		if (!isCalm(slime) || asleep.containsKey(slime) || slime.getRandom().nextInt(CALL_ODDS) != 0) return;
		long now = level.getGameTime();
		recentCalls.removeIf(c -> now - c.time() > CALL_QUIET);
		for (Call c : recentCalls) {
			if (c.level() == level && c.at().distanceToSqr(slime.position()) < CALL_SPACING * CALL_SPACING) return;
		}
		recentCalls.add(new Call(level, slime.position(), now));
		level.playSound(null, slime.getX(), slime.getY(), slime.getZ(), callSound(slime), SoundSource.HOSTILE, 0.7F, callPitch(slime));
		int answered = 0;
		for (Slime other : level.getEntitiesOfClass(Slime.class, slime.getBoundingBox().inflate(ANSWER_RADIUS),
				o -> o != slime && isSlime(o) && o.isAlive() && isCalm(o) && !asleep.containsKey(o))) {
			if (answered >= MAX_ANSWERS) break;
			if (slime.getRandom().nextInt(3) == 0) continue; // not everyone answers
			answers.add(new Answer(level, other, now + 10 + slime.getRandom().nextInt(25)));
			answered++;
		}
	}

	private static void playAnswers(ServerLevel level) {
		long now = level.getGameTime();
		answers.removeIf(a -> {
			if (a.level() != level || now < a.at()) return false;
			Slime s = a.slime();
			if (s.isAlive() && !s.isRemoved() && !asleep.containsKey(s)) {
				level.playSound(null, s.getX(), s.getY(), s.getZ(), callSound(s), SoundSource.HOSTILE, 0.6F, callPitch(s));
			}
			return true;
		});
	}

	// ================================================================ greeting and following the rancher

	private static final double GREET_RADIUS = 8.0;
	private static final double FOLLOW_RADIUS = 10.0;
	private static final double FOLLOW_STOP = 2.0;
	/** A player has to be out of range for this long before the slime greets them again. */
	private static final int GREET_AFTER_AWAY = 600;
	private static final int GREET_TICKS = 60;
	/** When each slime last saw each player it trusts nearby. */
	private static final Map<Slime, Map<UUID, Long>> lastSeen = new WeakHashMap<>();

	/**
	 * Slimes that trust you greet you and follow your slimeballs. When a trusted player comes within 8 blocks
	 * after being away for 30 seconds, the slime gives a happy squelch and hops over to them for a few seconds.
	 * While a trusted player within 10 blocks holds slimeballs, it hops after them and waits 2 blocks away,
	 * the way animals follow food, so you can herd a pen without leads.
	 */
	private static final class RancherGoal extends Goal {
		private final Slime slime;
		private Player player;
		private int greetUntil;
		private int hopCooldown;

		RancherGoal(Slime slime) {
			this.slime = slime;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!cfg().greetRancher || !cfg().trust || this.slime.getTarget() != null || this.slime.isInWater()
					|| (this.slime.tickCount + this.slime.getId()) % 10 != 0 || !(this.slime.level() instanceof ServerLevel level)) {
				return false;
			}
			List<UUID> trusted = list(this.slime, TRUSTED);
			if (trusted.isEmpty()) return false;
			long now = level.getGameTime();
			Map<UUID, Long> seen = lastSeen.computeIfAbsent(this.slime, s -> new java.util.HashMap<>());
			Player follow = null;
			Player greet = null;
			for (Player p : level.players()) {
				if (p.isSpectator() || !trusted.contains(p.getUUID())) continue;
				double d = p.distanceToSqr(this.slime);
				if (d > FOLLOW_RADIUS * FOLLOW_RADIUS) continue;
				Long last = seen.put(p.getUUID(), now);
				if (holdsSlimeball(p)) follow = p;
				if (d <= GREET_RADIUS * GREET_RADIUS && (last == null || now - last > GREET_AFTER_AWAY)) greet = p;
			}
			if (greet != null) {
				this.player = greet;
				this.greetUntil = this.slime.tickCount + GREET_TICKS;
				level.playSound(null, this.slime.getX(), this.slime.getY(), this.slime.getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 1.0F, 1.5F);
				level.sendParticles(ParticleTypes.HEART, this.slime.getX(), this.slime.getY() + this.slime.getBbHeight() + 0.2, this.slime.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
				return true;
			}
			if (follow != null) {
				this.player = follow;
				this.greetUntil = 0;
				return true;
			}
			return false;
		}

		@Override
		public boolean canContinueToUse() {
			if (this.player == null || !this.player.isAlive() || this.slime.getTarget() != null || !cfg().greetRancher
					|| this.player.distanceToSqr(this.slime) > FOLLOW_RADIUS * FOLLOW_RADIUS * 1.5) {
				return false;
			}
			return this.slime.tickCount < this.greetUntil || holdsSlimeball(this.player);
		}

		@Override
		public void start() {
			this.hopCooldown = 0;
		}

		@Override
		public void stop() {
			this.player = null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (this.player == null || !(this.slime.level() instanceof ServerLevel level)) return;
			this.slime.lookAt(this.player, 30.0F, 30.0F);
			if (this.slime.distanceToSqr(this.player) <= FOLLOW_STOP * FOLLOW_STOP) return;
			if (--this.hopCooldown <= 0 && this.slime.onGround()) {
				hopToward(level, this.slime, this.player);
				this.hopCooldown = 10 + this.slime.getRandom().nextInt(5);
			}
		}
	}

	private static boolean holdsSlimeball(Player player) {
		return player.getMainHandItem().is(Items.SLIME_BALL) || player.getOffhandItem().is(Items.SLIME_BALL);
	}

	private static void hopToward(ServerLevel level, Slime slime, Entity partner) {
		Vec3 dir = new Vec3(partner.getX() - slime.getX(), 0.0, partner.getZ() - slime.getZ());
		if (dir.lengthSqr() < 1.0e-6) return;
		dir = dir.normalize().scale(0.22 + 0.04 * slime.getSize());
		float yaw = (float) (Math.atan2(dir.z, dir.x) * 180.0 / Math.PI) - 90.0F;
		slime.setYRot(yaw);
		slime.setYBodyRot(yaw);
		slime.setDeltaMovement(dir.x, 0.42, dir.z);
		level.playSound(null, slime.getX(), slime.getY(), slime.getZ(),
				slime.getSize() == 1 ? SoundEvents.SLIME_JUMP_SMALL : SoundEvents.SLIME_JUMP, SoundSource.HOSTILE, 0.6F, 1.0F);
	}

	private static void merge(ServerLevel level, Slime a, Slime b) {
		Slime keep = b.hasCustomName() && !a.hasCustomName() ? b : a;
		Slime gone = keep == a ? b : a;
		int size = keep.getSize();
		unpair(keep);
		unpair(gone);
		LivingEntity target = keep.getTarget() != null ? keep.getTarget() : gone.getTarget();
		keep.snapTo((a.getX() + b.getX()) / 2, Math.max(a.getY(), b.getY()), (a.getZ() + b.getZ()) / 2, keep.getYRot(), 0.0F);
		keep.setSize(nextSize(size), true);
		applySizeScale(keep);
		keep.setAttached(BOUND, true);
		if (gone.isPersistenceRequired()) keep.setPersistenceRequired();
		if (target != null) keep.setTarget(target);
		setList(keep, TRUSTED, list(a, TRUSTED), list(b, TRUSTED));
		setList(keep, RANCHERS, list(a, RANCHERS), list(b, RANCHERS));
		gone.discard();
		nextMerge.put(keep, level.getGameTime() + MERGE_COOLDOWN);
		squishBurst(level, keep, 24);
	}

	// ================================================================ budding

	private static void tryBud(ServerLevel level, Slime slime) {
		Long fedUntil = slime.getAttached(WELL_FED_UNTIL);
		long now = level.getGameTime();
		if (fedUntil == null || fedUntil <= now) {
			if (slime.getAttached(NEXT_BUD) != null) slime.removeAttached(NEXT_BUD);
			return;
		}
		// A visible sign that it's well fed.
		if ((slime.tickCount + slime.getId()) % 60 == 0) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, slime.getX(), slime.getY() + slime.getBbHeight(), slime.getZ(), 2, 0.4, 0.2, 0.4, 0.0);
		}
		Long due = slime.getAttached(NEXT_BUD);
		if (due == null) {
			slime.setAttached(NEXT_BUD, now + BUD_MIN + slime.getRandom().nextInt(BUD_RANGE));
			return;
		}
		if (now < due) return;
		// Too crowded: wait (keep checking) instead of starting a whole new wait.
		if (level.getEntitiesOfClass(Slime.class, slime.getBoundingBox().inflate(CROWD_RADIUS), Slime::isAlive).size() >= CROWD_CAP) return;
		slime.setAttached(NEXT_BUD, now + BUD_MIN + slime.getRandom().nextInt(BUD_RANGE));
		Entity created = VanillaRefs.SLIME.create(level, EntitySpawnReason.BREEDING);
		if (!(created instanceof Slime bud)) return;
		bud.setSize(1, true);
		bud.setPersistenceRequired();
		// Buds trust whoever fed their parent, like fox kits trust the players who bred them.
		setList(bud, TRUSTED, list(slime, RANCHERS));
		float angle = slime.getRandom().nextFloat() * (float) (Math.PI * 2);
		double offset = slime.getBbWidth() * 0.6;
		bud.snapTo(slime.getX() + Math.cos(angle) * offset, slime.getY() + 0.2, slime.getZ() + Math.sin(angle) * offset,
				slime.getRandom().nextFloat() * 360.0F, 0.0F);
		level.addFreshEntity(bud);
		squishBurst(level, bud, 10);
	}

	private static void squishBurst(ServerLevel level, Slime slime, int count) {
		level.sendParticles(ParticleTypes.ITEM_SLIME, slime.getX(), slime.getY() + slime.getBbHeight() * 0.5, slime.getZ(),
				count, slime.getBbWidth() * 0.4, slime.getBbHeight() * 0.3, slime.getBbWidth() * 0.4, 0.05);
		level.playSound(null, slime.getX(), slime.getY(), slime.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
	}
}
