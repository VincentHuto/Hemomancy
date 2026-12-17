package com.vincenthuto.hemomancy.common.entity.menagerie;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jetbrains.annotations.Nullable;

public record WildParasiteState(String kind, long nextRoll, boolean domestic) {
    public static final WildParasiteState UNCHECKED = new WildParasiteState("", -1, false);
    public static final Codec<WildParasiteState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("kind").forGetter(WildParasiteState::kind),
            Codec.LONG.fieldOf("next_roll").forGetter(WildParasiteState::nextRoll),
            Codec.BOOL.fieldOf("domestic").forGetter(WildParasiteState::domestic)
    ).apply(instance, WildParasiteState::new));

    public WildParasiteState(@Nullable WildParasite kind, long nextRoll, boolean domestic) {
        this(kind == null ? "" : kind.id(), nextRoll, domestic);
    }

    @Nullable
    public WildParasite parasite() { return WildParasite.parse(kind); }
}
