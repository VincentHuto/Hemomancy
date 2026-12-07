package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the waking engine teaches when spilled blood wakes for its spiller: the first time, Along the Red
 * ({@link HarbingerAdvancementGranter#ADV_STAIN_RUN}, which opens the ground-blood page); and the first time each
 * school's blood wakes, that school's ladder page ({@link LiberKnowledgeHelper#unlockForWake}).
 */
public final class SympathyFirsts {
	private SympathyFirsts() {
	}

	/** {@code spiller}'s spilled blood woke as {@code as}: the first time, they earn Along the Red and read its ladder. */
	public static void woke(ServerPlayer spiller, EnumBloodTemper as) {
		HarbingerAdvancementGranter.grantIfNotDone(spiller, HarbingerAdvancementGranter.ADV_STAIN_RUN);
		LiberKnowledgeHelper.unlockForWake(spiller, as);
	}
}
