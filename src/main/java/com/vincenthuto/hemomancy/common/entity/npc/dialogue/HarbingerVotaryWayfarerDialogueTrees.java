package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.inquiry.ItemInquiryRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class HarbingerVotaryWayfarerDialogueTrees {
	private static final ResourceLocation VOTARY_ICON = Hemomancy.rloc(
			"textures/entity/npc/harbinger/harbinger_votary_wayfarer/harbinger_votary_wayfarer.png");
	private static final String SPEAKER = "entity.hemomancy.harbinger_votary_wayfarer";

	private HarbingerVotaryWayfarerDialogueTrees() {
	}

	public static DialogueTree forDegree(int degree, int entityId) {
		if (degree <= 0) {
			return basic(entityId, false, "uninitiated",
					"hemomancy.votary_wayfarer.uninitiated.line1",
					"hemomancy.votary_wayfarer.uninitiated.line2");
		}
		if (degree < 5) {
			return basic(entityId, true, "peer",
					"hemomancy.votary_wayfarer.peer.line1",
					"hemomancy.votary_wayfarer.peer.line2");
		}
		return basic(entityId, true, "senior",
				"hemomancy.votary_wayfarer.senior.line1",
				"hemomancy.votary_wayfarer.senior.line2");
	}

	public static DialogueTree purifying(int entityId) {
		return basic(entityId, false, "purifying",
				"hemomancy.votary_wayfarer.purifying.line1",
				"hemomancy.votary_wayfarer.purifying.line2");
	}

	public static DialogueTree clarity(int entityId) {
		return basic(entityId, false, "clarity",
				"hemomancy.votary_wayfarer.clarity.line1",
				"hemomancy.votary_wayfarer.clarity.line2");
	}

	/** {@code whales}: a Harbinger's tree, where the Wayfarer also repeats what the captain says about the whales. */
	private static DialogueTree basic(int entityId, boolean whales, String rootId, String... lines) {
		List<DialogueOption> root = new ArrayList<>(List.of(
				new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_voyage", "voyage", null).withLore(),
				new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_fear", "fear", null).withLore()));
		if (whales) root.add(new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_whales", "whales", null).withLore());
		root.add(new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_item", "item_hint", null));
		root.add(new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.leave", null, null));
		DialogueTree.Builder tree = DialogueTree.builder(SPEAKER, VOTARY_ICON, entityId)
				.addNode(new DialogueNode(rootId, List.of(lines), root))
				.addNode(new DialogueNode("voyage", List.of(
						"hemomancy.votary_wayfarer.voyage.line1",
						"hemomancy.votary_wayfarer.voyage.line2"
				), List.of(
						new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_fear", "fear", null).withLore(),
						new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.leave", null, null)
				)))
				.addNode(new DialogueNode("fear", List.of(
						"hemomancy.votary_wayfarer.fear.line1",
						"hemomancy.votary_wayfarer.fear.line2"
				), List.of(
						new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_voyage", "voyage", null).withLore(),
						new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.leave", null, null)
				)))
				.addNode(itemHintNode());
		if (whales) tree.addNode(new DialogueNode("whales", List.of(
				"hemomancy.votary_wayfarer.whales.line1",
				"hemomancy.votary_wayfarer.whales.line2"
		), List.of(
				new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.ask_about_voyage", "voyage", null).withLore(),
				new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.leave", null, null)
		)));
		return tree.build();
	}

	private static DialogueNode itemHintNode() {
		return new DialogueNode("item_hint", List.of(
				"hemomancy.votary_wayfarer.item_hint"
		), List.of(
				new DialogueOption("hemomancy.dialogue.votary_wayfarer.option.leave", null, null)
		));
	}
}
