package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import com.vincenthuto.hemomancy.common.mission.voyager.LongDive;
import com.vincenthuto.hemomancy.common.mission.voyager.LongDiveProgress;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * The whales in dialogue (2026-12-10). The Voyager's standing whale topic: why the crews follow the whales, the songs
 * and their cylinders, the engrams, ambergris as a gift, the harpoon as a Staff grown for the sea, the great sin, and
 * the crew's belief about Harbingers adrift, told as belief. The Long Dive at a Voyager: the offer, a reminder of the
 * step, the hand-in, the atonement of a marked player and the replacement of a lost charm. The Mnemonist's tithe, for a
 * marked player only. Every option offered here is one the service would take ({@link LongDive}, {@link WhaleSin}).
 */
public final class WhaleSongDialogue {
	public static final String VOYAGER_ACCEPT = "voyager_long_dive_accept";
	public static final String VOYAGER_HAND_IN = "voyager_long_dive_hand_in";
	public static final String MNEMONIST_TITHE = "mnemonist_drowning_tithe";
	static final String WHALES = "whales";
	static final String LONG_DIVE = "long_dive";
	static final String TITHE = "drowning_tithe";
	private static final String VOYAGER_LEAVE = "hemomancy.dialogue.voyager.option.leave";
	private static final String MNEMONIST_LEAVE = "hemomancy.dialogue.mnemonist.option.leave";

	private WhaleSongDialogue() {
	}

	/** What a Voyager and the Mnemonist need to know about one player's Long Dive and mark. */
	public record View(boolean canOffer, boolean accepted, boolean recorded, boolean heard, boolean charmEarned,
			boolean drowning, boolean hasCharm, boolean carriesSong) {
		/** Read without creating the Long Dive's state on a player who never touched it. */
		public static View of(ServerPlayer player) {
			LongDiveProgress progress = LongDive.progress(player);
			return new View(LongDive.canOffer(player), progress.accepted(), progress.recorded(), progress.heard(),
					progress.complete(), WhaleSin.drowning(player), progress.complete() && LongDive.hasCharm(player),
					LongDive.carriesSong(player));
		}

		/** The quest's own hand-in: taken, recorded, heard, not yet done. */
		boolean firstReady() {
			return carriesSong && accepted && recorded && heard && !charmEarned && !drowning;
		}

		/** A marked player's own fresh recording. */
		boolean atoneReady() {
			return carriesSong && drowning && recorded;
		}

		/** A charm earned, gone, and a fresh recording in hand. */
		boolean replaceReady() {
			return carriesSong && charmLost() && recorded;
		}

		boolean charmLost() {
			return charmEarned && !drowning && !hasCharm;
		}

		boolean inProgress() {
			return accepted && !charmEarned && !drowning;
		}
	}

	/** The Voyager's standing whale topic, a lore card on the hub. */
	public static DialogueTree withWhales(DialogueTree tree) {
		DialogueNode start = tree.getStartNode();
		if (start == null) return tree;
		var nodes = new LinkedHashMap<>(tree.nodes());
		var options = new ArrayList<>(start.options());
		options.add(Math.max(0, options.size() - 1),
				new DialogueOption("hemomancy.dialogue.voyager.option.ask_about_whales", WHALES, null).withLore());
		nodes.put(start.id(), new DialogueNode(start.id(), start.lines(), options));
		nodes.put(WHALES, new DialogueNode(WHALES, List.of("hemomancy.voyager.whales.line1", "hemomancy.voyager.whales.line2"),
				List.of(new DialogueOption("hemomancy.dialogue.voyager.option.whales_songs", "whales_songs", null),
						new DialogueOption("hemomancy.dialogue.voyager.option.whales_ambergris", "whales_ambergris", null),
						new DialogueOption("hemomancy.dialogue.voyager.option.whales_harpoon", "whales_harpoon", null),
						new DialogueOption("hemomancy.dialogue.voyager.option.whales_sin", "whales_sin", null),
						new DialogueOption("hemomancy.dialogue.voyager.option.whales_adrift", "whales_adrift", null),
						new DialogueOption(VOYAGER_LEAVE, null, null))));
		subject(nodes, "whales_songs", "hemomancy.voyager.whales.songs.line1", "hemomancy.voyager.whales.songs.line2");
		subject(nodes, "whales_ambergris", "hemomancy.voyager.whales.ambergris.line1", "hemomancy.voyager.whales.ambergris.line2");
		subject(nodes, "whales_harpoon", "hemomancy.voyager.whales.harpoon.line1", "hemomancy.voyager.whales.harpoon.line2");
		subject(nodes, "whales_sin", "hemomancy.voyager.whales.sin.line1", "hemomancy.voyager.whales.sin.line2");
		subject(nodes, "whales_adrift", "hemomancy.voyager.whales.adrift.line1", "hemomancy.voyager.whales.adrift.line2");
		return copy(tree, nodes);
	}

