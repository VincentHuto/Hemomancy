package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.manipulation.moveset.HeldReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * The slip, Tenebris's school guard (blood moveset, stage 3), held as the guard slot of Void Shroud's kit: sneak and hold
 * in the weapon grip with a Tenebris family active, or with the claws out. It claims only while the caster's feet are in
 * shade and the slip is drawn ({@link VeilSlip#holds}), and does not hold its channel: a tick it claims nothing (light, or
 * a slip spent) the plain block stands in for the same hold, and the next tick it claims lowers it again. What a blow
 * meets is {@link VeilSlip}'s. The upkeep falls due at the raise and every half second; an upkeep that cannot be paid
 * drops the guard.
 */
public final class VeilSlipSculpting implements VerbSculpting, HeldReadiness {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	/** Whatever is aimed at: shade at the feet and a drawn slip decide, read the same on both sides. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return VeilSlip.holds(player);
	}

	/**
	 * Out of shade the slip needs shade; spent, it is re-forming for the rest of its recharge. Either way the plain block
	 * stands in, and the HUD's guard cell dims with the reason. The same reading as {@link #claims}.
	 */
	@Override
	public MoveReadiness readiness(Player player, boolean claimsAim) {
		if (!TenebrisShade.dark(player.level(), player.blockPosition())) return MoveReadiness.not(VeilSlip.NEEDS_SHADE);
		return MoveReadiness.cooling("re_forming", VeilSlip.reformsIn(player), VeilSlipRules.RECHARGE_TICKS);
	}

	/**
	 * A pulse every tick, priced only on the upkeep's ticks ({@link #bloodPerPulse(ServerPlayer, VerbTarget)}): a slip
	 * claimed again after a lapse must be up on that tick, and a session's pacing would hold it back otherwise.
	 */
	@Override
	public int cadence() {
		return 1;
	}

	/** The upkeep spread over its cadence, for what the HUD shows a second. */
	@Override
	public double bloodPerPulse() {
		return VeilSlipRules.UPKEEP_ML / VeilSlipRules.UPKEEP_CADENCE;
	}

	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return VeilSlip.upkeepDue(player) ? VeilSlipRules.UPKEEP_ML : 0.0D;
	}

	/** The sheath draws itself on the body; no outpouring round the caster. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(VeilSlipRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		VeilSlip.raised(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		VeilSlip.upkept(player);
	}

	@Override
	public void refused(ServerPlayer player) {
		VeilSlip.refused(player);
	}
}
