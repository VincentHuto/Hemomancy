package com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting.echo;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.FruitingContagionRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.network.particle.BloodFlowPacket;
import net.minecraft.world.phys.Vec3;

/** Mortem memories: tearing and extracting flows, rot, debt, the funeral bell and the bloom. */
final class MortemEchoCasts {
	private MortemEchoCasts() {
	}

	static void registerAll() {
		EchoCasts.register("conjure_axe", ctx -> AnimusEchoCasts.conjure(ctx, Form.MORTEM_CONJURE));
		EchoCasts.register("conjure_sickle", ctx -> AnimusEchoCasts.conjure(ctx, Form.MORTEM_CONJURE));
		EchoCasts.register("hemorrhage", MortemEchoCasts::hemorrhage);
		EchoCasts.register("lignum_mortis", ctx -> lignum(ctx, 3, 0.0));
		EchoCasts.register("canopy_mortis", ctx -> lignum(ctx, 4, 1.4));
		EchoCasts.register("worked_lignum", ctx -> lignum(ctx, 5, 0.6));
		EchoCasts.register("exsanguinate", MortemEchoCasts::exsanguinate);
		EchoCasts.register("insatiable_hunger", MortemEchoCasts::hunger);
		EchoCasts.register("grave_debt", MortemEchoCasts::graveDebt);
		EchoCasts.register("blackhearted", MortemEchoCasts::blackhearted);
		EchoCasts.register("funeral_bell", MortemEchoCasts::funeralBell);
		EchoCasts.register("carrion_communion", MortemEchoCasts::communion);
		EchoCasts.register("fruiting_contagion", MortemEchoCasts::contagion);
		EchoCasts.register("crimson_tithe", MortemEchoCasts::tithe);
		EchoCasts.register("bloom_of_rot", MortemEchoCasts::bloomOfRot);
		EchoCasts.register("dead_pledge", MortemEchoCasts::deadPledge);
		EchoCasts.register("gravewalk", MortemEchoCasts::gravewalk);
	}

	private static void hemorrhage(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.blood(BloodFlowPacket.Style.TEAR, ctx.hands(), target, 18);
		EchoScheduler.later(6, () -> EchoFx.burst(Form.MORTEM_BURST, target, ctx.scaled(0.6), 18));
	}

	/** Lignum crawls blood into the floor and lifts it: flows to `count` points, raised by `lift` for the canopy. */
	private static void lignum(EchoCast.EchoContext ctx, int count, double lift) {
		EchoFx.activate(ctx);
		Vec3 base = ctx.targetFeet().add(0, ctx.scaled(lift), 0);
		for (int i = 0; i < count; i++) {
			double t = count == 1 ? 0 : i / (double) (count - 1) * 2 - 1;
			Vec3 point = base.add(ctx.side().scale(ctx.scaled(1.2 * t)));
			EchoScheduler.later(i * 3, () -> {
				EchoFx.blood(BloodFlowPacket.Style.LIGNUM, ctx.hands(), point, 10);
				EchoFx.accent(EnumBloodTemper.MORTEM, null, point, new Vec3(0, -0.15, 0), false);
			});
		}
	}

	private static void exsanguinate(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.impact(ctx, target, ctx.hands());
		EchoScheduler.later(4, () -> {
			EchoFx.blood(BloodFlowPacket.Style.EXTRACTION, target, ctx.chest(), 18);
			EchoFx.burst(Form.MORTEM_BURST, target, ctx.scaled(0.7), 24);
		});
	}

	private static void hunger(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.impact(ctx, target, ctx.hands());
		EchoFx.burst(Form.HUNGER, target, ctx.scaled(1.0), 24);
		EchoScheduler.later(14, () -> EchoFx.burst(Form.HUNGER_COLLAPSE, target, ctx.scaled(1.0), 18));
	}

	private static void graveDebt(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.burst(Form.GRAVE, target, ctx.scaled(1.0), 24);
		EchoScheduler.later(16, () -> {
			EchoFx.burst(Form.MORTEM_BURST, target, ctx.scaled(1.6), 24);
			EchoFx.blood(BloodFlowPacket.Style.EXTRACTION, target, ctx.chest(), 18);
			EchoFx.burst(Form.GRAVE_REFUND, ctx.chest(), ctx.scaled(1.0), 20);
		});
	}

	/** The black heart swells with necrotic saturation, then ruptures. */
	private static void blackhearted(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		EchoFx.cue(Form.BLACK_HEART, ctx.feet(), ctx.feet(), ctx.scaled(1.0), 24, 1);
		EchoScheduler.later(18, () -> EchoFx.cue(Form.BLACKHEART_RUPTURE, ctx.feet().add(0, ctx.scaled(0.8), 0), ctx.feet(),
				ctx.scaled(1.2), 24, 1));
	}

