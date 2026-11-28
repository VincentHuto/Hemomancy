package com.vincenthuto.hemomancy.common.entity.npc.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

public final class HarbingerHermitFarewellDeathSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	private HarbingerHermitFarewellDeathSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String shaderJson = read("src/main/resources/assets/hemomancy/shaders/core/entity/hermit_farewell_dissolve.json");
		String shaderVertex = read("src/main/resources/assets/hemomancy/shaders/core/entity/hermit_farewell_dissolve.vsh");
		String shaderFragment = read("src/main/resources/assets/hemomancy/shaders/core/entity/hermit_farewell_dissolve.fsh");
		String edgeGlowJson = read("src/main/resources/assets/hemomancy/particles/hermit_edge_glow.json");
		String docs = read("docs/HEMOMANCY_REFERENCE.md");

		assertContains("hermit edge glow particle json uses glow sprite", edgeGlowJson, "hemomancy:hit_particle_glow");
		assertContains("shader json points at hermit dissolve shader", shaderJson, "entity/hermit_farewell_dissolve");
		assertContains("shader json accepts vanilla entity overlay sampler", shaderJson, "\"Sampler1\"");
		assertContains("shader json accepts vanilla entity normal attribute", shaderJson, "\"Normal\"");
		assertContains("shader json declares first entity light direction", shaderJson, "\"Light0_Direction\"");
		assertContains("shader json declares second entity light direction", shaderJson, "\"Light1_Direction\"");
		assertContains("vertex shader uses 1.21 fog distance signature", shaderVertex, "fog_distance(Position, FogShape)");
		assertNotContains("vertex shader avoids legacy fog distance signature", shaderVertex, "fog_distance(ModelViewMat");
		assertContains("vertex shader imports vanilla entity lighting helpers", shaderVertex, "#moj_import <light.glsl>");
		assertContains("vertex shader receives entity normals", shaderVertex, "in vec3 Normal;");
		assertContains("vertex shader preserves vanilla diffuse entity shading", shaderVertex, "minecraft_mix_light");
		assertContains("vertex shader passes light map separately", shaderVertex, "out vec4 lightMapColor;");
		assertContains("vertex shader passes overlay color separately", shaderVertex, "out vec4 overlayColor;");
		assertContains("fragment shader makes real cutout holes", shaderFragment, "discard");
		assertContains("fragment shader uses a swiss-cheese hole field", shaderFragment, "holeField");
		assertContains("fragment shader keeps a dissolve cut for body holes", shaderFragment, "cutForProgress");
		assertContains("fragment shader grows dissolve spots outward over progress", shaderFragment, "spotGrowthForProgress");
		assertContains("fragment shader roughens circles with angular wobble", shaderFragment, "angularWobble");
		assertContains("fragment shader adds torn edge noise to spot distance", shaderFragment, "tornNoise");
		assertContains("fragment shader passes progress into the hole field", shaderFragment, "holeField(texCoord0, localPosition, progress)");
		assertContains("fragment shader widens edge glow as holes grow", shaderFragment, "edgeBand = mix(0.070, 0.145");
		assertContains("fragment shader keeps red edge glow on the body", shaderFragment, "dissolveColor += vec3(0.92, 0.025, 0.014)");
		assertContains("fragment shader leaves ash motion to real client particles", shaderFragment, "bodyVisible < 0.5");
		assertNotContains("fragment shader no longer renders shader-native ash grains", shaderFragment, "edgeAshGrain");
		assertNotContains("fragment shader no longer owns ash flow grid", shaderFragment, "ASH_FLOW_GRID_SCALE");
		assertNotContains("fragment shader no longer owns ash trail segments", shaderFragment, "ashFlowTrail");
		assertNotContains("fragment shader no longer samples ash source colors", shaderFragment, "sampleAshSourceColor");
		assertNotContains("fragment shader no longer computes ash spawn timing", shaderFragment, "edgeSpawnProgress");
		assertNotContains("fragment shader no longer carries ash source uv", shaderFragment, "ashSourceUv");
		assertNotContains("fragment shader no longer carries shader ash alpha", shaderFragment, "ashAlpha");
		assertNotContains("fragment shader no longer mixes visible ash flecks", shaderFragment, "visibleAshFleck");
		assertNotContains("fragment shader avoids dense fuzzy grain grid", shaderFragment, "vec2(42.0, 38.0)");
		assertNotContains("fragment shader avoids overactive fuzz scatter", shaderFragment, "smoothstep(0.12, 0.52");
		assertNotContains("fragment shader avoids circular visible ash blobs", shaderFragment, "length(fleckLocal - fleckCenter)");
		assertNotContains("fragment shader avoids static rectangular ash patches", shaderFragment, "rectangularAshPatch");
		assertNotContains("fragment shader avoids whole-patch ash lifetimes", shaderFragment, "ashPatchLife");
		assertNotContains("fragment shader avoids random flat ash coloring", shaderFragment, "vec3 edgeAshColor = mix(");
		assertNotContains("fragment shader avoids tiny static-scale grain", shaderFragment, "texCoord0 * 96.0");
		assertNotContains("fragment shader avoids over-dark ash muting", shaderFragment, "ash * 0.66");
		assertContains("fragment shader applies vanilla hurt/overlay color", shaderFragment, "mix(overlayColor.rgb, color.rgb, overlayColor.a)");
		assertContains("fragment shader applies vanilla lightmap shading", shaderFragment, "color *= lightMapColor");
		assertContains("docs describe farewell animation", docs, "ritual farewell death animation");
	}

	private static String read(String path) throws IOException {
		Path file = ROOT.resolve(path);
		if (!Files.exists(file)) {
			throw new AssertionError("missing expected source file '" + path + "'");
		}
		return Files.readString(file);
	}
}
