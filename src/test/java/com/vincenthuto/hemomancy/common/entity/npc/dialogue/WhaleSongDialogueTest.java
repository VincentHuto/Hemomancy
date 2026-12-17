package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import com.vincenthuto.hemomancy.common.entity.npc.dialogue.WhaleSongDialogue.View;
import com.vincenthuto.hemomancy.support.EnglishText;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The whale lore and the Long Dive in dialogue (2026-12-10): the Voyager's whale topic, the offer, the hand-in only when
 * it would be taken, the atonement and the replacement, the Mnemonist's tithe only for the marked, and no line that
 * calls the shared mind a hivemind.
 */
final class WhaleSongDialogueTest {
	private static final View NONE = new View(false, false, false, false, false, false, false, false);

	private static View view(boolean canOffer, boolean accepted, boolean recorded, boolean heard, boolean charmEarned,
			boolean drowning, boolean hasCharm, boolean carriesSong) {
		return new View(canOffer, accepted, recorded, heard, charmEarned, drowning, hasCharm, carriesSong);
	}

	private static DialogueTree voyager(View view) {
		return WhaleSongDialogue.withLongDive(WhaleSongDialogue.withWhales(HarbingerVoyagerDialogueTrees.forDegree(3, 7)), view);
	}

	private static DialogueTree mnemonist(View view, boolean canPay) {
		DialogueTree base = DialogueTree.builder("entity.hemomancy.harbinger_mnemonist",
						com.vincenthuto.hemomancy.Hemomancy.rloc("textures/gui/mystery_speaker.png"), 9)
				.addNode(new DialogueNode("root", List.of("hemomancy.mnemonist.crude_memories.line1"), List.of(
						new DialogueOption("hemomancy.dialogue.mnemonist.option.leave", null, null))))
				.build();
		return WhaleSongDialogue.withMnemonistTithe(base, view, canPay);
	}

	private static Set<String> events(DialogueTree tree) {
		Set<String> events = new TreeSet<>();
		for (DialogueNode node : tree.nodes().values()) {
			for (DialogueOption option : node.options()) if (option.eventId() != null) events.add(option.eventId());
		}
		return events;
	}

	private static List<String> keys(DialogueTree tree) {
		List<String> keys = new ArrayList<>();
		for (DialogueNode node : tree.nodes().values()) {
			keys.addAll(node.lines());
			for (DialogueOption option : node.options()) keys.add(option.text());
		}
		return keys;
	}

	private static boolean handsIn(View view) {
		return events(voyager(view)).contains(WhaleSongDialogue.VOYAGER_HAND_IN);
	}

	@Test
	void theWhaleTopicIsALoreCardWithItsSubjects() {
		DialogueTree tree = voyager(NONE);
		DialogueOption topic = tree.getStartNode().options().stream()
				.filter(option -> "whales".equals(option.nextNodeId())).findFirst().orElse(null);
		assertNotNull(topic, "the Voyager's hub has no whale topic");
		assertTrue(topic.presentation().lore(), "the whale topic is not a lore card");
		for (String node : List.of("whales", "whales_songs", "whales_ambergris", "whales_harpoon", "whales_sin", "whales_adrift")) {
			assertNotNull(tree.getNode(node), "the whale topic has no " + node + " node");
		}
		String adrift = String.join(" ", tree.getNode("whales_adrift").lines().stream().map(EnglishText::of).toList());
		assertTrue(adrift.contains("seabirds"), "the belief is not set beside the seabirds: " + adrift);
	}

	@Test
	void theOfferAppearsOnlyWhenAVoyagerMayOfferIt() {
		assertTrue(events(voyager(view(true, false, false, false, false, false, false, false)))
				.contains(WhaleSongDialogue.VOYAGER_ACCEPT), "a player who may take the Long Dive is not offered it");
		assertFalse(events(voyager(NONE)).contains(WhaleSongDialogue.VOYAGER_ACCEPT), "the Long Dive was offered unasked");
		assertFalse(events(voyager(view(false, true, false, false, false, false, false, false)))
				.contains(WhaleSongDialogue.VOYAGER_ACCEPT), "the Long Dive was offered again once taken");
		assertNull(voyager(NONE).getNode("long_dive"), "a player with no part in the Long Dive sees it");
	}

	@Test
	void theHandInIsOfferedOnlyWhenTheVoyagerWouldTakeIt() {
		assertTrue(handsIn(view(false, true, true, true, false, false, false, true)), "a finished Long Dive has no hand-in");
		assertFalse(handsIn(view(false, true, true, true, false, false, false, false)), "a hand-in with no song on the player");
		assertFalse(handsIn(view(false, true, true, false, false, false, false, true)), "a hand-in before the song was heard");
		assertFalse(handsIn(view(false, true, false, false, false, false, false, true)), "a hand-in before the song was recorded");
		assertTrue(handsIn(view(false, true, true, false, true, true, false, true)), "a marked player's fresh song is not taken");
		assertFalse(handsIn(view(false, true, false, false, true, true, false, true)), "a marked player's stale song is taken");
		assertTrue(handsIn(view(false, true, true, false, true, false, false, true)), "a lost charm is not replaced");
		assertFalse(handsIn(view(false, true, true, false, true, false, true, true)), "a charm still held is replaced");
		assertFalse(handsIn(view(false, true, true, true, true, false, true, true)), "the quest is handed in twice");
	}

