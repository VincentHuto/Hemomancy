package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.mojang.serialization.JsonOps;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Ground blood stage 1: a pool saves with its chunk whole (spiller, Tempers and wet clock included) and reaches clients
 * without its spiller. Stage 2: its turn (the Temper it woke as and until when) saves and reaches clients too, and a pool
 * saved before it had a turn reads as never turned.
 */
class BloodPoolCodecTest {
	private static final UUID SPILLER = UUID.fromString("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0");

	private static BloodPool pool(long id, Direction facing, UUID spiller) {
		return new BloodPool(id, new Vec3(12.25D, 70.0D, -3.75D), facing, 37.5F, 123_456L,
				BloodPool.mask(List.of(EnumBloodTemper.MORTEM, EnumBloodTemper.ANIMUS)),
				ResourceLocation.withDefaultNamespace("skeleton"), spiller, -99, 0, 0L);
	}

	private static BloodPool viaCodec(BloodPool pool) {
		Tag tag = BloodPool.CODEC.encodeStart(NbtOps.INSTANCE, pool).getOrThrow();
		return BloodPool.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
	}

	private static BloodPool viaStream(BloodPool pool) {
		ByteBuf buf = Unpooled.buffer();
		BloodPool.STREAM_CODEC.encode(buf, pool);
		return BloodPool.STREAM_CODEC.decode(buf);
	}

	private static BloodPool withoutSpiller(BloodPool pool) {
		return new BloodPool(pool.id(), pool.anchor(), pool.facing(), pool.amount(), pool.wettedAt(), pool.tempers(),
				pool.source(), null, pool.seed(), pool.turned(), pool.turnedUntil());
	}

	@Test
	void aPoolSurvivesTheSaveCodec() {
		BloodPool pool = pool(81L, Direction.NORTH, SPILLER);
		assertEquals(pool, viaCodec(pool));
		BloodPool lost = pool(82L, Direction.UP, null);
		assertEquals(lost, viaCodec(lost), "a pool that lost its spiller saves without one");
		assertEquals(pool, BloodPool.CODEC.parse(JsonOps.INSTANCE,
				BloodPool.CODEC.encodeStart(JsonOps.INSTANCE, pool).getOrThrow()).getOrThrow());
	}

	@Test
	void aPoolReachesClientsWithoutItsSpiller() {
		BloodPool pool = pool(81L, Direction.DOWN, SPILLER);
		BloodPool sent = viaStream(pool);
		assertNull(sent.spiller());
		assertEquals(withoutSpiller(pool), sent);
	}

	@Test
	void theTempersMaskKeepsEachTemper() {
		BloodPool pool = pool(1L, Direction.UP, SPILLER);
		assertEquals(List.of(EnumBloodTemper.ANIMUS, EnumBloodTemper.MORTEM), pool.temperList());
		assertEquals(0, BloodPool.mask(List.of()));
		assertEquals(List.of(EnumBloodTemper.values()), new BloodPool(1L, Vec3.ZERO, Direction.UP, 1.0F, 0L,
				BloodPool.mask(List.of(EnumBloodTemper.values())), Hemomancy.rloc("x"), null, 0, 0, 0L).temperList());
	}

	@Test
	void aTurnedPoolKeepsItsTurnOnDiskAndOnTheWire() {
		BloodPool turned = pool(5L, Direction.UP, SPILLER).withTurn(EnumBloodTemper.FLAMMEUS, 987_654L);
		assertEquals(EnumBloodTemper.FLAMMEUS.ordinal() + 1, turned.turned());
		assertEquals(EnumBloodTemper.FLAMMEUS, turned.turnedAs());
		assertEquals(turned, viaCodec(turned));
		BloodPool sent = viaStream(turned);
		assertEquals(EnumBloodTemper.FLAMMEUS, sent.turnedAs());
		assertEquals(987_654L, sent.turnedUntil());
		assertNull(pool(6L, Direction.UP, SPILLER).turnedAs(), "a pool that never woke turned as nothing");
	}

	@Test
	void aPoolSavedBeforeItCouldTurnReadsAsNeverTurned() {
		BloodPool pool = pool(7L, Direction.UP, SPILLER);
		CompoundTag tag = (CompoundTag) BloodPool.CODEC.encodeStart(NbtOps.INSTANCE, pool).getOrThrow();
		tag.remove("turned");
		tag.remove("turned_until");
		assertEquals(pool, BloodPool.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
	}

	@Test
	void aChunkOfThreePoolsSurvivesBoth() {
		BloodPoolChunk chunk = new BloodPoolChunk(List.of(pool(1L, Direction.UP, SPILLER),
				pool(2L, Direction.EAST, SPILLER).withTurn(EnumBloodTemper.TENEBRIS, 40L),
				pool(3L, Direction.DOWN, null)));
		Tag tag = BloodPoolChunk.CODEC.encodeStart(NbtOps.INSTANCE, chunk).getOrThrow();
		assertEquals(chunk.pools(), BloodPoolChunk.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().pools());

		ByteBuf buf = Unpooled.buffer();
		BloodPoolChunk.STREAM_CODEC.encode(buf, chunk);
		assertEquals(chunk.pools().stream().map(BloodPoolCodecTest::withoutSpiller).toList(),
				BloodPoolChunk.STREAM_CODEC.decode(buf).pools());
	}
}
