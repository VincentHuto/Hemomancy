package com.vincenthuto.hemomancy.common.manipulation.moveset;

/**
 * How the Living Staff is held (blood moveset, stage 1). The weapon grip is the moveset: light, heavy, guard and
 * movement. The open grip is the two verbs. Player state beside the active verb, saved with it; Y flips it while the
 * Staff is in the main hand.
 */
public enum StaffGrip {
	WEAPON,
	OPEN;

	/** The grip a new player, or an unreadable save, holds the Staff in. */
	public static final StaffGrip DEFAULT = WEAPON;

	public StaffGrip other() {
		return this == WEAPON ? OPEN : WEAPON;
	}

	public String langKey() {
		return "moveset.hemomancy.grip." + name().toLowerCase(java.util.Locale.ROOT);
	}

	/** The grip saved under {@code name}, or the default when the name is blank or unknown. */
	public static StaffGrip byName(String name) {
		for (StaffGrip grip : values()) {
			if (grip.name().equalsIgnoreCase(name)) return grip;
		}
		return DEFAULT;
	}
}
