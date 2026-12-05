package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

/**
 * One keyframed weapon motion, authored for the right hand and mirrored for the left: the Living strokes and every
 * weapon-art move are built from these.
 *
 * <p>Third person: arm pitch is absolute (negative raises the arm forward); arm yaw is positive inward across the body;
 * arm roll is positive outward (for a hanging arm; a raised arm rolls inward); torso twist is positive with the weapon
 * shoulder drawn back. {@code offX}/{@code offY}/{@code offZ} pose the free arm, its roll mirrored as the weapon arm's. First person follows vanilla's hand transform: {@code plane} yaws the frame in which pitch swings
 * the weapon (0 chops straight down, about 45 degrees cuts diagonally, near 90 degrees sweeps across the screen);
 * negative pitch drives the weapon forward and down. {@code jolt} is the progress at which it bites (-1 for none).
 * {@code blend}, when set, is how the move's pose blends in over the model's own in place of the shared curve (a
 * glaive's quarter-turn roll easing in rather than snapping). {@code custom}, when set, draws the whole first-person frame itself (a turn the channels above cannot express, such
 * as a dagger twisting about its own blade); it is never blended into a two-handed carry.
 */
public record WeaponMotion(SwingCurve armX, SwingCurve armY, SwingCurve armZ, SwingCurve twist, SwingCurve offX,
		SwingCurve offY, SwingCurve offZ, float plane, SwingCurve x, SwingCurve y, SwingCurve z, SwingCurve roll, SwingCurve pitch,
		float jolt, FirstPerson custom, SwingCurve blend) {
	/** A first-person frame drawn whole: the hand at {@code progress} of the move, {@code equip} lowered. */
	@FunctionalInterface
	public interface FirstPerson {
		void apply(PoseStack poses, float progress, float equip, boolean rightHanded);
	}

	/** Vanilla's resting held-item arm pitch, so curves begin and end where the arm already is. */
	public static final float HELD_X = -Mth.PI / 10.0F;
	private static final SwingCurve REST = SwingCurve.from(0).build();
	private static final SwingCurve HELD = SwingCurve.from(HELD_X).build();

	public static Builder builder() {
		return new Builder();
	}

	public ArmPose thirdPerson(float progress, boolean rightHanded, SwingCurve weight) {
		float p = Mth.clamp(progress, 0, 1);
		float side = rightHanded ? 1 : -1;
		return new ArmPose(armX.at(p), -side * armY.at(p), side * armZ.at(p),
				side * twist.at(p), weight.at(p), offX.at(p), side * offY.at(p), -side * offZ.at(p));
	}

	public void firstPerson(PoseStack poses, float progress, float equip, boolean rightHanded, SwingCurve weight) {
		if (custom != null) {
			custom.apply(poses, progress, equip, rightHanded);
			return;
		}
		float p = Mth.clamp(progress, 0, 1);
		rest(poses, equip * (1 - weight.at(p)), rightHanded);
		firstPersonOffsets(poses, p, rightHanded, 1);
	}

	/** Vanilla's resting first-person hand, {@code lowered} of the way down as an item is drawn. */
	public static void rest(PoseStack poses, float lowered, boolean rightHanded) {
		poses.translate(rightHanded ? .56F : -.56F, -.52F - lowered * .6F, -.72F);
	}

	/** The motion's own offsets and turns at {@code progress}, scaled by {@code share}, about the resting hand. */
	public void firstPersonOffsets(PoseStack poses, float progress, boolean rightHanded, float share) {
		float p = Mth.clamp(progress, 0, 1);
		float side = rightHanded ? 1 : -1;
		poses.translate(side * x.at(p) * share, (y.at(p) + jolt(p, jolt)) * share, z.at(p) * share);
		float yaw = side * plane;
		poses.mulPose(Axis.YP.rotation(yaw));
		poses.mulPose(Axis.ZP.rotation(side * roll.at(p) * share));
		poses.mulPose(Axis.XP.rotation(pitch.at(p) * share));
		poses.mulPose(Axis.YP.rotation(-yaw));
	}

	/** A short damped shudder after a weapon bites, so heavy blows read as landing on something. */
	public static float jolt(float progress, float contact) {
		if (contact < 0) return 0;
		float t = (progress - contact) / .18F;
		if (t <= 0 || t >= 1) return 0;
		return .022F * Mth.sin(t * Mth.TWO_PI * 2.0F) * (1 - t) * (1 - t);
	}

	public static final class Builder {
		private SwingCurve armX = HELD, armY = REST, armZ = REST, twist = REST, offX = REST, offY = REST, offZ = REST;
		private SwingCurve x = REST, y = REST, z = REST, roll = REST, pitch = REST;
		private float plane;
		private float jolt = -1;
		private FirstPerson custom;
		private SwingCurve blend;

		private Builder() {
		}

		public Builder armX(SwingCurve c) { armX = c; return this; }
		public Builder armY(SwingCurve c) { armY = c; return this; }
		public Builder armZ(SwingCurve c) { armZ = c; return this; }
		public Builder twist(SwingCurve c) { twist = c; return this; }
		public Builder offX(SwingCurve c) { offX = c; return this; }
		public Builder offY(SwingCurve c) { offY = c; return this; }
		public Builder offZ(SwingCurve c) { offZ = c; return this; }
		public Builder plane(float radians) { plane = radians; return this; }
		public Builder x(SwingCurve c) { x = c; return this; }
		public Builder y(SwingCurve c) { y = c; return this; }
		public Builder z(SwingCurve c) { z = c; return this; }
		public Builder roll(SwingCurve c) { roll = c; return this; }
		public Builder pitch(SwingCurve c) { pitch = c; return this; }
		public Builder jolt(float contact) { jolt = contact; return this; }
		public Builder firstPerson(FirstPerson frame) { custom = frame; return this; }
		public Builder blend(SwingCurve c) { blend = c; return this; }

		public WeaponMotion build() {
			return new WeaponMotion(armX, armY, armZ, twist, offX, offY, offZ, plane, x, y, z, roll, pitch, jolt, custom, blend);
		}
	}
}
