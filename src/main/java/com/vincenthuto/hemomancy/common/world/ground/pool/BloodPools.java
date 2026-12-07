package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteFootprintResolver;
import com.vincenthuto.hemomancy.common.world.answer.WorldAnswer;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Spilled blood lying on the world (ground blood, stage 1). The one owner of the {@code hemomancy:blood_pools} chunk
 * attachment: a spill joins a pool of the same spiller or lays a new one, blood is taken out for a named reason, and a
 * slow sweep ages pools in rain and removes those that are gone, washed, or have lost their surface. Every change marks
 * the chunk unsaved and syncs it. Reads ({@link #near}, {@link #at} and the rest) work on both sides from the synced
 * attachment and never load a chunk.
 *
 * <p>A pool lives in the chunk of its anchor. Two session maps, filled as chunks load and emptied as they unload, index
 * the loaded chunks that hold pools and each spiller's pools; both clear through {@code TransientServerStateEvents}.
 */
public final class BloodPools {
	private BloodPools() {
	}

	/** Why blood leaves a pool. The first four take it off the spilled count; fading and lost support do not. */
	public enum Removal {
		ABSORBED, DRUNK, WASHED, WOKEN, FADED, UNSUPPORTED;

		boolean counted() {
			return this != FADED && this != UNSUPPORTED;
		}
	}

	/** How far a point may stand off its surface and still be tested against it. */
	private static final double SURFACE_PROBE = 0.01D;
	/** Blood under this is no pool. */
	private static final float EMPTY_ML = 0.01F;
	/** How far a wet pool that lost its surface falls to find another, in blocks. */
	private static final double FALL_REACH = BloodPoolRules.radius(BloodPoolRules.MAX_ML) + SpillRules.MAX_THROW;
	/** The widest pool, so a search reaches pools anchored outside its range that still lie across it. */
	private static final double WIDEST = BloodPoolRules.radius(BloodPoolRules.MAX_ML);

	private record Ref(ResourceKey<Level> dimension, long chunk) {
	}

	/** The loaded chunks of each level that hold pools. */
	private static final Map<ResourceKey<Level>, LongSet> LOADED = new HashMap<>();
	/** Each spiller's loaded pools, by id. */
	private static final Map<UUID, Map<Long, Ref>> OWNERS = new HashMap<>();
	/**
	 * Spillers a chunk load took past {@link BloodPoolRules#OWNER_CEILING}: held to it at the next level tick
	 * ({@link #enforceLoadedCeilings}), since a chunk still loading cannot yet be read or written by position.
	 */
	private static final Set<UUID> OVER_CEILING = new HashSet<>();

	// ── Spilling ──

	/**
	 * Lays {@code ml} of blood at {@code point} on a surface facing {@code facing}, credited to {@code spiller}: it joins
	 * the nearest pool of theirs on that plane within reach, or lies as a new pool. Refused where nothing sturdy is behind
	 * the point, nothing open is in front of it, water stands there, or a rite claims the ground. Returns the pool the
	 * blood is now in.
	 */
	public static Optional<BloodPool> spill(ServerLevel level, Vec3 point, Direction facing, float ml, int tempers,
			ResourceLocation source, @Nullable ServerPlayer spiller) {
		return lay(level, point, facing, ml, tempers, source, spiller == null ? null : spiller.getUUID(), true);
	}

	private static Optional<BloodPool> lay(ServerLevel level, Vec3 point, Direction facing, float ml, int tempers,
			ResourceLocation source, @Nullable UUID spiller, boolean counted) {
		if (!(ml > 0.0F) || !holds(level, point, facing)) return Optional.empty();
		if (CardinalRiteFootprintResolver.onRiteGround(level, BlockPos.containing(point))) return Optional.empty();
		long now = level.getGameTime();
		BloodPool joined = null;
		double nearest = Double.MAX_VALUE;
		for (BloodPool pool : near(level, point, WIDEST + BloodPoolRules.MERGE_REACH)) {
			// A woken pool is no longer blood lying dead: fresh blood lies beside it, never in it.
			if (pool.turned() != 0 || !BloodPoolRules.joins(pool, point, facing, spiller, now)) continue;
			double distance = BloodPoolRules.planarDistance(pool, point);
			if (distance < nearest) {
				nearest = distance;
				joined = pool;
			}
		}
		if (joined != null) {
			float added = Math.min(ml, BloodPoolRules.MAX_ML - joined.amount());
			BloodPool grown = joined.joinedBy(added, tempers, now);
			LevelChunk chunk = chunkOf(level, joined.anchor());
			HemoCapabilityAccess.getBloodPools(chunk).update(joined.id(), pool -> grown);
			HemoCapabilityAccess.markBloodPoolsChanged(chunk);
			if (counted && added > 0.0F) WorldAnswer.poolLaid(level, BlockPos.containing(point), added);
			return Optional.of(grown);
		}
		float amount = Math.min(ml, BloodPoolRules.MAX_ML);
		BloodPool pool = new BloodPool(level.random.nextLong(), point, facing, amount, now, tempers, source, spiller,
				level.random.nextInt(), 0, 0L);
		LevelChunk chunk = chunkOf(level, point);
		HemoCapabilityAccess.getBloodPools(chunk).add(pool);
		HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		LOADED.computeIfAbsent(level.dimension(), key -> new LongOpenHashSet()).add(chunk.getPos().toLong());
		if (spiller != null) {
			OWNERS.computeIfAbsent(spiller, key -> new HashMap<>()).put(pool.id(), new Ref(level.dimension(), chunk.getPos().toLong()));
			enforceCeiling(level, spiller);
		}
		if (counted) WorldAnswer.poolLaid(level, BlockPos.containing(point), amount);
		return Optional.of(pool);
	}

	/** Whether a pool can lie at {@code point} facing {@code facing}: a loaded surface behind, open dry space in front. */
	private static boolean holds(Level level, Vec3 point, Direction facing) {
		return supported(level, point, facing) && open(level, point, facing) && !flooded(level, point, facing);
	}

	/**
	 * Whether something holds blood behind {@code point}: on a block's face, that face is sturdy; inside a cell (a slab's
	 * top, a path), the cell has a body.
	 */
	private static boolean supported(Level level, Vec3 point, Direction facing) {
		BlockPos behind = BlockPos.containing(point.relative(facing, -SURFACE_PROBE));
		if (!level.isLoaded(behind)) return false;
		BlockState state = level.getBlockState(behind);
		if (onBlockFace(point, facing)) return state.isFaceSturdy(level, behind, facing);
		return !state.getCollisionShape(level, behind, CollisionContext.empty()).isEmpty();
	}

	/** Whether the space in front of {@code point} is open: no block's sturdy face pressed against the surface. */
	private static boolean open(Level level, Vec3 point, Direction facing) {
		BlockPos front = BlockPos.containing(point.relative(facing, SURFACE_PROBE));
		if (!level.isLoaded(front)) return false;
		return !onBlockFace(point, facing) || !level.getBlockState(front).isFaceSturdy(level, front, facing.getOpposite());
	}

	/** Whether water stands in the space in front of {@code point}. */
	private static boolean flooded(Level level, Vec3 point, Direction facing) {
		BlockPos front = BlockPos.containing(point.relative(facing, SURFACE_PROBE));
		return level.isLoaded(front) && level.getFluidState(front).is(FluidTags.WATER);
	}

	/** Whether {@code point} lies on the boundary between two cells along {@code facing}'s axis. */
	private static boolean onBlockFace(Vec3 point, Direction facing) {
		double along = facing.getAxis().choose(point.x, point.y, point.z);
		return Math.abs(along - Math.rint(along)) < SURFACE_PROBE;
	}

	/** Past {@link BloodPoolRules#OWNER_CEILING}, the spiller's least recently wetted pools lose their spiller. */
	private static void enforceCeiling(ServerLevel level, UUID spiller) {
		Map<Long, Ref> owned = OWNERS.get(spiller);
		while (owned != null && owned.size() > BloodPoolRules.OWNER_CEILING) {
			BloodPool oldest = null;
			ServerLevel oldestLevel = null;
			for (Map.Entry<Long, Ref> entry : List.copyOf(owned.entrySet())) {
				ServerLevel home = level.getServer().getLevel(entry.getValue().dimension());
				BloodPool pool = home == null ? null : find(home, entry.getValue().chunk(), entry.getKey());
				if (pool == null) {
					owned.remove(entry.getKey());
					continue;
				}
				if (oldest == null || pool.wettedAt() < oldest.wettedAt()) {
					oldest = pool;
					oldestLevel = home;
				}
			}
			if (oldest == null) return;
			owned.remove(oldest.id());
			LevelChunk chunk = chunkOf(oldestLevel, oldest.anchor());
			HemoCapabilityAccess.getBloodPools(chunk).update(oldest.id(), BloodPool::withoutSpiller);
			HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		}
	}

	// ── Reading (both sides) ──

	/** The pools anchored within {@code range} of {@code centre} that are not yet gone, in loaded chunks only. */
	public static List<BloodPool> near(Level level, Vec3 centre, double range) {
		List<BloodPool> found = new ArrayList<>();
		long now = level.getGameTime();
		double rangeSqr = range * range;
		int minX = Mth.floor(centre.x - range) >> 4;
		int maxX = Mth.floor(centre.x + range) >> 4;
		int minZ = Mth.floor(centre.z - range) >> 4;
		int maxZ = Mth.floor(centre.z + range) >> 4;
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				BloodPoolChunk pools = chunk == null ? null : HemoCapabilityAccess.findBloodPools(chunk);
				if (pools == null) continue;
				for (BloodPool pool : pools.pools()) {
					if (pool.age(now) != BloodPoolRules.Age.GONE && pool.anchor().distanceToSqr(centre) <= rangeSqr) found.add(pool);
				}
			}
		}
		return found;
	}

	/** The wet blood, in mL, of the pools anchored within {@code range} of {@code centre}. */
	public static float wetMlNear(Level level, Vec3 centre, double range) {
		float ml = 0.0F;
		long now = level.getGameTime();
		for (BloodPool pool : near(level, centre, range)) {
			if (pool.age(now) == BloodPoolRules.Age.WET) ml += pool.amount();
		}
		return ml;
	}

	/** The pool whose drawn surface covers {@code point}, the nearest anchored if several do. */
	public static Optional<BloodPool> at(Level level, Vec3 point) {
		long now = level.getGameTime();
		return near(level, point, WIDEST).stream()
				.filter(pool -> BloodPoolRules.covers(pool, point, now))
				.min(Comparator.comparingDouble(pool -> pool.anchor().distanceToSqr(point)));
	}

	/**
	 * Whether a wet floor pool lies within {@code blocks} of the block at {@code pos}: its plane at most that many blocks
	 * above or below the block's foot, and its drawn edge within that many blocks of the block's side.
	 */
	public static boolean wetFloorPoolWithin(Level level, BlockPos pos, int blocks) {
		Vec3 centre = Vec3.atBottomCenterOf(pos);
		long now = level.getGameTime();
		for (BloodPool pool : near(level, centre, WIDEST + blocks + 1.0D)) {
			if (pool.facing() != Direction.UP || pool.age(now) != BloodPoolRules.Age.WET) continue;
			if (Math.abs(pool.anchor().y - centre.y) > blocks) continue;
			double dx = pool.anchor().x - centre.x;
			double dz = pool.anchor().z - centre.z;
			if (Math.sqrt(dx * dx + dz * dz) <= BloodPoolRules.drawnRadius(pool.amount(), BloodPoolRules.Age.WET) + blocks + 0.5D) {
				return true;
			}
		}
		return false;
	}

	/** {@code spiller}'s pools in this level's loaded chunks, least recently wetted first. */
	public static List<BloodPool> of(ServerLevel level, UUID spiller) {
		Map<Long, Ref> owned = OWNERS.get(spiller);
		if (owned == null) return List.of();
		List<BloodPool> pools = new ArrayList<>();
		for (Map.Entry<Long, Ref> entry : owned.entrySet()) {
			if (!entry.getValue().dimension().equals(level.dimension())) continue;
			BloodPool pool = find(level, entry.getValue().chunk(), entry.getKey());
			if (pool != null) pools.add(pool);
		}
		pools.sort(Comparator.comparingLong(BloodPool::wettedAt));
		return pools;
	}

	// ── Taking ──

	/**
	 * Takes up to {@code ml} out of {@code pool} for {@code why} and returns what was taken; a pool emptied is removed.
	 * Faded and unsupported pools go whole, and their blood stays on the spilled count; a wet pool that lost its surface
	 * falls as one drop straight down.
	 */
	public static float take(ServerLevel level, BloodPool pool, float ml, Removal why) {
		return take(level, pool, ml, why, true);
	}

	/**
	 * A gouge cut into the surface under {@code cell}: the pools lying on that surface whose anchor is in front of it, in
	 * {@code cell}, facing {@code facing}, go as unsupported. Their blood is cut away with the surface; nothing falls.
	 */
	public static void cutAway(ServerLevel level, BlockPos cell, Direction facing) {
		for (BloodPool pool : near(level, Vec3.atCenterOf(cell), 1.0D)) {
			if (pool.facing() != facing || !BlockPos.containing(pool.anchor().relative(facing, SURFACE_PROBE)).equals(cell)) continue;
			take(level, pool, pool.amount(), Removal.UNSUPPORTED, false);
		}
	}

	private static float take(ServerLevel level, BloodPool pool, float ml, Removal why, boolean falls) {
		LevelChunk chunk = loadedChunkOf(level, pool.anchor());
		BloodPool current = chunk == null ? null : find(chunk, pool.id());
		if (current == null) return 0.0F;
		BloodPoolChunk pools = HemoCapabilityAccess.getBloodPools(chunk);
		float taken;
		if (why.counted()) {
			taken = Math.min(Math.max(0.0F, ml), current.amount());
			float left = current.amount() - taken;
			if (left < EMPTY_ML) forget(level, chunk, current);
			else pools.update(current.id(), found -> found.withAmount(left));
			if (taken > 0.0F) WorldAnswer.poolTaken(level, BlockPos.containing(current.anchor()), taken);
		} else {
			taken = current.amount();
			forget(level, chunk, current);
		}
		HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		if (falls && why == Removal.UNSUPPORTED && current.age(level.getGameTime()) == BloodPoolRules.Age.WET) fall(level, current);
		return taken;
	}

	/** A wet pool whose surface went: its blood drops straight down onto whatever is below, as the same spiller's. */
	private static void fall(ServerLevel level, BloodPool pool) {
		Vec3 from = pool.anchor().relative(pool.facing(), SURFACE_PROBE);
		// Never below the world's floor: a point outside the build height reads as unloaded.
		Vec3 to = new Vec3(from.x, Math.max(level.getMinBuildHeight(), from.y - FALL_REACH), from.z);
		if (!level.isLoaded(BlockPos.containing(to))) return;
		BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY,
				CollisionContext.empty()));
		if (hit.getType() != HitResult.Type.BLOCK) return;
		lay(level, hit.getLocation(), hit.getDirection(), pool.amount(), pool.tempers(), pool.source(), pool.spiller(), false);
	}

	// ── Waking (stage 2) ──

	/**
	 * Turns {@code pool} in place as {@code as} for {@code ticks}: it rolls no more, gives nothing to Absorption, and is
	 * taken whole as {@link Removal#WOKEN} once the turn ends. Saved and synced. Returns the pool as it now lies, or
	 * {@code pool} unchanged when it is no longer there.
	 */
	public static BloodPool turn(ServerLevel level, BloodPool pool, EnumBloodTemper as, int ticks) {
		LevelChunk chunk = loadedChunkOf(level, pool.anchor());
		if (chunk == null || find(chunk, pool.id()) == null) return pool;
		long until = level.getGameTime() + Math.max(0, ticks);
		HemoCapabilityAccess.getBloodPools(chunk).update(pool.id(), found -> found.withTurn(as, until));
		HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		BloodPool turned = find(chunk, pool.id());
		return turned == null ? pool : turned;
	}

	/** Whether {@code pool} is turned at {@code now}. */
	public static boolean turned(BloodPool pool, long now) {
		return pool.turned() != 0 && now < pool.turnedUntil();
	}

	/** Whether {@code pool} turned and its turn has ended: it is to be taken whole as {@link Removal#WOKEN}. */
	public static boolean turnEnded(BloodPool pool, long now) {
		return pool.turned() != 0 && now >= pool.turnedUntil();
	}

	/**
	 * Whether a pool turned as {@code temper} covers {@code point}: the point lies within its drawn disc and no more than
	 * {@link SympathyRules#TOUCH_OUT} out from its surface ({@link SympathyRules#touches}). Both sides, from the synced
	 * pools; whose pool it is is not asked (a client cannot know). Cheap enough for a hot path: it reads only the loaded
	 * chunks around the point, skips those holding no pools, and gathers no list.
	 */
	public static boolean turnedCovers(Level level, Vec3 point, EnumBloodTemper temper) {
		return turnedCovers(level, new AABB(point, point), temper);
	}

	/** {@link #turnedCovers(Level, Vec3, EnumBloodTemper)} for a block cell: any part of the cell's box stands in the pool. */
	public static boolean turnedCovers(Level level, BlockPos cell, EnumBloodTemper temper) {
		return turnedCovers(level, new AABB(cell), temper);
	}

	/**
	 * {@link #turnedCovers(Level, Vec3, EnumBloodTemper)} for a box: a body standing in a pool turned as {@code temper}
	 * (ground blood, stage 3, the test a conductor asks of a body on it).
	 */
	public static boolean turnedCovers(Level level, AABB box, EnumBloodTemper temper) {
		if (temper == null) return false;
		int turned = temper.ordinal() + 1;
		long now = level.getGameTime();
		Vec3 centre = box.getCenter();
		// A pool anchored farther than its widest disc, its reach out from the surface and the box's own half-diagonal
		// cannot touch the box.
		double reach = WIDEST + SympathyRules.TOUCH_OUT + 0.5D * Math.sqrt(box.getXsize() * box.getXsize()
				+ box.getYsize() * box.getYsize() + box.getZsize() * box.getZsize());
		double reachSqr = reach * reach;
		int minX = Mth.floor(centre.x - reach) >> 4;
		int maxX = Mth.floor(centre.x + reach) >> 4;
		int minZ = Mth.floor(centre.z - reach) >> 4;
		int maxZ = Mth.floor(centre.z + reach) >> 4;
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				BloodPoolChunk pools = chunk == null ? null : HemoCapabilityAccess.findBloodPools(chunk);
				if (pools == null || pools.isEmpty()) continue;
				for (BloodPool pool : pools.pools()) {
					if (pool.turned() != turned || !turned(pool, now) || pool.anchor().distanceToSqr(centre) > reachSqr) continue;
					if (SympathyRules.touches(pool, box, BloodPoolRules.drawnRadius(pool.amount(), pool.age(now)))) return true;
				}
			}
		}
		return false;
	}

	/** {@code pool} as it lies now, re-read by its id from its loaded chunk; empty once it is gone. */
	public static Optional<BloodPool> current(Level level, BloodPool pool) {
		LevelChunk chunk = loadedChunkOf(level, pool.anchor());
		return Optional.ofNullable(chunk == null ? null : find(chunk, pool.id()));
	}

	/** Test hook: sets {@code pool}'s wet clock to {@code wettedAt}, to age it without waiting. Returns it as it now lies. */
	public static Optional<BloodPool> rewet(ServerLevel level, BloodPool pool, long wettedAt) {
		LevelChunk chunk = loadedChunkOf(level, pool.anchor());
		if (chunk == null || find(chunk, pool.id()) == null) return Optional.empty();
		HemoCapabilityAccess.getBloodPools(chunk).update(pool.id(), found -> found.withWettedAt(wettedAt));
		HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		return Optional.ofNullable(find(chunk, pool.id()));
	}

	// ── The sweep ──

	/**
	 * Every {@link BloodPoolRules#SWEEP_TICKS}: a pool in rain ages faster; a pool gone by age fades (and may leave
	 * stained sod, {@link WorldAnswer#stainFaded}); one with water in
	 * its space is washed away; one whose surface is no longer sturdy (broken, moved by a piston) goes as unsupported. A
	 * turned pool whose turn has ended goes as woken, so one whose spiller is away does not lie on.
	 */
	public static void sweep(ServerLevel level) {
		LongSet loaded = LOADED.get(level.dimension());
		if (loaded == null || loaded.isEmpty()) return;
		long now = level.getGameTime();
		for (long key : loaded.toLongArray()) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
			BloodPoolChunk pools = chunk == null ? null : HemoCapabilityAccess.findBloodPools(chunk);
			if (pools == null || pools.isEmpty()) {
				loaded.remove(key);
				continue;
			}
			boolean rained = false;
			for (BloodPool pool : List.copyOf(pools.pools())) {
				Vec3 at = pool.anchor();
				BlockPos behind = BlockPos.containing(at.relative(pool.facing(), -SURFACE_PROBE));
				BlockPos front = BlockPos.containing(at.relative(pool.facing(), SURFACE_PROBE));
				if (!level.isLoaded(behind) || !level.isLoaded(front)) continue;
				if (turnEnded(pool, now)) {
					take(level, pool, pool.amount(), Removal.WOKEN);
				} else if (pool.age(now) == BloodPoolRules.Age.GONE) {
					take(level, pool, pool.amount(), Removal.FADED);
					// The world's answer (Track 10): in a heavy region the grass under a floor pool that wore away may stay stained.
					WorldAnswer.stainFaded(level, pool, level.random.nextFloat());
				} else if (flooded(level, at, pool.facing())) {
					take(level, pool, pool.amount(), Removal.WASHED);
				} else if (!supported(level, at, pool.facing())) {
					take(level, pool, pool.amount(), Removal.UNSUPPORTED);
				} else if (!open(level, at, pool.facing())) {
					// A block set down over the pool smothers it: it fades where it lies, and nothing falls.
					take(level, pool, pool.amount(), Removal.FADED);
				} else if (level.isRainingAt(front)) {
					pools.update(pool.id(), found -> found.withWettedAt(BloodPoolRules.rained(found.wettedAt(), BloodPoolRules.SWEEP_TICKS)));
					rained = true;
				}
			}
			if (rained) HemoCapabilityAccess.markBloodPoolsChanged(chunk);
		}
	}

	// ── The session index ──

	/** A chunk came into the server's memory: its pools join the index. */
	public static void chunkLoaded(ServerLevel level, LevelChunk chunk) {
		BloodPoolChunk pools = HemoCapabilityAccess.findBloodPools(chunk);
		if (pools == null || pools.isEmpty()) return;
		long key = chunk.getPos().toLong();
		LOADED.computeIfAbsent(level.dimension(), dimension -> new LongOpenHashSet()).add(key);
		for (BloodPool pool : pools.pools()) {
			if (pool.spiller() == null) continue;
			Map<Long, Ref> owned = OWNERS.computeIfAbsent(pool.spiller(), spiller -> new HashMap<>());
			owned.put(pool.id(), new Ref(level.dimension(), key));
			if (owned.size() > BloodPoolRules.OWNER_CEILING) OVER_CEILING.add(pool.spiller());
		}
	}

	/**
	 * Holds each spiller a chunk load took past {@link BloodPoolRules#OWNER_CEILING} to it, once every chunk their pools
	 * lie in can be read: the least recently wetted lose their spiller, as they would have when laid. Each level tick.
	 */
	public static void enforceLoadedCeilings(ServerLevel level) {
		if (OVER_CEILING.isEmpty()) return;
		for (Iterator<UUID> each = OVER_CEILING.iterator(); each.hasNext(); ) {
			UUID spiller = each.next();
			Map<Long, Ref> owned = OWNERS.get(spiller);
			if (owned == null || owned.size() <= BloodPoolRules.OWNER_CEILING) {
				each.remove();
				continue;
			}
			if (!readable(level, owned)) continue;
			enforceCeiling(level, spiller);
			each.remove();
		}
	}

	/** Whether every chunk {@code owned} names is loaded and can be read now. */
	private static boolean readable(ServerLevel level, Map<Long, Ref> owned) {
		for (Ref ref : owned.values()) {
			ServerLevel home = level.getServer().getLevel(ref.dimension());
			if (home == null || home.getChunkSource().getChunkNow(ChunkPos.getX(ref.chunk()), ChunkPos.getZ(ref.chunk())) == null) {
				return false;
			}
		}
		return true;
	}

	/** A chunk left the server's memory: its pools leave the index (they stay saved with it). */
	public static void chunkUnloaded(ServerLevel level, LevelChunk chunk) {
		long key = chunk.getPos().toLong();
		LongSet loaded = LOADED.get(level.dimension());
		if (loaded != null) loaded.remove(key);
		BloodPoolChunk pools = HemoCapabilityAccess.findBloodPools(chunk);
		if (pools == null) return;
		for (BloodPool pool : pools.pools()) {
			if (pool.spiller() == null) continue;
			Map<Long, Ref> owned = OWNERS.get(pool.spiller());
			if (owned == null) continue;
			owned.remove(pool.id());
			if (owned.isEmpty()) OWNERS.remove(pool.spiller());
		}
	}

	/** Server start and stop: the index is rebuilt as chunks load. */
	public static void clearSessionState() {
		LOADED.clear();
		OWNERS.clear();
		OVER_CEILING.clear();
	}

	// ── Helpers ──

	private static void forget(ServerLevel level, LevelChunk chunk, BloodPool pool) {
		HemoCapabilityAccess.getBloodPools(chunk).remove(pool.id());
		if (pool.spiller() != null) {
			Map<Long, Ref> owned = OWNERS.get(pool.spiller());
			if (owned != null) {
				owned.remove(pool.id());
				if (owned.isEmpty()) OWNERS.remove(pool.spiller());
			}
		}
	}

	private static LevelChunk chunkOf(ServerLevel level, Vec3 point) {
		return level.getChunkAt(BlockPos.containing(point));
	}

	@Nullable
	private static LevelChunk loadedChunkOf(Level level, Vec3 point) {
		return level.getChunkSource().getChunkNow(Mth.floor(point.x) >> 4, Mth.floor(point.z) >> 4);
	}

	@Nullable
	private static BloodPool find(ServerLevel level, long chunkKey, long id) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(chunkKey), ChunkPos.getZ(chunkKey));
		return chunk == null ? null : find(chunk, id);
	}

	@Nullable
	private static BloodPool find(LevelChunk chunk, long id) {
		BloodPoolChunk pools = HemoCapabilityAccess.findBloodPools(chunk);
		if (pools == null) return null;
		for (BloodPool pool : pools.pools()) {
			if (pool.id() == id) return pool;
		}
		return null;
	}
}
