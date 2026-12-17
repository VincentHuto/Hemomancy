package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.*;
import com.vincenthuto.hemomancy.client.render.entity.misc.*;
import com.vincenthuto.hemomancy.client.render.world.*;
import com.vincenthuto.hemomancy.client.render.world.chamberofwill.VesperFightFloorRenderer;
import com.vincenthuto.hemomancy.client.screen.manips.ClientManipulationCooldowns;
import com.vincenthuto.hemomancy.client.screen.overlay.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/**
 * Clears client state when a player joins or leaves a world and when a client level unloads.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ClientSessionEvents {

    private ClientSessionEvents() {
    }

    @SubscribeEvent
    public static void onClientPlayerLogin(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        ClientManipulationCooldowns.clear();
        PossessionClientEvents.clear();
        com.vincenthuto.hemomancy.client.data.PossessionSceneClientState.clear();
        NaeglerophaeonCaptureOverlay.clear();
        CircusPerceptionOverlay.clear();
        QliphothBloomClientData.clear();
        NpcProgressionMarkerClientState.clear();
        com.vincenthuto.hemomancy.client.data.LidlessPassageClientState.clear();
        com.vincenthuto.hemomancy.client.data.StrandClientState.clear();
        com.vincenthuto.hemomancy.client.render.item.harbinger.HarpoonSocket.clear();
        com.vincenthuto.hemomancy.client.player.LashCamera.reset();
        com.vincenthuto.hemomancy.client.data.OnlookerVerbState.clear();
        com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.clearClient();
        com.vincenthuto.hemomancy.client.player.ShadeMirror.clear();
        com.vincenthuto.hemomancy.client.player.TenebrisMovesetPoseState.clear();
        com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkStrike.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally.clearClient();
        com.vincenthuto.hemomancy.client.event.MovesetMoveInput.clear();
        com.vincenthuto.hemomancy.client.event.MovesetFlickInput.clear();
        com.vincenthuto.hemomancy.client.player.CrasisGlance.clear();
        com.vincenthuto.hemomancy.client.player.WeaponArtClientState.clear();
        com.vincenthuto.hemomancy.client.data.VerbRefusalClientState.clear();
    }

    @SubscribeEvent
    public static void onClientPlayerLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.vincenthuto.hemomancy.common.item.harbinger.BloodInjectionData.clearClient();
        com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData.clearClient();
        ClientManipulationCooldowns.clear();
        com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLunge.clearClientState();
        PossessionClientEvents.clear();
        com.vincenthuto.hemomancy.client.data.PossessionSceneClientState.clear();
        NaeglerophaeonCaptureOverlay.clear();
        com.vincenthuto.hemomancy.client.data.LidlessPassageClientState.clear();
        com.vincenthuto.hemomancy.client.screen.overlay.LidlessPassageView.clear();
        com.vincenthuto.hemomancy.client.data.StrandClientState.clear();
        com.vincenthuto.hemomancy.client.data.HarpoonHeadClientState.clear();
        com.vincenthuto.hemomancy.client.player.LashCamera.reset();
        com.vincenthuto.hemomancy.client.data.OnlookerVerbState.clear();
        com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.clearClient();
        com.vincenthuto.hemomancy.client.player.ShadeMirror.clear();
        com.vincenthuto.hemomancy.client.player.TenebrisMovesetPoseState.clear();
        com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove.clearClient();
        com.vincenthuto.hemomancy.client.event.MovesetMoveInput.clear();
        com.vincenthuto.hemomancy.client.event.MovesetFlickInput.clear();
        com.vincenthuto.hemomancy.client.player.CrasisGlance.clear();
        com.vincenthuto.hemomancy.client.player.WeaponArtClientState.clear();
        com.vincenthuto.hemomancy.client.render.world.WeaponTrailRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.BloodGuardGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.IronRetortGuardGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.IronForkGeometry.clear();
        com.vincenthuto.hemomancy.client.player.FerricMovesetPoseState.clear();
        com.vincenthuto.hemomancy.client.render.world.SaltatoryStepGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.SynapticCurrentGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.MarionetteTetherGeometry.clear();
        com.vincenthuto.hemomancy.client.player.DuctilisMovesetPoseState.clear();
        com.vincenthuto.hemomancy.client.render.world.ReapingCutGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.HungerDrawGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.DeadPledgeGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.GravewalkGeometry.clear();
        com.vincenthuto.hemomancy.client.player.AnimusMovesetPlayerPose.clear();
        com.vincenthuto.hemomancy.client.render.world.BloodBindingHeaveGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.BloodCloudCondenseGeometry.clear();
        com.vincenthuto.hemomancy.client.render.world.HematicTideGeometry.clear();
        com.vincenthuto.hemomancy.client.data.VerbRefusalClientState.clear();
        // HutosLib now retains read tracker state across disconnect/reload.
        FaneBoundaryClientData.clear();
        com.vincenthuto.hemomancy.client.render.world.MorphlingStrainTrails.clear();
        com.vincenthuto.hemomancy.client.data.HeartNodeClientState.clear();
        ActiveRiteClientData.clear();
        com.vincenthuto.hemomancy.client.data.CardinalRiteEventClientState.clear();
        WorkingCraftSwallowRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteGuidance.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteWorldState.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteSkyWound.clear();
        com.vincenthuto.hemomancy.client.data.CorticalStormClientState.clear();
        com.vincenthuto.hemomancy.client.render.world.cortical.CorticalStormLightning.clear();
        com.vincenthuto.hemomancy.client.render.world.smog.IchorSmogRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.DaemonHazeQueue.clear();
        com.vincenthuto.hemomancy.client.render.world.RingDoorSpreadQueue.clear();
        com.vincenthuto.hemomancy.client.sound.RiteSoundBed.stopAll();
        com.vincenthuto.hemomancy.client.render.world.CardinalRiteBoundaryRenderer.clearCaches();
        com.vincenthuto.hemomancy.client.render.world.floor.FloorRiteResponse.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.CardinalRiteOfferingMemory.clear();
        ChamberOfWillClientData.clear();
        com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting.engram.EngramClientState.clearAll();
        FungalWhisperVignetteOverlay.clear();
        CardinalRiteFogRenderer.clear();
        VesperFightClientData.clear();
        MycophantFightClientData.clear();
        com.vincenthuto.hemomancy.client.screen.overlay.boss.BossBarFrameClientState.clear();
        com.vincenthuto.hemomancy.client.screen.overlay.boss.SaintMeterClientState.clear();
        com.vincenthuto.hemomancy.client.render.cinematic.BossSceneDirector.INSTANCE.clear();
        com.vincenthuto.hemomancy.client.data.MycophantIntroClientState.INSTANCE.start(
                com.vincenthuto.hemomancy.client.data.MycophantIntroClientState.CLEAR, 0);
        VesperFightFloorRenderer.clear();
        ArborOfWillRenderer.clearCaches();
        QliphothBloomRenderer.clearCaches();
        FaneBoundaryRenderer.clearCaches();
        if (BloodVolumeOverlay.instance != null) BloodVolumeOverlay.instance.clearCaches();
        com.vincenthuto.hemomancy.client.screen.overlay.MovesetOverlay.clearCaches();
        com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryIconFrames.clearCaches();
        QliphothBloomClientData.clear();
        NpcProgressionMarkerClientState.clear();
        CardinalRiteImpactClientEvents.clear();
        CircusPerceptionOverlay.clear();
        if (SanguineOmenOverlay.instance != null) SanguineOmenOverlay.instance.clear();
        MnemonicBlueprintRenderer.disconnect();
        // Entity-id caches: a reused id in the next world must not pick up this world's state.
        CrimsonFireClientState.clear();
        MonolithicDislocationClientState.clear();
        BloodBindingTendrilClientState.clear();
        LivingTorchClientEvents.clear();
        com.vincenthuto.hemomancy.client.player.BloodVialInjectionClientState.clear();
        com.vincenthuto.hemomancy.client.player.LivingSyringeDrawClientState.clear();
        com.vincenthuto.hemomancy.client.player.HematicMicroscopeClientState.clearSession();
        com.vincenthuto.hemomancy.client.player.LivingStaffMorphClientState.clear();
        com.vincenthuto.hemomancy.client.render.item.QliphothSeedTendrilEffects.clear();
        com.vincenthuto.hemomancy.client.render.layer.MonolithicDislocationShellLayer.clear();
        BloodProjectileEffects.clear();
        com.vincenthuto.hemomancy.client.data.GlacialCourseClientState.clear();
        com.vincenthuto.hemomancy.client.data.SpecularPaneClientState.clear();
        com.vincenthuto.hemomancy.client.data.GravewalkClientState.clear();
        com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkStrike.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally.clearClient();
        CinderBreathFlames.clear();
        PuppetStringStates.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.seraphae.SeraphaeAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.hemorath.HemorathAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.putriciel.PutricielAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.velorum.VelorumAnimState.clear();
        com.vincenthuto.hemomancy.client.data.CardinalRiteStaffPlantingClientState.clear();
        MausoleumWardClientState.clear();
        MausoleumWardRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.HeartNodeSpreadRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.FaneGroundRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.HeartNodeMomentRenderer.clear();
        com.vincenthuto.hemomancy.client.sound.MausoleumAmbience.clear();
        com.vincenthuto.hemomancy.common.tile.harbinger.puzzle.WardAnchors.clearClient();
        com.vincenthuto.hemomancy.common.tile.harbinger.functional.VigilSites.clearClient();
    }

    @SubscribeEvent
    public static void onClientLevelUnload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel)) return;
        com.vincenthuto.hemomancy.client.data.LidlessPassageClientState.clear();
        com.vincenthuto.hemomancy.client.screen.overlay.LidlessPassageView.clear();
        com.vincenthuto.hemomancy.client.render.world.chamberofwill.ChamberProxyView.clear();
        com.vincenthuto.hemomancy.client.data.HarpoonHeadClientState.clear();
        com.vincenthuto.hemomancy.client.render.world.VanityMirrorView.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.hemorath.HemorathAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.putriciel.PutricielAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.velorum.VelorumAnimState.clear();
        com.vincenthuto.hemomancy.client.model.entity.boss.seraphae.SeraphaeAnimState.clear();
        ActiveRiteClientData.clear();
        com.vincenthuto.hemomancy.client.data.CardinalRiteEventClientState.clear();
        WorkingCraftSwallowRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteGuidance.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteWorldState.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.escalation.RiteSkyWound.clear();
        com.vincenthuto.hemomancy.client.data.CorticalStormClientState.clear();
        com.vincenthuto.hemomancy.client.render.world.cortical.CorticalStormLightning.clear();
        com.vincenthuto.hemomancy.client.render.world.smog.IchorSmogRenderer.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.DaemonHazeQueue.clear();
        com.vincenthuto.hemomancy.client.render.world.RingDoorSpreadQueue.clear();
        com.vincenthuto.hemomancy.client.sound.RiteSoundBed.stopAll();
        com.vincenthuto.hemomancy.client.render.world.CardinalRiteBoundaryRenderer.clearCaches();
        com.vincenthuto.hemomancy.client.render.world.floor.FloorRiteResponse.clear();
        com.vincenthuto.hemomancy.client.render.world.rite.CardinalRiteOfferingMemory.clear();
        CardinalRiteFogRenderer.clear();
        ChamberOfWillClientData.clear();
        com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting.engram.EngramClientState.clearAll();
        FungalWhisperVignetteOverlay.clear();
        // A new world's clock and entity ids: the moveset's client guesses and the walks heard start again.
        com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilMove.clearClient();
        com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove.clearClient();
        com.vincenthuto.hemomancy.client.data.GravewalkClientState.clear();
    }
}
