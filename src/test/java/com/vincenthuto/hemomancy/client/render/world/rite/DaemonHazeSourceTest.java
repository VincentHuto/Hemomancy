package com.vincenthuto.hemomancy.client.render.world.rite;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class DaemonHazeSourceTest {
	private static final String SHADERS = "src/main/resources/assets/hemomancy/shaders/core/world/";

	static String read(String path) throws IOException {
		return Files.readString(Path.of(path)).replace("\r\n", "\n");
	}

	@Test
	void theVolumeShaderIsRegisteredWithItsUniforms() throws IOException {
		String json = read(SHADERS + "cardinal_daemon_haze.json");
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		assertTrue(json.contains("{ \"name\": \"HazeCamera\", \"type\": \"float\", \"count\": 3"));
		assertTrue(json.contains("{ \"name\": \"HazeShape\", \"type\": \"float\", \"count\": 4"));
		assertTrue(json.contains("{ \"name\": \"HazeLean\", \"type\": \"float\", \"count\": 4"));
		assertTrue(json.contains("{ \"name\": \"HazeHead\", \"type\": \"float\", \"count\": 1"));
		for (String uniform : new String[] {"HazeSeed", "HazeState", "HazeTint", "HazeLean", "HazeCamera", "HazeShape"}) {
			assertTrue(fragment.contains("uniform") && fragment.contains(uniform), uniform + " read by the shader");
		}
	}

	@Test
	void raysAreMarchedFrontToBackThroughTheBox() throws IOException {
		String vertex = read(SHADERS + "cardinal_daemon_haze.vsh");
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		assertTrue(vertex.contains("localPos = vec3(UV0.x, mix(-HazeShape.w, HazeShape.w, Color.r), UV0.y);"),
				"the box's own coordinates, independent of the view");
		assertTrue(fragment.contains("const int MARCH_STEPS = 56;"));
		assertTrue(fragment.contains("for (int i = 0; i < MARCH_STEPS; i++)"));
		assertTrue(fragment.contains("if (inside == gl_FrontFacing) discard;"),
				"one ray per pixel outside the box, rays from the eye inside it");
		assertTrue(fragment.contains("vec3 inv = sgn / max(abs(rd), vec3(0.000001));"), "no division by zero");
		assertTrue(fragment.contains("if (transmit < 0.02) break;"), "dense smoke stops the march early");
		assertTrue(fragment.contains("bool inside = all(lessThan(abs(ro), halfSize + vec3(0.15)));"),
				"a camera at a face still marches from the eye, so the daemon never blinks out as it passes into you");
		assertTrue(fragment.contains("float stepLen = STEP_HEIGHT * height;"), "a fixed step: short rays cost less");
		assertTrue(fragment.contains("if (t > tFar) break;"));
		assertTrue(fragment.contains("float clearance = figure(f);"));
		assertTrue(fragment.contains("tNext = t + max(stepLen, (clearance - EMPTY_DISTANCE) * SKIP_SAFETY * height);"),
				"empty space is strided over, so a long streaming box still reaches the smoke");
	}

	@Test
	void theShaderAvoidsUndefinedSmoothsteps() throws IOException {
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		java.util.regex.Matcher calls = java.util.regex.Pattern
				.compile("smoothstep\\(\\s*([0-9.]+)\\s*,\\s*([0-9.]+)\\s*,").matcher(fragment);
		while (calls.find()) {
			assertTrue(Double.parseDouble(calls.group(1)) < Double.parseDouble(calls.group(2)),
					"smoothstep edges must rise: " + calls.group());
		}
	}

	@Test
	void theHeadTurnsAndMovesAheadOfTheBody() throws IOException {
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		assertTrue(fragment.contains("float twist = (HazeHead - HazeShape.y) * smoothstep(0.35, 0.80, up);"),
				"the smoke twists from the body's facing to the head's");
		assertTrue(fragment.contains("v += HazeLean.xyz * smoothstep(0.6, 0.9, rise) * HEAD_LEAD * height;"),
				"the head drifts ahead along its motion while the base trails");
		assertTrue(fragment.contains("vec3 roF = toHead(ro + HazeLean.xyz * HEAD_LEAD * height);"),
				"the eyes ride the leading head");
	}

	@Test
	void inFlightTheBodyLiesAlongItsPathHeadFirstLookingWhereItGoes() throws IOException {
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		String json = read(SHADERS + "cardinal_daemon_haze.json");
		assertTrue(fragment.contains("uniform vec4 HazeTilt;"));
		assertTrue(json.contains("{ \"name\": \"HazeTilt\", \"type\": \"float\", \"count\": 4"));
		assertTrue(fragment.contains("vec3 upright = unyaw(turnAbout(v / HazeShape.x, HazeTilt.xyz, -HazeTilt.w), HazeShape.y);"),
				"the body is stood back up from its tilt along its path, diving or climbing, crown first");
		assertTrue(fragment.contains("vec3 centre = turnAbout(vec3(0.0, 0.35, 0.0), HazeTilt.xyz, HazeTilt.w);"),
				"the head rides the tilted body");
		assertTrue(fragment.contains("vec3 roF = toHead("), "the eyes are found in the head's own frame");
		assertTrue(fragment.contains("vec3 lightF = unyaw(turnAbout(light, HazeTilt.xyz, -HazeTilt.w), HazeShape.y);"),
				"lit from the sky above, whichever way the body lies");
	}

	@Test
	void inMotionTheSmokeStreamsCoilsAndFrays() throws IOException {
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		String json = read(SHADERS + "cardinal_daemon_haze.json");
		assertTrue(fragment.contains("uniform vec2 HazeFlow;"));
		assertTrue(json.contains("{ \"name\": \"HazeFlow\", \"type\": \"float\", \"count\": 2"));
		assertTrue(fragment.contains("vec3 streaming(vec3 f)"), "the tail stretches, coils and fans out behind");
		assertTrue(fragment.contains("const float TAIL_STRETCH = " + DaemonHaze.TAIL_STRETCH + ";"),
				"the box is sized for the same stretch");
		assertTrue(fragment.contains("(f.y * 6.0 + HazeFlow.x * 3.6) / (1.0 + 1.5 * HazeFlow.y)"),
				"the smoke flows back over the body and draws out into streaks along it");
		assertTrue(fragment.contains("HazeFlow.x * 1.8"), "its lumps flow back with it");
	}

	@Test
	void threeMonolithEyesLookOutOfTheHead() throws IOException {
		String fragment = read(SHADERS + "cardinal_daemon_haze.fsh");
		assertTrue(fragment.contains("vec4 monolithEye("), "the Sanguine Monolith's almond eye");
		int calls = fragment.split("= monolithEye\\(", -1).length - 1;
		assertEquals(3, calls, "a larger centre eye and two tilted side eyes");
		assertTrue(fragment.contains("float facing = smoothstep(0.25, 0.65, normal.z);"),
				"the eyes fade as the head's surface turns away");
	}

	@Test
	void theStaffSmokesWhileTheDaemonIsAbroad() throws IOException {
		String json = read(SHADERS + "cardinal_staff_haze.json");
		String fragment = read(SHADERS + "cardinal_staff_haze.fsh");
		assertTrue(json.contains("\"vertex\": \"hemomancy:world/cardinal_daemon_haze\""), "the same box vertex shader");
		assertTrue(json.contains("\"fragment\": \"hemomancy:world/cardinal_staff_haze\""));
		assertTrue(fragment.contains("float turn = rise * 3.0"), "the smoke curls as it rises");
		assertTrue(fragment.contains("if (inside == gl_FrontFacing) discard;"));
	}
}
