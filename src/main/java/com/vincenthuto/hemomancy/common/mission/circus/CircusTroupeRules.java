package com.vincenthuto.hemomancy.common.mission.circus;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * D-31 widened (owner, 2026-11-25, option C): "the troupe should [not] trade or do anything aside from a small
 * acknowledgement dialogue rejecting them to unstained", "Rejected, with the Liberation steps as the only exceptions."
 * Every Crimson Troupe speaker turns away a player whose Unstained state blocks Harbinger progress, in one line of their
 * own ({@link #rejectionKey}), and serves them nothing but the steps Liberation needs: the Retired Understudy's testimony,
 * the Threadkeeper filing The Missing Understudy, and the Ringmaster's attention act and finale. Dialogue, trade,
 * acclimation, the Chamber ordeals and the school's claims all ask this table; nothing else names the Unstained here.
 */
public final class CircusTroupeRules {
	public static final String RINGMASTER = "circus_ringmaster";
	public static final String THREADKEEPER = "circus_threadkeeper";
	public static final String UNDERSTUDY = "circus_understudy";
	/** The one school report Liberation asks of the Unstained (NQ-15-6 B). */
	public static final String LIBERATION_REPORT = "missing_understudy";

	/** What a troupe member can do for a player. */
	public enum Service {
		/** The Trade box, and the rapport lore trading brings. */
		TRADE,
		/** Lore cards: history, colleagues, the aftermath answer, the conductor's account. */
		LORE,
		/** The shared first-visit welcome and a professor's teaching welcome. */
		WELCOME,
		/** Acclimation handed out by talking: first talks, a filed report's points. */
		ACCLIMATION,
		/** A professor's lesson, preparation answer, ordeal key, practical or guest act. */
		SCHOOLING,
		/** A professor's Chamber ordeal, begun from a key vial. */
		ORDEAL,
		TESTIMONY,
		/** The Threadkeeper's An Empty Ring briefing. */
		BRIEFING,
		/** The Threadkeeper's Crossbar inspection (An Empty Ring). */
		INSPECTION,
		REPORT,
		/** The Threadkeeper's filament claim. */
		CLAIM,
		/** The Ringmaster's first act, the one Liberation needs. */
		ATTENTION_ACT,
		/** Acts 2 to 4, which earn taking his place. */
		SUCCESSION_ACT,
		FINALE
	}

	private CircusTroupeRules() {
	}

	/** Whether the troupe turns this player away: their Unstained state blocks Harbinger progress. */
	public static boolean turnsAway(boolean unstained) {
		return unstained;
	}

	/** Reads the Unstained state without creating it (a creating read would change the player's saved data). */
	public static boolean turnsAway(Player player) {
		return turnsAway(HemoCapabilityAccess.blocksHarbingerProgress(player));
	}

	/** Whether {@code service} from {@code speaker} is one of the Liberation steps the Unstained keep. */
	public static boolean isLiberationStep(String speaker, Service service) {
		return switch (service) {
			case TESTIMONY -> UNDERSTUDY.equals(speaker);
			case REPORT -> THREADKEEPER.equals(speaker);
			case ATTENTION_ACT, FINALE -> RINGMASTER.equals(speaker);
			default -> false;
		};
	}

	/** Whether troupe member {@code speaker} does {@code service} for a player who is or is not Unstained. */
	public static boolean serves(String speaker, Service service, boolean unstained) {
		return !turnsAway(unstained) || isLiberationStep(speaker, service);
	}

	public static boolean serves(Player player, String speaker, Service service) {
		return serves(speaker, service, turnsAway(player));
	}

	/** Whether the Threadkeeper files school report {@code quest} for this player: the Unstained file only Liberation's. */
	public static boolean files(String quest, boolean unstained) {
		return !turnsAway(unstained) || LIBERATION_REPORT.equals(quest);
	}

	/** The service a school dialogue event asks for, if it is one. */
	public static Optional<Service> service(String eventId) {
		return Optional.ofNullable(switch (eventId) {
			case "circus_school_teach", "circus_school_key", "circus_school_practical", "circus_school_guest" -> Service.SCHOOLING;
			case "circus_school_testimony" -> Service.TESTIMONY;
			case "circus_school_inspect" -> Service.INSPECTION;
			case "circus_school_report" -> Service.REPORT;
			case "circus_school_claim" -> Service.CLAIM;
			default -> null;
		});
	}

	/** The Ringmaster's act for a player with these challenge bits: the attention act until it is done. */
	public static Service ringmasterAct(int challenges) {
		return (challenges & 1) == 0 ? Service.ATTENTION_ACT : Service.SUCCESSION_ACT;
	}

	/** The speaker's one line turning an Unstained player away; a professor's is their {@code status.unstained}. */
	public static String rejectionKey(String speaker) {
		return RINGMASTER.equals(speaker) ? "hemomancy.circus.ringmaster.unstained"
				: "hemomancy.circus.school." + speaker + ".status.unstained";
	}
}
