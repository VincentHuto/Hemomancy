package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtStrikes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Plays every wielder's weapon-art move once per server tick, so a move runs whether or not its player is ticked. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class WeaponArtEvents {
	private WeaponArtEvents() {
	}

	/**
	 * A weapon-art hit is a full-strength player attack, which would let vanilla's sword sweep fire on every strike of a
	 * sword (the dagger, the glaive): bodies the move's shape never reached, and a second hit on those it did. The move's
	 * shape is its sweep (2026-12-04).
	 */
	@SubscribeEvent
	public static void noVanillaSweep(SweepAttackEvent event) {
		if (WeaponArtStrikes.striking(event.getEntity())) event.setSweeping(false);
	}

	@SubscribeEvent
	public static void serverTick(ServerTickEvent.Post event) {
		WeaponArtService.tickAll();
	}
}
