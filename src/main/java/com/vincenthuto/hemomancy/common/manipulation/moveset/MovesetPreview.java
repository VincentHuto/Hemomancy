package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The whole moveset a heavy family (or a weapon form) would give if it were the active one (blood moveset, stage 3), for
 * the Staff Cradle and the radial's slice tooltip: for each slot, the move it is built to answer with (the entry's own kit move, else its
 * Temper's school move, else plain blood's) and what answers until that move is learned. A weapon form's clicks are the
 * weapon's own, as is its guard when its item keeps its sneak-use. The live answer, for the active entry, is
 * {@link Moveset#answering}; this reads the same layers in the same order without needing the entry selected. Names no
 * manipulation and no Temper. Safe on both sides; for the local player only, since an onlooker knows nothing here.
 */
public final class MovesetPreview {
	private MovesetPreview() {
	}

	/** Where a slot's answer comes from. */
	public enum Source {
		/** The entry's own kit. */
		FAMILY,
		/** The school move of the entry's Temper. */
		SCHOOL,
		/** Plain blood's base move. */
		PLAIN,
		/** A weapon form's own click or sneak-use. */
		WEAPON
	}

	/** One answer: its source, the memory that owns it (the form itself for {@code WEAPON}) and whether it is known. */
	public record Answer(Source source, @Nullable BloodManipulation owner, boolean known) {
	}

	/**
	 * {@code slot}'s answer for the entry: {@code designed} is the first move in answer order, learned or not, and
	 * {@code now} the one that answers today, which is {@code designed} once it is known.
	 */
	public record Fill(MovesetSlot slot, Answer designed, Answer now) {
		/** The designed move is still to be learned, and something further down answers meanwhile. */
		public boolean waiting() {
			return !designed.equals(now);
		}
	}

	/** The four slots, in {@link MovesetSlot} order, as {@code entry} would answer them for {@code player}. */
	public static List<Fill> of(Player player, BloodManipulation entry) {
		BloodManipulation registered = entry == null ? null : ManipulationInit.getByName(entry.getName());
		return of(player, temper(registered).orElse(null), registered);
	}

	/**
	 * The four slots as the Staff Cradle would set them: {@code temper} active (or none, for plain blood) with
	 * {@code heavy} as its heavy family (or none, for plain blood's whip). A family should be of {@code temper}.
	 */
	public static List<Fill> of(Player player, @Nullable EnumBloodTemper temper, @Nullable BloodManipulation heavy) {
		BloodManipulation registered = heavy == null ? null : ManipulationInit.getByName(heavy.getName());
		List<Fill> fills = new ArrayList<>(MovesetSlot.values().length);
		for (MovesetSlot slot : MovesetSlot.values()) fills.add(fill(player, registered, temper, slot));
		return fills;
	}

	/** The Temper whose school moves fill what {@code entry}'s own kit leaves empty: its primary Temper. */
	public static Optional<EnumBloodTemper> temper(BloodManipulation entry) {
		return entry == null ? Optional.empty() : Optional.ofNullable(entry.getTend());
	}

	private static Fill fill(Player player, @Nullable BloodManipulation entry, @Nullable EnumBloodTemper temper, MovesetSlot slot) {
		boolean form = entry != null && entry.getKeyPress() == KeyPress.WEAPON_FORM;
		if (form && (slot == MovesetSlot.LIGHT || slot == MovesetSlot.HEAVY || slot == MovesetSlot.GUARD && !formGuards(entry))) {
			Answer own = new Answer(Source.WEAPON, entry, true);
			return new Fill(slot, own, own);
		}
		List<Answer> layers = new ArrayList<>(3);
		// A form is the family and has no kit; its slots past the weapon's own are its Temper's.
		if (entry != null && !form) familyOwner(entry, slot).ifPresent(owner -> layers.add(answer(player, Source.FAMILY, owner)));
		if (slot != MovesetSlot.HEAVY) {
			Optional.ofNullable(temper).flatMap(active -> Moveset.schoolOwner(active, slot))
					.filter(owner -> owner.getKit().filter(kit -> kit.fills(slot)).isPresent())
					.ifPresent(owner -> layers.add(answer(player, Source.SCHOOL, owner)));
		}
		Optional<BloodManipulation> plain = slot == MovesetSlot.MOVE ? Moveset.moveOwner(MovePart.RUSH) : Moveset.baseOwner(slot);
		// Plain blood always answers: the guard's block and the rush need nothing learned to stand, only to pay.
		Answer base = new Answer(Source.PLAIN, plain.orElse(null), plain.filter(owner -> Moveset.knows(player, owner)).isPresent());
		layers.add(base);
		Answer now = layers.stream().filter(Answer::known).findFirst().orElse(base);
		return new Fill(slot, layers.get(0), now);
	}

	/** The memory that owns {@code entry}'s own move in {@code slot}: a held move's paying owner, else the entry. */
	private static Optional<BloodManipulation> familyOwner(BloodManipulation entry, MovesetSlot slot) {
		Optional<MovesetKit> kit = entry.getKit().filter(found -> found.fills(slot));
		if (kit.isEmpty()) return Optional.empty();
		if (slot == MovesetSlot.HEAVY || slot == MovesetSlot.GUARD) {
			return kit.get().held(slot).map(move -> ManipulationInit.getByName(move.ownerId()));
		}
		return Optional.of(entry);
	}

	private static Answer answer(Player player, Source source, BloodManipulation owner) {
		return new Answer(source, owner, Moveset.knows(player, owner));
	}

	/** Whether the form's item gives its sneak-use to the guard, as {@link Moveset#formGuards} decides for the held one. */
	private static boolean formGuards(BloodManipulation form) {
		return !(LivingStaffWeaponFormHelper.itemForForm(form.getName()) instanceof KeepsItsSneakUse);
	}
}
