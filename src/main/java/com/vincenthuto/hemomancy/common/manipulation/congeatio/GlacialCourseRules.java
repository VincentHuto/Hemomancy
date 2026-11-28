package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The Glacial Course, Congeatio's movement key (blood moveset, stage 3), as plain numbers. The press drops the caster
 * into a slide along the ground that keeps its momentum, steers toward the walking input, freezes the water it crosses
 * and chills whoever it passes; a Set body is a springboard. Held with nothing for plain blood's latch in reach, the
 * slide paves its own ice ahead over water and short gaps at the feet's level, a pulse at a time. The R cast lays a wide
 * bridge. Both sides read these: the owner's client carries the glide, the server pays, lays and strikes.
 */
public final class GlacialCourseRules {
	/** The slide's first speed, in blocks a tick, along the walking input (the look with none). */
	public static final double IMPULSE = 1.05D;
	/** The share of its speed the glide keeps each tick (vanilla ground keeps about 0.55). */
	public static final double KEEP = 0.94D;
	/** The most the glide turns toward the walking input in a tick. */
	public static final double STEER_DEGREES = 6.0D;
	/** Ticks the glide runs after the press when the key is not held. */
	public static final int GLIDE_TICKS = 16;
	/** Ticks from the press a held course may run at most. */
	public static final int HOLD_MAX_TICKS = 100;
	/** While held, the speed never falls below this until {@link #FLOOR_FULL_TICKS}, then fades to nothing by the end. */
	public static final double FLOOR_SPEED = 0.4D;
	public static final int FLOOR_FULL_TICKS = 40;
	/** Blood the press costs, and the press started on Frozen Cruor. Its Temper band is read over the glide. */
	public static final double PRESS_ML = 20.0D, PRESS_ON_ICE_ML = 5.0D;
	/** Blood a paving pulse costs and the ticks between pulses (24 mL a second). */
	public static final double PULSE_ML = 6.0D;
	public static final int PULSE_CADENCE = 5;
	/** Ordinary uses are credited one every this many paid pulses (a second of paving). */
	public static final int PULSES_PER_CREDIT = 4;
	/** How long the ice a course lays stands. */
	public static final int ICE_TICKS = 60;
	/** Air cells a course may pave over; water is not capped. */
	public static final int AIR_CAP = 16;
	/** How far round the caster's box a passed body is touched. */
	public static final double BODY_REACH = 0.5D;
	/** The Rime a passed body takes and how long it lasts, and the shove out of the path. */
	public static final int RIME_LEVELS = 1, RIME_TICKS = 120;
	public static final double SHOVE = 0.5D;
	/** A kick off a Set body: its damage before Crimson Mastery and the push it takes along the slide. */
	public static final float KICK_DAMAGE = 2.0F;
	public static final double KICK_PUSH = 0.8D;
	/** The ice is laid this many ticks of travel ahead, plus the round trip: the server sees the feet late. */
	public static final double LEAD_TICKS = 2.0D, MS_PER_TICK = 50.0D;
	/** The caster's half-width, and the step the crossed cells are sampled at. */
	public static final double HALF_WIDTH = 0.3D, CROSS_STEP = 0.25D;
	/** The R cast's bridge: three wide, up to twelve along the look, standing thirty seconds. */
	public static final int BRIDGE_HALF_WIDTH = 1, BRIDGE_LENGTH = 12, BRIDGE_TICKS = 600;
	/** A walking input shorter than this is none. */
	public static final double MIN_INPUT = 1.0E-4D;
	/** How far ahead of the box the server feels for a wall, and the least motion a tick it reads as the feet moving. */
	public static final double WALL_PROBE = 0.3D, MOVING = 0.05D;
	/** The lift a kicked-off body takes with its push. */
	public static final double KICK_LIFT = 0.1D;

	/** What a cell ahead holds, for laying. */
	public enum Cell {
		AIR, WATER_SOURCE, LAVA, OTHER
	}

	private GlacialCourseRules() {
	}

	// ── The press ──

	/**
	 * Whether the press is the course's: on ground, or a hop off a bank (the feet cell air over a water source). A
	 * swimmer and a body airborne over neither get the plain rush.
	 */
	public static boolean takesPress(boolean onGround, boolean feetInWater, boolean feetCellAir, boolean waterSourceBelow) {
		if (feetInWater) return false;
		return onGround || (feetCellAir && waterSourceBelow);
	}

	/** What the press costs before the ledger. */
	public static double pressPrice(boolean onFrozenCruor) {
		return onFrozenCruor ? PRESS_ON_ICE_ML : PRESS_ML;
	}

