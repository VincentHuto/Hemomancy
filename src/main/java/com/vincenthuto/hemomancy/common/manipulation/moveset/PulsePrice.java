package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.OptionalDouble;
import java.util.Set;

/**
 * A price paid as one pulse of its owner on the Sculpting pulse path (blood moveset, stage 3): the owner's gates, cost
 * ledger and Temper band (read at {@code cadence}), credited uses as asked, and nothing else done, the move that asked
 * having acted itself. For a gesture, a landed parry, a met hit, a slip, a quick release: any moment that costs blood
 * once rather than each pulse of a hold. Temper never refuses: a dry pulse is paid dearer and returns a work share under
 * 1, which the caller lands softer by.
 */
public final class PulsePrice implements VerbSculpting {
	private final double price;
	private final int cadence;
	private double workScale = 1.0D;

	private PulsePrice(double price, int cadence) {
		this.price = Math.max(0.0D, price);
		this.cadence = Math.max(1, cadence);
	}

	/**
	 * Pays {@code price} as one pulse of {@code owner}, its Temper band read at {@code cadence}, crediting
	 * {@code creditedUses} ordinary uses. The work share the payment bought (1 at full), or empty when a gate refused it
	 * or the blood was short (and said why).
	 */
	public static OptionalDouble pay(ServerPlayer player, BloodManipulation owner, double price, int cadence, int creditedUses) {
		if (player == null || owner == null) return OptionalDouble.empty();
		PulsePrice pulse = new PulsePrice(price, cadence);
		boolean paid = owner.tryPerformVerbPulse(player, pulse, new VerbTarget.Air(player.getEyePosition()),
				new SculptingPulse(Verb.PROJECT, 0.0D, 1.0D, 0), Math.max(0, creditedUses), null).isPresent();
		return paid ? OptionalDouble.of(pulse.workScale) : OptionalDouble.empty();
	}

	/** {@link #pay(ServerPlayer, BloodManipulation, double, int, int)} at the default cadence. */
	public static OptionalDouble pay(ServerPlayer player, BloodManipulation owner, double price, int creditedUses) {
		return pay(player, owner, price, DEFAULT_CADENCE, creditedUses);
	}

	@Override
	public Set<VerbTargetKind> wants() {
		return Set.of(VerbTargetKind.AIR);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return cadence;
	}

	@Override
	public double bloodPerPulse() {
		return price;
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		workScale = pulse.workScale();
	}
}
