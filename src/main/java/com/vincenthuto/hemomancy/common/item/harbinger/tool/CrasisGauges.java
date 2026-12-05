package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/** Whether a player wears the Crasis Gauge, and on which arm: always the off hand's, never the weapon arm. */
public final class CrasisGauges {
	private CrasisGauges() {
	}

	public static boolean worn(Player player) {
		return HemoCapabilityAccess.getEquipment(player).getStackInSlot(HarbingerEquipmentMenu.GAUGE_SLOT_INDEX)
				.getItem() instanceof CrasisGaugeItem;
	}

	/** The arm the gauge is strapped to: the off hand's. */
	public static HumanoidArm arm(Player player) {
		return player.getMainArm().getOpposite();
	}
}
