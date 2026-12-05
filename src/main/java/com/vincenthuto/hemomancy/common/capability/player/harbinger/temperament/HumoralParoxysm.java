package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The paroxysm (the humoral constitution): a crisis body's full dominant pool taking over. The first dominant cast or
 * pulse settled from a full pool starts it, at least {@link HumoralRules#PAROXYSM_GAP_TICKS} after the last began. For
 * {@link HumoralRules#PAROXYSM_TICKS} the schools dominant at the start burn nothing and work at the surge; then their
 * pools vent to zero. Death ends it without a vent; logging out vents it. Session state only: nothing here outlives
 * a session, and {@code TransientServerStateEvents} clears it.
 */
public final class HumoralParoxysm {
	private static final Map<UUID, Entry> ENTRIES = new HashMap<>();

	private HumoralParoxysm() {
	}

	private static final class Entry {
		Set<EnumBloodTemper> schools = EnumSet.noneOf(EnumBloodTemper.class);
		float crisis;
		long endTick;
		long lastStart;
		boolean active;
	}

	/** Whether {@code player} is in a paroxysm that opened {@code school}. Always false on a client. */
	public static boolean active(Player player, EnumBloodTemper school) {
		Entry entry = entry(player);
		return entry != null && entry.active && entry.schools.contains(school);
	}

	/** The strength {@code school} works at for {@code player}: the surge while a paroxysm opened it, else 1. */
	public static float surge(Player player, EnumBloodTemper school) {
		Entry entry = entry(player);
		return entry != null && entry.active && entry.schools.contains(school) ? HumoralRules.surge(entry.crisis) : 1.0F;
	}

	/**
	 * Starts a paroxysm when a charge of {@code school} settled as {@code outcome} from a pool that held {@code before}
	 * of {@code cap}, at {@code now}. Returns whether it started.
	 */
	public static boolean tryStart(ServerPlayer player, EnumBloodTemper school, TemperRules.Outcome outcome, float before,
			float cap, long now) {
		Entry entry = ENTRIES.get(player.getUUID());
		if (entry != null && (entry.active || now - entry.lastStart < HumoralRules.PAROXYSM_GAP_TICKS)) return false;
		if (outcome != TemperRules.Outcome.TEMPERED || before < cap - HumoralRules.FULL_MARGIN) return false;
		HumoralReading reading = HumoralConstitution.of(player);
		if (!reading.dominates(school)) return false;
		if (entry == null) {
			entry = new Entry();
			ENTRIES.put(player.getUUID(), entry);
		}
		entry.schools = EnumSet.copyOf(reading.dominant());
		entry.crisis = reading.crisis();
		entry.endTick = now + HumoralRules.PAROXYSM_TICKS;
		entry.lastStart = now;
		entry.active = true;
		player.addEffect(new MobEffectInstance(EffectInit.paroxysm, HumoralRules.PAROXYSM_TICKS, 0, false, false, true));
		HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_PAROXYSM);
		cue(player, true);
		return true;
	}

	/** Ends a paroxysm whose time is up at {@code now}, venting its schools. */
	public static void tick(ServerPlayer player, long now) {
		Entry entry = ENTRIES.get(player.getUUID());
		if (entry != null && entry.active && now >= entry.endTick) vent(player, entry);
	}

	/** Death: the paroxysm ends and nothing vents. The gap since its start still holds. */
	public static void endWithoutVent(Player player) {
		Entry entry = ENTRIES.get(player.getUUID());
		if (entry != null) entry.active = false;
	}

	/** Logging out vents a paroxysm in progress, so a relog is not a way to keep a full pool. */
	public static void logout(ServerPlayer player) {
		Entry entry = ENTRIES.remove(player.getUUID());
		if (entry != null && entry.active) vent(player, entry);
	}

	public static void clearSessionState() {
		ENTRIES.clear();
	}

	private static void vent(ServerPlayer player, Entry entry) {
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		for (EnumBloodTemper school : entry.schools) temper.set(school, 0.0F, TemperCharge.cap(player, school));
		entry.active = false;
		player.removeEffect(EffectInit.paroxysm);
		cue(player, false);
	}

	/** What onlookers see and hear of a paroxysm starting ({@code start}) or ending. */
	static void cue(ServerPlayer player, boolean start) {
		Entry entry = ENTRIES.get(player.getUUID());
		if (start && entry != null) {
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.PAROXYSM_SURGE, 1.0D,
					HumoralRules.PAROXYSM_TICKS, cueMask(entry.schools));
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundInit.PAROXYSM.get(),
					SoundSource.PLAYERS, 1.0F, 1.0F);
		} else {
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.PAROXYSM_SURGE, 1.0D, 0, 0);
		}
	}

	/** The schools as one mask of {@link EnumBloodTemper} ordinals, carried in the surge cue's count. */
	public static int cueMask(Collection<EnumBloodTemper> schools) {
		int mask = 0;
		for (EnumBloodTemper school : schools) mask |= 1 << school.ordinal();
		return mask;
	}

	/** The schools a surge cue's {@code mask} names, in enum order. */
	public static List<EnumBloodTemper> cueSchools(int mask) {
		List<EnumBloodTemper> schools = new ArrayList<>();
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			if ((mask & (1 << school.ordinal())) != 0) schools.add(school);
		}
		return schools;
	}

	private static Entry entry(Player player) {
		if (player == null || player.level().isClientSide) return null;
		return ENTRIES.get(player.getUUID());
	}
}
