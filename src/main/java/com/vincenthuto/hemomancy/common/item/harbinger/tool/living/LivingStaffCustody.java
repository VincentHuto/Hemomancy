package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow;
import net.minecraft.server.level.ServerPlayer;

/**
 * Where a player's Living Staff is when it is not with them: planted in a rite's Focus, or seated in a Staff Cradle.
 * While it is away the Staff cannot be conjured or reshaped, so the player has no moveset and no second Staff.
 */
public final class LivingStaffCustody {
	private LivingStaffCustody() {
	}

	/** Whether the Staff is planted in a rite or seated in a Cradle. */
	public static boolean away(ServerPlayer player) {
		return player != null && (CardinalRiteStaffEscrow.isPlanted(player) || seated(player));
	}

	/** Whether the player's Staff is seated in the Staff Cradle whose menu they have open. */
	public static boolean seated(ServerPlayer player) {
		return player != null && player.containerMenu instanceof StaffCradleMenu menu && menu.seatsStaffOf(player);
	}
}
