package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * How another player sees the blood moveset (closing pass C7). Two clients. The host (hemomancy.onlookerReview, run
 * onlookerReviewClient in build/onlooker-host) is the caster: it runs the moveset tuning client's own review shots
 * ({@link MovesetTuningClient}, the Living Staff in hand, every press made as a hand would) through a
 * {@link MovesetTuningClient.Watcher}. It publishes its world on port 25581 and logs ONLOOKER_SERVER_READY; the observer
 * (hemomancy.onlookerObserver, run onlookerObserverClient in build/onlooker-observer) joins as a spectator. For each
 * third-person shot the server stands the observer where the host's side camera stands, with its look, and each time
 * the host takes a still it tells the observer by a system message to take its own (ONLOOKER_SHOT name, the host's game
 * time; ONLOOKER_DONE at the end). So each pair of stills shows the same move from the same place at the same moment:
 * the host's drawn from the caster's own state, the observer's from only what the server sent to a tracker.
 *
 * <p>The shots ({@link #SHOTS}): the plain guard raised and struck; the rush, a cling and a tendon haul; one family heavy of
 * each Temper; each Temper's school guard and school movement; weapon forms' guards; the open grip, plain and with a
 * memory answering unasked. {@code hemomancy.onlookerReview.only} (comma-separated prefixes) keeps the shots whose names
 * start with one of them. Start both through tools/review/review-onlooker.ps1. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class OnlookerClientReview {
	private static final String HOST = "hemomancy.onlookerReview";
	private static final String OBSERVER = "hemomancy.onlookerObserver";
	public static final int PORT = 25581;
	private static final String SHOT = "ONLOOKER_SHOT ";
	private static final String DONE = "ONLOOKER_DONE";
	private static final String POSE = "ONLOOKER_POSE";
	/** Ticks the observer is given to load the arena after it joins before the first shot is posed. */
	private static final int JOIN_SETTLE = 80;
	/** Ticks the host waits for the observer to leave after DONE. */
	private static final int LEAVE_GRACE = 200;

	/** Every shot the pair takes, by its tuning name. */
	static final List<String> SHOTS = List.of(
			// Plain blood in the weapon grip: the guard raised and struck, the rush, the cling and the tendon haul.
			"guard-raised-third-person", "guard-struck-third-person",
			"move-rush-third-person", "move-cling-third-person", "move-tendon-third-person",
			// Families' heavies the tuning client holds itself (Congeatio's Grasp, Ferric's Magnetism run).
			"heavy-ice-hand-third-person", "heavy-ferric-run-third-person",
			// The open grip: plain Projection, and Lignum Mortis answering unasked at a tree.
			"open-projection-third-person", "yard-hold-tree-third-person",
			// Animus: the slab (its movement is plain blood's rush), the heave, the blade's guard.
			"animus-slab-raised-third-person", "animus-heave-mid-reel-third-person", "animus-form-blade-guard-third-person",
			// Flammeus: Cautery, the Updraft, the vitric seed, the torch's guard.
			"flammeus-cautery-raised-third-person", "flammeus-updraft-scalding-third-person", "flammeus-seed-full-third-person",
			"flammeus-form-torch-guard-third-person",
			// Congeatio: the Rampart, the Course, the flail's guard (its heavy is the ice hand above).
			"congeatio-guard-wall-third-person", "congeatio-course-grass-third-person", "congeatio-form-flail-guard-third-person",
			// Ferric: the Retort, the Recoil (its heavy is the run above), the axe's guard.
			"ferric-retort-raised-third-person", "ferric-recoil-shove-third-person", "ferric-form-axe-guard-third-person",
			// Ductilis: the sheath, the signal run, the Current's web, the crossbow's guard.
			"ductilis-sheath-struck-from-behind-third-person", "ductilis-run-mid-leg-third-person",
			"ductilis-current-web-third-person", "ductilis-form-crossbow-guard-third-person",
			// Lux: the pane, the glide, the searchlight primed, the spear's guard.
			"lux-pane-raised-third-person", "lux-glide-cruise-third-person", "lux-beam-primed-third-person",
			"lux-form-spear-guard-third-person",
			// Mortem: the pledge, the gravewalk, the Hunger's draw.
			"mortem-pledge-knots-third-person", "mortem-gravewalk-passage-third-person", "mortem-hunger-draw-third-person",
			// Tenebris: the slip, the shade step, the Eclipse's dome, the claws' guard.
			"tenebris-slip-drawn-third-person", "tenebris-step-third-person", "tenebris-eclipse-dome-third-person",
			"tenebris-form-claws-guard-third-person");

	// The host's side.
	private static boolean registered;
	private static boolean published;
	private static int joinedAt = -1;
	private static int doneAt = -1;
	private static int hostTicks;
	private static volatile UUID hostId;

	// The observer's side.
	private static int frames;
	private static boolean connected;
	private static boolean stopping;

	private OnlookerClientReview() {
	}

	// ── The host ──

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (Boolean.getBoolean(OBSERVER)) {
			Minecraft.getInstance().options.fovEffectScale().set(0.0D);
			observerTick();
			return;
		}
		if (!Boolean.getBoolean(HOST) || registered) return;
		if (!Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().endsWith("onlooker-host")) return;
		registered = true;
		MovesetTuningClient.watchedBy(new Host());
	}

	/** The host's watcher: publishes the world, waits for the observer, places it and tells it when to take its stills. */
	private static final class Host implements MovesetTuningClient.Watcher {
		@Override
		public List<String> shots() {
			String only = System.getProperty(HOST + ".only", "").trim();
			if (only.isEmpty()) return SHOTS;
			List<String> words = Arrays.stream(only.split(",")).map(String::trim).filter(word -> !word.isEmpty()).toList();
			return SHOTS.stream().filter(name -> words.stream().anyMatch(name::startsWith)).toList();
		}

		@Override
		public boolean mayBegin(Minecraft mc, MinecraftServer server) {
			hostTicks++;
			mc.options.pauseOnLostFocus = false;
			if (!published) {
				hostId = mc.player.getUUID();
				server.setUsesAuthentication(false);
				published = server.publishServer(GameType.SURVIVAL, true, PORT);
				if (!published) throw new IllegalStateException("Cannot publish the onlooker review world on " + PORT);
				Hemomancy.LOGGER.info("ONLOOKER_SERVER_READY port={}", PORT);
				return false;
			}
			if (server.getPlayerList().getPlayerCount() < 2) return false;
			if (joinedAt < 0) {
				joinedAt = hostTicks;
				Hemomancy.LOGGER.info("ONLOOKER_REVIEW observer joined");
				UUID caster = mc.player.getUUID();
				server.execute(() -> {
					ServerPlayer host = server.getPlayerList().getPlayer(caster);
					ServerPlayer watching = observer(server);
					if (host == null || watching == null) return;
					watching.setGameMode(GameType.SPECTATOR);
					Vec3 near = host.getEyePosition().add(4.0D, 1.0D, -4.0D);
					watching.teleportTo(host.serverLevel(), near.x, near.y, near.z, 0.0F, 20.0F);
				});
			}
			return hostTicks - joinedAt >= JOIN_SETTLE;
		}

		/**
		 * Both clients start each shot with no cue left over from the last, as the Lux scene's own clear leaves the host,
		 * so a pair differs only by what this shot sent. Asked before anything of the shot is staged.
		 */
		@Override
		public void posing(ServerPlayer caster) {
			Minecraft.getInstance().execute(OnlookerClientReview::clearCues);
			ServerPlayer watching = observer(caster.server);
			if (watching != null) watching.sendSystemMessage(Component.literal(POSE));
		}

		@Override
		public void camera(ServerPlayer caster, Vec3 eye, float yaw, float pitch) {
			ServerPlayer watching = observer(caster.server);
			if (watching == null) return;
			if (!watching.isSpectator()) watching.setGameMode(GameType.SPECTATOR);
			watching.teleportTo(caster.serverLevel(), eye.x, eye.y - watching.getEyeHeight(), eye.z, yaw, pitch);
			watching.setYHeadRot(yaw);
		}

		@Override
		public void still(Minecraft mc, MinecraftServer server, String name) {
			long time = mc.level.getGameTime();
			Hemomancy.LOGGER.info("ONLOOKER_REVIEW host still {} at {} cues {}", name, time, cues(mc, mc.player.getId()));
			server.execute(() -> {
				ServerPlayer watching = observer(server);
				if (watching != null) watching.sendSystemMessage(Component.literal(SHOT + name + " " + time));
			});
		}

		@Override
		public boolean finished(Minecraft mc, MinecraftServer server) {
			hostTicks++;
			if (doneAt < 0) {
				doneAt = hostTicks;
				server.execute(() -> {
					ServerPlayer watching = observer(server);
					if (watching != null) watching.sendSystemMessage(Component.literal(DONE));
				});
				return false;
			}
			boolean finished = server.getPlayerList().getPlayerCount() < 2 || hostTicks - doneAt > LEAVE_GRACE;
			if (finished) Hemomancy.LOGGER.info("ONLOOKER_REVIEW host finished");
			return finished;
		}
	}

	/**
	 * The live manipulation cues this client holds for {@code entityId} (the caster), as {@code form/ticks/count/age}, with
	 * a {@code ~} for one retiring: both clients log it at each still, so a cue one holds and the other does not shows in
	 * the logs as well as the stills.
	 */
	static String cues(Minecraft mc, int entityId) {
		List<String> held = new java.util.ArrayList<>();
		try {
			java.lang.reflect.Field list = com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer.class.getDeclaredField("CUES");
			list.setAccessible(true);
			for (Object cue : new java.util.ArrayList<>((List<?>) list.get(null))) {
				java.lang.reflect.Field packetField = cue.getClass().getDeclaredField("packet");
				java.lang.reflect.Field lifeField = cue.getClass().getDeclaredField("life");
				packetField.setAccessible(true);
				lifeField.setAccessible(true);
				var packet = (com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket) packetField.get(cue);
				if (packet.entityId() != entityId && packet.entityId() >= 0) continue;
				Object life = lifeField.get(cue);
				java.lang.reflect.Field born = life.getClass().getDeclaredField("born");
				java.lang.reflect.Field retired = life.getClass().getDeclaredField("retired");
				born.setAccessible(true);
				retired.setAccessible(true);
				long age = mc.level.getGameTime() - born.getLong(life);
				held.add((retired.getLong(life) != Long.MIN_VALUE ? "~" : "") + (packet.entityId() < 0 ? "@" : "") + packet.form() + "/" + packet.ticks() + "/" + packet.count()
						+ "/" + age);
			}
		} catch (ReflectiveOperationException | RuntimeException problem) {
			return "unread (" + problem + ")";
		}
		var strand = com.vincenthuto.hemomancy.client.data.StrandClientState.of(entityId);
		if (strand != null && strand.cue != null) held.add("strand:" + strand.form() + (strand.released >= 0 ? "~" : ""));
		if (mc.level.getEntity(entityId) instanceof net.minecraft.world.entity.player.Player caster && caster != mc.player) {
			held.add("presence:" + com.vincenthuto.hemomancy.client.data.OnlookerVerbState.selection(caster).orElse("-") + "/"
					+ com.vincenthuto.hemomancy.client.data.OnlookerVerbState.heldSlot(caster).map(Enum::name).orElse("-") + "/using="
					+ caster.isUsingItem());
		}
		return held.toString();
	}

	private static ServerPlayer observer(MinecraftServer server) {
		UUID host = hostId;
		return server.getPlayerList().getPlayers().stream().filter(player -> !player.getUUID().equals(host)).findFirst().orElse(null);
	}

	// ── The observer ──

	/**
	 * A still is taken the moment its message is handled: the frame last drawn, before the next tick moves anything, so
	 * it is as near the host's own still as the network allows. The log carries both clocks.
	 */
	@SubscribeEvent
	public static void chat(ClientChatReceivedEvent event) {
		if (!Boolean.getBoolean(OBSERVER)) return;
		String text = event.getMessage().getString();
		Minecraft mc = Minecraft.getInstance();
		if (text.startsWith(SHOT)) {
			event.setCanceled(true);
			String[] parts = text.substring(SHOT.length()).trim().split(" ");
			String name = parts[0];
			String hostTime = parts.length > 1 ? parts[1] : "?";
			Screenshot.grab(mc.gameDirectory, String.format(Locale.ROOT, "onlooker-%02d-%s.png", frames, name),
					mc.getMainRenderTarget(), message -> {
					});
			frames++;
			Hemomancy.LOGGER.info("ONLOOKER_REVIEW observer shot {} at {} (host {}) cues {}", name,
					mc.level == null ? -1 : mc.level.getGameTime(), hostTime, mc.level == null ? "-" : cues(mc, casterId(mc)));
		} else if (text.equals(POSE)) {
			event.setCanceled(true);
			clearCues();
		} else if (text.equals(DONE)) {
			event.setCanceled(true);
			stopping = true;
		}
	}

	/** This client's drawn manipulation cues, outpourings and panes, gone (the Lux scene's own clear, on both clients). */
	private static void clearCues() {
		com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer.clearAll();
		com.vincenthuto.hemomancy.client.render.outpouring.OutpouringClientState.clear();
		com.vincenthuto.hemomancy.client.data.SpecularPaneClientState.clear();
	}

	/**
	 * The host's side cameras are invisible marker stands, which a spectator draws as ghosts right in front of its eye;
	 * the observer leaves them out (a spectator's own sight, not anything a player sees).
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void hideCameraStands(RenderLivingEvent.Pre<?, ?> event) {
		if (Boolean.getBoolean(OBSERVER) && event.getEntity() instanceof ArmorStand stand && stand.isMarker()) event.setCanceled(true);
	}

	/** The caster as this observer sees them: the one other player. */
	private static int casterId(Minecraft mc) {
		return mc.level.players().stream().filter(player -> player != mc.player).mapToInt(net.minecraft.world.entity.Entity::getId)
				.findFirst().orElse(-1);
	}

	private static void observerTick() {
		Minecraft mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("onlooker-observer")) return;
		mc.options.pauseOnLostFocus = false;
		if (mc.level == null || mc.player == null) {
			if (connected) {
				Hemomancy.LOGGER.info("ONLOOKER_REVIEW captured {} (host left)", frames);
				mc.stop();
			}
			return;
		}
		if (!connected) Hemomancy.LOGGER.info("ONLOOKER_REVIEW observer connected");
		connected = true;
		mc.options.hideGui = true;
		mc.options.setCameraType(CameraType.FIRST_PERSON);
		if (mc.screen != null) mc.setScreen(null);
		if (stopping) {
			Hemomancy.LOGGER.info("ONLOOKER_REVIEW captured {}", frames);
			mc.stop();
		}
	}
}
