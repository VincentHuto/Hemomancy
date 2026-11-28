package com.vincenthuto.hemomancy.common.rite.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.entity.utility.AwakenedIchorianSigilEntity;
import com.vincenthuto.hemomancy.common.entity.utility.HumanitySpriteEntity;
import com.vincenthuto.hemomancy.common.event.SanguineProjectionTargeting;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.rite.*;
import com.vincenthuto.hemomancy.common.rite.sigil.AwakenedIchorianSigilMotion;
import com.vincenthuto.hemomancy.common.rite.sigil.CardinalRiteSigilPlacementRules;
import com.vincenthuto.hemomancy.common.rite.sigil.CardinalRiteSigilRules;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilDefinition;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilRegistry;
import com.vincenthuto.hemomancy.common.util.HemoText;
import com.vincenthuto.hutoslib.client.particle.data.EmberParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import com.vincenthuto.hutoslib.common.lightning.LightningTestConfig;
import com.vincenthuto.hutoslib.common.lightning.LightningTesterSpawner;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.*;
import java.util.function.IntUnaryOperator;

/**
 * Routes blood tools and the Neophyte's bare-hand bloodletting into virtual
 * rite nodes before ordinary projection endpoints.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class CardinalRiteInteractionHandler {
	private static final BloodAccounting.Source NODE_COST = BloodAccounting.Source.of("cardinal_rite", Category.RITE, false);
	private static final int FALSE_STROKE_OUTER_BLACK = CardinalRiteLightningPalette.OUTER_BLACK;
	private static final int FALSE_STROKE_INNER_PURPLE = CardinalRiteLightningPalette.INNER_PURPLE;

	private CardinalRiteInteractionHandler() {
	}

	public static CardinalRiteProjectionResult tryProject(Level level, LivingEntity source, double projectionRate) {
		if (!(level instanceof ServerLevel serverLevel) || !(source instanceof ServerPlayer player)) {
			return CardinalRiteProjectionResult.unhandled();
		}
		HitResult trace = SanguineProjectionTargeting.pick(serverLevel, player,
				com.vincenthuto.hemomancy.common.manipulation.verb.VerbReach.of(player,
						com.vincenthuto.hemomancy.common.manipulation.verb.Verb.PROJECT), true);
		BlockPos physicalTarget = trace instanceof BlockHitResult blockHit ? blockHit.getBlockPos() : null;

		CardinalRiteSavedData data = CardinalRiteSavedData.get(serverLevel);
		for (ActiveCardinalRite rite : data.getActiveRites().values()) {
			if (!mayParticipate(player, rite)) continue;
			if (rite.getPhase() == CardinalRitePhase.SUBJECT_FEEDING) {
				// A Working craft is fed through its own structure; a miss elsewhere on its floor takes nothing.
				if (physicalTarget == null || !WorkingCraftRites.subjectPositions(rite).contains(physicalTarget)) {
					if (physicalTarget != null && com.vincenthuto.hemomancy.common.rite.WorkingCraftBed.withinFloor(
							rite.getCenterPos(), physicalTarget, CardinalRiteFootprintResolver.radius(rite,
									CardinalRiteRecipe.getRiteByLocation(serverLevel, rite.getRecipeId())))) {
						return CardinalRiteProjectionResult.handled(0.0D);
					}
					continue;
				}
				int paid = spendBlood(player, rite, Math.min(rite.subjectFeedNeeded(),
						Math.max(1, (int) Math.floor(projectionRate))));
				if (paid > 0 && rite.feedSubject(paid)) {
					data.setDirty();
					WorkingCraftRites.onFed(serverLevel, player, rite);
				}
				return CardinalRiteProjectionResult.handled(paid);
			}
			if (rite.getPhase() == CardinalRitePhase.STATION_PROJECTION) {
				int stage = rite.upgrade().stage();
				int aimed = CardinalRiteVirtualTargeting.closestTarget(player.getEyePosition(), player.getLookAngle(),
						CardinalRiteVirtualTargeting.PROJECTION_RANGE, CardinalRiteVirtualTargeting.TARGET_RADIUS,
						java.util.stream.IntStream.range(0, StationUpgradeRites.circuits(rite.getRecipeId()))
								.mapToObj(i -> StationUpgradeRites.targetSurface(serverLevel, rite, i)).toList());
				if (aimed == stage) {
					int paid = spendBlood(player, rite,
							Math.min(rite.upgradeBloodNeeded(), Math.max(1, (int) Math.floor(projectionRate))));
					if (paid > 0 && rite.fillUpgradeCircuit(stage, paid)) {
						data.setDirty();
						serverLevel.playSound(null, StationUpgradeRites.target(rite, stage),
								SoundInit.RITE_ANCHOR_FILL.get(), SoundSource.BLOCKS, 0.6F, 0.85F + stage * 0.1F);
					}
					return CardinalRiteProjectionResult.handled(paid);
				}
				// A woken ring is fed through its sores while the circuits wait.
				if (rite.hungryLaterRingAnchors() <= 0) return CardinalRiteProjectionResult.handled(0.0D);
			}
			if (tryProjectSeal(serverLevel, player, rite)) {
				data.setDirty();
				return CardinalRiteProjectionResult.handled(0.0D);
			}
			BlockPos target = virtualProjectionTarget(serverLevel, player, rite);
			if (target == null) target = physicalTarget;
			if (target == null) {
				if (rite.getPhase() == CardinalRitePhase.STATION_PROJECTION) return CardinalRiteProjectionResult.handled(0.0D);
				continue;
			}
			double falseOmen = tryProjectFalseOmen(serverLevel, player, rite, target, projectionRate);
			if (falseOmen > 0.0D) {
				data.setDirty();
				return CardinalRiteProjectionResult.handled(falseOmen);
			}
			SigilOffer sigilOffer = tryOfferSigilBlood(serverLevel, player, rite, target, projectionRate,
					requested -> spendBlood(player, rite, requested));
			if (sigilOffer.handled()) {
				data.setDirty();
				return CardinalRiteProjectionResult.handled(sigilOffer.spent());
			}
			int anchor = anchorAt(serverLevel, rite, target);
			if (anchor < 0) {
				if (rite.getPhase() == CardinalRitePhase.STATION_PROJECTION) return CardinalRiteProjectionResult.handled(0.0D);
				continue;
			}
			// A dry anchor takes the blood as fill first; a damaged one is repaired once it is full.
			int needed = rite.bloodNeededForAnchor(anchor);
			if (needed <= 0) {
				int repairNeeded = rite.instabilityRepairBloodNeeded(anchor);
				if (repairNeeded <= 0) return CardinalRiteProjectionResult.handled(0.0D);
				int requested = Math.min(repairNeeded, Math.max(1, (int) Math.floor(projectionRate)));
				int committed = spendBlood(player, rite, requested);
				if (committed <= 0) return CardinalRiteProjectionResult.handled(0.0D);
				rite.offerInstabilityRepair(anchor, committed);
				data.setDirty();
				serverLevel.playSound(null, target, SoundInit.RITE_ANCHOR_REPAIR.get(),
						SoundSource.PLAYERS, 0.6F, 0.9F + anchor * 0.012F);
				return CardinalRiteProjectionResult.handled(committed);
			}

			int requested = Math.min(needed, Math.max(1, (int) Math.floor(projectionRate)));
			int committed = spendBlood(player, rite, requested);
			if (committed <= 0) return CardinalRiteProjectionResult.handled(0.0D);
			rite.fillAnchor(anchor, committed);
			if (rite.enterInscription()) {
				player.displayClientMessage(Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_boundary_lives_prepare_support_then").withStyle(ChatFormatting.DARK_RED), false);
			}
			data.setDirty();
			serverLevel.playSound(null, target, SoundInit.RITE_ANCHOR_FILL.get(),
					SoundSource.PLAYERS, 0.5F, 0.9F + anchor * 0.015F);
			return CardinalRiteProjectionResult.handled(committed);
		}
		return CardinalRiteProjectionResult.unhandled();
	}

	private static boolean tryProjectSeal(ServerLevel level, ServerPlayer player,
			ActiveCardinalRite rite) {
		if (rite.getPhase() != CardinalRitePhase.INSCRIPTION) return false;
		HumanitySpriteEntity daemon = HumanitySpriteEntity.findBoundToRite(
				level, rite.getPlayerUUID(), rite.getCenterPos());
		if (daemon == null || CardinalRiteVirtualTargeting.closestTarget(
				player.getEyePosition(), player.getLookAngle(),
				CardinalRiteVirtualTargeting.PROJECTION_RANGE,
				CardinalRiteVirtualTargeting.TARGET_RADIUS,
				List.of(daemon.position())) < 0) return false;
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, rite.getRecipeId());
		if (recipe == null) return true;
		if (!CardinalRiteStationMatcher.mediumMatches(level, rite.getCenterPos(), recipe)) {
			player.displayClientMessage((recipe.hasMedium() ? Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_rite_s_medium_must_remain") : Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_cardinal_focus_must_be_empty")).withStyle(ChatFormatting.DARK_RED), true);
			return true;
		}
		if (CardinalRiteThreatRules.allowsPassiveSacrifice(rite.getRecipeId().getPath())
				&& rite.getSacrificeMl() < CardinalRiteThreatRules.SACRIFICE_REQUIRED_ML) {
			player.displayClientMessage(HemoText.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_daemon_will_not_seal_until",
					CardinalRiteThreatRules.SACRIFICE_REQUIRED_ML,
					rite.getSacrificeMl()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
			return true;
		}
		if (!CardinalRiteAllyService.hasRequiredHelpers(level, rite)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.required_bloodline_helpers_must_take_their",
					CardinalRiteAllyService.availableHelpers(level, rite), CardinalRiteAllyService.requiredHelpers(level, rite))
					.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
			return true;
		}
		for (var socket : recipe.getCeremony().supportSockets()) {
			if (socket.required()
					&& !rite.isSigilAwakened(Hemomancy.rloc(socket.suggestedSigil()).toString())) {
				player.displayClientMessage(HemoText.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_required_support_sigil_has_not",
						socket.suggestedSigil()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
				return true;
			}
		}
		if (!rite.areAnchorsConsecrated()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_woken_ring_hungers_feed_its").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
			return true;
		}
		prepareWaveDeck(rite, recipe, player.getRandom());
		rite.sealAltar(recipe.getCeremony().stillIntervalTicks() > 0);
		CardinalRiteBeats.sound(level, rite.getCenterPos(), SoundInit.RITE_SEAL, 1.0F, 1.0F);
		CardinalRiteBeats.send(level, rite, CardinalRiteEventKind.SEALED);
		if (rite.getPhase() == CardinalRitePhase.OFFERING_PROCESSION
				|| rite.getPhase() == CardinalRitePhase.CULMINATION) {
			// A rite with no ordeal and no still interval seals straight into its finale.
			ServerPlayer caster = level.getServer().getPlayerList().getPlayer(rite.getPlayerUUID());
			if (caster != null) HarbingerCardinalRiteEvents.enterFinale(level, caster, rite, recipe);
		}
		player.displayClientMessage((rite.getTotalWaves() > 0 ? Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_altar_is_sealed_endure_the") : (rite.getPhase() == CardinalRitePhase.STILL_INTERVAL ? Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_altar_is_sealed_restore_the") : Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_altar_is_sealed_the_rite"))).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
		return true;
	}

	private static BlockPos virtualProjectionTarget(ServerLevel level, ServerPlayer player,
			ActiveCardinalRite rite) {
		List<ProjectionTarget> targets = activeProjectionTargets(level, rite);
		List<Vec3> aimPoints = targets.stream().map(ProjectionTarget::aimPoint).toList();
		int selected = CardinalRiteVirtualTargeting.closestTarget(
				player.getEyePosition(), player.getLookAngle(),
				CardinalRiteVirtualTargeting.PROJECTION_RANGE,
				CardinalRiteVirtualTargeting.TARGET_RADIUS, aimPoints);
		return selected < 0 ? null : targets.get(selected).interactionPos();
	}

	private static List<ProjectionTarget> activeProjectionTargets(ServerLevel level, ActiveCardinalRite rite) {
		List<ProjectionTarget> targets = new ArrayList<>();
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, rite.getRecipeId());
		if (recipe != null && recipe.getCeremony() != null) {
			for (int index = 0; index < recipe.getCeremony().anchors().size(); index++) {
				if (rite.bloodNeededForAnchor(index) <= 0
						&& rite.instabilityRepairBloodNeeded(index) <= 0) continue;
				var anchor = recipe.getCeremony().anchors().get(index);
				BlockPos offset = anchor.offset();
				targets.add(new ProjectionTarget(
						CardinalRiteAnchorVisualRules.riteSurface(rite.getCenterPos())
								.offset(offset.getX(), 0, offset.getZ()),
						CardinalRiteTargetGeometry.anchorAimPoint(rite.getCenterPos(), offset)));
			}
		}
		for (SigilPlacement placement : projectionSigils(level, rite)) {
			IchorianSigilDefinition sigil = IchorianSigilRegistry.get(placement.id());
			if (sigil == null) continue;
			BlockPos base = rite.getCenterPos().offset(0, placement.y(), 0);
			int completed = Math.min(sigil.nodes().size(),
					rite.getSigilProgress().getOrDefault(placement.progressKey(), 0));
			for (int index : CardinalRiteSigilRules.raycastNodeIndices(
					completed, sigil.nodes().size())) {
				IchorianSigilDefinition.Node node = sigil.nodes().get(index);
				BlockPos surface = CardinalRiteSigilRules.surfaceAirPosition(level, base,
						placement.x() + (int) Math.round(node.x()),
						placement.z() + (int) Math.round(node.z()));
				targets.add(new ProjectionTarget(surface,
						CardinalRiteTargetGeometry.sigilAimPoint(
								rite.getCenterPos(), surface, placement.x(), placement.z(),
								node.x(), node.z())));
			}
		}
		if (rite.getPhase() == CardinalRitePhase.ORDEAL
				&& rite.getCurrentWave() < rite.getWaveDeck().size()
				&& CardinalRiteWave.of(rite.getWaveDeck().get(rite.getCurrentWave())) == CardinalRiteWave.FALSE_OMENS) {
			for (BlockPos offset : CardinalRiteOrdealEngine.FALSE_OMEN_OFFSETS) {
				BlockPos target = rite.getCenterPos().offset(offset);
				targets.add(new ProjectionTarget(target,
						new Vec3(target.getX() + 0.5D, target.getY() + 0.12D, target.getZ() + 0.5D)));
			}
		}
		return targets;
	}

	private static SigilOffer tryOfferSigilBlood(ServerLevel level, ServerPlayer player, ActiveCardinalRite rite,
			BlockPos target, double projectionRate, IntUnaryOperator payment) {
		List<SigilPlacement> placements = projectionSigils(level, rite);
		for (SigilPlacement placement : placements) {
			IchorianSigilDefinition sigil = IchorianSigilRegistry.get(placement.id());
			if (sigil == null || sigil.nodes().isEmpty()) continue;
			String progressKey = placement.progressKey();
			int completed = Math.min(sigil.nodes().size(), rite.getSigilProgress().getOrDefault(progressKey, 0));
			if (completed >= sigil.nodes().size()) {
				if (nodeAt(level, rite, placement, sigil, target) >= 0) {
					return SigilOffer.handled(0);
				}
				continue;
			}
			int touched = nodeAt(level, rite, placement, sigil, target);
			if (touched < 0) continue;
			CardinalRiteSigilRules.StrokeDisposition disposition =
					CardinalRiteSigilRules.strokeDisposition(touched, completed);
			if (disposition == CardinalRiteSigilRules.StrokeDisposition.COMPLETED) {
				return SigilOffer.handled(0);
			}
			String falseStrokeKey = "false_stroke:" + progressKey + ":" + touched;
			if (disposition == CardinalRiteSigilRules.StrokeDisposition.FALSE
					&& rite.getSigilProgress().containsKey(falseStrokeKey)
					&& !CardinalRiteSigilRules.falseStrokePenaltyReady(rite.getPhaseTicks(),
							rite.getSigilProgress().get(falseStrokeKey))) {
				return SigilOffer.handled(0);
			}
			int requestedBlood = disposition == CardinalRiteSigilRules.StrokeDisposition.FALSE
					? CardinalRiteSigilRules.falseStrokeBloodRequest(projectionRate)
					: Math.max(1, Math.min(50, (int) Math.floor(projectionRate)));
			int spend = payment.applyAsInt(requestedBlood);
			if (spend <= 0) return SigilOffer.handled(0);
			if (disposition == CardinalRiteSigilRules.StrokeDisposition.FALSE) {
				rite.setSigilProgress(falseStrokeKey, rite.getPhaseTicks());
				boolean caught = CardinalRiteAllyService.tryCorrectMiss(level, rite);
				if (!caught) rite.addInstability(CardinalRiteSigilRules.FALSE_STROKE_INSTABILITY);
				spawnFalseStrokeBolts(level, rite, placement, sigil, touched);
				player.displayClientMessage((caught ? Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_attendant_catches_the_false_stroke") : Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_false_stroke_takes_a_trace")).withStyle(ChatFormatting.DARK_PURPLE), true);
				return SigilOffer.handled(spend);
			}
			String bloodKey = "blood:" + progressKey;
			int nodeBlood = rite.getSigilProgress().getOrDefault(bloodKey, 0) + spend;
			spawnCorrectNodeFeedFeedback(level, rite, placement, sigil, touched,
					Math.min(50, nodeBlood));
			if (nodeBlood < 50) {
				rite.setSigilProgress(bloodKey, nodeBlood);
				return SigilOffer.handled(spend);
			}
			rite.setSigilProgress(bloodKey, 0);
			int newCompleted = completed + 1;
			rite.setSigilProgress(progressKey, newCompleted);
			rite.storeReservoirBlood(CardinalRiteSigilRules.nodeCompletionStorageMl(
					sigil.capacityMl(), sigil.nodes().size()), sigil.capacityMl());
			boolean learned = HemoCapabilityAccess.getIchorianKnowledge(player)
					.recordNode(placement.id(), completed, sigil.nodes().size());
			com.vincenthuto.hemomancy.common.capability.player.harbinger.rite.IchorianKnowledgeEvents.sync(player);
			if (newCompleted >= sigil.nodes().size()) {
				rite.stabilize(sigil.stability());
				if (rite.awakenSigil(progressKey)) {
					spawnAwakenedSigil(level, rite, placement, sigil);
				}
				player.displayClientMessage((learned ? Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_shape_resolves", sigil.displayName(), sigil.displayPurpose()) : Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.answers_the_rite", sigil.displayName())).withStyle(ChatFormatting.GOLD), false);
			}
			return SigilOffer.handled(spend);
		}
		return SigilOffer.unhandled();
	}

	private static void spawnCorrectNodeFeedFeedback(ServerLevel level, ActiveCardinalRite rite,
			SigilPlacement placement, IchorianSigilDefinition sigil,
			int nodeIndex, int storedBloodMl) {
		if (nodeIndex < 0 || nodeIndex >= sigil.nodes().size()) return;
		IchorianSigilDefinition.Node node = sigil.nodes().get(nodeIndex);
		BlockPos base = rite.getCenterPos().offset(0, placement.y(), 0);
		BlockPos surface = CardinalRiteSigilRules.surfaceAirPosition(level, base,
				placement.x() + (int) Math.round(node.x()),
				placement.z() + (int) Math.round(node.z()));
		Vec3 origin = CardinalRiteTargetGeometry.sigilAimPoint(
				rite.getCenterPos(), surface, placement.x(), placement.z(), node.x(), node.z())
				.add(0.0D, 0.07D, 0.0D);
		int color = CardinalRiteAnchorVisualRules.sigilColor(sigil.color());
		ParticleColor particleColor = new ParticleColor(
				(color >> 16) & 255, (color >> 8) & 255, color & 255);
		level.sendParticles(new EmberParticleData(
						particleColor, 0.78F,
						CardinalRiteSigilRules.formingNodeRadius(storedBloodMl), 10),
				origin.x, origin.y, origin.z,
				1, 0.006D, 0.003D, 0.006D, 0.0D);
	}

	private static void spawnFalseStrokeBolts(ServerLevel level, ActiveCardinalRite rite,
			SigilPlacement placement, IchorianSigilDefinition sigil, int nodeIndex) {
		if (nodeIndex < 0 || nodeIndex >= sigil.nodes().size()) return;
		IchorianSigilDefinition.Node node = sigil.nodes().get(nodeIndex);
		BlockPos base = rite.getCenterPos().offset(0, placement.y(), 0);
		BlockPos surface = CardinalRiteSigilRules.surfaceAirPosition(level, base,
				placement.x() + (int) Math.round(node.x()),
				placement.z() + (int) Math.round(node.z()));
		Vec3 origin = CardinalRiteTargetGeometry.sigilAimPoint(
				rite.getCenterPos(), surface, placement.x(), placement.z(), node.x(), node.z())
				.add(0.0D, 0.06D, 0.0D);
		Vec3 outward = new Vec3(
				origin.x - (rite.getCenterPos().getX() + 0.5D),
				0.0D,
				origin.z - (rite.getCenterPos().getZ() + 0.5D));
		if (outward.lengthSqr() < 1.0E-6D) outward = new Vec3(0.0D, 0.0D, 1.0D);
		outward = outward.normalize();
		Vec3 sideways = new Vec3(-outward.z, 0.0D, outward.x);
		for (int bolt = 0; bolt < 4; bolt++) {
			double reach = 0.28D + level.random.nextDouble() * 0.28D;
			double lateral = (level.random.nextDouble() - 0.5D) * 0.34D;
			double rise = 0.10D + level.random.nextDouble() * 0.28D;
			Vec3 end = origin.add(outward.scale(reach))
					.add(sideways.scale(lateral))
					.add(0.0D, rise, 0.0D);
			long seed = level.random.nextLong() ^ ((long) nodeIndex << 32) ^ bolt;
			LightningTesterSpawner.spawn(level, origin, end,
					new LightningTestConfig(
							LightningTestConfig.Backend.BOLT,
							FALSE_STROKE_OUTER_BLACK,
							FALSE_STROKE_OUTER_BLACK,
							FALSE_STROKE_INNER_PURPLE,
							6.0F, 0.0F, 0.0F, 0.0F,
							48.0F, 2.2F, 5, 4, 0.06F, 0.022F,
							true, seed, false, 20));
		}
	}

	private static void spawnAwakenedSigil(ServerLevel level, ActiveCardinalRite rite,
			SigilPlacement placement, IchorianSigilDefinition sigil) {
		AwakenedIchorianSigilEntity entity = EntityInit.awakened_ichorian_sigil.get().create(level);
		if (entity == null) return;
		BlockPos base = rite.getCenterPos().offset(0, placement.y(), 0);
		BlockPos surface = CardinalRiteSigilRules.surfaceAirPosition(
				level, base, placement.x(), placement.z());
		double originX = rite.getCenterPos().getX() + placement.x() + 0.5D;
		double originY = surface.getY() + 0.10D;
		double originZ = rite.getCenterPos().getZ() + placement.z() + 0.5D;
		AwakenedIchorianSigilMotion.Position hover = AwakenedIchorianSigilMotion.hoverPoint(
				sigil, originX, surface.getY(), originZ);
		float turnPhase = Math.floorMod(placement.progressKey().hashCode(), 360);
		entity.initialize(rite.getPlayerUUID(), sigil.id(),
				originX, originY, originZ, hover, turnPhase);
		level.addFreshEntity(entity);
		level.playSound(null, surface, SoundInit.RITE_SIGIL_AWAKEN.get(),
				SoundSource.PLAYERS, 0.9F, 1.0F);
		CardinalRiteBeats.send(level, rite, CardinalRiteEventKind.SIGIL_AWAKENED, 0, sigil.id().toString(),
				List.of(new Vec3(originX, originY, originZ)), net.minecraft.world.item.ItemStack.EMPTY);
	}

	private record SigilOffer(boolean handled, int spent) {
		private static SigilOffer unhandled() {
			return new SigilOffer(false, 0);
		}

		private static SigilOffer handled(int spent) {
			return new SigilOffer(true, Math.max(0, spent));
		}
	}

	private static int spendBlood(ServerPlayer player, ActiveCardinalRite rite, int requested) {
		int ichor = rite.consumeCarriedIchor(requested);
		int personalRequest = requested - ichor;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		int personal = volume == null ? 0
				: Math.min(personalRequest, (int) Math.floor(volume.getBloodVolume()));
		if (personal > 0) {
			BloodAccounting.pay(player, personal, NODE_COST);
		}
		int shared = CardinalRiteAllyService.spend(player.serverLevel(), rite, player.getUUID(),
				personalRequest - personal);
		return ichor + personal + shared;
	}

	private static double tryProjectFalseOmen(ServerLevel level, ServerPlayer player, ActiveCardinalRite rite,
			BlockPos target, double projectionRate) {
		if (rite.getPhase() != CardinalRitePhase.ORDEAL
				|| rite.getCurrentWave() >= rite.getWaveDeck().size()
				|| CardinalRiteWave.of(rite.getWaveDeck().get(rite.getCurrentWave())) != CardinalRiteWave.FALSE_OMENS) return 0.0D;
		for (BlockPos offset : CardinalRiteOrdealEngine.FALSE_OMEN_OFFSETS) {
			BlockPos falseAnchor = rite.getCenterPos().offset(offset);
			if (!target.closerThan(falseAnchor, 1.4D) && !target.closerThan(falseAnchor.below(), 1.4D)) continue;
			int spent = spendBlood(player, rite, Math.max(1, Math.min(50, (int) projectionRate)));
			if (spent > 0) {
				rite.addInstability(6);
				player.displayClientMessage(Component.translatable("message.hemomancy.cardinal_rite_interaction_handler.the_counterfeit_anchor_drinks_the_projection").withStyle(ChatFormatting.DARK_PURPLE), true);
			}
			return spent;
		}
		return 0.0D;
	}

	static List<SigilPlacement> activeSigils(ServerLevel level, ActiveCardinalRite rite) {
		return projectionSigils(level, rite).stream()
				.filter(placement -> !rite.isSigilAwakened(placement.progressKey())).toList();
	}

	/** Every sigil the rite shows on the ground, awakened ones included: their gouges stay cut and filled. */
	static List<SigilPlacement> groundSigils(ServerLevel level, ActiveCardinalRite rite) {
		return projectionSigils(level, rite);
	}

	private static List<SigilPlacement> projectionSigils(ServerLevel level, ActiveCardinalRite rite) {
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, rite.getRecipeId());
		if (recipe == null || recipe.getCeremony() == null) return List.of();
		List<SigilPlacement> placements = new ArrayList<>();
		List<SigilPlacement> supportPlacements = supportSigils(recipe);
		if (rite.getPhase() == CardinalRitePhase.INSCRIPTION
				|| rite.getPhase() == CardinalRitePhase.ORDEAL
				|| rite.getPhase() == CardinalRitePhase.STILL_INTERVAL) {
			placements.addAll(supportPlacements);
		}
		if (rite.getPhase() == CardinalRitePhase.ORDEAL) {
			ResourceLocation response = sigilForWave(rite);
			if (response != null) {
				String wave = rite.getCurrentWave() < rite.getWaveDeck().size()
						? rite.getWaveDeck().get(rite.getCurrentWave()) : "";
				SigilPlacement wavePlacement = resolveWaveSigilPlacement(
						response, CardinalRiteWave.discoveredSigil(wave) != null, rite.getCurrentWave(),
						supportPlacements, recipe);
				if (!placements.contains(wavePlacement)) placements.add(wavePlacement);
			}
		}
		return placements;
	}

	static SigilPlacement resolveWaveSigilPlacement(ResourceLocation id, boolean discovery, int wave,
			List<SigilPlacement> supportPlacements, CardinalRiteRecipe recipe) {
		String progressKey = discovery ? id.toString() : responseProgressKey(wave, id);
		if (discovery) {
			int matchingIndex = CardinalRiteSigilPlacementRules.matchingSigilIndex(
					id, supportPlacements.stream().map(SigilPlacement::id).toList());
			if (matchingIndex >= 0) return supportPlacements.get(matchingIndex);
		}
		IchorianSigilDefinition sigil = IchorianSigilRegistry.get(id);
		if (sigil == null || recipe == null || recipe.getCeremony() == null) {
			return new SigilPlacement(id, 0, 0, 0, progressKey);
		}
		BlockPos resolved = resolveResponseSigilPlacement(
				recipe.getCeremony().anchors(), supportPlacements, sigil);
		return new SigilPlacement(id, resolved.getX(), 0, resolved.getZ(), progressKey);
	}

	static List<BlockPos> resolvedResponseSigilPoints(
			List<CardinalRiteCeremonyDefinition.Anchor> anchors,
			List<SigilPlacement> supportPlacements, IchorianSigilDefinition sigil) {
		if (sigil == null) return List.of();
		return List.copyOf(CardinalRiteSigilPlacementRules.resolvedFootprint(
				BlockPos.ZERO, sigil.nodes(), occupiedSigilTargets(anchors, supportPlacements)));
	}

	private static BlockPos resolveResponseSigilPlacement(
			List<CardinalRiteCeremonyDefinition.Anchor> anchors,
			List<SigilPlacement> supportPlacements, IchorianSigilDefinition sigil) {
		return CardinalRiteSigilPlacementRules.resolveNearestPlacement(
				BlockPos.ZERO, sigil.nodes(), occupiedSigilTargets(anchors, supportPlacements));
	}

	static Set<BlockPos> occupiedSigilTargets(
			List<CardinalRiteCeremonyDefinition.Anchor> anchors,
			List<SigilPlacement> supportPlacements) {
		Set<BlockPos> occupied = new HashSet<>();
		for (var anchor : anchors) {
			occupied.add(new BlockPos(anchor.x(), 0, anchor.z()));
		}
		for (SigilPlacement placement : supportPlacements) {
			IchorianSigilDefinition support = IchorianSigilRegistry.get(placement.id());
			if (support == null) continue;
			occupied.addAll(CardinalRiteSigilPlacementRules.footprint(
					new BlockPos(placement.x(), 0, placement.z()), support.nodes()));
		}
		return occupied;
	}

	/** World positions of required support sockets whose sigil still sleeps, for the client's markers. */
	public static List<ActiveRiteData.SocketMarker> sleepingRequiredSockets(
			ServerLevel level, ActiveCardinalRite rite, CardinalRiteRecipe recipe) {
		if (rite.getPhase() != CardinalRitePhase.INSCRIPTION || recipe == null || recipe.getCeremony() == null) {
			return List.of();
		}
		List<CardinalRiteCeremonyDefinition.SupportSocket> sockets = recipe.getCeremony().supportSockets();
		List<SigilPlacement> placements = supportSigils(recipe);
		List<ActiveRiteData.SocketMarker> markers = new ArrayList<>();
		for (int i = 0; i < sockets.size() && i < placements.size(); i++) {
			SigilPlacement placement = placements.get(i);
			if (!sockets.get(i).required() || rite.isSigilAwakened(placement.progressKey())) continue;
			BlockPos surface = CardinalRiteSigilRules.surfaceAirPosition(level,
					rite.getCenterPos().offset(0, placement.y(), 0), placement.x(), placement.z());
			markers.add(new ActiveRiteData.SocketMarker(surface,
					sockets.get(i).suggestedSigil()));
		}
		return markers;
	}

	static List<SigilPlacement> supportSigils(CardinalRiteRecipe recipe) {
		if (recipe == null || recipe.getCeremony() == null) return List.of();
		Set<BlockPos> occupied = new HashSet<>();
		for (var anchor : recipe.getCeremony().anchors()) {
			occupied.add(new BlockPos(anchor.x(), 0, anchor.z()));
		}

		List<SigilPlacement> placements = new ArrayList<>();
		for (var socket : recipe.getCeremony().supportSockets()) {
			ResourceLocation id = Hemomancy.rloc(socket.suggestedSigil());
			IchorianSigilDefinition sigil = IchorianSigilRegistry.get(id);
			BlockPos requested = new BlockPos(socket.x(), 0, socket.z());
			BlockPos resolved = sigil == null ? requested
					: CardinalRiteSigilPlacementRules.resolveSupportPlacement(
							requested, sigil.nodes(), occupied);
			if (sigil != null) {
				occupied.addAll(CardinalRiteSigilPlacementRules.footprint(resolved, sigil.nodes()));
			}
			placements.add(new SigilPlacement(
					id, resolved.getX(), socket.y(), resolved.getZ(), id.toString()));
		}
		return placements;
	}

	public static ResourceLocation sigilForWave(ActiveCardinalRite rite) {
		if (rite.getCurrentWave() >= rite.getWaveDeck().size()) return null;
		String wave = rite.getWaveDeck().get(rite.getCurrentWave());
		return switch (CardinalRiteWave.of(wave)) {
			case DISCOVER -> Hemomancy.rloc(CardinalRiteWave.discoveredSigil(wave));
			case COVENANT_PRESSURE -> Hemomancy.rloc("seal");
			case RESPONSE_SIGIL -> {
				String[] ids = { "suture", "shunt", "seal", "cage", "lens" };
				yield Hemomancy.rloc(ids[Math.floorMod(rite.getCurrentWave() + rite.getDegree(), ids.length)]);
			}
			default -> null;
		};
	}

	private static int nodeAt(ServerLevel level, ActiveCardinalRite rite, SigilPlacement placement,
			IchorianSigilDefinition sigil, BlockPos target) {
		List<BlockPos> positions = new ArrayList<>(sigil.nodes().size());
		for (IchorianSigilDefinition.Node node : sigil.nodes()) {
			BlockPos base = rite.getCenterPos().offset(0, placement.y(), 0);
			positions.add(CardinalRiteSigilRules.surfaceAirPosition(
					level, base,
					placement.x() + (int) Math.round(node.x()),
					placement.z() + (int) Math.round(node.z())));
		}
		return CardinalRiteSigilRules.closestNodeIndex(positions, target, 1.4D);
	}

	public static String responseProgressKey(int wave, ResourceLocation id) {
		return CardinalRiteSigilRules.responseProgressKey(wave, id);
	}

	record SigilPlacement(ResourceLocation id, int x, int y, int z, String progressKey) {
	}

	private record ProjectionTarget(BlockPos interactionPos, Vec3 aimPoint) {
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getLevel() instanceof ServerLevel level)
				|| !(event.getEntity() instanceof ServerPlayer player)
				|| !event.getItemStack().isEmpty()) {
			return;
		}
		// Client prediction can send both hands for one click on an inert station block.
		if (event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND
				&& player.getMainHandItem().isEmpty()) return;
		CardinalRiteSavedData data = CardinalRiteSavedData.get(level);
		for (ActiveCardinalRite candidate : data.getActiveRites().values()) {
			if (CardinalRiteAllyService.tryClaimPlayerRole(level, player, candidate, event.getPos())) {
				data.setDirty();
				consume(event);
				return;
			}
		}

	}

	@SubscribeEvent
	public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
		if (!(event.getLevel() instanceof ServerLevel level)
				|| !(event.getEntity() instanceof ServerPlayer player)
				|| !event.getItemStack().isEmpty()) return;
		CardinalRiteSavedData data = CardinalRiteSavedData.get(level);
		ActiveCardinalRite rite = data.getRite(player.getUUID());
		if (rite != null && CardinalRiteAllyService.tryAssignNpc(level, player, rite, event.getTarget())) {
			data.setDirty();
			event.setCancellationResult(InteractionResult.SUCCESS);
			event.setCanceled(true);
		}
	}

	private static boolean mayParticipate(ServerPlayer player, ActiveCardinalRite rite) {
		return rite.getPlayerUUID().equals(player.getUUID()) || rite.getAllyRoles().containsKey(player.getUUID());
	}

	private static int anchorAt(ServerLevel level, ActiveCardinalRite rite, BlockPos target) {
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, rite.getRecipeId());
		if (recipe == null || recipe.getCeremony() == null) return -1;
		var anchors = recipe.getCeremony().anchors();
		List<Integer> open = java.util.stream.IntStream.range(0, anchors.size())
				.filter(rite::isAnchorOpen).boxed().toList();
		int nearest = CardinalRiteTargetGeometry.nearestAnchorIndex(
				CardinalRiteAnchorVisualRules.riteSurface(rite.getCenterPos()),
				open.stream().map(index -> anchors.get(index).offset()).toList(), target, 1.6D);
		return nearest < 0 ? -1 : open.get(nearest);
	}

	/** Deals the ordeal's waves from the sealing player's random, so a seeded player gets the same deck every time. */
	private static void prepareWaveDeck(ActiveCardinalRite rite, CardinalRiteRecipe recipe, RandomSource random) {
		rite.getWaveDeck().clear();
		rite.getWaveDeck().addAll(recipe.getCeremony().guaranteedWaves());
		List<String> pool = recipe.getCeremony().waves().isEmpty()
				? List.of(CardinalRiteWave.FALLBACK.id()) : recipe.getCeremony().waves();
		// Deal the authored pool in shuffled passes so a deck longer than its pool repeats
		// every authored ordeal before any one of them comes back.
		List<String> pass = new ArrayList<>();
		while (rite.getWaveDeck().size() < rite.getTotalWaves()) {
			if (pass.isEmpty()) {
				pass.addAll(pool);
				Util.shuffle(pass, random);
			}
			rite.getWaveDeck().add(pass.remove(0));
		}
	}

	private static void consume(PlayerInteractEvent.RightClickBlock event) {
		event.setCancellationResult(InteractionResult.SUCCESS);
		event.setCanceled(true);
	}
}
