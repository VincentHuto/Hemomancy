package com.vincenthuto.hemomancy.common.rite.harbinger;

import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierMount;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.HarbingerPathPermissions;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.MarionetteCrossbarItem;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteEventKind;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStationMatcher;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinitions;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonFactory;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.CardinalFocusBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** Owns manifestation and combat tracking for Cardinal Rite puppeteer ordeals. */
public final class PuppeteerTrialRiteController {
	private static final BloodAccounting.Source TRIAL = BloodAccounting.Source.of("puppeteer_trial", Category.RITE, false);
	private PuppeteerTrialRiteController() {
	}

	public static PuppeteerTrialRiteRules.MediumStatus mediumStatus(ServerPlayer caster, ItemStack crossbar) {
		UUID owner = MarionetteCrossbarItem.getBoundOwner(crossbar);
		UUID crossbarId = MarionetteCrossbarItem.getCrossbarId(crossbar);
		if (!(crossbar.getItem() instanceof MarionetteCrossbarItem) || crossbarId == null) {
			owner = null;
		}
		boolean activeBodies = crossbarId != null
				&& !MarionetteCrossbarItem.activeSummonsForCrossbar(caster, crossbarId, null).isEmpty();
		return PuppeteerTrialRiteRules.mediumStatus(owner, caster.getUUID(), activeBodies);
	}

