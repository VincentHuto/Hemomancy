package com.vincenthuto.hemomancy.client.render.gauge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralRules;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.Arrays;
import java.util.Comparator;

/** Shared radar geometry in face coordinates, with hot right and wet up. */
public final class CrasisFaceRenderer {
	public static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/crasis_gauge.png");
	private static final RenderType FACE = RenderType.entityTranslucent(TEXTURE);
	private static final float WHITE_U = 63.5F / 64.0F;
	private static final float WHITE_V = 31.5F / 32.0F;
	private static final int GLASS = 0xFF102A23;
	private static final int GRID = 0x88376156;
	private static final int SLACK = 0xFF777D79;
	private static final int PALE = 0xFFF0E6D4;
	private static final int CRISIS = 0xFFE0303A;

	private static final EnumBloodTemper[] COMPASS = Arrays.stream(EnumBloodTemper.values())
			.sorted(Comparator.comparingDouble(HumoralRules::angle)).toArray(EnumBloodTemper[]::new);
	private static final Point CENTRE = new Point(0.0F, 0.0F);
	private static final Point[] DIRECTIONS = Arrays.stream(COMPASS).map(temper -> {
		double angle = Math.toRadians(HumoralRules.angle(temper));
		return new Point((float) Math.cos(angle), (float) Math.sin(angle));
	}).toArray(Point[]::new);
	private static final float[] GRID_RINGS = {0.33F, 0.67F, 1.0F};

	private CrasisFaceRenderer() {
	}

	public record Point(float x, float y) {
		private Point scale(float factor) {
			return new Point(x * factor, y * factor);
		}
	}

	@FunctionalInterface
	public interface QuadSink {
		void draw(Point a, Point b, Point c, Point d, int depth, int argb);
	}

	/** Draws over the model's glass. Inactive gauges use the underlying texture alone. */
	public static void draw(PoseStack pose, MultiBufferSource buffers, CrasisDial dial, float radius, float alpha) {
		if (dial.lit() && alpha > 0.0F) drawGraph(dial, worldSink(pose, buffers, radius, alpha));
	}

	/** A camera-facing backing inside the bracer's physical bezel. */
	public static void drawBacked(PoseStack pose, MultiBufferSource buffers, CrasisDial dial, float radius, float alpha) {
		if (alpha <= 0.0F) return;
		QuadSink sink = worldSink(pose, buffers, radius, alpha);
		octagon(sink, 1.10F, -1, GLASS);
		drawGraph(dial, sink);
	}

	/** Emits the grid, filled profile, outline and pool dots in back-to-front order. */
	public static void drawGraph(CrasisDial dial, QuadSink sink) {
		if (!dial.lit()) return;
		Point[] profile = new Point[COMPASS.length];
		for (int i = 0; i < COMPASS.length; i++) {
			Point point = DIRECTIONS[i];
			int next = (i + 1) % COMPASS.length;
			segment(sink, CENTRE, point, 0.043F, 0, GRID);
			for (float ring : GRID_RINGS) {
				segment(sink, point.scale(ring), DIRECTIONS[next].scale(ring), 0.043F, 0, GRID);
			}
			profile[i] = point.scale(dial.spokes()[COMPASS[i].ordinal()]);
		}

		int outline = outlineColor(dial);
		if (!dial.slack()) {
			int fill = (outline & 0xFFFFFF) | 0x4D000000;
			for (int i = 0; i < profile.length; i++) {
				triangle(sink, CENTRE, profile[i], profile[(i + 1) % profile.length], 1, fill);
			}
		}
		float stroke = dial.slack() ? 0.070F : 0.105F;
		for (int i = 0; i < profile.length; i++) {
			segment(sink, profile[i], profile[(i + 1) % profile.length], stroke, 2, outline);
			diamond(sink, profile[i], stroke * 0.5F, 2, outline);
		}
		if (dial.showDots()) {
			for (int i = 0; i < profile.length; i++) {
				EnumBloodTemper temper = COMPASS[i];
				float fill = dial.wells()[temper.ordinal()] / (float) CrasisDial.WELL_STEPS;
				int color = FastColor.ARGB32.lerp(0.55F + fill * 0.45F, GLASS, temperColor(temper));
				diamond(sink, profile[i], 0.055F + fill * 0.055F, 3, color);
			}
		}
	}

	private static int outlineColor(CrasisDial dial) {
		if (dial.slack()) return SLACK;
		return switch (dial.tone()) {
			case PALE -> PALE;
			case LEANING -> FastColor.ARGB32.lerp(0.25F, temperColor(dial.leading()), PALE);
			case CRISIS -> CRISIS;
		};
	}

	private static int temperColor(EnumBloodTemper temper) {
		return 0xFF000000 | temper.getColor().getColor();
	}

	private static void octagon(QuadSink sink, float radius, int depth, int color) {
		for (int i = 0; i < DIRECTIONS.length; i++) {
			triangle(sink, CENTRE, DIRECTIONS[i].scale(radius), DIRECTIONS[(i + 1) % DIRECTIONS.length].scale(radius),
					depth, color);
		}
	}

	private static void triangle(QuadSink sink, Point a, Point b, Point c, int depth, int color) {
		sink.draw(a, b, c, c, depth, color);
	}

	private static void segment(QuadSink sink, Point a, Point b, float width, int depth, int color) {
		float dx = b.x - a.x;
		float dy = b.y - a.y;
		float scale = width * 0.5F / (float) Math.hypot(dx, dy);
		float nx = -dy * scale;
		float ny = dx * scale;
		sink.draw(new Point(a.x + nx, a.y + ny), new Point(a.x - nx, a.y - ny),
				new Point(b.x - nx, b.y - ny), new Point(b.x + nx, b.y + ny), depth, color);
	}

	private static void diamond(QuadSink sink, Point p, float radius, int depth, int color) {
		sink.draw(new Point(p.x - radius, p.y), new Point(p.x, p.y - radius),
				new Point(p.x + radius, p.y), new Point(p.x, p.y + radius), depth, color);
	}

	private static QuadSink worldSink(PoseStack pose, MultiBufferSource buffers, float radius, float alpha) {
		VertexConsumer buffer = buffers.getBuffer(FACE);
		PoseStack.Pose last = pose.last();
		return (a, b, c, d, depth, argb) -> {
			int color = (Math.round((argb >>> 24) * alpha) << 24) | (argb & 0xFFFFFF);
			float z = depth * 0.00012F;
			vertex(last, buffer, a, radius, z, color);
			vertex(last, buffer, b, radius, z, color);
			vertex(last, buffer, c, radius, z, color);
			vertex(last, buffer, d, radius, z, color);
		};
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Point p, float radius, float z, int color) {
		buffer.addVertex(pose, p.x * radius, p.y * radius, z).setColor(color).setUv(WHITE_U, WHITE_V)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
	}
}