	/** The slide's heading: the walking input laid flat, else the look laid flat; zero looking straight down or up. */
	public static Vec3 heading(Vec3 input, Vec3 look) {
		Vec3 flat = flat(input);
		if (flat.lengthSqr() < MIN_INPUT * MIN_INPUT) flat = flat(look);
		return flat.lengthSqr() < MIN_INPUT * MIN_INPUT ? Vec3.ZERO : flat.normalize();
	}

	// ── The glide ──

	/**
	 * The speed one tick on: {@link #KEEP} of what it had ({@code last}, or {@code current} when something pushed it
	 * faster, a kick-off or a jump), and while held never under the paving floor.
	 */
	public static double nextSpeed(double last, double current, int ticks, boolean held) {
		double kept = KEEP * Math.max(last, current);
		return held ? Math.max(kept, floor(ticks)) : kept;
	}

	/** The held course's least speed {@code ticks} after the press: the floor to tick 40, falling to nothing by 100. */
	public static double floor(int ticks) {
		if (ticks <= FLOOR_FULL_TICKS) return FLOOR_SPEED;
		if (ticks >= HOLD_MAX_TICKS) return 0.0D;
		return FLOOR_SPEED * (HOLD_MAX_TICKS - ticks) / (double) (HOLD_MAX_TICKS - FLOOR_FULL_TICKS);
	}

	/** Whether the course still runs {@code ticks} after the press: the glide's ticks, or held, the hold's. */
	public static boolean continues(int ticks, boolean held) {
		return ticks <= (held ? HOLD_MAX_TICKS : GLIDE_TICKS);
	}

	/**
	 * The heading turned toward {@code want} (the walking input, or the look with none) by at most
	 * {@link #STEER_DEGREES}; unchanged when {@code want} is nothing.
	 */
	public static Vec3 steer(Vec3 heading, Vec3 want) {
		Vec3 from = flat(heading), to = flat(want);
		if (to.lengthSqr() < MIN_INPUT * MIN_INPUT) return from.lengthSqr() < MIN_INPUT * MIN_INPUT ? Vec3.ZERO : from.normalize();
		if (from.lengthSqr() < MIN_INPUT * MIN_INPUT) return to.normalize();
		double a = Math.atan2(from.z, from.x), b = Math.atan2(to.z, to.x);
		double turn = Math.atan2(Math.sin(b - a), Math.cos(b - a));
		double cap = Math.toRadians(STEER_DEGREES);
		double angle = a + Math.max(-cap, Math.min(cap, turn));
		return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
	}

	/** How far an unheld glide carries on flat ground: the impulse, then each glide tick's kept speed. */
	public static double glideDistance() {
		double speed = IMPULSE, distance = IMPULSE;
		for (int tick = 1; tick <= GLIDE_TICKS; tick++) {
			speed = nextSpeed(speed, 0.0D, tick, false);
			distance += speed;
		}
		return distance;
	}

	// ── Laying ahead ──

	/** How far ahead of the feet the server lays, at {@code speed} and a round trip of {@code pingMs}. */
	public static double lead(double speed, int pingMs) {
		return Math.max(0.0D, speed) * (LEAD_TICKS + Math.max(0, pingMs) / MS_PER_TICK);
	}

	/**
	 * The cells (x, z) the caster's box crosses from {@code feet} along {@code velocity} (laid flat) for {@code lead}
	 * blocks, the box's corners sampled every {@link #CROSS_STEP} so a diagonal leaves no corner gap. In crossing order,
	 * each once.
	 */
	public static List<long[]> crossed(Vec3 feet, Vec3 velocity, double lead) {
		Set<Long> seen = new LinkedHashSet<>();
		List<long[]> cells = new ArrayList<>();
		Vec3 flat = flat(velocity);
		Vec3 along = flat.lengthSqr() < MIN_INPUT * MIN_INPUT ? Vec3.ZERO : flat.normalize();
		int steps = along == Vec3.ZERO ? 0 : (int) Math.ceil(Math.max(0.0D, lead) / CROSS_STEP);
		for (int step = 0; step <= steps; step++) {
			double s = Math.min(lead, step * CROSS_STEP);
			double x = feet.x + along.x * s, z = feet.z + along.z * s;
			for (double dx : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
				for (double dz : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
					long cx = (long) Math.floor(x + dx), cz = (long) Math.floor(z + dz);
					if (seen.add(BlockPos.asLong((int) cx, 0, (int) cz))) cells.add(new long[] {cx, cz});
				}
			}
		}
		return cells;
	}

