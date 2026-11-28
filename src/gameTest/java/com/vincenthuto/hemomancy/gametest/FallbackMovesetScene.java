package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Every fallback is visible (the owner's decision, 2026-11-27): the moveset panel with a school move that cannot answer
 * dimmed, its reason under it and the plain move answering in its corner, and a fallback press in third person showing
 * plain blood's rush. Tenebris in daylight and in shade, Ductilis with and without a charged body, Flammeus in the air.
 * {@code -PmovesetOnly=fallback} runs only these.
 */
public final class FallbackMovesetScene implements MovesetTuningScene {
	private static final String ECLIPSE = "blood_eclipse";
	private static final String GAZE = "deadly_gaze";
	private static final String FLAME = "crimson_flame_conjuration";
	private static final List<String> LEARNED = List.of("blood_rush", "venous_cling", "hematic_riposte", "blood_lash",
			"void_shroud", "umbral_step", ECLIPSE, GAZE, "saltatory_conduction", "sanguine_ward", FLAME, "scalding_updraft");
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 NEAR_CHEST = NEAR.add(0, 1.2, 0);
	private static final Vec3 DOWN_THE_ARENA = new Vec3(0.5, 1.6, 12.0);
	private static final long MIDNIGHT = 18000L, NOON = 6000L;
	private static final int LONG = 20 * 60 * 20;

	@Override
	public String name() {
		return "fallback";
	}

	@Override
	public List<MovesetTuningClient.Shot> shots() {
		return List.of(
				// Tenebris at noon: the guard and the step dimmed, "needs shade", the plain block and the rush in their corners.
				shot("fallback-tenebris-hud-light", ECLIPSE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
						mc -> !shaded(mc) && notReady(mc, MovesetSlot.GUARD) && notReady(mc, MovesetSlot.MOVE) && MovesetTuningClient.waited(10),
						2, 1, FallbackMovesetScene::litScene),
				// The fallback rush at noon, from the side: plain blood's look, never the step's.
				shot("fallback-tenebris-rush-light-third-person", ECLIPSE, true, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.MOVE_TAP,
						mc -> daySeen(mc) && !shaded(mc) && mc.player.getDeltaMovement().horizontalDistance() > 0.4D, 0, 3, FallbackMovesetScene::litScene),
				// The fallback hold at noon, from the side: the plain block's pose and shield, never the slip's.
				shot("fallback-tenebris-guard-light-third-person", ECLIPSE, true, STAND, NEAR_CHEST, MovesetTuningClient.Input.SNEAK_HOLD_USE,
						mc -> daySeen(mc) && !shaded(mc) && MovesetTuningClient.guardUp(mc, 8), 0, 1, FallbackMovesetScene::litScene),
				// Tenebris at midnight: both lit again.
				shot("fallback-tenebris-hud-shade", ECLIPSE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
						mc -> shaded(mc) && ready(mc, MovesetSlot.GUARD) && ready(mc, MovesetSlot.MOVE) && MovesetTuningClient.waited(10),
						2, 1, FallbackMovesetScene::darkScene),
				// Ductilis: a husk ahead with no charge (the run dimmed, "no charged body"), then charged (lit).
				shot("fallback-ductilis-hud-uncharged", GAZE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
						mc -> MovesetTuningClient.waited(10) && notReady(mc, MovesetSlot.MOVE), 2, 1, FallbackMovesetScene::unchargedScene),
				shot("fallback-ductilis-hud-charged", GAZE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
						mc -> MovesetTuningClient.waited(10) && ready(mc, MovesetSlot.MOVE), 2, 1, FallbackMovesetScene::chargedScene),
				// Flammeus lifted off its footing: the Updraft dimmed, "in the air".
				shot("fallback-flammeus-hud-air", FLAME, false, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.NONE,
						mc -> !mc.player.onGround() && notReady(mc, MovesetSlot.MOVE) && MovesetTuningClient.waited(12), 0, 1,
						FallbackMovesetScene::airScene));
	}

	private static MovesetTuningClient.Shot shot(String name, String family, boolean third, Vec3 stand, Vec3 aim,
			MovesetTuningClient.Input input, Predicate<Minecraft> ready, int delay, int stills,
			BiConsumer<ServerLevel, ServerPlayer> scene) {
		return new MovesetTuningClient.Shot(name, family, StaffGrip.WEAPON, third, stand, aim, input, ready, delay, stills, scene);
	}

	// ── What a shot waits on ──

	private static boolean shaded(Minecraft mc) {
		return TenebrisShade.dark(mc.level, mc.player.blockPosition());
	}

	/** The client has the noon the scene set (the server sends the hour once a second). */
	private static boolean daySeen(Minecraft mc) {
		return mc.level.getDayTime() % 24000L < 12000L;
	}

	private static boolean ready(Minecraft mc, MovesetSlot slot) {
		return Moveset.answering(mc.player, slot).isPresent() && Moveset.readiness(mc.player, slot).ready();
	}

	private static boolean notReady(Minecraft mc, MovesetSlot slot) {
		return Moveset.answering(mc.player, slot).isPresent() && !Moveset.readiness(mc.player, slot).ready();
	}

	// ── Scenes, on the server ──

	private static void learnScene(ServerPlayer player) {
		MovesetTuningClient.learnAll(player, LEARNED);
		VeilSlip.logout(player);
		ShadeStepMove.logout(player);
	}

	private static void litScene(ServerLevel level, ServerPlayer player) {
		learnScene(player);
		level.setDayTime(NOON);
		player.removeEffect(MobEffects.NIGHT_VISION);
	}

	private static void darkScene(ServerLevel level, ServerPlayer player) {
		learnScene(player);
		level.setDayTime(MIDNIGHT);
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, LONG, 0, false, false, false));
	}

	private static void unchargedScene(ServerLevel level, ServerPlayer player) {
		litScene(level, player);
		Husk husk = MovesetTuningClient.husk(level, NEAR, true);
		MovesetTuningClient.sceneMobs(husk == null ? new int[0] : new int[] {husk.getId()});
	}

	private static void chargedScene(ServerLevel level, ServerPlayer player) {
		litScene(level, player);
		Husk husk = MovesetTuningClient.husk(level, NEAR, true);
		if (husk != null) SchoolHitHelper.charge(player, husk, 1);
		MovesetTuningClient.sceneMobs(husk == null ? new int[0] : new int[] {husk.getId()});
	}

	/** Lifted gently off the floor and held there for the still. */
	private static void airScene(ServerLevel level, ServerPlayer player) {
		litScene(level, player);
		player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0, false, false, false));
	}
}
