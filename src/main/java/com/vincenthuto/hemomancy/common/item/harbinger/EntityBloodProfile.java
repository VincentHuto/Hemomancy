package com.vincenthuto.hemomancy.common.item.harbinger;

import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * What a creature's blood is. {@code spills} is whether a Harbinger's violence leaves its blood on the ground as a pool
 * (JSON {@code spills}, default true); it is the only question about spilling, which no longer asks the bloodless list.
 */
public record EntityBloodProfile(List<EnumBloodTemper> tempers, List<ResourceLocation> properties,
                                 boolean requiresLivingSyringe, boolean spills) {
    public static final EntityBloodProfile EMPTY = new EntityBloodProfile(List.of(), List.of(), false);
    public static final ResourceLocation FUNGAL = Hemomancy.rloc("fungal");

    public EntityBloodProfile {
        tempers = tempers.stream().distinct().sorted().toList();
        properties = properties.stream().distinct().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    }

    /** A profile whose blood spills, as every creature's does unless its file says otherwise. */
    public EntityBloodProfile(List<EnumBloodTemper> tempers, List<ResourceLocation> properties, boolean requiresLivingSyringe) {
        this(tempers, properties, requiresLivingSyringe, true);
    }

    public static EntityBloodProfile parse(JsonObject json) {
        var tempers = new ArrayList<EnumBloodTemper>();
        for (String name : strings(json, "tempers")) {
            if (!name.equals(name.toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Temper must be lowercase: " + name);
            tempers.add(EnumBloodTemper.valueOf(name.toUpperCase(Locale.ROOT)));
        }
        var properties = new ArrayList<ResourceLocation>();
        for (String id : strings(json, "properties")) {
            if (!id.contains(":")) throw new IllegalArgumentException("Property must be namespaced: " + id);
            properties.add(ResourceLocation.parse(id));
        }
        boolean requires = bool(json, "requires_living_syringe", false);
        boolean spills = bool(json, "spills", true);
        return new EntityBloodProfile(tempers, properties, requires, spills);
    }

    private static boolean bool(JsonObject json, String field, boolean fallback) {
        if (!json.has(field)) return fallback;
        var value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean())
            throw new IllegalArgumentException(field + " must be a boolean");
        return value.getAsBoolean();
    }

    private static List<String> strings(JsonObject json, String field) {
        if (!json.has(field)) return List.of();
        var values = json.get(field);
        if (!values.isJsonArray()) throw new IllegalArgumentException(field + " must be an array");
        var result = new ArrayList<String>();
        for (JsonElement value : values.getAsJsonArray()) {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                throw new IllegalArgumentException(field + " must contain strings");
            result.add(value.getAsString());
        }
        return result;
    }
}
