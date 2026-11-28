package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Chamber of Will on the test grid. Every test-grid launcher loads it ({@link GameTestIsolation#DIMENSIONS}); a
 * test that enters it runs in its own batch, since the dimension and its visits are server-wide. See docs/TESTING.md,
 * "Chamber of Will tests".
 */
public final class ChamberFixtures {
	private ChamberFixtures() {
	}

	/** The Chamber level; fails the test when the launcher was started without it ({@code -PgameTestDimensions=}). */
	public static ServerLevel require(GameTestHelper helper) {
		ServerLevel chamber = helper.getLevel().getServer().getLevel(ChamberOfWillManager.CHAMBER_OF_WILL);
		if (chamber == null)
			throw new GameTestAssertException("The Chamber of Will is not loaded: this launcher was started without it"
					+ " (-PgameTestDimensions); see docs/TESTING.md");
		return chamber;
	}

	/**
	 * Runs {@code body} on a server that has no Chamber, as one whose datapack lacks it: the level is taken out of the
	 * server's level map for the call and put back before it returns, with no tick in between, so no other test sees
	 * the gap.
	 */
	@SuppressWarnings("deprecation") // the level map is NeoForge-internal; restored in order before returning
	public static <T> T withoutChamber(MinecraftServer server, Supplier<T> body) {
		var levels = server.forgeGetWorldMap();
		var order = new java.util.LinkedHashMap<>(levels);
		levels.remove(ChamberOfWillManager.CHAMBER_OF_WILL);
		server.markWorldsDirty();
		try {
			return body.get();
		} finally {
			// Put back in the original order, so the levels tick as they did.
			levels.clear();
			levels.putAll(order);
			server.markWorldsDirty();
		}
	}

	public static void withoutChamber(MinecraftServer server, Runnable body) {
		withoutChamber(server, () -> {
			body.run();
			return null;
		});
	}

	/**
	 * What a client does on arriving in another dimension: it accepts the teleport, which ends the arrival
	 * invulnerability ({@code ServerPlayer.isChangingDimension}). A captured or mock player has no client, so a test that
	 * hurts a player after a transfer calls this first.
	 */
	public static void arrived(ServerPlayer player) {
		if (player.isChangingDimension()) player.hasChangedDimension();
	}
}
