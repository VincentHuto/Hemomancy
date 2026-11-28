package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The Dead Pledge's readout on its guard cell (blood moveset, stage 3), from the owner's mirror of the last sync: what
 * is pledged rises pale from the bottom, what is owed hangs dark from the top and drains as it falls due, both against
 * the one cap; the panel's line reads "Pledged" or "Owed, falling due". Two fills, never one summed word.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class DeadPledgeReadout implements MovesetReadouts.Readout {
	private static final String OWNER = "dead_pledge";
	private static final String PLEDGED = "hemomancy.manipulation.dead_pledge.readout.pledged";
	private static final String OWED = "hemomancy.manipulation.dead_pledge.readout.owed";

	@SubscribeEvent
	public static void register(FMLClientSetupEvent event) {
		MovesetReadouts.register(OWNER, new DeadPledgeReadout());
	}

	@Override
	public float rising(Player player) {
		return DeadPledgeTally.mirroredPledged() / DeadPledgeRules.CAP;
	}

	@Override
	public float draining(Player player) {
		return DeadPledgeTally.mirroredOwed() / DeadPledgeRules.CAP;
	}

	/** What is owed while anything is; else what is pledged while the pledge is open or holds anything. */
	@Override
	@Nullable
	public Component line(Player player) {
		float owed = DeadPledgeTally.mirroredOwed(), pledged = DeadPledgeTally.mirroredPledged();
		if (owed > 1.0E-3F) return Component.translatable(OWED, points(owed));
		if (pledged > 1.0E-3F || player != null && DeadPledgeTally.isOpen(player)) return Component.translatable(PLEDGED, points(pledged));
		return null;
	}

	/** Points to a tenth, without a trailing ".0". */
	private static String points(float points) {
		float tenths = Math.round(points * 10.0F) / 10.0F;
		return tenths == Math.rint(tenths) ? Integer.toString(Math.round(tenths)) : String.format(Locale.ROOT, "%.1f", tenths);
	}
}
