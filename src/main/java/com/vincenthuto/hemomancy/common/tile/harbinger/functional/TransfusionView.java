package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the Transfusion Chair's screen is told: the menu's data slots, worked out on the server for one viewer each
 * time the menu broadcasts, as {@code VesselView} is. A menu sends each slot as a short, so the budget is in ten
 * thousandths of the day's allowance and the fresh blood in tenths of a millilitre (at most 5,000). The client works
 * out the preview itself from its synced alignment with the same pure rules.
 */
public final class TransfusionView implements ContainerData {
	/** The viewer's share of the day's allowance left, in ten thousandths. */
	public static final int BUDGET_X10000 = 0;
	/** The fresh blood in what hangs on the hook, in tenths of a millilitre. */
	public static final int FRESH_ML_X10 = 1;
	/** Why the chair would refuse this viewer now, as a {@link TransfusionRules.Refusal} ordinal. */
	public static final int REFUSAL = 2;
	public static final int FLAGS = 3;
	public static final int COUNT = 4;

	public static final int DRIPPING = 1;
	public static final int CANNULA = 1 << 1;
	public static final int DONOR = 1 << 2;

	private final TransfusionChairBlockEntity chair;
	private final ServerPlayer viewer;

	public TransfusionView(TransfusionChairBlockEntity chair, ServerPlayer viewer) {
		this.chair = chair;
		this.viewer = viewer;
	}

	@Override
	public int get(int slot) {
		Level level = chair.getLevel();
		if (level == null) return 0;
		long now = level.getGameTime();
		return switch (slot) {
			case BUDGET_X10000 -> Math.round(HemoCapabilityAccess.getBloodTemperament(viewer).transfusionShare(now) * 10_000.0F);
			case FRESH_ML_X10 -> (int) Math.round(Math.min(Short.MAX_VALUE, freshMl(now) * 10.0D));
			case REFUSAL -> TransfusionService.check(viewer, !chair.cannula().isEmpty(), kind(), freshMl(now)).ordinal();
			case FLAGS -> flags();
			default -> 0;
		};
	}

	private int flags() {
		int flags = 0;
		if (chair.dripping()) flags |= DRIPPING;
		if (!chair.cannula().isEmpty()) flags |= CANNULA;
		if (kind() != null) flags |= DONOR;
		return flags;
	}

	private ResourceLocation kind() {
		ItemStack donor = chair.donor();
		return donor.getItem() instanceof TransfusionDonor bag ? bag.kind(donor) : null;
	}

	private double freshMl(long now) {
		ItemStack donor = chair.donor();
		return donor.getItem() instanceof TransfusionDonor bag ? bag.freshMl(donor, now) : 0.0D;
	}

	@Override
	public void set(int slot, int value) {
		// Worked out from the chair each broadcast; nothing to store.
	}

	@Override
	public int getCount() {
		return COUNT;
	}
}
