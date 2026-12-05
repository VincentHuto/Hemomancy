package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGlancePresence;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.CrasisGlancePacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncCrasisGlance;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Crasis Gauge's glance as the server keeps it (2026-12-03): a raise from a wearer is recorded and relayed to
 * watchers, a lower clears it, a watcher who arrives later is told, and logging out lowers it. Without a gauge there is
 * nothing to raise.
 */
@GameTestHolder("temper_validation")
@PrefixGameTestTemplate(false)
public final class CrasisGlanceGameTests {
	private static final String EMPTY = "bastion/mobs/empty";
	private static final String BATCH = "crasis";

	private CrasisGlanceGameTests() {
	}

	private static ServerPlayer wearer(CapturedPlayer captured) {
		HemoCapabilityAccess.getEquipment(captured.player).setStackInSlot(HarbingerEquipmentMenu.GAUGE_SLOT_INDEX,
				new ItemStack(ItemInit.crasis_gauge.get()));
		return captured.player;
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aRaiseIsRecordedAndALowerClearsIt(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wearer(captured);
			helper.assertTrue(CrasisGlancePresence.raise(player, true), "a wearer's raise is taken");
			helper.assertTrue(CrasisGlancePresence.raised(player), "and recorded");
			CrasisGlancePresence.raise(player, false);
			helper.assertFalse(CrasisGlancePresence.raised(player), "a lower clears it");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void noGaugeNoRaise(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			helper.assertFalse(CrasisGlancePresence.raise(captured.player, true), "nothing on the wrist to raise");
			helper.assertFalse(CrasisGlancePresence.raised(captured.player), "and nothing recorded");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aLateWatcherIsToldItIsRaised(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wearer(captured);
			CrasisGlancePresence.raise(player, true);
			helper.assertTrue(CrasisGlancePresence.packetFor(player).raised(), "a watcher starting now sees it raised");
			helper.assertTrue(CrasisGlancePresence.packetFor(player).entityId() == player.getId(), "for this player");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aDeadPlayersLowerIsStillApplied(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wearer(captured);
			CrasisGlancePresence.raise(player, true);
			player.setHealth(0.0F);
			CrasisGlancePacket.apply(player, false);
			helper.assertFalse(CrasisGlancePresence.raised(player), "a lower is never refused, even from the dead");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void deathLowersTheWrist(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wearer(captured);
			CrasisGlancePresence.raise(player, true);
			CrasisGlancePresence.onDeath(new LivingDeathEvent(player, player.damageSources().generic()));
			helper.assertFalse(CrasisGlancePresence.raised(player), "a death drops the wrist for every watcher");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aWatcherIsToldTheWristIsDownToo(GameTestHelper helper) {
		try (CapturedPlayer target = CapturedPlayer.create(helper); CapturedPlayer watcher = CapturedPlayer.create(helper)) {
			wearer(target);
			CrasisGlancePresence.onStartTracking(new PlayerEvent.StartTracking(watcher.player, target.player));
			boolean told = watcher.payloads.stream().anyMatch(payload -> payload instanceof PacketSyncCrasisGlance sync
					&& sync.entityId() == target.player.getId() && !sync.raised());
			helper.assertTrue(told, "a watcher who comes back is told the wrist is down, so no stale raise is kept");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void logoutLowers(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wearer(captured);
			CrasisGlancePresence.raise(player, true);
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertFalse(CrasisGlancePresence.raised(player), "logging out lowers the wrist");
		}
		helper.succeed();
	}
}
