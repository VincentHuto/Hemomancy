package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.*;
import com.vincenthuto.hemomancy.common.tile.harbinger.decoration.*;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.*;
import com.vincenthuto.hemomancy.common.tile.harbinger.plant.GourdvineTapBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.BloodBasinBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.SaintSarcophagusBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.SuspendedBloodCrystalBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.SuspendedVivianiteBlockEntity;
import com.vincenthuto.hemomancy.common.tile.inscription.DictationTableBlockEntity;
import com.vincenthuto.hemomancy.common.tile.inscription.DiscoveryInscriptionBlockEntity;
import com.vincenthuto.hemomancy.common.tile.shared.FillerBlockEntity;
import com.vincenthuto.hemomancy.common.tile.unstained.SuspendedCleansedBloodCrystalBlockEntity;
import com.vincenthuto.hemomancy.common.tile.unstained.crafting.PallidRetortBlockEntity;
import com.vincenthuto.hemomancy.common.tile.unstained.crafting.StillwaterCondenserBlockEntity;
import com.vincenthuto.hemomancy.common.tile.unstained.functional.AltarOfCleansingBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class BlockEntityInit {
	public static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister
			.create(Registries.BLOCK_ENTITY_TYPE, Hemomancy.MOD_ID);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.plant.PelagicColonyBlockEntity>> pelagic_colony = TILES
			.register("pelagic_colony", () -> BlockEntityType.Builder.of(com.vincenthuto.hemomancy.common.tile.harbinger.plant.PelagicColonyBlockEntity::new,
					BlockInit.tidepool_anemone.get(), BlockInit.bone_worm_colony.get(), BlockInit.giant_tube_worm_colony.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SemiSentientConstructBlockEntity>> semi_sentient_construct = TILES
			.register("semi_sentient_construct", () -> BlockEntityType.Builder
					.of(SemiSentientConstructBlockEntity::new, BlockInit.semi_sentient_construct.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MorphlingIncubatorBlockEntity>> morphling_incubator = TILES
			.register("morphling_incubator", () -> BlockEntityType.Builder
					.of(MorphlingIncubatorBlockEntity::new, BlockInit.morphling_incubator.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MorphlingCradleBlockEntity>> morphling_cradle = TILES
			.register("morphling_cradle", () -> BlockEntityType.Builder
					.of(MorphlingCradleBlockEntity::new, BlockInit.morphling_cradle.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.MosquitoRoostBlockEntity>> mosquito_roost = TILES
			.register("mosquito_roost", () -> BlockEntityType.Builder.of(
					com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.MosquitoRoostBlockEntity::new, BlockInit.mosquito_roost.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpecimenJarBlockEntity>> specimen_jar = TILES
			.register("specimen_jar", () -> BlockEntityType.Builder
					.of(SpecimenJarBlockEntity::new, BlockInit.specimen_jar.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity>> specimen_vat = TILES
			.register("specimen_vat", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity::new, BlockInit.specimen_vat.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<UnstainedPodiumBlockEntity>> unstained_podium = TILES
			.register("unstained_podium", () -> BlockEntityType.Builder
					.of(UnstainedPodiumBlockEntity::new, BlockInit.unstained_podium.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarOfCleansingBlockEntity>> altar_of_cleansing = TILES
			.register("altar_of_cleansing", () -> BlockEntityType.Builder
					.of(AltarOfCleansingBlockEntity::new, BlockInit.altar_of_cleansing.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ScryingPodiumBlockEntity>> scrying_podium = TILES
			.register("scrying_podium", () -> BlockEntityType.Builder
					.of(ScryingPodiumBlockEntity::new, BlockInit.scrying_podium.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ScarletVanityBlockEntity>> scarlet_vanity = TILES
			.register("scarlet_vanity", () -> BlockEntityType.Builder
					.of(ScarletVanityBlockEntity::new, BlockInit.scarlet_vanity.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FungalPodiumBlockEntity>> fungal_podium = TILES.register(
			"fungal_podium",
			() -> BlockEntityType.Builder.of(FungalPodiumBlockEntity::new, BlockInit.fungal_podium.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FungalImplantationPylonBlockEntity>> fungal_implantation_pylon = TILES
			.register("fungal_implantation_pylon", () -> BlockEntityType.Builder
					.of(FungalImplantationPylonBlockEntity::new, BlockInit.fungal_implantation_pylon.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DendriticDistributorBlockEntity>> dendritic_distributor = TILES
			.register("dendritic_distributor", () -> BlockEntityType.Builder
					.of(DendriticDistributorBlockEntity::new, BlockInit.dendritic_distributor.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.ConsecratedBloodwellBlockEntity>> consecrated_bloodwell = TILES
			.register("consecrated_bloodwell", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.ConsecratedBloodwellBlockEntity::new,
							BlockInit.consecrated_bloodwell.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HematicStakeBlockEntity>> hematic_stake = TILES
			.register("hematic_stake", () -> BlockEntityType.Builder
					.of(HematicStakeBlockEntity::new, BlockInit.hematic_stake.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GourdvineTapBlockEntity>> gourdvine_tap = TILES
			.register("gourdvine_tap", () -> BlockEntityType.Builder
					.of(GourdvineTapBlockEntity::new, BlockInit.gourdvine_tap.get()).build(null));

	// The ground network (core-loop Track 6).
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.decoration.VenousBasinBlockEntity>> venous_basin = TILES
			.register("venous_basin", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.decoration.VenousBasinBlockEntity::new,
							BlockInit.venous_basin.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.ground.VeinNodeBlockEntity>> vein_node = TILES
			.register("vein_node", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.ground.VeinNodeBlockEntity::new,
							BlockInit.vein_node.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.ground.CatalystFeederBlockEntity>> catalyst_feeder = TILES
			.register("catalyst_feeder", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.ground.CatalystFeederBlockEntity::new,
							BlockInit.catalyst_feeder.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.plant.PlantingBasinBlockEntity>> planting_basin = TILES
			.register("planting_basin", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.plant.PlantingBasinBlockEntity::new,
							BlockInit.planting_basin.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SanguineCondenserBlockEntity>> sanguine_condenser = TILES
			.register("sanguine_condenser", () -> BlockEntityType.Builder
					.of(SanguineCondenserBlockEntity::new, BlockInit.sanguine_condenser.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.WardAnchorBlockEntity>> ward_anchor = TILES
			.register("ward_anchor", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.WardAnchorBlockEntity::new,
							BlockInit.ward_anchor.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.ChapelFocusBlockEntity>> chapel_focus = TILES
			.register("chapel_focus", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.ChapelFocusBlockEntity::new,
							BlockInit.chapel_focus.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.shared.ChamberGateBlockEntity>> chamber_gate = TILES
			.register("chamber_gate", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.shared.ChamberGateBlockEntity::new,
							BlockInit.chamber_gate.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.shared.LidlessDoorBlockEntity>> lidless_door = TILES
			.register("lidless_door", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.shared.LidlessDoorBlockEntity::new,
							BlockInit.lidless_door.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.RingDoorBlockEntity>> ring_door = TILES
			.register("ring_door", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.RingDoorBlockEntity::new,
							BlockInit.ring_door.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.OfferingStandBlockEntity>> offering_stand = TILES
			.register("offering_stand", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.OfferingStandBlockEntity::new,
							BlockInit.offering_stand.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.PulsePylonBlockEntity>> pulse_pylon = TILES
			.register("pulse_pylon", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.PulsePylonBlockEntity::new,
							BlockInit.pulse_pylon.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.decoration.RotPyreBlockEntity>> rot_pyre = TILES
			.register("rot_pyre", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.decoration.RotPyreBlockEntity::new,
							BlockInit.rot_pyre.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.decoration.MarimoHeartBlockEntity>> marimo_heart = TILES
			.register("marimo_heart", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.decoration.MarimoHeartBlockEntity::new,
							BlockInit.marimo_heart.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.HeartwoodCoreBlockEntity>> heartwood_core = TILES
			.register("heartwood_core", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.HeartwoodCoreBlockEntity::new,
							BlockInit.heartwood_core.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.HeartNodeBlockEntity>> heart_node = TILES
			.register("heart_node", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.HeartNodeBlockEntity::new,
							BlockInit.heart_node.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.MycelialSynapseBlockEntity>> mycelial_synapse = TILES
			.register("mycelial_synapse", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.MycelialSynapseBlockEntity::new,
							BlockInit.mycelial_synapse.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.FruitingBodyCacheBlockEntity>> fruiting_body_cache = TILES
			.register("fruiting_body_cache", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.FruitingBodyCacheBlockEntity::new,
							BlockInit.fruiting_body_cache.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.CovenantThroneBlockEntity>> covenant_throne = TILES
			.register("covenant_throne", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.CovenantThroneBlockEntity::new,
							BlockInit.covenant_throne.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarpChairBlockEntity>> somnolent_seat = TILES
			.register("somnolent_seat", () -> BlockEntityType.Builder
					.of(WarpChairBlockEntity::new, BlockInit.somnolent_seat.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarpChairFillerBlockEntity>> somnolent_seat_filler = TILES
			.register("somnolent_seat_filler", () -> BlockEntityType.Builder
					.of(WarpChairFillerBlockEntity::new, BlockInit.somnolent_seat_filler.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HematicArmatureBlockEntity>> hematic_armature = TILES
			.register("hematic_armature", () -> BlockEntityType.Builder
					.of(HematicArmatureBlockEntity::new, BlockInit.hematic_armature.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineVigilBlockEntity>> sanguine_vigil = TILES
			.register("sanguine_vigil", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineVigilBlockEntity::new,
							BlockInit.sanguine_vigil.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EarthenVeinBlockEntity>> earthen_vein = TILES.register(
			"earthen_vein",
			() -> BlockEntityType.Builder.of(EarthenVeinBlockEntity::new, BlockInit.earthen_vein.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IronBrazierBlockEntity>> iron_brazier = TILES.register(
			"iron_brazier",
			() -> BlockEntityType.Builder.of(IronBrazierBlockEntity::new, BlockInit.iron_brazier.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MasonsEffigyBlockEntity>> mason_effigy = TILES.register(
			"mason_effigy",
			() -> BlockEntityType.Builder.of(MasonsEffigyBlockEntity::new, BlockInit.mason_effigy.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MortalDisplayBlockEntity>> mortal_display = TILES
			.register("mortal_display", () -> BlockEntityType.Builder
					.of(MortalDisplayBlockEntity::new, BlockInit.mortal_display.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CardinalFocusBlockEntity>> cardinal_focus = TILES
			.register("cardinal_focus", () -> BlockEntityType.Builder
					.of(CardinalFocusBlockEntity::new, BlockInit.cardinal_focus.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SomaticLoomBlockEntity>> somatic_loom = TILES
			.register("somatic_loom", () -> BlockEntityType.Builder
					.of(SomaticLoomBlockEntity::new, BlockInit.somatic_loom.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GhastlyAlembicBlockEntity>> ghastly_alembic = TILES.register(
			"ghastly_alembic",
			() -> BlockEntityType.Builder.of(GhastlyAlembicBlockEntity::new, BlockInit.ghastly_alembic.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PallidRetortBlockEntity>> pallid_retort = TILES.register(
			"pallid_retort",
			() -> BlockEntityType.Builder.of(PallidRetortBlockEntity::new, BlockInit.pallid_retort.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StillwaterCondenserBlockEntity>> stillwater_condenser = TILES.register(
			"stillwater_condenser",
			() -> BlockEntityType.Builder.of(StillwaterCondenserBlockEntity::new,
					BlockInit.stillwater_condenser.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VialCentrifugeBlockEntity>> vial_centrifuge = TILES
			.register("vial_centrifuge", () -> BlockEntityType.Builder
					.of(VialCentrifugeBlockEntity::new, BlockInit.vial_centrifuge.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnzymaticScriptoriumBlockEntity>> enzymatic_scriptorium = TILES
			.register("enzymatic_scriptorium", () -> BlockEntityType.Builder.of(EnzymaticScriptoriumBlockEntity::new,
					BlockInit.enzymatic_scriptorium.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResonantForgeBlockEntity>> resonant_forge = TILES
			.register("resonant_forge", () -> BlockEntityType.Builder.of(ResonantForgeBlockEntity::new,
					BlockInit.resonant_forge.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PuppeteersSpindleBlockEntity>> puppeteers_spindle = TILES
			.register("puppeteers_spindle", () -> BlockEntityType.Builder
					.of(PuppeteersSpindleBlockEntity::new, BlockInit.puppeteers_spindle.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuspendedVivianiteBlockEntity>> suspended_vivianite = TILES
			.register("suspended_vivianite", () -> BlockEntityType.Builder
					.of(SuspendedVivianiteBlockEntity::new, BlockInit.suspended_vivianite.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuspendedBloodCrystalBlockEntity>> suspended_blood_crystal = TILES
			.register("suspended_blood_crystal", () -> BlockEntityType.Builder
					.of(SuspendedBloodCrystalBlockEntity::new, BlockInit.suspended_blood_crystal.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuspendedCleansedBloodCrystalBlockEntity>> suspended_cleansed_blood_crystal = TILES
			.register("suspended_cleansed_blood_crystal", () -> BlockEntityType.Builder
					.of(SuspendedCleansedBloodCrystalBlockEntity::new, BlockInit.suspended_cleansed_blood_crystal.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FillerBlockEntity>> filler_block = TILES
			.register("filler_block", () -> BlockEntityType.Builder
					.of(FillerBlockEntity::new, BlockInit.filler_block.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GuyStakeBlockEntity>> guy_stake = TILES
			.register("guy_stake", () -> BlockEntityType.Builder
					.of(GuyStakeBlockEntity::new, BlockInit.circus_guy_stake.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AbocipherEmitterBlockEntity>> abocipher_emitter = TILES
			.register("abocipher_emitter", () -> BlockEntityType.Builder
					.of(AbocipherEmitterBlockEntity::new, BlockInit.abocipher_emitter.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QliphothBloomBlockEntity>> qliphoth_bloom = TILES
			.register("qliphoth_bloom", () -> BlockEntityType.Builder
					.of(QliphothBloomBlockEntity::new, BlockInit.qliphoth_bloom.get()).build(null));



    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.VigilArchiveBlockEntity>> antecedent_vessel = TILES.register("antecedent_vessel", () -> BlockEntityType.Builder.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.VigilArchiveBlockEntity::new, BlockInit.antecedent_vessel.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.ClairaudiographBlockEntity>> clairaudiograph = TILES.register("clairaudiograph", () -> BlockEntityType.Builder.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.ClairaudiographBlockEntity::new, BlockInit.clairaudiograph.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhlebotomistsFieldCaseBlockEntity>> phlebotomists_field_case = TILES.register("phlebotomists_field_case", () -> BlockEntityType.Builder.of(PhlebotomistsFieldCaseBlockEntity::new, BlockInit.phlebotomists_field_case.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhlebotomistsCabinetBlockEntity>> phlebotomists_cabinet = TILES
			.register("phlebotomists_cabinet", () -> BlockEntityType.Builder.of(PhlebotomistsCabinetBlockEntity::new, BlockInit.phlebotomists_cabinet.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MnemonicReliquaryBlockEntity>> mnemonic_reliquary = TILES
			.register("mnemonic_reliquary", () -> BlockEntityType.Builder
					.of(MnemonicReliquaryBlockEntity::new, BlockInit.mnemonic_reliquary.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity>> staff_cradle = TILES
			.register("staff_cradle", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity::new,
							BlockInit.staff_cradle.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity>> transfusion_chair = TILES
			.register("transfusion_chair", () -> BlockEntityType.Builder
					.of(com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity::new,
							BlockInit.transfusion_chair.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DictationTableBlockEntity>> dictation_table = TILES
			.register("dictation_table", () -> BlockEntityType.Builder
					.of(DictationTableBlockEntity::new, BlockInit.dictation_table.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.vincenthuto.hutoslib.common.block.entity.DictationTableBlockEntity>> harbinger_escritoire = TILES
            .register("harbinger_escritoire", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new com.vincenthuto.hutoslib.common.block.entity.DictationTableBlockEntity(
                            BlockEntityInit.harbinger_escritoire.get(), pos, state), BlockInit.harbinger_escritoire.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SaintSarcophagusBlockEntity>> saint_sarcophagus = TILES
			.register("saint_sarcophagus", () -> BlockEntityType.Builder
					.of(SaintSarcophagusBlockEntity::new, BlockInit.saint_sarcophagus.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SanguineMonolithBlockEntity>> sanguine_monolith = TILES
			.register("sanguine_monolith", () -> BlockEntityType.Builder
					.of(SanguineMonolithBlockEntity::new, BlockInit.sanguine_monolith.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SanguineConduitBlockEntity>> sanguine_conduit = TILES
			.register("sanguine_conduit", () -> BlockEntityType.Builder
					.of(SanguineConduitBlockEntity::new, BlockInit.sanguine_conduit.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HematicSutureNodeBlockEntity>> hematic_suture_node = TILES
			.register("hematic_suture_node", () -> BlockEntityType.Builder
					.of(HematicSutureNodeBlockEntity::new, BlockInit.hematic_suture_node.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DiscoveryInscriptionBlockEntity>> discovery_inscription = TILES
			.register("discovery_inscription", () -> BlockEntityType.Builder
					.of(DiscoveryInscriptionBlockEntity::new, BlockInit.blood_echo_inscription.get(),
							BlockInit.rite_fragment_inscription.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MycelialCrucibleBlockEntity>> mycelial_crucible = TILES
			.register("mycelial_crucible", () -> BlockEntityType.Builder
					.of(MycelialCrucibleBlockEntity::new, BlockInit.mycelial_crucible.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MycelialLanternBlockEntity>> mycelial_lantern = TILES
			.register("mycelial_lantern", () -> BlockEntityType.Builder
					.of(MycelialLanternBlockEntity::new, BlockInit.mycelial_lantern.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BloodBasinBlockEntity>> blood_basin = TILES
			.register("blood_basin", () -> BlockEntityType.Builder
					.of(BloodBasinBlockEntity::new, BlockInit.blood_basin.get()).build(null));

}
