package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync;

/**
 * Temper's lifecycle outside a charge: death keeps half (CL-11), and once a second every school is held to its cap
 * (alignment can fall, by the Rite of Attunement or a scar coming off) while an active scar refills its school toward
 * its floor. Changes raise the pool's dirty flag; the {@code TEMPER_POOL} row of {@code PlayerStateSync} sends them.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class TemperEvents {
	private static final int SETTLE_INTERVAL_TICKS = 20;

	private TemperEvents() {
	}

	/** The attachment is copied on death; the new body keeps half of it. A return from the End keeps it all. */
	@SubscribeEvent
	public static void onPlayerClone(PlayerEvent.Clone event) {
		if (!event.isWasDeath() || event.getEntity().level().isClientSide) return;
		HemoCapabilityAccess.getBloodTemper(event.getEntity()).afterDeath();
		HumoralParoxysm.endWithoutVent(event.getEntity());
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
		HumoralParoxysm.tick(player, player.level().getGameTime());
		if ((player.tickCount + player.getId()) % SETTLE_INTERVAL_TICKS != 0) return;
		settle(player, SETTLE_INTERVAL_TICKS / 20.0F);
		// A catalyst picked up or used changes the cost preview without touching the pool.
		ManipulationDiagnosticsSync.refreshTemperPreview(player);
	}

	/**
	 * One settling step of {@code seconds}: caps, then each school's floor. An active scar keeps its floor; a balanced
	 * body's coction keeps one in every school it has grown, and where both apply the higher floor and the faster rate
	 * win.
	 */
	public static void settle(ServerPlayer player, float seconds) {
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		// Assimilating a transfusion (TI-4): no coction floor while the donor's blood settles.
		float coction = player.hasEffect(EffectInit.assimilating) ? 0.0F : HumoralConstitution.of(player).coction();
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			float cap = TemperCharge.cap(player, school);
			float held = temper.get(school);
			int tier = TemperCharge.activeScarTier(player, school);
			float floor = TemperRules.scarFloor(tier);
			float rate = TemperRules.FLOOR_REFILL_PER_SECOND_PER_TIER * tier;
			if (coction > 0.0F && temperament.getBaseAlignment(school) >= 1.0F) {
				floor = Math.max(floor, HumoralRules.coctionFloor(cap, coction));
				rate = Math.max(rate, HumoralRules.COCTION_REFILL_PER_SECOND);
			}
			float next = TemperRules.refillTowardFloor(Math.min(held, cap), floor, rate, seconds);
			if (next != held) temper.set(school, next, cap);
		}
	}
}