	private static void funeralBell(EchoCast.EchoContext ctx) {
		EchoFx.chargeThen(Form.BELL_CHARGE, ctx, ctx.target(), 28, () -> {
			EchoFx.activate(ctx);
			Vec3 feet = ctx.feet();
			EchoFx.burst(Form.BELL, feet, ctx.scaled(2.6), 40);
			for (Vec3 tolled : EchoMoves.ring(ctx, feet.add(0, ctx.scaled(0.5), 0), 2.6, 3, 0.4))
				EchoScheduler.later(8, () -> EchoFx.cue(Form.MORTEM_BURST, tolled, feet, ctx.scaled(1.1), 20, 1));
		});
	}

	/** Afflicted bodies bleed into the echo along communion flows. */
	private static void communion(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		for (Vec3 source : EchoMoves.fan(ctx, 2, 1.1)) {
			EchoFx.blood(BloodFlowPacket.Style.COMMUNION, source, ctx.chest(), 24);
			EchoFx.burst(Form.COMMUNION, source, ctx.scaled(0.6), 22);
		}
	}

	/** A carrier fruits, then spreads its rot to a neighbour. */
	private static void contagion(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 carrier = ctx.targetFeet();
		Vec3 neighbour = carrier.add(ctx.side().scale(ctx.scaled(1.6)));
		EchoFx.cue(Form.CONTAGION, carrier, carrier, ctx.scaled(1.8), FruitingContagionRules.VISUAL_TICKS, FruitingContagionRules.FRUITING);
		EchoScheduler.later(FruitingContagionRules.BURST_END, () -> {
			EchoFx.cue(Form.CONTAGION, carrier, neighbour, ctx.scaled(1.8), FruitingContagionRules.VISUAL_TICKS, FruitingContagionRules.SPREADING);
			EchoFx.burst(Form.ROT_INFECTION, neighbour, ctx.scaled(1.0), 30);
		});
	}

	/**
	 * The pledge raised against a blow: a knot forms where the target strikes and is drawn to the echo, sinks into its
	 * chest as it falls due, and one more lifts away to the target as it is redeemed.
	 */
	private static void deadPledge(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 target = ctx.target();
		EchoFx.cue(Form.PLEDGE, target, ctx.chest(), 4.0, DeadPledgeRules.KNOT_TICKS, 2);
		EchoScheduler.later(DeadPledgeRules.KNOT_TICKS + 2, () -> EchoFx.cue(Form.PLEDGE_OWED, ctx.chest(), ctx.chest(), 2.0,
				DeadPledgeRules.SINK_TICKS, 1));
		EchoScheduler.later(DeadPledgeRules.KNOT_TICKS + DeadPledgeRules.SINK_TICKS + 4, () -> EchoFx.cue(Form.PLEDGE_OWED, ctx.chest(),
				target, 2.0, DeadPledgeRules.REDEEM_TICKS, 2));
	}

	/** The echo sinks into the floor where it stands, the mound beating under it, and the grave opens ahead as it rises. */
	private static void gravewalk(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		Vec3 feet = ctx.feet();
		EchoFx.cue(Form.GRAVEWALK, feet, feet.add(ctx.forward()), ctx.scaled(1.0), GravewalkRules.PASSAGE_END, GravewalkPassages.CUE_UNDER);
		EchoScheduler.later(GravewalkRules.PASSAGE_END, () -> EchoFx.cue(Form.GRAVE_RISE, feet, feet.add(ctx.forward()),
				GravewalkRules.RISE_REACH, GravewalkPassages.RISE_CUE_TICKS, 10));
	}

	/** Blood borrowed against the body, then the debt collected. */
	/** The Vessel Empties out of the echo: a six-lane star of blood and iron, the first lane toward the loom's front. */
	private static void tithe(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		EchoFx.cue(Form.TITHE_RELEASE, ctx.feet(), ctx.feet().add(ctx.forward()), ctx.scaled(4.0),
				com.vincenthuto.hemomancy.common.manipulation.saint.CrimsonTitheRules.CLOSE_END, 6);
	}

	/** The rot sown round the echo's feet, then the purifier's fire run out across it and the char left behind. */
	private static void bloomOfRot(EchoCast.EchoContext ctx) {
		EchoFx.activate(ctx);
		EchoFx.cue(Form.BLOOM_FIELD, ctx.feet(), ctx.feet(), 0.6, 40, 1);
		EchoScheduler.later(30, () -> EchoFx.cue(Form.BLOOM_IGNITION, ctx.feet(), ctx.feet().add(ctx.forward()), ctx.scaled(3.0),
				com.vincenthuto.hemomancy.common.manipulation.saint.BloomOfRotRules.ASH_END, 1));
	}
}
