package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.common.world.GardensNetwork;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.plant.BloodwoodGrowthHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.SynapticLoadoutLockout;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.morphling.EquippedMorphlingEvents;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.HoldfastMorphlingItem;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.KinbudSecondHead;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingAnchorState;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingFeeding;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingHomeConditions;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingLinks;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingRegrowthQueue;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingSession;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryWorldEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.ConserveStateHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.RootedStateHelper;
import com.vincenthuto.hemomancy.common.mission.circus.CircusPracticalController;
import com.vincenthuto.hemomancy.common.effect.LanternTickLightManager;
import com.vincenthuto.hemomancy.common.event.worldevent.FoundingFaneEvents;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodVialInjectionAnimation;
import com.vincenthuto.hemomancy.common.item.harbinger.MicroscopeExamination;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.SporiticThuribleEvents;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.SporiticThuribleResonanceState;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.TerrestrialSpeculumPlantingManager;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeLodestoneFields;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.FerricDuctilisStatusVisuals;
import com.vincenthuto.hemomancy.common.manipulation.HematicCommandManager;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationChannelManager;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationChargeClock;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationStatusVisuals;
import com.vincenthuto.hemomancy.common.manipulation.MortemStatusVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ThermalStatusVisuals;
import com.vincenthuto.hemomancy.common.manipulation.animation.CastingAnimationManager;
import com.vincenthuto.hemomancy.common.manipulation.animus.AvatarManifestationManager;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteEvents;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.TemporaryIceManager;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.AxonalTransductionManager;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.ConductionManager;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Discharge;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisLightningEffects;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricContacts;
import com.vincenthuto.hemomancy.common.manipulation.stillarts.StillArt;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.BlackVeilCovenantManager;
import com.vincenthuto.hemomancy.common.mission.vicar.EarlyInitiation;
import com.vincenthuto.hemomancy.common.mission.vicar.VoyagerVesselGuidance;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodlineChatRateLimit;
import com.vincenthuto.hemomancy.common.rite.harbinger.HarbingerCardinalRiteEvents;
import com.vincenthuto.hemomancy.common.rite.harbinger.WorkingCraftRites;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.engram.ActiveEngramLooms;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.engram.EngramTracing;
import com.vincenthuto.hemomancy.common.world.vein.EarthenVeinTravelManager;
import com.vincenthuto.hemomancy.common.worldgen.feature.CorticalArchipelagoFeature;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormSync;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * The one home for session-only server state: static per-player and per-world maps that never reach a save.
 * Every such map is cleared here when a server starts and when it stops, and per-player entries end here on logout.
 * Logout drops only what was already dropped before, or what is pure presentation: cooldowns and timers that must
 * outlast a relog stay until the server stops.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class TransientServerStateEvents {
	private TransientServerStateEvents() {
	}

	@SubscribeEvent
	public static void onServerAboutToStart(ServerAboutToStartEvent event) {
		clearTransientState();
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		clearTransientState();
	}

	/**
	 * Before the chunks unload: every loaded kit Saint's chamber goes back to how it stood (the Saint arena's restore
	 * contract), so a stopped server never saves a changed chamber.
	 */
	@SubscribeEvent
	public static void onServerStopping(ServerStoppingEvent event) {
		for (net.minecraft.server.level.ServerLevel level : event.getServer().getAllLevels()) {
			// collect first: a restore discards the entities the arena owns, which would change the list being walked
			java.util.List<com.vincenthuto.hemomancy.common.entity.boss.saint.SaintTrialEntity> saints = new java.util.ArrayList<>();
			for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
				if (entity instanceof com.vincenthuto.hemomancy.common.entity.boss.saint.SaintTrialEntity saint) saints.add(saint);
			}
			saints.forEach(com.vincenthuto.hemomancy.common.entity.boss.saint.SaintTrialEntity::restoreArenaNow);
		}
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		endPlayerSession(event.getEntity());
	}

	private static void clearTransientState() {
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealInterventionsDriver.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealHulkMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.CinderBellowsOrdealMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealHoundMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.BeastTamerChoreography.Walk.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.ScarletMummerOrdealMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.VultureOrdealMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealMnemonistMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ordeal.MarrowJugglerOrdealMoves.clearSessionState();
		com.vincenthuto.hemomancy.common.worldgen.structure.circus.TroupeSnowClearing.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.npc.dialogue.OfferedDialogues.clearSessionState();
		BloodManipulation.clearSessionState();
		com.vincenthuto.hemomancy.common.damage.SchoolSwitches.clearSessionState();
		com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralParoxysm.clearSessionState();
		com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGlancePresence.clearSessionState();
		HematicCommandManager.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.menagerie.MenagerieLeash.clearSessionState();
		StillArt.clearSessionState();
		SporiticThuribleResonanceState.clearSessionState();
		BloodwoodGrowthHandler.clearSessionState();
		EquippedMorphlingEvents.clearSessionState();
		MorphlingAnchorState.clearSessionState();
		MorphlingHomeConditions.clearSessionState();
		MorphlingLinks.clearSessionState();
		MorphlingRegrowthQueue.clearSessionState();
		KinbudSecondHead.clearSessionState();
		MorphlingFeeding.clearSessionState();
		MorphlingSession.clearSessionState();
		HoldfastMorphlingItem.clearSessionState();
		BlackVeilCovenantManager.clearSessionState();
		TemporaryIceManager.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodAbsorptionItem.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.LignumMortisSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.LodeDrawSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.AbsorptionRiderEffects.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.PyreticForgeSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.world.ground.GroundNetwork.clearSessionState();
		com.vincenthuto.hemomancy.common.world.ground.DarkFields.clearSessionState();
		com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools.clearSessionState();
		com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills.clearSessionState();
		com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.Napalm.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingSession.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.tenebris.EclipseDomeSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilySculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinThrowSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinLight.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodShotVolleySculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.FlareBeamSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxFocus.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintLight.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneGuard.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideMove.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.RadiantWakeManip.clearChannelling();
		com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleVolleySculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricCooldowns.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuard.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.FlamePaintSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryGuard.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutStrike.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeeds.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ferric.GougeCuttingSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.verb.SweepTrail.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxTraceSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.LivingLandSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.BossBindings.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideGathers.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondensers.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingHeaves.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticArcLight.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineSheathSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun.clearSessionState();
		com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.verb.VerbPresence.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLunge.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks.clearSessionState();
		com.vincenthuto.hemomancy.common.command.CoreLoopFixtures.clearSessionState();
		BloodStructureFeedManager.clear();
		BloodInfusionManager.clear();
		PendingBloodCraftManager.clear();
		WorkingCraftRites.clear();
		HematicSalvageEvents.clearSessionState();
		RootedStateHelper.clearSessionState();
		ConserveStateHelper.clearSessionState();
		ThelemicMemoryEvents.clearSessionState();
		ThelemicMemoryWorldEvents.clearSessionState();
		SynapticLoadoutLockout.clearSessionState();
		ManipulationChargeClock.clearSessionState();
		BloodlineChatRateLimit.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.npc.trade.NpcTradeRequestLimiter.clearSessionState();
		com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter.clearSessionState();
		CastingAnimationManager.clearSessionState();
		AvatarManifestationManager.clearSessionState();
		AxonalTransductionManager.clearSessionState();
		com.vincenthuto.hemomancy.common.block.shared.LidlessPassageService.clearSessionState();
		ConductionManager.clearSessionState();
		Discharge.clearSessionState();
		DuctilisLightningEffects.clearSessionState();
		FerricContacts.clearSessionState();
		FerricDuctilisStatusVisuals.clearSessionState();
		ManipulationStatusVisuals.clearSessionState();
		MortemStatusVisuals.clearSessionState();
		ThermalStatusVisuals.clearSessionState();
		EarthenVeinTravelManager.clearSessionState();
		HarbingerCardinalRiteEvents.clearSessionState();
		com.vincenthuto.hemomancy.common.rite.harbinger.HematicUnbindingRules.clearSessionState();
		EngramTracing.clear();
		ActiveEngramLooms.clear();
		EarlyInitiation.clearSessionState();
		VoyagerVesselGuidance.clearSessionState();
		com.vincenthuto.hemomancy.common.worldgen.structure.court.CourtSeatSearch.clearSessionState();
		com.vincenthuto.hemomancy.common.worldgen.structure.circus.CircusWaybillSearch.clearSessionState();
		com.vincenthuto.hemomancy.common.worldgen.structure.StructureSitePrediction.clearSessionState();
		CircusPracticalController.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.npc.circus.CircusPavilionStateRules.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppetActs.clearSessionState();
		BloodVialInjectionAnimation.clearSessionState();
		MicroscopeExamination.clearSessionState();
		TerrestrialSpeculumPlantingManager.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.carve.MindSpikePlanting.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving.clearSessionState();
		LivingAxeLodestoneFields.clearSessionState();
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchItem.clearSessionState();
		SporiticThuribleEvents.clearSessionState();
		LanternTickLightManager.clearSessionState();
		NpcProgressionMarkerEvents.clearSessionState();
		FoundingFaneEvents.clearSessionState();
		BloodFlowLedger.clearSessionState();
		CorticalArchipelagoFeature.clearSessionState();
		CorticalStormSync.clearSessionState();
		GardensNetwork.clearSessionState();
		com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.WardAnchors.clearServer();
		com.vincenthuto.hemomancy.common.tile.harbinger.functional.VigilSites.clearServer();
		MausoleumEvents.clearSessionState();
		HeartNodeEnvelopeSync.clearSessionState();
		HeartNodeEvents.clearSessionState();
		com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.PossessionSequences.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintHealing.clear();
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintLines.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintRoot.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintChannelRouter.clearSessionState();
		com.vincenthuto.hemomancy.common.entity.boss.BossHold.clearSessionState();
		com.vincenthuto.hemomancy.common.util.FlightArbiter.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.mortem.BlackheartedEvents.clearSessionState();
		com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager.clearSessionState();
		com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteSync.clearSessionState();
		com.vincenthuto.hemomancy.common.manipulation.saint.CanonGiftState.clearSessionState();
		com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtSessions.clearSessionState();
	}

	/** Ends one player's session state. Teardowns that cancel, restore or move something run before plain removals. */
	public static void endPlayerSession(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			com.vincenthuto.hemomancy.common.entity.npc.dialogue.OfferedDialogues.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtSessions.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.damage.SchoolSwitches.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralParoxysm.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGlancePresence.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLunge.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync.logout(serverPlayer);
			ManipulationChannelManager.logout(serverPlayer);
			CastingAnimationManager.logout(serverPlayer);
			AvatarManifestationManager.logout(serverPlayer);
			AxonalTransductionManager.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.block.shared.LidlessPassageService.logout(serverPlayer);
			EarthenVeinTravelManager.logout(serverPlayer);
			CircusPracticalController.logout(serverPlayer);
			TerrestrialSpeculumPlantingManager.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.encounter.carve.MindSpikePlanting.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving.logout(serverPlayer);
			FoundingFaneEvents.logout(serverPlayer);
			HeartNodeEnvelopeSync.logout(serverPlayer);
			HeartNodeEvents.logout(serverPlayer);
			LanternTickLightManager.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.PossessionSequences.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.entity.boss.saint.SaintChannelRouter.logout(serverPlayer);
			com.vincenthuto.hemomancy.common.manipulation.animus.BossBindings.logout(serverPlayer);
		}
		ManipulationReactiveEvents.logout(player);
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchItem.forget(player);
		ConductionManager.logout(player);
		EarlyInitiation.logout(player);
		VoyagerVesselGuidance.logout(player);
		com.vincenthuto.hemomancy.common.worldgen.structure.court.CourtSeatSearch.logout(player.getUUID());
		com.vincenthuto.hemomancy.common.worldgen.structure.circus.CircusWaybillSearch.logout(player.getUUID());
		com.vincenthuto.hemomancy.common.entity.npc.circus.CircusPavilionStateRules.logout(player);
		com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppetActs.logout(player);
		BloodVialInjectionAnimation.logout(player);
		MicroscopeExamination.logout(player);
		EngramTracing.end(player);

		SynapticLoadoutLockout.clear(player.getUUID());
		ThelemicMemoryEvents.logout(player);
		HematicRiposteEvents.logout(player);
		ManipulationChargeClock.release(player);
		NpcProgressionMarkerEvents.logout(player);
		BloodlineChatRateLimit.logout(player);
		com.vincenthuto.hemomancy.common.entity.npc.trade.NpcTradeRequestLimiter.logout(player);
		BloodFlowLedger.logout(player);
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodAbsorptionItem.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset.logout(player);
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.logout(player);
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.LignumMortisSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.LodeDrawSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.PyreticForgeSculpting.logout(player);
		com.vincenthuto.hemomancy.common.world.ground.GroundNetwork.logout(player);
		com.vincenthuto.hemomancy.common.world.ground.DarkFields.logout(player);
		com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills.logout(player);
		com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.Napalm.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingSession.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.tenebris.EclipseDomeSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilySculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinThrowSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinLight.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodShotVolleySculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.FlareBeamSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxFocus.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintLight.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneGuard.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideMove.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.RadiantWakeManip.forgetChannelling(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleVolleySculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.FerricCooldowns.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuard.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.FlamePaintSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryGuard.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutStrike.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawSculpting.logout(player);
		// Saves what is pledged and owed under PlayerPersisted before it forgets the tally (Dead Pledge, stage 3).
		com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeeds.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ferric.GougeCuttingSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.verb.SweepTrail.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.verb.VerbPresence.logout(player);
		com.vincenthuto.hemomancy.common.command.CoreLoopFixtures.logout(player);
		CorticalStormSync.forget(player);
		com.vincenthuto.hemomancy.common.manipulation.lux.LuxTraceSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.LivingLandSculpting.logout(player);
		// Blood moveset, stage 3 (Animus): a gathering crest breaks, the slab splashes, a condensed cloud (or a taken-over
		// lob) rains out, and the heave's state goes (its reel is MovesetTicks work, ended by MovesetTicks.logout).
		com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideGathers.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondensers.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingHeaves.logout(player);
		// Blood moveset, stage 3 (Ductilis): the tap's circuit, the sheath, the Current's live bodies, the Command (its puppet
		// let go), the Stare's spared bodies and the signal run's chain (its leg is MovesetTicks work, ended by its logout).
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticArcLight.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineSheathSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun.logout(player);
		SporiticThuribleEvents.logout(player);
		GardensNetwork.logout(player);
		MausoleumEvents.logout(player);
		EquippedMorphlingEvents.logout(player);
		// A wound queued before a relog still regrows inside its window, so MorphlingRegrowthQueue keeps its entry.
		MorphlingLinks.logout(player.getUUID());
		MorphlingAnchorState.logout(player.getUUID());
		MorphlingHomeConditions.logout(player.getUUID());
		MorphlingFeeding.clear(player.getUUID());
		MorphlingSession.clear(player.getUUID());
		KinbudSecondHead.clear(player.getUUID());
		HoldfastMorphlingItem.logout(player.getUUID());
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintHealing.end(player);
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintLines.logout(player);
		com.vincenthuto.hemomancy.common.entity.boss.saint.SaintRoot.end(player);
		com.vincenthuto.hemomancy.common.entity.boss.BossHold.logout(player.getUUID());
		com.vincenthuto.hemomancy.common.util.FlightArbiter.logout(player);
		com.vincenthuto.hemomancy.common.manipulation.mortem.BlackheartedEvents.logout(player);
		com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager.logout(player);
		com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteSync.logout(player);
		com.vincenthuto.hemomancy.common.rite.harbinger.HematicUnbindingRules.logout(player.getUUID());
		WorkingCraftRites.logout(player.getUUID());
		com.vincenthuto.hemomancy.common.manipulation.saint.CanonGiftState.end(player.getUUID());
	}
}
