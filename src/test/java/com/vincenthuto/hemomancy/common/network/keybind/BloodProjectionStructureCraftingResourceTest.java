package com.vincenthuto.hemomancy.common.network.keybind;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

class BloodProjectionStructureCraftingResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void bloodProjectionStructureCraftingSourceContracts() {
		// The key packet delegates: Blood Structure crafting and rite activation live in their own classes.
		String shaderJson = SourceAssertions.read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/world/blood_structure_warp.json"));
		String vertexShader = SourceAssertions.read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/world/blood_structure_warp.vsh"));
		String fragmentShader = SourceAssertions.read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/world/blood_structure_warp.fsh"));

		assertContains("shader json references vertex program", shaderJson,
				"\"vertex\": \"hemomancy:world/blood_structure_warp\"");
		assertContains("shader json references fragment program", shaderJson,
				"\"fragment\": \"hemomancy:world/blood_structure_warp\"");
		assertContains("shader json exposes progress uniform", shaderJson,
				"\"name\": \"Progress\"");
		assertContains("shader json exposes warp center uniform", shaderJson,
				"\"name\": \"WarpCenter\"");
		assertContains("shader json exposes finalizing melt uniform", shaderJson,
				"\"name\": \"FinalizeProgress\"");
		assertContains("shader json exposes melt ground uniform", shaderJson,
				"\"name\": \"MeltGroundY\"");
		assertContains("shader json exposes melt height uniform", shaderJson,
				"\"name\": \"MeltHeight\"");
		assertContains("vertex shader wiggles geometry", vertexShader,
				"wiggleOffset");
		assertContains("vertex shader lifts geometry outward to avoid clipping", vertexShader,
				"surfaceLift");
		assertContains("vertex shader keeps surface warp outside each face", vertexShader,
				"normalize(Normal");
		assertContains("vertex shader melts completed overlay downward", vertexShader,
				"liquidMelt");
		assertContains("vertex shader uses the melt ground plane", vertexShader,
				"MeltGroundY");
		assertContains("vertex shader uses structure height for bottom-out melt", vertexShader,
				"MeltHeight");
		assertContains("vertex shader delays upper geometry collapse", vertexShader,
				"heightDelay");
		assertContains("vertex shader melts lower geometry first", vertexShader,
				"bottomOutMelt");
		assertContains("vertex shader grows the ground puddle first", vertexShader,
				"bottomPuddleSpread");
		assertContains("vertex shader spreads finalizing shell into a puddle", vertexShader,
				"puddleSpread");
		assertContains("vertex shader flattens finalizing shell to puddle thickness", vertexShader,
				"puddleThickness");
		assertContains("vertex shader expands puddle outward from structure center", vertexShader,
				"p.xz += outward * spread");
		assertContains("vertex shader blends bottom-out geometry into the puddle plane", vertexShader,
				"mix(p.y, targetY, bottomOutMelt)");
		assertNotContains("vertex shader should not collapse every height uniformly", vertexShader,
				"mix(p.y, targetY, liquidMelt)");
		assertContains("fragment shader glows red", fragmentShader,
				"bloodGlow");
		assertContains("fragment shader uses non-directional mottle instead of slash streaks", fragmentShader,
				"mottleNoise");
		assertContains("fragment shader applies soft blood mottle", fragmentShader,
				"bloodMottle");
		assertContains("fragment shader fades finalizing overlay", fragmentShader,
				"finalizeFade");
		assertContains("fragment shader waits to fade until puddle is formed", fragmentShader,
				"smoothstep(0.84, 1.0, FinalizeProgress)");
		assertNotContains("fragment shader should not draw diagonal vein streaks", fragmentShader,
				"veinNoise");
		assertNotContains("fragment shader should not key glow off diagonal uv sums", fragmentShader,
				"p.x + p.y");
	}
}