	private static void subject(LinkedHashMap<String, DialogueNode> nodes, String id, String line1, String line2) {
		nodes.put(id, new DialogueNode(id, List.of(line1, line2), List.of(
				new DialogueOption("hemomancy.dialogue.voyager.option.whales_more", WHALES, null),
				new DialogueOption(VOYAGER_LEAVE, null, null))));
	}

	/**
	 * The Long Dive at a Voyager, by where the player stands: offered, under way (with the hand-in once it would be
	 * taken), marked (what to bring, or the atonement), or a lost charm (the replacement). Nothing for a player with no
	 * part in it, or one who finished it and still has the charm.
	 */
	public static DialogueTree withLongDive(DialogueTree tree, View view) {
		String option;
		List<String> lines;
		List<DialogueOption> choices = new ArrayList<>();
		var scenes = new LinkedHashMap<String, DialogueNode>();
		if (view.drowning()) {
			option = "hemomancy.dialogue.voyager.option.long_dive_drowning";
			if (view.atoneReady()) {
				lines = List.of("hemomancy.voyager.long_dive.atone.prompt");
				choices.add(new DialogueOption("hemomancy.dialogue.voyager.option.long_dive_atone", "long_dive_atoned",
						VOYAGER_HAND_IN).withQuest());
				scenes.put("long_dive_atoned", scene("long_dive_atoned", "hemomancy.voyager.long_dive.atoned.line1",
						"hemomancy.voyager.long_dive.atoned.line2", "hemomancy.voyager.long_dive.atoned.line3"));
			} else {
				lines = List.of("hemomancy.voyager.long_dive.drowning.line1", "hemomancy.voyager.long_dive.drowning.line2");
			}
		} else if (view.charmLost()) {
			option = "hemomancy.dialogue.voyager.option.long_dive_lost";
			if (view.replaceReady()) {
				lines = List.of("hemomancy.voyager.long_dive.lost.ready");
				choices.add(new DialogueOption("hemomancy.dialogue.voyager.option.long_dive_replace", "long_dive_replaced",
						VOYAGER_HAND_IN).withQuest());
				scenes.put("long_dive_replaced", scene("long_dive_replaced", "hemomancy.voyager.long_dive.replaced.line1",
						"hemomancy.voyager.long_dive.replaced.line2"));
			} else {
				lines = List.of("hemomancy.voyager.long_dive.lost.line1");
			}
		} else if (view.inProgress()) {
			option = "hemomancy.dialogue.voyager.option.long_dive_progress";
			if (view.firstReady()) {
				lines = List.of("hemomancy.voyager.long_dive.reminder.return");
				choices.add(new DialogueOption("hemomancy.dialogue.voyager.option.long_dive_hand_in", "long_dive_carved",
						VOYAGER_HAND_IN).withQuest());
				scenes.put("long_dive_carved", scene("long_dive_carved", "hemomancy.voyager.long_dive.carved.line1",
						"hemomancy.voyager.long_dive.carved.line2", "hemomancy.voyager.long_dive.carved.line3"));
			} else if (view.recorded() && !view.carriesSong()) {
				lines = List.of("hemomancy.voyager.long_dive.reminder.missing");
			} else if (view.recorded()) {
				lines = List.of("hemomancy.voyager.long_dive.reminder.hear");
			} else {
				lines = List.of("hemomancy.voyager.long_dive.reminder.record");
			}
		} else if (view.canOffer()) {
			option = "hemomancy.dialogue.voyager.option.long_dive_offer";
			lines = List.of("hemomancy.voyager.long_dive.offer.line1", "hemomancy.voyager.long_dive.offer.line2");
			choices.add(new DialogueOption("hemomancy.dialogue.voyager.option.long_dive_accept", "long_dive_accepted",
					VOYAGER_ACCEPT).withQuest());
			scenes.put("long_dive_accepted", scene("long_dive_accepted", "hemomancy.voyager.long_dive.accepted"));
		} else {
			return tree;
		}
		DialogueNode start = tree.getStartNode();
		if (start == null) return tree;
		choices.add(new DialogueOption(VOYAGER_LEAVE, null, null));
		var nodes = new LinkedHashMap<>(tree.nodes());
		var options = new ArrayList<>(start.options());
		options.add(Math.max(0, options.size() - 1), new DialogueOption(option, LONG_DIVE, null).withQuest());
		nodes.put(start.id(), new DialogueNode(start.id(), start.lines(), options));
		nodes.put(LONG_DIVE, new DialogueNode(LONG_DIVE, lines, choices));
		nodes.putAll(scenes);
		return copy(tree, nodes);
	}