	public static boolean canBegin(ServerPlayer caster, ItemStack crossbar, String summonName, double bloodCost,
			boolean notify) {
		boolean unresolved = HarbingerPathPermissions.isChoiceUnresolved(
						HemoCapabilityAccess.getInitiatoryDegree(caster).getTotalPomesConsumed(), HemoCapabilityAccess.getInitiatoryDegree(caster).getArchonPath());
		if (unresolved) {
			if (notify) caster.displayClientMessage(
					Component.translatable("message.hemomancy.puppeteer_trial_rite_controller.the_void_has_claimed_your_will").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
			return false;
		}
		PuppeteerTrialRiteRules.MediumStatus status = mediumStatus(caster, crossbar);
		if (status != PuppeteerTrialRiteRules.MediumStatus.READY) {
			if (notify) caster.displayClientMessage(Component.translatable(switch (status) {
				case UNATTUNED -> "hemomancy.summon.crossbar.unattuned";
				case FOREIGN -> "hemomancy.summon.crossbar.foreign";
				case ACTIVE_BODIES -> "hemomancy.summon.trial.crossbar_active";
				case READY -> "hemomancy.summon.trial.failed";
			}), true);
			return false;
		}
		boolean known = HemoCapabilityAccess.getKnownSummons(caster).getKnownSummonNames().contains(summonName);
		if (known) {
			if (notify) caster.displayClientMessage(Component.translatable("hemomancy.summon.trial.already_known"), true);
			return false;
		}
		// D-31 widened (2026-11-25): a professor holds no ordeal for a player the troupe turns away, whatever key they
		// carry from before; the professor's own line says so.
		var ordealOf = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealProfessor.forSummon(summonName);
		if (ordealOf.isPresent() && !com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.serves(caster,
				ordealOf.get().role(), com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.Service.ORDEAL)) {
			if (notify) caster.displayClientMessage(Component.translatable(
					com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.rejectionKey(ordealOf.get().role())), false);
			return false;
		}
		if (!com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.mayBeginOrdeal(summonName,
				HemoCapabilityAccess.getPlayerDegreeNumber(caster),
				com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusApprenticeshipProgress.instructionSatisfied(caster, summonName), known)) {
			if (notify) caster.displayClientMessage(Component.translatable("hemomancy.circus.school.instruction_required"), true);
			return false;
		}
		// An ordeal on a professor's stage has no open-world fallback: it refuses when no stage can be used.
		if (com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealProfessor.forSummon(summonName).isPresent()) {
			Component refusal = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(caster);
			if (refusal != null) {
				if (notify) caster.displayClientMessage(refusal, true);
				return false;
			}
		}
		boolean enoughBlood = HemoCapabilityAccess.getBloodVolume(caster).getBloodVolume() >= bloodCost;
		if (!enoughBlood && notify) {
			caster.displayClientMessage(Component.translatable("hemomancy.summon.trial.no_blood"), true);
		}
		return enoughBlood;
	}

	public static void tick(ServerLevel level, ServerPlayer caster, ActiveCardinalRite rite,
			CardinalRiteRecipe recipe) {
		if (!rite.puppeteerTrial().isManifested()) {
			manifest(level, caster, rite, recipe);
			return;
		}
		Entity tracked = rite.puppeteerTrial().entityId() == null
				? null : level.getEntity(rite.puppeteerTrial().entityId());
		if (!(tracked instanceof Mob puppet) || !puppet.isAlive()) {
			if (!rite.puppeteerTrial().isDefeated()
					&& PuppeteerTrialRiteRules.missingEntityExpired(rite.puppeteerTrial().incrementMissingTicks())) {
				rite.markCollapsed();
			}
			return;
		}
		rite.puppeteerTrial().resetMissingTicks();
		rite.puppeteerTrial().updateHealth(puppet.getHealth(), puppet.getMaxHealth());
		if (puppet.getTarget() != caster) puppet.setTarget(caster);
		double radius = CardinalRiteBoundaryLeashRules.ritualRadius(rite.getRiteSize());
		if (puppet.distanceToSqr(rite.getCenterPos().getX() + 0.5, puppet.getY(),
				rite.getCenterPos().getZ() + 0.5) > radius * radius) {
			puppet.teleportTo(rite.getCenterPos().getX() + 0.5, rite.getCenterPos().getY() + 1.0,
					rite.getCenterPos().getZ() + 0.5);
		}
	}

	private static void manifest(ServerLevel level, ServerPlayer caster, ActiveCardinalRite rite,
			CardinalRiteRecipe recipe) {
		CardinalRiteStationMatcher.StationMatch station = CardinalRiteStationMatcher.findCaptured(level,
				rite.getCenterPos(), recipe, rite.getMatchedFloorId(), rite.getFloorForwards(), rite.getFloorUp())
				.orElse(null);
		ItemStack crossbar = level.getBlockEntity(rite.getCenterPos()) instanceof CardinalFocusBlockEntity focus
				? focus.getMediumForMatching() : ItemStack.EMPTY;
		String summonName = recipe.getPuppeteerTrial().summonName();
		if (station == null || !canBegin(caster, crossbar, summonName, recipe.getBloodCost(), true)) {
			rite.markCollapsed();
			return;
		}
		UUID crossbarId = MarionetteCrossbarItem.getCrossbarId(crossbar);
		var definition = PuppeteerSummonDefinitions.byName(summonName).orElse(null);
		var professor = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealProfessor.forSummon(summonName);
		// A professor's ordeal: the puppet manifests on their stage in the Chamber and the caster is drawn after it.
		var created = professor.isPresent()
				? com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.begin(caster, level, rite, professor.get(),
						(chamber, at) -> PuppeteerSummonFactory.createTrial(definition, chamber, caster, at)
								.filter(chamber::addFreshEntity))
				: PuppeteerSummonFactory.createTrial(definition, level, caster, rite.getCenterPos());
		if (created.isEmpty() || (professor.isEmpty() && !level.addFreshEntity(created.get()))) {
			created.ifPresent(Entity::discard);
			caster.displayClientMessage(Component.translatable("hemomancy.summon.trial.failed"), false);
			rite.markCollapsed();
			return;
		}
		if (professor.isEmpty()) com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppetStrings.descend(created.get());
		net.minecraft.world.phys.Vec3 manifestation = net.minecraft.world.phys.Vec3.atCenterOf(rite.getCenterPos())
				.add(0.0D, 1.5D, 0.0D);
		int drawn = 0;
		for (CardinalRiteStationMatcher.BrazierMatch offering : station.braziers()) {
			if (offering.consumeOnSuccess()
					&& level.getBlockEntity(offering.pos()) instanceof IronBrazierBlockEntity brazier) {
				ItemStack consumed = brazier.consumeForRite(false);
				if (!consumed.isEmpty()) {
					// The floor draws each offering into the manifesting puppet, as in any rite's procession.
					CardinalRiteBeats.send(level, rite, CardinalRiteEventKind.OFFERING_DRAWN, drawn++, "",
							List.of(BrazierMount.bowl(level.getBlockState(offering.pos()), offering.pos(), 0.75D),
									manifestation), consumed);
				}
			}
			net.minecraft.world.phys.Vec3 bowl = BrazierMount.bowl(level.getBlockState(offering.pos()), offering.pos(), 0.5D);
			level.sendParticles(com.vincenthuto.hemomancy.common.particle.HemoParticleData.bloodCell(
					new com.vincenthuto.hutoslib.client.particle.util.ParticleColor(170, 8, 20)),
					bowl.x, bowl.y, bowl.z, 12, 0.08, 0.2, 0.08, 0.02);
		}
		BloodAccounting.pay(caster, recipe.getBloodCost(), TRIAL);
		Mob puppet = created.get();
		rite.beginPuppeteerTrial(summonName, puppet.getUUID(), crossbarId);
		rite.addRiteThreat(puppet.getUUID());
		caster.displayClientMessage(Component.translatable("hemomancy.summon.trial.started",
				puppet.getDisplayName()), false);
	}
}
