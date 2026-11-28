package com.vincenthuto.hemomancy.common.recipe.serializer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A recipe decoded through NBT sees its booleans as bytes; they must still read as booleans. */
final class RecipeCodecJsonBooleanTest {
	@Test
	void nbtByteBooleansReadAsBooleans() {
		JsonObject json = new JsonObject();
		json.addProperty("special", 1);
		json.addProperty("unstained", 0);
		json.addProperty("rankup", true);
		json.addProperty("legacy", "true");

		assertTrue(RecipeCodecJson.booleanField(json, "special", false), "an NBT 1b is true");
		assertFalse(RecipeCodecJson.booleanField(json, "unstained", true), "an NBT 0b is false");
		assertTrue(RecipeCodecJson.booleanField(json, "rankup", false));
		assertTrue(RecipeCodecJson.booleanField(json, "legacy", false));
		assertTrue(RecipeCodecJson.booleanField(json, "missing", true), "absent fields take the fallback");
	}

	// ---- nested codecs: a neoforge:components ingredient's shape, read and written as the rite serializer does ----

	/** The parts of a {@code neoforge:components} ingredient a round trip can break: a boolean and custom data. */
	private record KeyIngredient(String items, boolean strict, CompoundTag customData) {
	}

	private static final Codec<KeyIngredient> INGREDIENT = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("items").forGetter(KeyIngredient::items),
			Codec.BOOL.optionalFieldOf("strict", false).forGetter(KeyIngredient::strict),
			CompoundTag.CODEC.fieldOf("custom_data").forGetter(KeyIngredient::customData))
			.apply(instance, KeyIngredient::new));

	private record Rite(ResourceLocation id, KeyIngredient key) {
	}

	/** Reads the nested ingredient through the bridge's JSON ops and writes it the way the Cardinal Rite encoder does. */
	private static final MapCodec<Rite> RITE = RecipeCodecJson.bridge("Rite", "test/unknown",
			(id, json, jsonOps) -> new Rite(id, INGREDIENT.parse(jsonOps, json.get("ingredient")).getOrThrow()),
			new RecipeCodecJson.FieldWriter<>() {
				@Override
				public <T> RecordBuilder<T> write(Rite rite, DynamicOps<T> ops, RecordBuilder<T> prefix) {
					prefix.add("id", ops.createString(rite.id().toString()));
					JsonElement ingredient = INGREDIENT.encodeStart(RecipeCodecJson.jsonOps(ops), rite.key()).getOrThrow();
					prefix.add("ingredient", JsonOps.INSTANCE.convertTo(ops, ingredient));
					return prefix;
				}
			},
			"id", "ingredient");

	private static Rite fromJson(String ingredient) {
		JsonObject json = new JsonObject();
		json.addProperty("id", "hemomancy:cardinal_rite/puppeteer_trial_test");
		json.add("ingredient", JsonParser.parseString(ingredient));
		return RITE.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
	}

	private static final String TROUPE_KEY = "{\"items\":\"hemomancy:bloody_vial\",\"strict\":true,"
			+ "\"custom_data\":{\"entity_type\":\"hemomancy:circus_understudy\",\"troupe_key\":true}}";

	@Test
	void aComponentsIngredientWithBooleansSurvivesAnNbtRoundTrip() {
		Rite rite = fromJson(TROUPE_KEY);
		assertTrue(rite.key().strict());
		assertTrue(rite.key().customData().getBoolean("troupe_key"));

		Tag saved = RITE.codec().encodeStart(NbtOps.INSTANCE, rite).getOrThrow();
		var reread = RITE.codec().parse(NbtOps.INSTANCE, saved);
		assertTrue(reread.isSuccess(), () -> "NBT has no booleans, so strict arrives as 1b: " + reread.error().orElseThrow().message());
		assertEquals(rite, reread.getOrThrow(), "the recipe comes back from NBT whole");

		JsonElement json = RITE.codec().encodeStart(JsonOps.INSTANCE, reread.getOrThrow()).getOrThrow();
		assertEquals(rite, RITE.codec().parse(JsonOps.INSTANCE, json).getOrThrow(), "and goes back to JSON whole");
	}

	@Test
	void jsonStillRefusesANumberForABoolean() {
		var bad = RITE.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"id\":\"hemomancy:x\",\"ingredient\":"
				+ TROUPE_KEY.replace("\"strict\":true", "\"strict\":1") + "}"));
		assertTrue(bad.isError(), "a datapack writes true, not 1");
	}
}
