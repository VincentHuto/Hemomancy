package com.vincenthuto.hemomancy.common.recipe.serializer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.*;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarType;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;

public class ScarRecipeSerializer implements RecipeSerializer<ScarRecipe> {
	// ---- JSON helpers (reused by codec) ----

	private static ScarRecipe fromJsonObject(ResourceLocation id, JsonObject pJson, DynamicOps<JsonElement> jsonOps) {
		int tier = pJson.has("tier") ? pJson.get("tier").getAsInt() : 0;
		ScarType scarType = pJson.has("scartype")
				? ScarType.fromString(pJson.get("scartype").getAsString())
				: ScarType.CEREBRAL;

		if (!pJson.has("layers") || !pJson.get("layers").isJsonArray()) {
			throw new JsonSyntaxException("Scar recipe " + id + " has no \"layers\" array");
		}
		JsonArray layerArr = pJson.getAsJsonArray("layers");
		List<Ingredient> offerings = new ArrayList<>(layerArr.size());
		for (int i = 0; i < layerArr.size(); ++i) {
			int layer = i + 1;
			offerings.add(Ingredient.CODEC_NONEMPTY.parse(jsonOps, layerArr.get(i))
					.getOrThrow(err -> new JsonSyntaxException(
							"Scar recipe " + id + " has an invalid offering for layer " + layer + ": " + err)));
		}

		if (!pJson.has("pattern") || !pJson.get("pattern").isJsonArray()) {
			throw new JsonSyntaxException("Scar recipe " + id + " has no \"pattern\" array");
		}
		JsonArray arr = pJson.getAsJsonArray("pattern");
		byte[][] grid = new byte[arr.size()][];
		for (int i = 0; i < arr.size(); ++i) {
			JsonElement elem = arr.get(i);
			if (!elem.isJsonArray()) {
				throw new JsonSyntaxException("Scar recipe " + id + " pattern row " + i + " is not an array");
			}
			JsonArray subArr = elem.getAsJsonArray();
			grid[i] = new byte[subArr.size()];
			for (int j = 0; j < subArr.size(); ++j) {
				grid[i][j] = subArr.get(j).getAsByte();
			}
		}
		ScarLayers layers = readLayers(id, grid);
		checkLayers(id, tier, layers, offerings.size());

		ItemStack itemstack = RecipeResultStackParser.parseResultStack(pJson, "result", jsonOps);

		if (itemstack.isEmpty()) {
			Hemomancy.LOGGER.warn("Scar recipe {} has an empty result item. Using BARRIER fallback for sync safety.", id);
			itemstack = new ItemStack(Items.BARRIER);
		}

		return new ScarRecipe(id, tier, scarType, offerings, layers.grid(), itemstack);
	}

	private static ScarLayers readLayers(ResourceLocation id, byte[][] grid) {
		try {
			return ScarLayers.of(grid);
		} catch (IllegalArgumentException e) {
			throw new JsonSyntaxException("Scar recipe " + id + ": " + e.getMessage());
		}
	}

	/** A tier-N scar has N+1 layers and one offering per layer; anything else fails with the recipe's id. */
	static void checkLayers(ResourceLocation id, int tier, ScarLayers layers, int offeringCount) {
		if (offeringCount != layers.count()) {
			throw new JsonSyntaxException("Scar recipe " + id + " lists " + offeringCount
					+ " layer offerings but its pattern has " + layers.count() + " layers");
		}
		if (layers.count() != tier + 1) {
			throw new JsonSyntaxException("Scar recipe " + id + " is tier " + tier + " and needs " + (tier + 1)
					+ " layers, found " + layers.count());
		}
	}

