package com.vincenthuto.hemomancy.common.manipulation.moveset;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * One way a kit's slot is played (blood moveset, stage 3, closing pass): the input ({@link Gesture}), the memory that
 * answers it and pays for it, and a lang key for one short line saying what it does. A kit declares its gestures beside
 * its moves ({@link MovesetKit.Builder#gesture}); the Reliquary, the radial and the HUD read them through
 * {@link Moveset#gestures} so they show a family the way it plays. Two gestures of one slot may share an input: the
 * later answers in the earlier's place once its memory is known (Guided Blood Shot after the plain shot), or under its
 * own condition, which its line names. Names no manipulation.
 */
public record MovesetGesture(MovesetSlot slot, Gesture gesture, String ownerId, String lineKey) {
	/** The inputs a slot can be played with. Each belongs to the slots it can be made in. */
	public enum Gesture {
		/** A left click. */
		TAP(MovesetSlot.LIGHT),
		/** A left click soon after the last: the second or third of a string. */
		TAP_AGAIN(MovesetSlot.LIGHT),
		/** The held key let go inside the quick-release window. */
		QUICK_RELEASE(MovesetSlot.HEAVY, MovesetSlot.GUARD),
		/** The key held. */
		HOLD(MovesetSlot.HEAVY, MovesetSlot.GUARD),
		/** The key let go after a hold. */
		RELEASE(MovesetSlot.HEAVY, MovesetSlot.GUARD),
		/** The hold brought to its full charge (and let go there, where the line says so). */
		FULL_CHARGE(MovesetSlot.HEAVY, MovesetSlot.GUARD),
		/** The attack button during the hold. */
		ACCENT(MovesetSlot.HEAVY, MovesetSlot.GUARD),
		/** The movement key pressed. */
		PRESS(MovesetSlot.MOVE),
		/** The movement key pressed looking up. */
		PRESS_UP(MovesetSlot.MOVE),
		/** The movement key pressed while sneaking. */
		PRESS_SNEAKING(MovesetSlot.MOVE),
		/** The movement key pressed walking backward. */
		PRESS_BACK(MovesetSlot.MOVE),
		/** The movement key pressed again inside the move's window: the next leg of a chain. */
		PRESS_AGAIN(MovesetSlot.MOVE),
		/** The movement key held. */
		KEY_HOLD(MovesetSlot.MOVE);

		private final Set<MovesetSlot> slots;

		Gesture(MovesetSlot first, MovesetSlot... rest) {
			this.slots = EnumSet.of(first, rest);
		}

		/** Whether this input can be made in {@code slot}. */
		public boolean fits(MovesetSlot slot) {
			return slots.contains(slot);
		}

		/** Whether this is a press of the movement key (any of its kinds), not its hold. */
		public boolean press() {
			return this == PRESS || this == PRESS_UP || this == PRESS_SNEAKING || this == PRESS_BACK || this == PRESS_AGAIN;
		}

		/** The lower-case id used in lang keys. */
		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** The input's short name, as the Reliquary and the radial print it. */
		public String langKey() {
			return "moveset.hemomancy.gesture." + id();
		}
	}

	public MovesetGesture {
		if (slot == null || gesture == null || ownerId == null || ownerId.isBlank() || lineKey == null || lineKey.isBlank()) {
			throw new IllegalArgumentException("a gesture needs a slot, an input, an owner and a line");
		}
		if (!gesture.fits(slot)) throw new IllegalArgumentException(gesture + " cannot be made in the " + slot + " slot");
	}
}
