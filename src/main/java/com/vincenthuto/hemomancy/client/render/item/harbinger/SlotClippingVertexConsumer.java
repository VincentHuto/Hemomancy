package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a model's quads to its GUI slot, so a long weapon framed larger than the slot ends cleanly at the slot's edge instead
 * of spilling over its neighbours (nothing clips an item drawn in a slot). The slot is the unit square x, y in 0..1 of the
 * pose the item renderer was handed for the GUI context; the GUI projection is orthographic along z, so cutting in x and y
 * is exact. Takes the bulk {@link #addVertex(float, float, float, int, float, float, int, int, float, float, float)} that
 * {@code ModelPart} writes; a cut polygon is written back as quads (a triangle as a quad with its last corner twice).
 */
final class SlotClippingVertexConsumer implements VertexConsumer {
	private record Corner(Vector3f at, float sx, float sy, float u, float v) {
		Corner toward(Corner other, float t) {
			return new Corner(new Vector3f(at).lerp(other.at, t), sx + (other.sx - sx) * t, sy + (other.sy - sy) * t,
					u + (other.u - u) * t, v + (other.v - v) * t);
		}
	}

	private final VertexConsumer delegate;
	private final Matrix4f toSlot;
	private final Corner[] quad = new Corner[4];
	private int filled;
	private int color, overlay, light;
	private float nx, ny, nz;

	/** {@code slotPose} is the pose the renderer received for the GUI context, before any framing. */
	SlotClippingVertexConsumer(VertexConsumer delegate, Matrix4f slotPose) {
		this.delegate = delegate;
		this.toSlot = new Matrix4f(slotPose).invert();
	}

	@Override
	public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny,
			float nz) {
		Vector3f slot = toSlot.transformPosition(new Vector3f(x, y, z));
		quad[filled++] = new Corner(new Vector3f(x, y, z), slot.x, slot.y, u, v);
		if (filled < 4) return;
		filled = 0;
		this.color = color;
		this.overlay = overlay;
		this.light = light;
		this.nx = nx;
		this.ny = ny;
		this.nz = nz;
		List<Corner> polygon = List.of(quad);
		polygon = cut(polygon, 0, 0F, false);
		polygon = cut(polygon, 0, 1F, true);
		polygon = cut(polygon, 1, 0F, false);
		polygon = cut(polygon, 1, 1F, true);
		if (polygon.size() < 3) return;
		for (int i = 1; i + 1 < polygon.size(); i += 2) {
			Corner last = polygon.get(Math.min(i + 2, polygon.size() - 1));
			emit(polygon.get(0));
			emit(polygon.get(i));
			emit(polygon.get(i + 1));
			emit(last);
		}
	}

	/** One Sutherland-Hodgman pass: keeps the side of {@code axis} (0 = x, 1 = y) at or below {@code edge} when {@code max}. */
	private static List<Corner> cut(List<Corner> polygon, int axis, float edge, boolean max) {
		List<Corner> kept = new ArrayList<>(polygon.size() + 2);
		for (int i = 0; i < polygon.size(); i++) {
			Corner a = polygon.get(i), b = polygon.get((i + 1) % polygon.size());
			float da = inside(a, axis, edge, max), db = inside(b, axis, edge, max);
			if (da >= 0) kept.add(a);
			if ((da >= 0) != (db >= 0)) kept.add(a.toward(b, da / (da - db)));
		}
		return kept;
	}

	/** How far inside the edge a corner lies (negative outside). */
	private static float inside(Corner corner, int axis, float edge, boolean max) {
		float value = axis == 0 ? corner.sx : corner.sy;
		return max ? edge - value : value - edge;
	}

	private void emit(Corner corner) {
		delegate.addVertex(corner.at.x, corner.at.y, corner.at.z, color, corner.u, corner.v, overlay, light, nx, ny, nz);
	}

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}

	@Override
	public VertexConsumer setColor(int red, int green, int blue, int alpha) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}

	@Override
	public VertexConsumer setUv1(int u, int v) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}

	@Override
	public VertexConsumer setUv2(int u, int v) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}

	@Override
	public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
		throw new UnsupportedOperationException("the slot clip takes whole vertices");
	}
}
