package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.mission.cicatrix_anchorite.VeinMasonAssignments;
import net.minecraft.server.level.ServerPlayer;

public record AnchoriteProgressSnapshot(int degree, boolean activeBlood, boolean purifying, boolean clarity,
        boolean firstLesson, boolean firstScarLearned, boolean firstEffigyPattern, boolean firstEffigyLoadout,
        boolean d4Reward, boolean d5Varicose, boolean d5Diagnosed, boolean d5Treated, boolean fortified,
        boolean d5Ready, boolean d5Reward, boolean d6Referral, boolean d6Counsel, boolean d6FirstRoute,
        boolean d6Loadout, boolean d6SecondRoute, boolean d6Ready, boolean d6Reward, int replacementTier,
        boolean spikeReplacement) {
    public static AnchoriteProgressSnapshot from(ServerPlayer player) {
        return new AnchoriteProgressSnapshot(HemoCapabilityAccess.getPlayerDegreeNumber(player),
                HemoCapabilityAccess.getBloodVolume(player).isActive(),
                HemoCapabilityAccess.getUnstainedProgress(player).hasBegunPurification(),
                HemoCapabilityAccess.getUnstainedProgress(player).hasClarityUnlocked(),
                HarbingerAdvancementGranter.isVeinMasonFirstLesson(player),
                HarbingerAdvancementGranter.isVeinMasonFirstScarLearned(player),
                HarbingerAdvancementGranter.isVeinMasonFirstEffigyPattern(player),
                HarbingerAdvancementGranter.isVeinMasonFirstEffigyLoadout(player),
                HarbingerAdvancementGranter.isVeinMasonRewardClaimed(player),
                has(player, VeinMasonAssignments.D5_VARICOSE), has(player, VeinMasonAssignments.D5_DIAGNOSED),
                has(player, VeinMasonAssignments.D5_TREATED),
                HemoCapabilityAccess.getInitiatoryDegree(player).hasHematicFortification(),
                has(player, VeinMasonAssignments.D5_READY), has(player, VeinMasonAssignments.D5_REWARD),
                has(player, VeinMasonAssignments.D6_REFERRAL), has(player, VeinMasonAssignments.D6_COUNSEL),
                has(player, VeinMasonAssignments.D6_FIRST_ROUTE), has(player, VeinMasonAssignments.D6_LOADOUT),
                has(player, VeinMasonAssignments.D6_SECOND_ROUTE), has(player, VeinMasonAssignments.D6_READY),
                has(player, VeinMasonAssignments.D6_REWARD), replacementTier(player),
                VeinMasonScarLesson.needsSpike(player));
    }

	private static int replacementTier(ServerPlayer player) {
		if (has(player, VeinMasonAssignments.D6_REWARD) && VeinMasonScarLesson.needsReplacement(player,
				VeinMasonScarLesson.issued(player, VeinMasonScarLesson.Slot.D6))) return 3;
		if (has(player, VeinMasonAssignments.D5_REWARD) && VeinMasonScarLesson.needsReplacement(player,
				VeinMasonScarLesson.issued(player, VeinMasonScarLesson.Slot.D5))) return 2;
		if (HarbingerAdvancementGranter.isVeinMasonRewardClaimed(player) && VeinMasonScarLesson.needsReplacement(player,
				VeinMasonScarLesson.issued(player, VeinMasonScarLesson.Slot.CONTINUATION))) return 1;
		if (HarbingerAdvancementGranter.isVeinMasonFirstLesson(player) && VeinMasonScarLesson.needsReplacement(player,
				VeinMasonScarLesson.issued(player, VeinMasonScarLesson.Slot.FIRST))) return 1;
		return 0;
	}

    private static boolean has(ServerPlayer player, net.minecraft.resources.ResourceLocation id) {
        return HarbingerAdvancementGranter.hasAdvancement(player, id);
    }
}
