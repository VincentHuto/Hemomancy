package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The People's Steeple's cleansing flame. It is held on the stack as the game time it goes out, so it lasts across a
 * change of mode; channelling again while it burns starts it afresh. While it burns every hit adds purifying damage,
 * twice as much against a blood-active player or a creature in {@code #hemomancy:purifiable} (the infected and the
 * fungal).
 */
public final class SteepleFlame {
	public static final TagKey<EntityType<?>> PURIFIABLE = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("purifiable"));

	private SteepleFlame() {
	}

	public static boolean lit(ItemStack stack, long gameTime) {
		Long until = stack.get(DataComponentInit.STEEPLE_FLAME_UNTIL.get());
		return until != null && gameTime < until;
	}

	public static void ignite(ItemStack stack, long gameTime) {
		stack.set(DataComponentInit.STEEPLE_FLAME_UNTIL.get(), gameTime + PeoplesSteepleRules.FLAME_TICKS);
	}

	/** The share of the flame's time still to burn, 0 to 1; 0 when out. */
	public static float remaining(ItemStack stack, long gameTime) {
		Long until = stack.get(DataComponentInit.STEEPLE_FLAME_UNTIL.get());
		if (until == null || gameTime >= until) return 0;
		return Math.min(1, (until - gameTime) / (float) PeoplesSteepleRules.FLAME_TICKS);
	}

	public static boolean purifiable(LivingEntity target) {
		if (target.getType().is(PURIFIABLE)) return true;
		return target instanceof Player player && HemoCapabilityAccess.getBloodVolume(player).isActive();
	}

	/** What the flame adds to a hit on {@code target}. */
	public static float purifyingBonus(LivingEntity target) {
		return PeoplesSteepleRules.FLAME_BONUS * (purifiable(target) ? PeoplesSteepleRules.PURIFYING_MULTIPLIER : 1);
	}
}
