package com.vincenthuto.hemomancy.client.registry;

import com.vincenthuto.hemomancy.client.render.entity.projectile.GoreWoundHarpoonRenderer;
import com.vincenthuto.hemomancy.client.render.entity.projectile.RecallBarbRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.arthropod.PhlegethonticBombardierRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.monster.ExcoriatedRenderer;
import com.vincenthuto.hemomancy.client.render.entity.PossessionEchoRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.monster.HunterFungusRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.monster.AntibodyRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.facsimile.FacsimileRenderers;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.entity.npc.*;
import com.vincenthuto.hemomancy.client.render.entity.blood.iron.IronPillarRenderer;
import com.vincenthuto.hemomancy.client.render.entity.blood.iron.IronSpikeRenderer;
import com.vincenthuto.hemomancy.client.render.entity.blood.iron.IronWallRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.annetta.AnnettaKnowlesRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.annetta.LatentAnnettaInfectionRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.annetta.StainedPriestessRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.MycophantGlobRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.MycophantHazardRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.MycophantLanceRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.MycophantRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.NaeglerophaeonRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.VesperTheCrownedRefusalRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.VesperTheEveningStarRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.hemorath.HemorathRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.putriciel.PutricielRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.seraphae.ContainmentAnchorRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.seraphae.SeraphaeFragmentRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.seraphae.SeraphaeRenderer;
import com.vincenthuto.hemomancy.client.render.entity.boss.velorum.VelorumRenderer;
import com.vincenthuto.hemomancy.client.render.entity.misc.*;
import com.vincenthuto.hemomancy.client.render.entity.mob.animal.*;
import com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.*;
import com.vincenthuto.hemomancy.client.render.entity.mob.arthropod.*;
import com.vincenthuto.hemomancy.client.render.entity.mob.monster.*;
import com.vincenthuto.hemomancy.client.render.entity.mob.will.WillAnchorRenderer;
import com.vincenthuto.hemomancy.client.render.entity.mob.will.WillRenderer;
import com.vincenthuto.hemomancy.client.render.entity.npc.*;
import com.vincenthuto.hemomancy.client.render.entity.projectile.*;
import com.vincenthuto.hemomancy.client.render.entity.summon.*;
import com.vincenthuto.hemomancy.client.render.item.*;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting.*;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.*;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.PhlebotomistsCabinetRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.PhlebotomistsFieldCaseRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.plant.GourdvineTapRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.puzzle.RingDoorRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.puzzle.SaintSarcophagusRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.rite.IronBrazierRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.rite.SuspendedBloodCrystalRenderer;
import com.vincenthuto.hemomancy.client.render.tile.harbinger.rite.SuspendedVivaniteRenderer;
import com.vincenthuto.hemomancy.client.render.tile.inscription.DictationTableRenderer;
import com.vincenthuto.hemomancy.client.render.tile.inscription.DiscoveryInscriptionBlockRenderer;
import com.vincenthuto.hemomancy.client.render.tile.unstained.SuspendedCleansedBloodCrystalRenderer;
import com.vincenthuto.hemomancy.client.render.tile.unstained.crafting.PallidRetortRenderer;
import com.vincenthuto.hemomancy.client.render.tile.unstained.functional.AltarOfCleansingRenderer;
import com.vincenthuto.hemomancy.common.init.*;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/**
 * Entity and block-entity renderers.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class EntityRendererRegistrar {

    private EntityRendererRegistrar() {
    }

    @SubscribeEvent
    public static void renderEntities(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityInit.directed_blood_orb.get(), BloodOrbDirectedRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_cloud_carrier.get(), BloodCloudCarrierRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_cloud.get(), BloodCloudRenderer::new);
        // Track 3 draws Bloom and Whale Fall patches from WorldEffectDispatcher; the entity itself has no model.
        event.registerEntityRenderer(EntityInit.morphling_field.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.hydra_rising_head.get(),
                com.vincenthuto.hemomancy.client.render.entity.npc.court.HydraRisingHeadRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_bolt.get(), BloodBoltRenderer::new);
        event.registerEntityRenderer(EntityInit.living_sickle_hook.get(), LivingSickleHookRenderer::new);
        event.registerEntityRenderer(EntityInit.living_flail_head.get(), LivingFlailHeadProjectileRenderer::new);
        event.registerEntityRenderer(EntityInit.vesper_scute_projectile.get(), VesperScuteProjectileRenderer::new);
        event.registerEntityRenderer(EntityInit.veinwing_feather.get(), VeinwingFeatherRenderer::new);
        event.registerEntityRenderer(EntityInit.circus_knife.get(), CircusKnifeProjectileRenderer::new);
        event.registerEntityRenderer(EntityInit.impaled_procession.get(), CircusCarouselRenderer::new);
        // The Ringmaster's finale copy wears his true self from the reveal on (2026-11-18); he walks the ring in it, so no haze.
        event.registerEntityRenderer(EntityInit.circus_ringmaster.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new CircusRingmasterRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueRingmasterRenderer(context),
                com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueRingmasterRenderer.TRUE_SCALE));
        event.registerEntityRenderer(EntityInit.peacock_spider.get(), PeacockSpiderRenderer::new);
        event.registerEntityRenderer(EntityInit.vampire_bat.get(), VampireBatRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_needle.get(), BloodNeedleRenderer::new);
        event.registerEntityRenderer(EntityInit.cruor_javelin.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_shot.get(), BloodShotRenderer::new);
        event.registerEntityRenderer(EntityInit.morphling_polyp_item.get(), MorphlingPolypItemRenderer::new);
        event.registerEntityRenderer(EntityInit.qliphoth_seed_item.get(), QliphothSeedItemEntityRenderer::new);
        event.registerEntityRenderer(EntityInit.iron_pillar.get(), IronPillarRenderer::new);
        event.registerEntityRenderer(EntityInit.iron_spike.get(), IronSpikeRenderer::new);
        event.registerEntityRenderer(EntityInit.ferric_rampart.get(), IronWallRenderer::new);
        event.registerEntityRenderer(EntityInit.excoriated.get(), ExcoriatedRenderer::new);
        event.registerEntityRenderer(EntityInit.phlegethontic_bombardier.get(), PhlegethonticBombardierRenderer::new);
        event.registerEntityRenderer(EntityInit.recall_barb.get(), RecallBarbRenderer::new);
        event.registerEntityRenderer(EntityInit.gore_wound_harpoon.get(), GoreWoundHarpoonRenderer::new);
        event.registerEntityRenderer(EntityInit.will.get(), WillRenderer::new);
        event.registerEntityRenderer(EntityInit.will_anchor.get(), WillAnchorRenderer::new);
        event.registerEntityRenderer(EntityInit.arbor_of_will.get(), ArborOfWillRenderer::new);
        event.registerEntityRenderer(EntityInit.flea.get(),
                context -> new com.vincenthuto.hemomancy.client.render.entity.mob.animal.SamplingMountRenderer(context, false));
        event.registerEntityRenderer(EntityInit.riding_flea.get(),
                context -> new com.vincenthuto.hemomancy.client.render.entity.mob.animal.SamplingMountRenderer(context, false));
        event.registerEntityRenderer(EntityInit.riding_leech.get(),
                context -> new com.vincenthuto.hemomancy.client.render.entity.mob.animal.SamplingMountRenderer(context, true));
        event.registerEntityRenderer(EntityInit.leech.get(), LeechRenderer::new);
        event.registerEntityRenderer(EntityInit.bloodlicker.get(), BloodlickerRenderer::new);
        event.registerEntityRenderer(EntityInit.unsettled_ichor.get(), UnsettledIchorRenderer::new);
        event.registerEntityRenderer(EntityInit.purifying_flame.get(),
                com.vincenthuto.hemomancy.client.render.entity.misc.PurifyingFlameRenderer::new);
        event.registerEntityRenderer(EntityInit.living_land_strike.get(),
                com.vincenthuto.hemomancy.client.render.entity.misc.LivingLandStrikeRenderer::new);
        // The tide and the slab are drawn by the world-effect pass (blood moveset, stage 3); the entities draw nothing.
        event.registerEntityRenderer(EntityInit.hematic_tide.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.hematic_slab.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.awakened_ichorian_sigil.get(),
                AwakenedIchorianSigilRenderer::new);
        event.registerEntityRenderer(EntityInit.daemon.get(), HumanitySpriteRenderer::new);
        event.registerEntityRenderer(EntityInit.bog_revenant.get(), BogRevenantRenderer::new);
        event.registerEntityRenderer(EntityInit.fargone.get(), FargoneRenderer::new);
        event.registerEntityRenderer(EntityInit.thirster.get(), ThirsterRenderer::new);
        event.registerEntityRenderer(EntityInit.facsimile_bat.get(), FacsimileRenderers.Bat::new);
        event.registerEntityRenderer(EntityInit.facsimile_enderman.get(), FacsimileRenderers.Enderman::new);
        event.registerEntityRenderer(EntityInit.facsimile_blaze.get(), FacsimileRenderers.Blaze::new);
        event.registerEntityRenderer(EntityInit.crimson_fireball.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.facsimile_golem.get(), FacsimileRenderers.Golem::new);
        event.registerEntityRenderer(EntityInit.facsimile_horse.get(), FacsimileRenderers.HorseFacsimile::new);
        event.registerEntityRenderer(EntityInit.facsimile_donkey.get(), FacsimileRenderers.DonkeyFacsimile::new);
        event.registerEntityRenderer(EntityInit.facsimile_wolf.get(), FacsimileRenderers.Wolf::new);
        event.registerEntityRenderer(EntityInit.facsimile_spider.get(), FacsimileRenderers.SpiderFacsimile::new);
        event.registerEntityRenderer(EntityInit.antibody.get(), AntibodyRenderer::new);
        event.registerEntityRenderer(EntityInit.possession_echo.get(), PossessionEchoRenderer::new);
        event.registerEntityRenderer(EntityInit.hunter_fungus.get(), HunterFungusRenderer::new);
        event.registerEntityRenderer(EntityInit.fungling.get(), FunglingRenderer::new);
        event.registerEntityRenderer(EntityInit.tooth_pecks.get(), ToothPecksRenderer::new);
        event.registerEntityRenderer(EntityInit.myelin_borer.get(), MyelinBorerRenderer::new);
        event.registerEntityRenderer(EntityInit.mortarbound.get(), MortarboundRenderer::new);
        event.registerEntityRenderer(EntityInit.naeglerophaeon.get(), NaeglerophaeonRenderer::new);
        event.registerEntityRenderer(EntityInit.chitinite.get(), ChitiniteRenderer::new);
        event.registerEntityRenderer(EntityInit.fervent_chitinite.get(), FerventChitiniteRenderer::new);
        event.registerEntityRenderer(EntityInit.chthonian.get(), ChthonianRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_drunk_puppeteer.get(), BloodDrunkPuppeteerRenderer::new);
        event.registerEntityRenderer(EntityInit.enthralled_doll.get(), EnthralledDollRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_thrall.get(), BloodThrallRenderer::new);
        // In the Acrobat's Chamber the Vulture is drawn as its true self, twice over (2026-11-17).
        event.registerEntityRenderer(EntityInit.veinwing_vulture.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new VeinwingVultureRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueVeinwingVultureRenderer(context),
                com.vincenthuto.hemomancy.common.entity.summon.VeinwingVultureEntity.TRUE_SELF_SIZE));
        // In the Fire Breather's Chamber the Bellows is drawn as its true self (2026-11-17).
        event.registerEntityRenderer(EntityInit.cinder_bellows.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new com.vincenthuto.hemomancy.client.render.entity.summon.CinderBellowsRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueCinderBellowsRenderer(context), 1.15F));
        // In the Dagger Thrower's Chamber the Juggler is drawn as its true self (2026-11-17).
        event.registerEntityRenderer(EntityInit.marrow_spitter.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new MarrowSpitterRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueMarrowJugglerRenderer(context), 1.35F));
        // In the Strongman's Chamber the Hulk is drawn as its true self (2026-11-17).
        event.registerEntityRenderer(EntityInit.gorebound_hulk.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new GoreboundHulkRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueGoreboundHulkRenderer(context), 1.1F));
        // In the Retired Understudy's Chamber the Mnemonist Puppet is drawn as its true self (2026-11-17).
        event.registerEntityRenderer(EntityInit.mnemonist_puppet.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new MnemonistPuppetRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueMnemonistPuppetRenderer(context), 1.3F));
        event.registerEntityRenderer(EntityInit.ringmaster_pattern.get(), com.vincenthuto.hemomancy.client.render.entity.summon.RingmasterPatternRenderer::new);
        // In the Stilt Walker's Chamber the Mummer is drawn as its true self (2026-11-17).
        event.registerEntityRenderer(EntityInit.scarlet_mummer.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new ScarletMummerRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueScarletMummerRenderer(context),
                com.vincenthuto.hemomancy.client.render.entity.summon.TrueScarletMummerRenderer.SCALE));
        // In the Beast Tamer's Chamber the Hound is drawn as its true self (2026-11-17); its size is its scale attribute.
        event.registerEntityRenderer(EntityInit.sanguine_hound.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new SanguineHoundRenderer(context),
                new com.vincenthuto.hemomancy.client.render.entity.summon.TrueSanguineHoundRenderer(context), 1.0F));
        event.registerEntityRenderer(EntityInit.lump_of_thought.get(), LumpOfThoughtRenderer::new);
        event.registerEntityRenderer(EntityInit.chthonian_queen.get(), ChthonianQueenRenderer::new);
        event.registerEntityRenderer(EntityInit.abhorrent_thought.get(), AbhorrentThoughtRenderer::new);
        event.registerEntityRenderer(EntityInit.barbed_urchin.get(), BarbedUrchinRenderer::new);
        event.registerEntityRenderer(EntityInit.chalybeate_snail.get(), ChalybeateSnailRenderer::new);
        event.registerEntityRenderer(EntityInit.blood_lantern_jelly.get(), BloodLanternJellyRenderer::new);
        event.registerEntityRenderer(EntityInit.mnemonic_whale.get(), MnemonicWhaleRenderer::new);
        event.registerEntityRenderer(EntityInit.brined_votary.get(), BrinedVotaryRenderer::new);
        event.registerEntityRenderer(EntityInit.prism_cuttle.get(), PrismCuttleRenderer::new);
        event.registerEntityRenderer(EntityInit.chiton.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.CHITON));
        event.registerEntityRenderer(EntityInit.pyrosome.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.PYROSOME));
        event.registerEntityRenderer(EntityInit.pelagic_herring.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.HERRING));
        event.registerEntityRenderer(EntityInit.ice_fish.get(), com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.IceFishRenderer::new);
        event.registerEntityRenderer(EntityInit.siphonophore.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.SIPHONOPHORE));
        event.registerEntityRenderer(EntityInit.bloody_belly_comb_jelly.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.COMB_JELLY));
        event.registerEntityRenderer(EntityInit.hagfish.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.PelagicCreatureRenderer<>(context, com.vincenthuto.hemomancy.client.model.entity.mob.aquatic.PelagicCreatureModel.Style.HAGFISH));
        event.registerEntityRenderer(EntityInit.vampire_squid.get(), com.vincenthuto.hemomancy.client.render.entity.mob.aquatic.VampireSquidRenderer::new);
        event.registerEntityRenderer(EntityInit.hemolymphopoda.get(), HemolymphopodaRenderer::new);
        event.registerEntityRenderer(EntityInit.lantern_tick.get(), LanternTickRenderer::new);
        event.registerEntityRenderer(EntityInit.ordinary_tick.get(), LanternTickRenderer::new);
        event.registerEntityRenderer(EntityInit.erythromycelium_eruptus.get(), ErythromyceliumEruptusRenderer::new);
        event.registerEntityRenderer(EntityInit.morphling_polyp.get(), MorphlingPolypRenderer::new);
        event.registerEntityRenderer(EntityInit.flying_charm.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EntityInit.hemolytic_vial_projectile.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EntityInit.sanguis_lancea.get(), SanguisLanceaRenderer::new);
        // The Living Harpoon's thrown head; its chain is drawn by HarpoonChainRenderer from the world dispatcher.
        event.registerEntityRenderer(EntityInit.harpoon_head.get(),
                com.vincenthuto.hemomancy.client.render.entity.projectile.HarpoonHeadRenderer::new);
        event.registerEntityRenderer(EntityInit.unstained_zealot.get(), UnstainedZealotRenderer::new);
        event.registerEntityRenderer(EntityInit.unstained_guardian.get(), UnstainedGuardianRenderer::new);
        event.registerEntityRenderer(EntityInit.unstained_acolyte.get(), UnstainedAcolyteRenderer::new);
        event.registerEntityRenderer(EntityInit.unstained_scout.get(), UnstainedScoutRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_hermit.get(), HarbingerHermitRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_alchemist.get(), HarbingerAlchemistRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_artificer.get(), HarbingerArtificerRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_cicatrix_anchorite.get(), HarbingerCicatrixAnchoriteRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_mnemonist.get(), HarbingerMnemonistRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_vicar.get(), HarbingerVicarRenderer::new);
        event.registerEntityRenderer(EntityInit.harbinger_voyager.get(), HarbingerVoyagerRenderer::new);
        for (var row : com.vincenthuto.hemomancy.client.model.entity.npc.court.CourtMemberModels.ALL) {
            event.registerEntityRenderer(EntityInit.court_members.get(row.role()).get(),
                    context -> new com.vincenthuto.hemomancy.client.render.entity.npc.court.CourtMemberRenderer(context, row));
        }
        event.registerEntityRenderer(EntityInit.bloom_warden.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.npc.court.CourtMemberRenderer(
                context, com.vincenthuto.hemomancy.client.model.entity.npc.court.CourtMemberModels.BLOOM_WARDEN));
        event.registerEntityRenderer(EntityInit.kindled_champion.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.npc.court.CourtMemberRenderer(
                context, com.vincenthuto.hemomancy.client.model.entity.npc.court.CourtMemberModels.KINDLED_CHAMPION));
        event.registerEntityRenderer(EntityInit.harbinger_votary_wayfarer.get(), HarbingerVotaryWayfarerRenderer::new);
        // The Strongman as his true self in his own Chamber (2026-11-17), drawn larger than life.
        event.registerEntityRenderer(EntityInit.circus_strongman.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusStrongmanModel(context.bakeLayer(CircusStrongmanModel.LAYER_LOCATION)),
                        "circus_strongman", 0.55F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueStrongmanRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealFlight.SCALE, 1.0D));
        // The Beast Tamer as their true self in their own Chamber (2026-11-17), drawn larger than life.
        event.registerEntityRenderer(EntityInit.circus_beast_tamer.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusBeastTamerModel(context.bakeLayer(CircusBeastTamerModel.LAYER_LOCATION)),
                        "circus_beast_tamer", 0.45F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueBeastTamerRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.BeastTamerMoves.SCALE));
        event.registerEntityRenderer(EntityInit.circus_threadkeeper.get(), context -> new CircusPerformerRenderer<>(
                context, new CircusThreadkeeperModel(context.bakeLayer(CircusThreadkeeperModel.LAYER_LOCATION)),
                "circus_threadkeeper", 0.4F));
        // The Retired Understudy as their true self in their own Chamber (2026-11-17), standing tall in the wings.
        event.registerEntityRenderer(EntityInit.circus_understudy.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusUnderstudyModel(context.bakeLayer(CircusUnderstudyModel.LAYER_LOCATION)),
                        "circus_understudy", 0.4F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueUnderstudyRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.UnderstudyChoreography.SCALE));
        // The Fire Breather as their true self in their own Chamber (2026-11-17), breathing into the ring from the pulpit.
        event.registerEntityRenderer(EntityInit.circus_fire_eater.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusFireEaterModel(),
                        "fire_eater", 0.45F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueFireEaterRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.FireEaterChoreography.SCALE));
        // The Stilt Walker as their true self in their own Chamber (2026-11-17), about twelve blocks tall.
        event.registerEntityRenderer(EntityInit.circus_stilt_walker.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusStiltWalkerModel(),
                        "stilt_walker", 0.5F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueStiltWalkerRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealStiltWalk.SCALE));
        // The Acrobat as their true self in their own Chamber (2026-11-17), hung in the rigging twice life size.
        event.registerEntityRenderer(EntityInit.circus_acrobat.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context,
                new CircusPerformerRenderer<>(context, new CircusAcrobatModel(),
                        "acrobat", 0.4F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueAcrobatRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.AcrobatRigging.SCALE));
        // The Dagger Thrower as their true self in their own Chamber (2026-11-17), pacing the throwing gallery.
        event.registerEntityRenderer(EntityInit.circus_knife_thrower.get(), context -> new com.vincenthuto.hemomancy.client.render.entity.TrueSelfRenderer<>(
                context, new CircusPerformerRenderer<>(
                        context, new CircusKnifeThrowerModel(),
                        "knife_thrower", 0.45F),
                new com.vincenthuto.hemomancy.client.render.entity.npc.CircusTrueKnifeThrowerRenderer(context),
                com.vincenthuto.hemomancy.common.encounter.ordeal.KnifeOrdealMoves.SCALE));
        event.registerEntityRenderer(EntityInit.drudge.get(),DrudgeRenderer::new);
        event.registerEntityRenderer(EntityInit.hemorath.get(), HemorathRenderer::new);
        event.registerEntityRenderer(EntityInit.annetta_knowles.get(), AnnettaKnowlesRenderer::new);
        event.registerEntityRenderer(EntityInit.annetta_pool.get(), com.vincenthuto.hemomancy.client.render.entity.boss.annetta.AnnettaPoolRenderer::new);
        event.registerEntityRenderer(EntityInit.infected_bolt.get(), com.vincenthuto.hemomancy.client.render.entity.boss.annetta.InfectedBoltRenderer::new);
        event.registerEntityRenderer(EntityInit.stained_lance.get(), com.vincenthuto.hemomancy.client.render.entity.boss.annetta.StainedLanceRenderer::new);
        event.registerEntityRenderer(EntityInit.priestess_eruption.get(), com.vincenthuto.hemomancy.client.render.entity.boss.annetta.PriestessEruptionRenderer::new);
        event.registerEntityRenderer(EntityInit.stained_priestess.get(), StainedPriestessRenderer::new);
        event.registerEntityRenderer(EntityInit.latent_annetta_infection.get(), LatentAnnettaInfectionRenderer::new);
        event.registerEntityRenderer(EntityInit.phlegethosoma.get(), com.vincenthuto.hemomancy.client.render.entity.boss.phlegethosoma.PhlegethosomaRenderer::new);
        event.registerEntityRenderer(EntityInit.coagulum_projectile.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EntityInit.temporary_coagulum.get(), com.vincenthuto.hemomancy.client.render.entity.boss.phlegethosoma.CoagulumRenderer::new);
        event.registerEntityRenderer(EntityInit.putriciel.get(), PutricielRenderer::new);
        event.registerEntityRenderer(EntityInit.velorum.get(), VelorumRenderer::new);
        event.registerEntityRenderer(EntityInit.velorum_devotee.get(), com.vincenthuto.hemomancy.client.render.entity.boss.velorum.VelorumDevoteeRenderer::new);
        event.registerEntityRenderer(EntityInit.vesper_crowned_refusal.get(), VesperTheCrownedRefusalRenderer::new);
        event.registerEntityRenderer(EntityInit.vesper_evening_star.get(), VesperTheEveningStarRenderer::new);
        event.registerEntityRenderer(EntityInit.mycophant.get(), MycophantRenderer::new);
        event.registerEntityRenderer(EntityInit.mycophant_hazard.get(), MycophantHazardRenderer::new);
        event.registerEntityRenderer(EntityInit.mycophant_glob.get(), MycophantGlobRenderer::new);
        event.registerEntityRenderer(EntityInit.boss_ground_hazard.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityInit.mycophant_lance.get(), MycophantLanceRenderer::new);
        event.registerEntityRenderer(EntityInit.seraphae.get(), SeraphaeRenderer::new);
        event.registerEntityRenderer(EntityInit.seraphae_fragment.get(), SeraphaeFragmentRenderer::new);
        event.registerEntityRenderer(EntityInit.intruding_memory.get(), com.vincenthuto.hemomancy.client.render.entity.weave.FrayedThreadRenderer::new);
        event.registerEntityRenderer(EntityInit.thread_bolt.get(), com.vincenthuto.hemomancy.client.render.entity.weave.ThreadBoltRenderer::new);
        event.registerEntityRenderer(EntityInit.thread_hazard.get(), com.vincenthuto.hemomancy.client.render.entity.weave.ThreadHazardRenderer::new);
        event.registerEntityRenderer(EntityInit.containment_anchor.get(), ContainmentAnchorRenderer::new);
        event.registerEntityRenderer(EntityInit.hematic_construct.get(), HematicConstructRenderer::new);
        event.registerEntityRenderer(EntityInit.spectral_companion.get(), PaleIntercessionRenderer::new);
        event.registerEntityRenderer(EntityInit.phantasmal_echo.get(), PhantasmalEchoRenderer::new);
        event.registerEntityRenderer(EntityInit.desiccant.get(), DesiccantRenderer::new);
        event.registerEntityRenderer(EntityInit.hollowhind.get(), HollowhindRenderer::new);
        event.registerEntityRenderer(EntityInit.sanguine_ram.get(), SanguineRamRenderer::new);
        event.registerEntityRenderer(EntityInit.verdigris_moth.get(), VerdigrisMothRenderer::new);
        event.registerEntityRenderer(EntityInit.choir_keeper.get(), ChoirKeeperRenderer::new);
        event.registerEntityRenderer(EntityInit.osteophage.get(), com.vincenthuto.hemomancy.client.render.entity.mob.animal.OsteophageRenderer::new);
        event.registerEntityRenderer(EntityInit.luminal_cicada.get(), LuminalCicadaRenderer::new);
        event.registerEntityRenderer(EntityInit.hematic_burrower.get(), HematicBurrowerRenderer::new);
        event.registerEntityRenderer(EntityInit.scarlet_serpent.get(), ScarletSerpentRenderer::new);
        event.registerEntityRenderer(EntityInit.hemojelly.get(), HemojellyRenderer::new);
        event.registerEntityRenderer(EntityInit.venous_strider.get(), VenousStriderRenderer::new);
        event.registerEntityRenderer(EntityInit.venom_rib_centipede.get(), VenomRibCentipedeRenderer::new);
        event.registerEntityRenderer(EntityInit.covenant_throne_seat.get(), CovenantThroneSeatRenderer::new);
        event.registerEntityRenderer(EntityInit.transfusion_seat.get(),
                com.vincenthuto.hemomancy.client.render.entity.misc.TransfusionSeatRenderer::new);
        event.registerEntityRenderer(EntityInit.hematic_armature_restraint.get(), ArmatureRestraintRenderer::new);

    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityInit.discovery_inscription.get(),
                DiscoveryInscriptionBlockRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.guy_stake.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.decoration.GuyLineRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.ghastly_alembic.get(), GhastlyAlembicRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.pallid_retort.get(), PallidRetortRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.morphling_incubator.get(), MorphlingIncubatorRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.puppeteers_spindle.get(), PuppeteersSpindleRenderer::new);
       event.registerBlockEntityRenderer(BlockEntityInit.mycelial_crucible.get(), MycelialCrucibleRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.mycelial_lantern.get(), MycelialLanternRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.morphling_cradle.get(), MorphlingCradleRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.gourdvine_tap.get(), GourdvineTapRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.pelagic_colony.get(), com.vincenthuto.hemomancy.client.render.tile.harbinger.plant.PelagicColonyRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.specimen_jar.get(), SpecimenJarRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.specimen_vat.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.SpecimenVatRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.unstained_podium.get(), UnstainedPodiumRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.scrying_podium.get(), ScryingPodiumRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.sanguine_condenser.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.SanguineCondenserRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.scarlet_vanity.get(), ScarletVanityRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.mason_effigy.get(), MasonsEffigyRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.iron_brazier.get(), IronBrazierRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.fungal_podium.get(), FungalPodiumRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.fungal_implantation_pylon.get(),
                FungalImplantationPylonRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.suspended_vivianite.get(),
                SuspendedVivaniteRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.suspended_blood_crystal.get(),
                SuspendedBloodCrystalRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.suspended_cleansed_blood_crystal.get(),
                SuspendedCleansedBloodCrystalRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.dendritic_distributor.get(),
                DendriticDistributorRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.hematic_stake.get(), HematicStakeRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.heart_node.get(), HeartNodeRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.mycelial_synapse.get(), MycelialSynapseRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.fruiting_body_cache.get(), FruitingBodyCacheRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.consecrated_bloodwell.get(), ConsecratedBloodwellRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.mortal_display.get(), MortalDisplayRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.cardinal_focus.get(), CardinalFocusRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.vial_centrifuge.get(), VialCentrifugeRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.enzymatic_scriptorium.get(), EnzymaticScriptoriumRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.resonant_forge.get(), ResonantForgeRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.somatic_loom.get(),
                SomaticLoomRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.earthen_vein.get(), EarthenVeinRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.mnemonic_reliquary.get(), MnemonicReliquaryRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.transfusion_chair.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.TransfusionChairRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.staff_cradle.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.StaffCradleRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.antecedent_vessel.get(), com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.AntecedentVesselRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.clairaudiograph.get(), com.vincenthuto.hemomancy.client.render.tile.harbinger.functional.ClairaudiographRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.phlebotomists_cabinet.get(), PhlebotomistsCabinetRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.phlebotomists_field_case.get(), PhlebotomistsFieldCaseRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.dictation_table.get(), DictationTableRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.harbinger_escritoire.get(), DictationTableRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.qliphoth_bloom.get(),
                QliphothBloomBlockRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.saint_sarcophagus.get(),
                SaintSarcophagusRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.ring_door.get(), RingDoorRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.chamber_gate.get(),
                com.vincenthuto.hemomancy.client.render.tile.shared.ChamberGateRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.lidless_door.get(),
                com.vincenthuto.hemomancy.client.render.tile.shared.LidlessDoorRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.offering_stand.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.puzzle.OfferingStandRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.pulse_pylon.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.puzzle.PulsePylonRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.marimo_heart.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.decoration.MarimoHeartRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.rot_pyre.get(),
                com.vincenthuto.hemomancy.client.render.tile.harbinger.decoration.RotPyreRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.altar_of_cleansing.get(),
                AltarOfCleansingRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.sanguine_monolith.get(),
                SanguineMonolithRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.sanguine_conduit.get(),
                SanguineConduitBlockRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.covenant_throne.get(),
                CovenantThroneRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.somnolent_seat.get(),
                WarpChairRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityInit.hematic_armature.get(),
                HematicArmatureRenderer::new);
    }
}
