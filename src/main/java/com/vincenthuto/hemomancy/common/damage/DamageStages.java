package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.armor.ability.PhanstmalBloodlustArmorAbilityHandler;
import com.vincenthuto.hemomancy.common.armor.ability.SheolicBastionBloodlustArmorAbilityHandler;
import com.vincenthuto.hemomancy.common.armor.ability.SilentArchonArmorAbilityHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.HarbingerEquipmentEntityEventHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarsEntityEventHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.entity.summon.MnemonistPuppetEvents;
import com.vincenthuto.hemomancy.common.event.ArmorSetBonusHandler;
import com.vincenthuto.hemomancy.common.event.UnstainedMilestoneHandler;
import com.vincenthuto.hemomancy.common.item.harbinger.memory.HematicMemoryToolEvents;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.rite.unstained.StillWatersEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The one stage table for {@link LivingDamageEvent.Pre} (G-1, F-18). Every Hemomancy handler of the final amount runs
 * from here, in the order listed, so each reader sees every change made before it:
 * <ol>
 * <li>{@link #attackers} at HIGH: what the attacker adds.</li>
 * <li>{@link #defenders} at NORMAL: the victim's reductions, flat ones first, then the reactions that leave the amount
 * alone. Reductions stack with no cap (NQ-17-2). A school guard runs in its {@link GuardBand}: negate before anything,
 * reduce with the plain block before the body's own reductions, defer after every defender. One guard answers a hit:
 * once a guard stage has changed the amount, no later guard stage meets it.</li>
 * <li>{@link #deathSaves} at LOW: the one armed Last Rite.</li>
 * <li>{@link #consumers} at LOWEST: the readers of what lands (wound blood, vein strain, the Mnemonist puppet's memory).
 * A saved hit costs blood only for the damage that got through (NQ-17-1).</li>
 * </ol>
 * Ink Mantle and Cryptobiosis are Last Rites that answer a landed hit from {@code LivingDamageEvent.Post}, so a hit they
 * save still reads as landing in full; {@link #landing} caps it at what the body held.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class DamageStages {

	private DamageStages() {
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void attackers(LivingDamageEvent.Pre event) {
		// Woken blood names its spiller but is no blow of theirs: no attacker's bonus rides on it (ground blood).
		if (!HemoDamageTypes.paysAttacker(event.getSource())) return;
		ThelemicMemoryEvents.applySanguineFists(event);
		UnstainedMilestoneHandler.applyAbsolvedBonus(event);
		ManipulationReactiveEvents.applyPenumbralAmbush(event);
		com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtStrikes.applyStrike(event);
	}

	@SubscribeEvent(priority = EventPriority.NORMAL)
	public static void defenders(LivingDamageEvent.Pre event) {
		// One guard answers a hit (blood moveset, stage 3): the first guard stage that changes the amount takes it, and no
		// later guard stage sees it, so a school guard and the plain block standing in never both take from one blow.
		float struck = event.getNewDamage();
		// School guards that take the blow away whole come first.
		boolean answered = band(GuardBand.NEGATE, event);
		// The plain blood guard meets a frontal hit before the body's own reductions (blood moveset, stage 1): it is the
		// reduce band's first entry, and the school guards that take a share off follow it.
		if (!answered) {
			com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService.block(event);
			answered = event.getNewDamage() < struck;
		}
		if (!answered) answered = band(GuardBand.REDUCE, event);
		ThelemicMemoryEvents.applySecondPulse(event);
		UnstainedMilestoneHandler.applySilverWard(event);
		SilentArchonArmorAbilityHandler.onLivingDamage(event);
		SheolicBastionBloodlustArmorAbilityHandler.onPlayerDamage(event);
		HematicMemoryToolEvents.onLivingDamage(event);
		BloodVolumeEvents.applyIronWill(event);
		KnownManipulationEvents.onPlayerDamage(event);
		ArmorSetBonusHandler.onPlayerHurt(event);
		StillWatersEvents.onLivingHurt(event);
		PhanstmalBloodlustArmorAbilityHandler.onPlayerDamage(event);
		ScarsEntityEventHandler.onLivingHurt(event);
		com.vincenthuto.hemomancy.common.manipulation.saint.CanonGiftEvents.applyBodyStates(event);
		// Last: a guard that puts the hit off defers only what every reduction and reaction above left, and they all
		// saw it as struck. A hit another guard already answered is not deferred.
		if (!answered) band(GuardBand.DEFER, event);
	}

	// ── School guards (blood moveset, stage 3) ──

	/**
	 * Where a school guard's defender entry runs inside {@link #defenders}: the band says what the guard does to a hit,
	 * and the bands run in this order, so no guard is ordered by when it was registered. One school's guard answers a
	 * player at a time, so the order inside a band never matters.
	 */
	public enum GuardBand {
		/** The blow is taken away whole (the caster is not there to be struck). First, ahead of everything. */
		NEGATE,
		/** A share is taken off now. The plain block is this band's first entry; the body's own reductions follow the band. */
		REDUCE,
		/** The blow is put off to land later. Last of all the defenders. */
		DEFER
	}

	/** A school guard's defender entry: it reads its own session and changes the hit's amount, or leaves it. */
	@FunctionalInterface
	public interface SchoolGuard {
		void defend(LivingDamageEvent.Pre event);
	}

	private static final Map<GuardBand, List<SchoolGuard>> GUARDS = new EnumMap<>(GuardBand.class);

	static {
		for (GuardBand band : GuardBand.values()) GUARDS.put(band, new CopyOnWriteArrayList<>());
	}

	/**
	 * Registers a school guard's defender entry in {@code band}; from {@code ManipulationInit}, beside the guard's kit.
	 * Registering the same entry twice adds it once.
	 */
	public static void guard(GuardBand band, SchoolGuard guard) {
		if (band == null || guard == null) throw new IllegalArgumentException("a school guard needs a band and an entry");
		List<SchoolGuard> guards = GUARDS.get(band);
		if (!guards.contains(guard)) guards.add(guard);
	}

	/** Takes a registered entry out again; for fixtures that register their own guard and put the table back. */
	public static void unguard(GuardBand band, SchoolGuard guard) {
		if (band != null) GUARDS.get(band).remove(guard);
	}

	/**
	 * A school's reader of what lands, run last in {@link #consumers}: it reads the final amount
	 * ({@link #landing}) and never changes it.
	 */
	@FunctionalInterface
	public interface SchoolReader {
		void read(LivingDamageEvent.Pre event);
	}

	private static final List<SchoolReader> READERS = new CopyOnWriteArrayList<>();

	/** Registers a school's reader of what lands; from {@code ManipulationInit}. The same reader twice is added once. */
	public static void reader(SchoolReader reader) {
		if (reader == null) throw new IllegalArgumentException("a school reader needs an entry");
		if (!READERS.contains(reader)) READERS.add(reader);
	}

	/** Takes a registered reader out again; for fixtures. */
	public static void unreader(SchoolReader reader) {
		READERS.remove(reader);
	}

	/**
	 * Runs {@code band}'s entries until one answers the hit (changes its amount); whether one did. One school's guard
	 * answers a player at a time, so the first to answer is the only one that would.
	 */
	private static boolean band(GuardBand band, LivingDamageEvent.Pre event) {
		for (SchoolGuard guard : GUARDS.get(band)) {
			float before = event.getNewDamage();
			guard.defend(event);
			if (event.getNewDamage() != before) return true;
		}
		return false;
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void deathSaves(LivingDamageEvent.Pre event) {
		// A killing blow on a professor's stage is caught first: the caster is thrown out, the rite fails (2026-11-17).
		if (event.getEntity() instanceof ServerPlayer caster
				&& com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.tryCatch(caster, event)) return;
		// And on the Ringmaster's stage: the finale breaks off and the player goes home (2026-11-18).
		if (event.getEntity() instanceof ServerPlayer finalist
				&& com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.tryCatch(finalist, event)) return;
		if (event.getEntity() instanceof ServerPlayer player
				&& !ArmorSetBonusHandler.trySilentArchonDeathRefusal(player, event)
				&& !ManipulationReactiveEvents.tryPhoenixDebt(player, event)) {
			HarbingerEquipmentEntityEventHandler.tryCurvedHornSave(player, event);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void consumers(LivingDamageEvent.Pre event) {
		BloodVolumeEvents.onPlayerDamaged(event);
		VascularSystemEvents.onPlayerDamaged(event);
		MnemonistPuppetEvents.onLivingDamage(event);
		// A school's readers of what lands (a returned shot's mark, a pledge redeemed, a puppet's mark), after the body's.
		for (SchoolReader reader : READERS) reader.read(event);
	}

	/** Health plus absorption: what the body holds against a hit. */
	private static float buffer(Player player, LivingDamageEvent.Pre event) {
		return player.getHealth() + player.getAbsorptionAmount();
	}

	public static boolean isLethal(Player player, LivingDamageEvent.Pre event) {
		return event.getNewDamage() >= buffer(player, event);
	}

	/** A Last Rite's cut: the hit keeps only the damage that leaves the player at 1 health. */
	public static void leaveBarelyAlive(Player player, LivingDamageEvent.Pre event) {
		event.setNewDamage(Math.max(0.0F, buffer(player, event) - 1.0F));
	}

	/** The damage that gets through: the hit, but never more than the body held. */
	public static float landing(Player player, LivingDamageEvent.Pre event) {
		return Math.min(event.getNewDamage(), buffer(player, event));
	}
}
