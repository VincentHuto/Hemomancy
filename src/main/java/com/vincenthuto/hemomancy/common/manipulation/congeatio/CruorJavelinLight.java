package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.entity.projectile.CruorJavelinEntity;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbReach;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * Cruor Javelin's light strike, and Congeatio's school light (blood moveset, stage 3): the rime string. A click with the
 * crosshair on the caster's own stuck javelin takes it back first, as it always has (half the blood drawn into it
 * returns, the javelin shatters). Any other click throws the next beat of the string ({@link RimeStringRules}): a flurry
 * of rime shards from the Staff's head that bursts a few paces ahead into a splash of frost ({@link RimeSplash}), and on
 * the third beat a fan of three. A tap too soon after the last beat is dropped, never queued, and a mashed click never
 * falls through to the plain whip: every click is taken while the owner is known. Each beat pays through Cruor Javelin
 * as one pulse ({@link PulsePrice}); short of blood it fizzles and the string does not advance.
 *
 * <p>The beat each caster stands at is session state, cleared through {@code TransientServerStateEvents}.
 */
public final class CruorJavelinLight implements LightStrike {
	/** The last beat a caster threw and the game tick it was thrown. */
	private record Beat(int beat, long tick) {
	}

	private static final Map<UUID, Beat> BEATS = new HashMap<>();
	/** The recall's return of the caster's own blood, as the flow ledger records it. */
	static final String RECALL_SOURCE = "cruor_javelin_recall";
	private static final String RECALL_LABEL = "blood_source.hemomancy.cruor_javelin_recall";

	@Override
	public boolean wants(Player player) {
		return true;
	}

	@Override
	public boolean strike(ServerPlayer player) {
		BloodManipulation owner = ManipulationInit.getByName("cruor_javelin");
		if (!RimeStringRules.taken(Moveset.knows(player, owner))) return false;
		if (!player.isAlive() || Paralysis.blocksActions(player) || !(player.level() instanceof ServerLevel level)) return true;
		CruorJavelinEntity javelin = aimed(player);
		if (javelin != null) {
			recall(player, level, javelin);
			return true;
		}
		long now = level.getGameTime();
		Beat last = BEATS.get(player.getUUID());
		int beat = RimeStringRules.next(last == null ? 0 : last.beat(), last == null ? Long.MAX_VALUE : now - last.tick());
		if (beat == 0) return true;
		OptionalDouble work = PulsePrice.pay(player, owner, RimeStringRules.price(beat), RimeStringRules.CADENCE,
				RimeStringRules.creditedUses(beat));
		// Short of blood: the beat fizzles with the usual line, nothing is thrown and the string stays where it was.
		if (work.isEmpty()) return true;
		BEATS.put(player.getUUID(), new Beat(beat, now));
		loose(player, level, beat, work.getAsDouble());
		return true;
	}

	/** Throws {@code beat}'s flurries from the Staff's head: one down the look, or the fan's three sharing one struck set. */
	static void loose(ServerPlayer player, ServerLevel level, int beat, double work) {
		Vec3 from = StrandCue.hand(player.getEyePosition(), player.getLookAngle(), player.getYRot(), false);
		Vec3 look = player.getLookAngle();
		Set<Integer> struck = new HashSet<>();
		for (double yaw : RimeStringRules.spread(beat)) {
			Vec3 along = yaw == 0.0D ? look : look.yRot((float) Math.toRadians(yaw));
			CruorJavelinEntity.flurry(level, player, from, along, RimeStringRules.splash(beat), work, struck);
		}
	}

	/**
	 * The javelin thaws into the hand and half the blood drawn into it returns, as income through the flow ledger (which
	 * records it, fills no further than the volume holds and sends the owner sync). The blood is taken out of the javelin
	 * as it returns, so a recall never gives back more than the throw paid.
	 */
	private static void recall(ServerPlayer player, ServerLevel level, CruorJavelinEntity javelin) {
		double back = CruorJavelinThrowRules.refund(javelin.takePaid());
		if (back > 0.0D) {
			BloodFlowLedger.applyDirectIncome(player, HemoCapabilityAccess.getBloodVolume(player), RECALL_SOURCE, RECALL_LABEL,
					BloodFlowContribution.Category.CAST, back, 1);
		}
		javelin.shatter(level, javelin.position());
	}

	/** The beat {@code player} last threw, 0 with none on record. For tests and the looks. */
	public static int lastBeat(Player player) {
		Beat beat = BEATS.get(player.getUUID());
		return beat == null ? 0 : beat.beat();
	}

	/**
	 * The caster's own stuck javelin nearest their look, within Absorption's reach, or null. Safe on both sides: the
	 * client asks it to decide whether a click is a recall or a beat.
	 */
	@Nullable
	public static CruorJavelinEntity aimed(Player player) {
		double reach = VerbReach.of(player, Verb.ABSORB);
		Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
		return player.level().getEntitiesOfClass(CruorJavelinEntity.class, new AABB(eye, eye).inflate(reach + 1.0D),
						javelin -> javelin.isAlive() && javelin.stuck() && javelin.getOwner() == player).stream()
				.filter(javelin -> {
					Vec3 to = javelin.position().subtract(eye);
					double along = to.dot(look);
					return along > 0.0D && along <= reach && to.subtract(look.scale(along)).length() <= CruorJavelinThrowRules.RECALL_AIM;
				})
				.min(Comparator.comparingDouble(javelin -> javelin.position().distanceToSqr(eye))).orElse(null);
	}

	public static void clearSessionState() {
		BEATS.clear();
	}

	public static void logout(Player player) {
		BEATS.remove(player.getUUID());
	}
}
