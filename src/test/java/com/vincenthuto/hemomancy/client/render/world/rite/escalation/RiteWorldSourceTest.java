package com.vincenthuto.hemomancy.client.render.world.rite.escalation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class RiteWorldSourceTest {
	static String read(String path) throws IOException {
		return Files.readString(Path.of(path)).replace("\r\n", "\n");
	}

	@Test
	void theFloorShaderReceivesTheRitesBlood() throws IOException {
		String json = read("src/main/resources/assets/hemomancy/shaders/core/world/cardinal_floor_membrane.json");
		String fragment = read("src/main/resources/assets/hemomancy/shaders/core/world/cardinal_floor_membrane.fsh");

		assertTrue(json.contains("{ \"name\": \"RiteBlood\", \"type\": \"float\", \"count\": 4"), "uniform declared to Minecraft");
		assertTrue(fragment.contains("uniform vec4 RiteBlood;"), "uniform declared to GLSL");
	}

	@Test
	void theCreepIsDrawnWithTheFloor() throws IOException {
		String fragment = read("src/main/resources/assets/hemomancy/shaders/core/world/cardinal_floor_membrane.fsh");

		assertTrue(fragment.contains("vec4 ring = vertexColor.r < 0.5 ? creepGround(p) : groundRing(p);"),
				"red 0 marks creep cells on the ground layer");
	}

	@Test
	void theSkyWoundIsRegisteredAndDrawn() throws IOException {

		String woundShader = read("src/main/resources/assets/hemomancy/shaders/core/world/cardinal_rite_sky_wound.fsh");
		assertTrue(woundShader.contains("if (alpha <= 0.004) {\n        discard;"), "empty sky around it writes no depth");
	}

}
