package com.vincenthuto.hemomancy.client.render.world.cortical;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.vincenthuto.hemomancy.client.data.CorticalStormClientState;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormRules;
import com.vincenthuto.hutoslib.client.particle.BoltRenderer;
import com.vincenthuto.hutoslib.client.particle.data.BoltParticleData;
import com.vincenthuto.hutoslib.common.lightning.LightningTestBoltFactory;
import com.vincenthuto.hutoslib.common.lightning.LightningTestConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The Cortical Storm's lightning (design 2026-12-08, revision 2). A strike the server names stages one bounce: a
 * leader from a synaptic node into the nearest cloud bank, the light flickering inside it, hopping to one or two
 * neighbouring banks (a short bolt when they are close, glow alone when not), the return stroke from the last bank down
 * to a second node, and a nerve arc back along the cable. Between strikes the client lights banks on its own: sheet
 * flashes with no bolt, and now and then a bolt from one bank to the next. Flashes go to
 * {@link CorticalStormClientState}, which lights the banks with them.
 */
public final class CorticalStormLightning {
	/** The nerve palette of {@code CorticalArcManager}'s arcs: violet outer, pale inner. */
	private static final int OUTER_VIOLET = 0xE8C77BFF;
	private static final int INNER_PALE = 0xFFF2E6FF;
	/** Thunder travels about 17 blocks a tick. */
	private static final double THUNDER_BLOCKS_PER_TICK = 17.0D;
	private static final double THUNDER_REACH = 260.0D;
	/** The three layers of a channel (ARGB): a wide translucent sheath, the channel, a pale core. */
	private static final int SHEATH = 0x50C77BFF, CHANNEL = OUTER_VIOLET, CORE = INNER_PALE;
	/** A channel kinks about this often, in blocks; its wander is this share of its length; a fork wanders more. */
	private static final double KINK_SPACING = 3.0D;
	private static final float MAIN_SPREAD = 0.055F, FORK_SPREAD = 0.16F;
	/** Ticks each drawing lives, and the ticks after the first at which the channel is struck again. */
	private static final int BOLT_LIFE = 4;
	private static final int[] RESTRIKE_TICKS = { 0, 2, 4 };
	/** A hop closer than this is a short bolt; a farther one is glow alone. */
	private static final double HOP_BOLT_REACH = 75.0D;
	/** Sheet flashes and bank-to-bank bolts pick banks within these of the camera. */
	private static final double SHEET_REACH = 280.0D, BOLT_REACH = 110.0D;
	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Beat> BEATS = new ArrayList<>();
	private static long clock;
	private static long nextSheet = -1L;
	private static long nextCloudBolt = -1L;

	private CorticalStormLightning() {
	}

	/** One staged moment of a bounce, run once when the clock reaches it. */
	private record Beat(long at, Runnable action) {
	}

	/** The banks where they stand now, with their centres. */
	private record Placed(List<CorticalCloudBanks.Bank> banks, List<double[]> centres) {
		Vec3 inside(int index, Vec3 toward, double depth) {
			double[] point = CorticalCloudBanks.pointToward(banks.get(index), centres.get(index), toward.x, toward.y,
					toward.z, depth);
			return new Vec3(point[0], point[1], point[2]);
		}
	}

	private static Placed placed(Minecraft mc) {
		List<CorticalCloudBanks.Bank> banks = CorticalStormClientState.banks();
		List<double[]> centres = new ArrayList<>(banks.size());
		long time = mc.level == null ? 0L : mc.level.getGameTime();
		for (CorticalCloudBanks.Bank bank : banks) {
			centres.add(CorticalCloudBanks.centre(bank, CorticalStormClientState.anchorX(),
					CorticalStormClientState.anchorZ(), time, 0.0F));
		}
		return new Placed(banks, centres);
	}

