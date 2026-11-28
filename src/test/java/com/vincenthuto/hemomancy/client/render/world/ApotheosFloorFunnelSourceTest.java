package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ApotheosFloorFunnelSourceTest {
	private static final Path SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_floor_funnel.json");
	private static final Path SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_floor_funnel.vsh");
	private static final Path SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_floor_funnel.fsh");
	private static final Path HAZE_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_haze.json");
	private static final Path HAZE_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_haze.vsh");
	private static final Path HAZE_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_haze.fsh");
	private static final Path GLOW_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_glow.json");
	private static final Path GLOW_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_glow.vsh");
	private static final Path GLOW_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_portal_glow.fsh");
	private static final Path WALL_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_membrane.json");
	private static final Path WALL_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_membrane.vsh");
	private static final Path WALL_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_membrane.fsh");
	private static final Path CEILING_CORE_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_core.json");
	private static final Path CEILING_CORE_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_core.vsh");
	private static final Path CEILING_CORE_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_core.fsh");
	private static final Path CEILING_ATMOSPHERE_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_atmosphere.json");
	private static final Path CEILING_ATMOSPHERE_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_atmosphere.vsh");
	private static final Path CEILING_ATMOSPHERE_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_atmosphere.fsh");
	private static final Path RIM_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_top_rim.json");
	private static final Path RIM_SHADER_VERTEX = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_top_rim.vsh");
	private static final Path RIM_SHADER_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/apotheos_wall_top_rim.fsh");
	private static final Path REFERENCE = Path.of("docs/HEMOMANCY_REFERENCE.md");
	private static final Path LORE_REFERENCE = Path.of("docs/LORE_REFERENCE.md");

	private ApotheosFloorFunnelSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertFileExists("apotheos floor shader json", SHADER_JSON);
		assertFileExists("apotheos floor vertex shader", SHADER_VERTEX);
		assertFileExists("apotheos floor fragment shader", SHADER_FRAGMENT);
		assertFileExists("apotheos portal haze shader json", HAZE_SHADER_JSON);
		assertFileExists("apotheos portal haze vertex shader", HAZE_SHADER_VERTEX);
		assertFileExists("apotheos portal haze fragment shader", HAZE_SHADER_FRAGMENT);
		assertFileExists("apotheos portal glow shader json", GLOW_SHADER_JSON);
		assertFileExists("apotheos portal glow vertex shader", GLOW_SHADER_VERTEX);
		assertFileExists("apotheos portal glow fragment shader", GLOW_SHADER_FRAGMENT);
		assertFileExists("apotheos wall membrane shader json", WALL_SHADER_JSON);
		assertFileExists("apotheos wall membrane vertex shader", WALL_SHADER_VERTEX);
		assertFileExists("apotheos wall membrane fragment shader", WALL_SHADER_FRAGMENT);
		assertFileExists("apotheos ceiling core shader json", CEILING_CORE_SHADER_JSON);
		assertFileExists("apotheos ceiling core vertex shader", CEILING_CORE_SHADER_VERTEX);
		assertFileExists("apotheos ceiling core fragment shader", CEILING_CORE_SHADER_FRAGMENT);
		assertFileExists("apotheos ceiling atmosphere shader json", CEILING_ATMOSPHERE_SHADER_JSON);
		assertFileExists("apotheos ceiling atmosphere vertex shader", CEILING_ATMOSPHERE_SHADER_VERTEX);
		assertFileExists("apotheos ceiling atmosphere fragment shader", CEILING_ATMOSPHERE_SHADER_FRAGMENT);
		assertFileExists("apotheos wall-top rim shader json", RIM_SHADER_JSON);
		assertFileExists("apotheos wall-top rim vertex shader", RIM_SHADER_VERTEX);
		assertFileExists("apotheos wall-top rim fragment shader", RIM_SHADER_FRAGMENT);
		assertFileMissing("removed shared apotheos ceiling mass shader json",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_mass.json"));
		assertFileMissing("removed shared apotheos ceiling mass vertex shader",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_mass.vsh"));
		assertFileMissing("removed shared apotheos ceiling mass fragment shader",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_mass.fsh"));
		assertFileMissing("removed apotheos ceiling canopy shader json",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_canopy.json"));
		assertFileMissing("removed apotheos ceiling canopy vertex shader",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_canopy.vsh"));
		assertFileMissing("removed apotheos ceiling canopy fragment shader",
				Path.of("src/main/resources/assets/hemomancy/shaders/core/world/apotheos_ceiling_canopy.fsh"));

		String shaderJson = read(SHADER_JSON);
		String vertexShader = read(SHADER_VERTEX);
		String fragmentShader = read(SHADER_FRAGMENT);
		String hazeShaderJson = read(HAZE_SHADER_JSON);
		String hazeVertexShader = read(HAZE_SHADER_VERTEX);
		String hazeFragmentShader = read(HAZE_SHADER_FRAGMENT);
		String glowShaderJson = read(GLOW_SHADER_JSON);
		String glowVertexShader = read(GLOW_SHADER_VERTEX);
		String glowFragmentShader = read(GLOW_SHADER_FRAGMENT);
		String wallShaderJson = read(WALL_SHADER_JSON);
		String wallVertexShader = read(WALL_SHADER_VERTEX);
		String wallFragmentShader = read(WALL_SHADER_FRAGMENT);
		String ceilingCoreShaderJson = read(CEILING_CORE_SHADER_JSON);
		String ceilingCoreVertexShader = read(CEILING_CORE_SHADER_VERTEX);
		String ceilingCoreFragmentShader = read(CEILING_CORE_SHADER_FRAGMENT);
		String ceilingAtmosphereShaderJson = read(CEILING_ATMOSPHERE_SHADER_JSON);
		String ceilingAtmosphereVertexShader = read(CEILING_ATMOSPHERE_SHADER_VERTEX);
		String ceilingAtmosphereFragmentShader = read(CEILING_ATMOSPHERE_SHADER_FRAGMENT);
		String rimShaderJson = read(RIM_SHADER_JSON);
		String rimVertexShader = read(RIM_SHADER_VERTEX);
		String rimFragmentShader = read(RIM_SHADER_FRAGMENT);
		String reference = read(REFERENCE);
		String loreReference = read(LORE_REFERENCE);

		assertContains("shader json points to vertex program", shaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_floor_funnel\"");
		assertContains("shader json exposes ring speed", shaderJson,
				"\"name\": \"RingSpeed\"");
		assertContains("shader json exposes meat noise scale", shaderJson,
				"\"name\": \"MeatNoiseScale\"");
		assertContains("shader json exposes center void radius", shaderJson,
				"\"name\": \"CenterVoidRadius\"");
		assertContains("shader json defaults to a tighter center void", shaderJson,
				"\"name\": \"CenterVoidRadius\", \"type\": \"float\", \"count\": 1, \"values\": [ 0.095 ]");
		assertContains("portal haze shader json points to vertex program", hazeShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_portal_haze\"");
		assertContains("portal haze shader json exposes outward speed", hazeShaderJson,
				"\"name\": \"OutwardSpeed\"");
		assertContains("portal haze shader json exposes center void radius", hazeShaderJson,
				"\"name\": \"CenterVoidRadius\"");
		assertContains("portal glow shader json points to vertex program", glowShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_portal_glow\"");
		assertContains("portal glow shader json exposes glow intensity", glowShaderJson,
				"\"name\": \"GlowIntensity\"");
		assertContains("portal glow shader json exposes glow radius", glowShaderJson,
				"\"name\": \"GlowRadius\"");
		assertContains("portal glow shader json defaults to the accepted glow radius", glowShaderJson,
				"\"name\": \"GlowRadius\", \"type\": \"float\", \"count\": 1, \"values\": [ 0.42 ]");
		assertContains("portal glow shader json exposes center void radius", glowShaderJson,
				"\"name\": \"CenterVoidRadius\"");
		assertContains("wall membrane shader json points to vertex program", wallShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_wall_membrane\"");
		assertContains("wall membrane shader json exposes fiber scale", wallShaderJson,
				"\"name\": \"FiberScale\"");
		assertContains("wall membrane shader json exposes trace intensity", wallShaderJson,
				"\"name\": \"TraceIntensity\"");
		assertContains("wall membrane shader json exposes red glow intensity", wallShaderJson,
				"\"name\": \"RedGlowIntensity\"");
		assertContains("wall membrane shader json exposes ceiling fade start", wallShaderJson,
				"\"name\": \"CeilingFadeStart\"");
		assertContains("wall membrane shader json exposes ceiling fade end", wallShaderJson,
				"\"name\": \"CeilingFadeEnd\"");
		assertContains("ceiling core shader json points to vertex program", ceilingCoreShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_ceiling_core\"");
		assertContains("ceiling core shader json exposes core noise scale", ceilingCoreShaderJson,
				"\"name\": \"CoreNoiseScale\"");
		assertContains("ceiling core shader json exposes core undulation intensity", ceilingCoreShaderJson,
				"\"name\": \"CoreUndulationIntensity\"");
		assertContains("ceiling core shader json exposes yellow glow intensity", ceilingCoreShaderJson,
				"\"name\": \"YellowGlowIntensity\"");
		assertContains("ceiling core shader json exposes green orb intensity", ceilingCoreShaderJson,
				"\"name\": \"GreenOrbIntensity\"");
		assertNotContains("ceiling core shader json should not expose rim glow intensity", ceilingCoreShaderJson,
				"\"name\": \"RimGlowIntensity\"");
		assertContains("ceiling atmosphere shader json points to vertex program", ceilingAtmosphereShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_ceiling_atmosphere\"");
		assertContains("ceiling atmosphere shader json exposes atmosphere noise scale", ceilingAtmosphereShaderJson,
				"\"name\": \"AtmosphereNoiseScale\"");
		assertContains("ceiling atmosphere shader json exposes storm intensity", ceilingAtmosphereShaderJson,
				"\"name\": \"StormIntensity\"");
		assertContains("ceiling atmosphere shader json exposes atmosphere opacity", ceilingAtmosphereShaderJson,
				"\"name\": \"AtmosphereOpacity\"");
		assertContains("wall-top rim shader json points to vertex program", rimShaderJson,
				"\"vertex\": \"hemomancy:world/apotheos_wall_top_rim\"");
		assertContains("wall-top rim shader json exposes rim glow intensity", rimShaderJson,
				"\"name\": \"RimGlowIntensity\"");
		assertContains("wall-top rim shader json exposes rim pulse speed", rimShaderJson,
				"\"name\": \"RimPulseSpeed\"");

		assertContains("vertex shader lowers the center into a funnel", vertexShader,
				"funnelDrop");
		assertContains("vertex shader steepens the lower funnel curve", vertexShader,
				"pow(1.0 - radial, 1.72)");
		assertContains("vertex shader raises outer bands gradually", vertexShader,
				"outerRise");
		assertContains("vertex shader passes funnel depth to fragment shader", vertexShader,
				"funnelDepth =");
		assertContains("vertex shader keeps the center aperture dark and open", vertexShader,
				"centerAperture =");
		assertNotContains("vertex shader should not use Java float suffixes", vertexShader,
				"2f");
		assertContains("portal haze vertex shader passes radial distance", hazeVertexShader,
				"radialDistance =");
		assertContains("portal haze vertex shader keeps the center aperture dark and open", hazeVertexShader,
				"centerAperture =");
		assertContains("portal glow vertex shader passes radial distance", glowVertexShader,
				"radialDistance =");
		assertContains("portal glow vertex shader keeps the center aperture dark and open", glowVertexShader,
				"centerAperture =");
		assertContains("wall membrane vertex shader passes wall angle", wallVertexShader,
				"wallAngleT =");
		assertContains("wall membrane vertex shader passes wall height", wallVertexShader,
				"wallHeightT =");
		assertContains("ceiling core vertex shader passes ceiling angle", ceilingCoreVertexShader,
				"ceilingAngleT =");
		assertContains("ceiling core vertex shader passes ceiling radius", ceilingCoreVertexShader,
				"ceilingRadialT =");
		assertContains("ceiling core vertex shader shifts the organic surface", ceilingCoreVertexShader,
				"organicShift");
		assertContains("ceiling core vertex shader exposes inner surface irregularity", ceilingCoreVertexShader,
				"innerSurfaceIrregularity");
		assertContains("ceiling core vertex shader creates cellular inner surface bumps", ceilingCoreVertexShader,
				"cellularSurfaceBump");
		assertContains("ceiling core vertex shader animates inner roughness with a crawl phase", ceilingCoreVertexShader,
				"innerSurfaceCrawlTime");
		assertContains("ceiling core vertex shader pulses roughness amplitude over time", ceilingCoreVertexShader,
				"innerSurfacePulse");
		assertContains("ceiling core vertex shader pushes inner roughness sideways as geometry", ceilingCoreVertexShader,
				"surfacePosition.xz += unitCircle * innerSurfaceRadialPush");
		assertNotContains("ceiling core vertex shader should not use Java float suffixes", ceilingCoreVertexShader,
				"2f");
		assertContains("ceiling atmosphere vertex shader passes ceiling angle", ceilingAtmosphereVertexShader,
				"ceilingAngleT =");
		assertContains("ceiling atmosphere vertex shader passes ceiling radius", ceilingAtmosphereVertexShader,
				"ceilingRadialT =");
		assertContains("ceiling atmosphere vertex shader shifts the storm shell", ceilingAtmosphereVertexShader,
				"stormShift");
		assertNotContains("ceiling atmosphere vertex shader should not use Java float suffixes",
				ceilingAtmosphereVertexShader, "2f");

		assertContains("fragment shader computes radial distance", fragmentShader,
				"radialDistance");
		assertContains("fragment shader converts angular uv to seam-safe circle coordinates", fragmentShader,
				"unitCircle");
		assertNotContains("fragment shader should not drive meat noise from non-wrapping raw angle", fragmentShader,
				"angle * 0.74");
		assertNotContains("fragment shader should not drive fiber noise from non-wrapping raw angle", fragmentShader,
				"angle * 1.91");
		assertNotContains("fragment shader should not drive vein noise from non-wrapping raw angle", fragmentShader,
				"angle * 3.7");
		assertContains("fragment shader animates expanding concentric rings", fragmentShader,
				"expandingRing");
		assertContains("fragment shader uses dense base concentric ring spacing", fragmentShader,
				"float ringDensity = 34.0");
		assertContains("fragment shader widens primary bands", fragmentShader,
				"float denseWideRing");
		assertContains("fragment shader tightens bands near the portal start", fragmentShader,
				"portalStartTightness");
		assertContains("fragment shader eases bands wider toward the outer edge", fragmentShader,
				"outwardBandWidening");
		assertContains("fragment shader varies ring width with soft procedural noise", fragmentShader,
				"ringWidthNoise");
		assertContains("fragment shader adds extra narrow striations near rainbow color changes", fragmentShader,
				"colorChangeStriations");
		assertContains("fragment shader softens rainbow color-change striations", fragmentShader,
				"softColorChangeStriations");
		assertContains("fragment shader keeps an empty black center", fragmentShader,
				"centerVoid");
		assertContains("fragment shader breaks bands with meaty noise", fragmentShader,
				"meatNoise");
		assertContains("fragment shader creates mostly dark clotted red material", fragmentShader,
				"clottedRed");
		assertContains("fragment shader keeps black gaps between rings", fragmentShader,
				"blackGap");
		assertContains("fragment shader narrows the perceived black gaps", fragmentShader,
				"narrowGapDarkening");
		assertContains("fragment shader computes inter-ring space for denser filled gaps", fragmentShader,
				"interRingSpace");
		assertContains("fragment shader broadens colored fill across gaps", fragmentShader,
				"broadGapFill");
		assertContains("fragment shader fills dark gaps between rings with haze", fragmentShader,
				"interRingHaze");
		assertContains("fragment shader creates soft drifting fog between rings", fragmentShader,
				"driftingInterRingFog");
		assertNotContains("fragment shader should not create discrete particle speckles", fragmentShader,
				"particleSpeckle");
		assertNotContains("fragment shader should not name the soft fog as particles", fragmentShader,
				"interRingParticles");
		assertContains("fragment shader adds rare arterial highlights", fragmentShader,
				"arterialHighlight");
		assertContains("fragment shader adds occasional white-hot ring cuts", fragmentShader,
				"whiteHotSheen");
		assertContains("fragment shader confines rainbow to the portal edge", fragmentShader,
				"portalRainbowMask");
		assertContains("fragment shader maps rainbow across the start of the rings", fragmentShader,
				"portalRainbowProgress");
		assertContains("fragment shader defines prism red", fragmentShader,
				"prismRed");
		assertContains("fragment shader defines prism magenta", fragmentShader,
				"prismMagenta");
		assertContains("fragment shader defines prism purple", fragmentShader,
				"prismPurple");
		assertContains("fragment shader defines prism lilac", fragmentShader,
				"prismLilac");
		assertContains("fragment shader defines prism light blue", fragmentShader,
				"prismLightBlue");
		assertContains("fragment shader defines prism cyan", fragmentShader,
				"prismCyan");
		assertContains("fragment shader defines prism green", fragmentShader,
				"prismGreen");
		assertContains("fragment shader defines prism yellow", fragmentShader,
				"prismYellow");
		assertContains("fragment shader defines prism orange", fragmentShader,
				"prismOrange");
		assertContains("fragment shader returns portal rainbow to red", fragmentShader,
				"mix(prismOrange, prismRed");
		assertNotContains("fragment shader should not require a static texture sampler", fragmentShader,
				"sampler2D");
		assertNotContains("fragment shader should not use Java float suffixes", fragmentShader,
				"2f");
		assertContains("portal haze fragment shader creates pink-purple haze flecks", hazeFragmentShader,
				"pinkPurpleFlecks");
		assertContains("portal haze fragment shader launches flecks out of the portal", hazeFragmentShader,
				"outwardPortalFlow");
		assertContains("portal haze fragment shader keeps flecks strongest near the portal rim", hazeFragmentShader,
				"portalRimEmitter");
		assertContains("portal haze fragment shader uses soft haze instead of hard particles", hazeFragmentShader,
				"softFleckHaze");
		assertContains("portal haze fragment shader makes flecks smaller", hazeFragmentShader,
				"smallerHazeFlecks");
		assertContains("portal haze fragment shader makes flecks brighter", hazeFragmentShader,
				"brighterHazeCore");
		assertContains("portal haze fragment shader slows outward fleck travel", hazeFragmentShader,
				"slowerOutwardFlow");
		assertContains("portal haze fragment shader increases fleck count", hazeFragmentShader,
				"numerousHazeFlecks");
		assertContains("portal haze fragment shader keeps motes visible independent of base rings", hazeFragmentShader,
				"standaloneMoteVisibility");
		assertContains("portal haze fragment shader adds self-lit mote emission", hazeFragmentShader,
				"selfLitMoteEmission");
		assertContains("portal haze fragment shader gives motes their own opacity floor", hazeFragmentShader,
				"moteOpacityFloor");
		assertContains("portal haze fragment shader builds a discrete dust mote field", hazeFragmentShader,
				"dustMoteField");
		assertContains("portal haze fragment shader renders individual dust motes instead of clouds", hazeFragmentShader,
				"individualDustMotes");
		assertContains("portal haze fragment shader ejects motes from the void rim", hazeFragmentShader,
				"voidEjectedDustMotes");
		assertContains("portal haze fragment shader keeps dust motes visible long enough to read", hazeFragmentShader,
				"longLivedDustMotes");
		assertContains("portal haze fragment shader concentrates dust motes at the black-to-red rim", hazeFragmentShader,
				"voidRimConcentration");
		assertContains("portal haze fragment shader fades motes before the magenta-to-cyan bands", hazeFragmentShader,
				"magentaCyanFalloff");
		assertContains("portal haze fragment shader limits mote field to the first few rings", hazeFragmentShader,
				"firstFewRingMoteField");
		assertContains("portal haze fragment shader boosts mote density at the inner portal edge", hazeFragmentShader,
				"portalEdgeDensityBoost");
		assertContains("portal haze fragment shader tapers the visible mote field at its edge", hazeFragmentShader,
				"visibleFieldEdgeTaper");
		assertContains("portal haze fragment shader suppresses motes by the cyan-magenta area", hazeFragmentShader,
				"cyanMagentaMoteSuppression");
		assertNotContains("portal haze fragment shader should not require a static texture sampler", hazeFragmentShader,
				"sampler2D");
		assertContains("portal glow fragment shader creates a subtle back glow", glowFragmentShader,
				"subtlePortalBackGlow");
		assertContains("portal glow fragment shader keeps the portal center pitch black", glowFragmentShader,
				"pitchBlackCenter");
		assertContains("portal glow fragment shader fades by roughly one third of the visible portal", glowFragmentShader,
				"oneThirdGlowFalloff");
		assertContains("portal glow fragment shader extends luminance toward green layers", glowFragmentShader,
				"extendedGreenLayerGlowReach");
		assertContains("portal glow fragment shader feathers the outer glow edge softly", glowFragmentShader,
				"softOuterGlowFeather");
		assertContains("portal glow fragment shader adds ring luminance without replacing rings", glowFragmentShader,
				"ringLuminanceBacklight");
		assertContains("portal glow fragment shader has enough opacity headroom to survive later ring compositing",
				glowFragmentShader, "glowOpacityHeadroom");
		assertContains("portal glow fragment shader boosts behind-ring visibility after later layers blend over it",
				glowFragmentShader, "behindRingGlowSurvival");
		assertNotContains("portal glow fragment shader should not require a static texture sampler", glowFragmentShader,
				"sampler2D");
		assertContains("wall membrane fragment shader uses seam-safe cylindrical coordinates", wallFragmentShader,
				"unitCircle");
		assertContains("wall membrane fragment shader creates deep teal-black fungal fibers", wallFragmentShader,
				"deepTealBlack");
		assertContains("wall membrane fragment shader lifts the wall out of near-black", wallFragmentShader,
				"readableTealMembrane");
		assertContains("wall membrane fragment shader adds controlled readability without washing out black", wallFragmentShader,
				"wallReadabilityLift");
		assertContains("wall membrane fragment shader adds a low red wall glow", wallFragmentShader,
				"redLowWallGlow");
		assertContains("wall membrane fragment shader feathers the lower wall into the portal floor",
				wallFragmentShader, "wallFloorBlendFeather");
		assertContains("wall membrane fragment shader extends red glow down into the floor rim", wallFragmentShader,
				"portalFloorGlowBlend");
		assertContains("wall membrane fragment shader keeps pale web traces subtle", wallFragmentShader,
				"subtlePaleWebTrace");
		assertContains("wall membrane fragment shader brightens pale traces enough to read", wallFragmentShader,
				"visiblePaleTraceBoost");
		assertContains("wall membrane fragment shader raises wall opacity headroom", wallFragmentShader,
				"wallOpacityHeadroom");
		assertContains("wall membrane fragment shader fades before the ceiling pass", wallFragmentShader,
				"ceilingHandoffFade");
		assertNotContains("wall membrane fragment shader should not require a static texture sampler", wallFragmentShader,
				"sampler2D");
		assertNotContains("wall membrane fragment shader should not include nodules", wallFragmentShader,
				"wallNodule");
		assertNotContains("wall membrane fragment shader should not include suspended droplets", wallFragmentShader,
				"suspendedDroplet");
		assertContains("ceiling core fragment shader uses seam-safe circular coordinates", ceilingCoreFragmentShader,
				"unitCircle");
		assertContains("ceiling core fragment shader creates red and purple organic mass", ceilingCoreFragmentShader,
				"meatyCoreColor");
		assertContains("ceiling core fragment shader has a solid red fleshy inner core", ceilingCoreFragmentShader,
				"solidFleshCore");
		assertContains("ceiling core fragment shader fills the underside as solid tissue", ceilingCoreFragmentShader,
				"solidUndersideFill");
		assertContains("ceiling core fragment shader lifts the underside out of black-hole darkness",
				ceilingCoreFragmentShader, "undersideMassLift");
		assertContains("ceiling core fragment shader overwrites the pole with solid flesh color",
				ceilingCoreFragmentShader, "centerPoleFleshFill");
		assertContains("ceiling core fragment shader keeps void black away from the exact center",
				ceilingCoreFragmentShader, "centerVoidSuppression");
		assertContains("ceiling core vertex shader damps pole writhe to avoid lens distortion", ceilingCoreVertexShader,
				"centerWritheMask");
		assertContains("ceiling core vertex shader roughens the inner planetoid surface", ceilingCoreVertexShader,
				"innerSurfaceRoughnessMask");
		assertContains("ceiling core fragment shader shades inner surface irregularity", ceilingCoreFragmentShader,
				"innerSurfaceIrregularity");
		assertContains("ceiling core fragment shader makes irregularity highlights drift over time",
				ceilingCoreFragmentShader, "animatedRidgeGleam");
		assertContains("ceiling core fragment shader adds layered planetoid depth", ceilingCoreFragmentShader,
				"planetoidLayerDepth");
		assertContains("ceiling core fragment shader shades the limb as a rounded body", ceilingCoreFragmentShader,
				"planetoidLimbShade");
		assertContains("ceiling core vertex shader uses core undulation tuning", ceilingCoreVertexShader,
				"CoreUndulationIntensity");
		assertContains("ceiling core shader json declares core undulation uniform", ceilingCoreShaderJson,
				"\"CoreUndulationIntensity\"");
		assertNotContains("ceiling core fragment shader should not alpha-feather the bottom into a hole",
				ceilingCoreFragmentShader, "centerFeather");
		assertNotContains("ceiling core shader should not include atmosphere alpha masking", ceilingCoreFragmentShader,
				"stormAlphaMask");
		assertContains("ceiling core fragment shader creates black and white tendril traces", ceilingCoreFragmentShader,
				"blackWhiteTendrilTrace");
		assertContains("ceiling core fragment shader creates yellow glow lighting", ceilingCoreFragmentShader,
				"yellowBiolume");
		assertOrder("ceiling core fragment shader defines yellow glow before the underside uses it",
				ceilingCoreFragmentShader, "float yellowBiolume", "float undersideMassLift");
		assertContains("ceiling core fragment shader creates green orb glow", ceilingCoreFragmentShader,
				"greenOrbGlow");
		assertContains("ceiling core fragment shader defines x-axis rotation", ceilingCoreFragmentShader,
				"vec3 rotateX(");
		assertContains("ceiling core fragment shader defines y-axis rotation", ceilingCoreFragmentShader,
				"vec3 rotateY(");
		assertContains("ceiling core fragment shader defines z-axis rotation", ceilingCoreFragmentShader,
				"vec3 rotateZ(");
		assertContains("ceiling core fragment shader samples a rotated sphere position", ceilingCoreFragmentShader,
				"rotatedSpherePosition");
		assertContains("ceiling core fragment shader derives organic noise from 3d sphere motion", ceilingCoreFragmentShader,
				"sphericalMassFlow");
		assertNotContains("ceiling core fragment shader should not rely on a single flat rotating circle",
				ceilingCoreFragmentShader, "rotatingCircle");
		assertNotContains("ceiling core fragment shader should not own rim glow", ceilingCoreFragmentShader,
				"rimGlow");
		assertNotContains("ceiling core fragment shader should not reference rim glow uniform", ceilingCoreFragmentShader,
				"RimGlowIntensity");
		assertNotContains("ceiling core fragment shader should not require a static texture sampler", ceilingCoreFragmentShader,
				"sampler2D");
		assertNotContains("ceiling core fragment shader should not use Java float suffixes", ceilingCoreFragmentShader,
				"2f");
		assertContains("ceiling atmosphere fragment shader creates violent storm bands", ceilingAtmosphereFragmentShader,
				"violentStormBands");
		assertContains("ceiling atmosphere fragment shader creates broken transparent shell alpha",
				ceilingAtmosphereFragmentShader, "stormAlphaMask");
		assertContains("ceiling atmosphere fragment shader creates yellow storm blooms",
				ceilingAtmosphereFragmentShader, "yellowStormBloom");
		assertContains("ceiling atmosphere fragment shader creates green storm blooms",
				ceilingAtmosphereFragmentShader, "greenStormBloom");
		assertContains("ceiling atmosphere fragment shader uses storm intensity uniform",
				ceilingAtmosphereFragmentShader, "StormIntensity");
		assertContains("ceiling atmosphere fragment shader uses opacity uniform", ceilingAtmosphereFragmentShader,
				"AtmosphereOpacity");
		assertContains("ceiling atmosphere vertex shader uses independent storm undulation",
				ceilingAtmosphereVertexShader, "stormWrithe");
		assertContains("ceiling atmosphere shader json declares storm intensity uniform", ceilingAtmosphereShaderJson,
				"\"StormIntensity\"");
		assertContains("ceiling atmosphere shader json declares atmosphere opacity uniform",
				ceilingAtmosphereShaderJson, "\"AtmosphereOpacity\"");
		assertNotContains("ceiling atmosphere shader should not contain solid core fill logic",
				ceilingAtmosphereFragmentShader, "solidFleshCore");
		assertNotContains("ceiling atmosphere shader should not use shared mass layer uniform",
				ceilingAtmosphereFragmentShader, "MassLayer");
		assertNotContains("ceiling core shader should not use shared layer opacity uniform",
				ceilingCoreFragmentShader, "LayerOpacity");
		assertContains("rim vertex shader passes rim angle", rimVertexShader,
				"rimAngleT =");
		assertContains("rim vertex shader passes rim width", rimVertexShader,
				"rimWidthT =");
		assertContains("rim fragment shader creates a separate rim core", rimFragmentShader,
				"separateRimCore");
		assertContains("rim fragment shader creates a separate rim halo", rimFragmentShader,
				"separateRimHalo");
		assertContains("rim fragment shader derives glow hue from chamber effect vertex color", rimFragmentShader,
				"rimGlowColor = max(vertexColor.rgb");
		assertContains("rim fragment shader builds heat color from configurable rim color", rimFragmentShader,
				"rimHeatColor = mix(rimGlowColor");
		assertNotContains("rim fragment shader should not bake the rim glow as blood red", rimFragmentShader,
				"vec3 bloodRed");
		assertNotContains("rim fragment shader should not bake the rim glow as hot orange", rimFragmentShader,
				"vec3 hotOrange");
		assertNotContains("rim fragment shader should not force configurable rim colors toward yellow-white heat",
				rimFragmentShader, "vec3(1.0, 0.78, 0.48)");
		assertNotContains("rim fragment shader should not add a standalone yellow-white heat layer",
				rimFragmentShader, "whiteHeat");
		assertContains("rim fragment shader uses seam-safe angular phase", rimFragmentShader,
				"seamSafeRimPhase");
		assertContains("rim fragment shader keeps the pulse periodic across the uv wrap", rimFragmentShader,
				"sin(seamSafeRimPhase * 8.0 - time * 5.2 + pulseNoise * 1.4)");
		assertNotContains("rim fragment shader should not pulse directly from the wrapping uv coordinate",
				rimFragmentShader, "sin(rimAngleT *");
		assertNotContains("rim fragment shader should not require a static texture sampler", rimFragmentShader,
				"sampler2D");
		assertContains("reference documents apotheos floor funnel", reference,
				"APOTHEOS floor funnel");
		assertContains("reference documents apotheos wall membrane", reference,
				"APOTHEOS wall membrane");
		assertContains("reference documents apotheos ceiling mass", reference,
				"APOTHEOS ceiling mass");
		assertNotContains("reference should not document removed apotheos ceiling canopy", reference,
				"APOTHEOS ceiling canopy");
		assertContains("reference documents renderer-only floor treatment", reference,
				"renderer-only");
		assertContains("reference documents renderer-only ceiling treatment", reference,
				"ceiling mass is renderer-only");
		assertNotContains("reference should not document removed sparse ceiling drops", reference,
				"sparse high hanging drops");
		assertNotContains("reference should not document removed deep hanging ceiling funnel", reference,
				"deep hanging ceiling funnel");
		assertContains("lore reference documents apotheos ceiling mass", loreReference,
				"Apotheos ceiling mass");
		assertNotContains("lore reference should no longer say the apotheos ceiling remains pending", loreReference,
				"APOTHEOS ceiling remains pending");
	}

	private static void assertFileExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertFileMissing(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": still exists " + path);
		}
	}

	private static void assertOrder(String label, String text, String first, String second) {
		int firstIndex = text.indexOf(first);
		int secondIndex = text.indexOf(second);
		if (firstIndex < 0) {
			throw new AssertionError(label + ": missing first marker " + first);
		}
		if (secondIndex < 0) {
			throw new AssertionError(label + ": missing second marker " + second);
		}
		if (firstIndex >= secondIndex) {
			throw new AssertionError(label + ": expected " + first + " before " + second);
		}
	}
}
