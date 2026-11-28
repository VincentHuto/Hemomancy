package com.vincenthuto.hemomancy.common.manipulation.flammeus;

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
 * Cautery, Flammeus's school guard (blood moveset, stage 3), held as the guard slot of Cauterizing Rebuke's kit: sneak
 * and hold in the weapon grip with a Flammeus family active, or with the Living Torch out. It claims every aim, so the
 * plain block never stands in while it is known, and holds its channel wherever the aim goes. The first upkeep is paid
 * at the raise, the pulse before {@link #begin}, then one a second. What it meets and banks is {@link CauteryGuard}'s; letting go
 * throws the bank as the vent, and an upkeep that cannot be paid drops the guard and loses the heat.
 */
public final class CauteryGuardSculpting implements VerbSculpting {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/**
	 * A pulse every tick, priced only on the upkeep's ticks ({@link #bloodPerPulse(ServerPlayer, VerbTarget)}): a guard
	 * must come up on the tick it is raised, and a session's pacing would hold a quick re-raise back for up to a whole
	 * upkeep cadence otherwise. The free ticks still burn the lowest Temper band, which is the upkeep's own.
	 */
	@Override
	public int cadence() {
		return 1;
	}

	/** The upkeep spread over its cadence, for what the HUD shows a second. */
	@Override
	public double bloodPerPulse() {
		return CauteryRules.UPKEEP_ML / CauteryRules.UPKEEP_CADENCE;
	}

	/** The upkeep falls due at the raise and once a second after it; every other tick's pulse is free. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return CauteryGuard.upkeepDue(player) ? CauteryRules.UPKEEP_ML : 0.0D;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	/** The guard draws its own crust and clot on the forearm; no outpouring round the caster. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(CauteryRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		CauteryGuard.raise(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		CauteryGuard.upkept(player);
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		CauteryGuard.lower(player, released);
	}

	@Override
	public void refused(ServerPlayer player) {
		CauteryGuard.refused(player);
	}
}
