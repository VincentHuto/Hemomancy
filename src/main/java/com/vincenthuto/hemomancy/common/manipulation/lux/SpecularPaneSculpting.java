package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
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
 * The Specular Pane, Lux's school guard (blood moveset, stage 3), held as the guard slot of the pane's own kit: sneak and
 * hold in the weapon grip with a Lux family active, or with the Living Spear out. It claims every aim, so the plain
 * block never stands in while it is known, and holds its channel wherever the aim goes. The first upkeep is paid at the
 * raise, the pulse before {@link #begin}, then one every {@link SpecularPaneRules#UPKEEP_CADENCE} ticks. What it catches,
 * returns and meets is {@link SpecularPaneGuard}'s; an upkeep that cannot be paid drops it, and it cannot be raised again
 * for a moment.
 */
public final class SpecularPaneSculpting implements VerbSculpting {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/** Refused for a moment after the pane ran dry: nothing is paid, and the hold drops again. */
	@Override
	public boolean admits(ServerPlayer player, VerbTarget target) {
		return !SpecularPaneGuard.lockedOut(player);
	}

	/**
	 * A pulse every tick, priced only on the upkeep's ticks ({@link #bloodPerPulse(ServerPlayer, VerbTarget)}): a guard
	 * must come up on the tick it is raised, and the early catch runs each held tick.
	 */
	@Override
	public int cadence() {
		return 1;
	}

	/** The upkeep spread over its cadence, for what the HUD shows a second. */
	@Override
	public double bloodPerPulse() {
		return SpecularPaneRules.UPKEEP_ML / SpecularPaneRules.UPKEEP_CADENCE;
	}

	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return SpecularPaneGuard.upkeepDue(player) ? SpecularPaneRules.UPKEEP_ML : 0.0D;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	/** The pane draws its own membrane and veins on the forearm; no outpouring round the caster. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, SpecularPaneRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		SpecularPaneGuard.raise(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		SpecularPaneGuard.upkept(player);
	}

	/** Each held tick: the pane turns with the look and returns whatever will cross it next tick. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		SpecularPaneGuard.hold(player);
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		SpecularPaneGuard.lower(player);
	}

	@Override
	public void refused(ServerPlayer player) {
		SpecularPaneGuard.refused(player);
	}
}
