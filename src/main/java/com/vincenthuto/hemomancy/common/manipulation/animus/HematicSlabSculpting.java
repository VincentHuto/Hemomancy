package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.HeldReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * The Hematic Slab, Animus's school guard (blood moveset, stage 3). The sneaking hold aimed at the top of a sturdy block
 * within reach raises a slab of blood there ({@link HematicSlabEntity}); aimed at a creature, a wall or the air it claims
 * nothing, so the plain block and the Riposte answer the same hold (BM-2). Once raised the slab holds the channel: it
 * walks with the aim along the floor, waits while the aim is off the ground, soaks what strikes it ({@link HematicSlabs})
 * and topples on what stands before it when the guard is let go or held too long. An unpaid upkeep pulse ends the hold
 * and the slab falls. The plain block and the Riposte do not run while the slab stands.
 */
public final class HematicSlabSculpting implements VerbSculpting, HeldReadiness {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.BLOCK, VerbTargetKind.CREATURE, VerbTargetKind.AIR);
	}

	/**
	 * A floor's top face in reach raises the slab; nothing else claims, unless the caster's own slab already stands, when
	 * every aim does (both sides read the slab: the server from its session, a client from the synced entity).
	 */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		if (HematicSlabs.standing(player).isPresent()) return true;
		if (ManipulationInit.hematic_slab.get().isOnCooldown(player)) return false;
		return target instanceof VerbTarget.Block block && floor(player, block).isPresent();
	}

	/**
	 * The owner's decision, 2026-11-27: a slab standing answers; otherwise Hematic Slab's rest, then a floor aimed in reach
	 * ("no floor in reach" when the aim finds none, when the plain block stands in). The same reading as {@link #claims}.
	 */
	@Override
	public MoveReadiness readiness(Player player, boolean claimsAim) {
		if (HematicSlabs.standing(player).isPresent()) return MoveReadiness.READY;
		BloodManipulation owner = ManipulationInit.hematic_slab.get();
		return MoveReadiness.first(MoveReadiness.cooling(owner.getRemainingCooldownTicks(player), owner.getCooldownTicks()),
				MoveReadiness.unless(claimsAim, NO_FLOOR));
	}

	/** The HUD's reason while the aim finds no floor the slab may rise on. */
	public static final String NO_FLOOR = "no_floor";

	@Override
	public int cadence() {
		return HematicSlabRules.CADENCE;
	}

	@Override
	public double bloodPerPulse() {
		return HematicSlabRules.RAISE_PRICE;
	}

	/** The raise on the first pulse, the upkeep after it. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return HematicSlabRules.pulsePrice(HematicSlabs.standing(player).isPresent());
	}

	@Override
	public double reachScale() {
		return HematicSlabRules.REACH_SCALE;
	}

	/**
	 * The raise is the guard's opening (BM-86): it comes up on the tick it is asked for, not after another Sculpting's
	 * cadence, while no slab of the caster's stands. A re-raise is held back by the entry's own cooldown from the fall.
	 */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return HematicSlabs.standing(player).isEmpty();
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean presentsCast() {
		// The slab and its feeding stream are the presentation.
		return false;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, HematicSlabRules.PACE);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		if (HematicSlabs.standing(player).isPresent() || !(target instanceof VerbTarget.Block block)) return;
		floor(player, block).ifPresent(foot -> HematicSlabs.raise(player, foot));
	}

	/** Each held tick: the slab walks toward the floor the aim finds, or waits; held to its cap, it falls by itself. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Optional<HematicSlabEntity> standing = HematicSlabs.standing(player);
		if (standing.isEmpty()) return;
		if (HematicSlabRules.fallsByItself(HematicSlabs.held(player))) {
			HematicSlabs.fall(player);
			return;
		}
		if (!(aimed instanceof VerbTarget.Block block) || block.hit().getDirection() != Direction.UP) return;
		HematicSlabEntity slab = standing.get();
		Vec3 wanted = HematicSlabRules.stand(player.position(), block.point());
		Vec3 next = HematicSlabRules.follow(slab.position(), wanted);
		floorNear(player.level(), next, slab.getY()).ifPresent(y -> slab.moveFoot(new Vec3(next.x, y, next.z),
				player.position()));
	}

	/** Let go, the slab falls; the caster's death drops it with no fall. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		if (!player.isAlive()) HematicSlabs.drop(player);
		else HematicSlabs.fall(player);
	}

	/**
	 * Where the slab's foot stands for an aimed floor: the top of a sturdy block, its hit no further out than
	 * {@link HematicSlabRules#MAX_DISTANCE} flat and pushed out to {@link HematicSlabRules#MIN_DISTANCE}. Empty when the
	 * aim is not such a floor. Safe on both sides.
	 */
	static Optional<Vec3> floor(Player player, VerbTarget.Block block) {
		BlockPos pos = block.pos();
		Level level = player.level();
		Vec3 hit = block.point();
		double flat = Math.hypot(hit.x - player.getX(), hit.z - player.getZ());
		boolean top = block.hit().getDirection() == Direction.UP;
		if (!HematicSlabRules.claims(top, block.state().isFaceSturdy(level, pos, Direction.UP), flat)) return Optional.empty();
		Vec3 foot = HematicSlabRules.stand(player.position(), new Vec3(hit.x, pos.getY() + 1.0D, hit.z));
		if (flat >= HematicSlabRules.MIN_DISTANCE) return Optional.of(foot);
		// Pushed out from a floor too close: it must stand on a floor there too.
		return floorNear(level, foot, pos.getY() + 1.0D).map(y -> new Vec3(foot.x, y, foot.z));
	}

	/**
	 * The floor height for a foot at {@code at}'s column, within one step of {@code fromY}: the same height, else the
	 * step up, else the step down, whichever first has a sturdy top below and room above. Empty when none does.
	 */
	private static Optional<Double> floorNear(Level level, Vec3 at, double fromY) {
		int base = (int) Math.floor(fromY + 1.0E-3D);
		for (int rise : new int[] {0, HematicSlabRules.MAX_STEP, -HematicSlabRules.MAX_STEP}) {
			if (!HematicSlabRules.stepAllowed(rise)) continue;
			BlockPos feet = BlockPos.containing(at.x, base + rise, at.z);
			BlockPos below = feet.below();
			if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
					&& level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
				return Optional.of((double) feet.getY());
			}
		}
		return Optional.empty();
	}
}
