package com.vincenthuto.hemomancy.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.CorticalStormClientState;
import com.vincenthuto.hemomancy.client.render.world.cortical.CorticalStormLightning;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalMinds;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormRules;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * With hemomancy.corticalStormReview, captures the Cortical Storm's cloud banks (design 2026-12-08, revision 2) in a
 * generated Drift archipelago into build/cortical-storm-review/screenshots and stops. It finds the nearest Drift Mind
 * past 1,600 blocks out, lets the server name the anchor and send the archipelago, walks the ring so its chunks
 * generate, then captures: from an island across to the brain, on the brain looking out, under an island looking up,
 * flying through a bank (outside, entering, inside, leaving), a quiet moment, one full bounce from the side about 80
 * blocks off (leader, hop, return), a wide view from the outer ring, a frozen pair 40 ticks apart, and a strike
 * between two generated synaptic nodes; then reads the frame time with the storm on and off at detail 5 and 8. Run
 * with corticalStormReviewClient and drop {"op":"create","name":"StormReview","seed":"1"} into operator/inbox after
 * startup. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class CorticalStormClientReview {
	private static final String PROPERTY = "hemomancy.corticalStormReview";
	private static final String LOG = "CORTICAL_STORM_REVIEW";
	private static final int ENTER_TICK = 40;
	private static final int FIRST_SHOT_TICK = 160;
	private static final long STRIKE_SEED = 0x5EED_C0DEL;

	/** One view: where the eye stands and what it looks at, worked out on the client when the shot begins. */
	private record Shot(Supplier<Vec3[]> view, int length, List<Capture> captures, Consumer<Integer> client) {
	}

	/** A still taken at a local tick, or (tick -1) at the first tick from 30 on with no live flash. */
	private record Capture(String name, int tick) {
	}

	private static boolean done;
	private static int ticks;
	private static int shot;
	private static int captured;
	private static int anchorX = Integer.MIN_VALUE;
	private static int anchorZ;
	private static boolean quietTaken;
	private static List<Shot> shots = List.of();
	private static BlockPos nodeA;
	private static BlockPos nodeB;

	// Frame timing: the storm on and off at detail 5 and 8.
	private static final String[] MEASURES = { "on_detail5", "off_detail5", "on_detail8", "off_detail8" };
	private static final int MEASURE_TICKS = 100;
	private static final int MEASURE_SETTLE = 30;
	private static int measure = -1;
	private static int measureTick;
	private static long lastFrame;
	private static long frameNanos;
	private static int frames;

	@SubscribeEvent
	public static void frame(RenderFrameEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY) || measure < 0) return;
		long now = System.nanoTime();
		if (lastFrame != 0L && measureTick >= MEASURE_SETTLE) {
			frameNanos += now - lastFrame;
			frames++;
		}
		lastFrame = now;
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("cortical-storm-review")) return;
		if (mc.level == null && mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
		}
		if (done || mc.player == null || mc.getSingleplayerServer() == null) return;
		MinecraftServer server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		ticks++;
		if (ticks == ENTER_TICK) {
			mc.options.pauseOnLostFocus = false;
			mc.options.hideGui = true;
			mc.options.renderDistance().set(16);
			mc.options.framerateLimit().set(260);
			mc.options.enableVsync().set(false);
			mc.getWindow().updateVsync(false);
			Hemomancy.LOGGER.info("{} world loaded", LOG);
			server.execute(() -> enter(server, server.getPlayerList().getPlayer(uuid)));
			return;
		}
		if (ticks < FIRST_SHOT_TICK || shots.isEmpty()) return;
		if (measure >= 0) {
			measureFrames(mc);
			return;
		}
		int local = ticks - FIRST_SHOT_TICK;
		for (int i = 0; i < shot; i++) local -= shots.get(i).length();
		if (shot >= shots.size()) {
			measure = 0;
			measureTick = 0;
			place(mc, shots.get(4).view().get());
			return;
		}
		Shot current = shots.get(shot);
		if (local == 0) {
			mc.getToasts().clear();
			quietTaken = false;
			Vec3[] view = current.view().get();
			if (view != null) place(mc, view);
			Hemomancy.LOGGER.info("{} shot {} of {}: banks {} active {}", LOG, shot, shots.size(),
					CorticalStormClientState.banks().size(), CorticalStormClientState.active());
		}
		current.client().accept(local);
		for (Capture capture : current.captures()) {
			boolean now = capture.tick() == local
					|| capture.tick() < 0 && !quietTaken && local >= 30
							&& (CorticalStormClientState.flashCount() == 0 || local == current.length() - 2);
			if (!now) continue;
			if (capture.tick() < 0) quietTaken = true;
			Screenshot.grab(mc.gameDirectory, "storm-" + String.format("%02d", captured) + "-" + capture.name() + ".png",
					mc.getMainRenderTarget(), message -> {});
			captured++;
			Hemomancy.LOGGER.info("{} shot {} at {} flashes={} presence={} at {}", LOG, capture.name(), local,
					CorticalStormClientState.flashCount(), CorticalStormClientState.presence(1.0F),
					mc.gameRenderer.getMainCamera().getPosition());
		}
		if (local == current.length() - 1) shot++;
	}

	/** Spectator in the End, above the nearest Drift Mind past 1,600 blocks out. */
	private static void enter(MinecraftServer server, ServerPlayer player) {
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String cmd : new String[] { "gamemode spectator", "gamerule doMobSpawning false", "difficulty peaceful" })
			server.getCommands().performPrefixedCommand(source, cmd);
		ServerLevel end = server.getLevel(Level.END);
		CorticalMinds.Mind best = null;
		for (CorticalMinds.Mind mind : CorticalMinds.near(end, 0, 0, 9000)) {
			double distance = Math.hypot(mind.x(), mind.z());
			if (distance > 1600 && (best == null || distance < Math.hypot(best.x(), best.z()))) best = mind;
		}
		if (best == null) {
			Hemomancy.LOGGER.error("{} no Drift Mind within 9000 blocks", LOG);
			return;
		}
		anchorX = best.x();
		anchorZ = best.z();
		Hemomancy.LOGGER.info("{} anchor {} {}", LOG, anchorX, anchorZ);
		player.teleportTo(end, anchorX + 0.5D, 230.0D, anchorZ + 0.5D, 0.0F, 0.0F);
		shots = shots();
	}

	private static List<Shot> shots() {
		List<Shot> list = new ArrayList<>();
		Consumer<Integer> none = local -> { };
		// Walk the ring first, so its chunks generate and the server sends the Mind's real height.
		double[][] around = { { 250, 0 }, { 0, 250 }, { -250, 0 }, { 0, -250 } };
		for (double[] at : around) {
			list.add(new Shot(() -> new Vec3[] { abs(at[0], 170, at[1]), abs(0, 120, 0) }, 160, List.of(), none));
		}
		list.add(new Shot(CorticalStormClientReview::islandToBrain, 70, List.of(new Capture("island_to_brain", 50)), none));
		list.add(new Shot(CorticalStormClientReview::onTheBrain, 70, List.of(new Capture("on_the_brain", 50)), none));
		list.add(new Shot(CorticalStormClientReview::underIsland, 70, List.of(new Capture("under_island", 50)), none));
		String[] through = { "bank_outside", "bank_entering", "bank_inside", "bank_leaving" };
		for (int i = 0; i < through.length; i++) {
			int step = i;
			list.add(new Shot(() -> throughBank(step), 50, List.of(new Capture(through[i], 36)), none));
		}
		list.add(new Shot(CorticalStormClientReview::islandToBrain, 100, List.of(new Capture("quiet", -1)), none));
		int strikeAt = 30;
		list.add(new Shot(CorticalStormClientReview::bounceSide, 60, List.of(
				new Capture("bounce_leader", strikeAt + 1),
				new Capture("bounce_hop", strikeAt + CorticalStormRules.HOP_FROM_TICK + 3),
				new Capture("bounce_return", strikeAt + CorticalStormRules.RETURN_TICK + 1)),
				local -> {
					if (local == strikeAt && nodeA != null) CorticalStormLightning.strike(nodeA, nodeB, STRIKE_SEED);
				}));
		list.add(new Shot(() -> new Vec3[] { abs(-320, CorticalStormClientState.anchorY() + 70, -60),
				abs(0, CorticalStormClientState.anchorY() - 10, 0) }, 70, List.of(new Capture("wide_outer_ring", 50)), none));
		list.add(new Shot(CorticalStormClientReview::islandToBrain, 110, List.of(
				new Capture("frozen_a", 40), new Capture("frozen_b", 80)), local -> {
					if (local == 30) command("tick freeze");
					if (local == 105) command("tick unfreeze");
				}));
		list.add(new Shot(() -> new Vec3[] { abs(170, 135, 150), abs(170, 135, 150).add(1, 0, 0) }, 100, List.of(
				new Capture("real_nerve_strike_entry", 52), new Capture("real_nerve_strike_hop", 57),
				new Capture("real_nerve_strike_return", 60)), local -> {
					if (local == 10) findNodes();
					if (local == 50 && nodeA != null) CorticalStormLightning.strike(nodeA, nodeB, STRIKE_SEED);
				}));
		return list;
	}

	private static Vec3 abs(double x, double y, double z) {
		return new Vec3(anchorX + x, y, anchorZ + z);
	}

	private static Vec3 brain() {
		return abs(0, CorticalStormClientState.anchorY(), 0);
	}

	/** An island of the outer ring with some size, or null. */
	private static CorticalCloudBanks.Node island(int rank) {
		List<CorticalCloudBanks.Node> islands = CorticalStormClientState.nodes().stream()
				.filter(node -> !node.hub() && node.radius() >= 8)
				.sorted((a, b) -> Integer.compare(b.radius(), a.radius())).toList();
		return islands.isEmpty() ? null : islands.get(Math.min(rank, islands.size() - 1));
	}

	/** Standing on a big island's outer side, looking across to the brain. */
	private static Vec3[] islandToBrain() {
		CorticalCloudBanks.Node node = island(0);
		if (node == null) return new Vec3[] { abs(230, 150, 60), brain() };
		Vec3 centre = new Vec3(node.x() + 0.5D, node.y() + 4.0D, node.z() + 0.5D);
		Vec3 out = new Vec3(centre.x - anchorX, 0, centre.z - anchorZ).normalize();
		return new Vec3[] { centre.add(out.scale(node.radius() * 0.6D)).add(0, 3, 0), brain() };
	}

	/** A few blocks over the brain's crown, looking out over the archipelago. */
	private static Vec3[] onTheBrain() {
		Vec3 crown = brain().add(20, CorticalCloudBanks.BRAIN_HALF_HEIGHT * 0.95D, 20);
		return new Vec3[] { crown, abs(340, CorticalStormClientState.anchorY() - 20, 160) };
	}

	/** Under an island with banks hanging off it, looking up through them. */
	private static Vec3[] underIsland() {
		CorticalCloudBanks.Node best = island(1);
		for (CorticalCloudBanks.Bank bank : CorticalStormClientState.banks()) {
			if (bank.kind() != CorticalCloudBanks.Kind.RIM) continue;
			for (CorticalCloudBanks.Node node : CorticalStormClientState.nodes()) {
				if (Math.hypot(node.x() - bank.x(), node.z() - bank.z()) < node.radius() * 2.0D && node.radius() >= 8) {
					best = node;
					break;
				}
			}
			break;
		}
		if (best == null) return islandToBrain();
		Vec3 top = new Vec3(best.x() + 0.5D, best.y(), best.z() + 0.5D);
		return new Vec3[] { top.add(best.radius() * 1.6D, -best.depth() - 30.0D, best.radius() * 0.8D), top.add(0, -best.depth() * 0.4D, 0) };
	}

	/** Through the biggest bank near the brain, along a line through its heart: outside, entering, inside, leaving. */
	private static Vec3[] throughBank(int step) {
		CorticalCloudBanks.Bank best = null;
		for (CorticalCloudBanks.Bank bank : CorticalStormClientState.banks()) {
			if (bank.kind() == CorticalCloudBanks.Kind.FREE || bank.kind() == CorticalCloudBanks.Kind.WISP) continue;
			if (best == null || bank.largest() > best.largest()) best = bank;
		}
		if (best == null) return islandToBrain();
		Vec3 centre = new Vec3(best.x(), best.y(), best.z());
		Vec3 along = new Vec3(Math.cos(best.yaw()), 0.0D, Math.sin(best.yaw()));
		double[] at = { -(best.rx() + 30.0D), -best.rx() * 0.75D, 0.0D, best.rx() * 0.75D };
		Vec3 eye = centre.add(along.scale(at[step])).add(0, best.ry() * 0.1D, 0);
		return new Vec3[] { eye, eye.add(along.scale(40.0D)) };
	}

	/** Two island tops joined by a cable, seen from 80 blocks off their midpoint's side. */
	private static Vec3[] bounceSide() {
		List<CorticalCloudBanks.Node> nodes = CorticalStormClientState.nodes();
		CorticalCloudBanks.Node a = null;
		CorticalCloudBanks.Node b = null;
		double bestGap = Double.MAX_VALUE;
		for (int i = 0; i < nodes.size(); i++) {
			for (int j = i + 1; j < nodes.size(); j++) {
				CorticalCloudBanks.Node p = nodes.get(i);
				CorticalCloudBanks.Node q = nodes.get(j);
				double gap = Math.sqrt(Math.pow(p.x() - q.x(), 2) + Math.pow(p.y() - q.y(), 2) + Math.pow(p.z() - q.z(), 2));
				if (gap > 50.0D && gap < CorticalStormRules.PAIR_RANGE && Math.abs(gap - 90.0D) < bestGap) {
					bestGap = Math.abs(gap - 90.0D);
					a = p;
					b = q;
				}
			}
		}
		if (a == null) return islandToBrain();
		nodeA = new BlockPos(a.x(), a.y() + 1, a.z());
		nodeB = new BlockPos(b.x(), b.y() + 1, b.z());
		Vec3 mid = Vec3.atCenterOf(nodeA).lerp(Vec3.atCenterOf(nodeB), 0.5D);
		Vec3 across = new Vec3(b.z() - a.z(), 0, a.x() - b.x()).normalize();
		Vec3 eye = mid.add(across.scale(80.0D)).add(0, 15, 0);
		return new Vec3[] { eye, mid.add(0, 25, 0) };
	}

	private static void place(Minecraft mc, Vec3[] view) {
		MinecraftServer server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			face(player, server.getLevel(Level.END), view[0], view[1]);
		});
	}

	private static void face(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 target) {
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
	}

	/** The two generated synaptic nodes nearest the eye, then the eye moved to watch the first. */
	private static void findNodes() {
		MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
		var uuid = Minecraft.getInstance().player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			ServerLevel end = player.serverLevel();
			List<BlockPos> nodes = nodes(end, player.blockPosition(), 140);
			if (nodes.isEmpty()) {
				Hemomancy.LOGGER.warn("{} no generated synaptic node near {}", LOG, player.blockPosition());
				return;
			}
			BlockPos eye = player.blockPosition();
			nodes.sort((p, q) -> Double.compare(p.distSqr(eye), q.distSqr(eye)));
			nodeA = nodes.get(0);
			nodeB = null;
			for (BlockPos other : nodes) {
				double gap = Math.sqrt(other.distSqr(nodeA));
				if (gap > 30.0D && gap <= CorticalStormRules.PAIR_RANGE) {
					nodeB = other;
					break;
				}
			}
			Vec3 a = Vec3.atCenterOf(nodeA);
			face(player, end, a.add(-45.0D, 10.0D, 40.0D), a.add(0.0D, 30.0D, 0.0D));
			Hemomancy.LOGGER.info("{} real nodes {} {}", LOG, nodeA, nodeB);
		});
	}

	/** Synaptic nodes in loaded chunks within {@code reach} of a point, by palette so empty sections cost nothing. */
	private static List<BlockPos> nodes(ServerLevel level, BlockPos centre, int reach) {
		List<BlockPos> found = new ArrayList<>();
		Block node = BlockInit.synaptic_node.get();
		int minChunkX = (centre.getX() - reach) >> 4, maxChunkX = (centre.getX() + reach) >> 4;
		int minChunkZ = (centre.getZ() - reach) >> 4, maxChunkZ = (centre.getZ() + reach) >> 4;
		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) continue;
				LevelChunkSection[] sections = chunk.getSections();
				for (int s = 0; s < sections.length; s++) {
					LevelChunkSection section = sections[s];
					if (section == null || section.hasOnlyAir() || !section.getStates().maybeHas(state -> state.is(node))) continue;
					BlockPos base = new BlockPos(cx << 4, level.getSectionYFromSectionIndex(s) << 4, cz << 4);
					for (int i = 0; i < 4096; i++) {
						int x = i & 15, y = (i >> 8) & 15, z = (i >> 4) & 15;
						if (section.getBlockState(x, y, z).is(node)) found.add(base.offset(x, y, z));
					}
				}
			}
		}
		return found;
	}

	private static void measureFrames(Minecraft mc) {
		if (measureTick == 0) {
			HemoClientConfig.RENDER_CORTICAL_STORM.set(MEASURES[measure].startsWith("on"));
			HemoClientConfig.CORTICAL_STORM_DETAIL.set(MEASURES[measure].endsWith("8") ? 8 : 5);
			frameNanos = 0L;
			frames = 0;
			lastFrame = 0L;
		}
		measureTick++;
		if (measureTick < MEASURE_TICKS) return;
		double ms = frames == 0 ? -1.0D : frameNanos / 1.0e6D / frames;
		Hemomancy.LOGGER.info("{} frame {} {} ms over {} frames", LOG, MEASURES[measure], String.format("%.3f", ms), frames);
		measure++;
		measureTick = 0;
		if (measure == MEASURES.length) {
			HemoClientConfig.RENDER_CORTICAL_STORM.set(true);
			HemoClientConfig.CORTICAL_STORM_DETAIL.set(5);
			measure = -1;
			done = true;
			Hemomancy.LOGGER.info("{} captured {}", LOG, captured);
			mc.stop();
		}
	}

	private static void command(String command) {
		MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
		var uuid = Minecraft.getInstance().player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			server.getCommands().performPrefixedCommand(
					player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
		});
	}
}