	/** Stages the bounce of a server-named strike between two synaptic nodes (absolute positions). */
	public static void strike(BlockPos from, BlockPos toOrNull, long seed) {
		Minecraft mc = Minecraft.getInstance();
		if (!CorticalStormClientState.active() || mc.level == null) return;
		Placed placed = placed(mc);
		if (placed.banks().isEmpty()) return;
		Vec3 nodeA = Vec3.atCenterOf(from);
		Vec3 nodeB = toOrNull == null ? null : Vec3.atCenterOf(toOrNull);
		Random random = new Random(seed);
		int first = CorticalCloudBanks.strikeTarget(placed.banks(), placed.centres(), nodeA.x, nodeA.y, nodeA.z);
		Vec3 entry = placed.inside(first, nodeA, 0.5D);
		Vec3 firstHeart = placed.inside(first, nodeA, 0.2D);
		long start = clock;

		long leaderSeed = random.nextLong();
		schedule(start, () -> {
			strike(nodeA, entry, leaderSeed, 1.0F, 3);
			thunder(entry, 1.0F);
		});
		schedule(start + CorticalStormRules.ENTRY_FLASH_TICK,
				() -> CorticalStormClientState.addFlash(firstHeart.x, firstHeart.y, firstHeart.z, 1.0F));
		// The light flickers in the first bank, then hops to one or two neighbours.
		double[] firstCentre = placed.centres().get(first);
		Vec3 flicker = new Vec3(firstCentre[0], firstCentre[1], firstCentre[2])
				.add((random.nextDouble() - 0.5D) * placed.banks().get(first).rx(), 0.0D,
						(random.nextDouble() - 0.5D) * placed.banks().get(first).rz());
		schedule(start + CorticalStormRules.HOP_FROM_TICK + 1,
				() -> CorticalStormClientState.addFlash(flicker.x, flicker.y, flicker.z, 0.55F));
		List<Integer> hops = CorticalCloudBanks.hops(placed.banks(), placed.centres(), first,
				1 + random.nextInt(CorticalStormRules.MAX_HOPS), random.nextLong());
		int last = first;
		Vec3 lastPoint = entry;
		int span = CorticalStormRules.RETURN_TICK - CorticalStormRules.HOP_FROM_TICK;
		for (int hop = 0; hop < hops.size(); hop++) {
			int next = hops.get(hop);
			Vec3 from01 = lastPoint;
			Vec3 to01 = placed.inside(next, from01, 0.45D);
			Vec3 heart = placed.inside(next, from01, 0.15D);
			long hopSeed = random.nextLong();
			boolean bolt = from01.distanceTo(to01) <= HOP_BOLT_REACH;
			long at = start + CorticalStormRules.HOP_FROM_TICK + (long) (span * (hop + 1) / (hops.size() + 1.0D));
			schedule(at, () -> {
				if (bolt) stroke(from01, to01, hopSeed, 0.7F, 1, hopSeed);
				CorticalStormClientState.addFlash(heart.x, heart.y, heart.z, 0.8F);
			});
			last = next;
			lastPoint = to01;
		}
		if (nodeB == null) {
			return;
		}
		Vec3 exit = placed.inside(last, nodeB, 0.5D);
		Vec3 exitHeart = placed.inside(last, nodeB, 0.2D);
		long returnSeed = random.nextLong();
		schedule(start + CorticalStormRules.RETURN_TICK, () -> {
			strike(exit, nodeB, returnSeed, 1.0F, 3);
			CorticalStormClientState.addFlash(exitHeart.x, exitHeart.y, exitHeart.z, 1.0F);
			thunder(exit, 1.2F);
		});
		schedule(start + CorticalStormRules.NERVE_ARC_TICK, () -> nerveArc(nodeB, nodeA, random.nextLong()));
	}

	/** Once a client tick while the world ticks: runs the staged beats, the sheet flashes and the bank bolts. */
	public static void tick(Minecraft mc) {
		if (mc.level == null || !CorticalStormClientState.active()) {
			clear();
			return;
		}
		clock++;
		List<Beat> due = new ArrayList<>();
		for (Iterator<Beat> it = BEATS.iterator(); it.hasNext();) {
			Beat beat = it.next();
			if (beat.at() <= clock) {
				due.add(beat);
				it.remove();
			}
		}
		due.forEach(beat -> beat.action().run());
		if (nextSheet < 0L) {
			nextSheet = clock + sheetGap();
			nextCloudBolt = clock + CorticalStormRules.CLOUD_BOLT_TICKS / 2 + RANDOM.nextInt(CorticalStormRules.CLOUD_BOLT_TICKS);
		}
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		if (clock >= nextSheet) {
			nextSheet = clock + sheetGap();
			sheet(placed(mc), camera);
		}
		if (clock >= nextCloudBolt) {
			nextCloudBolt = clock + CorticalStormRules.CLOUD_BOLT_TICKS / 2 + RANDOM.nextInt(CorticalStormRules.CLOUD_BOLT_TICKS);
			bankBolt(placed(mc), camera);
		}
	}

