package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.GravewalkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What this client knows of the walks under the ground near it (blood moveset, stage 3): each walker's phase, when the
 * walk was pressed and its heading, as their server last sent ({@link GravewalkPacket}). The mound and the hidden body
 * are drawn from it; the local walker's own crawl is held here when its server walks it without a guess of its own
 * (the R cast); the common push rule reads its mirror ({@link GravewalkPassages#mirror}).
 *
 * <p>A walk's end reaches only whoever tracks the walker then, so an entry also ends by itself: each carries the tick
 * after which the walk cannot still be running ({@link GravewalkRules#forgetAfter}, from the walk's own length), and is
 * forgotten when read or swept after it. A walker leaving this client's world (out of tracking, logged out, gone to
 * another dimension) is forgotten at once, and the whole state is cleared when this client changes world.
 */
public final class GravewalkClientState {
	/** One walker's walk as last sent: its phase, the tick it was pressed, its heading, when this client heard and until when it holds. */
	public record Walk(GravewalkRules.Phase phase, long startTick, float dirX, float dirZ, long heardAt, long until) {
		/** Whether the walker is under the ground: sinking, passing or lying. */
		public boolean under() {
			return phase == GravewalkRules.Phase.SINK || phase == GravewalkRules.Phase.PASSAGE || phase == GravewalkRules.Phase.LYING;
		}

		/** Whether the walk has run out by {@code now} with no word since (a clock behind the hearing is another world's). */
		public boolean lapsed(long now) {
			return now > until || now < heardAt;
		}
	}

	private static final Map<Integer, Walk> WALKS = new ConcurrentHashMap<>();

	private GravewalkClientState() {
	}

	public static void accept(GravewalkPacket packet) {
		Minecraft minecraft = Minecraft.getInstance();
		GravewalkRules.Phase[] phases = GravewalkRules.Phase.values();
		GravewalkRules.Phase phase = packet.phase() < phases.length ? phases[packet.phase()] : GravewalkRules.Phase.DONE;
		long now = minecraft.level == null ? 0L : minecraft.level.getGameTime();
		Walk walk = new Walk(phase, packet.startTick(), packet.dirX(), packet.dirZ(), now, GravewalkRules.forgetAfter(phase, now));
		if (phase == GravewalkRules.Phase.DONE) WALKS.remove(packet.entityId());
		else WALKS.put(packet.entityId(), walk);
		GravewalkPassages.mirror(packet.entityId(), packet.phase());
		Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(packet.entityId());
		// The local walker crawls while under; the server's crawl reaches onlookers through the synced pose.
		if (entity instanceof Player player && player == minecraft.player) {
			player.setForcedPose(walk.under() ? Pose.SWIMMING : null);
		}
	}

	/** The walk {@code entity} is on, or null; a walk past its longest end is forgotten here. */
	@Nullable
	public static Walk of(Entity entity) {
		if (entity == null) return null;
		Walk walk = WALKS.get(entity.getId());
		if (walk != null && walk.lapsed(entity.level().getGameTime())) {
			forget(entity.getId());
			return null;
		}
		return walk;
	}

	/** Whether {@code entity} is under the ground now: its body is hidden and its mound drawn. */
	public static boolean under(Entity entity) {
		Walk walk = of(entity);
		return walk != null && walk.under();
	}

	/** Each client tick: every walk past its longest end is forgotten, read or not. */
	public static void expire(long now) {
		if (WALKS.isEmpty()) return;
		for (Map.Entry<Integer, Walk> entry : WALKS.entrySet()) {
			if (entry.getValue().lapsed(now)) forget(entry.getKey());
		}
	}

	/** The walker {@code entityId} left this client's world, or their walk ran out: nothing of it is kept. */
	public static void forget(int entityId) {
		if (WALKS.remove(entityId) == null) return;
		GravewalkPassages.mirror(entityId, GravewalkRules.Phase.DONE.ordinal());
		Minecraft minecraft = Minecraft.getInstance();
		// A lost end never leaves the local walker crawling.
		if (minecraft.player != null && minecraft.player.getId() == entityId) minecraft.player.setForcedPose(null);
	}

	public static void clear() {
		WALKS.clear();
		GravewalkPassages.clearClient();
	}
}
