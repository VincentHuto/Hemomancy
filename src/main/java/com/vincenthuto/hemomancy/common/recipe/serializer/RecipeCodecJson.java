package com.vincenthuto.hemomancy.common.recipe.serializer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.resources.DelegatingOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.stream.Stream;

/** JSON schema helpers that retain the caller's registry lookup for nested codecs. */
final class RecipeCodecJson {
    private RecipeCodecJson() {}

    /** Reads a recipe from its JSON object, with its id or the placeholder id. */
    interface JsonReader<R> {
        R read(ResourceLocation id, JsonObject json, DynamicOps<JsonElement> jsonOps);
    }

    /** Writes a recipe's fields; a generic static method reference fits. */
    interface FieldWriter<R> {
        <T> RecordBuilder<T> write(R recipe, DynamicOps<T> ops, RecordBuilder<T> prefix);
    }

    /**
     * L-8: the one hand-written recipe codec. It turns the map into a JSON object (keeping the registry lookup), so a
     * recipe parses the same from datapack JSON and from NBT, and reports any failure as a {@link DataResult} error.
     * A recipe without an {@code id} gets {@code hemomancy:<unknownId>}.
     */
    static <R> MapCodec<R> bridge(String recipeName, String unknownId, JsonReader<R> reader, FieldWriter<R> writer,
            String... keys) {
        List<String> fieldNames = List.of(keys);
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return fieldNames.stream().map(ops::createString);
            }

            @Override
            public <T> DataResult<R> decode(DynamicOps<T> ops, MapLike<T> input) {
                try {
                    JsonObject json = toJsonObject(ops, input);
                    ResourceLocation id = json.has("id")
                            ? ResourceLocation.parse(json.get("id").getAsString())
                            : Hemomancy.rloc(unknownId);
                    return DataResult.success(reader.read(id, json, jsonOps(ops)));
                } catch (Exception e) {
                    return DataResult.error(() -> "Failed to decode " + recipeName + ": " + e.getMessage());
                }
            }

            @Override
            public <T> RecordBuilder<T> encode(R recipe, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return writer.write(recipe, ops, prefix);
            }
        };
    }

    /**
     * The JSON view a recipe is read through, keeping the caller's registry lookup. It reads booleans by the rules of
     * the format the recipe came from: NBT has no booleans, so a recipe decoded from NBT reaches its nested codecs
     * (ingredients, result stacks, mediums) with {@code 1}/{@code 0} where its JSON had {@code true}/{@code false},
     * and a nested {@code Codec.BOOL} (a {@code neoforge:components} ingredient's {@code strict}) must still read them.
     * From JSON the reading is unchanged.
     */
    static DynamicOps<JsonElement> jsonOps(DynamicOps<?> ops) {
        DynamicOps<JsonElement> json = new SourceBooleans<>(ops);
        return ops instanceof RegistryOps<?> registries ? registries.withParent(json) : json;
    }

    /** JSON whose booleans are read the way the source format reads them: converted back, then asked there. */
    private static final class SourceBooleans<S> extends DelegatingOps<JsonElement> {
        private final DynamicOps<S> source;

        @SuppressWarnings("unchecked")
        SourceBooleans(DynamicOps<?> source) {
            super(JsonOps.INSTANCE);
            this.source = (DynamicOps<S>) source;
        }

        @Override
        public DataResult<Boolean> getBooleanValue(JsonElement input) {
            DataResult<Boolean> read = super.getBooleanValue(input);
            if (read.isSuccess()) return read;
            DataResult<Boolean> asSource = source.getBooleanValue(JsonOps.INSTANCE.convertTo(source, input));
            return asSource.isSuccess() ? asSource : read;
        }
    }

    /**
     * A boolean field that also reads the 0/1 bytes NBT stores booleans as: a recipe decoded through NBT reaches
     * {@link #toJsonObject} with numbers where its JSON had {@code true}/{@code false}.
     */
    static boolean booleanField(JsonObject json, String name, boolean fallback) {
        if (!json.has(name) || !json.get(name).isJsonPrimitive()) return fallback;
        var value = json.getAsJsonPrimitive(name);
        return value.isNumber() ? value.getAsInt() != 0 : value.getAsBoolean();
    }

    static <T> JsonObject toJsonObject(DynamicOps<T> ops, MapLike<T> input) {
        var jsonOps = jsonOps(ops);
        JsonObject json = new JsonObject();
        input.entries().forEach(pair -> json.add(
                ops.getStringValue(pair.getFirst()).getOrThrow(IllegalStateException::new),
                ops.convertTo(jsonOps, pair.getSecond())));
        return json;
    }
}
