package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * The Hematic Tide, a family of one (blood moveset, stage 3): the heavy held with the caster's feet on the ground
 * gathers a crest of blood there, a stage at a time as each pulse is paid (stage 2 at 20 ticks, the full crest at 40);
 * let go, it rolls along the ground on its own ({@code HematicTideEntity}). Held past {@link HematicTideRules#AUTO_ROLL_TICKS}
 * it rolls by itself. In the air, or while the entry's cooldown runs, the hold does nothing. A pulse that cannot be paid
 * stops the crest at the stage it reached; with nothing paid the release does nothing and says so once.
 */
public final class HematicTideSculpting implements VerbSculpting {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.AIR, VerbTargetKind.BLOCK, VerbTargetKind.CREATURE);
	}

	/** It gathers whatever is aimed at, so long as the caster stands on the ground and the tide is ready. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return grounded(player) && !ManipulationInit.hematic_tide.get().isOnCooldown(player);
	}

	@Override
	public int cadence() {
		return HematicTideRules.CADENCE;
	}

	@Override
	public double bloodPerPulse() {
		return HematicTideRules.FIRST_PRICE;
	}

	/** The first pulse, then each growing one, then the keep; nothing once the gather ran dry. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		HematicTideGathers.Gather gather = HematicTideGathers.get(player);
		if (gather == null) return HematicTideRules.FIRST_PRICE;
		return gather.dry ? 0.0D : HematicTideRules.price(gather.paidPulses);
	}

	/**
	 * The first crest is the move's opening (BM-86): it rises on the tick the hold asks, not after another Sculpting's
	 * cadence, when no gather is waiting to be picked up again. A re-gather after a roll waits out the entry's cooldown.
	 */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return HematicTideGathers.get(player) == null;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean presentsCast() {
		// The crest at the caster's feet is the presentation.
		return false;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, HematicTideRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		HematicTideGathers.open(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		HematicTideGathers.Gather gather = HematicTideGathers.get(player);
		if (gather == null || gather.dry) return;
		HematicTideGathers.paid(player, gather);
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		HematicTideGathers.Gather gather = HematicTideGathers.get(player);
		if (gather == null) return;
		gather.heldTicks++;
		if (gather.crest != null) gather.crest.follow(player);
		if (HematicTideRules.rollsByItself(gather.heldTicks)) {
			roll(player);
			player.stopUsingItem();
		}
	}

	/** Let go, the crest rolls. Any other end leaves the gather to be picked up again, or to dissolve. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		if (released && player.isAlive()) roll(player);
	}

	/** A pulse went unpaid: the crest stops where it is, or, with nothing paid, the hold says it is too thin. */
	@Override
	public void refused(ServerPlayer player) {
		HematicTideGathers.Gather gather = HematicTideGathers.get(player);
		if (gather != null && gather.paidPulses > 0) {
			gather.dry = true;
			return;
		}
		tooThin(player, gather == null ? HematicTideGathers.refusedBeforeAny(player) : gather);
	}

	/** Rolls the caster's crest from their feet and starts the entry's cooldown; with nothing paid, says so once. */
	private static void roll(ServerPlayer player) {
		HematicTideGathers.Gather gather = HematicTideGathers.take(player);
		if (gather == null) return;
		if (gather.paidPulses <= 0 || gather.crest == null || gather.crest.isRemoved()) {
			tooThin(player, gather);
			return;
		}
		gather.crest.setStage(gather.stage());
		gather.crest.roll(player);
		ManipulationCastSounds.play(player.level(), gather.crest.blockPosition(), SoundSource.PLAYERS, "hematic_tide",
				HematicTideRules.castPitch(gather.stage()));
		ManipulationInit.hematic_tide.get().restartCooldown(player);
	}

	private static void tooThin(ServerPlayer player, HematicTideGathers.Gather gather) {
		if (gather.toldThin) return;
		gather.toldThin = true;
		player.displayClientMessage(Component.translatable("message.hemomancy.hematic_tide.too_thin")
				.withStyle(ChatFormatting.GRAY), true);
	}

	/** The caster's feet on a sturdy face, or no more than {@link HematicTideRules#MAX_GROUND_GAP} above one. Safe on both sides. */
	static boolean grounded(Player player) {
		if (player.onGround()) return true;
		Level level = player.level();
		for (int depth = 0; depth <= Math.ceil(HematicTideRules.MAX_GROUND_GAP); depth++) {
			BlockPos below = BlockPos.containing(player.getX(), player.getY() - 1.0E-3D - depth, player.getZ());
			if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
				return player.getY() - (below.getY() + 1.0D) <= HematicTideRules.MAX_GROUND_GAP;
			}
		}
		return false;
	}
}
