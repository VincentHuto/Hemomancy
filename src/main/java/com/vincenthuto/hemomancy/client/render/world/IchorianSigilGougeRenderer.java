package com.vincenthuto.hemomancy.client.render.world;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilGougeGeometry;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilRenderPalette;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

/** The strip, mitres and vertex data used by the Ichorian Sigil gouge shader. */
public final class IchorianSigilGougeRenderer {
	private static final double GOUGE_MITRE_REACH = 1.2D;
	private static final int LOOSE_START = 8000;
	private static final int LOOSE_END = 16000;

	private IchorianSigilGougeRenderer() {}

	/** A strip may use its own heights or follow a curved surface sampled at each corner. */
	public record Surface(Vec3 camera, double scale, @Nullable DoubleBinaryOperator height) {}

	public record Style(IchorianSigilRenderPalette.Color blood, float opacity, float cutIn, float fill,
			float veinReach, float seed) {}

	/** The arms are unit vectors away from either end toward its next link, if there is a mitre there. */
	public static void draw(VertexConsumer consumer, Matrix4f matrix, List<IchorianSigilGougeGeometry.Cross> strip,
			Surface surface, @Nullable double[] startArm, @Nullable double[] endArm, boolean startTip, boolean endTip,
			Style style, DoubleUnaryOperator glow) {
		if (strip.size() < 2 || style.opacity() <= 0.001F) return;
		Direction direction = Direction.across(strip.getFirst());
		float angle = (float) (Math.atan2(direction.z(), direction.x()) / Math.PI);
		int ends = (startTip ? LOOSE_START : 0) + (endTip ? LOOSE_END : 0);
		StripVertex vertex = new StripVertex(consumer, matrix, surface, style, angle, strip.getLast().alongBlocks(),
				ends, glow);
		sections(strip, direction, startArm, endArm, vertex::quad);
	}

	/** Additive spill over the same mitred surface strips the cut uses. */
	public static void drawLight(VertexConsumer consumer, Matrix4f matrix, List<IchorianSigilGougeGeometry.Cross> strip,
			Surface surface, @Nullable double[] startArm, @Nullable double[] endArm, boolean startTip, boolean endTip,
			int tint, float strength) {
		if (strip.size() < 2 || strength <= 0.001F) return;
		LightVertex light = new LightVertex(consumer, matrix, surface, tint, strength, strip.getLast().alongBlocks(),
				startTip, endTip);
		sections(strip, Direction.across(strip.getFirst()), startArm, endArm, light::quad);
	}

	private record Direction(double x, double z) {
		static Direction across(IchorianSigilGougeGeometry.Cross first) {
			double x = first.rightX() - first.leftX(), z = first.rightZ() - first.leftZ();
			double length = Math.max(Math.hypot(x, z), 1.0e-6D);
			return new Direction(x / length, z / length);
		}
	}

	private static void sections(List<IchorianSigilGougeGeometry.Cross> strip, Direction across,
			@Nullable double[] startArm, @Nullable double[] endArm, BiConsumer<Section, Section> quad) {
		var first = strip.getFirst();
		var last = strip.getLast();
		double length = last.alongBlocks();
		double runX = across.z(), runZ = -across.x();
		Section start = startArm == null ? Section.square(first)
				: Section.mitre(first, runX, runZ, runX, runZ, across.x(), across.z(), startArm, length);
		Section end = endArm == null ? Section.square(last)
				: Section.mitre(last, -runX, -runZ, runX, runZ, across.x(), across.z(), endArm, length);
		Section from = start;
		for (int index = 1; index < strip.size() - 1; index++) {
			var cross = strip.get(index);
			// Cross-sections inside a mitre's reach would cross its slanted edge.
			if (cross.alongBlocks() <= start.reach() + 0.02D || cross.alongBlocks() >= length - end.reach() - 0.02D) {
				continue;
			}
			Section to = Section.square(cross);
			quad.accept(from, to);
			from = to;
		}
		quad.accept(from, end);
	}

