package com.vincenthuto.hemomancy.gametest;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.Unpooled;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.mojang.serialization.JsonOps;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.recipe.IncubatorRecipe;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.vincenthuto.hemomancy.common.recipe.serializer.*;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("recipe_codec_validation")
@PrefixGameTestTemplate(false)
public final class RecipeCodecGameTests {
    @GameTest(template = "empty")
    public static void bloodStructuresRejectBrazierOfferings(GameTestHelper helper) {
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var json = JsonParser.parseString("""
                {"bloodCost":10,"heldItem":"minecraft:stick","hitBlock":"minecraft:stone",
                 "pattern":[["S"]],"key":{"S":{"block":"minecraft:stone"}},
                 "result":"minecraft:diamond","offerings":[{"ingredient":{"item":"minecraft:stick"},"count":1}]}
                """).getAsJsonObject();
        var result = new BloodStructureRecipeSerializer().codec().codec().parse(ops, json);
        helper.assertTrue(result.error().map(error -> error.message().contains("take no brazier offerings"))
                .orElse(false), "Floorless Blood Structures must refuse brazier offerings");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void incubatorRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new IncubatorRecipeSerializer().codec().codec(), "incubator/morphling_ink_cap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void memoryWeavingRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new MemoryWeavingRecipeSerializer().codec().codec(), "memory_weaving/blood_thrall_effigy");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scarRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new ScarRecipeSerializer().codec().codec(), "scar/scar_anvil");
        var serializer = new ScarRecipeSerializer();
        var codec = serializer.codec().codec();
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        ScarRecipe original = codec.parse(ops, readRecipeJson("scar/scar_anvil")).getOrThrow();
        ScarRecipe viaJson = codec.parse(ops, codec.encodeStart(ops, original).getOrThrow()).getOrThrow();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        ScarRecipe viaWire;
        try {
            serializer.streamCodec().encode(buffer, original);
            viaWire = serializer.streamCodec().decode(buffer);
        } finally {
            buffer.release();
        }
        helper.assertTrue(original.layers().count() == original.getTier() + 1,
                "scar_anvil must carry tier + 1 layers, found " + original.layers().count());
        for (ScarRecipe copy : List.of(viaJson, viaWire)) {
            helper.assertTrue(copy.layers().count() == original.layers().count(), "a round trip changed the layer count");
            helper.assertTrue(Arrays.deepEquals(copy.layers().grid(), original.layers().grid()),
                    "a round trip changed the layered grid");
            for (int layer = 1; layer <= original.layers().count(); layer++) {
                helper.assertTrue(sameItems(copy.offering(layer), original.offering(layer)),
                        "a round trip changed the offering of layer " + layer);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scarRecipeWithWrongLayerCountIsRejected(GameTestHelper helper) {
        var json = JsonParser.parseString("""
                {"id":"hemomancy:scar/codec_three_layers","tier":1,"scartype":"CEREBRAL",
                 "layers":[{"item":"minecraft:stick"},{"item":"minecraft:stone"},{"item":"minecraft:dirt"}],
                 "pattern":%s,"result":"minecraft:diamond"}
                """.formatted(scarGrid(3))).getAsJsonObject();
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var result = new ScarRecipeSerializer().codec().codec().parse(ops, json);
        helper.assertTrue(result.error().map(error -> error.message().contains("hemomancy:scar/codec_three_layers"))
                .orElse(false), "a tier-1 scar with three layers must fail naming its recipe id");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scarRecipeWithASkippedLayerIsRejected(GameTestHelper helper) {
        String grid = scarGrid(2).replace("2", "3");
        var json = JsonParser.parseString("""
                {"id":"hemomancy:scar/codec_skipped_layer","tier":1,"scartype":"CEREBRAL",
                 "layers":[{"item":"minecraft:stick"},{"item":"minecraft:stone"}],
                 "pattern":%s,"result":"minecraft:diamond"}
                """.formatted(grid)).getAsJsonObject();
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var result = new ScarRecipeSerializer().codec().codec().parse(ops, json);
        helper.assertTrue(result.error().map(error -> error.message().contains("hemomancy:scar/codec_skipped_layer"))
                .orElse(false), "a scar pattern that skips a layer number must fail naming its recipe id");
        helper.succeed();
    }

    /** An 8x8 grid whose row {@code n - 1} is cut by layer {@code n}, for layers 1 to {@code layers}. */
    private static String scarGrid(int layers) {
        List<String> rows = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            int value = row < layers ? row + 1 : 0;
            rows.add("[" + String.join(",", java.util.Collections.nCopies(8, String.valueOf(value))) + "]");
        }
        return "[" + String.join(",", rows) + "]";
    }

    private static boolean sameItems(Ingredient a, Ingredient b) {
        ItemStack[] left = a.getItems();
        ItemStack[] right = b.getItems();
        if (left.length != right.length) return false;
        for (int i = 0; i < left.length; i++) {
            if (!ItemStack.isSameItemSameComponents(left[i], right[i])) return false;
        }
        return true;
    }

    private static JsonObject readRecipeJson(String path) throws Exception {
        try (var stream = RecipeCodecGameTests.class.getResourceAsStream("/data/hemomancy/recipe/" + path + ".json");
             var reader = new InputStreamReader(java.util.Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @GameTest(template = "empty")
    public static void armatureRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new ArmatureUpgradeRecipeSerializer().codec().codec(), "armature_upgrade/barbed_to_blood_lust_boots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fungalScarRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new FungalScarCultivationSerializer().codec().codec(), "fungal_scar/antiphonomyces_resonans");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bloodStructureRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new BloodStructureRecipeSerializer().codec().codec(), "blood_structure/hematic_stake");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cardinalRiteRetainsResultFormatsAndRegistryContext(GameTestHelper helper) throws Exception {
        checkFamily(helper, new CardinalRiteRecipeSerializer().codec().codec(), "cardinal_rite/ancestral_communion");
        helper.succeed();
    }

    /**
     * FX-10: every loaded Cardinal Rite encodes with JSON ops and with NBT ops and decodes back to the same recipe, read
     * as the bytes its stream codec writes.
     */
    @GameTest(template = "empty")
    public static void everyCardinalRiteSurvivesJsonAndNbtRoundTrips(GameTestHelper helper) {
        var serializer = new CardinalRiteRecipeSerializer();
        var codec = serializer.codec().codec();
        var registries = helper.getLevel().registryAccess();
        List<DynamicOps<?>> allOps = List.of(registries.createSerializationContext(JsonOps.INSTANCE),
                registries.createSerializationContext(NbtOps.INSTANCE));
        List<String> broken = new ArrayList<>();
        var rites = CardinalRiteRecipe.getAllRecipes(helper.getLevel());
        for (CardinalRiteRecipe rite : rites) {
            byte[] original = wire(serializer, registries, rite);
            for (DynamicOps<?> ops : allOps) {
                var copy = roundTrip(codec, ops, rite);
                if (copy.error().isPresent()) {
                    broken.add(rite.getId() + " via " + ops.getClass().getSimpleName() + ": " + copy.error().get().message());
                } else if (!Arrays.equals(original, wire(serializer, registries, copy.getOrThrow()))) {
                    broken.add(rite.getId() + " via " + ops.getClass().getSimpleName() + " changed");
                }
            }
        }
        helper.assertTrue(!rites.isEmpty(), "Cardinal Rites must load");
        helper.assertTrue(broken.isEmpty(), broken.size() + " round trips failed: " + String.join("; ", broken));
        helper.succeed();
    }

    private static <T> DataResult<CardinalRiteRecipe> roundTrip(Codec<CardinalRiteRecipe> codec, DynamicOps<T> ops,
            CardinalRiteRecipe rite) {
        return codec.encodeStart(ops, rite).flatMap(encoded -> codec.parse(ops, encoded));
    }

    private static byte[] wire(CardinalRiteRecipeSerializer serializer, net.minecraft.core.RegistryAccess registries,
            CardinalRiteRecipe rite) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            serializer.streamCodec().encode(buffer, rite);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }

    private static <R> void checkFamily(GameTestHelper helper, Codec<R> codec, String path) throws Exception {
        JsonObject json;
        try (var stream = RecipeCodecGameTests.class.getResourceAsStream("/data/hemomancy/recipe/" + path + ".json");
             var reader = new InputStreamReader(java.util.Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        // Exercise the shipped family schema before adding component-bearing results.
        codec.encodeStart(ops, codec.parse(ops, json).getOrThrow()).getOrThrow();
        for (String result : new String[] {
                "\"minecraft:diamond\"",
                "{\"id\":\"minecraft:diamond\",\"count\":3}",
                "{\"item\":\"minecraft:diamond\",\"count\":3}"}) {
            json.add("result", JsonParser.parseString(result));
            json.addProperty("count", 3);
            var encoded = codec.encodeStart(ops, codec.parse(ops, json).getOrThrow()).getOrThrow();
            var stack = ItemStack.CODEC.parse(ops, encoded.getAsJsonObject().get("result")).getOrThrow();
            helper.assertTrue(stack.is(Items.DIAMOND) && stack.getCount() == 3, path + " lost legacy count/item");
        }
        var enchanted = JsonParser.parseString("""
                {"id":"minecraft:diamond_sword","components":{
                "minecraft:enchantments":{"levels":{"minecraft:unbreaking":2}}}}
                """);
        json.add("result", enchanted);
        if (json.has("seed")) {
            json.add("seed", enchanted.deepCopy());
            json.add("immature_result", enchanted.deepCopy());
        }
        var recipe = codec.parse(ops, json).getOrThrow();
        var encoded = codec.encodeStart(ops, recipe).getOrThrow().getAsJsonObject();
        for (String field : new String[] {"result", "seed", "immature_result"}) {
            if (encoded.has(field)) {
                helper.assertTrue(ItemStack.CODEC.parse(ops, encoded.get(field)).getOrThrow().isEnchanted(),
                        path + " lost " + field + " registry components");
            }
        }
        helper.assertTrue(codec.encodeStart(JsonOps.INSTANCE, recipe).error().isPresent(),
                path + " silently discarded a component encoding error");
        var nbtOps = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        // Spatial encoders already omit patterns; use the complete input to exercise their NBT decode.
        var fromNbt = codec.parse(nbtOps, JsonOps.INSTANCE.convertTo(nbtOps, json)).getOrThrow();
        var nbt = codec.encodeStart(nbtOps, fromNbt).getOrThrow();
        var nbtJson = nbtOps.convertTo(ops, nbt).getAsJsonObject();
        helper.assertTrue(ItemStack.CODEC.parse(ops, nbtJson.get("result")).getOrThrow().isEnchanted(),
                path + " lost NBT registry context");
    }


    @GameTest(template = "empty")
    public static void registryComponentsSurviveJsonAndNbt(GameTestHelper helper) {
        var json = JsonParser.parseString("""
                {"catalysts":[{"item":"minecraft:stick"}],"result":{
                "item":"minecraft:diamond_sword","components":{
                "minecraft:enchantments":{"levels":{"minecraft:unbreaking":2}}}}}
                """);
        var codec = new IncubatorRecipeSerializer().codec().codec();
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var recipe = codec.parse(ops, json).getOrThrow();
        helper.assertTrue(recipe.getResultItemStack().isEnchanted(), "Enchantment was lost on decode");
        var encoded = codec.encodeStart(ops, recipe).getOrThrow();
        helper.assertTrue(ItemStack.matches(recipe.getResultItemStack(),
                codec.parse(ops, encoded).getOrThrow().getResultItemStack()), "JSON changed result");
        var nbtOps = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var nbt = codec.encodeStart(nbtOps, recipe).getOrThrow();
        helper.assertTrue(ItemStack.matches(recipe.getResultItemStack(),
                codec.parse(nbtOps, nbt).getOrThrow().getResultItemStack()), "NBT changed result");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidResultFailsEncoding(GameTestHelper helper) {
        var recipe = new IncubatorRecipe(ResourceLocation.parse("hemomancy:codec_test"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.STICK)), ItemStack.EMPTY);
        helper.assertTrue(new IncubatorRecipeSerializer().codec().codec()
                .encodeStart(JsonOps.INSTANCE, recipe).error().isPresent(), "Invalid result silently omitted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidCatalystFailsEncoding(GameTestHelper helper) {
        var recipe = new IncubatorRecipe(ResourceLocation.parse("hemomancy:codec_test"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.EMPTY), new ItemStack(Items.DIAMOND));
        helper.assertTrue(new IncubatorRecipeSerializer().codec().codec()
                .encodeStart(JsonOps.INSTANCE, recipe).error().isPresent(), "Invalid catalyst silently omitted");
        helper.succeed();
    }
}
