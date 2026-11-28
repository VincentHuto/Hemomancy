package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationRankGates;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFormDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A kit's gestures as tooltip rows (closing pass), the one way the Reliquary and the radial print them: one row per
 * gesture, "Quick release · Cryogenic Pulse: a burst of frost round you", the input named once and a second memory on
 * the same input on an "or" row beneath it. A row is lit when its memory is known and unlocked; dim, it gives the Degree
 * the memory is learned at and, for a family form, the mastery level it needs. Names no manipulation. Safe on both sides.
 */
public final class GestureLines {
	private GestureLines() {
	}

	/** {@code rows} as tooltip lines for {@code player}, in the order declared. */
	public static List<Component> of(Player player, List<MovesetGesture> rows) {
		List<Component> lines = new ArrayList<>(rows.size());
		MovesetGesture.Gesture last = null;
		for (MovesetGesture row : rows) {
			BloodManipulation owner = ManipulationInit.getByName(row.ownerId());
			if (owner == null) continue;
			boolean lit = Moveset.knows(player, owner);
			Component name = owner.getDisplayName().copy().withStyle(lit ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY);
			Component what = lit ? Component.translatable(row.lineKey()).withStyle(ChatFormatting.GRAY) : locked(owner);
			MutableComponent line = row.gesture() == last
					? Component.translatable("moveset.hemomancy.gesture_row.or", name, what)
					: Component.translatable("moveset.hemomancy.gesture_row",
							Component.translatable(row.gesture().langKey()).withStyle(lit ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY),
							name, what);
			lines.add(line.withStyle(ChatFormatting.DARK_GRAY));
			last = row.gesture();
		}
		return lines;
	}

	/** "Degree 5, mastery 4" for a family form, else "Degree 3". */
	private static Component locked(BloodManipulation owner) {
		int degree = ManipulationRankGates.minDegreeFor(owner);
		Optional<ManipulationFormDefinition> form = ManipulationFamilyRegistry.form(owner.getName());
		return (form.isPresent()
				? Component.translatable("moveset.hemomancy.gesture_locked.form", degree, form.get().requiredLevel())
				: Component.translatable("moveset.hemomancy.gesture_locked", degree)).withStyle(ChatFormatting.DARK_GRAY);
	}
}
