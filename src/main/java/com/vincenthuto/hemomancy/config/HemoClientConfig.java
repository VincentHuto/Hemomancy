package com.vincenthuto.hemomancy.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class HemoClientConfig {
    public static ModConfigSpec.BooleanValue MICROSCOPE_REDUCED_MOTION;
    public static ModConfigSpec.BooleanValue MICROSCOPE_LOW_DENSITY;
    public static ModConfigSpec.BooleanValue BOSS_BAR_FRAMES;
    public static ModConfigSpec.BooleanValue CINEMATIC_BOSS_SCENES;
    public static ModConfigSpec.BooleanValue BOSS_SCENE_SHAKE;
    public static ModConfigSpec.BooleanValue DIALOGUE_BRIEF_MODE;
    public static ModConfigSpec.BooleanValue WEAPON_ART_FOV_SHIFT;

	public static ModConfigSpec.IntValue HUD_LOCATION;
	public static ModConfigSpec.BooleanValue SHOW_BLOOD_VOLUME_HUD;
	public static ModConfigSpec.BooleanValue SHOW_GOURD_HUD;
	public static ModConfigSpec.EnumValue<CrasisGaugeDisplay> CRASIS_GAUGE_DISPLAY;
	public static ModConfigSpec.EnumValue<MorphlingHudMode> MORPHLING_HUD_MODE;
	public static ModConfigSpec.DoubleValue LASH_CAMERA_DAMPING;
	public static ModConfigSpec.BooleanValue USE_COOLDOWN_VIGNETTE;
	public static ModConfigSpec.BooleanValue RENDER_CROWN_POMES_AS_ITEMS;
	public static ModConfigSpec.BooleanValue RENDER_BLOOD_GOURD_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_VASCULARIUM_CHARM_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_MORPHLING_JAR_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_EQUIPPED_MORPHLING_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_EQUIPPED_MORPHLING_HAND_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_MORPHLING_MUTATION_LAYER;
	public static ModConfigSpec.BooleanValue RENDER_BLOOD_ORB_RENDERER;
	public static ModConfigSpec.BooleanValue RENDER_FANE_BOUNDARY;
	public static ModConfigSpec.EnumValue<FaneBoundaryStyle> FANE_BOUNDARY_STYLE;
	public static ModConfigSpec.BooleanValue RENDER_CARDINAL_RITE_FOG;
	public static ModConfigSpec.BooleanValue RENDER_HEART_NODE_SPREAD;
	public static ModConfigSpec.DoubleValue CARDINAL_RITE_FOG_VERTICAL_OFFSET;
	public static ModConfigSpec.BooleanValue RENDER_OCULIFLORA_REVEAL;
	public static ModConfigSpec.BooleanValue RENDER_CORTICAL_STORM;
	public static ModConfigSpec.BooleanValue RENDER_ICHOR_SMOG;
	public static ModConfigSpec.BooleanValue STYLIZED_STORM_AND_SMOG;
	public static ModConfigSpec.IntValue CORTICAL_STORM_DETAIL;
	public static ModConfigSpec.EnumValue<LowtideRuinStructureQuality> LOWTIDE_RUIN_STRUCTURE_QUALITY;
	public static ModConfigSpec.BooleanValue USE_LOW_POLY_VESPER_FIGHT_OUTER_RING;
	public static ModConfigSpec.EnumValue<CardinalRiteHudMode> CARDINAL_RITE_HUD;

	public enum LowtideRuinStructureQuality {
		HIGH,
		LOW,
		OFF
	}

	/** Where the Crasis Gauge's reading shows: on the wrist when raised, as a dial in the HUD, or both (2026-12-03). */
	public enum CrasisGaugeDisplay {
		WRIST,
		HUD,
		BOTH
	}

	public enum MorphlingHudMode {
		ATTACHED,
		LEGACY_ICON,
		OFF
	}

	/** How a Founding Fane's bounds are drawn: inscribed on the ground near and inside them, or as a dome everywhere. */
	public enum FaneBoundaryStyle {
		SURFACE,
		DOME
	}

	public enum CardinalRiteHudMode {
		OFF,
		FULL
	}

	public static void registerClientConfig(ModConfigSpec.Builder CLIENT_BUILDER) {
        CLIENT_BUILDER.push("microscope");
        MICROSCOPE_REDUCED_MOTION = CLIENT_BUILDER.translation("hemomancy.configuration.microscopeReducedMotion")
                .comment("Slow cellular motion and replace sudden displacement with fades.").define("reducedMotion", false);
        MICROSCOPE_LOW_DENSITY = CLIENT_BUILDER.translation("hemomancy.configuration.microscopeLowDensity")
                .comment("Show fewer cells without changing specimen information or examination time.").define("lowDensity", false);
        CLIENT_BUILDER.pop();
        CLIENT_BUILDER.push("boss_presentation");
        BOSS_BAR_FRAMES = CLIENT_BUILDER.translation("hemomancy.configuration.bossBarFrames")
                .comment("Draw each Hemomancy boss's bar in its own frame instead of the plain vanilla bar.").define("bossBarFrames", true);
        CINEMATIC_BOSS_SCENES = CLIENT_BUILDER.translation("hemomancy.configuration.cinematicBossScenes")
                .comment("Let boss openings move the camera. Off keeps the letterbox and title card but leaves the view with you.").define("cinematicBossScenes", true);
        BOSS_SCENE_SHAKE = CLIENT_BUILDER.translation("hemomancy.configuration.bossSceneShake")
                .comment("Shake the view during boss openings.").define("bossSceneShake", true);
        CLIENT_BUILDER.pop();
        CLIENT_BUILDER.push("debug");
        DIALOGUE_BRIEF_MODE = CLIENT_BUILDER.translation("hemomancy.configuration.dialogueBriefMode")
                .comment("Writing aid: show each NPC line and player response as a brief of what it is about and its tone, read from assets/hemomancy/dialogue_briefs, instead of the real text.")
                .define("dialogueBriefMode", false);
        CLIENT_BUILDER.pop();
		CLIENT_BUILDER.comment("Client settings for the power generator").push("powergen");

        HUD_LOCATION = CLIENT_BUILDER
                .comment("Location of Blood Volume Hud(Top Left =0,Top Right =1,Bottom Left =2,Bottom Right =3")
                .defineInRange("location", 0, 0, 3);

        SHOW_BLOOD_VOLUME_HUD = CLIENT_BUILDER.translation("hemomancy.configuration.showBloodVolumeHud")
                .comment("Show the blood vessel in the adaptive hematic HUD.").define("showBloodVolumeHud", true);
        SHOW_GOURD_HUD = CLIENT_BUILDER.translation("hemomancy.configuration.showGourdHud")
                .comment("Show an equipped gourd, horn or rib inside the hematic HUD.").define("showGourdHud", true);
        CRASIS_GAUGE_DISPLAY = CLIENT_BUILDER.translation("hemomancy.configuration.crasisGaugeDisplay")
                .comment("Where the Crasis Gauge's reading shows: WRIST (raise it with its key), HUD (a dial in the hematic HUD) or BOTH.")
                .defineEnum("crasisGaugeDisplay", CrasisGaugeDisplay.WRIST);

	MORPHLING_HUD_MODE = CLIENT_BUILDER
		.comment("Equipped morphling display: ATTACHED uses a static 32px gripping sprite, LEGACY_ICON uses the item sprite, and OFF hides it.")
		.defineEnum("morphlingHudMode", MorphlingHudMode.ATTACHED);

	WEAPON_ART_FOV_SHIFT = CLIENT_BUILDER.translation("hemomancy.configuration.weaponArtFovShift")
		.comment("Let a weapon-art wind-up's slowed step narrow the view, as vanilla does for any slowing. Off holds the view steady while you attack.")
		.define("weaponArtFovShift", false);

	LASH_CAMERA_DAMPING = CLIENT_BUILDER.translation("hemomancy.configuration.lashCameraDamping")
		.comment("How much the view is held steady while a lash is swung. 1.0 caps how fast the view may turn so a flick swings the lash and only nudges the view; 0.0 turns the view with the mouse as usual and the lash follows the crosshair.")
		.defineInRange("lashCameraDamping", 1.0D, 0.0D, 1.0D);

	USE_COOLDOWN_VIGNETTE = CLIENT_BUILDER
		.comment("Render Still Art cooldowns as full-screen vignette overlays. If false, they render as compact numerical timers beside the relevant HUD gauge.")
		.define("useCooldownVignette", true);

	RENDER_CROWN_POMES_AS_ITEMS = CLIENT_BUILDER
		.comment("Render Qliphoth Communion crown sockets using the real Qliphoth Pome item icon instead of filled HUD pips.")
		.define("renderCrownPomesAsItems", false);

        CLIENT_BUILDER.pop();

		CLIENT_BUILDER.comment("Client-side toggles for Hemomancy player render layers").push("render_layers");

		RENDER_BLOOD_GOURD_LAYER = CLIENT_BUILDER
				.comment("Render blood gourds and curved horns equipped in the gourd slot.")
				.define("renderBloodGourdLayer", true);

		RENDER_VASCULARIUM_CHARM_LAYER = CLIENT_BUILDER
				.comment("Render the Charm of Vascularium equipped on the player model.")
				.define("renderVasculariumCharmLayer", true);

		RENDER_MORPHLING_JAR_LAYER = CLIENT_BUILDER
				.comment("Render morphling jars equipped on the player model.")
				.define("renderMorphlingJarLayer", true);

		RENDER_EQUIPPED_MORPHLING_LAYER = CLIENT_BUILDER
				.comment("Render the equipped morphling on the player arm in third person.")
				.define("renderEquippedMorphlingLayer", true);

		RENDER_EQUIPPED_MORPHLING_HAND_LAYER = CLIENT_BUILDER
				.comment("Render the equipped morphling on the player hand in first person.")
				.define("renderEquippedMorphlingHandLayer", true);

		RENDER_MORPHLING_MUTATION_LAYER = CLIENT_BUILDER
				.comment("Render morphling mutation overlays and attachments on the player model.")
				.define("renderMorphlingMutationLayer", true);

		CLIENT_BUILDER.pop();

		CLIENT_BUILDER.comment("Client-side toggles for Hemomancy world rendering effects").push("world_rendering");

		RENDER_BLOOD_ORB_RENDERER = CLIENT_BUILDER
				.comment("Render the floating blood orb effect when holding a Sanguine Conduit. Sanguine Blob always renders its orb.")
				.define("renderBloodOrbRenderer", true);

		RENDER_FANE_BOUNDARY = CLIENT_BUILDER
				.comment("Render Founding Fane boundary domes and screen distortion.")
				.define("renderFaneBoundary", true);

		FANE_BOUNDARY_STYLE = CLIENT_BUILDER
				.comment("SURFACE (default) inscribes Engram glyphs over the ground inside a fane, with a ring where its bounds meet the ground, and fades the dome out as you come close; the dome still shows from a distance. DOME draws the dome everywhere.")
				.defineEnum("faneBoundaryStyle", FaneBoundaryStyle.SURFACE);

		RENDER_CARDINAL_RITE_FOG = CLIENT_BUILDER
				.comment("Render rolling red and black ground fog around active Harbinger cardinal rites.")
				.define("renderCardinalRiteFog", true);

		RENDER_HEART_NODE_SPREAD = CLIENT_BUILDER
				.comment("Render the mycelial spread over the ground of heart-node sanctums. Off hides it for every sanctum, whatever its owner set.")
				.define("heartNodeSpread", true);

		CARDINAL_RITE_FOG_VERTICAL_OFFSET = CLIENT_BUILDER
				.comment("Moves the diffuse cardinal rite smoke ring up or down in blocks.")
				.defineInRange("cardinalRiteFogVerticalOffset", 0.0D, -4.0D, 8.0D);

		CARDINAL_RITE_HUD = CLIENT_BUILDER
				.comment("Cardinal Rite status panel. OFF (default) lets the world show the rite: its sores, the world stage, visible strain and short action-bar lines. FULL restores the panel at the top of the screen.")
				.defineEnum("cardinalRiteHud", CardinalRiteHudMode.OFF);

		RENDER_OCULIFLORA_REVEAL = CLIENT_BUILDER
				.comment("Render Oculiflora Reticularis local network-sight markers.")
				.define("renderOculifloraReveal", true);

		RENDER_CORTICAL_STORM = CLIENT_BUILDER
				.comment("Render the thunderstorm that encloses each Vagrant Mind's archipelago in the Cortical Drift.")
				.define("renderCorticalStorm", true);

		CORTICAL_STORM_DETAIL = CLIENT_BUILDER
				.comment("How finely the Cortical Storm's cloud is drawn: its shader takes twice this many samples per pixel. Lower is faster.")
				.defineInRange("corticalStormDetail", 5, 3, 8);

		RENDER_ICHOR_SMOG = CLIENT_BUILDER
				.comment("Render the smog boiling off Phlegethontic ichor in its pools and falls.")
				.define("renderIchorSmog", true);

		STYLIZED_STORM_AND_SMOG = CLIENT_BUILDER
				.comment("Draw the Cortical Storm's clouds and the ichor smog stylized, as chunky pixels in flat bands of light. Off draws them smooth and fully detailed.")
				.define("stylizedStormAndSmog", true);

		LOWTIDE_RUIN_STRUCTURE_QUALITY = CLIENT_BUILDER
				.comment("Controls Mnemonic Lowtide Chamber ruin structure density. HIGH uses the full distant OBJ ruin field, LOW uses fewer OBJ ruin clusters, and OFF disables the ruin structures while keeping the Lowtide sky, lake, and fog.")
				.defineEnum("lowtideRuinStructureQuality", LowtideRuinStructureQuality.HIGH);

		USE_LOW_POLY_VESPER_FIGHT_OUTER_RING = CLIENT_BUILDER
				.comment("Use simplified low-poly stone faces for the distant Vesper fight floor. Disable to extend the subdivided high-resolution stone treatment through the full fading outer ring.")
				.define("useLowPolyVesperFightOuterRing", true);

		CLIENT_BUILDER.pop();
	}

	public static LowtideRuinStructureQuality lowtideRuinStructureQuality() {
		return LOWTIDE_RUIN_STRUCTURE_QUALITY == null
				? LowtideRuinStructureQuality.HIGH
				: LOWTIDE_RUIN_STRUCTURE_QUALITY.get();
	}

	public static boolean useLowPolyVesperFightOuterRing() {
		return USE_LOW_POLY_VESPER_FIGHT_OUTER_RING == null
				|| USE_LOW_POLY_VESPER_FIGHT_OUTER_RING.get();
	}

	public static boolean renderCorticalStorm() {
		return RENDER_CORTICAL_STORM == null || RENDER_CORTICAL_STORM.get();
	}

	public static boolean renderIchorSmog() {
		return RENDER_ICHOR_SMOG == null || RENDER_ICHOR_SMOG.get();
	}

	public static boolean stylizedStormAndSmog() {
		return STYLIZED_STORM_AND_SMOG == null || STYLIZED_STORM_AND_SMOG.get();
	}

	public static int corticalStormDetail() {
		return CORTICAL_STORM_DETAIL == null ? 5 : CORTICAL_STORM_DETAIL.get();
	}

	public static boolean bossBarFrames() {
		return BOSS_BAR_FRAMES == null || BOSS_BAR_FRAMES.get();
	}

	public static boolean cinematicBossScenes() {
		return CINEMATIC_BOSS_SCENES == null || CINEMATIC_BOSS_SCENES.get();
	}

	public static boolean bossSceneShake() {
		return BOSS_SCENE_SHAKE == null || BOSS_SCENE_SHAKE.get();
	}

	public static FaneBoundaryStyle faneBoundaryStyle() {
		return FANE_BOUNDARY_STYLE == null ? FaneBoundaryStyle.SURFACE : FANE_BOUNDARY_STYLE.get();
	}

	public static double lashCameraDamping() {
		return LASH_CAMERA_DAMPING == null ? 1.0D : LASH_CAMERA_DAMPING.get();
	}

	public static boolean weaponArtFovShift() {
		return WEAPON_ART_FOV_SHIFT != null && WEAPON_ART_FOV_SHIFT.get();
	}

	public static boolean dialogueBriefMode() {
		return DIALOGUE_BRIEF_MODE != null && DIALOGUE_BRIEF_MODE.get();
	}

	public static CardinalRiteHudMode cardinalRiteHud() {
		return CARDINAL_RITE_HUD == null ? CardinalRiteHudMode.OFF : CARDINAL_RITE_HUD.get();
	}

}
