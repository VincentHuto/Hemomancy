package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.data.SpecularPaneClientState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Specular Pane, Lux's school guard (blood moveset, stage 3): blood hardens from the off forearm into a kite of light
 * held before the caster, a mirror in its own plane, never a camera-facing card, so an onlooker side-on sees a thin sheet
 * edge-on and one in front sees the glass.
 *
 * <p>Layers: a membrane of six rows of four quads on the pane's own axes, bowed a little toward the caster, a slow
 * shimmer per row; three helical sinew strands from the forearm into the pane's base, splitting there into capillaries
 * across the membrane, tapering in three steps and pulsing on the heartbeat; a thick rim along the kite's edge, a clot
 * underside with a pale core line on top, open at the base where the veins come in; on a glared blow a focus at the
 * contact, light raking out across the glass and the membrane at full brightness; while fresh, a pale line sweeping up
 * from base to tip.
 *
 * <p>Timeline ({@link LuxLooksRules}): raise 0 to 3 (veins grow over 1.5 ticks, the membrane spreads from the base up
 * between 1 and 3), hold (heartbeat), struck 6 ticks (the rim overshoots once), lower 0 to 5 (the membrane frays upward,
 * the veins draw back into the arm). First person: the membrane's alpha capped, the pane drawn lower, the forearm's own
 * segment skipped. A return ({@code PANE_RETURN}) is two legs meeting at the contact with a pale spark, the outgoing leg
 * longer and brighter, fraying along its length.
 *
 * <p>Widths are quad half-widths: the Lux material draws a ribbon as a filament about a fifth of its width inside a
 * faint skirt, so a rim that reads as a band is a wide quad.
 *
 * <p>Points are world-axis offsets from the caster's feet. A Loom echo (no caster) sends its feet as the cue's start and
 * a point along its facing as the end, its figure as the radius.
 */
final class SpecularPaneGeometry {
	private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final int VEIN_SAMPLES = 10, CAPILLARIES = 5, RIM_SAMPLES = 10;
	/** How far up the kite the rim starts on each side: below it the base is open, where the veins come in. */
	private static final double RIM_OPEN = 0.1D;

	private SpecularPaneGeometry() {
	}

	/** The pane and its returns. */
	static boolean handles(Form form) {
		return form == Form.SPECULAR_PANE || form == Form.PANE_RETURN;
	}

	/** The pane held on the body: drawn from its caster's pose. */
	static boolean anchored(Form form) {
		return form == Form.SPECULAR_PANE;
	}

