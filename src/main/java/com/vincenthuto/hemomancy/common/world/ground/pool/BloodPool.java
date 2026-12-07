package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * One pool of spilled blood (ground blood, stage 1): a point on a surface and the way that surface faces, its blood in
 * mL, when it was last wetted (its age is read from that, never ticked), its Tempers as a mask of
 * {@link EnumBloodTemper#ordinal()} bits, the creature kind it came from (for the look), the Harbinger it is credited to
 * (null once the pool is past their ceiling) and a seed for its outline. Saved with its chunk; clients get it without
 * the spiller.
 *
 * <p>Stage 2: a pool woken in place is turned: {@code turned} is 0, or the {@link EnumBloodTemper#ordinal()} plus one of
 * the Temper it turned as, until {@code turnedUntil} on the level clock. Saved and sent to clients, so its look follows.
 */
public record BloodPool(long id, Vec3 anchor, Direction facing, float amount, long wettedAt, int tempers,
		ResourceLocation source, @Nullable UUID spiller, int seed, int turned, long turnedUntil) {

	public static final Codec<BloodPool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.LONG.fieldOf("id").forGetter(BloodPool::id),
			Vec3.CODEC.fieldOf("anchor").forGetter(BloodPool::anchor),
			Direction.CODEC.fieldOf("facing").forGetter(BloodPool::facing),
			Codec.FLOAT.fieldOf("amount").forGetter(BloodPool::amount),
			Codec.LONG.fieldOf("wetted_at").forGetter(BloodPool::wettedAt),
			Codec.INT.optionalFieldOf("tempers", 0).forGetter(BloodPool::tempers),
			ResourceLocation.CODEC.fieldOf("source").forGetter(BloodPool::source),
			UUIDUtil.CODEC.optionalFieldOf("spiller").forGetter(pool -> Optional.ofNullable(pool.spiller())),
			Codec.INT.fieldOf("seed").forGetter(BloodPool::seed),
			Codec.INT.optionalFieldOf("turned", 0).forGetter(BloodPool::turned),
			Codec.LONG.optionalFieldOf("turned_until", 0L).forGetter(BloodPool::turnedUntil))
			.apply(instance, (id, anchor, facing, amount, wettedAt, tempers, source, spiller, seed, turned, turnedUntil) ->
					new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, spiller.orElse(null), seed,
							turned, turnedUntil)));

	/** What a client needs to draw and read a pool; the spiller stays on the server. */
	public static final StreamCodec<ByteBuf, BloodPool> STREAM_CODEC = StreamCodec.of(BloodPool::write, BloodPool::read);

	/** The mask of {@code tempers}: one bit for each Temper's ordinal. */
	public static int mask(Collection<EnumBloodTemper> tempers) {
		int mask = 0;
		for (EnumBloodTemper temper : tempers) mask |= 1 << temper.ordinal();
		return mask;
	}

	/** This pool's Tempers, in their enum order. */
	public List<EnumBloodTemper> temperList() {
		List<EnumBloodTemper> list = new ArrayList<>();
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			if ((tempers & 1 << temper.ordinal()) != 0) list.add(temper);
		}
		return List.copyOf(list);
	}

	/** The Temper this pool turned as, or null when it never turned. Whether the turn still holds is {@code BloodPools.turned}. */
	@Nullable
	public EnumBloodTemper turnedAs() {
		return turned <= 0 || turned > EnumBloodTemper.values().length ? null : EnumBloodTemper.values()[turned - 1];
	}

	/** This pool's age at {@code now}. */
	public BloodPoolRules.Age age(long now) {
		return BloodPoolRules.age(wettedAt, now);
	}

	/** This pool with {@code amount} mL. */
	public BloodPool withAmount(float amount) {
		return new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, spiller, seed, turned, turnedUntil);
	}

	/** This pool with its wet clock at {@code wettedAt}. */
	public BloodPool withWettedAt(long wettedAt) {
		return new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, spiller, seed, turned, turnedUntil);
	}

	/** This pool, no longer credited to anyone: it can never wake. */
	public BloodPool withoutSpiller() {
		return new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, null, seed, turned, turnedUntil);
	}

	/** This pool turned as {@code as} until {@code until} on the level clock. */
	public BloodPool withTurn(EnumBloodTemper as, long until) {
		return new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, spiller, seed, as.ordinal() + 1, until);
	}

	/** This pool joined by a drop of {@code ml} carrying {@code tempers}, wetted again at {@code now}. */
	public BloodPool joinedBy(float ml, int tempers, long now) {
		return new BloodPool(id, anchor, facing, Math.min(BloodPoolRules.MAX_ML, amount + ml), now, this.tempers | tempers,
				source, spiller, seed, turned, turnedUntil);
	}

	private static void write(ByteBuf buf, BloodPool pool) {
		buf.writeLong(pool.id);
		buf.writeDouble(pool.anchor.x);
		buf.writeDouble(pool.anchor.y);
		buf.writeDouble(pool.anchor.z);
		Direction.STREAM_CODEC.encode(buf, pool.facing);
		buf.writeFloat(pool.amount);
		ByteBufCodecs.VAR_LONG.encode(buf, pool.wettedAt);
		ByteBufCodecs.VAR_INT.encode(buf, pool.tempers);
		ResourceLocation.STREAM_CODEC.encode(buf, pool.source);
		buf.writeInt(pool.seed);
		ByteBufCodecs.VAR_INT.encode(buf, pool.turned);
		ByteBufCodecs.VAR_LONG.encode(buf, pool.turnedUntil);
	}

	private static BloodPool read(ByteBuf buf) {
		long id = buf.readLong();
		Vec3 anchor = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
		Direction facing = Direction.STREAM_CODEC.decode(buf);
		float amount = buf.readFloat();
		long wettedAt = ByteBufCodecs.VAR_LONG.decode(buf);
		int tempers = ByteBufCodecs.VAR_INT.decode(buf);
		ResourceLocation source = ResourceLocation.STREAM_CODEC.decode(buf);
		int seed = buf.readInt();
		int turned = ByteBufCodecs.VAR_INT.decode(buf);
		long turnedUntil = ByteBufCodecs.VAR_LONG.decode(buf);
		return new BloodPool(id, anchor, facing, amount, wettedAt, tempers, source, null, seed, turned, turnedUntil);
	}
}
