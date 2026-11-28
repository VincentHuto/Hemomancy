package com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting.echo;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteRules;
import com.vincenthuto.hemomancy.common.network.particle.BloodFlowPacket;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.world.phys.Vec3;

/** Animus memories, each echoing its live cues: blood shots, bindings, riposte, avatar, clouds, rush, coronation. */
final class AnimusEchoCasts {
	private static final ParticleColor ANIMUS_RED = new ParticleColor(214, 18, 48);

	private AnimusEchoCasts() {
	}

	static void registerAll() {
		EchoCasts.register("blood_shot", ctx -> bloodShot(ctx, 0));
		EchoCasts.register("guided_blood_shot", ctx -> bloodShot(ctx, 1));
		EchoCasts.register("hematic_mortar", AnimusEchoCasts::mortar);
		EchoCasts.register("sanguine_halo", AnimusEchoCasts::halo);
		EchoCasts.register("blood_binding", ctx -> binding(ctx, 0, 30));
		EchoCasts.register("lingering_blood_binding", ctx -> binding(ctx, 0, 60));
		EchoCasts.register("chain_blood_binding", ctx -> binding(ctx, 2, 24));
		EchoCasts.register("blood_lattice", ctx -> binding(ctx, 3, 40));
		EchoCasts.register("tendon_line", AnimusEchoCasts::tendonLine);
		EchoCasts.register("blood_lash", AnimusEchoCasts::bloodLash);
		EchoCasts.register("living_land", AnimusEchoCasts::livingLand);
		EchoCasts.register("venous_cling", AnimusEchoCasts::venousCling);
		EchoCasts.register("hematic_tide", AnimusEchoCasts::hematicTide);
		EchoCasts.register("hematic_slab", AnimusEchoCasts::hematicSlab);
		EchoCasts.register("hematic_riposte", AnimusEchoCasts::riposte);
		EchoCasts.register("summon_avatar", ctx -> avatar(ctx, 1));
		EchoCasts.register("summon_avatar_arms", ctx -> avatar(ctx, 2));
		EchoCasts.register("summon_avatar_armor", ctx -> avatar(ctx, 3));
		EchoCasts.register("summon_avatar_legs", ctx -> avatar(ctx, 4));
		EchoCasts.register("summon_avatar_complete", ctx -> avatar(ctx, 5));
		EchoCasts.register("blood_cloud", ctx -> cloud(ctx, 1.25, 1));
		EchoCasts.register("expansive_blood_cloud", ctx -> cloud(ctx, 2.4, 2));
		EchoCasts.register("pursuing_blood_cloud", ctx -> cloud(ctx, 2.0, 3));
		EchoCasts.register("sanguine_tempest", ctx -> cloud(ctx, 2.2, 4));
		EchoCasts.register("blood_rush", AnimusEchoCasts::rush);
		EchoCasts.register("blood_aneurysm", AnimusEchoCasts::aneurysm);
		EchoCasts.register("vital_effusion", AnimusEchoCasts::vitalEffusion);
		EchoCasts.register("conjure_blade", ctx -> conjure(ctx, Form.ANIMUS_CONJURE));
		EchoCasts.register("crimson_coronation", AnimusEchoCasts::coronation);
	}

	/** A blood shot (`form` 0 plain, 1 guided) from the hands to the target, splashing where it strikes. */
	private static void bloodShot(EchoCast.EchoContext ctx, int form) {
		EchoFx.activate(ctx);
		Vec3 from = ctx.hands(), to = ctx.target();
		EchoMoves.shot(ctx, from, to, 6, shot -> {
			if (form == 1) shot.setHomingTarget(null, 0);
		}, () -> {
			EchoFx.cue(Form.BLOOD_SPLASH, to, to.add(to.subtract(from).normalize()), ctx.scaled(0.9), 16, 1);
			EchoFx.impact(ctx, to, from);
		});
	}

	private static void mortar(EchoCast.EchoContext ctx) {
		Vec3 aim = ctx.target();
		EchoFx.chargeThen(Form.MORTAR_CHARGE, ctx, aim, 20, () -> {
			EchoFx.activate(ctx);
			Vec3 from = ctx.hands(), to = ctx.targetFeet();
			EchoMoves.shot(ctx, from, to, 10, shot -> shot.setMortar(true),
					() -> EchoFx.cue(Form.BLOOD_SPLASH, to, to.add(0, 1, 0), ctx.scaled(2.0), 16, 3));
		});
	}

