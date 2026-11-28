package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.GravewalkClientState;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * A walker under the ground is not drawn (Gravewalk, Mortem's school movement, blood moveset, stage 3): their body for
 * every viewer, and their own hands in first person, from a few ticks into the sink until the rise. The mound and the
 * furrow ({@code GravewalkGeometry}) stand in for the body. Read from what the walker's server last sent
 * ({@link GravewalkClientState}), as Axonal Transduction hides its traveller. A walk whose end never reached this
 * client runs out by its own length (swept each client tick), and a walker who leaves this client's world is forgotten.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class GravewalkClientEvents {
	private GravewalkClientEvents() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null) GravewalkClientState.expire(minecraft.level.getGameTime());
	}

	/** Out of tracking, logged out or gone to another dimension: this client hears nothing more of that walk. */
	@SubscribeEvent
	public static void leave(EntityLeaveLevelEvent event) {
		if (event.getLevel().isClientSide() && event.getEntity() instanceof Player player) GravewalkClientState.forget(player.getId());
	}

	@SubscribeEvent
	public static void player(RenderPlayerEvent.Pre event) {
		if (hidden(event.getEntity())) event.setCanceled(true);
	}

	@SubscribeEvent
	public static void hands(RenderHandEvent event) {
		Player player = Minecraft.getInstance().player;
		if (player != null && hidden(player)) event.setCanceled(true);
	}

	/** Whether {@code player} is under the ground and past the sink's first ticks. */
	public static boolean hidden(Player player) {
		GravewalkClientState.Walk walk = GravewalkClientState.of(player);
		if (walk == null || !walk.under()) return false;
		if (walk.phase() != GravewalkRules.Phase.SINK) return true;
		return MortemMovesetVisualRules.hidden(player.level().getGameTime() - walk.heardAt());
	}
}
