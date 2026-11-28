package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspGestures;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture.Gesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture.Gesture.*;

/**
 * How every kit's slots are played (blood moveset, stage 3, closing pass): for each kit owner in {@code ManipulationInit},
 * its gestures in each slot, the memory that answers each and the lang key of its one line. Each kit carries its table
 * ({@code .gestures(MovesetGestureInit.of(id))}), and the Reliquary, the radial and the HUD read it from the kit. The
 * owners come from the families' play code: where that code names a form through a constant
 * ({@link GlacialGraspGestures}, {@link UpdraftMoveRules}) the table reads the same constant; the Forms records' gestures
 * are pinned by {@code MovesetGestureGameTests}. Pure data: no registry is touched, so the JUnit tests read it as it is.
 *
 * <p>Plain blood's guard and movement key, which no kit carries, are {@link #PLAIN_GUARD} and {@link #PLAIN_MOVE}.
 */
public final class MovesetGestureInit {
	private static final Map<String, List<MovesetGesture>> KITS = new LinkedHashMap<>();

	/** Plain blood's guard: the block, and the Riposte when it is raised just in time. */
	public static final List<MovesetGesture> PLAIN_GUARD = List.of(
			new MovesetGesture(MovesetSlot.GUARD, HOLD, "hematic_riposte", line("plain", HOLD, "hematic_riposte")));
	/** Plain blood's movement key: the rush on the press, the cling or the tendon on the hold. */
	public static final List<MovesetGesture> PLAIN_MOVE = List.of(
			new MovesetGesture(MovesetSlot.MOVE, PRESS, "blood_rush", line("plain", PRESS, "blood_rush")),
			new MovesetGesture(MovesetSlot.MOVE, KEY_HOLD, "venous_cling", line("plain", KEY_HOLD, "venous_cling")),
			new MovesetGesture(MovesetSlot.MOVE, KEY_HOLD, "tendon_line", line("plain", KEY_HOLD, "tendon_line")));

	static {
		// ── Animus ──
		kit("blood_lash").light(TAP).heavy(HOLD).heavy(RELEASE);
		kit("blood_shot").heavy(RELEASE).heavy(RELEASE, "guided_blood_shot").heavy(FULL_CHARGE, "hematic_mortar")
				.heavy(ACCENT, "sanguine_halo");
		kit("blood_binding").heavy(HOLD).heavy(ACCENT);
		kit("lingering_blood_binding").heavy(HOLD).heavy(ACCENT);
		kit("chain_blood_binding").heavy(HOLD).heavy(ACCENT);
		kit("blood_lattice").heavy(HOLD).heavy(ACCENT);
		kit("living_land").heavy(HOLD).heavy(RELEASE);
		kit("hematic_tide").heavy(HOLD).heavy(RELEASE);
		kit("blood_cloud").heavy(QUICK_RELEASE).heavy(QUICK_RELEASE, "pursuing_blood_cloud").heavy(HOLD)
				.heavy(FULL_CHARGE, "expansive_blood_cloud").heavy(RELEASE).heavy(ACCENT, "sanguine_tempest");
		kit("hematic_slab").guard(HOLD).guard(RELEASE);

		// ── Flammeus ──
		kit("searing_lash").light(TAP).heavy(HOLD).heavy(RELEASE);
		kit("crimson_flame_conjuration").heavy(HOLD).heavy(ACCENT);
		kit("vitric_combustion").heavy(HOLD).heavy(RELEASE).heavy(ACCENT);
		kit("cauterizing_rebuke").guard(HOLD).guard(RELEASE);
		kit("scalding_updraft").move(PRESS, UpdraftMoveRules.Form.SCALDING.owner)
				.move(PRESS_UP, UpdraftMoveRules.Form.SOARING.owner)
				.move(PRESS_SNEAKING, UpdraftMoveRules.Form.EXPULSIVE.owner)
				.move(KEY_HOLD, UpdraftMoveRules.HANG_OWNER);

		// ── Congeatio ──
		kit("cruor_javelin").light(TAP).light(TAP_AGAIN).heavy(HOLD).heavy(RELEASE);
		kit("glacial_grasp").heavy(QUICK_RELEASE, GlacialGraspGestures.PULSE_OWNER).heavy(HOLD).heavy(ACCENT)
				.heavy(FULL_CHARGE, GlacialGraspGestures.SENTENCE_OWNER);
		kit("glacial_rampart").guard(HOLD);
		kit("glacial_course").move(PRESS).move(KEY_HOLD);

		// ── Ferric ──
		kit("blood_needle").light(TAP).heavy(QUICK_RELEASE).heavy(QUICK_RELEASE, "blood_needle_fan").heavy(HOLD)
				.heavy(HOLD, "blood_needle_lance").heavy(RELEASE).heavy(ACCENT);
		kit("sanguine_magnetism").heavy(QUICK_RELEASE).heavy(HOLD, "ferric_spikes").heavy(ACCENT, "ferric_spikes");
		kit("iron_retort").guard(HOLD);
		kit("ferric_recoil").move(PRESS);

		// ── Ductilis ──
		kit("synaptic_jolt").light(TAP).light(TAP_AGAIN).heavy(HOLD).heavy(ACCENT, "activation_potential")
				.heavy(FULL_CHARGE, "synaptic_storm");
		kit("hematic_rebuke").heavy(QUICK_RELEASE).heavy(HOLD, "sanguine_marionette").heavy(ACCENT, "hematic_impressment");
		kit("deadly_gaze").heavy(HOLD).heavy(RELEASE).heavy(FULL_CHARGE);
		kit("sanguine_ward").guard(HOLD);
		kit("saltatory_conduction").move(PRESS).move(PRESS_AGAIN);

		// ── Lux ──
		kit("hematic_flare").light(TAP).heavy(HOLD).heavy(ACCENT).heavy(FULL_CHARGE, "white_verdict");
		kit("specular_pane").guard(HOLD);
		kit("radiant_wake").move(KEY_HOLD);

		// ── Mortem ──
		kit("hemorrhage").light(TAP).light(TAP_AGAIN);
		kit("insatiable_hunger").heavy(QUICK_RELEASE).heavy(HOLD).heavy(HOLD, "carrion_communion")
				.heavy(ACCENT, "exsanguinate").heavy(ACCENT, "fruiting_contagion");
		kit("dead_pledge").guard(HOLD).guard(RELEASE);
		kit("gravewalk").move(PRESS).move(KEY_HOLD);

		// ── Tenebris ──
		kit("gloam_laceration").light(TAP).light(TAP_AGAIN).heavy(HOLD).heavy(RELEASE);
		kit("blood_eclipse").heavy(QUICK_RELEASE).heavy(HOLD).heavy(ACCENT);
		kit("umbral_rend").heavy(QUICK_RELEASE).heavy(HOLD).heavy(RELEASE).heavy(FULL_CHARGE, "eclipse_well")
				.heavy(ACCENT, "eclipse_well");
		kit("void_shroud").guard(HOLD);
		kit("umbral_step").move(PRESS).move(PRESS_BACK, "umbral_reversal");
	}