	/** Five shots ringing the echo, then loosed one after another at the target. */
	private static void halo(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3[] ring = EchoMoves.ring(ctx, ctx.chest().add(0, ctx.scaled(0.4), 0), 0.9, 5, 0);
		for (int i = 0; i < ring.length; i++) {
			Vec3 from = ring[i];
			Vec3 to = ctx.target().add(ctx.side().scale(ctx.scaled((i - 2) * 0.3)));
			EchoScheduler.later(i * 4, () -> EchoMoves.shot(ctx, from, to, 6, shot -> {}, () -> {
				EchoFx.cue(Form.BLOOD_SPLASH, to, to.add(to.subtract(from).normalize()), ctx.scaled(0.7), 16, 1);
				EchoFx.impact(ctx, to, from);
			}));
		}
	}

	/** A tearing blood flow from the hands to the target, then chained on to `chain` more points. */
	private static void binding(EchoCast.EchoContext ctx, int chain, int ticks) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.blood(BloodFlowPacket.Style.TEAR, ctx.hands(), target, ticks);
		Vec3[] onward = EchoMoves.ring(ctx, ctx.targetFeet().add(0, ctx.scaled(1.0), 0), 1.4, Math.max(chain, 1), 0.6);
		Vec3 previous = target;
		for (int i = 0; i < chain; i++) {
			Vec3 from = chain == 3 ? target : previous, to = onward[i];
			EchoScheduler.later(4 + i * 4, () -> EchoFx.blood(BloodFlowPacket.Style.TEAR, from, to, ticks));
			previous = to;
		}
	}

	/** The Tendon Line thrown up and ahead to a root, then drawn taut along its length. */
	private static void tendonLine(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 root = ctx.ahead(2.2).add(0, ctx.scaled(1.2), 0);
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), root, 40);
		EchoScheduler.later(6, () -> EchoFx.cue(Form.THREAD, ctx.hands(), root, ctx.scaled(0.35), 14));
	}

	/** A lash of living blood swung out from the hands, cracking ahead with a splash. */
	private static void bloodLash(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 tip = ctx.ahead(3.0).add(0, ctx.scaled(0.6), 0);
		EchoFx.cue(Form.THREAD, ctx.hands(), tip, ctx.scaled(0.35), 12);
		EchoScheduler.later(8, () -> {
			EchoFx.cue(Form.BLOOD_SPLASH, tip, tip.add(ctx.forward()), ctx.scaled(0.8), 16, 1);
			EchoFx.claw(tip, ctx.forward(), ANIMUS_RED, false, 0.5F * ctx.figure());
		});
	}

	/** Ground woken ahead of the figure: blood sinks into the floor, then a tooth of earth breaks out of it. */
	private static void livingLand(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 patch = ctx.ahead(2.0);
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), patch, 30);
		EchoScheduler.later(10, () -> EchoFx.cue(Form.ANIMUS_IMPACT, patch, patch.add(0, ctx.scaled(1.2), 0), ctx.scaled(0.8), 14));
	}

	/** The figure's hands rooted to a face beside it by short veins. */
	private static void venousCling(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 face = ctx.ahead(0.9).add(0, ctx.scaled(0.8), 0);
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), face, 24);
		EchoScheduler.later(6, () -> EchoFx.cue(Form.THREAD, ctx.hands(), face, ctx.scaled(0.25), 12));
	}

	/** Blood pooled at the figure's feet, then a crest rolling away ahead of it, a wave a step. */
	private static void hematicTide(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 gather = ctx.ahead(0.9);
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), gather, 24);
		for (int step = 0; step < 3; step++) {
			double out = 1.6 + step * 1.2;
			EchoScheduler.later(12 + step * 5, () -> {
				Vec3 front = ctx.ahead(out);
				EchoFx.cue(Form.ANIMUS_IMPACT, front, front.add(ctx.forward()), ctx.scaled(0.9 + 0.2 * out / 4.0), 12);
			});
		}
	}

	/** A slab of blood stood up out of the floor before the figure, fed from its hands. */
	private static void hematicSlab(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 foot = ctx.ahead(1.6);
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), foot, 18);
		EchoScheduler.later(8, () -> EchoFx.cue(Form.ANIMUS_CONJURE, foot, foot.add(0, ctx.scaled(1.4), 0), ctx.scaled(0.9), 24, 1));
	}

	/** The parry stance, a claw of blood across the blade, and the strike it returns. */
	private static void riposte(EchoCast.EchoContext ctx) {
		Vec3 feet = ctx.feet();
		EchoFx.cue(Form.RIPOSTE, feet, feet, ctx.scaled(1.0), 0, HematicRiposteRules.encodeSeed(1, 2));
		EchoFx.cue(Form.RIPOSTE, feet, feet, ctx.scaled(1.0), HematicRiposteRules.VISUAL_TICKS, HematicRiposteRules.encodeSeed(1, 2));
		EchoScheduler.later(6, () -> {
			Vec3 contact = ctx.ahead(0.9);
			EchoFx.cue(Form.RIPOSTE_STRIKE, contact, contact.add(ctx.forward()), ctx.scaled(1.0), 10, 1);
			EchoFx.claw(contact, ctx.forward(), ANIMUS_RED, false, 0.65F * ctx.figure());
			EchoFx.particles(HemoParticleData.bloodCell(ANIMUS_RED), contact, 6, ctx.scaled(0.3), Vec3.ZERO);
		});
	}

	/** The avatar takes shape in parts: arms, armour, legs, or the whole figure in conjured blood. */
	private static void avatar(EchoCast.EchoContext ctx, int part) {
		EchoFx.activate(ctx);
		Vec3 feet = ctx.feet();
		EchoFx.cue(Form.ANIMUS_CONJURE, feet, feet, ctx.scaled(part == 5 ? 1.0 : 0.6), 24, 1);
		double[] heights = switch (part) {
			case 2 -> new double[]{1.2, 1.3};
			case 3 -> new double[]{0.9, 1.3, 1.6};
			case 4 -> new double[]{0.3, 0.6};
			case 5 -> new double[]{0.3, 0.9, 1.4, 1.9};
			default -> new double[]{1.0};
		};
		for (int i = 0; i < heights.length; i++) {
			Vec3 at = feet.add(0, ctx.scaled(heights[i]), 0);
			EchoScheduler.later(i * 3, () -> {
				EchoFx.accent(EnumBloodTemper.ANIMUS, null, at, Vec3.ZERO, false);
				EchoFx.particles(HemoParticleData.bloodCell(ANIMUS_RED), at, 4, ctx.scaled(0.5), new Vec3(0, 0.01, 0));
			});
		}
	}

	/** A cloud of blood blooming over the target, its size and mode by variant. */
	private static void cloud(EchoCast.EchoContext ctx, double radius, int mode) {
		EchoFx.activate(ctx);
		Vec3 at = ctx.target();
		EchoFx.blood(BloodFlowPacket.Style.LIVING, ctx.hands(), at, 12);
		EchoScheduler.later(8, () -> EchoFx.cue(Form.CLOUD, at, at, ctx.scaled(radius), 50, mode));
	}

	private static void rush(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		EchoFx.cue(Form.RUSH, ctx.feet(), ctx.feet(), ctx.scaled(1.0), 20, 1);
		EchoFx.accent(EnumBloodTemper.ANIMUS, null, ctx.ahead(0.8), ctx.forward(), true);
	}

	private static void aneurysm(EchoCast.EchoContext ctx) {
		Vec3 target = ctx.target();
		EchoFx.chargeThen(Form.ANEURYSM_CHARGE, ctx, target, 24, () -> {
			EchoFx.activate(ctx);
			EchoFx.cue(Form.ANEURYSM_RUPTURE, target, ctx.chest(), ctx.scaled(2.4), 28, 1);
			EchoFx.impact(ctx, target, ctx.hands());
		});
	}

	/** Living blood coaxing growth from the floor: three sprouts before the echo. */
	private static void vitalEffusion(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 base = ctx.targetFeet();
		for (int i = -1; i <= 1; i++) {
			Vec3 ground = base.add(ctx.side().scale(ctx.scaled(i * 0.9)));
			EchoScheduler.later((i + 1) * 3, () -> EchoFx.cue(Form.GROWTH, ground, ground.add(0, ctx.scaled(0.5), 0), ctx.scaled(0.35), 24, 1));
		}
	}

	/** A living weapon form conjured in the echo's hands. */
	static void conjure(EchoCast.EchoContext ctx, Form form) {
		EchoFx.activate(ctx);
		EchoFx.cue(form, ctx.feet(), ctx.feet(), ctx.scaled(0.5), 20, 1);
	}

	/** The crown of swords gathers, then one sword is loosed at the target. */
	private static void coronation(EchoCast.EchoContext ctx) {
		Vec3 aim = ctx.target();
		EchoFx.chargeThen(Form.CROWN_CHARGE, ctx, aim, 28, () -> {
			EchoFx.activate(ctx);
			Vec3 feet = ctx.feet();
			EchoFx.cue(Form.CROWN, feet, feet, ctx.scaled(1.15), 0, 8);
			EchoFx.cue(Form.CROWN, feet, feet, ctx.scaled(1.15), 40, 8);
			EchoScheduler.later(12, () -> {
				Vec3 from = feet.add(0, ctx.scaled(3.05), 0), to = ctx.target();
				EchoMoves.needle(ctx, from, to, 6, needle -> needle.setCoronationSword(true), () -> {
					EchoFx.cue(Form.ANIMUS_IMPACT, to, to.add(to.subtract(from).normalize()), ctx.scaled(1.0), 16, 1);
					EchoFx.impact(ctx, to, from);
				});
			});
		});
	}
}