	private static DialogueNode scene(String id, String... lines) {
		return new DialogueNode(id, List.of(lines), List.of(new DialogueOption(VOYAGER_LEAVE, null, null)));
	}

	/**
	 * The Mnemonist's tithe, for a marked player only: what Mnemonic Drowning is, its price, and the option. A player who
	 * cannot pay in full sees the option and is refused with a line, and no event is sent.
	 */
	public static DialogueTree withMnemonistTithe(DialogueTree tree, View view, boolean canPay) {
		if (!view.drowning()) return tree;
		DialogueNode start = tree.getStartNode();
		if (start == null) return tree;
		var nodes = new LinkedHashMap<>(tree.nodes());
		var options = new ArrayList<>(start.options());
		options.add(Math.max(0, options.size() - 1),
				new DialogueOption("hemomancy.dialogue.mnemonist.option.drowning", TITHE, null).withQuest());
		nodes.put(start.id(), new DialogueNode(start.id(), start.lines(), options));
		DialogueOption pay = canPay
				? new DialogueOption("hemomancy.dialogue.mnemonist.option.pay_tithe", "drowning_tithe_paid", MNEMONIST_TITHE).withQuest()
				: new DialogueOption("hemomancy.dialogue.mnemonist.option.pay_tithe", "drowning_tithe_short", null).withQuest();
		nodes.put(TITHE, new DialogueNode(TITHE, List.of("hemomancy.mnemonist.drowning.line1",
				"hemomancy.mnemonist.drowning.line2", "hemomancy.mnemonist.drowning.price"),
				List.of(pay, new DialogueOption(MNEMONIST_LEAVE, null, null))));
		String result = canPay ? "drowning_tithe_paid" : "drowning_tithe_short";
		nodes.put(result, new DialogueNode(result, List.of(canPay ? "hemomancy.mnemonist.drowning.paid"
				: "hemomancy.mnemonist.drowning.short"), List.of(new DialogueOption(MNEMONIST_LEAVE, null, null))));
		return copy(tree, nodes);
	}

	private static DialogueTree copy(DialogueTree tree, LinkedHashMap<String, DialogueNode> nodes) {
		return new DialogueTree(tree.speakerName(), tree.speakerIcon(), tree.startNodeId(), nodes,
				tree.entityId(), tree.theme(), tree.presentation());
	}
}
