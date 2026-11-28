package com.vincenthuto.hemomancy.gametest.playthrough;

import com.vincenthuto.hemomancy.common.block.harbinger.functional.WarpChairStructureRules;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import net.minecraft.core.BlockPos;

/** The player's own way through the Chamber of Will, which the test grid loads. */
final class PlaythroughChamber {
	/** Player ticks the paired chair's sleep may take before the test gives up (the chair holds 40). */
	private static final int EXIT_TICKS = 200;

	private PlaythroughChamber() {
	}

	static boolean inChamber(PlaythroughPlayer p) {
		return p.player().level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL);
	}

	/** The paired Somnolent Seat beside the arbor of {@code p}'s own room. */
	static BlockPos pairedChair(PlaythroughPlayer p) {
		ChamberOfWillManager manager = ChamberOfWillManager.get(p.player().getServer());
		return WarpChairStructureRules.pairedChairPos(manager.cellPos(manager.idFor(p.uuid())));
	}

	/**
	 * The paired exit a client drives: an empty-handed use of the room's paired chair, then the player's own ticks
	 * through the chair's sleep until the visit ends and they are home. Adds its steps to {@code clock}.
	 */
	static void pairedExit(PlaythroughClock clock, PlaythroughPlayer p) {
		clock.then(() -> {
			p.helper().assertTrue(inChamber(p) && ChamberVisitService.isActive(p.player()), "the player is on a Chamber visit");
			PlaythroughRites.emptyHand(p);
			Outcome sat = p.useOn(pairedChair(p));
			PlaythroughLog.note(p.helper(), "the paired chair: " + sat.describe());
		}).step(new PlaythroughClock.Step() {
			@Override
			public boolean tick(int ticks) {
				if (!ChamberVisitService.isActive(p.player())) return true;
				if (ticks >= EXIT_TICKS) p.helper().fail("the paired chair did not end the visit in " + EXIT_TICKS + " ticks");
				p.tickOnce();
				return !ChamberVisitService.isActive(p.player());
			}

			@Override
			public String label() {
				return "the paired chair's sleep";
			}
		}).then(() -> {
			p.helper().assertTrue(!inChamber(p), "the paired exit brings the player home");
		});
	}
}