	public static void clear() {
		BEATS.clear();
		nextSheet = -1L;
		nextCloudBolt = -1L;
	}

	private static void schedule(long at, Runnable action) {
		BEATS.add(new Beat(at, action));
	}

	private static int sheetGap() {
		return CorticalStormRules.SHEET_MIN_TICKS
				+ RANDOM.nextInt(CorticalStormRules.SHEET_MAX_TICKS - CorticalStormRules.SHEET_MIN_TICKS + 1);
	}

	/** A random bank within {@code reach} of the camera, or -1. */
	private static int bankNear(Placed placed, Vec3 camera, double reach) {
		List<Integer> near = new ArrayList<>();
		for (int i = 0; i < placed.banks().size(); i++) {
			double[] c = placed.centres().get(i);
			if (camera.distanceToSqr(c[0], c[1], c[2]) <= reach * reach) near.add(i);
		}
		return near.isEmpty() ? -1 : near.get(RANDOM.nextInt(near.size()));
	}

	/** A sheet flash: a bank lights from inside, with no bolt. */
	private static void sheet(Placed placed, Vec3 camera) {
		int bank = bankNear(placed, camera, SHEET_REACH);
		if (bank < 0) return;
		CorticalCloudBanks.Bank shape = placed.banks().get(bank);
		double[] c = placed.centres().get(bank);
		CorticalStormClientState.addFlash(c[0] + (RANDOM.nextDouble() - 0.5D) * shape.rx(), c[1],
				c[2] + (RANDOM.nextDouble() - 0.5D) * shape.rz(), 0.35F + RANDOM.nextFloat() * 0.4F);
	}

	/** A bolt from one bank near the camera to its neighbour, with a flash in each. */
	private static void bankBolt(Placed placed, Vec3 camera) {
		int from = bankNear(placed, camera, BOLT_REACH);
		if (from < 0) return;
		List<Integer> hops = CorticalCloudBanks.hops(placed.banks(), placed.centres(), from, 1, RANDOM.nextLong());
		if (hops.isEmpty()) return;
		int to = hops.get(0);
		double[] target = placed.centres().get(to);
		Vec3 start = placed.inside(from, new Vec3(target[0], target[1], target[2]), 0.45D);
		Vec3 end = placed.inside(to, start, 0.45D);
		strike(start, end, RANDOM.nextLong(), 0.75F, 2);
		CorticalStormClientState.addFlash(start.x, start.y, start.z, 0.8F);
		CorticalStormClientState.addFlash(end.x, end.y, end.z, 0.6F);
		thunder(start.lerp(end, 0.5D), 0.8F);
	}

	/**
	 * A strike between two points: the channel drawn, then struck again twice over about six ticks, its forks new each
	 * time, so it flickers. The main channel keeps its seed, so each re-strike runs down the same path.
	 */
	private static void strike(Vec3 start, Vec3 end, long seed, float weight, int forks) {
		stroke(start, end, seed, weight, forks, seed);
		for (int i = 1; i < RESTRIKE_TICKS.length; i++) {
			float fade = 1.0F - 0.2F * i;
			long forkSeed = seed + 977L * i;
			schedule(clock + RESTRIKE_TICKS[i], () -> stroke(start, end, seed, weight * fade, forks, forkSeed));
		}
	}

