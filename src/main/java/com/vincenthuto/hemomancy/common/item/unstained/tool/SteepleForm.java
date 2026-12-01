package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The People's Steeple's two modes: a one-handed greatsword, or the hilt drawn out into a two-handed sword-spear. */
public enum SteepleForm implements StringRepresentable {
	GREATSWORD("greatsword"),
	SPEAR("spear");

	public static final Codec<SteepleForm> CODEC = StringRepresentable.fromEnum(SteepleForm::values);
	public static final StreamCodec<ByteBuf, SteepleForm> STREAM_CODEC = ByteBufCodecs.VAR_INT
			.map(index -> values()[index], SteepleForm::ordinal);

	private final String name;

	SteepleForm(String name) {
		this.name = name;
	}

	public SteepleForm other() {
		return this == GREATSWORD ? SPEAR : GREATSWORD;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
