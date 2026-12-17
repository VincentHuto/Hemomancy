package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Stills of the smog boiling off Phlegethontic ichor (2026-12-09): builds a walled ichor basin with a fall pouring
 * into it in a cleared Nether room, lets the fall run, then shoots the basin wide, close (where the smog reaches for
 * the viewer), at the surface and at the fall, each twice a few ticks apart so the churn shows. Writes into
 * build/ichor-smog-review/screenshots and stops.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class IchorSmogClientReview {
	private static final String PROPERTY = "hemomancy.ichorSmogReview";
	private static final String LOG = "ICHOR_SMOG_REVIEW";
	private static final int X = 0, Y = 100, Z = 0;
	private static final int ENTER_TICK = 40;
	private static final int FIRST_SHOT_TICK = 320;
	private static final int SHOT_LENGTH = 40;

	private record Shot(String name, Vec3 eye, Vec3 target) {
	}

	private static final Shot[] SHOTS = {
			new Shot("wide", v(-22, 9, -16), v(1, 3, 0)),
			new Shot("close_reach", v(-9.5, 2.2, -2), v(-2, 0.5, 0)),
			new Shot("at_surface", v(-3, 0.6, -6), v(4, 1.2, 3)),
			new Shot("the_fall", v(-2, 6, -10), v(9, 6, 0)),
			new Shot("from_above", v(-4, 18, -12), v(1, 0, 0)),
			// Standing on the rim, eyes inside the near patches' boxes, looking across the x = 0 and z = 0 cell
			// seams: the far faces sit in the floor here, which once cut the near smog along straight lines.
			new Shot("bank_eye_level", v(-9, 1.62, -6.5), v(6, 0.4, 4)) };

	private static int ticks;
	private static int captured;
	private static boolean done;

	private IchorSmogClientReview() {
	}

	private static Vec3 v(double x, double y, double z) {
		return new Vec3(X + 0.5D + x, Y + y, Z + 0.5D + z);
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null && mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
		}
		if (done || mc.player == null || mc.getSingleplayerServer() == null) return;
		ticks++;
		if (ticks == ENTER_TICK) {
			mc.options.pauseOnLostFocus = false;
			mc.options.hideGui = true;
			Hemomancy.LOGGER.info("{} world loaded", LOG);
			build(mc);
			return;
		}
		if (ticks < FIRST_SHOT_TICK) return;
		int local = ticks - FIRST_SHOT_TICK;
		int index = local / SHOT_LENGTH;
		int at = local % SHOT_LENGTH;
		if (index >= SHOTS.length) {
			done = true;
			Hemomancy.LOGGER.info("{} captured {}", LOG, captured);
			mc.stop();
			return;
		}
		Shot shot = SHOTS[index];
		if (at == 0) place(mc, shot);
		if (at == 24 || at == 32) {
			mc.getToasts().clear();
			Screenshot.grab(mc.gameDirectory, "smog-" + String.format("%02d", captured) + "-" + shot.name() + "-"
					+ (at == 24 ? "a" : "b") + ".png", mc.getMainRenderTarget(), message -> {});
			captured++;
		}
	}

	private static void build(Minecraft mc) {
		String ichor = "hemomancy:phlegethontic_ichor_block";
		command(mc, "execute in minecraft:the_nether run tp @s " + X + " " + (Y + 10) + " " + Z);
		command(mc, "gamemode spectator");
		String at = "execute in minecraft:the_nether run ";
		command(mc, at + "forceload add " + (X - 32) + " " + (Z - 32) + " " + (X + 32) + " " + (Z + 32));
		// Cleared in slabs: one fill may touch at most 32,768 blocks.
		for (int y = Y - 3; y <= Y + 24; y += 10) {
			command(mc, at + "fill " + (X - 26) + " " + y + " " + (Z - 26) + " " + (X + 26) + " " + Math.min(Y + 24, y + 9)
					+ " " + (Z + 26) + " air");
		}
		command(mc, at + "fill " + (X - 26) + " " + (Y - 4) + " " + (Z - 26) + " " + (X + 26) + " " + (Y - 3) + " "
				+ (Z + 26) + " minecraft:blackstone");
		// The basin: a rim of basalt round a sunken pool of ichor.
		command(mc, at + "fill " + (X - 9) + " " + (Y - 2) + " " + (Z - 7) + " " + (X + 9) + " " + (Y - 1) + " "
				+ (Z + 7) + " minecraft:basalt");
		command(mc, at + "fill " + (X - 8) + " " + (Y - 2) + " " + (Z - 6) + " " + (X + 8) + " " + (Y - 1) + " "
				+ (Z + 6) + " " + ichor);
		// A crag behind it with a lip the ichor pours off.
		command(mc, at + "fill " + (X + 9) + " " + (Y - 2) + " " + (Z - 3) + " " + (X + 13) + " " + (Y + 12) + " "
				+ (Z + 3) + " minecraft:blackstone");
		command(mc, at + "fill " + (X + 10) + " " + (Y + 13) + " " + (Z - 1) + " " + (X + 12) + " " + (Y + 13) + " "
				+ (Z + 1) + " " + ichor);
	}

	private static void place(Minecraft mc, Shot shot) {
		Vec3 eye = shot.eye();
		Vec3 target = shot.target();
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		MinecraftServer server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			player.teleportTo(server.getLevel(Level.NETHER), eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
		});
	}

	private static void command(Minecraft mc, String command) {
		MinecraftServer server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			server.getCommands().performPrefixedCommand(
					player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
		});
	}
}