	/**
	 * One drawing of a channel: a wide translucent violet sheath, the violet channel and a hot pale core, all on one
	 * seeded path that kinks every few blocks, its width growing with its length; and {@code forks} thinner forks that
	 * leave the path and die out.
	 */
	private static void stroke(Vec3 start, Vec3 end, long seed, float weight, int forks, long forkSeed) {
		double length = start.distanceTo(end);
		if (length < 1.0D) return;
		float size = (float) (0.3D + length * 0.012D) * weight;
		BoltParticleData channel = channel(start, end, seed, CHANNEL, size, MAIN_SPREAD);
		BoltRenderer.INSTANCE.add(channel(start, end, seed, SHEATH, size * 2.6F, MAIN_SPREAD), 0.0F);
		BoltRenderer.INSTANCE.add(channel, 0.0F);
		BoltRenderer.INSTANCE.add(channel(start, end, seed, CORE, size * 0.38F, MAIN_SPREAD), 0.0F);
		if (forks <= 0) return;
		List<Vec3> path = path(channel);
		Vec3 along = end.subtract(start).normalize();
		Random random = new Random(forkSeed);
		for (int i = 0; i < forks; i++) {
			Vec3 from = path.get(Math.min(path.size() - 1, (int) (path.size() * (0.15D + random.nextDouble() * 0.6D))));
			Vec3 aside = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).cross(along);
			if (aside.lengthSqr() < 1.0E-6D) continue;
			Vec3 heading = along.scale(0.6D).add(aside.normalize().scale(0.9D)).normalize();
			Vec3 to = from.add(heading.scale(length * (0.12D + random.nextDouble() * 0.22D)));
			long seedFork = random.nextLong();
			float forkSize = size * (0.35F + random.nextFloat() * 0.15F);
			BoltRenderer.INSTANCE.add(channel(from, to, seedFork, CHANNEL, forkSize, FORK_SPREAD), 0.0F);
			BoltRenderer.INSTANCE.add(channel(from, to, seedFork, CORE, forkSize * 0.4F, FORK_SPREAD), 0.0F);
		}
	}

	/** A HutosLib bolt along a wandering path with a kink every {@link #KINK_SPACING} blocks or so. */
	private static BoltParticleData channel(Vec3 start, Vec3 end, long seed, int color, float size, float spread) {
		int segments = Math.max(4, (int) Math.ceil(start.distanceTo(end) / KINK_SPACING));
		BoltParticleData.BoltRenderInfo info = new BoltParticleData(start, end, seed, color).getRenderInfo()
				.noise(0.4F, spread).spreader(BoltParticleData.SegmentSpreader.memory(0.45F));
		return new BoltParticleData(info, start, end, segments, 1, size, BOLT_LIFE,
				BoltParticleData.SpawnFunction.NO_DELAY, BoltParticleData.FadeFunction.fade(0.3F), seed);
	}

	/** The points a bolt's channel passes through, worked out exactly as HutosLib draws it (the same seed). */
	private static List<Vec3> path(BoltParticleData bolt) {
		List<Vec3> points = new ArrayList<>();
		points.add(bolt.getStart());
		for (BoltParticleData.BoltQuads quads : bolt.generate()) {
			List<Vec3> corners = quads.getVecs();
			points.add(corners.get(1).add(corners.get(2)).scale(0.5D));
		}
		return points;
	}

	/** The nerve's own arc back between the two nodes, as {@code CorticalArcManager} draws its arcs. */
	private static void nerveArc(Vec3 from, Vec3 to, long seed) {
		double length = from.distanceTo(to);
		if (length < 1.0D) return;
		LightningTestConfig config = new LightningTestConfig(LightningTestConfig.Backend.BOLT, OUTER_VIOLET, OUTER_VIOLET,
				INNER_PALE, 64.0F, 0.0F, 0.0F, 0.0F, 62.0F, 2.1F, 8, 7, 0.08F, 0.012F, false, seed, false, 20);
		float size = (float) Math.min(0.5D, 0.12D + length * 0.004D);
		BoltRenderer.INSTANCE.add(LightningTestBoltFactory.create(from, to, seed, OUTER_VIOLET, size, config), 0.0F);
		BoltRenderer.INSTANCE.add(LightningTestBoltFactory.create(from, to, seed, INNER_PALE, size * 0.45F, config), 0.0F);
	}

	/** Muffled thunder from a strike, late by its distance. */
	private static void thunder(Vec3 at, float loudness) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		double distance = camera.distanceTo(at);
		if (distance > THUNDER_REACH) return;
		long delay = Math.round(distance / THUNDER_BLOCKS_PER_TICK);
		float volume = loudness * (float) (1.0D - distance / THUNDER_REACH) * 2.2F;
		float pitch = 0.5F + RANDOM.nextFloat() * 0.15F;
		schedule(clock + delay, () -> {
			if (Minecraft.getInstance().level != null) {
				Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER,
						SoundSource.WEATHER, volume * 8.0F, pitch, false);
			}
		});
	}
}