	@Test
	void aMarkedPlayerIsToldWhatToBringAndScoldedOnlyWhenAtoning() {
		DialogueTree bring = voyager(view(false, true, false, false, true, true, false, false));
		String told = String.join(" ", bring.getNode("long_dive").lines().stream().map(EnglishText::of).toList());
		assertTrue(told.contains("Ambergris Cylinder"), "a marked player is not told to bring a cylinder: " + told);
		DialogueTree atone = voyager(view(false, true, true, false, true, true, false, true));
		DialogueNode atoned = atone.getNode("long_dive_atoned");
		assertNotNull(atoned, "the atonement has no scene");
		String scene = String.join(" ", atoned.lines().stream().map(EnglishText::of).toList());
		assertTrue(scene.contains("worth it") && scene.contains("careful"), "the atonement scene reads: " + scene);
		DialogueTree replace = voyager(view(false, true, true, false, true, false, false, true));
		DialogueNode replaced = replace.getNode("long_dive_replaced");
		assertNotNull(replaced, "the replacement has no scene");
		String kind = String.join(" ", replaced.lines().stream().map(EnglishText::of).toList());
		assertFalse(kind.contains("careful") || kind.contains("worth it"), "the replacement scolds: " + kind);
	}

	@Test
	void theTitheIsOnlyForTheMarkedAndRefusesWithoutAnEventWhenShort() {
		assertNull(mnemonist(NONE, true).getNode("drowning_tithe"), "an unmarked player sees the tithe");
		View marked = view(false, true, false, false, true, true, false, false);
		DialogueTree payable = mnemonist(marked, true);
		assertNotNull(payable.getNode("drowning_tithe"), "a marked player has no tithe topic");
		assertTrue(events(payable).contains(WhaleSongDialogue.MNEMONIST_TITHE), "the tithe carries no event");
		String price = String.join(" ", payable.getNode("drowning_tithe").lines().stream().map(EnglishText::of).toList());
		assertTrue(price.contains("1,500 mL") && price.contains("Mnemonic Ambergris"), "the tithe's price is not stated: " + price);
		DialogueTree shortTree = mnemonist(marked, false);
		assertFalse(events(shortTree).contains(WhaleSongDialogue.MNEMONIST_TITHE), "a player short of the tithe can pay it");
		DialogueOption pay = shortTree.getNode("drowning_tithe").options().stream()
				.filter(option -> option.nextNodeId() != null).findFirst().orElse(null);
		assertNotNull(pay, "a player short of the tithe is not shown the option");
		assertNotNull(shortTree.getNode(pay.nextNodeId()), "the refusal has no line");
	}

	@Test
	void noLineCallsTheSharedMindAHivemind() {
		List<DialogueTree> trees = List.of(voyager(NONE), voyager(view(true, false, false, false, false, false, false, false)),
				voyager(view(false, true, false, false, false, false, false, false)),
				voyager(view(false, true, true, false, false, false, false, false)),
				voyager(view(false, true, true, true, false, false, false, true)),
				voyager(view(false, true, false, false, true, true, false, false)),
				voyager(view(false, true, true, false, true, true, false, true)),
				voyager(view(false, true, false, false, true, false, false, false)),
				voyager(view(false, true, true, false, true, false, false, true)),
				mnemonist(view(false, true, false, false, true, true, false, false), true),
				mnemonist(view(false, true, false, false, true, true, false, false), false),
				HarbingerVotaryWayfarerDialogueTrees.forDegree(3, 4), HarbingerVotaryWayfarerDialogueTrees.forDegree(6, 4));
		// Every key these trees can show, quoted as a source would name it (a test may not read mod source here).
		StringBuilder shown = new StringBuilder();
		for (DialogueTree tree : trees) for (String key : keys(tree)) shown.append('"').append(key).append("\" ");
		for (String word : List.of("hivemind", "hive mind", "Hivemind", "Hive mind")) {
			SourceAssertions.assertNotShowsEnglish("whale lines", shown.toString(), word);
		}
		for (DialogueTree tree : trees) {
			for (String key : keys(tree)) {
				String english = EnglishText.of(key).toLowerCase(Locale.ROOT);
				assertFalse(english.contains("hivemind") || english.contains("hive mind"), key + " says hivemind");
				assertFalse(english.contains("humour"), key + " spells humour");
			}
		}
		assertNotNull(HarbingerVotaryWayfarerDialogueTrees.forDegree(3, 4).getNode("whales"), "the Wayfarer has no whale lines");
		assertEquals(null, HarbingerVotaryWayfarerDialogueTrees.purifying(4).getNode("whales"), "the purifying Wayfarer has whale lines");
	}
}
