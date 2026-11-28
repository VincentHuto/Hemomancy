package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.damage.SchoolState;

import java.util.List;

/**
 * Where the school-state icons sit over a body: a row of 16-pixel icons side by side, centred on the body, each with
 * its level as a Roman numeral on its bottom right corner. Everything here is in icon pixels; {@link #PIXEL} is what
 * one of them measures in the world.
 */
public final class SchoolStateIconLayout {
	/** An icon is this many pixels square. */
	public static final int ICON = 16;
	/** Pixels between two icons. */
	public static final int GAP = 2;
	/** One icon pixel in blocks: an icon is a third of a block wide. */
	public static final float PIXEL = 1.0F / 48.0F;
	/** The mob-effect textures are 18 pixels square with the art inside a 1-pixel margin; the icon is the 16 within. */
	public static final int SOURCE = 18;
	public static final int SOURCE_MARGIN = 1;
	/** A numeral cell in the numeral strip: glyph and outline, set against the cell's right and bottom edges. */
	public static final int NUMERAL_WIDTH = 9;
	public static final int NUMERAL_HEIGHT = 7;
	/** The numeral cell overhangs the icon's corner by this much, so it reads as a tag on it. */
	public static final int NUMERAL_OVERHANG = 1;
	/** The highest numeral in the strip: V. */
	public static final int NUMERALS = 5;
	/** Icons are drawn for bodies within this many blocks. */
	public static final double RANGE = 32.0D;
	/** How far over the body's nameplate point the row's lower edge floats: where a name would be drawn. */
	public static final double LIFT = 0.5D;
	/** A body that shows a name carries the row above it. */
	public static final double NAME_LIFT = 0.3D;
	/** A state in its last ticks fades over this long. */
	public static final int FADE_TICKS = 10;

	/**
	 * The states that get an icon, left to right: one per school. Veiled is the caster's own concealment and is never
	 * pointed at.
	 */
	public static final List<SchoolState> ORDER = List.of(SchoolState.PRESSURE, SchoolState.NECROSIS,
			SchoolState.LODESTONE, SchoolState.SEARING, SchoolState.RIME, SchoolState.DISRUPTED,
			SchoolState.ILLUMINATED, SchoolState.OBSCURED);

	private SchoolStateIconLayout() {
	}

	/** The width of a row of {@code count} icons. */
	public static int rowWidth(int count) {
		return count <= 0 ? 0 : count * ICON + (count - 1) * GAP;
	}

	/** The left edge of icon {@code index} in a row of {@code count}, measured from the row's centre. */
	public static float left(int index, int count) {
		return -rowWidth(count) / 2.0F + index * (ICON + GAP);
	}

	/**
	 * The number the icon of {@code state} prints: its level, except Lodestone, whose level is always one and which
	 * prints the needles lodged in the body instead (blood moveset, stage 3; up to V in a full Edacious set). Lodestone
	 * with no needle (laid by a hit that lodges none) prints its level.
	 */
	public static int shown(SchoolState state, int levels, int needles) {
		return state == SchoolState.LODESTONE && needles > 0 ? needles : levels;
	}

	/** Which cell of the numeral strip shows {@code levels}: 0 for I up to 4 for V. */
	public static int numeral(int levels) {
		return Math.clamp(levels, 1, NUMERALS) - 1;
	}

	/** How opaque an icon is with {@code ticksLeft} of its state remaining. */
	public static float alpha(double ticksLeft) {
		return (float) Math.clamp(ticksLeft / FADE_TICKS, 0.0D, 1.0D);
	}

	/**
	 * How high over a body's feet the row's lower edge sits, from the height of its nameplate point (a horse's is
	 * above its raised head, not at the top of its hitbox).
	 */
	public static double height(double nameplateHeight, boolean named) {
		return nameplateHeight + LIFT + (named ? NAME_LIFT : 0.0D);
	}
}