	/**
	 * The raised pane. {@code from} is the caster's feet in the world (the pose is translated there), {@code source} the
	 * caster, or null for a Loom echo.
	 */
	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha, CasterFrame frame, Vec3 from, Entity source) {
		if (alpha <= 0) return;
		boolean echo = source == null;
		double s = echo ? Math.max(0.2D, packet.radius()) : frame.scale();
		double eyeHeight = echo ? 1.62D * s : source.getEyeHeight();
		Vec3 eye = UP.scale(eyeHeight);
		Vec3 look = frame.look();
		if (echo || look.lengthSqr() < 1.0E-6D) look = packet.to().subtract(packet.from()).subtract(eye);
		if (look.lengthSqr() < 1.0E-6D) look = frame.forward();
		Vec3 normal = look.normalize();

		SpecularPaneClientState.Pane state = echo ? null : SpecularPaneClientState.of(packet.entityId());
		double sinceRaise = state == null ? age : time - state.raisedAt();
		double sinceStruck = state == null || state.struckAt() < 0 ? -1.0D : time - state.struckAt();
		double lowered = state == null || state.loweredAt() < 0 ? 0.0D : LuxLooksRules.lowered(time - state.loweredAt());
		boolean fresh = state != null ? state.fresh() : packet.count() == SpecularPaneRules.CUE_FRESH;
		if (lowered >= 1.0D) return;

		Plane plane = Plane.of(eye, normal, s, frame.firstPerson());
		float pulse = (float) LuxLooksRules.heartbeat(time);
		double glare = LuxLooksRules.glare(sinceStruck);
		double overshoot = LuxLooksRules.overshoot(sinceStruck);
		double veins = HemoEasing.smoothstep(LuxLooksRules.veins(sinceRaise)) * (1.0D - lowered);
		double spread = HemoEasing.smoothstep(LuxLooksRules.membrane(sinceRaise));
		int seed = Math.floorMod(packet.entityId() * 37 + 11, 113);
		float body = alpha * (float) (1.0D - lowered * 0.85D);

		// 1. Membrane: rows of quads in the pane's own plane, spreading up from the base; it frays upward when lowered.
		float membrane = (frame.firstPerson() ? LuxLooksRules.FIRST_PERSON_MEMBRANE : LuxLooksRules.MEMBRANE_ALPHA)
				+ (float) glare * 0.5F;
		for (int row = 0; row < LuxLooksRules.ROWS; row++) {
			double v0 = row / (double) LuxLooksRules.ROWS, v1 = (row + 1) / (double) LuxLooksRules.ROWS;
			if (v0 >= spread || v1 <= lowered) continue;
			v0 = Math.max(v0, lowered);
			v1 = Math.min(v1, spread);
			float shimmer = 0.8F + 0.2F * (float) Math.sin(time * 0.3D + row * 1.3D + seed);
			for (int column = 0; column < LuxLooksRules.COLUMNS; column++) {
				double x0 = -1.0D + 2.0D * column / LuxLooksRules.COLUMNS, x1 = -1.0D + 2.0D * (column + 1) / LuxLooksRules.COLUMNS;
				Vec3 lift = UP.scale(lowered * 0.3D * s);
				MaterialQuads.quad(v, p.last().pose(),
						plane.at(x0, v0).add(lift).x, plane.at(x0, v0).add(lift).y, plane.at(x0, v0).add(lift).z,
						plane.at(x1, v0).add(lift).x, plane.at(x1, v0).add(lift).y, plane.at(x1, v0).add(lift).z,
						plane.at(x1, v1).add(lift).x, plane.at(x1, v1).add(lift).y, plane.at(x1, v1).add(lift).z,
						plane.at(x0, v1).add(lift).x, plane.at(x0, v1).add(lift).y, plane.at(x0, v1).add(lift).z,
						LUX_SHELL, MaterialQuads.seedTile(seed + row), WHITE, body * membrane * shimmer,
						column / (double) LuxLooksRules.COLUMNS, (column + 1) / (double) LuxLooksRules.COLUMNS, false);
			}
		}

		// 2. Veins: three sinews out of the forearm into the base, splitting there into capillaries across the glass.
		// A Loom echo has no pose: its chest is its figure's and its right is the pane's own.
		double chest = echo ? 1.15D * s : frame.chest();
		Vec3 wearerRight = echo ? new Vec3(plane.right().x, 0, plane.right().z) : frame.right();
		if (veins > 0) veins(p, v, camera, time, body, pulse, veins, spread, plane, frame.firstPerson(), chest, wearerRight, source, s, seed);

		// 3. Rim: the kite's edge, open at the base; a clot underside, a pale core line on top; it overshoots on a blow.
		double low = Math.max(RIM_OPEN, lowered), high = Math.min(1.0D, spread);
		if (high > low + 0.02D) {
			float edgeAlpha = body * (0.85F + 0.15F * pulse) * (float) (1.0D + glare * 0.3D);
			// Each side climbs from the open base to the tip, where the two meet once the membrane is whole.
			for (int sideOf = -1; sideOf <= 1; sideOf += 2) {
				List<Vec3> rim = new ArrayList<>(RIM_SAMPLES + 1);
				for (int k = 0; k <= RIM_SAMPLES; k++)
					rim.add(plane.edge(sideOf, low + (high - low) * k / (double) RIM_SAMPLES, 1.0D + overshoot));
				ribbonPath(p, v, rim, camera, 0.2D * s, RIBBON, seed + 1 + sideOf, CLOT, edgeAlpha * 0.95F);
				ribbonPath(p, v, rim, camera, 0.11D * s * (1.0D + glare), WHITE_BEAM, seed + 4 + sideOf, CORE, edgeAlpha);
			}
		}

		// 4. The fresh sheen: a pale line sweeping from the base to the tip in the first ticks after a fresh raise.
		double sheen = LuxLooksRules.sheen(sinceRaise);
		if (fresh && sheen >= 0.0D && sheen <= 1.0D) {
			double y = 0.05D + 0.9D * HemoEasing.easeOutCubic(sheen);
			ribbonPath(p, v, List.of(plane.at(-0.95D, y), plane.at(0.0D, y), plane.at(0.95D, y)), camera, 0.14D * s, WHITE_BEAM,
					seed + 3, CORE, body * (float) (1.0D - sheen * 0.5D));
		}

		// 5. The glare: a focus at the contact and light raked out across the glass from it.
		if (glare > 0 && state != null && state.contact() != null) {
			Vec3 contact = plane.project(state.contact().subtract(from));
			double size = (0.75D + 0.5D * (1.0D - glare)) * s;
			card(p, v, contact, right, up, size, size, FOCUS, seed + 4, WHITE, body * (float) glare);
			card(p, v, contact, right, up, size * 0.5D, size * 0.5D, FOCUS, seed + 5, CORE, body * (float) glare);
			for (int i = 0; i < 6; i++) {
				double a = i * Math.PI / 3 + seed;
				Vec3 rake = plane.right().scale(Math.cos(a)).add(plane.up().scale(Math.sin(a))).scale((0.45D + 0.3D * (1.0D - glare)) * s);
				stream(p, v, contact, contact.add(rake), camera, 0.08D * s, 0.03D, time * 0.2D + i, WHITE_BEAM, seed + 6 + i, CORE,
						body * (float) glare);
			}
		}
	}

	/** The sinews from the forearm into the base, and the capillaries they split into across the membrane. */
	private static void veins(PoseStack p, VertexConsumer v, Vec3 camera, double time, float body, float pulse, double grow,
			double spread, Plane plane, boolean firstPerson, double chest, Vec3 wearerRight, Entity source, double s, int seed) {
		// The off arm: the wearer's left for a right-handed caster.
		int side = source instanceof LivingEntity living && living.getMainArm() == HumanoidArm.LEFT ? 1 : -1;
		Vec3 shoulder = UP.scale(chest + 0.25D * s).add(wearerRight.normalize().scale(side * 0.36D * s));
		Vec3 base = plane.at(0.0D, LuxLooksRules.VEIN_ENTRY);
		Vec3 reach = base.subtract(shoulder);
		Vec3 along = reach.lengthSqr() < 1.0E-6D ? plane.normal() : reach.normalize();
		Vec3 elbow = shoulder.add(along.scale(0.3D * s)).add(UP.scale(-0.08D * s));
		Vec3 wrist = shoulder.add(along.scale(0.66D * s));
		// First person: the forearm is under the view's edge; the sinews begin at the wrist.
		Vec3 root = firstPerson ? wrist : elbow;
		float sinew = body * (0.75F + 0.25F * pulse);
		double[] tapers = { 0.21D, 0.15D, 0.105D };
		for (int strand = 0; strand < 3; strand++) {
			List<Vec3> points = new ArrayList<>(VEIN_SAMPLES + 1);
			for (int i = 0; i <= VEIN_SAMPLES; i++) {
				double t = grow * i / (double) VEIN_SAMPLES;
				Vec3 at = t < 0.5D ? root.lerp(wrist, t * 2.0D) : wrist.lerp(base, (t - 0.5D) * 2.0D);
				Vec3 tangent = t < 0.5D ? wrist.subtract(root) : base.subtract(wrist);
				Vec3[] basis = basis(tangent);
				double angle = t * 7.0D + strand * Math.PI * 2 / 3 + time * 0.12D;
				double radius = (0.06D - 0.035D * t) * s * (1.0D + 0.2D * pulse);
				points.add(at.add(basis[0].scale(Math.cos(angle) * radius)).add(basis[1].scale(Math.sin(angle) * radius)));
			}
			int third = Math.max(1, points.size() / 3);
			for (int segment = 0; segment < 3; segment++) {
				int a = Math.min(points.size() - 1, segment * third), b = segment == 2 ? points.size() : Math.min(points.size(), (segment + 1) * third + 1);
				if (b - a < 2) continue;
				ribbonPath(p, v, points.subList(a, b), camera, tapers[segment] * s * (1.0D + 0.15D * pulse), RIBBON, seed + 20 + strand * 3 + segment,
						segment == 0 ? CLOT : WHITE, sinew * (segment == 0 ? 0.85F : 0.7F));
			}
		}
		if (grow < 0.95D || spread <= 0.1D) return;
		// The capillaries: from the base up across the glass, as far as the membrane has spread.
		for (int i = 0; i < CAPILLARIES; i++) {
			double x = -0.7D + 1.4D * i / (CAPILLARIES - 1);
			double top = Math.min(spread, 0.6D + 0.3D * (1.0D - Math.abs(x)));
			List<Vec3> capillary = new ArrayList<>(6);
			for (int k = 0; k <= 5; k++) {
				double t = k / 5.0D;
				capillary.add(plane.at(x * t + 0.04D * Math.sin(t * 6.0D + i + seed), LuxLooksRules.VEIN_ENTRY + (top - LuxLooksRules.VEIN_ENTRY) * t).add(plane.normal().scale(-0.01D * s)));
			}
			ribbonPath(p, v, capillary, camera, 0.08D * s, 0.025D * s, RIBBON, seed + 40 + i, i % 2 == 0 ? CRIMSON : CLOT,
					body * (0.45F + 0.35F * pulse));
		}
	}

	/** A return's leg: {@code to} is the contact for the incoming leg; the outgoing leg leaves from it. */
	static void ret(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha) {
		if (alpha <= 0) return;
		int cue = packet.count();
		boolean outgoing = (cue & SpecularPaneRules.RETURN_OUT) != 0;
		boolean fresh = (cue & SpecularPaneRules.RETURN_FRESH) != 0, aimed = (cue & SpecularPaneRules.RETURN_AIMED) != 0;
		Vec3 end = packet.to().subtract(packet.from());
		double length = end.length();
		if (length < 1.0E-4D) return;
		int seed = Math.floorMod(packet.from().hashCode() + (outgoing ? 17 : 0), 113);
		double fray = HemoEasing.smoothstep(LuxLooksRules.returnFray(age));
		float body = alpha * (float) (1.0D - fray);
		double bold = fresh ? 1.3D : 1.0D;
		if (!outgoing) {
			// The incoming leg runs in to the contact and leaves only a short dim tail.
			double head = HemoEasing.easeInCubic(LuxLooksRules.returnIn(age));
			Vec3 tip = end.scale(head), tail = end.scale(Math.max(0.0D, head - 0.55D));
			ribbonPath(p, v, List.of(tail, tail.lerp(tip, 0.5D), tip), camera, 0.1D, 0.3D * bold, RIBBON, seed, WHITE, body * 0.7F);
			ribbonPath(p, v, List.of(tail, tip), camera, 0.05D, 0.11D, RIBBON, seed + 1, CLOT, body * 0.75F);
			return;
		}
		// The spark at the contact, the moment the shot turns.
		double spark = 1.0D - LuxLooksRules.phase(age, LuxLooksRules.RETURN_IN_TICKS, SpecularPaneRules.RETURN_CUE_TICKS);
		if (age >= LuxLooksRules.RETURN_IN_TICKS - 0.5D && spark > 0) {
			double size = 1.0D * bold * (0.6D + 0.4D * spark);
			card(p, v, Vec3.ZERO, right, up, size, size, FOCUS, seed + 2, WHITE, alpha * (float) spark);
			card(p, v, Vec3.ZERO, right, up, size * 0.5D, size * 0.5D, FOCUS, seed + 3, CORE, alpha * (float) spark);
			Vec3[] basis = basis(end);
			for (int i = 0; i < 4; i++) {
				double a = i * Math.PI / 2 + seed;
				Vec3 ray = basis[0].scale(Math.cos(a)).add(basis[1].scale(Math.sin(a))).scale(0.3D * bold * (1.2D - spark * 0.4D));
				stream(p, v, Vec3.ZERO, ray, camera, 0.07D, 0.02D, time * 0.3D + i, WHITE_BEAM, seed + 4 + i, CORE, alpha * (float) spark);
			}
		}
		// The outgoing leg: longer, brighter, fraying wider along its length as it goes.
		double head = HemoEasing.easeOutCubic(LuxLooksRules.returnOut(age));
		if (head <= 0) return;
		Vec3 tip = end.scale(head);
		List<Vec3> path = new ArrayList<>(7);
		for (int i = 0; i <= 6; i++) {
			double t = i / 6.0D;
			path.add(tip.scale(t).add(UP.scale(fray * 0.25D * t * t)));
		}
		double grow = 1.0D + fray * 1.5D;
		ribbonPath(p, v, path, camera, 0.26D * bold * grow, 0.45D * bold * grow, RIBBON, seed + 10, WHITE, body * 0.75F);
		ribbonPath(p, v, path, camera, 0.2D * bold, 0.08D * bold, WHITE_BEAM, seed + 11, CORE, body);
		// Aimed back at a lit shooter: a crimson thread runs the whole way, the light following its source.
		if (aimed) ribbonPath(p, v, path, camera, 0.07D, 0.035D, RIBBON, seed + 12, CRIMSON, body * 0.9F);
	}

	/** Two unit vectors perpendicular to {@code axis} and to each other. */
	private static Vec3[] basis(Vec3 axis) {
		Vec3 a = axis.lengthSqr() < 1.0E-8D ? new Vec3(0, 0, 1) : axis.normalize();
		Vec3 reference = Math.abs(a.y) > 0.9D ? new Vec3(1, 0, 0) : UP;
		Vec3 first = a.cross(reference).normalize();
		return new Vec3[] { first, first.cross(a).normalize() };
	}

	/**
	 * The pane's plane in feet-relative points: its centre, facing, right and up axes and scale. A point on the glass is
	 * {@code x} -1 to 1 across the kite's width at that height and {@code y} 0 at the base to 1 at the tip.
	 */
	private record Plane(Vec3 centre, Vec3 normal, Vec3 right, Vec3 up, double scale) {
		static Plane of(Vec3 eye, Vec3 normal, double scale, boolean firstPerson) {
			SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(Vec3.ZERO, normal);
			Vec3 centre = eye.add(pane.centre().scale(scale));
			if (firstPerson) centre = centre.subtract(UP.scale(LuxLooksRules.FIRST_PERSON_DROP * scale));
			return new Plane(centre, pane.normal(), pane.right(), pane.up(), scale);
		}

		/** The kite's half width at height {@code y}: widest at six tenths of the way up. */
		static double halfWidth(double y) {
			double widest = 0.6D;
			return SpecularPaneRules.HALF_WIDTH * (y < widest ? y / widest : (1.0D - y) / (1.0D - widest));
		}

		/** A point on the glass, bowed toward the caster in the middle. */
		Vec3 at(double x, double y) {
			double clamped = Math.max(-1.0D, Math.min(1.0D, x));
			double bow = LuxLooksRules.BOW * SpecularPaneRules.HALF_HEIGHT * (1.0D - clamped * clamped) * Math.sin(Math.PI * y);
			return centre.add(up.scale((-SpecularPaneRules.HALF_HEIGHT + 2.0D * SpecularPaneRules.HALF_HEIGHT * y) * scale))
					.add(right.scale(clamped * halfWidth(y) * scale)).subtract(normal.scale(bow * scale));
		}

		/** A point on the kite's edge, pushed out from the centre by {@code out}. */
		Vec3 edge(double x, double y, double out) {
			Vec3 at = at(x, y);
			return centre.add(at.subtract(centre).scale(out));
		}

		/** {@code point} pressed onto the glass. */
		Vec3 project(Vec3 point) {
			Vec3 offset = point.subtract(centre);
			return point.subtract(normal.scale(offset.dot(normal)));
		}
	}
}
