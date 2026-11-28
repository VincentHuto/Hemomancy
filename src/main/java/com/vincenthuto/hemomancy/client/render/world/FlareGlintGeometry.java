package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The glint, Lux's school light (blood moveset, stage 3): a needle of light from the Staff's head down the crosshair,
 * drawn one leg a cue. Unbanked it is one straight line; banked it is two that meet at a kink on the wall it turned off,
 * and that kink is the move's read: every other Lux beam is straight.
 *
 * <p>Layers per leg: a thin translucent shell tapering toward the hit, with wisp cards flickering against the travel; a
 * clot thread under the core, so the light reads as blood drawn thin; a pale core continuous through the bank. At the
 * Staff's head a muzzle knot; at the bank a flat flare on the face and a short pale splash along the new heading; at a
 * struck body a star of crossing spokes and a focus (two more spokes and a thicker core where the body was already lit
 * and took heat); at a miss a flat splash on the block and two motes; a tap that could not be paid only sparks dimly.
 *
 * <p>Timeline ({@link FlareGlintRules}): strike 0 to 1 (both legs full length at once, the core's width eased in), hold 1
 * to 3, fray 3 to 8 (widths grow, alpha falls, wisps drift up; the bank's flare lasts to the end). Points are world-axis
 * offsets from the leg's start. A burst names no caster, so the first leg finds the player whose Staff it left and roots
 * on that Staff's head as drawn this frame, the first-person one included. In first person the nearest share of the
 * shell is dropped and no wisp is drawn near the hand.
 */
final class FlareGlintGeometry {
	private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	/** How near a player's Staff head must be to a first leg's start for the leg to be theirs. */
	private static final double OWNER_REACH = 1.2D;
	/** How far the drawn Staff head (or palm) may stand from the server's estimate and still root the needle. */
	private static final double ROOT_REACH = 2.0D;
	/** How far before the struck body's middle the hit star stands. */
	private static final double STAR_STANDOFF = 0.45D;
	private static final int SHELL_SAMPLES = 8;

	private FlareGlintGeometry() {
	}

	static boolean handles(Form form) {
		return form == Form.FLARE_GLINT;
	}

	/** {@code from} is the cue's start in the world; the pose is already translated there. */
	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha, Vec3 from, Level level) {
		if (alpha <= 0) return;
		int cue = packet.count();
		FlareGlintRules.Outcome outcome = FlareGlintRules.outcome(cue);
		boolean second = FlareGlintRules.secondLeg(cue), banked = FlareGlintRules.banked(cue);
		boolean last = !banked || second;
		int seed = Math.floorMod(packet.from().hashCode() * 31 + (second ? 7 : 0), 113);
		Vec3 end = packet.to().subtract(from);
		Vec3 start = Vec3.ZERO;
		boolean firstPerson = false;
		if (!second) {
			Player owner = owner(level, from);
			if (owner != null) {
				var mc = Minecraft.getInstance();
				firstPerson = owner == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == owner;
				Vec3 head = HeldWeaponPose.top(owner, owner.getMainArm(), owner.getMainHandItem());
				// The drawn Staff head; else (a hand not drawn this frame) the drawn palm the cell streams use.
				if (head == null || head.distanceToSqr(from) > ROOT_REACH * ROOT_REACH)
					head = CellHandStreams.palm(owner, owner.getMainArm() == HumanoidArm.LEFT,
							com.vincenthuto.hemomancy.client.render.AnimationTime.partialTick());
				if (head != null && head.distanceToSqr(from) < ROOT_REACH * ROOT_REACH) start = head.subtract(from);
			}
		}
		if (outcome == FlareGlintRules.Outcome.FIZZLE) {
			fizzle(p, v, camera, right, up, time, age, alpha, start, end, seed);
			return;
		}
		Vec3 leg = end.subtract(start);
		double length = leg.length();
		if (length < 1.0E-4D) return;
		Vec3 dir = leg.scale(1.0D / length);

		double strike = HemoEasing.easeInOutCubic(FlareGlintRules.strike(age));
		double fray = HemoEasing.smoothstep(FlareGlintRules.fray(age));
		float body = alpha * (float) (1.0D - fray);
		boolean lit = outcome == FlareGlintRules.Outcome.LIT;
		double grow = 1.0D + fray * 1.2D;

		// 1. Shell: thin and translucent, tapering toward the hit; the first person drops the share nearest the hand.
		double near = firstPerson ? LuxLooksRules.GLINT_NEAR_DROP : 0.0D;
		List<Vec3> shell = new ArrayList<>(SHELL_SAMPLES + 1);
		for (int i = 0; i <= SHELL_SAMPLES; i++) {
			double t = near + (1.0D - near) * i / (double) SHELL_SAMPLES;
			shell.add(start.lerp(end, t).add(UP.scale(fray * 0.12D * t)));
		}
		// The Lux material draws a ribbon as a bright filament about a fifth of its width inside a faint skirt, and a focus
		// card as a core about a third of its size, so every width and size here is sized for what the material shows.
		double shellStart = (second ? 0.36D : 0.46D) * grow, shellEnd = 0.2D * grow;
		ribbonPath(p, v, shell, camera, shellStart, shellEnd, RIBBON, seed, WHITE, body * 0.5F);
		for (int i = 0; i < 4; i++) {
			double t = 0.2D + 0.2D * i;
			if (t < near + 0.12D) continue;
			double flicker = 0.75D + 0.35D * Math.sin(time * 1.1D + i * 2.3D + seed);
			// Against the travel, and lifting as the needle frays.
			Vec3 at = start.lerp(end, t).subtract(dir.scale(0.18D)).add(UP.scale(0.05D + fray * 0.45D));
			card(p, v, at, right, up, 0.14D * flicker * grow, 0.24D * flicker * grow, WISP, seed + 10 + i, WHITE, body * 0.55F);
		}

		// 2. Clot thread under the core: blood drawn thin.
		Vec3 under = UP.scale(-0.035D);
		List<Vec3> core = List.of(start, start.lerp(end, 0.5D).add(under), end.add(under.scale(0.5D)));
		ribbonPath(p, v, core, camera, 0.16D * grow * strike, 0.1D * grow * strike, RIBBON, seed + 2, CLOT, body * 0.85F);

		// 3. Core: a pale stream, continuous through the bank; thicker where the needle warmed a lit body.
		double width = 0.2D * strike * (lit && last ? 1.5D : 1.0D) * (1.0D + fray * 0.6D);
		stream(p, v, start, end, camera, width, 0.02D, time * 0.2D + seed, WHITE_BEAM, seed + 3, CORE, alpha * (float) (1.0D - fray * 0.9D));

		// 4. The muzzle knot at the Staff's head, gone by the hold's end.
		if (!second) {
			double knot = 0.5D * (1.0D - LuxLooksRules.phase(age, FlareGlintRules.STRIKE_END, FlareGlintRules.HOLD_END)) + 0.14D;
			if (!firstPerson || knot > 0.2D)
				card(p, v, start, right, up, knot, knot, FOCUS, seed + 4, WHITE, alpha * (float) (1.0D - fray));
		}

		// 5. The bank: a flat flare on the face it turned off, and a short pale splash along the new heading.
		if (second) {
			bank(p, v, camera, time, alpha, dir, fray, from, level, seed);
			// The kink's knot, facing the view, so the turn reads from any side and not only off the face.
			double kink = (0.55D + 0.3D * (1.0D - LuxLooksRules.phase(age, FlareGlintRules.STRIKE_END, FlareGlintRules.HOLD_END))) * (1.0D + fray * 0.4D);
			card(p, v, Vec3.ZERO, right, up, kink, kink, FOCUS, seed + 25, WHITE, alpha * (float) (1.0D - fray));
			card(p, v, Vec3.ZERO, right, up, kink * 0.45D, kink * 0.45D, FOCUS, seed + 26, CRIMSON, alpha * 0.8F * (float) (1.0D - fray));
		}

		// 6. The end: a star on a struck body, or a splash on the block a miss met.
		if (!last) return;
		if (outcome == FlareGlintRules.Outcome.MISS) miss(p, v, camera, right, up, age, alpha, end, dir, fray, from.add(end), level, seed);
		// The star stands on the struck body's near face, not at its middle, where the body itself would hide it.
		else star(p, v, camera, right, up, time, alpha, end.subtract(dir.scale(Math.min(STAR_STANDOFF, length * 0.5D))), dir, fray, lit, seed);
	}

	/** The flare where the needle banked: a card flat on the face and three short streams fanned along the new heading. */
	private static void bank(PoseStack p, VertexConsumer v, Vec3 camera, double time, float alpha, Vec3 out, double fray,
			Vec3 world, Level level, int seed) {
		Vec3 normal = face(level, world, out, true);
		Vec3[] basis = basis(normal);
		double size = 0.9D * (1.0D + fray * 0.5D);
		Vec3 lift = normal.scale(0.03D);
		Vec3 a = lift.add(basis[0].scale(-size)).add(basis[1].scale(-size)), b = lift.add(basis[0].scale(size)).add(basis[1].scale(-size));
		Vec3 c = lift.add(basis[0].scale(size)).add(basis[1].scale(size)), d = lift.add(basis[0].scale(-size)).add(basis[1].scale(size));
		surface(p, v, a, b, c, d, FOCUS, seed + 20, WHITE, alpha * (float) (1.0D - fray * 0.7D));
		surface(p, v, a.scale(0.5D), b.scale(0.5D), c.scale(0.5D), d.scale(0.5D), FOCUS, seed + 21, CORE, alpha * (float) (1.0D - fray * 0.6D));
		Vec3[] spread = basis(out);
		for (int i = -1; i <= 1; i++) {
			Vec3 heading = out.add(spread[0].scale(i * 0.28D)).add(spread[1].scale(Math.abs(i) * 0.12D)).normalize();
			double reach = (0.5D + 0.35D * (1 - Math.abs(i))) * (1.0D + fray * 0.4D);
			stream(p, v, lift, heading.scale(reach), camera, 0.09D, 0.02D, time * 0.3D + i, WHITE_BEAM, seed + 22 + i, CORE,
					alpha * (float) (1.0D - fray));
		}
	}

	/** A struck body: four crossing spokes through the hit and a focus; a lit body two more spokes and a crimson heart. */
	private static void star(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, double time, float alpha, Vec3 at,
			Vec3 dir, double fray, boolean lit, int seed) {
		Vec3[] basis = basis(dir);
		int spokes = lit ? 6 : 4;
		double reach = (lit ? 0.7D : 0.55D) * (1.0D + fray * 0.5D);
		float fade = alpha * (float) (1.0D - fray);
		for (int i = 0; i < spokes; i++) {
			double a = i * Math.PI / spokes + seed * 0.21D;
			Vec3 spoke = basis[0].scale(Math.cos(a)).add(basis[1].scale(Math.sin(a))).add(dir.scale(0.25D)).normalize().scale(reach);
			stream(p, v, at.subtract(spoke), at.add(spoke), camera, 0.1D, 0.03D, time * 0.25D + i, WHITE_BEAM, seed + 30 + i,
					i % 2 == 0 ? CORE : WHITE, fade);
		}
		double focus = (lit ? 1.0D : 0.8D) * (1.0D + fray * 0.4D);
		card(p, v, at, right, up, focus, focus, FOCUS, seed + 40, WHITE, fade);
		if (lit) card(p, v, at, right, up, focus * 0.55D, focus * 0.55D, FOCUS, seed + 41, CRIMSON, fade * 0.8F);
	}

	/** A miss: a flat splash on the face of the block it met and two motes lifting off it. */
	private static void miss(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, float age, float alpha, Vec3 at,
			Vec3 dir, double fray, Vec3 world, Level level, int seed) {
		Vec3 normal = face(level, world, dir, false);
		Vec3[] basis = basis(normal);
		double size = 0.7D * (1.0D + fray * 0.6D);
		Vec3 lift = at.add(normal.scale(0.03D));
		surface(p, v, lift.add(basis[0].scale(-size)).add(basis[1].scale(-size)), lift.add(basis[0].scale(size)).add(basis[1].scale(-size)),
				lift.add(basis[0].scale(size)).add(basis[1].scale(size)), lift.add(basis[0].scale(-size)).add(basis[1].scale(size)),
				FOCUS, seed + 50, WHITE, alpha * (float) (1.0D - fray));
		for (int i = 0; i < 2; i++) {
			double t = Math.max(0.0D, age - i * 0.8D);
			Vec3 mote = lift.add(normal.scale(0.08D + t * 0.05D)).add(basis[i].scale(0.12D * (i == 0 ? 1 : -1))).add(UP.scale(t * 0.04D));
			card(p, v, mote, right, up, 0.18D, 0.18D, FOCUS, seed + 51 + i, CORE, alpha * (float) (1.0D - fray));
		}
	}

	/** A tap that could not be paid: a dim spark at the Staff's head and two crimson threads drooping from it. */
	private static void fizzle(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, double time, float age, float alpha,
			Vec3 at, Vec3 toward, int seed) {
		float fade = alpha * 0.5F * (float) (1.0D - LuxLooksRules.phase(age, 0.0D, FlareGlintRules.FRAY_END));
		if (fade <= 0) return;
		card(p, v, at, right, up, 0.25D, 0.25D, FOCUS, seed + 60, CORE, fade);
		Vec3 ahead = toward.subtract(at);
		Vec3 aim = ahead.lengthSqr() < 1.0E-6D ? new Vec3(0, 0, 1) : ahead.normalize();
		for (int i = 0; i < 2; i++) {
			Vec3 tip = at.add(aim.scale(0.12D)).add(basis(aim)[0].scale(i == 0 ? 0.05D : -0.05D)).add(UP.scale(-0.04D - age * 0.025D));
			ribbonPath(p, v, List.of(at, at.lerp(tip, 0.5D).add(UP.scale(0.01D)), tip), camera, 0.05D, 0.012D, RIBBON, seed + 61 + i,
					CRIMSON, fade);
		}
	}

	/**
	 * The player whose glint left from {@code from}: the one whose Staff head, as the server reckons it, stands within
	 * reach of it. Null when none does (a needle from someone out of sight).
	 */
	private static Player owner(Level level, Vec3 from) {
		Player best = null;
		double bestDistance = OWNER_REACH * OWNER_REACH;
		for (Player player : level.players()) {
			double distance = estimatedHead(player).distanceToSqr(from);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = player;
			}
		}
		return best;
	}

	/** Where the server reckons a player's Staff head: before the eye, a little down and to the main hand's side. */
	private static Vec3 estimatedHead(Player player) {
		Vec3 look = player.getLookAngle();
		Vec3 side = look.cross(UP);
		side = side.lengthSqr() < 1.0E-6D ? new Vec3(1, 0, 0) : side.normalize();
		if (player.getMainArm() == HumanoidArm.LEFT) side = side.scale(-1.0D);
		return player.getEyePosition().add(look.scale(FlareGlintRules.HEAD_FORWARD)).add(side.scale(FlareGlintRules.HEAD_SIDE))
				.add(0.0D, -FlareGlintRules.HEAD_DOWN, 0.0D);
	}

	/**
	 * The face of the block at {@code world}: of the six faces whose block lies just behind the point, the one the
	 * needle left most squarely ({@code leaving}) or met most squarely (not leaving). Up when there is none.
	 */
	private static Vec3 face(Level level, Vec3 world, Vec3 heading, boolean leaving) {
		Vec3 best = UP;
		double bestDot = -1.0D;
		for (Direction direction : Direction.values()) {
			Vec3 normal = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
			BlockPos behind = BlockPos.containing(world.subtract(normal.scale(0.06D)));
			if (level.getBlockState(behind).getCollisionShape(level, behind).isEmpty()) continue;
			double dot = heading.dot(normal) * (leaving ? 1.0D : -1.0D);
			if (dot > bestDot) {
				bestDot = dot;
				best = normal;
			}
		}
		return best;
	}

	/** Two unit vectors perpendicular to {@code axis} and to each other. */
	private static Vec3[] basis(Vec3 axis) {
		Vec3 a = axis.lengthSqr() < 1.0E-8D ? new Vec3(0, 0, 1) : axis.normalize();
		Vec3 reference = Math.abs(a.y) > 0.9D ? new Vec3(1, 0, 0) : UP;
		Vec3 first = a.cross(reference).normalize();
		return new Vec3[] { first, first.cross(a).normalize() };
	}
}
