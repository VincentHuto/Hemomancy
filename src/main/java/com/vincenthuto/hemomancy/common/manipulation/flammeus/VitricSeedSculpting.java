package com.vincenthuto.hemomancy.common.manipulation.flammeus;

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
 * The vitric seed, Vitric Combustion's held heavy (blood moveset, stage 3): the blood forms a bead of glass at the aim,
 * it rides the aim and swells with each pulse while the hold lasts, and letting go blows it. The attack button anneals
 * it: the seed is left where it is on a fuse and the hold ends unblown. A pulse that cannot be paid lets it gutter out
 * unblown. It claims every aim and holds its channel wherever the aim goes; the seed and its blast are
 * {@link VitricSeeds}'.
 */
public final class VitricSeedSculpting implements VerbSculpting {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return VitricSeedRules.PULSE_TICKS;
	}

	@Override
	public double bloodPerPulse() {
		return VitricSeedRules.BLOOD_PER_PULSE;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, VitricSeedRules.PACE);
	}

	/** A new seed waits out the gap after the last blast; a seed already held is never refused here. */
	@Override
	public boolean admits(ServerPlayer player, VerbTarget target) {
		return VitricSeeds.holding(player) || VitricSeeds.ready(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		VitricSeeds.form(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		VitricSeeds.swell(player, pulse.workScale());
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		VitricSeeds.follow(player);
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		VitricSeeds.let(player, released);
	}

	@Override
	public void refused(ServerPlayer player) {
		VitricSeeds.guttered(player);
	}

	@Override
	public boolean accent(ServerPlayer player) {
		return VitricSeeds.anneal(player);
	}
}
