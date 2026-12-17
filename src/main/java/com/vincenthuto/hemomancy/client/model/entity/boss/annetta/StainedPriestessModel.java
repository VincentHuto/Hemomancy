package com.vincenthuto.hemomancy.client.model.entity.boss.annetta;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.StainedPriestessEntity;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import com.vincenthuto.hemomancy.common.entity.boss.annetta.PriestessCombatRules;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.vincenthuto.hemomancy.client.render.entity.boss.annetta.PriestessTendrilRules;

import java.util.Map;
import java.util.WeakHashMap;

/** The authored Priestess rig driven by the encounter’s existing poses and spear IK. */
public class StainedPriestessModel extends HierarchicalModel<StainedPriestessEntity> implements ArmedModel {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Hemomancy.rloc("stained_priestess"), "main");

	protected final ModelPart root;
	protected final ModelPart hips;
	private final ModelPart[] tatters;
	private final ModelPart[] crown;
	private final ModelPart[] wings;
	private final ModelPart[][] wingTips;
	private final Map<StainedPriestessEntity, WingBlend> wingBlends = new WeakHashMap<>();

	private record WingBlend(float[] weights, float time) {}
	protected final ModelPart torso;
	protected final ModelPart chest;
	protected final ModelPart body;
	protected final ModelPart neckStump;
	protected final ModelPart thornHead;
	protected final ModelPart rightArm;
	protected final ModelPart rightForearm;
	protected final ModelPart leftArm;
	protected final ModelPart leftForearm;
	protected final ModelPart rightLeg;
	protected final ModelPart rightShin;
	protected final ModelPart leftLeg;
	protected final ModelPart leftShin;
	protected final ModelPart spear;

	public enum WingPose { FOLDED, SPREAD, SHIELD }

	/** Review-client override for the tendril wings; null in play. */
	public static WingPose reviewWingPose;

	public StainedPriestessModel(ModelPart root) {
		this.root = root.getChild("root");
		this.hips = this.root.getChild("hips");
		this.tatters = new ModelPart[AnnettaBossGeometry.PRIESTESS_TATTERS];
		for (int i = 0; i < tatters.length; i++) tatters[i] = hips.getChild("tatter_" + i);
		this.torso = this.hips.getChild("torso");
		this.chest = this.torso.getChild("chest");
		this.body = this.chest.getChild("body");
		this.neckStump = this.body.getChild("neck_stump");
		this.thornHead = this.neckStump.getChild("thorn_head");
		this.rightArm = this.body.getChild("right_arm");
		this.rightForearm = this.rightArm.getChild("right_forearm");
		this.leftArm = this.body.getChild("left_arm");
		this.leftForearm = this.leftArm.getChild("left_forearm");
		this.rightLeg = this.hips.getChild("right_leg");
		this.rightShin = this.rightLeg.getChild("right_shin");
		this.leftLeg = this.hips.getChild("left_leg");
		this.leftShin = this.leftLeg.getChild("left_shin");
		this.spear = this.body.getChild("spear");
		this.crown = new ModelPart[AnnettaBossGeometry.PRIESTESS_CROWN];
		for (int i = 0; i < crown.length; i++) crown[i] = thornHead.getChild("crown_" + i);
		this.wings = new ModelPart[]{body.getChild("right_wing"), body.getChild("left_wing")};
		this.wingTips = new ModelPart[wings.length][];
		for (int i = 0; i < wings.length; i++) {
			wingTips[i] = wings[i].getAllParts().filter(part -> part.hasChild("finger_tip"))
					.map(part -> part.getChild("finger_tip")).toArray(ModelPart[]::new);
		}
	}

	public static LayerDefinition createBodyLayer() {
		return AnnettaBossGeometry.priestess();
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	/** Pixels from the right hand's grip to the lancea's point, and back to its butt. */
	public static final float SPEAR_TIP = 36.0F, SPEAR_BUTT = 7.6F;
	private static final float SPIN = -Mth.TWO_PI;

	/**
	 * Where the lancea sits: the right hand's grip in body space, its aim relative to her root (pitch up and yaw
	 * toward her left are positive), how firmly the left hand holds the shaft and how far along it, toward the
	 * point when negative.
	 */
	record Grip(float x, float y, float z, float pitch, float yaw, float left, float along) {
		Grip to(Grip b, float t) {
			return t <= 0.0F ? this : t >= 1.0F ? b : new Grip(Mth.lerp(t, x, b.x), Mth.lerp(t, y, b.y), Mth.lerp(t, z, b.z),
					Mth.lerp(t, pitch, b.pitch), Mth.lerp(t, yaw, b.yaw), Mth.lerp(t, left, b.left), Mth.lerp(t, along, b.along));
		}
	}

	// A bladed guard: right hand at the hip, left hand forward on the shaft, point at the target's chest.
	private static final Grip GUARD = new Grip(-4.2F, 2.4F, -6.5F, 0.42F, -1.12F, 1.0F, 9.5F);
	private static final Grip HOVER_CARRY = new Grip(-4.8F, 3.2F, -6.3F, 0.30F, -1.00F, 0.85F, 9.0F);
	private static final Grip LUNGE_DRAW = new Grip(-4.6F, 8.2F, 5.2F, 0.06F, 0.0F, 1.0F, -6.0F);
	private static final Grip LUNGE_THRUST = new Grip(-2.0F, 6.2F, -7.4F, 0.0F, 0.0F, 1.0F, -6.0F);
	private static final Grip REAP_WIND = new Grip(-7.4F, 6.4F, 3.6F, 0.05F, -2.35F, 1.0F, 5.0F);
	private static final Grip REAP_OUT = new Grip(-8.6F, 6.0F, -0.6F, -0.04F, -1.5F, 1.0F, 5.0F);
	private static final Grip RAISED_REVERSED = new Grip(-1.6F, -5.0F, -3.0F, -1.45F, 0.0F, 1.0F, -7.0F);
	private static final Grip PLUNGED = new Grip(-1.0F, 7.6F, -5.6F, -1.35F, 0.0F, 1.0F, -7.0F);
	private static final Grip JAVELIN_DRAW = new Grip(-6.0F, -3.2F, 6.0F, 0.14F, 0.0F, 0.0F, -7.0F);
	private static final Grip JAVELIN_LOOSE = new Grip(-3.4F, -1.2F, -8.2F, -0.12F, 0.0F, 0.0F, -7.0F);
	private static final Grip SWOOP_REAR = new Grip(-4.2F, 0.8F, 3.2F, -0.25F, 0.0F, 1.0F, -7.0F);
	private static final Grip SWOOP_COUCH = new Grip(-3.6F, 7.4F, -3.0F, -0.6F, 0.0F, 1.0F, -7.0F);
	private static final Grip PLUMMET_DROP = new Grip(-1.0F, 8.6F, -3.0F, -1.5F, 0.0F, 1.0F, -7.0F);
	private static final Grip SHIELDED = new Grip(-4.4F, 7.4F, -2.6F, 1.3F, 0.0F, 0.0F, -7.0F);
	private static final Grip FLUNG = new Grip(-10.0F, 3.4F, -1.0F, 0.35F, -1.2F, 0.0F, -7.0F);
	private static final Grip EMERGE_DRAW = new Grip(-5.0F, 9.2F, -3.0F, 1.25F, 0.0F, 0.0F, -7.0F);

	/** How much of the held lancea shows (it leaves her hand with the javelin and grows back out of it). */
	public float spearShown = 1.0F;
	/** Blood gathering on the spear as a javelin charges, 0..1. */
	public float spearCharge;
	/** A blow in progress: the spear layer smears its path. */
	public boolean spearSwinging;

	private static float ramp(float t, float from, float to) {
		float x = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	/** Fast out of the gate and hard into the end: the snap of a thrust or a spin. */
	private static float snap(float t, float from, float to) {
		float x = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
		return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
	}

	private static float wrapLerp(float t, float a, float b) {
		return a + Mth.wrapDegrees((b - a) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * t;
	}

	@Override
	public void setupAnim(StainedPriestessEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
			float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		float partial = ageInTicks - entity.tickCount;
		PriestessCombatRules.Mode mode = entity.getMode();
		float modeTime = entity.modeTime(partial);
		int action = entity.getAction();
		float actionTime = entity.actionTime(partial);
		boolean armed = !entity.getMainHandItem().isEmpty();
		this.spearShown = armed ? 1.0F : 0.0F;
		this.spearCharge = 0.0F;
		this.spearSwinging = false;

		// A corpse worn by something else: the neck lolls and now and then the whole body jerks.
		float twitch = Math.max(0.0F, Mth.sin(ageInTicks * 0.37F) - 0.94F) * 6.0F;
		this.neckStump.zRot = Mth.sin(ageInTicks * 0.05F) * 0.07F + twitch * 0.12F;
		this.neckStump.xRot = twitch * 0.1F;
		this.chest.xRot = Mth.sin(ageInTicks * 0.08F) * 0.035F;

		Grip grip;
		if (mode == PriestessCombatRules.Mode.EMERGING) {
			grip = emerge(modeTime, ageInTicks);
		} else if (entity.isFlying()) {
			grip = fly(mode, modeTime, ageInTicks, action, actionTime);
		} else {
			grip = ground(limbSwing, limbSwingAmount, ageInTicks);
			switch (mode) {
				case SHIELD -> grip = shield();
				case WIND_BLAST -> grip = windBlast(modeTime);
				default -> {
				}
			}
			if (action == StainedPriestessEntity.ACTION_COMBO) grip = combo(actionTime, ageInTicks);
			if (action == StainedPriestessEntity.ACTION_PLANTED) grip = planted(actionTime, ageInTicks);
		}
		if (entity.isFlying() && (mode == PriestessCombatRules.Mode.SHIELD || mode == PriestessCombatRules.Mode.WIND_BLAST)) {
			grip = mode == PriestessCombatRules.Mode.SHIELD ? shield() : windBlast(modeTime);
		}

		float chainYaw = this.hips.yRot + this.torso.yRot + this.chest.yRot;
		this.thornHead.yRot = netHeadYaw * Mth.DEG_TO_RAD - chainYaw;
		this.thornHead.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
		swayTatters(limbSwingAmount, ageInTicks);
		poseInfestation(entity, partial, ageInTicks, mode, modeTime, action, actionTime);
		holdSpear(grip);
	}

	// ---------------------------------------------------------------- stances

	/** On foot: knees soft, body bladed behind the spear, a heavy dragging walk. */
	private Grip ground(float limbSwing, float amount, float ageInTicks) {
		amount = Math.min(1.0F, amount);
		float phase = limbSwing * 0.6662F;
		float stride = Mth.cos(phase) * amount;
		this.hips.y += 0.4F + Math.abs(Mth.cos(phase)) * 0.8F * amount;
		this.rightLeg.xRot = -0.12F + stride * 0.85F;
		this.leftLeg.xRot = -0.08F - stride * 0.85F;
		this.rightShin.xRot = 0.22F + Math.max(0.0F, Mth.sin(phase)) * 1.1F * amount;
		this.leftShin.xRot = 0.18F + Math.max(0.0F, -Mth.sin(phase)) * 1.1F * amount;
		this.rightLeg.zRot = 0.06F;
		this.leftLeg.zRot = -0.06F;
		this.torso.xRot = 0.08F;
		this.torso.yRot = 0.45F - stride * 0.12F;
		this.chest.yRot = 0.1F;
		this.leftArm.zRot = -0.12F;
		return GUARD.to(new Grip(GUARD.x(), GUARD.y() + Mth.sin(phase * 2.0F) * 0.4F * amount, GUARD.z(),
				GUARD.pitch() + Mth.sin(ageInTicks * 0.08F) * 0.03F, GUARD.yaw(), 1.0F, GUARD.along()), 1.0F);
	}

	/** Aloft the legs trail and the body rides each wing beat; the spear hangs ready in one hand. */
	private Grip fly(PriestessCombatRules.Mode mode, float t, float ageInTicks, int action, float actionTime) {
		float sway = Mth.sin(ageInTicks * 0.12F);
		float beat = Mth.sin(ageInTicks * 0.475F);
		this.root.y += beat * 0.7F;
		this.hips.xRot = 0.28F + sway * 0.04F;
		this.rightLeg.xRot = 0.3F + 0.12F * sway;
		this.leftLeg.xRot = 0.12F - 0.12F * sway;
		this.rightShin.xRot = 0.75F - beat * 0.12F;
		this.leftShin.xRot = 0.95F + beat * 0.12F;
		this.torso.xRot = 0.06F - beat * 0.04F;
		this.leftArm.zRot = -0.55F;
		this.leftArm.xRot = 0.15F + 0.08F * sway;
		this.leftForearm.xRot = -0.45F;
		Grip grip = HOVER_CARRY;

		if (mode == PriestessCombatRules.Mode.SWOOP) grip = swoop(t, grip);
		if (mode == PriestessCombatRules.Mode.PLUMMET) grip = plummet(t, grip);
		if (action == StainedPriestessEntity.ACTION_VOLLEY) volley(actionTime);
		if (action == StainedPriestessEntity.ACTION_LANCE) grip = javelin(actionTime, grip);
		return grip;
	}

	/** Spits from the hand: the free arm drives forward and the chest jolts back with the release. */
	private void volley(float t) {
		float cast = ramp(t, 2.0F, 9.0F) * (1.0F - ramp(t, 13.0F, 20.0F));
		float kick = ramp(t, 9.0F, 10.5F) * (1.0F - ramp(t, 11.0F, 17.0F));
		this.leftArm.xRot = Mth.lerp(cast, this.leftArm.xRot, -1.6F);
		this.leftArm.zRot = Mth.lerp(cast, this.leftArm.zRot, -0.05F);
		this.leftArm.yRot = Mth.lerp(cast, 0.0F, -0.2F);
		this.leftForearm.xRot = Mth.lerp(cast, this.leftForearm.xRot, -0.1F);
		this.chest.xRot -= 0.25F * kick;
		this.torso.yRot -= 0.25F * cast;
		this.thornHead.xRot -= 0.35F * kick;
	}

	/**
	 * A javelin throw: coiled back with the lancea over her shoulder and the free arm sighting, a tremor while it
	 * gathers, then the whole body whips through and the empty hand follows the throw down across her.
	 */
	private Grip javelin(float t, Grip carry) {
		float draw = ramp(t, 0.0F, 11.0F);
		float whip = snap(t, PriestessCombatRules.JAVELIN_RELEASE - 1.5F, PriestessCombatRules.JAVELIN_RELEASE + 0.5F);
		float follow = ramp(t, PriestessCombatRules.JAVELIN_RELEASE, PriestessCombatRules.JAVELIN_RELEASE + 9.0F);
		float settle = ramp(t, PriestessCombatRules.JAVELIN_REFORM_START, PriestessCombatRules.JAVELIN_LENGTH);
		float coil = draw * (1.0F - whip);
		float tremor = ramp(t, 7.0F, 12.0F) * (1.0F - whip) * Mth.sin(t * 3.1F) * 0.04F;
		this.spearCharge = ramp(t, 4.0F, PriestessCombatRules.JAVELIN_RELEASE - 1.0F) * (1.0F - whip);
		this.spearShown = Math.min(this.spearShown, PriestessCombatRules.heldSpear(t));
		this.spearSwinging = whip > 0.0F && follow < 1.0F;

		float out = whip * (1.0F - settle);
		this.torso.yRot = 0.7F * coil - 0.55F * out + tremor;
		this.chest.yRot = 0.25F * coil - 0.2F * out;
		this.hips.xRot += -0.4F * coil + 0.4F * out;
		this.chest.xRot += -0.15F * coil + 0.25F * out;
		this.rightLeg.xRot += 0.35F * coil - 0.25F * out;
		this.leftLeg.xRot += -0.45F * coil + 0.4F * out;
		// The free arm sights along the throw, then sweeps back as the body turns through.
		float sight = draw * (1.0F - settle);
		this.leftArm.xRot = Mth.lerp(sight, this.leftArm.xRot, Mth.lerp(whip, -1.5F, 0.55F));
		this.leftArm.yRot = Mth.lerp(sight, 0.0F, Mth.lerp(whip, -0.3F, 0.2F));
		this.leftArm.zRot = Mth.lerp(sight, this.leftArm.zRot, Mth.lerp(whip, -0.1F, -0.5F));
		this.leftForearm.xRot = Mth.lerp(sight, this.leftForearm.xRot, -0.15F);
		this.thornHead.xRot -= 0.15F * coil;

		// With the spear gone the throwing arm carries on through and down.
		this.rightArm.xRot = Mth.lerp(follow, -2.2F, 0.35F);
		this.rightArm.zRot = Mth.lerp(follow, 0.0F, 0.55F);
		this.rightForearm.xRot = -0.3F;
		if (t < PriestessCombatRules.JAVELIN_RELEASE) return carry.to(JAVELIN_DRAW, draw).to(JAVELIN_LOOSE, whip);
		return carry;
	}

	/** Rears back with the point lifted, then dives behind it, couched low with both hands. */
	private Grip swoop(float t, Grip carry) {
		float rear = ramp(t, 0.0F, 6.0F) * (1.0F - ramp(t, PriestessCombatRules.SWOOP_TELEGRAPH - 3.0F, PriestessCombatRules.SWOOP_TELEGRAPH));
		float dive = snap(t, PriestessCombatRules.SWOOP_TELEGRAPH - 3.0F, PriestessCombatRules.SWOOP_TELEGRAPH)
				* (1.0F - ramp(t, PriestessCombatRules.SWOOP_DIVE_END, PriestessCombatRules.SWOOP_DIVE_END + 8.0F));
		this.spearSwinging = dive > 0.5F;
		this.hips.xRot += -0.55F * rear + 0.9F * dive;
		this.torso.xRot += 0.1F * dive;
		this.rightLeg.xRot = Mth.lerp(dive, this.rightLeg.xRot, 0.22F);
		this.leftLeg.xRot = Mth.lerp(dive, this.leftLeg.xRot, 0.12F);
		this.rightShin.xRot = Mth.lerp(dive, this.rightShin.xRot, 0.2F);
		this.leftShin.xRot = Mth.lerp(dive, this.leftShin.xRot, 0.35F);
		this.rightLeg.xRot += 0.4F * rear;
		this.leftLeg.xRot -= 0.3F * rear;
		this.leftShin.xRot += 0.6F * rear;
		return carry.to(SWOOP_REAR, rear).to(SWOOP_COUCH, dive);
	}

	/** Climbs over them, hangs with the point reversed under her, then drops feet first behind it. */
	private Grip plummet(float t, Grip carry) {
		float raise = ramp(t, PriestessCombatRules.PLUMMET_RISE_END - 6.0F, PriestessCombatRules.PLUMMET_RISE_END);
		float drop = snap(t, PriestessCombatRules.PLUMMET_HANG_END - 2.0F, PriestessCombatRules.PLUMMET_HANG_END + 1.0F);
		float hang = raise * (1.0F - drop);
		float tremor = Mth.sin(t * 2.7F) * 0.03F * hang;
		this.spearSwinging = drop > 0.5F;
		this.hips.xRot = Mth.lerp(raise, this.hips.xRot, Mth.lerp(drop, -0.2F, 0.05F)) + tremor;
		this.torso.xRot += -0.2F * hang + 0.25F * drop;
		this.rightLeg.xRot = Mth.lerp(raise, this.rightLeg.xRot, Mth.lerp(drop, -0.6F, 0.05F));
		this.leftLeg.xRot = Mth.lerp(raise, this.leftLeg.xRot, Mth.lerp(drop, -0.3F, -0.05F));
		this.rightShin.xRot = Mth.lerp(raise, this.rightShin.xRot, Mth.lerp(drop, 1.3F, 0.15F));
		this.leftShin.xRot = Mth.lerp(raise, this.leftShin.xRot, Mth.lerp(drop, 1.0F, 0.1F));
		return carry.to(RAISED_REVERSED, raise).to(PLUMMET_DROP, drop);
	}

	/** Hunched inside the wrapped wings, the spear held upright against her. */
	private Grip shield() {
		this.torso.xRot = 0.4F;
		this.chest.xRot += 0.2F;
		this.torso.yRot = 0.1F;
		this.leftArm.xRot = -1.0F;
		this.leftArm.zRot = 0.45F;
		this.leftForearm.xRot = -1.3F;
		return SHIELDED;
	}

	/** Uncurls and throws everything wide, spear flung out to the side. */
	private Grip windBlast(float t) {
		float fling = snap(t, PriestessCombatRules.WIND_BLAST_RELEASE - 3.0F, PriestessCombatRules.WIND_BLAST_RELEASE);
		Grip grip = shield();
		this.torso.xRot = 0.4F * (1.0F - fling) - 0.35F * fling;
		this.chest.xRot = -0.2F * fling;
		this.leftArm.xRot = Mth.lerp(fling, -1.0F, 0.2F);
		this.leftArm.zRot = Mth.lerp(fling, 0.45F, -1.35F);
		this.leftForearm.xRot = Mth.lerp(fling, -1.3F, -0.1F);
		this.thornHead.xRot -= 0.5F * fling;
		return grip.to(FLUNG, fling);
	}

	// ---------------------------------------------------------------- the spear combo

	/** A lunging thrust, a full spinning reap, then a leap that ends with the spear driven into the floor. */
	private Grip combo(float t, float ageInTicks) {
		if (t < PriestessCombatRules.REAP_WIND_START) return lunge(t);
		if (t < PriestessCombatRules.LEAP_CROUCH) return reap(t);
		return leap(t, ageInTicks);
	}

	private Grip lunge(float t) {
		float draw = ramp(t, 0.0F, PriestessCombatRules.LUNGE_WIND_END);
		float thrust = snap(t, PriestessCombatRules.LUNGE_WIND_END, PriestessCombatRules.LUNGE_HIT);
		float back = ramp(t, PriestessCombatRules.LUNGE_HIT + 2.0F, PriestessCombatRules.REAP_WIND_START);
		float stance = Math.max(draw, thrust) * (1.0F - back);
		this.spearSwinging = thrust > 0.0F && back < 0.5F;
		this.hips.y += Mth.lerp(thrust, 2.0F, 3.0F) * stance;
		this.hips.z -= 2.2F * thrust * (1.0F - back);
		this.torso.yRot = Mth.lerp(stance, this.torso.yRot, Mth.lerp(thrust, 0.75F, 0.12F));
		this.torso.xRot = Mth.lerp(stance, this.torso.xRot, Mth.lerp(thrust, 0.16F, 0.5F));
		this.chest.xRot += 0.15F * thrust * (1.0F - back);
		this.leftLeg.xRot = Mth.lerp(stance, this.leftLeg.xRot, Mth.lerp(thrust, -0.6F, -1.05F));
		this.leftShin.xRot = Mth.lerp(stance, this.leftShin.xRot, Mth.lerp(thrust, 0.8F, 1.0F));
		this.rightLeg.xRot = Mth.lerp(stance, this.rightLeg.xRot, Mth.lerp(thrust, 0.45F, 0.78F));
		this.rightShin.xRot = Mth.lerp(stance, this.rightShin.xRot, Mth.lerp(thrust, 0.7F, 0.12F));
		Grip grip = GUARD.to(LUNGE_DRAW, draw).to(LUNGE_THRUST, thrust);
		return grip.to(GUARD, back);
	}

	private Grip reap(float t) {
		float wind = ramp(t, PriestessCombatRules.REAP_WIND_START, PriestessCombatRules.REAP_START);
		float spin = Mth.clamp((t - PriestessCombatRules.REAP_START) / (PriestessCombatRules.REAP_END - PriestessCombatRules.REAP_START), 0.0F, 1.0F);
		float turn = spin * spin * (3.0F - 2.0F * spin);
		float out = ramp(t, PriestessCombatRules.REAP_START - 1.0F, PriestessCombatRules.REAP_START + 1.0F);
		float settle = ramp(t, PriestessCombatRules.REAP_END, PriestessCombatRules.LEAP_CROUCH);
		float lean = out * (1.0F - settle);
		this.spearSwinging = out > 0.0F && settle < 0.3F;
		this.root.yRot = SPIN * turn;
		this.hips.y += 1.6F * Math.max(wind, lean);
		this.torso.yRot = Mth.lerp(wind, this.torso.yRot, 0.95F) * (1.0F - out) + Mth.lerp(settle, -0.25F, 0.45F) * out;
		this.torso.zRot = 0.28F * lean;
		this.torso.xRot = 0.15F + 0.1F * wind;
		this.rightLeg.zRot = Mth.lerp(lean, this.rightLeg.zRot, 0.3F);
		this.leftLeg.zRot = Mth.lerp(lean, this.leftLeg.zRot, -0.12F);
		this.rightLeg.xRot = Mth.lerp(Math.max(wind, lean), this.rightLeg.xRot, -0.35F);
		this.leftLeg.xRot = Mth.lerp(Math.max(wind, lean), this.leftLeg.xRot, 0.3F);
		this.rightShin.xRot = Mth.lerp(Math.max(wind, lean), this.rightShin.xRot, 0.6F);
		this.leftShin.xRot = Mth.lerp(Math.max(wind, lean), this.leftShin.xRot, 0.5F);
		return GUARD.to(REAP_WIND, wind).to(REAP_OUT, out).to(GUARD, settle);
	}

	private Grip leap(float t, float ageInTicks) {
		float crouch = ramp(t, PriestessCombatRules.LEAP_CROUCH, PriestessCombatRules.LEAP_JUMP);
		float air = ramp(t, PriestessCombatRules.LEAP_JUMP, PriestessCombatRules.LEAP_JUMP + 3.0F);
		float drive = snap(t, PriestessCombatRules.PLUNGE_DRIVE, PriestessCombatRules.PLUNGE_HIT);
		float pull = ramp(t, PriestessCombatRules.PLUNGE_PULL, PriestessCombatRules.COMBO_LENGTH);
		this.spearSwinging = drive > 0.0F && drive < 1.0F;
		float squat = crouch * (1.0F - air);
		float tuck = air * (1.0F - drive);
		float kneel = drive * (1.0F - pull);
		this.hips.y += 4.0F * squat + 5.0F * kneel;
		this.torso.xRot = 0.08F + 0.45F * squat - 0.3F * tuck + 0.75F * kneel;
		this.chest.xRot += 0.2F * kneel + Mth.sin(ageInTicks * 0.5F) * 0.04F * kneel;
		this.torso.yRot = this.torso.yRot * (1.0F - Math.max(air, kneel));
		this.rightLeg.xRot = Mth.lerp(squat, this.rightLeg.xRot, -0.9F);
		this.leftLeg.xRot = Mth.lerp(squat, this.leftLeg.xRot, -0.9F);
		this.rightShin.xRot = Mth.lerp(squat, this.rightShin.xRot, 1.5F);
		this.leftShin.xRot = Mth.lerp(squat, this.leftShin.xRot, 1.5F);
		this.rightLeg.xRot = Mth.lerp(tuck, this.rightLeg.xRot, -1.15F);
		this.leftLeg.xRot = Mth.lerp(tuck, this.leftLeg.xRot, -0.7F);
		this.rightShin.xRot = Mth.lerp(tuck, this.rightShin.xRot, 1.9F);
		this.leftShin.xRot = Mth.lerp(tuck, this.leftShin.xRot, 1.4F);
		// Down on the right knee, left foot planted, the spear between them in the floor.
		this.rightLeg.xRot = Mth.lerp(kneel, this.rightLeg.xRot, 0.15F);
		this.rightShin.xRot = Mth.lerp(kneel, this.rightShin.xRot, 1.35F);
		this.leftLeg.xRot = Mth.lerp(kneel, this.leftLeg.xRot, -1.25F);
		this.leftShin.xRot = Mth.lerp(kneel, this.leftShin.xRot, 1.3F);
		Grip grip = GUARD.to(RAISED_REVERSED, ramp(t, PriestessCombatRules.LEAP_CROUCH + 1.0F, PriestessCombatRules.LEAP_JUMP + 2.0F))
				.to(PLUNGED, drive);
		return grip.to(GUARD, pull);
	}

	/** After a plummet: down on one knee with the spear sunk in the floor, then wrenched free. */
	private Grip planted(float t, float ageInTicks) {
		float pull = ramp(t, PriestessCombatRules.PLUMMET_RECOVERY - 8.0F, PriestessCombatRules.PLUMMET_RECOVERY);
		float kneel = 1.0F - pull;
		this.hips.y += 5.0F * kneel;
		this.torso.yRot *= pull;
		this.torso.xRot = Mth.lerp(kneel, this.torso.xRot, 0.8F);
		this.chest.xRot += (0.2F + Mth.sin(ageInTicks * 0.5F) * 0.05F) * kneel;
		this.rightLeg.xRot = Mth.lerp(kneel, this.rightLeg.xRot, 0.15F);
		this.rightShin.xRot = Mth.lerp(kneel, this.rightShin.xRot, 1.35F);
		this.leftLeg.xRot = Mth.lerp(kneel, this.leftLeg.xRot, -1.25F);
		this.leftShin.xRot = Mth.lerp(kneel, this.leftShin.xRot, 1.3F);
		return PLUNGED.to(GUARD, pull);
	}

	// ---------------------------------------------------------------- the rise

	/** Face-down in the pool, she pushes up onto her knees, plants a foot and stands; the spear rises with her. */
	private Grip emerge(float t, float ageInTicks) {
		float push = ramp(t, 6.0F, PriestessCombatRules.PUSH_UP_END);
		float kneel = ramp(t, PriestessCombatRules.PUSH_UP_END - 4.0F, PriestessCombatRules.KNEEL_END);
		float plant = ramp(t, PriestessCombatRules.KNEEL_END + 4.0F, PriestessCombatRules.KNEEL_END + 14.0F);
		float stand = ramp(t, PriestessCombatRules.KNEEL_END + 14.0F, PriestessCombatRules.STAND_END);
		float lying = 1.0F - kneel;
		float knees = kneel * (1.0F - stand);
		float tremble = Mth.sin(ageInTicks * 1.9F) * 0.04F * (1.0F - stand);
		this.root.xRot = Mth.lerp(kneel, Mth.lerp(push, 1.5F, 1.15F), 0.0F);
		this.root.y += Mth.lerp(kneel, Mth.lerp(push, 21.5F, 18.0F), 0.0F);
		this.root.z -= 2.0F * lying;
		this.hips.y += 5.0F * knees;
		this.rightShin.xRot = 1.45F * knees;
		this.leftLeg.xRot = -1.25F * plant * (1.0F - stand);
		this.leftShin.xRot = Mth.lerp(plant, 1.45F * knees, 1.3F * (1.0F - stand));
		this.rightLeg.xRot = 0.1F * knees;
		this.torso.xRot = 0.55F * knees + tremble + 0.08F * stand;
		this.torso.yRot = 0.45F * stand;
		float hands = Mth.lerp(kneel, Mth.lerp(push, -2.9F, -2.0F), Mth.lerp(stand, -0.5F, -0.2F));
		float elbows = -0.7F * push * lying;
		this.rightArm.xRot = hands + tremble;
		this.leftArm.xRot = hands - tremble;
		this.rightForearm.xRot = elbows;
		this.leftForearm.xRot = elbows;
		this.rightArm.zRot = 0.25F * lying;
		this.leftArm.zRot = -0.25F * lying;
		this.thornHead.xRot = 0.4F * lying - 0.3F * ramp(t, PriestessCombatRules.STAND_END - 6.0F, PriestessCombatRules.STAND_END);
		// The spear clots together in her hand out of the pool, upright, and comes down into guard as she stands.
		this.spearShown *= ramp(t, PriestessCombatRules.LANCEA_AT - 1.0F, PriestessCombatRules.LANCEA_AT + 8.0F);
		return EMERGE_DRAW.to(GUARD, stand);
	}

	// ---------------------------------------------------------------- spear and hands

	/** Places the lancea and solves both arms onto its shaft; an empty hand keeps its authored pose. */
	private void holdSpear(Grip grip) {
		Quaternionf chain = new Quaternionf()
				.mul(new Quaternionf().rotationZYX(this.hips.zRot, this.hips.yRot, this.hips.xRot))
				.mul(new Quaternionf().rotationZYX(this.torso.zRot, this.torso.yRot, this.torso.xRot))
				.mul(new Quaternionf().rotationZYX(this.chest.zRot, this.chest.yRot, this.chest.xRot))
				.mul(new Quaternionf().rotationZYX(this.body.zRot, this.body.yRot, this.body.xRot));
		Quaternionf aim = new Quaternionf().rotateY(-grip.yaw()).rotateX(-grip.pitch());
		Quaternionf local = chain.conjugate().mul(aim);
		// Through a matrix: JOML 1.10.5's Quaternionf.getEulerAnglesZYX returns a wrong X angle.
		Vector3f euler = new Matrix3f().set(local).getEulerAnglesZYX(new Vector3f());
		this.spear.x = grip.x();
		this.spear.y = grip.y();
		this.spear.z = grip.z();
		this.spear.xRot = euler.x;
		this.spear.yRot = euler.y;
		this.spear.zRot = euler.z;
		float hold = Mth.clamp(this.spearShown * 1.6F, 0.0F, 1.0F);
		reach(this.rightArm, this.rightForearm, AnnettaBossGeometry.RIGHT_UPPER_ARM, AnnettaBossGeometry.RIGHT_FOREARM,
				grip.x(), grip.y(), grip.z(), -0.8F, 0.5F, 1.0F, hold);
		if (grip.left() > 0.0F) {
			Vector3f along = local.transform(new Vector3f(0.0F, 0.0F, grip.along()));
			reach(this.leftArm, this.leftForearm, AnnettaBossGeometry.LEFT_UPPER_ARM, AnnettaBossGeometry.LEFT_FOREARM,
					grip.x() + along.x, grip.y() + along.y, grip.z() + along.z,
					0.8F, 0.5F, 1.0F, grip.left() * hold);
		}
	}

	/**
	 * Two-bone reach in body space: the upper arm turns so the hand lands on the target with the elbow bent toward
	 * the pole, and the forearm hinges about its own X. Blends from the authored pose by {@code weight}.
	 */
	private static void reach(ModelPart upper, ModelPart fore, float upperLength, float foreLength,
			float tx, float ty, float tz, float poleX, float poleY, float poleZ, float weight) {
		if (weight <= 0.0F) return;
		Vector3f dir = new Vector3f(tx - upper.x, ty - upper.y, tz - upper.z);
		float distance = dir.length();
		if (distance < 1.0E-3F) return;
		dir.div(distance);
		float span = Mth.clamp(distance, Math.abs(upperLength - foreLength) + 0.3F, upperLength + foreLength - 0.05F);
		float cos = (upperLength * upperLength + span * span - foreLength * foreLength) / (2.0F * upperLength * span);
		float angle = (float) Math.acos(Mth.clamp(cos, -1.0F, 1.0F));
		Vector3f bend = new Vector3f(poleX, poleY, poleZ);
		bend.sub(new Vector3f(dir).mul(bend.dot(dir)));
		if (bend.lengthSquared() < 1.0E-6F) bend.set(0.0F, 0.0F, 1.0F).sub(new Vector3f(dir).mul(dir.z));
		bend.normalize();
		Vector3f upperDir = new Vector3f(dir).mul(Mth.cos(angle)).add(new Vector3f(bend).mul(Mth.sin(angle)));
		Vector3f foreDir = new Vector3f(dir).mul(span).sub(new Vector3f(upperDir).mul(upperLength)).normalize();
		Vector3f hinge = new Vector3f(upperDir).cross(foreDir);
		if (hinge.lengthSquared() < 1.0E-6F) hinge.set(upperDir).cross(bend);
		hinge.normalize();
		Vector3f front = new Vector3f(hinge).cross(upperDir);
		// Elbows only flex one way: keep the forearm swinging toward the arm's front.
		if (foreDir.dot(front) > 0.0F) {
			hinge.negate();
			front.negate();
		}
		Vector3f euler = new Matrix3f(hinge.x, hinge.y, hinge.z, upperDir.x, upperDir.y, upperDir.z, front.x, front.y, front.z)
				.getEulerAnglesZYX(new Vector3f());
		float elbow = (float) Math.atan2(foreDir.dot(front), foreDir.dot(upperDir));
		upper.xRot = wrapLerp(weight, upper.xRot, euler.x);
		upper.yRot = wrapLerp(weight, upper.yRot, euler.y);
		upper.zRot = wrapLerp(weight, upper.zRot, euler.z);
		fore.xRot = Mth.lerp(weight, fore.xRot, elbow);
	}

	/** The tatters are individually rigged so the ripped hem can trail each stride. */
	private void swayTatters(float amount, float ageInTicks) {
		for (int i = 0; i < tatters.length; i++) {
			ModelPart tatter = tatters[i];
			ModelPart leg = tatter.x < 0.0F ? this.rightLeg : this.leftLeg;
			boolean front = tatter.z < -1.0F;
			float stride = front ? Math.min(0.0F, leg.xRot) : Math.max(0.0F, leg.xRot);
			tatter.xRot = stride * 0.72F - hips.xRot * 0.62F
					+ Mth.sin(ageInTicks * 0.12F + i * 0.7F) * 0.075F;
			tatter.zRot = Mth.cos(ageInTicks * 0.13F + i) * (0.025F + 0.05F * amount);
		}
	}

	private void poseInfestation(StainedPriestessEntity entity, float partial, float time,
			PriestessCombatRules.Mode mode, float modeTime, int action, float actionTime) {
		PriestessTendrilRules.Pose target = reviewWingPose != null
				? PriestessTendrilRules.Pose.valueOf(reviewWingPose.name())
				: PriestessTendrilRules.Pose.valueOf(entity.getWing().name());
		float dying = Mth.clamp((entity.deathTime > 0 ? entity.deathTime + partial : 0.0F) / 20.0F, 0.0F, 1.0F);
		if (dying > 0.0F) target = PriestessTendrilRules.Pose.FOLDED;
		WingBlend last = wingBlends.get(entity);
		float[] weights = last == null || reviewWingPose != null || time < last.time()
				? PriestessTendrilRules.weightsFor(target)
				: PriestessTendrilRules.stepWeights(last.weights(), target, Mth.clamp(time - last.time(), 0.0F, 5.0F));
		wingBlends.put(entity, new WingBlend(weights, time));
		float spread = weights[PriestessTendrilRules.Pose.SPREAD.ordinal()];
		float folded = weights[PriestessTendrilRules.Pose.FOLDED.ordinal()];
		float shield = weights[PriestessTendrilRules.Pose.SHIELD.ordinal()];
		float wind = mode == PriestessCombatRules.Mode.WIND_BLAST
				? ramp(modeTime, 0.0F, PriestessCombatRules.WIND_BLAST_RELEASE)
					* (1.0F - ramp(modeTime, PriestessCombatRules.WIND_BLAST_RELEASE + 3.0F,
							PriestessCombatRules.WIND_BLAST_RELEASE + 14.0F)) : 0.0F;
		float flare = action == StainedPriestessEntity.ACTION_LANCE
				? ramp(actionTime, 3.0F, 18.0F) * (1.0F - ramp(actionTime, 24.0F, 36.0F)) : 0.0F;
		float sway = Mth.sin(time * (entity.isFlying() ? 0.47F : 0.16F));
		float spasm = entity.hurtTime > 0 ? 0.13F * Mth.sin(time * 2.1F) : 0.0F;
		float growth = entity.wingGrowth(partial);
		for (int i = 0; i < wings.length; i++) {
			ModelPart wing = wings[i];
			float side = Math.signum(wing.x);
			wing.visible = growth > 0.025F;
			wing.xScale = growth * (1.0F - 0.52F * folded - 0.37F * shield);
			wing.yScale = growth * (1.0F - 0.32F * folded - 0.23F * shield);
			wing.zScale = growth;
			wing.yRot = side * (1.22F * shield - 1.18F * folded - 0.23F * flare + 0.24F * wind);
			wing.zRot = side * (0.91F * folded + 0.24F * shield + 0.2F * dying
					+ spread * (sway * (entity.isFlying() ? 0.29F : 0.07F) + spasm - 0.14F * wind));
			wing.xRot = 0.14F * spread * sway;
			for (int j = 0; j < wingTips[i].length; j++) {
				wingTips[i][j].xRot = (0.10F + 0.10F * wind) * Mth.sin(time * 0.34F - j * 0.6F) * (1.0F - dying);
			}
		}

		float headGrowth = entity.headGrowth(partial);
		thornHead.visible = headGrowth > 0.025F;
		thornHead.xScale = thornHead.yScale = thornHead.zScale = headGrowth;
		for (int i = 0; i < crown.length; i++) {
			crown[i].xRot = 0.10F * Mth.sin(time * 0.24F - i) * (1.0F - dying) + 0.32F * dying;
			crown[i].zRot = (0.08F * Mth.cos(time * 0.19F + i) + spasm) * (1.0F - dying);
		}
	}

	// ---------------------------------------------------------------- render spaces

	private void translateToHips(PoseStack poseStack) {
		this.root.translateAndRotate(poseStack);
		this.hips.translateAndRotate(poseStack);
	}

	private void translateToBody(PoseStack poseStack) {
		translateToHips(poseStack);
		this.torso.translateAndRotate(poseStack);
		this.chest.translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
	}

	private void translateToArm(HumanoidArm arm, PoseStack poseStack) {
		translateToBody(poseStack);
		(arm == HumanoidArm.LEFT ? this.leftArm : this.rightArm).translateAndRotate(poseStack);
	}

	private void translateToForearm(HumanoidArm arm, PoseStack poseStack) {
		translateToArm(arm, poseStack);
		(arm == HumanoidArm.LEFT ? this.leftForearm : this.rightForearm).translateAndRotate(poseStack);
	}

	/** The lancea's grip: -Z runs to the point. */
	public void translateToSpear(PoseStack poseStack) {
		translateToBody(poseStack);
		this.spear.translateAndRotate(poseStack);
	}

	@Override
	public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
		translateToForearm(arm, poseStack);
		(arm == HumanoidArm.LEFT ? leftForearm : rightForearm).getChild("grip").translateAndRotate(poseStack);
	}
}