	private MovesetGestureInit() {
	}

	/** The gestures {@code kitOwner}'s kit declares, in order; empty for a memory with no table. */
	public static List<MovesetGesture> of(String kitOwner) {
		return List.copyOf(KITS.getOrDefault(kitOwner, List.of()));
	}

	/** Every kit owner's table, in registration order. */
	public static Map<String, List<MovesetGesture>> all() {
		return Collections.unmodifiableMap(KITS);
	}

	/** {@code moveset.hemomancy.gesture_line.<kit>.<gesture>[.<owner>]}: the owner is named only when it is not the kit's. */
	static String line(String kitOwner, Gesture gesture, String ownerId) {
		String key = "moveset.hemomancy.gesture_line." + kitOwner + "." + gesture.id();
		return ownerId.equals(kitOwner) ? key : key + "." + ownerId;
	}

	private static Table kit(String owner) {
		Table table = new Table(owner);
		KITS.put(owner, table.rows);
		return table;
	}

	/** One kit owner's rows as they are declared. */
	private static final class Table {
		private final String owner;
		private final List<MovesetGesture> rows = new ArrayList<>();

		private Table(String owner) {
			this.owner = owner;
		}

		Table light(Gesture gesture) {
			return add(MovesetSlot.LIGHT, gesture, owner);
		}

		Table light(Gesture gesture, String answeredBy) {
			return add(MovesetSlot.LIGHT, gesture, answeredBy);
		}

		Table heavy(Gesture gesture) {
			return add(MovesetSlot.HEAVY, gesture, owner);
		}

		Table heavy(Gesture gesture, String answeredBy) {
			return add(MovesetSlot.HEAVY, gesture, answeredBy);
		}

		Table guard(Gesture gesture) {
			return add(MovesetSlot.GUARD, gesture, owner);
		}

		Table move(Gesture gesture) {
			return add(MovesetSlot.MOVE, gesture, owner);
		}

		Table move(Gesture gesture, String answeredBy) {
			return add(MovesetSlot.MOVE, gesture, answeredBy);
		}

		private Table add(MovesetSlot slot, Gesture gesture, String answeredBy) {
			rows.add(new MovesetGesture(slot, gesture, answeredBy, line(owner, gesture, answeredBy)));
			return this;
		}
	}
}
