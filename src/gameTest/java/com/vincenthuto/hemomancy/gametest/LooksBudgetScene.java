package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EntityManipulationEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The looks client's budget scene (plan Task F2): the player and three Wills stand before twelve husks, and school by school
 * each of the four casts that school's looks (every memory of the school with an entity cast, in turn) at the husks, a cast
 * every half second for five seconds. The frames drawn in each school's last four seconds are timed, and the log reads
 * {@code LOOKS_REVIEW frame budget-<school> <avg> <worst>} in milliseconds, then {@code LOOKS_REVIEW frame budget <avg>
 * <worst>} over every school. One still per school is written to {@code screenshots/budget/<school>-3p-day-16.png}. The
 * budget's bar is 100 frames a second: an average under 10 ms.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class LooksBudgetScene {
	private static final int SCHOOL_TICKS = 100;
	private static final int WARM_TICKS = 20;
	private static final int CAST_GAP = 10;
	private static final List<EnumBloodTemper> SCHOOLS = List.of(EnumBloodTemper.ANIMUS, EnumBloodTemper.FLAMMEUS,
			EnumBloodTemper.DUCTILIS, EnumBloodTemper.LUX, EnumBloodTemper.MORTEM, EnumBloodTemper.CONGEATIO,
			EnumBloodTemper.FERRIC, EnumBloodTemper.TENEBRIS);

	private static int ticks = -1;
	private static int school;
	private static final List<Integer> casters = new ArrayList<>();
	private static final List<Integer> bodies = new ArrayList<>();
	private static boolean timing;
	private static long lastFrame;
	private static double sum, worst, allSum, allWorst;
	private static int frames, allFrames;

	private LooksBudgetScene() {
	}

	/** One client tick of the budget scene; true once every school has cast. */
	static boolean tick(Minecraft mc, MinecraftServer server, UUID uuid) {
		if (ticks < 0) {
			ticks = 0;
			school = 0;
			server.execute(() -> stage(server.getPlayerList().getPlayer(uuid)));
			return false;
		}
		ticks++;
		if (ticks == 2) LooksClientReview.holdBudgetView(new Vec3(0.5, 9.0, -13.0), new Vec3(0.5, 1.0, 6.0));
		if (ticks < 40) return false;
		int local = ticks - 40;
		if (school >= SCHOOLS.size()) {
			Hemomancy.LOGGER.info("LOOKS_REVIEW frame budget {} {}", ms(allFrames == 0 ? 0 : allSum / allFrames), ms(allWorst));
			return true;
		}
		int inSchool = local % SCHOOL_TICKS;
		EnumBloodTemper temper = SCHOOLS.get(school);
		if (inSchool == 0) {
			sum = 0;
			worst = 0;
			frames = 0;
			timing = false;
		}
		if (inSchool == WARM_TICKS) {
			timing = true;
			lastFrame = 0;
		}
		if (inSchool % CAST_GAP == 0) {
			int round = inSchool / CAST_GAP;
			server.execute(() -> castRound(server.getPlayerList().getPlayer(uuid), temper, round));
		}
		if (inSchool == SCHOOL_TICKS / 2) LooksClientReview.budgetStill(mc, "budget/" + temper.name().toLowerCase(Locale.ROOT) + "-3p-day-16.png");
		if (inSchool == SCHOOL_TICKS - 1) {
			timing = false;
			Hemomancy.LOGGER.info("LOOKS_REVIEW frame budget-{} {} {}", temper.name().toLowerCase(Locale.ROOT),
					ms(frames == 0 ? 0 : sum / frames), ms(worst));
			school++;
		}
		return false;
	}

	private static String ms(double nanos) {
		return String.format(Locale.ROOT, "%.2f", nanos / 1.0E6D);
	}

	@SubscribeEvent
	public static void frame(RenderFrameEvent.Post event) {
		if (!timing) return;
		long now = System.nanoTime();
		if (lastFrame != 0) {
			double took = now - lastFrame;
			sum += took;
			allSum += took;
			frames++;
			allFrames++;
			worst = Math.max(worst, took);
			allWorst = Math.max(allWorst, took);
		}
		lastFrame = now;
	}

	/** The player at the pad's back, three Wills beside them, twelve husks in two rows ahead. */
	private static void stage(ServerPlayer player) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		LooksClientReview.prepareBudget(player);
		casters.clear();
		bodies.clear();
		casters.add(player.getId());
		for (int i = 0; i < 3; i++) {
			Mob will = EntityInit.will.get().create(level);
			if (will == null) continue;
			Vec3 pos = LooksClientReview.at(-4.5 + i * 3.0 + (i >= 1 ? 3.0 : 0.0), 0, 0.5);
			will.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
			will.setNoAi(true);
			will.setPersistenceRequired();
			will.setInvulnerable(true);
			level.addFreshEntity(will);
			casters.add(will.getId());
		}
		for (int i = 0; i < 12; i++) {
			double x = -5.0 + (i % 6) * 2.0;
			double z = 7.5 + (i / 6) * 3.0;
			Husk husk = LooksClientReview.husk(level, x, z);
			if (husk != null) bodies.add(husk.getId());
		}
		Hemomancy.LOGGER.info("LOOKS_REVIEW budget staged: {} casters, {} bodies", casters.size(), bodies.size());
	}

	/** Each caster casts the school's next look with an entity cast at a husk of its own. */
	private static void castRound(ServerPlayer player, EnumBloodTemper temper, int round) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		List<BloodManipulation> looks = new ArrayList<>();
		for (var entry : ManipulationInit.MANIPS.getEntries()) {
			BloodManipulation memory = entry.get();
			if (memory.getTend() == temper && EntityManipulationEffects.isSupported(memory)) looks.add(memory);
		}
		looks.sort(java.util.Comparator.comparing(BloodManipulation::getName));
		if (looks.isEmpty()) return;
		LooksClientReview.refill(player);
		// A cast that carries its caster (a step, an updraft) is undone each round, so the four stay before the twelve.
		var stand = LooksClientReview.at(0.5, 0, 0.5);
		player.teleportTo(level, stand.x, stand.y, stand.z, 0.0F, 5.0F);
		player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
		for (int c = 0; c < casters.size(); c++) {
			if (!(level.getEntity(casters.get(c)) instanceof LivingEntity caster)) continue;
			if (bodies.isEmpty()) continue;
			if (!(level.getEntity(bodies.get((c * 3 + round) % bodies.size())) instanceof LivingEntity target) || !target.isAlive()) continue;
			if (target instanceof Mob mob) mob.setHealth(mob.getMaxHealth());
			BloodManipulation memory = looks.get((round + c) % looks.size());
			caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
			LooksClientReview.entityCast(caster, memory.getName(), target);
		}
	}
}
