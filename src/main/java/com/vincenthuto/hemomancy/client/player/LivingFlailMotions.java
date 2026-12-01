package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * How the Living Flail's moves look. The overhand smash is the old Congeatio flail stroke: the handle stirs the head
 * round overhead, then lashes it down in front, with a shudder as it lands. The whirling sweep answers it flat: the
 * head is whirled once over the weapon shoulder, then carried across the front at arm's length. One-handed throughout.
 * {@link #headPull} lets the chain's own sway (LivingFlailRenderHelper) trail and throw the head with each move.
 */
public final class LivingFlailMotions {
	private LivingFlailMotions() {
	}

	public static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingFlailArtRules.OVERHAND_SMASH.id(), smash(LivingFlailArtRules.OVERHAND_SMASH));
		WeaponArtMotions.register(LivingFlailArtRules.WHIRLING_SWEEP.id(), sweep(LivingFlailArtRules.WHIRLING_SWEEP));
	}

	/**
	 * The overhand smash, keyed as the old stroke was (stir at a quarter and a half of the lift, overhead at two thirds of
	 * the wind-up, the lash landing on the move's first strike tick, a short follow-through after it).
	 */
	static WeaponMotion smash(WeaponMove move) {
		float c = contact(move), s1 = c * .23F, s2 = c * .45F, top = c * .68F, f = Math.min(.95F, c + .10F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(top, -2.70F, SMOOTH).to(c, -.20F, IN).to(f, -.05F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(top, -.10F, SMOOTH).to(c, .25F, IN).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(s1, .25F, SMOOTH).to(s2, -.15F, SMOOTH).to(top, .20F, SMOOTH)
						.to(c, 0, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(top, .25F, SMOOTH).to(c, -.22F, IN).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(top, -.40F, SMOOTH).to(c, .30F, IN).to(1, 0, SMOOTH).build())
				.plane(.35F)
				.pitch(SwingCurve.from(0).to(top, .70F, SMOOTH).to(c, -1.25F, IN).to(f, -1.10F, OUT)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(s1, .35F, SMOOTH).to(s2, -.30F, SMOOTH).to(top, .25F, SMOOTH)
						.to(c, -.20F, IN).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(top, .28F, SMOOTH).to(c, -.24F, IN).to(f, -.20F, OUT).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(top, .06F, SMOOTH).to(c, -.28F, IN).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(s1, .06F, SMOOTH).to(top, -.04F, SMOOTH).to(c, -.14F, IN).to(1, 0, SMOOTH).build())
				.jolt(c).build();
	}

	/**
	 * The whirling sweep: the arm rises and the head goes once round over the weapon shoulder (the roll's stir), the
	 * shoulder draws back, then the arm carries the head flat across the front, inward past the far side.
	 */
	static WeaponMotion sweep(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), whirl = c * .45F, coil = c * .85F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(whirl, -1.95F, SMOOTH).to(coil, -1.50F, SMOOTH).to(e, -1.40F, SHARP)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(whirl, -.35F, SMOOTH).to(coil, -.85F, SMOOTH).to(e, .95F, SHARP)
						.to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(whirl, .30F, SMOOTH).to(coil, .15F, SMOOTH).to(e, 0, SHARP).to(1, 0, SMOOTH)
						.build())
				.twist(SwingCurve.from(0).to(coil, .55F, SMOOTH).to(e, -.60F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, -.30F, SMOOTH).to(e, .25F, SHARP).to(1, 0, SMOOTH).build())
				.plane(1.40F)
				.pitch(SwingCurve.from(0).to(whirl, .40F, SMOOTH).to(coil, .55F, SMOOTH).to(e, -1.80F, SHARP)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(whirl * .5F, .35F, SMOOTH).to(whirl, -.30F, SMOOTH).to(coil, -.15F, SMOOTH)
						.to(e, .15F, SHARP).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, .28F, SMOOTH).to(e, -.36F, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(whirl, .12F, SMOOTH).to(coil, .10F, SMOOTH).to(e, -.06F, SHARP)
						.to(1, 0, SMOOTH).build())
				.build();
	}

	/**
	 * Where the move a holder is playing throws the flail's head on its chain, in the chain's sway offsets (x across, z
	 * along; negative z is the way the old vanilla swing threw it): it trails behind through the wind-up and is flung
	 * through the strike. Zero between moves.
	 */
	public static Vec3 headPull(LivingEntity holder) {
		if (!(holder instanceof Player player)) return Vec3.ZERO;
		WeaponArtClientState.Cue cue = WeaponArtClientState.cue(player);
		if (cue == null) return Vec3.ZERO;
		WeaponMove move = LivingFlailArtRules.OVERHAND_SMASH.id().equals(cue.moveId()) ? LivingFlailArtRules.OVERHAND_SMASH
				: LivingFlailArtRules.WHIRLING_SWEEP.id().equals(cue.moveId()) ? LivingFlailArtRules.WHIRLING_SWEEP : null;
		if (move == null) return Vec3.ZERO;
		float progress = (float) (player.level().getGameTime() - cue.start()) / move.total();
		if (progress < 0 || progress >= 1) return Vec3.ZERO;
		float c = contact(move), e = strikeEnd(move);
		// Back through the wind-up, flung hard through the strike, settling over the recovery.
		float pull = progress < c ? -.6F * (progress / c)
				: progress < e ? Mth.lerp((progress - c) / Math.max(.01F, e - c), -.6F, 1.0F)
				: 1.0F - (progress - e) / (1 - e);
		return move == LivingFlailArtRules.OVERHAND_SMASH ? new Vec3(0, 0, -.30 * pull) : new Vec3(-.30 * pull, 0, -.08 * pull);
	}
}
