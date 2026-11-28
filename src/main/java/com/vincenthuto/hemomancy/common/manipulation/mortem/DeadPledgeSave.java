package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a Dead Pledge leaves owed across a logout (blood moveset, stage 3): everything pledged and owed is saved as owed
 * on the player's {@code hemomancy:dead_pledge_owed} attachment when the player leaves, and taken back (and cleared)
 * when they return, so relogging is no way out of what falls due and nothing lands on a closing connection. The pledge
 * itself is session state ({@link DeadPledgeTally}); this is its one durable field (BM-89: an attachment, not
 * PlayerPersisted).
 */
public final class DeadPledgeSave {
	private DeadPledgeSave() {
	}

	/** Saves {@code owed} for the player's return; nothing (and the field cleared) when nothing is owed. */
	public static void save(ServerPlayer player, float owed) {
		HemoCapabilityAccess.setDeadPledgeOwed(player, owed);
	}

	/** What was saved as owed at the player's last logout, cleared as it is read; 0 with nothing saved. */
	public static float take(ServerPlayer player) {
		float owed = HemoCapabilityAccess.getDeadPledgeOwed(player);
		HemoCapabilityAccess.setDeadPledgeOwed(player, 0.0F);
		return Math.max(0.0F, Math.min(DeadPledgeRules.CAP, owed));
	}
}
