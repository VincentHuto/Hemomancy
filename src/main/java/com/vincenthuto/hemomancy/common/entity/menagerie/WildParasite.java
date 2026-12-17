package com.vincenthuto.hemomancy.common.entity.menagerie;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

public enum WildParasite {
    TICK("tick"), FLEA("flea"), LEECH("leech"), MOSQUITO("mosquito");

    public static final TagKey<Biome> MOSQUITO_HABITAT =
            TagKey.create(Registries.BIOME, Hemomancy.rloc("pest_mosquito_habitat"));

    private final String id;
    private final TagKey<EntityType<?>> hosts;

    WildParasite(String id) {
        this.id = id;
        hosts = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("parasite_hosts/" + id));
    }

    public String id() { return id; }

    public Component displayName() { return Component.translatable("parasite.hemomancy." + id); }

    public boolean acceptsHost(EntityType<?> type) { return type.is(hosts); }

    public EntityType<?> grownType() {
        return switch (this) {
            case TICK -> EntityInit.ordinary_tick.get();
            case FLEA -> EntityInit.riding_flea.get();
            case LEECH -> EntityInit.riding_leech.get();
            case MOSQUITO -> null;
        };
    }

    public static WildParasite parse(String id) {
        for (WildParasite kind : values()) if (kind.id.equals(id)) return kind;
        return null;
    }
}
