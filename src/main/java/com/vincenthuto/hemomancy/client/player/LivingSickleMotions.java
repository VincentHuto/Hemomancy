package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Sickle's moves look, ported from the old Mortem sickle stroke: cocked high over the weapon shoulder,
 * hooked down and across so the point bites, then drawn back through the cut to finish low before the far hip. The
 * honed inner curve faces forward from the grip, so first person lays the blade over (roll) to keep the crescent in
 * view. Short Reap plays that reap, a backhand reap that returns across the body, and a deeper harvesting reap; Blood
 * Hook reaches further and pulls the cut back harder, then hooks down from overhead and drags it to the chest.
 */
public final class LivingSickleMotions {
	private LivingSickleMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingSickleArtRules.REAP_CUT.id(), reap(LivingSickleArtRules.REAP_CUT));
		WeaponArtMotions.register(LivingSickleArtRules.RETURN_REAP.id(), returnReap(LivingSickleArtRules.RETURN_REAP));
		WeaponArtMotions.register(LivingSickleArtRules.HARVEST.id(), harvest(LivingSickleArtRules.HARVEST));
		WeaponArtMotions.register(LivingSickleArtRules.HOOK_DRAW.id(), hookDraw(LivingSickleArtRules.HOOK_DRAW));
		WeaponArtMotions.register(LivingSickleArtRules.HOOK_REND.id(), hookRend(LivingSickleArtRules.HOOK_REND));
	}

	/** Short Reap's first cut: the old sickle stroke as it was, its bite on the move's first strike tick. */
	static WeaponMotion reap(WeaponMove move) {
		return reap(move, 1, 1, 0, 1, 1);
	}

	/** Short Reap's finisher: lifted higher, reaching further and finishing lower, the draw a touch longer. */
	static WeaponMotion harvest(WeaponMove move) {
		return reap(move, 1.12F, 1.25F, .20F, 1.3F, 1.2F);
	}

	/** Blood Hook's first draw: the reap reaching well past the crosshair, then pulled hard back toward the reaper. */
	static WeaponMotion hookDraw(WeaponMove move) {
		return reap(move, 1, 1.9F, .10F, 2.6F, 1.4F);
	}

	/**
	 * The reap. {@code lift} raises the cock, {@code reach} drives the point further out at the bite, {@code low} drops
	 * the finish, {@code draw} pulls the cut further back, and {@code span} lengthens the draw after the bite. At
	 * (1, 1, 0, 1, 1) with the bite at .40 it is the old stroke keyframe for keyframe.
	 */
	private static WeaponMotion reap(WeaponMove move, float lift, float reach, float low, float draw, float span) {
		float c = contact(move), k = c * .6F, d = Math.min(.9F, c + .18F * span);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(k, -2.50F * lift, SMOOTH).to(c, -1.05F, IN).to(d, -.40F + low, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(k, -.55F, SMOOTH).to(c, .55F, IN).to(d, .80F, OUT)
						.to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(k, .45F, SMOOTH).to(c, 0, IN).to(d, -.15F, OUT)
						.to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(k, .32F * lift, SMOOTH).to(c, -.32F, IN).to(d, -.22F * draw, OUT)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(k, -.45F, SMOOTH).to(c, .20F, IN).to(d, .30F, OUT)
						.to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(k, -.22F, SMOOTH).to(c, -.32F, IN).to(d, -.40F, OUT)
						.to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(k, .04F, SMOOTH).to(c, .08F, IN).to(d, -.10F - low * .4F, OUT)
						.to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(c, -.14F * reach, IN).to(d, .08F * draw, OUT).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(k, .12F, SMOOTH).to(c, .95F, IN).to(d, 1.00F, OUT)
						.to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(k, .16F * lift, SMOOTH).to(c, -.35F * reach, IN).to(d, -.10F, OUT)
						.to(1, 0, SMOOTH).build())
				.jolt(c).build();
	}

	/**
	 * Short Reap's second cut: from where the first left it, laid over by the far hip, the sickle comes back across the
	 * body and reaps out to the weapon side, the blade rolling the other way.
	 */
	static WeaponMotion returnReap(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .7F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -1.80F, SMOOTH).to(e, -.75F, SHARP).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, .70F, SMOOTH).to(e, -.65F, SHARP).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, -.10F, SMOOTH).to(e, .30F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, -.30F, SMOOTH).to(e, .30F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, .20F, SMOOTH).to(e, -.35F, SHARP).to(1, 0, SMOOTH).build())
				.plane(-.70F)
				.x(SwingCurve.from(0).to(coil, -.34F, SMOOTH).to(e, .22F, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, .10F, SMOOTH).to(e, -.06F, SHARP).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(c, -.12F, IN).to(e, .04F, OUT).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, .85F, SMOOTH).to(e, -.30F, SHARP).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(coil, .30F, SMOOTH).to(e, -.45F, SHARP).to(1, 0, SMOOTH).build())
				.jolt(c).build();
	}

	/** Blood Hook's second draw: raised straight overhead, hooked down in front and dragged back to the chest. */
	static WeaponMotion hookRend(WeaponMove move) {
		float c = contact(move), k = c * .65F, d = Math.min(.9F, c + .22F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(k, -2.90F, SMOOTH).to(c, -1.30F, IN).to(d, -.25F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(k, -.20F, SMOOTH).to(c, .25F, IN).to(d, .45F, OUT).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(k, .25F, SMOOTH).to(c, .05F, IN).to(d, -.10F, OUT).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(k, .25F, SMOOTH).to(c, -.20F, IN).to(d, .15F, OUT).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(k, -.60F, SMOOTH).to(c, .10F, IN).to(d, .35F, OUT).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(k, -.06F, SMOOTH).to(c, -.18F, IN).to(d, -.22F, OUT).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(k, .22F, SMOOTH).to(c, .02F, IN).to(d, -.16F, OUT).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(c, -.30F, IN).to(d, .18F, OUT).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(k, .30F, SMOOTH).to(c, .90F, IN).to(d, 1.00F, OUT).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(k, .50F, SMOOTH).to(c, -.70F, IN).to(d, -.20F, OUT).to(1, 0, SMOOTH).build())
				.jolt(c).build();
	}
}