	private record LightVertex(VertexConsumer consumer, Matrix4f matrix, Surface surface, int tint, float strength,
			double length, boolean startTip, boolean endTip) {
		void quad(Section from, Section to) {
			for (int band = 0; band < 8; band++) {
				float left = band / 8.0F, right = (band + 1) / 8.0F;
				corner(from, left);
				corner(from, right);
				corner(to, right);
				corner(to, left);
			}
		}

		private void corner(Section section, float across) {
			double x = HemoEasing.lerp(section.leftX(), section.rightX(), across) * surface.scale();
			double z = HemoEasing.lerp(section.leftZ(), section.rightZ(), across) * surface.scale();
			double y = surface.height() == null ? section.y() * surface.scale() : surface.height().applyAsDouble(x, z);
			double along = HemoEasing.lerp(section.leftBlocks(), section.rightBlocks(), across);
			double fade = 1.0D - HemoEasing.smoothstep(Math.abs(across * 2.0D - 1.0D));
			if (startTip) fade *= HemoEasing.smoothstep(along / Math.min(0.48D, length * 0.35D));
			if (endTip) fade *= HemoEasing.smoothstep((length - along) / Math.min(0.48D, length * 0.35D));
			Vec3 camera = surface.camera();
			consumer.addVertex(matrix, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z))
					.setColor(tint >> 16 & 0xFF, tint >> 8 & 0xFF, tint & 0xFF, (int) (255 * strength * fade));
		}
	}

	/** A shader stage encoded in thousandths in UV1 or UV2. */
	private static int stageCode(float value) {
		return Math.round(HemoEasing.clamp01(value) * 1000.0F);
	}

	/**
	 * One edge across a link's strip: its left and right corners, how far down the link each lies, and how far out
	 * from the centre line they are as a share of the strip's half-width.
	 */
	private record Section(double leftX, double leftZ, double leftBlocks, double rightX, double rightZ,
			double rightBlocks, double y, float across, double reach) {
		/** A section square across the link. */
		static Section square(IchorianSigilGougeGeometry.Cross cross) {
			return new Section(cross.leftX(), cross.leftZ(), cross.alongBlocks(), cross.rightX(), cross.rightZ(),
					cross.alongBlocks(), cross.y(), 1.0F, 0.0D);
		}

		/**
		 * A link's end cut on the slant that halves the bend to the neighbouring link (whose direction away from the
		 * node is arm). Inward is this link's own direction away from the node, run its direction from first node to
		 * last. On a sharp bend the strip narrows at the node, so its slanted edge never reaches further down the link
		 * than GOUGE_MITRE_REACH or 0.45 of its length.
		 */
		static Section mitre(IchorianSigilGougeGeometry.Cross end, double inwardX, double inwardZ, double runX,
				double runZ, double acrossX, double acrossZ, double[] arm, double length) {
			double seamX = inwardX + arm[0];
			double seamZ = inwardZ + arm[1];
			double seam = Math.hypot(seamX, seamZ);
			// Two links in one straight line meet square.
			if (seam < 1.0e-4D) return square(end);
			seamX /= seam;
			seamZ /= seam;
			double seamAcross = seamX * acrossX + seamZ * acrossZ;
			double seamAlong = seamX * runX + seamZ * runZ;
			// A link folded straight back over its neighbour has no bend to halve.
			if (Math.abs(seamAcross) < 0.05D) return square(end);
			double maxReach = Math.min(GOUGE_MITRE_REACH, length * 0.45D);
			double half = Math.min(IchorianSigilGougeGeometry.STRIP_HALF_WIDTH,
					maxReach * Math.abs(seamAcross) / Math.max(Math.abs(seamAlong), 1.0e-6D));
			// A step along the seam that carries a point this far out to the link's right.
			double step = half / seamAcross;
			double slant = step * seamAlong;
			double nodeX = (end.leftX() + end.rightX()) * 0.5D;
			double nodeZ = (end.leftZ() + end.rightZ()) * 0.5D;
			return new Section(nodeX - seamX * step, nodeZ - seamZ * step, end.alongBlocks() - slant,
					nodeX + seamX * step, nodeZ + seamZ * step, end.alongBlocks() + slant, end.y(),
					(float) (half / IchorianSigilGougeGeometry.STRIP_HALF_WIDTH), Math.abs(slant));
		}
	}

	private record StripVertex(VertexConsumer consumer, Matrix4f matrix, Surface surface, Style style,
			float acrossAngle, double length, int ends, DoubleUnaryOperator glow) {
		void quad(Section from, Section to) {
			corner(from.leftX(), from.y(), from.leftZ(), -from.across(), from.leftBlocks());
			corner(from.rightX(), from.y(), from.rightZ(), from.across(), from.rightBlocks());
			corner(to.rightX(), to.y(), to.rightZ(), to.across(), to.rightBlocks());
			corner(to.leftX(), to.y(), to.leftZ(), -to.across(), to.leftBlocks());
		}

		private void corner(double x, double y, double z, float across, double alongBlocks) {
			float along = HemoEasing.clamp01((float) (alongBlocks / length));
			x *= surface.scale();
			z *= surface.scale();
			y = surface.height() == null ? y * surface.scale() : surface.height().applyAsDouble(x, z);
			Vec3 camera = surface.camera();
			var blood = style.blood();
			consumer.addVertex(matrix, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z))
					.setColor(blood.red(), blood.green(), blood.blue(), style.opacity())
					.setUv(across, (float) alongBlocks)
					.setUv1(stageCode(style.cutIn()), stageCode(style.fill()))
					.setUv2(stageCode((float) glow.applyAsDouble(along)), stageCode(style.veinReach()) + ends)
					.setNormal(style.seed(), along * 2.0F - 1.0F, acrossAngle);
		}
	}
}