	private static <T> void encodeToBuilder(ScarRecipe recipe, DynamicOps<T> ops, RecordBuilder<T> prefix) {
		prefix.add("id", ops.createString(recipe.getId().toString()));
		prefix.add("layers", Ingredient.CODEC_NONEMPTY.listOf().encodeStart(ops, recipe.offerings()));
		prefix.add("tier", ops.createInt(recipe.getTier()));
		prefix.add("scartype", ops.createString(recipe.getScarType().toString()));
		// the layered grid, not the union the readers show
		byte[][] pat = recipe.layers().grid();
		JsonArray patArr = new JsonArray();
		for (byte[] row : pat) {
			JsonArray rowArr = new JsonArray();
			for (byte b : row) rowArr.add(b);
			patArr.add(rowArr);
		}
		prefix.add("pattern", JsonOps.INSTANCE.convertTo(ops, patArr));
		prefix.add("result", ItemStack.CODEC.encodeStart(ops, recipe.getResultItem()));
	}

	// ---- RecipeSerializer 1.21.1 API ----

	private static final MapCodec<ScarRecipe> CODEC = RecipeCodecJson.bridge("ScarRecipe", "scar/unknown",
			ScarRecipeSerializer::fromJsonObject, ScarRecipeSerializer::encode,
			"id", "layers", "tier", "scartype", "pattern", "result", "count");

	private static <T> RecordBuilder<T> encode(ScarRecipe input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
		encodeToBuilder(input, ops, prefix);
		return prefix;
	}

	private static final StreamCodec<RegistryFriendlyByteBuf, ScarRecipe> STREAM_CODEC = StreamCodec.of(
			ScarRecipeSerializer::toNetwork,
			ScarRecipeSerializer::fromNetwork);

	@Override
	public MapCodec<ScarRecipe> codec() { return CODEC; }

	@Override
	public StreamCodec<RegistryFriendlyByteBuf, ScarRecipe> streamCodec() { return STREAM_CODEC; }

	private static ScarRecipe fromNetwork(RegistryFriendlyByteBuf pBuffer) {
		try {
			ResourceLocation id = pBuffer.readResourceLocation();
			int offeringCount = pBuffer.readVarInt();
			List<Ingredient> offerings = new ArrayList<>(offeringCount);
			for (int i = 0; i < offeringCount; ++i) {
				offerings.add(Ingredient.CONTENTS_STREAM_CODEC.decode(pBuffer));
			}
			int tier = pBuffer.readInt();
			ScarType scarType = ScarType.fromString(pBuffer.readUtf());
			byte[][] grid = new byte[ScarLayers.SIZE][];
			for (int i = 0; i < ScarLayers.SIZE; ++i) {
				grid[i] = pBuffer.readByteArray(ScarLayers.SIZE);
			}
			boolean hasResult = pBuffer.readBoolean();
			ItemStack result = hasResult ? ItemStack.STREAM_CODEC.decode(pBuffer) : new ItemStack(Items.BARRIER);
			return new ScarRecipe(id, tier, scarType, offerings, grid, result);
		} catch (Exception e) {
			Hemomancy.LOGGER.error("Error reading scar recipe from packet.", (Throwable) e);
			throw e;
		}
	}

	private static void toNetwork(RegistryFriendlyByteBuf pBuffer, ScarRecipe pRecipe) {
		try {
			pBuffer.writeResourceLocation(pRecipe.getId());
			List<Ingredient> offerings = pRecipe.offerings();
			pBuffer.writeVarInt(offerings.size());
			for (Ingredient offering : offerings) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(pBuffer, offering);
			}
			pBuffer.writeInt(pRecipe.getTier());
			pBuffer.writeUtf(pRecipe.getScarType().toString());
			byte[][] grid = pRecipe.layers().grid();
			for (byte[] row : grid) {
				pBuffer.writeByteArray(row);
			}
			ItemStack result = pRecipe.getResultItem();
			if (result == null || result.isEmpty()) {
				Hemomancy.LOGGER.warn("Scar recipe {} has empty result during packet sync. Using BARRIER fallback.", pRecipe.getId());
				result = new ItemStack(Items.BARRIER);
			}
			pBuffer.writeBoolean(true);
			ItemStack.STREAM_CODEC.encode(pBuffer, result);
		} catch (Exception e) {
			Hemomancy.LOGGER.error("Error writing scar recipe to packet.", (Throwable) e);
			throw e;
		}
	}
}
