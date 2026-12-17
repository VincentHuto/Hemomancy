package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardParry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.KeyPress;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovePart;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveParts;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetKit;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.Sculptings;
import com.vincenthuto.hemomancy.common.manipulation.verb.UnaskedSculptings;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashTapStrike;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.util.RegistryLookup;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.*;
import com.vincenthuto.hemomancy.common.manipulation.animus.*;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.*;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.*;
import com.vincenthuto.hemomancy.common.manipulation.ferric.*;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.*;
import com.vincenthuto.hemomancy.common.manipulation.lux.*;
import com.vincenthuto.hemomancy.common.manipulation.mortem.*;
import com.vincenthuto.hemomancy.common.manipulation.saint.BloomOfRotManip;
import com.vincenthuto.hemomancy.common.manipulation.saint.BloomOfRotRules;
import com.vincenthuto.hemomancy.common.manipulation.saint.CrimsonTitheManip;
import com.vincenthuto.hemomancy.common.manipulation.saint.CrimsonTitheRules;
import com.vincenthuto.hemomancy.common.manipulation.saint.EndlessHourManip;
import com.vincenthuto.hemomancy.common.manipulation.saint.EndlessHourRules;
import com.vincenthuto.hemomancy.common.manipulation.saint.UnclosingEyeManip;
import com.vincenthuto.hemomancy.common.manipulation.saint.UnclosingEyeRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.*;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyReactions;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ManipulationInit {

	public static final ResourceKey<Registry<BloodManipulation>> MANIP_KEY = ResourceKey
			.createRegistryKey(Hemomancy.rloc("bloodmanipulations"));

	public static final DeferredRegister<BloodManipulation> MANIPS = DeferredRegister.create(MANIP_KEY,
			Hemomancy.MOD_ID);

	public static final Registry<BloodManipulation> MANIPS_TYPE_REGISTRY = MANIPS
			.makeRegistry(builder -> builder.maxId(Integer.MAX_VALUE - 1)
					.defaultKey(Hemomancy.rloc("blood_shot")));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_shot = MANIPS.register("blood_shot",
			() -> new BloodShotManip("blood_shot", 100, 0, 0, EnumManipulationType.QUICK, EnumManipulationRank.HUMILIS,
					EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD)
					.setCooldownTicks(10)
					.setKit(() -> MovesetKit.of().heavy("blood_shot", Sculptings::bloodShotVolley).gestures(MovesetGestureInit.of("blood_shot")).build())
					.setEntityCast(EntityCasts::bloodShot)
					.setDrudgeAction(DrudgeActions::bloodShot, Component.translatable("manipulation.hemomancy.blood_shot.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> guided_blood_shot = MANIPS.register("guided_blood_shot",
			() -> new BloodShotManip("guided_blood_shot", 140, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodShotManip.Mode.GUIDED)
					.setCooldownTicks(20)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_mortar = MANIPS.register("hematic_mortar",
			() -> new BloodShotManip("hematic_mortar", 200, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodShotManip.Mode.MORTAR)
					.setCooldownTicks(60)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_halo = MANIPS.register("sanguine_halo",
			() -> new BloodShotManip("sanguine_halo", 220, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodShotManip.Mode.HALO)
					.setCooldownTicks(120)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// Blood Shot's weapon-grip heavy casts each form through its own entry (blood moveset, stage 1).
	static {
		BloodShotVolleySculpting.forms(new BloodShotVolleySculpting.Forms(blood_shot, guided_blood_shot, hematic_mortar,
				sanguine_halo));
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_binding = MANIPS.register("blood_binding",
			() -> new BloodBindingManip("blood_binding", 125, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(60)
					.setKit(() -> MovesetKit.of().heavy("blood_binding", Sculptings::bloodBinding).gestures(MovesetGestureInit.of("blood_binding")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> lingering_blood_binding = MANIPS.register("lingering_blood_binding",
			() -> new BloodBindingManip("lingering_blood_binding", 165, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.LEGS,
					BloodBindingManip.Mode.LINGERING)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(80)
					.setKit(() -> MovesetKit.of().heavy("lingering_blood_binding", Sculptings::lingeringBloodBinding).gestures(MovesetGestureInit.of("lingering_blood_binding")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> chain_blood_binding = MANIPS.register("chain_blood_binding",
			() -> new BloodBindingManip("chain_blood_binding", 225, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.LEGS,
					BloodBindingManip.Mode.CHAIN)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(100)
					.setKit(() -> MovesetKit.of().heavy("chain_blood_binding", Sculptings::chainBloodBinding).gestures(MovesetGestureInit.of("chain_blood_binding")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> tendon_line = MANIPS.register("tendon_line",
			() -> move(MovePart.TENDON, new com.vincenthuto.hemomancy.common.manipulation.animus.TendonLineManip("tendon_line", 0, 0, 0,
					EnumManipulationType.QUICK, EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setKeyPress(KeyPress.REFUSES)
					.setProjectionSculpting(Sculptings::tendonLineThrow)
					.setAbsorptionSculpting(Sculptings::tendonLineHaul)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	/**
	 * The first strand a Harbinger meets (core-loop Track 12, CL-23), and since the blood moveset (stage 1) plain blood's
	 * light and heavy in the Staff's weapon grip: its tap and its charged whip.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_lash = MANIPS.register("blood_lash",
			() -> base(new com.vincenthuto.hemomancy.common.manipulation.animus.BloodLashManip("blood_lash", 0, 0, 0,
					EnumManipulationType.QUICK, EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setKeyPress(KeyPress.REFUSES)
					.setKit(() -> lashKit("blood_lash", Sculptings::bloodLash))
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")),
					MovesetSlot.LIGHT, MovesetSlot.HEAVY));

	/** Core-loop Track 9 (CL-17): held Projection wakes a patch of ground that strikes, or rises when nothing is near. */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> living_land = MANIPS.register("living_land",
			() -> new VerbsOnlyManip("living_land", 15, EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS,
					EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.REFUSES)
					.setKit(() -> MovesetKit.of().heavy("living_land", Sculptings::livingLand).gestures(MovesetGestureInit.of("living_land")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	/** Core-loop Track 9: the movement key, still held against a wall or ceiling, roots the player to it (MoveService). */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> venous_cling = MANIPS.register("venous_cling",
			() -> move(MovePart.CLING, new VerbsOnlyManip("venous_cling", 0, EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS,
					EnumVeinSections.LEGS)
					.setKeyPress(KeyPress.REFUSES)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	/**
	 * Blood moveset, stage 3 (Animus): Hematic Tide, a family of one. The heavy held with the feet on the ground gathers
	 * a crest of blood there; let go, it rolls along the ground, carrying what it may move and stopping what it cannot.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_tide = MANIPS.register("hematic_tide",
			() -> new VerbsOnlyManip("hematic_tide", 35, EnumManipulationRank.MAGISTER, EnumBloodTemper.ANIMUS,
					EnumVeinSections.BODY)
					.setCooldownTicks(60)
					.setKeyPress(KeyPress.REFUSES)
					.setKit(() -> MovesetKit.of().heavy("hematic_tide", Sculptings::hematicTide).gestures(MovesetGestureInit.of("hematic_tide")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	/**
	 * Blood moveset, stage 3 (Animus): Hematic Slab, Animus's one school guard. Aimed at a sturdy floor the guard raises a
	 * slab of blood there; aimed anywhere else it claims nothing and the plain block and the Riposte answer.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_slab = MANIPS.register("hematic_slab",
			() -> school(EnumBloodTemper.ANIMUS, MovesetSlot.GUARD, new VerbsOnlyManip("hematic_slab", 20,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setCooldownTicks(40)
					.setKeyPress(KeyPress.REFUSES)
					.setKit(() -> MovesetKit.of().guard("hematic_slab", Sculptings::hematicSlab).gestures(MovesetGestureInit.of("hematic_slab")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_marionette = MANIPS.register("sanguine_marionette",
            com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineMarionetteManip::new);

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_lattice = MANIPS.register("blood_lattice",
			() -> new BloodBindingManip("blood_lattice", 275, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.LEGS,
					BloodBindingManip.Mode.LATTICE)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(140)
					.setKit(() -> MovesetKit.of().heavy("blood_lattice", Sculptings::bloodLattice).gestures(MovesetGestureInit.of("blood_lattice")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> deadly_gaze = MANIPS.register("deadly_gaze",
			() -> new DeadlyGazeManip("deadly_gaze", 100, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.TENEBRIS)
					.setCooldownTicks(20)
					// Blood moveset, stage 3 (Ductilis): the Stare, a family of one. The hold charges free and stares the
					// body on its line down from half charge; the release casts the gaze through this entry.
					.setKit(() -> MovesetKit.of().heavy("deadly_gaze", Sculptings::deadlyGazeStare).gestures(MovesetGestureInit.of("deadly_gaze")).build())
					.setEntityCast(EntityCasts::deadlyGaze)
					.setDrudgeAction(DrudgeActions::deadlyGaze, Component.translatable("manipulation.hemomancy.deadly_gaze.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_rebuke = MANIPS.register("hematic_rebuke",
			() -> new HematicCommandManip("hematic_rebuke", 225, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD, false)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(100)
					// Blood moveset, stage 3 (Ductilis): the Command. The hold reads a body free; a quick release Rebukes it,
					// the hold makes it Sanguine Marionette's puppet and the accent seals it with Hematic Impressment, each
					// through its own entry.
					.setKit(() -> MovesetKit.of().heavy("hematic_rebuke", Sculptings::nerveCommand).gestures(MovesetGestureInit.of("hematic_rebuke")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_riposte = MANIPS.register("hematic_riposte",
			() -> base(new HematicRiposteManip("hematic_riposte", 60, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(40)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")),
					MovesetSlot.GUARD));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_impressment = MANIPS.register("hematic_impressment",
			() -> new HematicCommandManip("hematic_impressment", 500, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD, true)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(200)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// Blood moveset, stage 3 (Ductilis): a hit a Command puppet lands marks its victim, read after the hit lands.
	static {
		DamageStages.reader(NerveCommandSculpting::puppetHit);
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> summon_avatar = MANIPS.register("summon_avatar",
			() -> new SummonAvatarManip("summon_avatar", 10, 50, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setCooldownTicks(0)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> summon_avatar_arms = MANIPS.register("summon_avatar_arms",
			() -> chosen(new SummonAvatarManip("summon_avatar_arms", 18, 50, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setCooldownTicks(0)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> summon_avatar_armor = MANIPS.register("summon_avatar_armor",
			() -> chosen(new SummonAvatarManip("summon_avatar_armor", 26, 50, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setCooldownTicks(0)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> summon_avatar_legs = MANIPS.register("summon_avatar_legs",
			() -> chosen(new SummonAvatarManip("summon_avatar_legs", 35, 50, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setCooldownTicks(0)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> summon_avatar_complete = MANIPS.register("summon_avatar_complete",
			() -> chosen(new SummonAvatarManip("summon_avatar_complete", 45, 50, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setCooldownTicks(0)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_needle = MANIPS.register("blood_needle",
			() -> school(EnumBloodTemper.FERRIC, MovesetSlot.LIGHT, new BloodNeedleManip("blood_needle", 100, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FERRIC, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(10)
					// The needle family as one entry (blood moveset, stage 3): the flick is Ferric's school light, the heavy
					// the family's burst, chosen Fan and gathered volley, the Lance improving the hold once unlocked.
					.setKit(() -> MovesetKit.of().light(new NeedleFlickStrike("blood_needle"))
							.heavy("blood_needle", Sculptings::needleFamily).gestures(MovesetGestureInit.of("blood_needle")).build())
					.setEntityCast(EntityCasts::bloodNeedle)
					.setDrudgeAction(DrudgeActions::bloodNeedle, Component.translatable("manipulation.hemomancy.blood_needle.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_needle_fan = MANIPS.register("blood_needle_fan",
			() -> chosen(new BloodNeedleManip("blood_needle_fan", 140, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FERRIC, EnumVeinSections.HEAD,
					BloodNeedleManip.Mode.FAN)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(20)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_needle_lance = MANIPS.register("blood_needle_lance",
			() -> new BloodNeedleManip("blood_needle_lance", 150, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FERRIC, EnumVeinSections.HEAD,
					BloodNeedleManip.Mode.LANCE)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(25)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_cloud = MANIPS.register("blood_cloud",
			() -> new BloodCloudManip("blood_cloud", 300, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(40)
					.setKit(() -> MovesetKit.of().heavy("blood_cloud", Sculptings::bloodCloudCondense).gestures(MovesetGestureInit.of("blood_cloud")).build())
					.setEntityCast(EntityCasts::bloodCloud)
					.setDrudgeAction(DrudgeActions::bloodCloud, Component.translatable("manipulation.hemomancy.blood_cloud.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> expansive_blood_cloud = MANIPS.register("expansive_blood_cloud",
			() -> new BloodCloudManip("expansive_blood_cloud", 375, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodCloudManip.Mode.EXPANSIVE)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(60)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> pursuing_blood_cloud = MANIPS.register("pursuing_blood_cloud",
			() -> new BloodCloudManip("pursuing_blood_cloud", 425, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodCloudManip.Mode.PURSUING)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(80)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_tempest = MANIPS.register("sanguine_tempest",
			() -> new BloodCloudManip("sanguine_tempest", 600, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD,
					BloodCloudManip.Mode.TEMPEST)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(120)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// The Blood Cloud family's weapon-grip heavy lobs and pays through each form's own entry (blood moveset, stage 3).
	static {
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondenseSculpting.forms(
				new com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondenseSculpting.Forms(blood_cloud,
						expansive_blood_cloud, pursuing_blood_cloud, sanguine_tempest));
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_rush = MANIPS.register("blood_rush",
			() -> move(MovePart.RUSH, new BloodRushManip("blood_rush", 100, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.FLAMMEUS)
					.setCooldownTicks(160)
					.setDrudgeAction(DrudgeActions::bloodRush, Component.translatable("manipulation.hemomancy.blood_rush.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_aneurysm = MANIPS.register("blood_aneurysm",
			() -> new BloodAneurysmManip("blood_aneurysm", 260, 25, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(40)
					.setEntityCast(EntityCasts::bloodAneurysm)
					.setDrudgeAction(DrudgeActions::bloodAneurysm, Component.translatable("manipulation.hemomancy.blood_aneurysm.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> vital_effusion = MANIPS.register("vital_effusion",
			() -> new VitalEffusionManip("vital_effusion", 350, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.ANIMUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(60)
					.setDrudgeAction(DrudgeActions::vitalEffusion, Component.translatable("manipulation.hemomancy.vital_effusion.drudge"))
					.setProjectionSculpting(Sculptings::vitalEffusion));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> activation_potential = MANIPS.register("activation_potential",
			() -> new ActivationPotentialManip("activation_potential", 200, 10, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.DUCTILIS, EnumVeinSections.BODY)
					.setCooldownTicks(30)
					.setEntityCast(EntityCasts::activationPotential)
					.setDrudgeAction(DrudgeActions::activationPotential, Component.translatable("manipulation.hemomancy.activation_potential.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> synaptic_jolt = MANIPS.register("synaptic_jolt",
			() -> school(EnumBloodTemper.DUCTILIS, MovesetSlot.LIGHT, new SynapticJoltManip("synaptic_jolt", 150, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setCooldownTicks(25)
					.setProjectionSculpting(Sculptings::synapticJoltConductor)
					// Blood moveset, stage 3 (Ductilis): the arc tap is the school's light; the heavy is the Current, its forms
					// Activation Potential (the accent) and Synaptic Storm (the full-charge release).
					.setKit(() -> MovesetKit.of().light(new SynapticArcLight())
							.heavy("synaptic_jolt", Sculptings::synapticJoltCreature).gestures(MovesetGestureInit.of("synaptic_jolt")).build())
					.setEntityCast(EntityCasts::synapticJolt)
					.setDrudgeAction(DrudgeActions::synapticJolt, Component.translatable("manipulation.hemomancy.synaptic_jolt.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conductive_mark = MANIPS.register("conductive_mark",
			() -> new ConductiveMarkManip("conductive_mark", 150, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(50)
					.setEntityCast(EntityCasts::conductiveMark)
					.setDrudgeAction(DrudgeActions::conductiveMark, Component.translatable("manipulation.hemomancy.conductive_mark.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_ward = MANIPS.register("sanguine_ward",
			() -> school(EnumBloodTemper.DUCTILIS, MovesetSlot.GUARD, new SanguineWardManip("sanguine_ward", 40, 10, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.DUCTILIS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(20)
					// Blood moveset, stage 3 (Ductilis): the sheath, the ward's own pool round the whole body while held.
					.setKit(() -> MovesetKit.of().guard("sanguine_ward", Sculptings::sanguineSheath).gestures(MovesetGestureInit.of("sanguine_ward")).build())
					.setDrudgeAction(DrudgeActions::sanguineWard, Component.translatable("manipulation.hemomancy.sanguine_ward.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hemolymphal_pulse = MANIPS.register("hemolymphal_pulse",
			() -> new HemolymphalPulseManip("hemolymphal_pulse", 175, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(200)
					.setEntityCast(EntityCasts::hemolymphalPulse)
					.setDrudgeAction(DrudgeActions::hemolymphalPulse, Component.translatable("manipulation.hemomancy.hemolymphal_pulse.drudge")));

	/**
	 * Blood moveset, stage 3 (Ductilis): Saltatory Conduction, the school's movement. The movement key carries the caster
	 * as a signal along their charge, through each charged body and out past it, three in a chain; pinned, one leg.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> saltatory_conduction = MANIPS.register("saltatory_conduction",
			() -> school(EnumBloodTemper.DUCTILIS, MovesetSlot.MOVE, new SaltatoryConductionManip("saltatory_conduction", 30, 20, 0,
					EnumManipulationType.QUICK, EnumManipulationRank.SUMMA, EnumBloodTemper.DUCTILIS, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(30)
					.setKit(() -> MovesetKit.of().move(SaltatoryRun::new).gestures(MovesetGestureInit.of("saltatory_conduction")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.saltatory_conduction.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_blade = MANIPS.register("conjure_blade",
			() -> new StaffWeaponFormManip("conjure_blade", ItemInit.living_blade, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_axe = MANIPS.register("conjure_axe",
			() -> new StaffWeaponFormManip("conjure_axe", ItemInit.living_axe, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_spear = MANIPS.register("conjure_spear",
			() -> new StaffWeaponFormManip("conjure_spear", ItemInit.living_spear, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.LUX, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	/**
	 * The Living Harpoon (2026-12-10): the Whalesong Scrimshaw's form, flicked out under any Cradle Temper or none. A
	 * form nobody learns ({@code LivingStaffWeaponFormRules.isFittingForm}): no memory item, Loom recipe, tree node or
	 * Liber line, and no memory surface lists it. Its registered Temper is only a placeholder: the harpoon is a plain
	 * weapon, so the flick burns no Temper and its hits carry none (the owner, 2026-12-11).
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_harpoon = MANIPS.register("conjure_harpoon",
			() -> new StaffWeaponFormManip("conjure_harpoon", ItemInit.living_harpoon, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.ANIMUS, EnumVeinSections.ARMS)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_claws = MANIPS.register("conjure_claws",
			() -> new StaffWeaponFormManip("conjure_claws", ItemInit.living_baghnakh, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.TENEBRIS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_crossbow = MANIPS.register("conjure_crossbow",
			() -> new StaffWeaponFormManip("conjure_crossbow", ItemInit.living_crossbow, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.DUCTILIS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_torch = MANIPS.register("conjure_torch",
			() -> new StaffWeaponFormManip("conjure_torch", ItemInit.living_torch, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.LUX)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_flail = MANIPS.register("conjure_flail",
			() -> new StaffWeaponFormManip("conjure_flail", ItemInit.living_flail, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.CONGEATIO, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_sickle = MANIPS.register("conjure_sickle",
			() -> new StaffWeaponFormManip("conjure_sickle", ItemInit.living_sickle, 0, 0,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.WEAPON_FORM)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> conjure_staff = MANIPS.register("conjure_staff",
			() -> new ConjurationManip("conjure_staff", ItemInit.living_staff, 1000, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(40)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_absorption = MANIPS.register("blood_absorption",
			() -> new ConjurationManip("blood_absorption", ItemInit.blood_absorption, 1000, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setKeyPress(KeyPress.VERB_HAND)
					.setCooldownTicks(40)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_projection = MANIPS.register("blood_projection",
			() -> new ConjurationManip("blood_projection", ItemInit.blood_projection, 1000, 0, 0,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setKeyPress(KeyPress.VERB_HAND)
					.setCooldownTicks(40)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> crimson_flame_conjuration = MANIPS.register("crimson_flame_conjuration",
			() -> new CrimsonFlameConjurationManip("crimson_flame_conjuration", 150, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(15)
					.addProjectionSculpting(Sculptings::flameKindle)
					.setKit(() -> MovesetKit.of().heavy("crimson_flame_conjuration", Sculptings::crimsonFlamePaint).gestures(MovesetGestureInit.of("crimson_flame_conjuration")).build())
					.setEntityCast(EntityCasts::crimsonFlameConjuration)
					.setDrudgeAction(DrudgeActions::crimsonFlameConjuration, Component.translatable("manipulation.hemomancy.crimson_flame_conjuration.drudge")));

	// ── Utilitarian Manipulations ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_mending = MANIPS.register("sanguine_mending",
			() -> new SanguineMendingManip("sanguine_mending", 150, 0, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(30)
					.setProjectionSculpting(Sculptings::sanguineMending)
					.setDrudgeAction(DrudgeActions::sanguineMending, Component.translatable("manipulation.hemomancy.sanguine_mending.drudge")));



	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_flare = MANIPS.register("hematic_flare",
			() -> school(EnumBloodTemper.LUX, MovesetSlot.LIGHT, new HematicFlareManip("hematic_flare", 125, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.LUX, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.FLAMMEUS)
					.setCooldownTicks(30)
					// The Flare family as one entry (blood moveset, stage 3): the glint is its light and Lux's school light, the
					// searchlight its hold, the flash its accent, and a full-heat release looses the White Verdict (a form).
					.setKit(() -> MovesetKit.of().light(new FlareGlintLight()).heavy("hematic_flare", Sculptings::hematicFlareBeam).gestures(MovesetGestureInit.of("hematic_flare")).build())
					.setEntityCast(EntityCasts::hematicFlare)
					.setDrudgeAction(DrudgeActions::hematicFlare, Component.translatable("manipulation.hemomancy.hematic_flare.drudge"))));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> glacial_grasp = MANIPS.register("glacial_grasp",
			() -> new GlacialGraspManip("glacial_grasp", 125, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.CONGEATIO, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.TENEBRIS)
					.setCooldownTicks(20)
					.addProjectionSculpting(Sculptings::glacialFreeze)
					.setKit(() -> MovesetKit.of().heavy("glacial_grasp", Sculptings::glacialGraspHold).gestures(MovesetGestureInit.of("glacial_grasp")).build())
					.setAbsorptionSculpting(Sculptings::glacialThaw)
					.setEntityCast(EntityCasts::glacialGrasp)
					.setDrudgeAction(DrudgeActions::glacialGrasp, Component.translatable("manipulation.hemomancy.glacial_grasp.drudge")));

	// ── Mid-Game Utilitarian Manipulations (MEDIOCRITAS) ──


	public static final DeferredHolder<BloodManipulation, BloodManipulation> vascular_dowsing = MANIPS.register("vascular_dowsing",
			() -> new VascularDowsingManip("vascular_dowsing", 75, 0, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.LUX)
					.setCooldownTicks(40)
					.setProjectionSculpting(Sculptings::gougeCutting)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));


	/** The Staff's ore crawl (core-loop Track 8): held Projection follows a lode and breaks it on release. */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> lode_draw = MANIPS.register("lode_draw",
			() -> new StaffMiningManip("lode_draw", 10,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.LUX)
					.setKeyPress(KeyPress.REFUSES)
					.setProjectionSculpting(Sculptings::lodeDraw)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	/**
	 * The Staff's shaped cut (core-loop Track 8): held Projection cuts a tunnel, a face or a stair from the struck face.
	 * A Degree 1 memory since the pickaxe form was retired (2026-11-28), so the Staff digs from the bond.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_hewing = MANIPS.register("hematic_hewing",
			() -> new StaffMiningManip("hematic_hewing", 10,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setKeyPress(KeyPress.REFUSES)
					.setProjectionSculpting(Sculptings::hematicHewing)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> iron_retort = MANIPS.register("iron_retort",
			() -> school(EnumBloodTemper.FERRIC, MovesetSlot.GUARD, new IronRetortManip("iron_retort", 250, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(80)
					// Ferric's school guard (blood moveset, stage 3): the Retort, raised on a creature within six blocks.
					.setKit(() -> MovesetKit.of().guard("iron_retort", Sculptings::ironRetortGuard).gestures(MovesetGestureInit.of("iron_retort")).build())
					.setEntityCast(EntityCasts::ironRetort)
					.setDrudgeAction(DrudgeActions::ironRetort, Component.translatable("manipulation.hemomancy.iron_retort.drudge"))));

	// The Retort guard's hit rule takes a share off in the reduce band, after the plain block (blood moveset, stage 3).
	static {
		DamageStages.guard(DamageStages.GuardBand.REDUCE, IronRetortGuard::defend);
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> ironhearted = MANIPS.register("ironhearted",
			() -> new IronheartedManip("ironhearted", 600, 45, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.FERRIC, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(40)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_magnetism = MANIPS.register("sanguine_magnetism",
			() -> new SanguineMagnetismManip("sanguine_magnetism", 385, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.FERRIC, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(140)
					.setAbsorptionSculpting(Sculptings::itemDraw)
					// The Magnetism family as one entry (blood moveset, stage 3): the pillar on a quick release, the spike run
					// once Ferric Spikes is unlocked (paid through it). No guard of its own: the family guards with the Retort.
					.setKit(() -> MovesetKit.of().heavy("sanguine_magnetism", Sculptings::magnetismFamily).gestures(MovesetGestureInit.of("sanguine_magnetism")).build())
					.setEntityCast(EntityCasts::sanguineMagnetism)
					.setDrudgeAction(DrudgeActions::sanguineMagnetism, Component.translatable("manipulation.hemomancy.sanguine_magnetism.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> ferric_rampart = MANIPS.register("ferric_rampart",
			() -> new FerricBarrierManip("ferric_rampart", FerricConstructShapes.Kind.WALL)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS).setCooldownTicks(140)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.ferric_rampart.drudge")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> ferric_spikes = MANIPS.register("ferric_spikes",
			() -> new FerricBarrierManip("ferric_spikes", FerricConstructShapes.Kind.SPIKE)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS).setCooldownTicks(140)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.ferric_spikes.drudge")));

	/** Ferric's school movement (blood moveset, stage 3): the movement key's press pushes off a face or a needled body. */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> ferric_recoil = MANIPS.register("ferric_recoil",
			() -> school(EnumBloodTemper.FERRIC, MovesetSlot.MOVE, new FerricRecoilManip("ferric_recoil", 30, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(16)
					.setKit(() -> MovesetKit.of().move(FerricRecoilMove::new).gestures(MovesetGestureInit.of("ferric_recoil")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.ferric_recoil.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> pyretic_forge = MANIPS.register("pyretic_forge",
			() -> new PyreticForgeManip("pyretic_forge", 150, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(30)
					.setEntityCast(EntityCasts::pyreticForge)
					.setProjectionSculpting(Sculptings::pyreticForge)
					.setDrudgeAction(DrudgeActions::pyreticForge, Component.translatable("manipulation.hemomancy.pyretic_forge.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> umbral_step = MANIPS.register("umbral_step",
			() -> school(EnumBloodTemper.TENEBRIS, MovesetSlot.MOVE, new UmbralStepManip("umbral_step", 300, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.TENEBRIS, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(40)
					// Tenebris's school movement (blood moveset, stage 3): the press steps through shade; the hold stays plain.
					.setKit(() -> MovesetKit.of().move(ShadeStepMove::new).gestures(MovesetGestureInit.of("umbral_step")).build())
					.setEntityCast(EntityCasts::umbralStep)
					.setDrudgeAction(DrudgeActions::umbralStep, Component.translatable("manipulation.hemomancy.umbral_step.drudge"))));


	public static final DeferredHolder<BloodManipulation, BloodManipulation> prismatic_reproof = MANIPS.register("prismatic_reproof",
			() -> new PrismaticReproofManip("prismatic_reproof", 325, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.LUX, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(50)
					.setEntityCast(EntityCasts::prismaticReproof)
					.setDrudgeAction(DrudgeActions::prismaticReproof, Component.translatable("manipulation.hemomancy.prismatic_reproof.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hematic_beacon = MANIPS.register("hematic_beacon",
			() -> new HematicBeaconManip("hematic_beacon", 350, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.LUX, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(160)
					.setProjectionSculpting(Sculptings::luxTrace)
					.setEntityCast(EntityCasts::hematicBeacon)
					.setDrudgeAction(DrudgeActions::hematicBeacon, Component.translatable("manipulation.hemomancy.hematic_beacon.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> lumen_suture = MANIPS.register("lumen_suture",
			() -> new LumenSutureManip("lumen_suture", 250, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.LUX, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(120)
					.setDrudgeAction(DrudgeActions::lumenSuture, Component.translatable("manipulation.hemomancy.lumen_suture.drudge")));

	/**
	 * Blood moveset, stage 3 (Lux): Specular Pane, Lux's school guard. Sneak and hold in the weapon grip (or with the Living
	 * Spear out) and a pane of light returns what is thrown; a blow from the front is met as the plain block meets it and
	 * its striker is glared. Nothing to cast on R.
	 */
	public static final DeferredHolder<BloodManipulation, BloodManipulation> specular_pane = MANIPS.register("specular_pane",
			() -> school(EnumBloodTemper.LUX, MovesetSlot.GUARD, new SpecularPaneManip("specular_pane", 20,
					EnumManipulationRank.SUMMA, EnumBloodTemper.LUX, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setKeyPress(KeyPress.REFUSES)
					.setKit(() -> MovesetKit.of().guard("specular_pane", Sculptings::specularPane).gestures(MovesetGestureInit.of("specular_pane")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	// The pane meets melee in the reduce band (after the plain block, which never stands in while it is known), and reads
	// what its returned shots land (blood moveset, stage 3).
	static {
		DamageStages.guard(DamageStages.GuardBand.REDUCE, SpecularPaneGuard::struck);
		DamageStages.reader(SpecularPaneGuard::returned);
	}


	// ── CONGEATIO — expanded tempers ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> cryogenic_pulse = MANIPS.register("cryogenic_pulse",
			() -> new CryogenicPulseManip("cryogenic_pulse", 150, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.CONGEATIO, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.FLAMMEUS)
					.setCooldownTicks(30)
					.setEntityCast(EntityCasts::cryogenicPulse)
					.setDrudgeAction(DrudgeActions::cryogenicPulse, Component.translatable("manipulation.hemomancy.cryogenic_pulse.drudge")));



	public static final DeferredHolder<BloodManipulation, BloodManipulation> glacial_rampart = MANIPS.register("glacial_rampart",
			() -> school(EnumBloodTemper.CONGEATIO, MovesetSlot.GUARD, new GlacialRampartManip("glacial_rampart", 350, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.CONGEATIO, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(50)
					.setKit(() -> MovesetKit.of().guard("glacial_rampart", Sculptings::glacialRampart).gestures(MovesetGestureInit.of("glacial_rampart")).build())
					.setEntityCast(EntityCasts::glacialRampart)
					.setDrudgeAction(DrudgeActions::glacialRampart, Component.translatable("manipulation.hemomancy.glacial_rampart.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> osseous_bloom = MANIPS.register("osseous_bloom",
			() -> new OsseousBloomManip("osseous_bloom", 600, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.CONGEATIO, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(60)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// Congeatio's movement key (blood moveset, stage 3): the slide, and paving held; pinned, the rime bridge.
	public static final DeferredHolder<BloodManipulation, BloodManipulation> glacial_course = MANIPS.register("glacial_course",
			() -> school(EnumBloodTemper.CONGEATIO, MovesetSlot.MOVE, new GlacialCourseManip("glacial_course", 120, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.CONGEATIO, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(40)
					.setKit(() -> MovesetKit.of().move(GlacialCourseMove::new).gestures(MovesetGestureInit.of("glacial_course")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	// ── FLAMMEUS — expanded tempers ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> sanguine_ignition = MANIPS.register("sanguine_ignition",
			() -> new SanguineIgnitionManip("sanguine_ignition", 125, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(25)
					.setEntityCast(EntityCasts::sanguineIgnition)
					.setDrudgeAction(DrudgeActions::sanguineIgnition, Component.translatable("manipulation.hemomancy.sanguine_ignition.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> vitric_combustion = MANIPS.register("vitric_combustion",
			() -> new VitricCombustionManip("vitric_combustion", 350, 25, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.SUMMA, EnumBloodTemper.FLAMMEUS, EnumVeinSections.BODY)
					.setCooldownTicks(60)
					.setKit(() -> MovesetKit.of().heavy("vitric_combustion", Sculptings::vitricSeed).gestures(MovesetGestureInit.of("vitric_combustion")).build())
					.setEntityCast(EntityCasts::vitricCombustion)
					.setDrudgeAction(DrudgeActions::vitricCombustion, Component.translatable("manipulation.hemomancy.vitric_combustion.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> cauterizing_rebuke = MANIPS.register("cauterizing_rebuke",
			() -> school(EnumBloodTemper.FLAMMEUS, MovesetSlot.GUARD, new CauterizingRebukeManip("cauterizing_rebuke", 150, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(90)
					.setKit(() -> MovesetKit.of().guard("cauterizing_rebuke", Sculptings::cauteryGuard).gestures(MovesetGestureInit.of("cauterizing_rebuke")).build())
					.setDrudgeAction(DrudgeActions::cauterizingRebuke, Component.translatable("manipulation.hemomancy.cauterizing_rebuke.drudge"))));

	// Cautery meets a blow in the reduce band, after the plain block (blood moveset, stage 3).
	static {
		DamageStages.guard(DamageStages.GuardBand.REDUCE, CauteryGuard::block);
	}

	// Flammeus blood wakes for its spiller as crimson flame, a spurt of jets or a burst of napalm (ground blood, stage 2).
	static {
		SympathyReactions.register(EnumBloodTemper.FLAMMEUS, FlammeusWaking.TURN, FlammeusWaking.SPURT, FlammeusWaking.BURST,
				FlammeusWaking::touch, FlammeusWakingRules.FLAME_BURN_GAP);
	}

	// Animus blood wakes for its spiller as a beating bed, tendons that reel two enemies together, or crawling hearts
	// that rupture (ground blood, stage 3).
	static {
		SympathyReactions.register(EnumBloodTemper.ANIMUS, AnimusWaking.TURN, AnimusWaking.SEIZE, AnimusWaking.HEART,
				AnimusWaking::touch, AnimusWakingRules.BEAT_GAP);
	}

	// Ferric blood wakes for its spiller as standing filings, a snap that clashes two marked enemies together, or plates
	// that fold shut and crush (ground blood, stage 3).
	static {
		SympathyReactions.register(EnumBloodTemper.FERRIC, FerricWaking.TURN, FerricWaking.SNAP, FerricWaking.PLATES,
				FerricWaking::touch, FerricWakingRules.BURR_GAP);
	}

	// Mortem blood wakes for its spiller as a bed of rot, mold that reopens its body's next wound, or a fruiting body that
	// rides its host and seeds the enemies round it if the host dies (ground blood, stage 3). The mold reads what lands.
	static {
		SympathyReactions.register(EnumBloodTemper.MORTEM, MortemWaking.TURN, MortemWaking.MOLD, MortemWaking.FRUIT,
				MortemWaking::touch, MortemWakingRules.ROT_GAP);
		DamageStages.reader(MortemWakingSession::reopen);
	}

	// Congeatio blood wakes for its spiller as a slick glaze, frost climbing the two nearest enemies, or a frost front that
	// rimes what it passes and sets solid a body it brings to three levels (ground blood, stage 3). The slick is its own
	// per-tick session, so the turned pool registers no touch.
	static {
		SympathyReactions.register(EnumBloodTemper.CONGEATIO, CongeatioWaking.TURN, CongeatioWaking.CLIMB, CongeatioWaking.FRONT);
	}

	// Ductilis blood wakes for its spiller as a live pool that charges what stands in it (and conducts for Ductilis's own
	// moves while it lies live), an arc that jumps from the pool body to body, or an impulse that leaps enemy to enemy
	// breaking each one's attack (ground blood, stage 3). It starts no conduction network.
	static {
		SympathyReactions.register(EnumBloodTemper.DUCTILIS, DuctilisWaking.TURN, DuctilisWaking.ARC, DuctilisWaking.IMPULSE,
				DuctilisWaking::touch, DuctilisWakingRules.SHOCK_GAP);
	}

	// Lux blood wakes for its spiller as light (a real trace on its cell, and what stands in it lit), a prism sweep that
	// lights, wounds and unveils every enemy in reach, or a faceted eye that lights them all and turns hostile shots back
	// on their shooters as beams (ground blood, stage 3).
	static {
		SympathyReactions.register(EnumBloodTemper.LUX, LuxWaking.TURN, LuxWaking.SWEEP, LuxWaking.EYE,
				LuxWaking::touch, LuxWakingRules.LIGHT_GAP);
	}

	// Tenebris blood wakes for its spiller as shade (synthetic dark for Tenebris's own moves while it lies turned, a Veil
	// on its spiller standing in it, Obscured on the enemies in it), a low dark field that takes the spiller from every
	// enemy it reaches until it sinks, or shadows that cling to the nearest enemies' eyes, wounding them in pulses and
	// keeping the spiller from them (ground blood, stage 3).
	static {
		SympathyReactions.register(EnumBloodTemper.TENEBRIS, TenebrisWaking.TURN, TenebrisWaking.FIELD, TenebrisWaking.SHADOW,
				TenebrisWaking::touch, TenebrisWakingRules.SHADE_GAP);
		SympathyReactions.host(EnumBloodTemper.TENEBRIS, TenebrisWaking::host);
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> scalding_updraft = MANIPS.register("scalding_updraft",
			() -> school(EnumBloodTemper.FLAMMEUS, MovesetSlot.MOVE, new ScaldingUpdraftManip("scalding_updraft", 225, 5, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(80)
					.setKit(() -> MovesetKit.of().move(UpdraftMove::new).gestures(MovesetGestureInit.of("scalding_updraft")).build())
					.setEntityCast(EntityCasts::scaldingUpdraft)
					.setDrudgeAction(DrudgeActions::scaldingUpdraft, Component.translatable("manipulation.hemomancy.scalding_updraft.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> soaring_updraft = MANIPS.register("soaring_updraft",
			() -> new ScaldingUpdraftManip("soaring_updraft", 300, 5, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.LEGS,
					ScaldingUpdraftManip.Mode.SOARING)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(100)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> suspended_updraft = MANIPS.register("suspended_updraft",
			() -> new ScaldingUpdraftManip("suspended_updraft", 350, 5, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.LEGS,
					ScaldingUpdraftManip.Mode.SUSPENDED)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(120)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> expulsive_updraft = MANIPS.register("expulsive_updraft",
			() -> new ScaldingUpdraftManip("expulsive_updraft", 450, 5, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.LEGS,
					ScaldingUpdraftManip.Mode.EXPULSIVE)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(140)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// ── TENEBRIS — expanded tempers ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> void_shroud = MANIPS.register("void_shroud",
			() -> school(EnumBloodTemper.TENEBRIS, MovesetSlot.GUARD, new VoidShroudManip("void_shroud", 300, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.TENEBRIS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(20)
					// Tenebris's school guard (blood moveset, stage 3): the slip, only in shade.
					.setKit(() -> MovesetKit.of().guard("void_shroud", Sculptings::veilSlip).gestures(MovesetGestureInit.of("void_shroud")).build())
					.setEntityCast(EntityCasts::voidShroud)
					.setDrudgeAction(DrudgeActions::voidShroud, Component.translatable("manipulation.hemomancy.void_shroud.drudge"))));

	// The slip takes a blow off whole in the negate band, ahead of the plain block (blood moveset, stage 3).
	static {
		DamageStages.guard(DamageStages.GuardBand.NEGATE, VeilSlip::defend);
	}

	public static final DeferredHolder<BloodManipulation, BloodManipulation> gloam_laceration = MANIPS.register("gloam_laceration",
			() -> school(EnumBloodTemper.TENEBRIS, MovesetSlot.LIGHT, new GloamLacerationManip("gloam_laceration", 175, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.TENEBRIS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(35)
					.setKit(() -> lashKit("gloam_laceration", Sculptings::gloamLacerationLash))
					.setEntityCast(EntityCasts::gloamLaceration)
					.setDrudgeAction(DrudgeActions::gloamLaceration, Component.translatable("manipulation.hemomancy.gloam_laceration.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blood_eclipse = MANIPS.register("blood_eclipse",
			() -> new BloodEclipseManip("blood_eclipse", 300, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.TENEBRIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.LUX)
					.setCooldownTicks(45)
					.setAbsorptionSculpting(Sculptings::eclipseSnuff)
					.setKit(() -> MovesetKit.of().heavy("blood_eclipse", Sculptings::bloodEclipseDome).gestures(MovesetGestureInit.of("blood_eclipse")).build())
					.setEntityCast(EntityCasts::bloodEclipse)
					.setDrudgeAction(DrudgeActions::bloodEclipse, Component.translatable("manipulation.hemomancy.blood_eclipse.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> black_veil_covenant = MANIPS.register("black_veil_covenant",
			() -> new BlackVeilCovenantManip("black_veil_covenant", 425, 15, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.TENEBRIS, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(900)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> umbral_reversal = MANIPS.register("umbral_reversal",
			() -> new UmbralReversalManip("umbral_reversal", 375, 15, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.TENEBRIS, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(100)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));


	// ── MORTEM — expanded tempers ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> hemorrhage = MANIPS.register("hemorrhage",
			() -> school(EnumBloodTemper.MORTEM, MovesetSlot.LIGHT, new HemorrhageManip("hemorrhage", 75, 0, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(20)
					// Mortem's school light (blood moveset, stage 3): the reaping cut, a short cut that lays Blood Loss,
					// keeps Necrosis on and reaps on the third. The R cast stays the long-range opener.
					.setKit(() -> MovesetKit.of().light(new ReapingCutStrike()).gestures(MovesetGestureInit.of("hemorrhage")).build())
					.setEntityCast(EntityCasts::hemorrhage)
					.setDrudgeAction(DrudgeActions::hemorrhage, Component.translatable("manipulation.hemomancy.hemorrhage.drudge"))));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> lignum_mortis = MANIPS.register("lignum_mortis",
			() -> new LignumMortisManip("lignum_mortis", 30, 0, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(20)
					.setProjectionSculpting(Sculptings::lignumMortis)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> canopy_mortis = MANIPS.register("canopy_mortis",
			() -> new LignumMortisManip("canopy_mortis", 40, 0, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS,
					LignumMortisManip.Mode.CANOPY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(30)
					.setProjectionSculpting(Sculptings::canopyMortis)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> worked_lignum = MANIPS.register("worked_lignum",
			() -> new LignumMortisManip("worked_lignum", 50, 0, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS,
					LignumMortisManip.Mode.WORKED)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(40)
					.setProjectionSculpting(Sculptings::workedLignum)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> exsanguinate = MANIPS.register("exsanguinate",
			() -> new ExsanguinateManip("exsanguinate", 300, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.MORTEM, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(50)
					.setEntityCast(EntityCasts::exsanguinate)
					.setDrudgeAction(DrudgeActions::exsanguinate, Component.translatable("manipulation.hemomancy.exsanguinate.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> insatiable_hunger = MANIPS.register("insatiable_hunger",
			() -> new InsatiableHungerManip("insatiable_hunger", 100, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.HUMILIS, EnumBloodTemper.MORTEM, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(70)
					// The Hunger (blood moveset, stage 3): one loadout entry. A quick release bites, the hold drinks, the
					// attack button wrenches (Exsanguinate, its form) or fruits (Fruiting Contagion), and Carrion Communion
					// chosen for it forks the drink. Each gesture pays its own owner.
					.setKit(() -> MovesetKit.of().heavy("insatiable_hunger", Sculptings::hungerDraw).offers("carrion_communion").gestures(MovesetGestureInit.of("insatiable_hunger")).build())
					.setEntityCast(EntityCasts::insatiableHunger)
					.setDrudgeAction(DrudgeActions::insatiableHunger, Component.translatable("manipulation.hemomancy.insatiable_hunger.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> grave_debt = MANIPS.register("grave_debt",
			() -> new GraveDebtManip("grave_debt", 325, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.MORTEM, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(75)
					.setEntityCast(EntityCasts::graveDebt)
					.setDrudgeAction(DrudgeActions::graveDebt, Component.translatable("manipulation.hemomancy.grave_debt.drudge")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> blackhearted = MANIPS.register("blackhearted",
			() -> new BlackheartedManip("blackhearted", 0, 35, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.MORTEM, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> crimson_coronation = MANIPS.register("crimson_coronation",
			() -> new CrimsonCoronationManip("crimson_coronation", 600, 70, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD)
					.setCooldownTicks(120).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> sovereign_instinct = MANIPS.register("sovereign_instinct",
			() -> new SovereignInstinctManip("sovereign_instinct", 200, 60, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> axonal_transduction = MANIPS.register("axonal_transduction",
			AxonalTransductionManip::new);
	public static final DeferredHolder<BloodManipulation, BloodManipulation> synaptic_storm = MANIPS.register("synaptic_storm",
			() -> new SynapticStormManip("synaptic_storm", 490, 65, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setCooldownTicks(100).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> living_circuit = MANIPS.register("living_circuit",
			() -> new LivingCircuitManip("living_circuit", 30, 55, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.DUCTILIS, EnumVeinSections.BODY)
					.setCooldownTicks(80).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> white_verdict = MANIPS.register("white_verdict",
			() -> new WhiteVerdictManip("white_verdict", 735, 65, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.LUX, EnumVeinSections.HEAD)
					.setCooldownTicks(100).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> furnace_veins = MANIPS.register("furnace_veins",
			() -> new FurnaceVeinsManip("furnace_veins", 40, 55, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.FLAMMEUS, EnumVeinSections.BODY)
					.setCooldownTicks(100).setProjectionSculpting(Sculptings::furnaceVeins)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> phoenix_debt = MANIPS.register("phoenix_debt",
			() -> new PhoenixDebtManip("phoenix_debt", 1200, 75, 0, EnumManipulationType.PASSIVE,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.HEART)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> absolute_stillness = MANIPS.register("absolute_stillness",
			() -> new AbsoluteStillnessManip("absolute_stillness", 70, 65, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.CONGEATIO, EnumVeinSections.BODY)
					.setCooldownTicks(160).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> rimebound_sentence = MANIPS.register("rimebound_sentence",
			() -> new RimeboundSentenceManip("rimebound_sentence", 310, 55, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.CONGEATIO, EnumVeinSections.ARMS)
					.setCooldownTicks(120).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> iron_choir = MANIPS.register("iron_choir",
			() -> new IronChoirManip("iron_choir", 50, 60, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.FERRIC, EnumVeinSections.BODY)
					.setCooldownTicks(100).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> funeral_bell = MANIPS.register("funeral_bell",
			() -> new FuneralBellManip("funeral_bell", 430, 75, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.MORTEM, EnumVeinSections.HEART)
					.setCooldownTicks(160).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> carrion_communion = MANIPS.register("carrion_communion",
			() -> new CarrionCommunionManip("carrion_communion", 50, 60, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.MORTEM, EnumVeinSections.BODY)
					.setCooldownTicks(120).setAbsorptionSculpting(Sculptings::carrionDraw)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> penumbral_drift = MANIPS.register("penumbral_drift",
			() -> new PenumbralDriftManip("penumbral_drift", 75, 55, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.MAGISTER, EnumBloodTemper.TENEBRIS, EnumVeinSections.LEGS)
					.setCooldownTicks(60).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> eclipse_well = MANIPS.register("eclipse_well",
			() -> new EclipseWellManip("eclipse_well", 900, 65, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.TENEBRIS, EnumVeinSections.HEAD)
					.setCooldownTicks(140).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// ── Tier-gap fills (see docs/archive/audits/MANIPULATION_BALANCE_PLAN.md §6) ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> searing_lash = MANIPS.register("searing_lash",
			() -> school(EnumBloodTemper.FLAMMEUS, MovesetSlot.LIGHT, new SearingLashManip("searing_lash", 160, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FLAMMEUS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(30)
					.setKit(() -> lashKit("searing_lash", Sculptings::searingLashStrand))
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> cruor_javelin = MANIPS.register("cruor_javelin",
			() -> school(EnumBloodTemper.CONGEATIO, MovesetSlot.LIGHT, new CruorJavelinManip("cruor_javelin", 160, 10, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.CONGEATIO, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(25)
					// Congeatio's school light (blood moveset, stage 3): the recall of a stuck javelin first, else the rime
					// string; the heavy is the drawn javelin, a family of one.
					.setKit(() -> MovesetKit.of().light(new CruorJavelinLight())
							.heavy("cruor_javelin", Sculptings::cruorJavelinThrow).gestures(MovesetGestureInit.of("cruor_javelin")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> fruiting_contagion = MANIPS.register("fruiting_contagion",
			() -> new FruitingContagionManip("fruiting_contagion", 290, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.MORTEM, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(80)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// The Hunger's gestures cast and pay through each memory's own entry (blood moveset, stage 3). After all four fields.
	static {
		HungerDrawSculpting.forms(new HungerDrawSculpting.Forms(insatiable_hunger, exsanguinate, carrion_communion,
				fruiting_contagion));
	}

	// Mortem's guard key (blood moveset, stage 3): the pledge, the blows taken pledged and falling due once it closes,
	// redeemed by harming the afflicted; pinned, the R cast opens it for a shorter window with nothing held.
	public static final DeferredHolder<BloodManipulation, BloodManipulation> dead_pledge = MANIPS.register("dead_pledge",
			() -> school(EnumBloodTemper.MORTEM, MovesetSlot.GUARD, new DeadPledgeManip("dead_pledge", 120, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.MORTEM, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(300)
					.setKit(() -> MovesetKit.of().guard("dead_pledge", Sculptings::deadPledge).gestures(MovesetGestureInit.of("dead_pledge")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));

	// The pledge defers what every other defender left, last of all; it is redeemed by what lands on the afflicted.
	static {
		DamageStages.guard(DamageStages.GuardBand.DEFER, DeadPledgeTally::defer);
		DamageStages.reader(DeadPledgeTally::redeem);
	}

	// Mortem's movement key (blood moveset, stage 3): the walk under the ground; pinned, the same walk along the look.
	public static final DeferredHolder<BloodManipulation, BloodManipulation> gravewalk = MANIPS.register("gravewalk",
			() -> school(EnumBloodTemper.MORTEM, MovesetSlot.MOVE, new GravewalkManip("gravewalk", 30, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.MORTEM, EnumVeinSections.LEGS)
					.setSecondaryTend(EnumBloodTemper.ANIMUS)
					.setCooldownTicks(60)
					.setKit(() -> MovesetKit.of().move(GravewalkStrike::new).gestures(MovesetGestureInit.of("gravewalk")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> umbral_rend = MANIPS.register("umbral_rend",
			() -> new UmbralRendManip("umbral_rend", 450, 20, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.SUMMA, EnumBloodTemper.TENEBRIS, EnumVeinSections.ARMS)
					.setSecondaryTend(EnumBloodTemper.MORTEM)
					.setCooldownTicks(80)
					// The Rend (blood moveset, stage 3): Umbral Rend's family at the Cradle, Eclipse Well its form at level 3.
					.setKit(() -> MovesetKit.of().heavy("umbral_rend", Sculptings::umbralRendFamily).gestures(MovesetGestureInit.of("umbral_rend")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// The Rend's heavy casts each form through its own entry (blood moveset, stage 3).
	static {
		UmbralRendFamilySculpting.forms(new UmbralRendFamilySculpting.Forms(umbral_rend, eclipse_well));
	}

	// Ductilis's three families cast each form through its own entry (blood moveset, stage 3), named as the others are.
	static {
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting.forms(
				new com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting.Forms(synaptic_jolt,
						activation_potential, synaptic_storm));
		com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting.forms(
				new com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting.Forms(hematic_rebuke,
						sanguine_marionette, hematic_impressment));
		com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting.forms(
				new com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting.Forms(deadly_gaze));
	}

	// Lux's movement key (blood moveset, stage 3): the glide on the held key; pinned, the Wake's own channel. Re-ranked
	// from Magister to Summa so the school's movement is learnable at Degree 3.
	public static final DeferredHolder<BloodManipulation, BloodManipulation> radiant_wake = MANIPS.register("radiant_wake",
			() -> school(EnumBloodTemper.LUX, MovesetSlot.MOVE, new RadiantWakeManip("radiant_wake", 30, 20, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.SUMMA, EnumBloodTemper.LUX, EnumVeinSections.LEGS)
					.setCooldownTicks(80)
					.setKit(() -> MovesetKit.of().move(WakeGlideMove::new).gestures(MovesetGestureInit.of("radiant_wake")).build())
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))));
	public static final DeferredHolder<BloodManipulation, BloodManipulation> lodestone_collapse = MANIPS.register("lodestone_collapse",
			() -> new LodestoneCollapseManip("lodestone_collapse", 610, 65, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.FERRIC, EnumVeinSections.BODY)
					.setCooldownTicks(140).setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> thread_ripper = MANIPS.register("thread_ripper",
			() -> new ThreadRipperManip("thread_ripper", 300, 0, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.SUMMA, EnumBloodTemper.DUCTILIS, EnumVeinSections.HEAD)
					.setSecondaryTend(EnumBloodTemper.TENEBRIS)
					.setCooldownTicks(240)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.thread_ripper.drudge")));

	// ── SAINT — Canon Memories (imprinted from Sainted Mausoleums) ──

	public static final DeferredHolder<BloodManipulation, BloodManipulation> crimson_tithe = MANIPS.register("crimson_tithe",
			() -> new CrimsonTitheManip("crimson_tithe", CrimsonTitheRules.UPKEEP_PER_SECOND, 25, 0, EnumManipulationType.CONTINUOUS,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.ANIMUS, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.FERRIC)
					.setCooldownTicks(CrimsonTitheRules.COOLDOWN_TICKS)
					.setRequiredDegree(8)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> unclosing_eye = MANIPS.register("unclosing_eye",
			() -> new UnclosingEyeManip("unclosing_eye", 450, 20, 0, EnumManipulationType.CHARGED,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.LUX, EnumVeinSections.HEART)
					.setSecondaryTend(EnumBloodTemper.DUCTILIS)
					.setCooldownTicks(UnclosingEyeRules.COOLDOWN_TICKS)
					.setRequiredDegree(8)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> bloom_of_rot = MANIPS.register("bloom_of_rot",
			() -> new BloomOfRotManip("bloom_of_rot", BloomOfRotRules.SOW_COST, 25, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.MORTEM, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.FLAMMEUS)
					.setCooldownTicks(BloomOfRotRules.COOLDOWN_TICKS)
					.setRequiredDegree(8)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	public static final DeferredHolder<BloodManipulation, BloodManipulation> endless_hour = MANIPS.register("endless_hour",
			() -> new EndlessHourManip("endless_hour", EndlessHourRules.PLANT_COST, 30, 0, EnumManipulationType.QUICK,
					EnumManipulationRank.PERFECTUS, EnumBloodTemper.CONGEATIO, EnumVeinSections.BODY)
					.setSecondaryTend(EnumBloodTemper.TENEBRIS)
					.setCooldownTicks(EndlessHourRules.COOLDOWN_TICKS)
					.setRequiredDegree(8)
					.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported")));

	// ── The weapon grip's moveset (blood moveset, stage 1) ──

	// How plain blood plays the guard and the movement key, which no kit carries (closing pass).
	// What the plain guard and the movement key's parts take from the memories that own them (the moveset names none):
	// Riposte's parry window opened by a raised guard, Blood Rush's look, Venous Cling's root and the Tendon Line.
	static {
		Moveset.registerPlainGestures(MovesetSlot.GUARD, MovesetGestureInit.PLAIN_GUARD);
		Moveset.registerPlainGestures(MovesetSlot.MOVE, MovesetGestureInit.PLAIN_MOVE);
		Moveset.registerParry(new GuardParry(HematicRiposteEvents::open, HematicRiposteRules.PARRY_CLOSE));
		Moveset.registerMoveParts(new MoveParts(BloodRushRules.VISUAL_TICKS, new VenousClingSculpting(),
				new TendonLineSculpting.Line(), new TendonLineSculpting.Reel(), TendonLineSculpting.ANCHOR));
	}

	/** A lash's kit: its tap is the light strike and its charged whip the heavy, one strand for both. */
	private static MovesetKit lashKit(String id, Supplier<VerbSculpting> factory) {
		VerbSculpting lash = factory.get();
		return MovesetKit.of().light(new LashTapStrike(id, lash)).heavy(id, () -> lash)
				.gestures(MovesetGestureInit.of(id)).build();
	}

	/** Makes {@code manipulation} plain blood's move in {@code slots}: each wakes once it is known. */
	private static BloodManipulation base(BloodManipulation manipulation, MovesetSlot... slots) {
		for (MovesetSlot slot : slots) Moveset.registerBase(slot, manipulation);
		return manipulation;
	}

	/**
	 * Makes {@code manipulation} {@code temper}'s school move in {@code slot} (blood moveset, stage 3): once known it
	 * answers that slot, through its own kit, for every family of the Temper. The school builds add the rest.
	 */
	private static BloodManipulation school(EnumBloodTemper temper, MovesetSlot slot, BloodManipulation manipulation) {
		Moveset.registerSchool(temper, slot, manipulation);
		return manipulation;
	}

	/**
	 * {@code manipulation}, a family form, is a choice its family's play code reads as the chosen variant (closing pass:
	 * the Avatar's stages, read by its manifestation; the needle Fan, read by the burst), so the Reliquary's fan offers
	 * it. A form that rides one of its family's gestures is never registered here.
	 */
	private static BloodManipulation chosen(BloodManipulation manipulation) {
		Moveset.registerChoice(manipulation);
		return manipulation;
	}

	/** Makes {@code manipulation} the owner of {@code part} of the movement key. */
	private static BloodManipulation move(MovePart part, BloodManipulation manipulation) {
		Moveset.registerMove(part, manipulation);
		return manipulation;
	}

	// ── The target decides (blood moveset, stage 2) ──

	/**
	 * The order in which known memories answer a verb unasked; where two would answer, the earlier wins. Mending before
	 * Pyretic Forge (a damaged iron tool is mended, not melted), the freeze before the conductor, Carrion before
	 * Magnetism. Vascular Dowsing, Hematic Beacon and Hematic Hewing act on any face and are in neither: they answer only
	 * when selected on the radial. Called once the registry is filled, from common setup.
	 */
	public static void registerUnaskedOrders() {
		UnaskedSculptings.register(Verb.PROJECT, sanguine_mending.get(), pyretic_forge.get(), lode_draw.get(),
				canopy_mortis.get(), lignum_mortis.get(), worked_lignum.get(), furnace_veins.get(),
				crimson_flame_conjuration.get(), glacial_grasp.get(), synaptic_jolt.get(), vital_effusion.get(),
				tendon_line.get());
		UnaskedSculptings.register(Verb.ABSORB, tendon_line.get(), carrion_communion.get(), sanguine_magnetism.get(),
				glacial_grasp.get(), blood_eclipse.get());
	}

	public static List<BloodManipulation> getAllEntries() {
		List<BloodManipulation> entries = new ArrayList<>();
		Registry<BloodManipulation> registry = MANIPS_TYPE_REGISTRY;
		if (registry != null) {
			registry.forEach(entries::add);
		}
		return entries;
	}

	public static BloodManipulation getByName(String name) {
		return RegistryLookup.byName(MANIPS_TYPE_REGISTRY, name).orElse(null);
	}
}