	/**
	 * The level the course lays at: the block under the feet now, never above the level it started at (the course never
	 * climbs).
	 */
	public static int layY(double feetY, int startLayY) {
		return Math.min((int) Math.floor(feetY - 1.0E-3D), startLayY);
	}

	/** Whether a cell may take ice: water always, open air only while paving. Never lava, never anything else. */
	public static boolean mayLay(Cell cell, boolean paving) {
		return cell == Cell.WATER_SOURCE || (paving && cell == Cell.AIR);
	}

	/** Whether another air cell may be paved after {@code airLaid}. */
	public static boolean airAllowed(int airLaid) {
		return airLaid < AIR_CAP;
	}

	// ── The hold ──

	/** Whether the hold is the course's: its slide still runs and plain blood's latch would take nothing. */
	public static boolean holdTakes(boolean gliding, MoveRules.Latch plainLatch) {
		return gliding && plainLatch == MoveRules.Latch.NONE;
	}

	/**
	 * Whether a paving pulse is free of blood: the feet stand on Frozen Cruor this course did not lay (an earlier road, a
	 * rampart top, a frozen pond) and the pulse lays no new cell. It still burns its Temper.
	 */
	public static boolean freePulse(boolean feetOnCruor, boolean laidByThisCourse, boolean laysNewCell) {
		return feetOnCruor && !laidByThisCourse && !laysNewCell;
	}

	/** What a paving pulse costs before the ledger. */
	public static double pulsePrice(boolean free) {
		return free ? 0.0D : PULSE_ML;
	}

	/** Ordinary uses the {@code pulse}th paid pulse (from 1) credits. */
	public static int creditedUses(int pulse) {
		return pulse > 0 && pulse % PULSES_PER_CREDIT == 0 ? 1 : 0;
	}

	// ── Bodies ──

	/** Whether a passed body is a springboard: Set. */
	public static boolean kicksOff(int rimeLevels) {
		return RimeSet.set(rimeLevels);
	}

	/** The levels a body keeps after the course kicks off it: one fewer, so it is no longer Set. */
	public static int afterKick(int rimeLevels) {
		return Math.max(0, rimeLevels - 1);
	}

	/** The shove a passed body takes out of the path: sideways off the heading, toward the side it stands on. */
	public static Vec3 shove(Vec3 heading, Vec3 toBody) {
		Vec3 along = flat(heading);
		if (along.lengthSqr() < MIN_INPUT * MIN_INPUT) return Vec3.ZERO;
		Vec3 side = new Vec3(-along.z, 0.0D, along.x).normalize();
		double which = flat(toBody).dot(side) >= 0.0D ? 1.0D : -1.0D;
		return side.scale(which * SHOVE);
	}

	// ── The R cast: the rime bridge ──

	/**
	 * The bridge's cells from {@code feetBlock} along the look laid flat: three wide, up to {@link #BRIDGE_LENGTH} out,
	 * one level below the feet, the first row first. Empty looking straight up or down.
	 */
	public static List<BlockPos> bridge(BlockPos feetBlock, Vec3 look) {
		Vec3 along = heading(Vec3.ZERO, look);
		List<BlockPos> cells = new ArrayList<>();
		if (along == Vec3.ZERO) return cells;
		Set<BlockPos> seen = new LinkedHashSet<>();
		Vec3 side = new Vec3(-along.z, 0.0D, along.x);
		Vec3 centre = Vec3.atBottomCenterOf(feetBlock);
		int y = feetBlock.getY() - 1;
		for (int row = 1; row <= BRIDGE_LENGTH; row++) {
			for (int lane = 0; lane <= 2 * BRIDGE_HALF_WIDTH; lane++) {
				int offset = lane == 0 ? 0 : (lane % 2 == 1 ? (lane + 1) / 2 : -(lane / 2));
				Vec3 at = centre.add(along.scale(row)).add(side.scale(offset));
				BlockPos cell = new BlockPos((int) Math.floor(at.x), y, (int) Math.floor(at.z));
				if (seen.add(cell)) cells.add(cell);
			}
		}
		return cells;
	}

	/** The first cell of the bridge, the one the R cast refuses on when it is neither air nor water. */
	public static BlockPos bridgeStart(BlockPos feetBlock, Vec3 look) {
		List<BlockPos> cells = bridge(feetBlock, look);
		return cells.isEmpty() ? null : cells.get(0);
	}

	private static Vec3 flat(Vec3 v) {
		return v == null ? Vec3.ZERO : new Vec3(v.x, 0.0D, v.z);
	}
}
