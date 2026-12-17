package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temperament transfusion applied to a player ({@link TransfusionRules}). A sitting opens a drip, pulses move grown
 * alignment toward the donor's Tempers a share of the day's allowance at a time, and closing it lays Assimilating if
 * anything moved. Only grown alignment is moved: scar alignment is lent and never read for the move. A transfusion
 * fills no Temper pool and gives no blood. The running drip is session state, cleared through
 * {@code TransientServerStateEvents}.
 */
public final class TransfusionService {
	/** A budget share this small is spent: float steps of 0.02 do not land exactly on 0. */
	private static final float SPENT_SHARE = 1.0E-4F;

	/** A running drip: the chair it runs at, the donor's schools, the allowance fixed as the line opened. */
	private record Drip(BlockPos chair, boolean[] donor, float allowance, boolean moved) {
		Drip withMoved() {
			return moved ? this : new Drip(chair, donor, allowance, true);
		}
	}

	private static final Map<UUID, Drip> DRIPS = new ConcurrentHashMap<>();

	private TransfusionService() {
	}

	/** The grown alignment per school, indexed by {@link EnumBloodTemper#ordinal()}. */
	public static float[] grown(Player player) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		EnumBloodTemper[] tempers = EnumBloodTemper.values();
		float[] grown = new float[tempers.length];
		for (EnumBloodTemper school : tempers) grown[school.ordinal()] = temperament.getBaseAlignment(school);
		return grown;
	}

	/** What worn scars lend each school, indexed by {@link EnumBloodTemper#ordinal()}. */
	public static float[] scar(Player player) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		EnumBloodTemper[] tempers = EnumBloodTemper.values();
		float[] scar = new float[tempers.length];
		for (EnumBloodTemper school : tempers) {
			scar[school.ordinal()] = temperament.getAlignmentByTemper(school) - temperament.getBaseAlignment(school);
		}
		return scar;
	}

	/** The donor kind's Tempers from its blood profile; none for no kind or an unprofiled one. */
	public static boolean[] donorSchools(@Nullable ResourceLocation kind, boolean clientSide) {
		boolean[] donor = new boolean[EnumBloodTemper.values().length];
		if (kind == null) return donor;
		for (EnumBloodTemper school : BloodProfileData.snapshot(clientSide).get(kind).tempers()) donor[school.ordinal()] = true;
		return donor;
	}

	/** The first reason the chair refuses this sitter, the donor {@code kind} and {@code freshMl}, or NONE. */
	public static TransfusionRules.Refusal check(ServerPlayer player, boolean cannula, @Nullable ResourceLocation kind,
			double freshMl) {
		boolean[] donor = donorSchools(kind, false);
		boolean tempered = false;
		for (boolean school : donor) tempered |= school;
		BloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		return TransfusionRules.refusal(
				ProgressionGates.hasDegree(player, TransfusionRules.GATE_DEGREE) && !ProgressionGates.isUnstained(player),
				HemoCapabilityAccess.getBloodVolume(player).isActive(),
				player.hasEffect(EffectInit.assimilating),
				cannula,
				kind != null,
				tempered,
				BloodResearch.knows(player, kind),
				freshMl,
				TransfusionRules.movable(grown(player), donor),
				budget(temperament, player.level().getGameTime()));
	}

	/** Opens a drip at {@code chair} from {@code kind}; false if one is already open. Checks nothing else. */
	public static boolean open(ServerPlayer player, BlockPos chair, ResourceLocation kind) {
		Drip drip = new Drip(chair.immutable(), donorSchools(kind, false), TransfusionRules.allowance(grown(player)), false);
		return DRIPS.putIfAbsent(player.getUUID(), drip) == null;
	}

	/**
	 * One pulse of the open drip with {@code freshMl} of the donor's blood on the line: moves a share of the allowance
	 * and spends it from the day's budget. Returns the mL used; 0 means the drip is over (no drip, the budget spent,
	 * the blood gone, or nothing left to move).
	 */
	public static double pulse(ServerPlayer player, double freshMl) {
		Drip drip = DRIPS.get(player.getUUID());
		if (drip == null || !(freshMl > 0.0D)) return 0.0D;
		BloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		long now = player.level().getGameTime();
		float share = Math.min(Math.min(TransfusionRules.PULSE_SHARE, budget(temperament, now)),
				(float) (freshMl / TransfusionRules.FULL_ML));
		if (share <= 0.0F) return 0.0D;
		float[] grown = grown(player);
		if (!TransfusionRules.movable(grown, drip.donor())) return 0.0D;
		TransfusionRules.Shift shift = TransfusionRules.shift(grown, drip.donor(), drip.allowance() * share);
		if (shift.taken() <= 0.0F) return 0.0D;
		EnumBloodTemper[] tempers = EnumBloodTemper.values();
		for (EnumBloodTemper school : tempers) temperament.setTemperAlignment(school, shift.after()[school.ordinal()]);
		BloodTemperamentEvents.syncTemperament(player, temperament);
		temperament.spendTransfusion(share, now);
		DRIPS.put(player.getUUID(), drip.withMoved());
		return TransfusionRules.FULL_ML * share;
	}

	/** Ends the drip. True, and the sitter is Assimilating, only if a pulse moved something. */
	public static boolean close(ServerPlayer player) {
		Drip drip = DRIPS.remove(player.getUUID());
		if (drip == null || !drip.moved()) return false;
		player.addEffect(new MobEffectInstance(EffectInit.assimilating, TransfusionRules.ASSIMILATING_TICKS, 0, false,
				false, true));
		return true;
	}

	public static boolean dripping(Player player) {
		return DRIPS.containsKey(player.getUUID());
	}

	/**
	 * Every known memory in reach now that the grown alignment {@code after} would put out of reach (TI-8). Its gate is
	 * read against effective alignment, so a scar's lent alignment can hold it. Works on either side.
	 */
	public static List<BloodManipulation> losingReach(Player player, float[] after) {
		float[] grown = grown(player);
		float[] scar = scar(player);
		List<BloodManipulation> losing = new ArrayList<>();
		for (BloodManipulation memory : HemoCapabilityAccess.getKnownManipulations(player).getManipList()) {
			if (memory == null || memory == BloodManipulation.BLANK || memory.getTend() == null) continue;
			int school = memory.getTend().ordinal();
			if (TransfusionRules.losesReach(grown[school], after[school], scar[school], memory.getAlignLevel())) {
				losing.add(memory);
			}
		}
		return losing;
	}

	/**
	 * The share of the day's allowance {@code player} has left now, 0 once it is spent. The chair asks it after each
	 * pulse, so a drip that has used the day ends on the pulse that used it.
	 */
	public static float budgetShare(Player player) {
		return budget(HemoCapabilityAccess.getBloodTemperament(player), player.level().getGameTime());
	}

	/**
	 * A sitter who leaves stands up first, so they are saved standing and a relog finds no seat under them; standing
	 * ends the chair's drip. Then their drip is closed: what moved stays and Assimilating is laid as at any close.
	 */
	public static void logout(ServerPlayer player) {
		if (player.getVehicle() instanceof TransfusionSeatEntity) player.stopRiding();
		close(player);
	}

	public static void clearSessionState() {
		DRIPS.clear();
	}

	private static float budget(BloodTemperament temperament, long now) {
		float share = temperament.transfusionShare(now);
		return share < SPENT_SHARE ? 0.0F : share;
	}
}
