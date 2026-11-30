package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.sound.VerbChannelSound;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Starts each nearby player's held verb-channel loop ({@link VerbChannelSound}); the loop ends itself with the hold. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class VerbChannelSoundEvents {
	/** Keyed by UUID, never a reused entity id; emptied whenever no level is loaded. */
	private static final Map<UUID, VerbChannelSound> LOOPS = new HashMap<>();

	private VerbChannelSoundEvents() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			LOOPS.values().forEach(VerbChannelSound::forceStop);
			LOOPS.clear();
			return;
		}
		LOOPS.values().removeIf(VerbChannelSound::isStopped);
		for (Player player : minecraft.level.players()) {
			VerbChannelSound.Kind kind = VerbChannelSound.kindOf(player);
			if (kind == null) continue;
			VerbChannelSound running = LOOPS.get(player.getUUID());
			if (running != null && running.kind() == kind) continue;
			if (running != null) running.forceStop();
			VerbChannelSound sound = new VerbChannelSound(player, kind);
			LOOPS.put(player.getUUID(), sound);
			minecraft.getSoundManager().play(sound);
		}
	}
}
