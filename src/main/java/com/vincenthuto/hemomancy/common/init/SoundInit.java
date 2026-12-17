package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SoundInit {
	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT,
			Hemomancy.MOD_ID);
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHOIR_KEEPER_SQUEAK = registerSoundEvent(
			"entity.choir_keeper.squeak");

    public static final DeferredHolder<SoundEvent,SoundEvent> ANTECEDENT_SEVERED = registerSoundEvent("antecedent.severed_record");
    public static final DeferredHolder<SoundEvent,SoundEvent> ANTECEDENT_SURVEY = registerSoundEvent("antecedent.lower_district_survey");
    public static final DeferredHolder<SoundEvent,SoundEvent> ANTECEDENT_QUIETING = registerSoundEvent("antecedent.the_quieting");
	private static DeferredHolder<SoundEvent, SoundEvent> registerSoundEvent(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Hemomancy.rloc(name)));
	}

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_PALE_INTERCESSION_MANIFEST = registerSoundEvent(
			"entity.pale_intercession.manifest");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_PALE_INTERCESSION_STRIKE = registerSoundEvent(
			"entity.pale_intercession.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_PALE_INTERCESSION_DISSOLVE = registerSoundEvent(
			"entity.pale_intercession.dissolve");


    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_VIAL_INJECT = registerSoundEvent("item.blood_vial.inject");
    public static final DeferredHolder<SoundEvent, SoundEvent> MICROSCOPE_EXAMINE_LOOP = registerSoundEvent("item.microscope.examine_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> MICROSCOPE_USE = registerSoundEvent("item.microscope.use");
    /** The humoral constitution: a crisis body's paroxysm taking hold. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PAROXYSM = registerSoundEvent("humoral.paroxysm");
    /** The Crasis Gauge raised to the eye: the lancet's click and the needle settling. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRASIS_GLANCE = registerSoundEvent("item.crasis_gauge.glance");
    public static final DeferredHolder<SoundEvent, SoundEvent> MICROSCOPE_FOCUS = registerSoundEvent("item.microscope.focus");
    public static final DeferredHolder<SoundEvent, SoundEvent> MICROSCOPE_DISCOVERY = registerSoundEvent("item.microscope.discovery");

	//Items
	//Qliphoph
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_QLIPHOPH_POME_EAT = registerSoundEvent(
			"item.qliphoth_pome.eat");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_QLIPHOPH_POME_COMMUNION= registerSoundEvent(
			"item.qliphoth_pome.communion");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_TORCH_BREATH_LOOP = registerSoundEvent(
			"item.living_torch.breath_loop");

	// ===== Abhorrent Thought (psychic nightmare) =====
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ABHORRENT_THOUGHT_AMBIENT = registerSoundEvent(
			"entity.abhorrent_thought.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ABHORRENT_THOUGHT_HURT = registerSoundEvent(
			"entity.abhorrent_thought.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ABHORRENT_THOUGHT_DEATH = registerSoundEvent(
			"entity.abhorrent_thought.death");

	// ===== Animals =====

	// Hollowhind and Hollowhart (the drained deer; one kind, one voice)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HOLLOWHIND_AMBIENT = registerSoundEvent(
			"entity.hollowhind.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HOLLOWHIND_HURT = registerSoundEvent(
			"entity.hollowhind.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HOLLOWHIND_DEATH = registerSoundEvent(
			"entity.hollowhind.death");

	// Venous Strider (elegant wading bird with visible veins)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VENOUS_STRIDER_AMBIENT = registerSoundEvent(
			"entity.venous_strider.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VENOUS_STRIDER_HURT = registerSoundEvent(
			"entity.venous_strider.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VENOUS_STRIDER_DEATH = registerSoundEvent(
			"entity.venous_strider.death");

	// Leech (small aquatic blood-feeder)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LEECH_AMBIENT = registerSoundEvent(
			"entity.leech.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LEECH_HURT = registerSoundEvent(
			"entity.leech.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LEECH_DEATH = registerSoundEvent(
			"entity.leech.death");

	// Fungling (small aggressive fungal creature)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FUNGLING_AMBIENT = registerSoundEvent(
			"entity.fungling.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FUNGLING_HURT = registerSoundEvent(
			"entity.fungling.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FUNGLING_DEATH = registerSoundEvent(
			"entity.fungling.death");

	// ===== Aquatic =====

	// Hemojelly (bioluminescent blood jellyfish)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOJELLY_AMBIENT = registerSoundEvent(
			"entity.hemojelly.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOJELLY_HURT = registerSoundEvent(
			"entity.hemojelly.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOJELLY_DEATH = registerSoundEvent(
			"entity.hemojelly.death");

	// Blood Lantern Jelly (warm-ocean reef drifter)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_LANTERN_JELLY_AMBIENT = registerSoundEvent(
			"entity.blood_lantern_jelly.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_LANTERN_JELLY_HURT = registerSoundEvent(
			"entity.blood_lantern_jelly.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_LANTERN_JELLY_DEATH = registerSoundEvent(
			"entity.blood_lantern_jelly.death");

	// Mnemonic Whale (reef megafauna)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MNEMONIC_WHALE_AMBIENT = registerSoundEvent(
			"entity.mnemonic_whale.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MNEMONIC_WHALE_HURT = registerSoundEvent(
			"entity.mnemonic_whale.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MNEMONIC_WHALE_DEATH = registerSoundEvent(
			"entity.mnemonic_whale.death");

	// Barbed Urchin (spiny aquatic creature)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BARBED_URCHIN_AMBIENT = registerSoundEvent(
			"entity.barbed_urchin.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BARBED_URCHIN_HURT = registerSoundEvent(
			"entity.barbed_urchin.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BARBED_URCHIN_DEATH = registerSoundEvent(
			"entity.barbed_urchin.death");

	// Chalybeate Snail (iron-sulfide vent grazer)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHALYBEATE_SNAIL_AMBIENT = registerSoundEvent(
			"entity.chalybeate_snail.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHALYBEATE_SNAIL_HURT = registerSoundEvent(
			"entity.chalybeate_snail.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHALYBEATE_SNAIL_DEATH = registerSoundEvent(
			"entity.chalybeate_snail.death");

	// Brined Votary (drowned Harbinger ship remnant)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BRINED_VOTARY_AMBIENT = registerSoundEvent(
			"entity.brined_votary.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BRINED_VOTARY_HURT = registerSoundEvent(
			"entity.brined_votary.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BRINED_VOTARY_DEATH = registerSoundEvent(
			"entity.brined_votary.death");

	// ===== Arthropods =====

	// Chitinite (armored insectoid, rolls into a ball)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHITINITE_AMBIENT = registerSoundEvent(
			"entity.chitinite.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHITINITE_HURT = registerSoundEvent(
			"entity.chitinite.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHITINITE_DEATH = registerSoundEvent(
			"entity.chitinite.death");

	// Fervent Chitinite (heated variant of chitinite)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FERVENT_CHITINITE_AMBIENT = registerSoundEvent(
			"entity.fervent_chitinite.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FERVENT_CHITINITE_HURT = registerSoundEvent(
			"entity.fervent_chitinite.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FERVENT_CHITINITE_DEATH = registerSoundEvent(
			"entity.fervent_chitinite.death");

	// Chthonian (cave-dwelling spider variant)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_AMBIENT = registerSoundEvent(
			"entity.chthonian.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_HURT = registerSoundEvent(
			"entity.chthonian.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_DEATH = registerSoundEvent(
			"entity.chthonian.death");

	// Chthonian Queen (matriarch spider)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_QUEEN_AMBIENT = registerSoundEvent(
			"entity.chthonian_queen.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_QUEEN_HURT = registerSoundEvent(
			"entity.chthonian_queen.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_QUEEN_DEATH = registerSoundEvent(
			"entity.chthonian_queen.death");

	// Hemolymphopoda (aquatic centipede-like arthropod)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOLYMPHOPODA_AMBIENT = registerSoundEvent(
			"entity.hemolymphopoda.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOLYMPHOPODA_HURT = registerSoundEvent(
			"entity.hemolymphopoda.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HEMOLYMPHOPODA_DEATH = registerSoundEvent(
			"entity.hemolymphopoda.death");

	// Myelin Borer (nerve-burrowing cave grub)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYELIN_BORER_AMBIENT = registerSoundEvent(
			"entity.myelin_borer.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYELIN_BORER_HURT = registerSoundEvent(
			"entity.myelin_borer.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYELIN_BORER_DEATH = registerSoundEvent(
			"entity.myelin_borer.death");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_CHARGE = registerSoundEvent(
			"entity.naeglerophaeon.charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_AMBIENT = registerSoundEvent(
			"entity.naeglerophaeon.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_HURT = registerSoundEvent(
			"entity.naeglerophaeon.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_DEATH = registerSoundEvent(
			"entity.naeglerophaeon.death");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_ZAP = registerSoundEvent(
			"entity.naeglerophaeon.zap");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_BLINK = registerSoundEvent(
			"entity.naeglerophaeon.blink");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_NAEGLEROPHAEON_DRAIN = registerSoundEvent(
			"entity.naeglerophaeon.drain");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_SYNAPTIC_STEP_USE = registerSoundEvent(
			"item.synaptic_step.use");

	// Fargone (aggressive cave arthropod)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FARGONE_AMBIENT = registerSoundEvent(
			"entity.fargone.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FARGONE_HURT = registerSoundEvent(
			"entity.fargone.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_FARGONE_DEATH = registerSoundEvent(
			"entity.fargone.death");

	// ===== Monsters =====

	// Thirster (blood-draining predator)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_THIRSTER_AMBIENT = registerSoundEvent(
			"entity.thirster.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_THIRSTER_HURT = registerSoundEvent(
			"entity.thirster.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_THIRSTER_DEATH = registerSoundEvent(
			"entity.thirster.death");

	// Lump of Thought (amorphous psychic horror)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LUMP_OF_THOUGHT_AMBIENT = registerSoundEvent(
			"entity.lump_of_thought.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LUMP_OF_THOUGHT_HURT = registerSoundEvent(
			"entity.lump_of_thought.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_LUMP_OF_THOUGHT_DEATH = registerSoundEvent(
			"entity.lump_of_thought.death");

	// Erythromycelium Eruptus (erupting fungal horror)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ERYTHROMYCELIUM_ERUPTUS_AMBIENT = registerSoundEvent(
			"entity.erythromycelium_eruptus.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ERYTHROMYCELIUM_ERUPTUS_HURT = registerSoundEvent(
			"entity.erythromycelium_eruptus.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ERYTHROMYCELIUM_ERUPTUS_DEATH = registerSoundEvent(
			"entity.erythromycelium_eruptus.death");

	// Blood Drunk Puppeteer (deranged puppet-master)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_DRUNK_PUPPETEER_AMBIENT = registerSoundEvent(
			"entity.blood_drunk_puppeteer.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_DRUNK_PUPPETEER_HURT = registerSoundEvent(
			"entity.blood_drunk_puppeteer.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_BLOOD_DRUNK_PUPPETEER_DEATH = registerSoundEvent(
			"entity.blood_drunk_puppeteer.death");

	// Rogue Hemomancer Will
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_AMBIENT = registerSoundEvent(
			"entity.will.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_HURT = registerSoundEvent(
			"entity.will.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_DISSOLVE = registerSoundEvent(
			"entity.will.dissolve");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_MATERIALIZE = registerSoundEvent(
			"entity.will.materialize");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_FALTER = registerSoundEvent(
			"entity.will.falter");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_WILL_PRESENCE_STING = registerSoundEvent(
			"entity.will.presence_sting");

	// Enthralled Doll (puppet construct)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ENTHRALLED_DOLL_AMBIENT = registerSoundEvent(
			"entity.enthralled_doll.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ENTHRALLED_DOLL_HURT = registerSoundEvent(
			"entity.enthralled_doll.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_ENTHRALLED_DOLL_DEATH = registerSoundEvent(
			"entity.enthralled_doll.death");

	// Cruor Fiend (Nether blood fiend)

	// Void Drinker (End dimension blood siphoner)

	// Desiccant (desert scorpion blood-drainer)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_DESICCANT_AMBIENT = registerSoundEvent(
			"entity.desiccant.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_DESICCANT_HURT = registerSoundEvent(
			"entity.desiccant.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_DESICCANT_DEATH = registerSoundEvent(
			"entity.desiccant.death");

	// Synapse Hound (neural pack predator)

	// Frozen Clot (animated frozen blood mass)

	// Tooth Pecks (fungus-mimic spider-tooth creature)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_TOOTH_PECKS_AMBIENT = registerSoundEvent(
			"entity.tooth_pecks.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_TOOTH_PECKS_HURT = registerSoundEvent(
			"entity.tooth_pecks.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_TOOTH_PECKS_DEATH = registerSoundEvent(
			"entity.tooth_pecks.death");

	// Abyssal Siphon (deep dark blood horror)
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MORTARBOUND_AMBIENT = registerSoundEvent("entity.mortarbound.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MORTARBOUND_CRAWL = registerSoundEvent("entity.mortarbound.crawl");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MORTARBOUND_ATTACK = registerSoundEvent("entity.mortarbound.attack");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MORTARBOUND_HURT = registerSoundEvent("entity.mortarbound.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MORTARBOUND_DEATH = registerSoundEvent("entity.mortarbound.death");

	// ===== Stained Priestess =====

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_AMBIENT = registerSoundEvent("entity.stained_priestess.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_HURT = registerSoundEvent("entity.stained_priestess.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_DEATH = registerSoundEvent("entity.stained_priestess.death");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_MUSIC = registerSoundEvent("entity.stained_priestess.music");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_FLARE = registerSoundEvent("entity.stained_priestess.flare");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_SUMMON = registerSoundEvent("entity.stained_priestess.summon");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_YELL = registerSoundEvent("entity.stained_priestess.yell");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_STAINED_PRIESTESS_SCREAM = registerSoundEvent("entity.stained_priestess.scream");

	// ===== Endgame Bosses =====

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_AMBIENT = registerSoundEvent(
			"entity.vesper.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_HURT = registerSoundEvent(
			"entity.vesper.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_DEATH = registerSoundEvent(
			"entity.vesper.death");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_HIT = registerSoundEvent(
			"entity.vesper.hit");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_MUSIC = registerSoundEvent(
			"entity.vesper.music");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_SCUTE_LAUNCH = registerSoundEvent("entity.vesper.scute_launch");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_CARAPACE_REFORM = registerSoundEvent("entity.vesper.carapace_reform");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_GRAB_TELEGRAPH = registerSoundEvent("entity.vesper.grab_telegraph");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_GRAB_BITE = registerSoundEvent("entity.vesper.grab_bite");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_GRAB_PIERCE = registerSoundEvent("entity.vesper.grab_pierce");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_GRAB_RELEASE = registerSoundEvent("entity.vesper.grab_release");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_VESPER_HOOD_REMOVE = registerSoundEvent("entity.vesper.hood_remove");

	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_AMBIENT = registerSoundEvent(
			"entity.mycophant.ambient");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_HURT = registerSoundEvent(
			"entity.mycophant.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_HURT_OTHER = registerSoundEvent(
			"entity.mycophant.hurtother");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_DEATH = registerSoundEvent(
			"entity.mycophant.death");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_SUMMON = registerSoundEvent(
			"entity.mycophant.summon");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_SPLIT = registerSoundEvent(
			"entity.mycophant.split");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MYCOPHANT_MUSIC = registerSoundEvent(
			"entity.mycophant.music");

	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_RIPOSTE_EMERGE = registerSoundEvent(
			"manipulation.hematic_riposte.emerge");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_RIPOSTE_PARRY = registerSoundEvent(
			"manipulation.hematic_riposte.parry");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_RIPOSTE_SWAT = registerSoundEvent(
			"manipulation.hematic_riposte.swat");

	// Cardinal Rite beats. Each event aliases one existing sample in sounds.json until bespoke audio exists;
	// moments that need two layers play two events.
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_STAFF_IMPACT = registerSoundEvent("rite.staff_impact");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_CONSECRATE = registerSoundEvent("rite.consecrate");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_ANCHOR_FILL = registerSoundEvent("rite.anchor_fill");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_ANCHOR_REPAIR = registerSoundEvent("rite.anchor_repair");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SEGMENT_SEAL = registerSoundEvent("rite.segment_seal");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_ANCHOR_BREAK = registerSoundEvent("rite.anchor_break");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SEAL = registerSoundEvent("rite.seal");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SIGIL_AWAKEN = registerSoundEvent("rite.sigil_awaken");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_WAVE_START = registerSoundEvent("rite.wave_start");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_WAVE_CLEAR = registerSoundEvent("rite.wave_clear");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_OFFERING_DRAWN = registerSoundEvent("rite.offering_drawn");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_CULMINATION = registerSoundEvent("rite.culmination");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_COMPLETE = registerSoundEvent("rite.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_COLLAPSE = registerSoundEvent("rite.collapse");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_CANCEL_DRAW = registerSoundEvent("rite.cancel_draw");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_CANCEL = registerSoundEvent("rite.cancel");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_FLOOR_FORM = registerSoundEvent("rite.floor_form");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_BACKLASH = registerSoundEvent("rite.backlash");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_ESCALATE = registerSoundEvent("rite.escalate");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_RING_OPEN = registerSoundEvent("rite.ring_open");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SUBJECT_RISE = registerSoundEvent("rite.subject_rise");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SUBJECT_SINK = registerSoundEvent("rite.subject_sink");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SUBJECT_THUD = registerSoundEvent("rite.subject_thud");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_AMBIENT_DRONE = registerSoundEvent("rite.ambient.drone");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_AMBIENT_HEARTBEAT = registerSoundEvent("rite.ambient.heartbeat");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_AMBIENT_STORM = registerSoundEvent("rite.ambient.storm");

	// Mausoleum ambience. Hemorath's complex beats slower and louder the deeper the listener goes; both alias vanilla.
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_HEMORATH_HEARTBEAT = registerSoundEvent("mausoleum.hemorath.heartbeat");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_HEMORATH_DRIP = registerSoundEvent("mausoleum.hemorath.drip");
	// Seraphae's containment hums with a faint choir that swells as the listener goes down; her anchors tick.
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_SERAPHAE_CHOIR = registerSoundEvent("mausoleum.seraphae.choir");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_SERAPHAE_ANCHOR_TICK = registerSoundEvent("mausoleum.seraphae.anchor_tick");
	// Putriciel's halls crackle where they burned and creak wet where they rotted; far off, now and then, a pyre flares.
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_PUTRICIEL_CRACKLE = registerSoundEvent("mausoleum.putriciel.crackle");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_PUTRICIEL_CREAK = registerSoundEvent("mausoleum.putriciel.creak");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_PUTRICIEL_FLARE = registerSoundEvent("mausoleum.putriciel.flare");
	// Velorum's monastery is near silent: once in a long while the ice creaks somewhere in the walls.
	public static final DeferredHolder<SoundEvent, SoundEvent> MAUSOLEUM_VELORUM_CREAK = registerSoundEvent("mausoleum.velorum.creak");
	// D-36: the Crimson Troupe's cues, from the 2026-11-13 sound audit's candidates; the music event has no track yet.
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CIRCUS_RINGMASTER_PHASE_CHANGE = registerSoundEvent("entity.circus_ringmaster.phase_change");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CIRCUS_RINGMASTER_FINALE_COLLAPSE = registerSoundEvent("entity.circus_ringmaster.finale_collapse");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CIRCUS_RINGMASTER_HURT = registerSoundEvent("entity.circus_ringmaster.hurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CIRCUS_RINGMASTER_MUSIC = registerSoundEvent("entity.circus_ringmaster.music");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_IMPALED_PROCESSION_THREAD_SEVER = registerSoundEvent("entity.impaled_procession.thread_sever");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_IMPALED_PROCESSION_ANCHOR_BREAK = registerSoundEvent("entity.impaled_procession.anchor_break");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CIRCUS_PERFORMER_WINDUP = registerSoundEvent("entity.circus_performer.windup");
	// Scar carving in the Chamber (2026-11-29): the Mind Spike's blow, the room's rumble and the sky tearing, then the
	// cut opening, the blade in the cortex, a stray, a layer burning shut and the finished scar.
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_SPIKE_IMPACT = registerSoundEvent("scar_carving.spike_impact");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_RUMBLE = registerSoundEvent("scar_carving.rumble");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_SKY_CRACK = registerSoundEvent("scar_carving.sky_crack");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_CUT_OPEN = registerSoundEvent("scar_carving.cut_open");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_BLADE_DRAG = registerSoundEvent("scar_carving.blade_drag");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_STRAY = registerSoundEvent("scar_carving.stray");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_LAYER_CLOSE = registerSoundEvent("scar_carving.layer_close");
	public static final DeferredHolder<SoundEvent, SoundEvent> SCAR_CARVING_COMPLETE = registerSoundEvent("scar_carving.complete");
	// The People's Steeple and the Living Axe's haft (weapon arts, 2026-11-30).
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_EXTEND = registerSoundEvent("item.peoples_steeple.extend");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_RETRACT = registerSoundEvent("item.peoples_steeple.retract");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_SWING_HEAVY = registerSoundEvent("item.peoples_steeple.swing_heavy");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_POKE = registerSoundEvent("item.peoples_steeple.poke");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_IGNITE = registerSoundEvent("item.peoples_steeple.ignite");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_FLAME = registerSoundEvent("item.peoples_steeple.flame");
	public static final DeferredHolder<SoundEvent, SoundEvent> PEOPLES_STEEPLE_BURST = registerSoundEvent("item.peoples_steeple.burst");
	public static final DeferredHolder<SoundEvent, SoundEvent> LIVING_AXE_HAFT_STRETCH = registerSoundEvent("item.living_axe.haft_stretch");
	public static final DeferredHolder<SoundEvent, SoundEvent> LIVING_AXE_HAFT_DRAW = registerSoundEvent("item.living_axe.haft_draw");
	// The Living Harpoon (2026-12-10): thrown, lodged, its chain paying out, reeled home.
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_HARPOON_THROW = registerSoundEvent("item.living_harpoon.throw");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_HARPOON_LODGE = registerSoundEvent("item.living_harpoon.lodge");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_HARPOON_CHAIN = registerSoundEvent("item.living_harpoon.chain");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_HARPOON_REEL = registerSoundEvent("item.living_harpoon.reel");
	// The Mnemonic Whale's song: the carved cylinder's playback, and the clean bed a recorder hears while it is carved.
	public static final DeferredHolder<SoundEvent, SoundEvent> VOYAGER_WHALE_SONG = registerSoundEvent("voyager.whale_song");
	public static final DeferredHolder<SoundEvent, SoundEvent> VOYAGER_WHALE_SONG_BED = registerSoundEvent("voyager.whale_song_bed");


	// Sound S3/S4 (2026-11-29): events for moments that borrowed a vanilla cue or had none, each with a file edited from Game Audio Pro.
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRIMSON_FLAME_CONJURATION_IGNITE = registerSoundEvent("manipulation.crimson_flame_conjuration.ignite");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_VITRIC_COMBUSTION_DETONATE = registerSoundEvent("manipulation.vitric_combustion.detonate");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAGIC_CHARGE = registerSoundEvent("magic.charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> MAGIC_FIZZLE = registerSoundEvent("magic.fizzle");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_BLOOD_ABSORPTION_DRAW = registerSoundEvent("manipulation.blood_absorption.draw");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_BLOOD_NEEDLE_LANCE_VOLLEY = registerSoundEvent("manipulation.blood_needle_lance.volley");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CELL_HAND_CONJURE = registerSoundEvent("manipulation.cell_hand.conjure");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRIMSON_FLAME_CONJURATION_FLARE = registerSoundEvent("manipulation.crimson_flame_conjuration.flare");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRIMSON_FLAME_CONJURATION_PAINT = registerSoundEvent("manipulation.crimson_flame_conjuration.paint");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_EXSANGUINATE_DRAIN = registerSoundEvent("manipulation.exsanguinate.drain");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_FERRIC_RAMPART_RAISE = registerSoundEvent("manipulation.ferric_rampart.raise");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_FERRIC_SPIKES_ERUPT = registerSoundEvent("manipulation.ferric_spikes.erupt");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_FERRIC_SPIKES_RUN_LOOP = registerSoundEvent("manipulation.ferric_spikes.run_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_HEWING_CUT = registerSoundEvent("manipulation.hematic_hewing.cut");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_CHARGE = registerSoundEvent("manipulation.lash.charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_CRACK = registerSoundEvent("manipulation.lash.crack");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_SWISH = registerSoundEvent("manipulation.lash.swish");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_TAP = registerSoundEvent("manipulation.lash.tap");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_TAP_HIT = registerSoundEvent("manipulation.lash.tap_hit");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LASH_THROW = registerSoundEvent("manipulation.lash.throw");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LODESTONE_COLLAPSE_IMPACT = registerSoundEvent("manipulation.lodestone_collapse.impact");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_PHOENIX_DEBT_REBIRTH = registerSoundEvent("manipulation.phoenix_debt.rebirth");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_SANGUINE_IGNITION_BURST = registerSoundEvent("manipulation.sanguine_ignition.burst");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_SANGUINE_WARD_RAISE = registerSoundEvent("manipulation.sanguine_ward.raise");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_SEARING_LASH_HIT = registerSoundEvent("manipulation.searing_lash.hit");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_SEARING_LASH_SWING = registerSoundEvent("manipulation.searing_lash.swing");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_STRAND_SNAP = registerSoundEvent("manipulation.strand.snap");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_SUMMON_AVATAR_MANIFEST = registerSoundEvent("manipulation.summon_avatar.manifest");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_BLOOD_PROJECTION_STREAM = registerSoundEvent("manipulation.blood_projection.stream");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_BLOOD_ECLIPSE_ERUPT = registerSoundEvent("manipulation.blood_eclipse.erupt");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRUOR_JAVELIN_THROW = registerSoundEvent("manipulation.cruor_javelin.throw");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_GLACIAL_GRASP_SHATTER = registerSoundEvent("manipulation.glacial_grasp.shatter");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_FLARE_BEAM_LOOP = registerSoundEvent("manipulation.hematic_flare.beam_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_FLARE_BEAM_START = registerSoundEvent("manipulation.hematic_flare.beam_start");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_FLARE_PIERCE = registerSoundEvent("manipulation.hematic_flare.pierce");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_HEMATIC_RIPOSTE_PARRY_HEAVY = registerSoundEvent("manipulation.hematic_riposte.parry_heavy");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_UMBRAL_REND_REND = registerSoundEvent("manipulation.umbral_rend.rend");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_UMBRAL_STEP_ARRIVE = registerSoundEvent("manipulation.umbral_step.arrive");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_WHITE_VERDICT_STRIKE = registerSoundEvent("manipulation.white_verdict.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRUOR_JAVELIN_IMPACT = registerSoundEvent("manipulation.cruor_javelin.impact");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_CRUOR_JAVELIN_STAGE = registerSoundEvent("manipulation.cruor_javelin.stage");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_BLOOD_MEMORY_LEARN = registerSoundEvent("item.blood_memory.learn");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_BLOOD_VIAL_FILL = registerSoundEvent("item.blood_vial.fill");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_CROSSBOW_SHOOT = registerSoundEvent("item.living_crossbow.shoot");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_FLAIL_CHARGE_FULL = registerSoundEvent("item.living_flail.charge_full");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_FLAIL_LAUNCH = registerSoundEvent("item.living_flail.launch");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_SICKLE_HOOK_THROW = registerSoundEvent("item.living_sickle.hook_throw");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_SICKLE_SEVER_BLOOM = registerSoundEvent("item.living_sickle.sever_bloom");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_SICKLE_SPIN = registerSoundEvent("item.living_sickle.spin");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_STAFF_CHANNEL_LOOP = registerSoundEvent("item.living_staff.channel_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_STAFF_MORPH = registerSoundEvent("item.living_staff.morph");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_STAFF_RING_GROW = registerSoundEvent("item.living_staff.ring_grow");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_SYRINGE_DRAW = registerSoundEvent("item.living_syringe.draw");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_TORCH_BREATH_START = registerSoundEvent("item.living_torch.breath_start");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_TORCH_WINDUP = registerSoundEvent("item.living_torch.windup");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_WEAPON_REST = registerSoundEvent("item.living_weapon.rest");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_WEAPON_WAKE = registerSoundEvent("item.living_weapon.wake");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_MORPHLING_ACTIVATE = registerSoundEvent("item.morphling.activate");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_SILENT_ARCHON_SEVERANCE = registerSoundEvent("item.silent_archon.severance");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_LIVING_WEAPON_GRAFT_COMPLETE = registerSoundEvent("rite.living_weapon_graft.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_IRON_BRAZIER_EXTINGUISH = registerSoundEvent("block.iron_brazier.extinguish");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_CHAMBER_GATE_OPEN = registerSoundEvent("block.chamber_gate.open");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_SOMATIC_LOOM_TRACE_STEP = registerSoundEvent("station.somatic_loom.trace_step");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_SANGUINE_CONDENSER_FORM = registerSoundEvent("station.sanguine_condenser.form");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_VIAL_CENTRIFUGE_SPIN_UP = registerSoundEvent("station.vial_centrifuge.spin_up");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_VIAL_CENTRIFUGE_SPIN_DOWN = registerSoundEvent("station.vial_centrifuge.spin_down");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_VIAL_CENTRIFUGE_SPIN_LOOP = registerSoundEvent("station.vial_centrifuge.spin_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_SOMATIC_LOOM_WEAVE_START = registerSoundEvent("station.somatic_loom.weave_start");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_SOMATIC_LOOM_COMPLETE = registerSoundEvent("station.somatic_loom.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_SOMATIC_LOOM_CLIMAX = registerSoundEvent("station.somatic_loom.climax");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_RESONANT_FORGE_START = registerSoundEvent("station.resonant_forge.start");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_RESONANT_FORGE_COMPLETE = registerSoundEvent("station.resonant_forge.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_HEMATIC_ARMATURE_START = registerSoundEvent("station.hematic_armature.start");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_HEMATIC_ARMATURE_COMPLETE = registerSoundEvent("station.hematic_armature.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_GHASTLY_ALEMBIC_COMPLETE = registerSoundEvent("station.ghastly_alembic.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_GHASTLY_ALEMBIC_BUBBLE = registerSoundEvent("station.ghastly_alembic.bubble");
	public static final DeferredHolder<SoundEvent, SoundEvent> STATION_ENZYMATIC_SCRIPTORIUM_INSCRIBE = registerSoundEvent("station.enzymatic_scriptorium.inscribe");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_POUR_IRON_BOWL = registerSoundEvent("blood.pour.iron_bowl");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_ABSORB_DRAW = registerSoundEvent("blood.absorb.draw");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_SANGUINE_MONOLITH_RISE = registerSoundEvent("block.sanguine_monolith.rise");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_SAINT_SARCOPHAGUS_AWAKEN = registerSoundEvent("block.saint_sarcophagus.awaken");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_RING_DOOR_UNSEAL = registerSoundEvent("block.ring_door.unseal");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_IRON_BRAZIER_OFFERING = registerSoundEvent("block.iron_brazier.offering");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_IRON_BRAZIER_IGNITE = registerSoundEvent("block.iron_brazier.ignite");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_SANGUINE_MONOLITH_SHATTER = registerSoundEvent("block.sanguine_monolith.shatter");
	// The Transfusion Chair's line: opened, a drop each pulse, pinched shut.
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_TRANSFUSION_CHAIR_LINE_OPEN = registerSoundEvent("block.transfusion_chair.line_open");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_TRANSFUSION_CHAIR_DRIP = registerSoundEvent("block.transfusion_chair.drip");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_TRANSFUSION_CHAIR_LINE_CLOSE = registerSoundEvent("block.transfusion_chair.line_close");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_CHTHONIAN_CHEW = registerSoundEvent("entity.chthonian.chew");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_GOREBOUND_HULK_STRIKE = registerSoundEvent("entity.gorebound_hulk.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_HUNTER_FUNGUS_POUNCE = registerSoundEvent("entity.hunter_fungus.pounce");
	public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_LIVING_FLAIL_IMPACT = registerSoundEvent("item.living_flail.impact");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_LODESTONE_COLLAPSE_CRUSH = registerSoundEvent("manipulation.lodestone_collapse.crush");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_WEAVE_THREAD_FRAY = registerSoundEvent("rite.weave.thread_fray");
	public static final DeferredHolder<SoundEvent, SoundEvent> MANIPULATION_BLOOD_NEEDLE_HIT = registerSoundEvent("manipulation.blood_needle.hit");
	public static final DeferredHolder<SoundEvent, SoundEvent> BIOME_FUNGAL_GARDENS_LOOP = registerSoundEvent("biome.fungal_gardens.loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_HEARTBEAT_DEEP = registerSoundEvent("blood.heartbeat.deep");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_INFUSION_COMPLETE = registerSoundEvent("blood.infusion.complete");
	public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_REFUSAL = registerSoundEvent("blood.refusal");
	public static final DeferredHolder<SoundEvent, SoundEvent> CHAMBER_VISIT_ENTER = registerSoundEvent("chamber.visit.enter");
	public static final DeferredHolder<SoundEvent, SoundEvent> CHAMBER_VISIT_EXIT = registerSoundEvent("chamber.visit.exit");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_PULSE = registerSoundEvent("ground.pulse");
	/** Spilled blood drawing back from the Harbinger whose strongest Temper is its opposite (ground blood, stage 2). */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_BLOOD_RECOIL = registerSoundEvent("ground.blood.recoil");
	/** Flammeus blood woken (ground blood, stage 2): the pool turning to flame, a spurt, the burst, napalm sticking. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FLAMMEUS_TURN = registerSoundEvent("ground.woken.flammeus.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FLAMMEUS_SPURT = registerSoundEvent("ground.woken.flammeus.spurt");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FLAMMEUS_BURST = registerSoundEvent("ground.woken.flammeus.burst");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FLAMMEUS_CLING = registerSoundEvent("ground.woken.flammeus.cling");
	/** Animus blood woken (ground blood, stage 3): the pool beating, tendons seizing, a heart rupturing. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_ANIMUS_TURN = registerSoundEvent("ground.woken.animus.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_ANIMUS_STRIKE = registerSoundEvent("ground.woken.animus.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_ANIMUS_MAJOR = registerSoundEvent("ground.woken.animus.major");
	/** Ferric blood woken (ground blood, stage 3): the filings rising, two marked bodies clashing, the plates crushing. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FERRIC_TURN = registerSoundEvent("ground.woken.ferric.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FERRIC_STRIKE = registerSoundEvent("ground.woken.ferric.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_FERRIC_MAJOR = registerSoundEvent("ground.woken.ferric.major");
	/** Mortem blood woken (ground blood, stage 3): the pool rotting, a moulded wound reopening, a fruiting body taking and seeding. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_MORTEM_TURN = registerSoundEvent("ground.woken.mortem.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_MORTEM_STRIKE = registerSoundEvent("ground.woken.mortem.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_MORTEM_MAJOR = registerSoundEvent("ground.woken.mortem.major");
	/** Congeatio blood woken (ground blood, stage 3): the pool glazing, frost climbing two bodies, the frost front. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_CONGEATIO_TURN = registerSoundEvent("ground.woken.congeatio.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_CONGEATIO_STRIKE = registerSoundEvent("ground.woken.congeatio.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_CONGEATIO_MAJOR = registerSoundEvent("ground.woken.congeatio.major");
	/** Ductilis blood woken (ground blood, stage 3): the pool going live, the arc, the impulse jumping body to body. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_DUCTILIS_TURN = registerSoundEvent("ground.woken.ductilis.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_DUCTILIS_STRIKE = registerSoundEvent("ground.woken.ductilis.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_DUCTILIS_MAJOR = registerSoundEvent("ground.woken.ductilis.major");
	/** Lux blood woken (ground blood, stage 3): the pool turning to a lens, the prism sweep, the faceted eye and its beams. */
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_LUX_TURN = registerSoundEvent("ground.woken.lux.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_LUX_STRIKE = registerSoundEvent("ground.woken.lux.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_LUX_MAJOR = registerSoundEvent("ground.woken.lux.major");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_TENEBRIS_TURN = registerSoundEvent("ground.woken.tenebris.turn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_TENEBRIS_STRIKE = registerSoundEvent("ground.woken.tenebris.strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_WOKEN_TENEBRIS_MAJOR = registerSoundEvent("ground.woken.tenebris.major");
	public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_CLING_ATTACH = registerSoundEvent("player.cling.attach");
	public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_CLING_RELEASE = registerSoundEvent("player.cling.release");
	public static final DeferredHolder<SoundEvent, SoundEvent> POSSESSION_ENTER = registerSoundEvent("possession.enter");
	public static final DeferredHolder<SoundEvent, SoundEvent> POSSESSION_RETURN = registerSoundEvent("possession.return");
	public static final DeferredHolder<SoundEvent, SoundEvent> PROGRESSION_DEGREE_UP = registerSoundEvent("progression.degree_up");
	public static final DeferredHolder<SoundEvent, SoundEvent> PROGRESSION_UNSTAINED_STAGE = registerSoundEvent("progression.unstained_stage");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_ACTIVATE = registerSoundEvent("rite.activate");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_OFFERING_DISSOLVE = registerSoundEvent("rite.offering_dissolve");
	public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SUCCESSION_HEARTBEAT = registerSoundEvent("rite.succession.heartbeat");
	public static final DeferredHolder<SoundEvent, SoundEvent> UI_HUD_HEARTBEAT = registerSoundEvent("ui.hud.heartbeat");
	public static final DeferredHolder<SoundEvent, SoundEvent> VEIN_TRAVEL_EJECT = registerSoundEvent("vein.travel.eject");
	public static final DeferredHolder<SoundEvent, SoundEvent> VEIN_TRAVEL_OPEN = registerSoundEvent("vein.travel.open");
	public static final DeferredHolder<SoundEvent, SoundEvent> PROGRESSION_BLOOD_AWAKEN = registerSoundEvent("progression.blood_awaken");


	// UN-12: one cast event per manipulation, read by player casts and EntityCasts.
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> MANIPULATION_CAST = registerCastEvents(ManipulationCastSounds.CAST_EVENTS);

	private static Map<String, DeferredHolder<SoundEvent, SoundEvent>> registerCastEvents(List<String> manipulations) {
		Map<String, DeferredHolder<SoundEvent, SoundEvent>> events = new LinkedHashMap<>();
		for (String manipulation : manipulations) {
			events.put(manipulation, registerSoundEvent("manipulation." + manipulation + ".cast"));
		}
		return Map.copyOf(events);
	}
}
