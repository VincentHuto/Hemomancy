package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Living Harpoon heads this client has in its level (2026-12-10), filled and emptied by each head joining and leaving
 * the level, so the chain and the thrower's pose look heads up here instead of searching the world every frame. Cleared
 * on logout and when the client level unloads.
 */
public final class HarpoonHeadClientState {
	private static final List<HarpoonHeadEntity> LIVE = new ArrayList<>();
	private static final List<HarpoonHeadEntity> VIEW = Collections.unmodifiableList(LIVE);

	private HarpoonHeadClientState() {
	}

	public static void add(HarpoonHeadEntity head) {
		if (!LIVE.contains(head)) LIVE.add(head);
	}

	public static void remove(HarpoonHeadEntity head) {
		LIVE.remove(head);
	}

	/** Every live head; empty when there is none, which is nearly always. */
	public static List<HarpoonHeadEntity> all() {
		return VIEW;
	}

	/** {@code owner}'s live head in the owner's level, or null. */
	@Nullable
	public static HarpoonHeadEntity of(Player owner) {
		for (HarpoonHeadEntity head : LIVE) {
			if (head.ownerId() == owner.getId() && head.level() == owner.level() && !head.isRemoved()) return head;
		}
		return null;
	}

	public static void clear() {
		LIVE.clear();
	}
}
