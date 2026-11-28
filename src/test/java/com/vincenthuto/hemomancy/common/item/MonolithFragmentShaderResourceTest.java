package com.vincenthuto.hemomancy.common.item;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class MonolithFragmentShaderResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private MonolithFragmentShaderResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String shaderJson = read(RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/item/monolith_fragment.json"));
		String vertexShader = read(RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/item/monolith_fragment.vsh"));
		String fragmentShader = read(RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/item/monolith_fragment.fsh"));

		assertContains("shader json references vertex program", shaderJson,
				"\"vertex\": \"hemomancy:item/monolith_fragment\"");
		assertContains("shader json references fragment program", shaderJson,
				"\"fragment\": \"hemomancy:item/monolith_fragment\"");
		assertContains("shader json exposes shard seed", shaderJson,
				"\"name\": \"ShardSeed\"");
		assertContains("shader json exposes custom seconds time", shaderJson,
				"\"name\": \"HemoTime\"");
		assertNotContains("shader json avoids Minecraft's built-in GameTime uniform", shaderJson,
				"\"name\": \"GameTime\"");
		assertNotContains("shader json does not request unused view rotation uniform", shaderJson,
				"\"name\": \"IViewRotMat\"");
		assertContains("vertex shader morphs geometry", vertexShader,
				"p.xz += normalize(fromCenter) * morph * strength * edgeWeight");
		assertContains("vertex shader animates silhouette noise", vertexShader,
				"float morph = sin(");
		assertNotContains("vertex shader avoids discrete GameTime shape targets", vertexShader,
				"floor(GameTime * (SNAP_RATE_BASE");
		assertContains("vertex shader keeps morph changes readable", vertexShader,
				"VERTEX_MORPH_RATE = 1.45");
		assertContains("vertex shader uses custom seconds time", vertexShader,
				"uniform float HemoTime;");
		assertNotContains("vertex shader avoids overwritten GameTime input", vertexShader,
				"GameTime");
		assertNotContains("vertex shader avoids old tick-fast snap rate", vertexShader,
				"GameTime * (7.0 + Burden * 8.0)");
		assertNotContains("vertex shader does not declare unused view rotation uniform", vertexShader,
				"IViewRotMat");
		assertContains("vertex shader uses the 1.21 fog helper signature", vertexShader,
				"fog_distance(p, FogShape)");
		assertNotContains("vertex shader avoids the removed pre-1.21 fog helper signature", vertexShader,
				"fog_distance(ModelViewMat");
		assertContains("fragment shader creates fractal fault lines", fragmentShader,
				"fractalFault");
		assertContains("fragment shader keeps fractal drift slow enough to read", fragmentShader,
				"FRACTAL_WEB_DRIFT_RATE = 0.11");
		assertContains("fragment shader uses custom seconds time", fragmentShader,
				"uniform float HemoTime;");
		assertNotContains("fragment shader avoids overwritten GameTime input", fragmentShader,
				"GameTime");
		assertContains("fragment shader animates red vein flow", fragmentShader,
				"veinFlow");
		assertContains("fragment shader keeps vein flow readable", fragmentShader,
				"VEIN_FLOW_RATE = 1.35");
		assertContains("fragment shader separates raw fault distance from display mask", fragmentShader,
				"faultDistance");
		assertContains("fragment shader restricts bright animation to vein cores", fragmentShader,
				"veinCore");
		assertContains("fragment shader has a visible moving vein head", fragmentShader,
				"flowHead");
		assertContains("fragment shader keeps animated veins from becoming a solid plate", fragmentShader,
				"flowDarkGap");
		assertContains("fragment shader animates vein geometry separately from brightness", fragmentShader,
				"movingFaultDistance");
		assertContains("fragment shader visibly advects the red vein mask", fragmentShader,
				"flowOffset");
		assertContains("fragment shader carries a moving red vein core", fragmentShader,
				"movingCore");
		assertNotContains("fragment shader avoids only pulsing the static core mask", fragmentShader,
				"return core * (flowHead + flowTrail) * flowDarkGap * pulse;");
		assertContains("fragment shader applies additive vein glow", fragmentShader,
				"veinGlow");
		assertNotContains("fragment shader avoids constant glow filling all veins", fragmentShader,
				"VEIN_BASE_GLOW");
		assertNotContains("fragment shader avoids saturating the entire red mask", fragmentShader,
				"color = max(color");
		assertNotContains("fragment shader avoids using the broad fault mask as the flow mask", fragmentShader,
				"smoothstep(0.18, 0.78, fault)");
		assertNotContains("fragment shader avoids old fast web drift", fragmentShader,
				"GameTime * 0.85");
		assertContains("fragment shader has red blood-memory lines", fragmentShader,
				"redMemory");
		assertContains("fragment shader reacts to apotheos burden", fragmentShader,
				"Burden");
	}
}
