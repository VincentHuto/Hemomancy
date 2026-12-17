package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * The blood a transfusion donor carries (a Vellum Transfusion Sac or an Engorged Tick): the kind it came from, how
 * much, and the game time it was last stamped. The sac clots from the stamp; the tick eats its load from it. The stamp
 * rides here, not in {@code BOTTLED_AT}, so the sac and the tick share one component.
 */
public record TransfusionBlood(Optional<ResourceLocation> kind, double ml, long stamp) {
	public static final Codec<TransfusionBlood> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResourceLocation.CODEC.optionalFieldOf("kind").forGetter(TransfusionBlood::kind),
			Codec.DOUBLE.fieldOf("ml").forGetter(TransfusionBlood::ml),
			Codec.LONG.fieldOf("stamp").forGetter(TransfusionBlood::stamp)
	).apply(instance, TransfusionBlood::new));

	public static final StreamCodec<ByteBuf, TransfusionBlood> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), TransfusionBlood::kind,
			ByteBufCodecs.DOUBLE, TransfusionBlood::ml,
			ByteBufCodecs.VAR_LONG, TransfusionBlood::stamp,
			TransfusionBlood::new);

	/** Nothing carried, stamped at {@code stamp}. */
	public static TransfusionBlood none(long stamp) {
		return new TransfusionBlood(Optional.empty(), 0.0D, stamp);
	}

	/** Whether there is blood of a known kind in it. */
	public boolean holds() {
		return kind.isPresent() && ml > 0.0D;
	}
}
