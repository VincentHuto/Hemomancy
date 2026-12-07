package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The pools anchored in one chunk: the {@code hemomancy:blood_pools} chunk attachment, saved with the chunk and synced
 * to the clients watching it. Only {@link BloodPools} changes it; it marks the chunk unsaved and syncs after each change.
 */
public final class BloodPoolChunk {
	public static final Codec<BloodPoolChunk> CODEC = BloodPool.CODEC.listOf().xmap(BloodPoolChunk::new, BloodPoolChunk::pools);
	public static final StreamCodec<ByteBuf, BloodPoolChunk> STREAM_CODEC = BloodPool.STREAM_CODEC
			.apply(ByteBufCodecs.list()).map(BloodPoolChunk::new, BloodPoolChunk::pools);

	private final List<BloodPool> pools;

	public BloodPoolChunk() {
		this.pools = new ArrayList<>();
	}

	public BloodPoolChunk(List<BloodPool> pools) {
		this.pools = new ArrayList<>(pools);
	}

	/** The chunk's pools, in the order they were laid. */
	public List<BloodPool> pools() {
		return Collections.unmodifiableList(pools);
	}

	public boolean isEmpty() {
		return pools.isEmpty();
	}

	void add(BloodPool pool) {
		pools.add(pool);
	}

	/** Replaces the pool with {@code id} by what {@code change} makes of it (null removes it); false when none has the id. */
	boolean update(long id, UnaryOperator<BloodPool> change) {
		for (int i = 0; i < pools.size(); i++) {
			if (pools.get(i).id() != id) continue;
			BloodPool changed = change.apply(pools.get(i));
			if (changed == null) pools.remove(i);
			else pools.set(i, changed);
			return true;
		}
		return false;
	}

	boolean remove(long id) {
		return pools.removeIf(pool -> pool.id() == id);
	}
}
