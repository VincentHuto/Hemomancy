package com.vincenthuto.hemomancy.common.recipe;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ArmatureBloodlustVicarGateSourceTest {
	private static final Path RECIPE_ROOT = Path.of("src/main/resources/data/hemomancy/recipe/armature_upgrade");
	private static final String[] BLOODLUST_VARIANT_RECIPES = {
			"blood_lust_to_edacious_blood_lust_helm.json",
			"blood_lust_to_edacious_blood_lust_chestplate.json",
			"blood_lust_to_edacious_blood_lust_leggings.json",
			"blood_lust_to_edacious_blood_lust_boots.json",
			"blood_lust_to_sheolic_blood_lust_helm.json",
			"blood_lust_to_sheolic_blood_lust_chestplate.json",
			"blood_lust_to_sheolic_blood_lust_leggings.json",
			"blood_lust_to_sheolic_blood_lust_boots.json",
			"blood_lust_to_phantasmal_blood_lust_helm.json",
			"blood_lust_to_phantasmal_blood_lust_chestplate.json",
			"blood_lust_to_phantasmal_blood_lust_leggings.json",
			"blood_lust_to_phantasmal_blood_lust_boots.json"
	};

	private ArmatureBloodlustVicarGateSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {

		for (String recipeFile : BLOODLUST_VARIANT_RECIPES) {
			String json = readRecipe(recipeFile);
			assertContains(recipeFile + " requires Monolithic Armature", json,
					"\"required_armature_tier\": \"monolithic\"");
		}
	}

	private static String readRecipe(String relativePath) throws IOException {
		return read(RECIPE_ROOT.resolve(relativePath));
	}
}
