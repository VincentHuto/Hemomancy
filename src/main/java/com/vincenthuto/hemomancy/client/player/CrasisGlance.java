package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.render.cinematic.CameraTakeovers;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGauges;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGlanceRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.CrasisGlancePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * The Crasis Gauge's glance on this client (2026-12-03): held, the key raises the off-hand wrist into view; any action
 * (a cast, a strike, a use, a flick, the movement key, a hit taken) lowers it at once and latches it down until the key
 * is let go and pressed again. The action always wins. Watchers' raised wrists, sent by their server, are kept here
 * too, for the third-person pose.
 */
public final class CrasisGlance {
	private static float level;
	private static float previous;
	private static boolean latched;
	private static boolean sentRaised;
	private static int lastHurtTime;
	private static final Map<Integer, Float> ONLOOKERS = new HashMap<>();
	private static final Map<Integer, Boolean> ONLOOKER_TARGET = new HashMap<>();

	private CrasisGlance() {
	}

	/** One client tick: the key, the latch, the rise or fall, and the watchers' wrists. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		previous = level;
		if (player == null) {
			clear();
			return;
		}
		boolean keyDown = minecraft.screen == null && KeyMappings.crasisGlance.isDown();
		if (CrasisGlanceRules.hitTaken(lastHurtTime, player.hurtTime)) cancel();
		lastHurtTime = player.hurtTime;
		boolean allowed = CrasisGauges.worn(player) && player.isAlive() && CameraTakeovers.position(1.0F) == null
				&& !Paralysis.blocksActions(player);
		boolean raising = allowed && CrasisGlanceRules.raising(keyDown, latched);
		latched = CrasisGlanceRules.latched(latched, keyDown);
		level = CrasisGlanceRules.step(level, raising);
		if (raising != sentRaised) {
			sentRaised = raising;
			if (raising) player.playSound(com.vincenthuto.hemomancy.common.init.SoundInit.CRASIS_GLANCE.get(), 0.5F, 1.0F);
			PacketHandler.sendToServer(new CrasisGlancePacket(raising));
		}
		ONLOOKERS.replaceAll((id, value) -> CrasisGlanceRules.step(value, ONLOOKER_TARGET.getOrDefault(id, false)));
		ONLOOKERS.entrySet().removeIf(entry -> entry.getValue() <= 0.0F && !ONLOOKER_TARGET.getOrDefault(entry.getKey(), false));
	}

	/** An action was taken: the wrist drops now and stays down until the key is pressed afresh. */
	public static void cancel() {
		if (level > 0.0F || sentRaised || KeyMappings.crasisGlance.isDown()) latched = true;
		level = 0.0F;
		previous = 0.0F;
	}

	/** How far the local player's wrist is raised this frame, eased: 0 down, 1 up. */
	public static float progress(float partialTick) {
		return CrasisGlanceRules.eased(Mth.lerp(partialTick, previous, level));
	}

	/** How far {@code player}'s wrist is raised this frame: the local player's own, or a watcher's as their server sent. */
	public static float progress(Player player, float partialTick) {
		if (player == Minecraft.getInstance().player) return progress(partialTick);
		return CrasisGlanceRules.eased(ONLOOKERS.getOrDefault(player.getId(), 0.0F));
	}

	public static void setOnlooker(int entityId, boolean raised) {
		ONLOOKER_TARGET.put(entityId, raised);
		ONLOOKERS.putIfAbsent(entityId, 0.0F);
	}

	public static void clear() {
		level = 0.0F;
		previous = 0.0F;
		latched = false;
		sentRaised = false;
		lastHurtTime = 0;
		ONLOOKERS.clear();
		ONLOOKER_TARGET.clear();
	}
}
