package com.vincenthuto.hemomancy.common.capability.player.harbinger.manip;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumBloodFlow;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.EnumPurityStage;
import com.vincenthuto.hemomancy.common.effect.MindBrokenRules;
import com.vincenthuto.hemomancy.common.effect.MnemonicPotionRules;
import com.vincenthuto.hemomancy.common.event.worldevent.BloodMoonEvents;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.harbinger.CheapBloodInfusionHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.QliphothPomeRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.SporiticThuribleResonanceState;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin;
import com.vincenthuto.hemomancy.common.rite.harbinger.QliphothBloomEvents;
import com.vincenthuto.hemomancy.common.rite.harbinger.SanguineDominionEvents;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class ManipulationCostLedger {
	/** Casting through a CLOTTED vein section costs 25% more blood. */
	public static final double CLOTTED_VEIN_COST_MULTIPLIER = 1.25D;

	private ManipulationCostLedger() {
	}

	public static ManipulationCostSnapshot collect(Player player, BloodManipulation manipulation) {
		return collect(player, manipulation, purityCostMultiplier(player));
	}

	/** The ledger with a preview of an R cast's Temper charge (what a cast now would meet). */
	public static ManipulationCostSnapshot collect(Player player, BloodManipulation manipulation,
			double purityCostMultiplier) {
		if (player == null || manipulation == null || manipulation == BloodManipulation.BLANK) {
			return ManipulationCostSnapshot.EMPTY;
		}
		return collect(player, manipulation, purityCostMultiplier, TemperCharge.forCast(player, manipulation, 1.0F, false));
	}

	/**
	 * The ledger for an effect whose Temper charge is already worked out ({@code null}: it charges none). The Temper
	 * line reads "tempered", "catalyst" or "dry", and only a dry charge changes the price.
	 */
	public static ManipulationCostSnapshot collect(Player player, BloodManipulation manipulation,
			double purityCostMultiplier, @Nullable TemperCharge.Charge temperCharge) {
		if (player == null || manipulation == null || manipulation == BloodManipulation.BLANK) {
			return ManipulationCostSnapshot.EMPTY;
		}

		List<ManipulationCostContribution> contributions = new ArrayList<>();
		addIfNotNeutral(contributions, "efficiency", "message.hemomancy.manipulation_cost_ledger.efficiency", Category.SKILL,
				SkillPointHelper.getEfficiencyMultiplier(player));
		addIfNotNeutral(contributions, "purity", "message.hemomancy.manipulation_cost_ledger.purity", Category.TEMPER, purityCostMultiplier,
				purityCostMultiplier <= 0.0D ? "message.hemomancy.manipulation_cost_ledger.manipulation_blocked" : "");

		ManipLevel manipLevel = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(manipulation);
		double levelCostMultiplier = manipLevel != null ? manipLevel.getCostMultiplier() : 1.0D;
		addIfNotNeutral(contributions, "manipulation_mastery", "message.hemomancy.manipulation_cost_ledger.manipulation_mastery", Category.MASTERY,
				levelCostMultiplier);

		if (matchesStrongestTemper(player, manipulation.getTend())) {
			double dynamicUse = SkillPointHelper.getDynamicUseMultiplier(player);
			if (dynamicUse > 0.0D) {
				addIfNotNeutral(contributions, "dynamic_use", "message.hemomancy.manipulation_cost_ledger.dynamic_use", Category.SKILL,
						1.0D / dynamicUse);
			}
		}

		if (player instanceof ServerPlayer serverPlayer && QliphothBloomEvents.isInQliphothBloom(serverPlayer)) {
			addIfNotNeutral(contributions, "qliphoth_bloom", "message.hemomancy.manipulation_cost_ledger.qliphoth_bloom", Category.RITE, 0.75D);
		}

		if (player instanceof ServerPlayer serverPlayer && SanguineDominionEvents.isInOwnDomain(serverPlayer)) {
			addIfNotNeutral(contributions, "sanguine_dominion", "message.hemomancy.manipulation_cost_ledger.sanguine_dominion", Category.RITE, 0.75D);
		}

		long pomeExpiry = HemoCapabilityAccess.getInitiatoryDegree(player).getPomeEmpowermentExpiry();
		if (player.level().getGameTime() < pomeExpiry) {
			addIfNotNeutral(contributions, "qliphoth_pome_empowerment", "message.hemomancy.manipulation_cost_ledger.qliphoth_pome_empowerment",
					Category.RITE,
					QliphothPomeRules.empowermentCostMultiplier(
							SkillPointHelper.getQliphothGestationLevel(player)));
		}

		if (BloodMoonEvents.grantsCastDiscount(player)) {
			addIfNotNeutral(contributions, "blood_moon", "message.hemomancy.manipulation_cost_ledger.blood_moon", Category.WORLD, 0.75D);
		}

		var degreeData = HemoCapabilityAccess.getInitiatoryDegree(player);
		int pomesConsumed = degreeData.getTotalPomesConsumed();
		boolean blockedByPomes = pomesConsumed >= 9 && !ProgressionGates.hasDegree(degreeData, 8);
		if (blockedByPomes) {
			addIfNotNeutral(contributions, "pome_corruption_block", "message.hemomancy.manipulation_cost_ledger.pome_corruption", Category.RITE,
					1.0D, "message.hemomancy.manipulation_cost_ledger.manipulation_blocked_until_apotheos");
		} else if (pomesConsumed > 0) {
			addIfNotNeutral(contributions, "pome_corruption", "message.hemomancy.manipulation_cost_ledger.pome_corruption", Category.RITE,
					1.0D + pomesConsumed * 0.12D);
		}

		addIfNotNeutral(contributions, "blood_drunkenness", "message.hemomancy.manipulation_cost_ledger.blood_drunkenness", Category.EFFECT,
				CheapBloodInfusionHelper.getManipulationCostMultiplier(player));
		addIfNotNeutral(contributions, "sporitic_thurible", "message.hemomancy.manipulation_cost_ledger.sporitic_thurible", Category.TOOL,
				SporiticThuribleResonanceState.getCostMultiplier(player, manipulation.getTend()));
		addIfNotNeutral(contributions, "mnemonic_screams", "message.hemomancy.manipulation_cost_ledger.mnemonic_screams", Category.EFFECT,
				MnemonicPotionRules.manipulationCostMultiplier(player.hasEffect(EffectInit.mnemonic_screams)));
		addIfNotNeutral(contributions, "mind_broken", "message.hemomancy.manipulation_cost_ledger.mind_broken", Category.EFFECT,
				MindBrokenRules.manipulationCostMultiplier(player.hasEffect(EffectInit.mind_broken)));
		addIfNotNeutral(contributions, "mnemonic_drowning", "message.hemomancy.manipulation_cost_ledger.mnemonic_drowning", Category.OTHER,
				MnemonicDrowningRules.cost(WhaleSin.drowning(player)));

		if (temperCharge != null) {
			addIfNotNeutral(contributions, "temper", "message.hemomancy.manipulation_cost_ledger.temper", Category.TEMPER,
					temperCharge.costMultiplier(), "message.hemomancy.manipulation_cost_ledger.temper."
							+ temperCharge.outcome().name().toLowerCase(java.util.Locale.ROOT));
		}

		boolean clotted = HemoCapabilityAccess.getVascularSystem(player).getBloodFlowBySection(manipulation.getSection()) == EnumBloodFlow.ClOTTED;
		if (clotted) {
			addIfNotNeutral(contributions, "clotted_vein", "message.hemomancy.manipulation_cost_ledger.clotted_vein", Category.OTHER,
					CLOTTED_VEIN_COST_MULTIPLIER);
		}

		return ManipulationCostRules.snapshot(manipulation.getCost(), contributions);
	}

	public static double purityCostMultiplier(Player player) {
		if (player == null) {
			return 1.0D;
		}
		var unstained = HemoCapabilityAccess.getUnstainedProgress(player);
		if (!unstained.hasBegunPurification()) {
			return 1.0D;
		}
		EnumPurityStage stage = EnumPurityStage.byPurity(unstained.getPurity());
		if (stage == EnumPurityStage.PURIFIED) {
			return 0.0D;
		}
		if (stage != EnumPurityStage.CORRUPTED) {
			return 1.0D + stage.getBloodMagicPenalty();
		}
		return 1.0D;
	}

	private static boolean matchesStrongestTemper(Player player, EnumBloodTemper manipulationTemper) {
		IBloodTemperament temper = HemoCapabilityAccess.getBloodTemperament(player);
		if (temper == null || manipulationTemper == null) {
			return false;
		}
		return temper.strongestTemper() == manipulationTemper;
	}

	private static void addIfNotNeutral(List<ManipulationCostContribution> contributions, String sourceId,
			String label, Category category, double multiplier) {
		addIfNotNeutral(contributions, sourceId, label, category, multiplier, "");
	}

	private static void addIfNotNeutral(List<ManipulationCostContribution> contributions, String sourceId,
			String label, Category category, double multiplier, String condition) {
		double safeMultiplier = Double.isFinite(multiplier) ? Math.max(0.0D, multiplier) : 1.0D;
		if (Math.abs(safeMultiplier - 1.0D) > 0.000001D || (condition != null && !condition.isEmpty())) {
			contributions.add(ManipulationCostContribution.multiplier(sourceId, label, category,
					safeMultiplier, condition));
		}
	}
}
