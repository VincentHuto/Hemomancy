package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Holds the view still through a weapon-art wind-up: vanilla narrows the view with any slowed step, and the wind-up's
 * slow made every heavy blow zoom (the owner's note of 2026-11-30). The {@code weaponArtFovShift} client option lets it.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WeaponArtFov {
	private WeaponArtFov() {
	}

	@SubscribeEvent
	public static void onFov(ComputeFovModifierEvent event) {
		if (HemoClientConfig.weaponArtFovShift()) return;
		Player player = event.getPlayer();
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) return;
		AttributeModifier slow = speed.getModifier(WeaponArtService.SLOW);
		if (slow == null || slow.operation() != AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) return;
		float walking = player.getAbilities().getWalkingSpeed();
		double kept = 1 + slow.amount();
		if (walking <= 0 || kept <= .01) return;
		// Vanilla's speed term is (speed / walking + 1) / 2; swap the slowed speed for the speed without the slow.
		double with = speed.getValue();
		double without = with / kept;
		double slowedTerm = (with / walking + 1) / 2;
		if (slowedTerm <= 0) return;
		float fov = (float) (event.getFovModifier() * ((without / walking + 1) / 2) / slowedTerm);
		event.setNewFovModifier((float) Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get(), 1.0F, fov));
	}
}
