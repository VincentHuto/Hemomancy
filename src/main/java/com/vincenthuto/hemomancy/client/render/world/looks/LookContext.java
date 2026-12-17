package com.vincenthuto.hemomancy.client.render.world.looks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.render.world.CasterFrame;
import com.vincenthuto.hemomancy.client.render.world.LuxUmbraBatch;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * What the manipulation renderer hands a look for one cue in one pass: the cue's packet (a charge's already aimed this
 * frame), the pose stack moved to {@code from}, the buffers, the translucent batch ({@code flows}) and whether this is
 * the solid pass; the camera, its right and up axes; the frame's partial tick and animation {@code time}; the cue's
 * {@code age} in ticks and its lifecycle values ({@code opacity} for a look on its own timeline, {@code formation} and
 * {@code presence} for the shared entrance and exit fades, {@code born}, {@code retiring}); the entity the cue rides
 * (null for a burst); and {@code plain}, the cue's plain bit: true when the plain kit's caster had no Temper or a
 * Temper other than Animus set at the Staff Cradle (plain blood), false with Animus set and for every cue that carries
 * no bit. It is read once as the cue arrives and kept for the cue's life, so a look never flips mid-draw and an onlooker
 * draws the caster's case. A plain-kit look picks its blood with {@link #kitMaterial()}.
 */
public record LookContext(ManipulationVisualPacket packet, PoseStack poses, MultiBufferSource buffers, LuxUmbraBatch flows,
		boolean solids, Vec3 camera, Vec3 from, Vec3 right, Vec3 up, float partialTick, double time, float age,
		float opacity, float formation, float presence, long born, boolean retiring, @Nullable Entity source,
		ClientLevel level, ManipulationVisualRenderer.Cue cue, boolean plain) {

	/** The camera as an offset from the cue's anchor, the {@code eye} every geometry class takes. */
	public Vec3 eye() {
		return camera.subtract(from);
	}

	/** The caster's pose for a look that rides its body: hand, look and motion as offsets from its feet. */
	public CasterFrame frame() {
		return ManipulationVisualRenderer.frame(this);
	}

	/** The plain kit's blood for this cue: plain blood when {@code plain}, Animus otherwise (2026-12-07). */
	public LuxUmbraBatch.Material kitMaterial() {
		return ManipulationVisualRenderer.kit(this);
	}

	/** The same cue as another form: a look waiting on its reserved form draws the shared form's old look through this. */
	public LookContext withForm(Form form) {
		var moved = new ManipulationVisualPacket(form, packet.entityId(), packet.from(), packet.to(), packet.radius(),
				packet.ticks(), packet.count());
		return new LookContext(moved, poses, buffers, flows, solids, camera, from, right, up, partialTick, time, age,
				opacity, formation, presence, born, retiring, source, level, cue, plain);
	}
}
