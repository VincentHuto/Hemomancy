package com.vincenthuto.hemomancy.common.init;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Defines the spatial layout and parent-child relationships of the
 * manipulation tree displayed on the Skill Tree screen.
 * <p>
 * <b>To change where a manipulation appears or which manipulations are
 * connected, edit the entries below.</b>
 * <p>
 * Coordinates are in <i>content-space pixels</i> (the screen applies its own
 * pan and zoom on top). The manipulation tree is placed to the right of the
 * skill tree at an offset of {@link #TREE_OFFSET_X}.
 */
public class ManipulationTreeInit {

	/** All registered manipulation tree entries. */
	public static final List<ManipulationTreeEntry> ENTRIES = new ArrayList<>();

	/** Quick lookup by name. */
	public static final Map<String, ManipulationTreeEntry> BY_NAME = new HashMap<>();

	public static void init() {
		ENTRIES.clear();
		BY_NAME.clear();

		// Row 0 (top) — SUMMA
		register("blood_aneurysm",470,243, "blood_cloud");
		register("blood_cloud",510,193, "blood_shot");
		register("crimson_tithe",620,183, "blood_rush");

		// Row 1 (middle) — MEDIOCRITAS
		register("deadly_gaze",1080,160, "synaptic_jolt");
		register("summon_avatar",650,243, "blood_rush");
		register("hematic_riposte",690,283, "blood_rush");
		register("hematic_slab",745,283, "hematic_riposte");

		// Row 2 (bottom) — HUMILIS
		register("blood_shot",510,293, "blood_binding");
		register("blood_rush",590,243);
		register("blood_binding",560,353);
		register("tendon_line",620,353, "blood_binding");
		register("blood_lash",680,353, "tendon_line");
		register("venous_cling",620,413, "tendon_line");
		register("living_land",680,413, "venous_cling", "vital_effusion");
		register("hematic_tide",735,413, "living_land");
		register("vital_effusion",620,293, "blood_rush");
		register("conjure_blade",565,293, "vital_effusion", "blood_binding")
				.setSoftParents("conjure_staff");

		// Row 1 (middle) — MEDIOCRITAS
		register("blood_absorption",980,160);
		register("blood_projection",980,90);
		register("iron_retort",920,50, "sanguine_mending");
		register("ferric_recoil",970,115, "iron_retort");
		register("sanguine_magnetism",850,180, "iron_retort");
		register("ironhearted",806,130, "iron_retort");
		register("conjure_axe",985,30, "iron_retort")
				.setSoftParents("conjure_staff");

		// Row 2 (bottom) — HUMILIS / MEDIOCRITAS roots
		register("conjure_staff",1040,130, "blood_projection", "blood_absorption");
		// The Staff's mining (core-loop Track 8; 2026-11-28): Hewing digs from the bond at Degree 1, the crawl follows it.
		register("hematic_hewing",1040,60, "conjure_staff");
		register("lode_draw",960,250, "vascular_dowsing")
				.setSoftParents("hematic_hewing");
		register("sanguine_mending",910,130);
		register("vascular_dowsing",920,200, "sanguine_mending");
		register("blood_needle",850,250);

		// Row 0 (top) — MEDIOCRITAS
		register("sanguine_ward",952,184, "synaptic_jolt");

		// Row 1 (middle) — MEDIOCRITAS root

		// Row 2 (bottom) — HUMILIS
		register("synaptic_jolt",1140,170);
		register("conductive_mark",1025,120, "synaptic_jolt");
		register("saltatory_conduction",1185,225, "synaptic_jolt", "conductive_mark");
		register("hemolymphal_pulse",1020,200, "synaptic_jolt", "deadly_gaze");
		register("hematic_rebuke",1060,260, "deadly_gaze");
		register("sovereign_instinct",1120,290, "hematic_rebuke");
		register("conjure_crossbow",1110,220, "hemolymphal_pulse")
				.setSoftParents("conjure_staff");

		// Row 0 (top) — SUMMA
		register("unclosing_eye",1330,180, "hematic_flare");
		register("prismatic_reproof",1271,210, "hematic_flare");
		register("specular_pane",1236,245, "prismatic_reproof");

		// Row 1 (middle) — MEDIOCRITAS
		register("hematic_beacon",1261,270, "hematic_flare");
		register("lumen_suture",1291,130, "hematic_flare");

		// Row 2 (bottom) — HUMILIS
		register("hematic_flare",1195,140);
		register("conjure_spear",1191,220, "hematic_flare")
				.setSoftParents("conjure_staff");

		// Row 0 (top) — SUMMA
		register("osseous_bloom",1490,140, "glacial_rampart", "glacial_grasp");
		register("endless_hour",1550,200, "glacial_rampart");
		register("glacial_course",1440,140, "glacial_rampart");

		// Row 1 (middle) — MEDIOCRITAS
		register("glacial_rampart",1540,90);
		register("conjure_flail",1610,170, "glacial_rampart")
				.setSoftParents("conjure_staff");

		// Row 2 (bottom) — HUMILIS
		register("glacial_grasp",1620,90);
		register("cruor_javelin",1574,154, "glacial_grasp");

		register("vitric_combustion",1760,50, "pyretic_forge");
		register("searing_lash",1724,50, "sanguine_ignition");

		// Row 1 (middle) — MEDIOCRITAS
		register("cauterizing_rebuke",1730,110, "sanguine_ignition");
		register("pyretic_forge",1790,110, "sanguine_ignition");
		register("crimson_flame_conjuration",1870,180, "sanguine_ignition");
		register("conjure_torch",1850,110, "crimson_flame_conjuration")
				.setSoftParents("conjure_staff");

		// Row 2 (bottom) — HUMILIS
		register("sanguine_ignition",1790,180);
		register("scalding_updraft",1720,180, "sanguine_ignition");

		// Row 0 (top) — MEDIOCRITAS
		register("umbral_step",2010,100, "blood_eclipse");
		register("black_veil_covenant",1950,60, "void_shroud");

		// Row 1 (bottom) — HUMILIS / MEDIOCRITAS
		register("void_shroud",1870,70);
		register("gloam_laceration",2050,140);
		register("blood_eclipse",2010,40);
		register("conjure_claws",1950,120, "void_shroud")
				.setSoftParents("conjure_staff");

		// Row 0 (top) — SUMMA
		register("bloom_of_rot",2330,17, "hemorrhage");

		// Row 1 (middle) — MEDIOCRITAS
		register("grave_debt",2210,-53, "hemorrhage");
		register("blackhearted",2210,17, "grave_debt");

		// Degree 4–5 temper capstones
		register("crimson_coronation",480,134, "blood_cloud", "summon_avatar");
		register("iron_choir",850,70, "iron_retort", "ironhearted");
		register("living_circuit",1110,95, "conductive_mark");
		register("axonal_transduction",1170,95, "living_circuit");
		register("absolute_stillness",1470,220, "glacial_grasp");
		register("furnace_veins",1830,50, "vitric_combustion");
		register("phoenix_debt",1800,-10, "furnace_veins");
		register("penumbral_drift",1900,10, "black_veil_covenant");
		register("umbral_rend",2070,60, "blood_eclipse", "gloam_laceration");
		register("radiant_wake",1225,280, "hematic_beacon");
		register("lodestone_collapse",790,60, "iron_choir", "sanguine_magnetism");
		register("carrion_communion",2270,88, "blackhearted");
		register("funeral_bell",2270,143, "carrion_communion");
		register("insatiable_hunger",2330,-53, "hemorrhage");
		register("fruiting_contagion",2390,17, "insatiable_hunger");
		register("dead_pledge",2210,88, "blackhearted");
		register("gravewalk",2390,88, "fruiting_contagion");

		// Row 2 (bottom) — HUMILIS / MEDIOCRITAS
		register("hemorrhage",2270,-22, "lignum_mortis");
		register("lignum_mortis",2270,38);
	}

	private static ManipulationTreeEntry register(String name, int x, int y, String... parents) {
		ManipulationTreeEntry entry = new ManipulationTreeEntry(name, x, y, parents);
		ENTRIES.add(entry);
		BY_NAME.put(name, entry);
		return entry;
	}

}
